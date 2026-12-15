package lt.petcare.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.window.OnBackInvokedDispatcher;

import lt.petcare.android.model.User;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Role-aware Android workspace shell and screen router for the shared REST API.
 * Domain screens are delegated to cohesive collaborators ({@link PetsAndCompaniesScreen},
 * {@link ServiceSearchScreen}, {@link ReservationAndCareScreen}, {@link ScheduleScreen}).
 */
public class WorkspaceActivity extends Activity {
    private static final int REQUEST_CARE_PHOTO = 410;
    private static final int REQUEST_PET_PHOTO = 411;

    private Api api;
    private SessionManager sessionManager;
    private JSONObject me;
    private LinearLayout page;
    private boolean mutationInFlight;
    private int photoReservationId;
    private int photoPetId;
    private final ArrayDeque<ScreenState> history = new ArrayDeque<>();
    private ScreenState currentScreen;
    private boolean restoringScreen;

    private final PetsAndCompaniesScreen petsAndCompanies = new PetsAndCompaniesScreen(this);
    private final ServiceSearchScreen serviceSearch = new ServiceSearchScreen(this);
    private final ReservationAndCareScreen reservationAndCare = new ReservationAndCareScreen(this);
    private final ScheduleScreen scheduleScreen = new ScheduleScreen(this);

    static final class ScreenState {
        final String route, arg, extra;

        ScreenState(String route, String arg, String extra) {
            this.route = route;
            this.arg = arg == null ? "" : arg;
            this.extra = extra == null ? "" : extra;
        }

        JSONObject json() {
            return Api.json("route", route, "arg", arg, "extra", extra);
        }

        static ScreenState from(JSONObject value) {
            return new ScreenState(value.optString("route", "home"), value.optString("arg"), value.optString("extra"));
        }

        boolean same(ScreenState other) {
            return other != null && route.equals(other.route) && arg.equals(other.arg) && extra.equals(other.extra);
        }
    }

    interface Values {
        void done(String[] values);
    }

    interface ValidatedValues {
        boolean save(String[] values);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        api = new Api(this);
        sessionManager = new SessionManager(this);

        if (state != null) {
            photoReservationId = state.getInt("photoReservationId");
            photoPetId = state.getInt("photoPetId");
            try {
                JSONObject current = new JSONObject(state.getString("currentScreen", ""));
                currentScreen = ScreenState.from(current);
                JSONArray savedHistory = new JSONArray(state.getString("screenHistory", "[]"));
                for (int i = 0; i < savedHistory.length(); i++) {
                    history.addLast(ScreenState.from(savedHistory.getJSONObject(i)));
                }
            } catch (Exception ignored) {
                currentScreen = null;
                history.clear();
            }
        } else if (getIntent() != null && getIntent().hasExtra("initial_route")) {
            String initRoute = getIntent().getStringExtra("initial_route");
            String initArg = getIntent().getStringExtra("initial_arg");
            if (initRoute != null && !initRoute.isEmpty()) {
                history.addLast(new ScreenState("home", "", ""));
                currentScreen = new ScreenState(initRoute, initArg, "");
            }
        }

        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> { if (!goBack()) finish(); });
        }

        LinearLayout loading = Screens.page(this, null);
        Screens.heroCard(loading, "🐾 PetCare", "Kraunama paskyra...", "Tikrinama aktyvi sesija");
        Screens.loading(loading, "Jungiamasi prie jūsų paskyros...");

        api.object("GET", "/api/auth/me", null, (value, error) -> {
            if (error != null) {
                api.clear();
                sessionManager.clearSession();
                Screens.error(this, error);
                openLogin();
                return;
            }
            me = value;
            if (!Api.isMobileRoleAllowed(role())) {
                String currentToken = api.token();
                api.clear();
                sessionManager.clearSession();
                api.revokeToken(currentToken);
                Screens.toast(this, "Mobilioji programėlė skirta klientams ir prižiūrėtojams.");
                openLogin();
                return;
            }
            sessionManager.saveUser(value.toString());
            if (currentScreen == null || "home".equals(currentScreen.route)) {
                home();
            } else {
                ScreenState saved = currentScreen;
                restoringScreen = true;
                try {
                    render(saved);
                } catch (Exception ignored) {
                    home();
                } finally {
                    restoringScreen = false;
                }
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("photoReservationId", photoReservationId);
        outState.putInt("photoPetId", photoPetId);
        if (currentScreen != null) outState.putString("currentScreen", currentScreen.json().toString());
        JSONArray saved = new JSONArray();
        for (ScreenState entry : history) saved.put(entry.json());
        outState.putString("screenHistory", saved.toString());
    }

    @Override
    public void onBackPressed() {
        if (!goBack()) super.onBackPressed();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (requestCode == REQUEST_CARE_PHOTO) {
            int reservationId = photoReservationId;
            if (reservationId <= 0) {
                Screens.notice(this, "Atidarykite rezervaciją ir bandykite įkelti iš naujo.");
                return;
            }
            api.upload(this, "/api/reservations/" + reservationId + "/care/photos", data.getData(), (value, error) -> {
                if (error != null) fail(error);
                else {
                    photoReservationId = 0;
                    Screens.notice(this, "Nuotrauka įkelta");
                    if (me != null && currentScreen != null && "care".equals(currentScreen.route)) {
                        try {
                            JSONObject reservation = new JSONObject(currentScreen.arg);
                            if (reservation.optInt("id") == reservationId) reservationAndCare.care(reservation);
                        } catch (Exception ignored) {}
                    }
                }
            });
        } else if (requestCode == REQUEST_PET_PHOTO) {
            int petId = photoPetId;
            if (petId <= 0) {
                Screens.notice(this, "Pasirinkite augintinį ir bandykite įkelti iš naujo.");
                return;
            }
            api.upload(this, "/api/pets/" + petId + "/photo", data.getData(), (value, error) -> {
                if (error != null) fail(error);
                else {
                    photoPetId = 0;
                    Screens.notice(this, "Augintinio nuotrauka išsaugota");
                    if (me == null) return;
                    if (currentScreen != null && "pets".equals(currentScreen.route)) {
                        petsAndCompanies.pets();
                    } else if (currentScreen != null && "home".equals(currentScreen.route)) {
                        home();
                    } else if (currentScreen != null && "reservation".equals(currentScreen.route)) {
                        restoringScreen = true;
                        try {
                            JSONObject reservation = new JSONObject(currentScreen.arg);
                            String uploadedUrl = Screens.str(value, "photoUrl");
                            if (!uploadedUrl.isEmpty()) {
                                reservation.put("petPhotoUrl", uploadedUrl);
                            }
                            reservationAndCare.reservationDetails(reservation);
                        } catch (Exception ignored) {
                        } finally {
                            restoringScreen = false;
                        }
                    }
                }
            });
        }
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean goBack() {
        if (me == null || history.isEmpty()) return false;
        ScreenState previous = history.removeLast();
        restoringScreen = true;
        try {
            render(previous);
        } catch (Exception error) {
            home();
        } finally {
            restoringScreen = false;
        }
        return true;
    }

    private void render(ScreenState state) throws Exception {
        switch (state.route) {
            case "home": home(); break;
            case "pets": petsAndCompanies.pets(); break;
            case "services": serviceSearch.services(); break;
            case "service": serviceSearch.serviceDetails(new JSONObject(state.arg)); break;
            case "booking": serviceSearch.booking(new JSONObject(state.arg), state.extra.isEmpty() ? null : new JSONObject(state.extra)); break;
            case "reservations": reservationAndCare.reservations(); break;
            case "reservation": reservationAndCare.reservationDetails(new JSONObject(state.arg)); break;
            case "messages": reservationAndCare.messages(new JSONObject(state.arg)); break;
            case "reviews": reservationAndCare.reviews(new JSONObject(state.arg)); break;
            case "my_reviews": reservationAndCare.myReviews(); break;
            case "companies": petsAndCompanies.companies(); break;
            case "providers": petsAndCompanies.providers(); break;
            case "provider": petsAndCompanies.provider(Integer.parseInt(state.arg)); break;
            case "provider-comments": petsAndCompanies.comments(Integer.parseInt(state.arg), true); break;
            case "comments": petsAndCompanies.comments(Integer.parseInt(state.arg)); break;
            case "care": reservationAndCare.care(new JSONObject(state.arg)); break;
            case "schedule": scheduleScreen.schedule(); break;
            default: home();
        }
    }

    private void home() {
        currentScreen = new ScreenState("home", "", "");
        history.clear();
        page = Screens.page(this, null);

        User sessionUser = sessionManager.getCurrentUser();
        String fullName = sessionUser != null && !sessionUser.getFullName().isEmpty()
                ? sessionUser.getFullName()
                : (Screens.str(me, "firstName") + " " + Screens.str(me, "lastName")).trim();
        if (fullName.isEmpty()) fullName = Screens.str(me, "username");

        String roleTitle = client() ? "🐾 Gyvūno savininkas" : "🐾 Gyvūnų prižiūrėtojas";
        String email = Screens.str(me, "email");
        String username = Screens.str(me, "username");
        String subtitle = email.isEmpty() ? ("@" + username) : (email + "\n@" + username);
        String initials = sessionUser != null ? sessionUser.getInitials() : "P";
        Screens.AvatarSlot heroAvatar = Screens.heroCardWithAvatar(
                page, roleTitle, "Sveiki, " + fullName, subtitle, initials,
                client() ? v -> petsAndCompanies.pets() : null);

        LinearLayout ratingSlot = new LinearLayout(this);
        ratingSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(ratingSlot);
        ScreenState homeScreen = currentScreen;
        if (client()) {
            api.list("/api/pets", (pets, err) -> {
                if (err != null || pets == null || currentScreen != homeScreen) return;
                if (pets.length() == 0) {
                    heroAvatar.setClick("Pridėti augintinį", v -> {
                        Screens.notice(this, "Pirmiausia pridėkite augintinį");
                        petsAndCompanies.pets();
                    });
                    return;
                }
                JSONObject featured = null;
                String featuredPhoto = "";
                for (int i = 0; i < pets.length(); i++) {
                    JSONObject pet = pets.optJSONObject(i);
                    if (pet == null) continue;
                    if (featured == null) featured = pet;
                    String url = pet.optString("photoUrl", "").trim();
                    if (!url.isEmpty() && !"null".equals(url)) {
                        featured = pet;
                        featuredPhoto = url;
                        break;
                    }
                }
                if (featured == null) return;
                JSONObject targetPet = featured;
                String photoUrl = featuredPhoto;
                String petName = targetPet.optString("name", "Augintinis");
                heroAvatar.setClick(petName + " nuotrauka – paspauskite norėdami pakeisti",
                        v -> showHeroPetPhotoActions(pets, targetPet, photoUrl));
                if (!photoUrl.isEmpty()) {
                    api.bitmap(photoUrl, 256, (bitmap, bmpErr) -> {
                        if (bmpErr == null && bitmap != null && currentScreen == homeScreen) {
                            heroAvatar.setPhoto(bitmap);
                        }
                    });
                }
            });
        }
        api.object("GET", "/api/ratings/users/" + myId(), null, (rating, err) -> {
            if (err != null || rating == null || currentScreen != homeScreen) return;
            int count = rating.optInt("count", 0);
            if (count > 0 && !rating.isNull("average")) {
                ratingSlot.removeAllViews();
                String avg = String.format(Locale.ROOT, "%.1f", rating.optDouble("average"));
                TextView pill = Screens.badge(ratingSlot,
                        "★ Mano įvertinimas: " + avg + " / 5.0 (" + count + " atsiliep.)  ›",
                        Screens.SURFACE_AMBER, Screens.TEXT_AMBER);
                pill.setBackground(Screens.rippleRounded(this, Screens.SURFACE_AMBER, 0xFFE6C891, 1, 20, 0x227A4D00));
                pill.setPadding(Screens.dp(this, 14), Screens.dp(this, 9), Screens.dp(this, 14), Screens.dp(this, 9));
                pill.setMinHeight(Screens.dp(this, 44));
                pill.setGravity(android.view.Gravity.CENTER_VERTICAL);
                pill.setClickable(true);
                pill.setFocusable(true);
                pill.setContentDescription("Peržiūrėti mano gautus atsiliepimus");
                pill.setOnClickListener(v -> reservationAndCare.myReviews());
            }
        });

        Screens.sectionTitle(page, "GREITIEJI VEIKSMAI");
        if (client()) {
            Screens.menuCard(page, "🐾", "Mano augintiniai",
                    "Pridėkite, redaguokite ir tvarkykite savo gyvūnus", v -> petsAndCompanies.pets());
        }
        Screens.menuCard(page, "🔍", "Paslaugų paieška",
                "Raskite vedžiojimo, priežiūros ar viešbučio paslaugas", v -> serviceSearch.services());
        Screens.menuCard(page, "📅", client() ? "Mano rezervacijos" : "Mano darbai ir rezervacijos",
                client() ? "Peržiūrėkite užsakymus, žinutes ir priežiūros ataskaitas"
                        : "Valdykite paskirtas paslaugas, eigą ir žinutes",
                v -> reservationAndCare.reservations());
        Screens.menuCard(page, "🐾", "Prižiūrėtojai", "Profiliai, įvertinimai ir vieši klausimai", v -> petsAndCompanies.providers());
        Screens.menuCard(page, "🏢", "Įmonės ir vieši komentarai",
                "Peržiūrėkite paslaugų teikėjus, paslaugas ir klausimus", v -> petsAndCompanies.companies());
        if (employee()) {
            Screens.menuCard(page, "🕒", "Darbo grafikas",
                    "Nustatykite darbo valandas, pertraukas ir atostogas", v -> scheduleScreen.schedule());
        }

        Screens.sectionTitle(page, "PASKYRA");
        Screens.dangerButton(page, "Atsijungti", v -> {
            v.setEnabled(false);
            api.action("POST", "/api/auth/logout", null, (r, e) -> {
                api.clear();
                sessionManager.clearSession();
                openLogin();
            });
        });
    }

    private void showHeroPetPhotoActions(JSONArray pets, JSONObject pet, String photoUrl) {
        int petId = pet.optInt("id");
        String petName = pet.optString("name", "Augintinis");
        boolean hasPhoto = photoUrl != null && !photoUrl.isEmpty() && !"null".equals(photoUrl);
        if (!hasPhoto && pets.length() == 1) {
            startPetPhotoPicker(petId);
            return;
        }
        List<String> options = new ArrayList<>();
        options.add(hasPhoto ? "📷 Pakeisti „" + petName + "“ nuotrauką" : "📷 Pridėti „" + petName + "“ nuotrauką");
        if (hasPhoto) {
            options.add("🖼 Peržiūrėti nuotrauką");
            options.add("Pašalinti nuotrauką");
        }
        if (pets.length() > 1) {
            options.add("🐾 Pasirinkti kitą augintinį");
        }
        new AlertDialog.Builder(this)
                .setTitle(petName + " • profilio nuotrauka")
                .setItems(options.toArray(new String[0]), (d, which) -> {
                    String selected = options.get(which);
                    if (selected.startsWith("📷")) {
                        startPetPhotoPicker(petId);
                    } else if (selected.startsWith("🖼")) {
                        showPhoto(petName, photoUrl);
                    } else if ("Pašalinti nuotrauką".equals(selected)) {
                        Screens.confirm(this, "Pašalinti augintinio nuotrauką?",
                                () -> changed("DELETE", "/api/pets/" + petId + "/photo", null, this::home));
                    } else {
                        choosePetForPhoto(pets);
                    }
                })
                .show();
    }

    private void choosePetForPhoto(JSONArray pets) {
        List<String> labels = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < pets.length(); i++) {
            JSONObject item = pets.optJSONObject(i);
            if (item == null) continue;
            String pUrl = item.optString("photoUrl", "").trim();
            boolean has = !pUrl.isEmpty() && !"null".equals(pUrl);
            labels.add((has ? "📷 " : "➕ ") + item.optString("name", "Augintinis #" + item.optInt("id")));
            ids.add(item.optInt("id"));
        }
        if (ids.isEmpty()) return;
        new AlertDialog.Builder(this)
                .setTitle("Kurio augintinio nuotrauką pakeisti?")
                .setItems(labels.toArray(new String[0]), (d, which) -> startPetPhotoPicker(ids.get(which)))
                .show();
    }

    // --- Package-private host API shared by modular screen collaborators ---

    Api api() { return api; }
    LinearLayout page() { return page; }
    ScreenState currentScreen() { return currentScreen; }
    int myId() { return me == null ? 0 : me.optInt("id"); }
    String role() { return Screens.str(me, "role"); }
    boolean client() { return "CLIENT".equals(role()); }
    boolean employee() { return "EMPLOYEE".equals(role()); }

    void openBooking(JSONObject service, JSONObject existing) { serviceSearch.booking(service, existing); }
    void openReservations() {
        history.clear();
        history.addLast(new ScreenState("home", "", ""));
        restoringScreen = true;
        try {
            reservationAndCare.reservations();
        } finally {
            restoringScreen = false;
        }
    }
    void openComments(int companyId) { petsAndCompanies.comments(companyId); }

    void startPhotoPicker(int reservationId) {
        photoReservationId = reservationId;
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.setType("image/*");
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(picker, REQUEST_CARE_PHOTO);
    }

    void startPetPhotoPicker(int petId) {
        photoPetId = petId;
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.setType("image/*");
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(picker, REQUEST_PET_PHOTO);
    }

    void showPhoto(String title, String url) {
        api.bitmap(url, 1400, (bitmap, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) { fail(error); return; }
            if (bitmap == null) {
                Screens.notice(this, "Šios nuorodos vaizdo atidaryti nepavyko.");
                return;
            }
            ImageView image = new ImageView(this);
            image.setImageBitmap(bitmap);
            image.setAdjustViewBounds(true);
            int pad = Screens.dp(this, 16);
            image.setPadding(pad, pad, pad, pad);
            new AlertDialog.Builder(this)
                    .setTitle(title)
                    .setView(image)
                    .setPositiveButton("Uždaryti", null)
                    .show();
        });
    }

    void screen(String route, String arg, String extra, String title) {
        ScreenState next = new ScreenState(route, arg, extra);
        if (!restoringScreen && currentScreen != null && !next.same(currentScreen)) history.addLast(currentScreen);
        currentScreen = next;
        page = Screens.subpage(this, title, () -> { if (!goBack()) home(); });
    }

    void screen(String route, String title) { screen(route, "", "", title); }

    void fail(Exception error) {
        if (error == null) return;
        if (error.getMessage() != null && error.getMessage().startsWith("HTTP 401")) {
            api.clear();
            sessionManager.clearSession();
            Screens.toast(this, "Sesija pasibaigė – prisijunkite iš naujo");
            openLogin();
            return;
        }
        Screens.error(this, error);
    }

    String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    void form(String title, String[] names, String[] defaults, Values save) {
        validatedForm(title, names, defaults, values -> {
            save.done(values);
            return true;
        });
    }

    void validatedForm(String title, String[] names, String[] defaults, ValidatedValues save) {
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(this, 18);
        column.setPadding(pad, Screens.dp(this, 10), pad, Screens.dp(this, 4));
        scroll.addView(column);
        EditText[] inputs = new EditText[names.length];
        for (int i = 0; i < names.length; i++) {
            String value = defaults == null ? "" : defaults[i];
            String name = names[i];
            inputs[i] = name.equals("Tekstas") || name.equals("Veiksmai") || name.equals("Aprašymas") || name.startsWith("Komentaras")
                    ? Screens.paragraph(column, name, value)
                    : Screens.field(column, name, value);
            if (name.contains("(1–5)")) {
                inputs[i].setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            }
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(scroll)
                .setPositiveButton("Išsaugoti", null)
                .setNegativeButton("Atšaukti", null)
                .create();
        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String[] values = new String[names.length];
            for (int i = 0; i < values.length; i++) {
                values[i] = inputs[i].getText().toString().trim();
                if (values[i].isEmpty() && !names[i].contains("nebūtina")) {
                    Screens.notice(this, "Užpildykite visus laukus");
                    return;
                }
            }
            if (save.save(values)) {
                dialog.dismiss();
            }
        }));
        dialog.show();
    }

    void list(String path, Consumer<JSONArray> consumer) {
        ScreenState requested = currentScreen;
        api.list(path, (values, error) -> {
            if (requested != currentScreen) return;
            if (error != null) { fail(error); return; }
            consumer.accept(values);
        });
    }

    void changed(String method, String path, JSONObject body, Runnable next) {
        changed(method, path, body, next, null);
    }

    void changed(String method, String path, JSONObject body, Runnable next, Runnable onError) {
        if (mutationInFlight) {
            Screens.notice(this, "Palaukite, veiksmas dar vykdomas");
            if (onError != null) onError.run();
            return;
        }
        mutationInFlight = true;
        api.action(method, path, body, (r, error) -> {
            mutationInFlight = false;
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                fail(error);
                if (onError != null) onError.run();
            } else {
                Screens.notice(this, "Išsaugota");
                next.run();
            }
        });
    }

    @Override
    protected void onDestroy() {
        reservationAndCare.dismissDialogs();
        super.onDestroy();
    }

    void chooseDate(Consumer<String> callback) {
        chooseDate(LocalDate.now(), callback);
    }

    void chooseDate(LocalDate initialDate, Consumer<String> callback) {
        LocalDate today = LocalDate.now();
        LocalDate maxDate = today.plusMonths(3);
        LocalDate initial = (initialDate == null || initialDate.isBefore(today) || initialDate.isAfter(maxDate))
                ? today : initialDate;
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, y, m, d) -> callback.accept(String.format(Locale.ROOT, "%04d-%02d-%02d", y, m + 1, d)),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth());
        long minMillis = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        long maxMillis = maxDate.atTime(23, 59, 59).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        dialog.getDatePicker().setMinDate(minMillis);
        dialog.getDatePicker().setMaxDate(maxMillis);
        dialog.show();
    }

    void chooseTime(Consumer<String> callback) {
        new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> callback.accept(String.format(Locale.ROOT, "%02d:%02d", hourOfDay, minute)),
                10, 0, true).show();
    }

    Spinner choice(LinearLayout parent, String title, String[] options) {
        TextView caption = new TextView(this);
        caption.setText(title);
        caption.setTextSize(13);
        caption.setTypeface(null, Typeface.BOLD);
        caption.setTextColor(Screens.TEXT_PRIMARY);
        caption.setPadding(Screens.dp(this, 2), Screens.dp(this, 6), 0, Screens.dp(this, 4));
        parent.addView(caption);

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setBackground(Screens.roundedRect(this, Screens.SURFACE_CARD, Screens.BORDER_INPUT, 1, 12));
        wrapper.setPadding(Screens.dp(this, 8), Screens.dp(this, 2), Screens.dp(this, 8), Screens.dp(this, 2));
        LinearLayout.LayoutParams wrapParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wrapParams.bottomMargin = Screens.dp(this, 8);
        wrapper.setLayoutParams(wrapParams);

        Spinner spinner = new Spinner(this);
        spinner.setId(View.generateViewId());
        caption.setLabelFor(spinner.getId());
        spinner.setContentDescription(title);
        spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, options));
        wrapper.addView(spinner, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        parent.addView(wrapper);
        return spinner;
    }
}
