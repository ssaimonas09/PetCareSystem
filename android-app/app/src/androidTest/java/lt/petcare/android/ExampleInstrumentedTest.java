package lt.petcare.android;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import lt.petcare.android.model.Company;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void useAppContext() throws Exception {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("lt.petcare.android", appContext.getPackageName());

        // Verify real Android org.json.JSONObject.NULL never leaks literal "null" into UI strings
        JSONObject obj = new JSONObject();
        obj.put("present", "  Labas  ");
        obj.put("explicitNull", JSONObject.NULL);
        obj.put("literalNull", "null");
        assertEquals("Labas", Screens.str(obj, "present"));
        assertEquals("", Screens.str(obj, "explicitNull"));
        assertEquals("Dar neįrašyta", Screens.str(obj, "explicitNull", "Dar neįrašyta"));
        assertEquals("", Screens.str(obj, "literalNull"));
        assertEquals("", Screens.str(obj, "missing"));

        JSONObject companyJson = new JSONObject();
        companyJson.put("id", 5);
        companyJson.put("name", "Test Įmonė");
        companyJson.put("city", "Vilnius");
        companyJson.put("address", JSONObject.NULL);
        companyJson.put("description", JSONObject.NULL);
        companyJson.put("website", JSONObject.NULL);
        lt.petcare.android.model.Company company = lt.petcare.android.model.Company.fromJson(companyJson);
        assertEquals("", company.getAddress());
        assertEquals("", company.getDescription());
        assertEquals("Vilnius", company.getWebsite());
    }

    @Test
    public void verifyAllUiChecksLecturerCompanyFlowAndDatabasePersistence() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Api api = new Api(context);
        SessionManager sessionManager = new SessionManager(context);
        api.clear();
        sessionManager.clearSession();
        String testServer = InstrumentationRegistry.getArguments().getString("apiBaseUrl", "http://10.0.2.2:8080");
        api.baseUrl(testServer);

        // 1. Security check: Api.baseUrl rejects non-local cleartext HTTP
        try {
            api.baseUrl("http://remote-insecure-server.com:8080");
            fail("Non-local cleartext HTTP URL must be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("HTTPS"));
        }
        api.baseUrl(testServer);

        // 2. LoginActivity UI checks
        try (ActivityScenario<LoginActivity> loginScenario = ActivityScenario.launch(LoginActivity.class)) {
            // 2a. Empty fields check
            Screens.lastNotice = "";
            loginScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "Prisijungti").performClick());
            assertEquals("Įveskite vardą ir slaptažodį", Screens.lastNotice);

            // 2b. Expand collapsed server settings card & check invalid protocol URL
            Screens.lastNotice = "";
            loginScenario.onActivity(activity -> {
                findClickableContaining(activity.getWindow().getDecorView(), "Ryšio nustatymai").performClick();
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(2).setText("ftp://10.0.2.2:8080");
                findButton(activity.getWindow().getDecorView(), "Išsaugoti serverio adresą").performClick();
            });
            assertTrue(Screens.lastNotice.contains("HTTPS arba vietinis tinklo adresas"));

            // 2c. Remote cleartext HTTP URL check in UI
            Screens.lastNotice = "";
            loginScenario.onActivity(activity -> {
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(2).setText("http://example.com:8080");
                findButton(activity.getWindow().getDecorView(), "Išsaugoti serverio adresą").performClick();
            });
            assertTrue(Screens.lastNotice.contains("HTTPS arba vietinis tinklo adresas"));

            // 2d. Valid emulator URL save
            Screens.lastNotice = "";
            loginScenario.onActivity(activity -> {
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(2).setText(testServer);
                findButton(activity.getWindow().getDecorView(), "Išsaugoti serverio adresą").performClick();
            });
            assertEquals("Adresas išsaugotas", Screens.lastNotice);

            // 2e. Wrong password rejected by server (HTTP 401)
            Screens.lastError = "";
            loginScenario.onActivity(activity -> {
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(0).setText("klientas");
                edits.get(1).setText("NeteisingasSlaptazodis!");
                findButton(activity.getWindow().getDecorView(), "Prisijungti").performClick();
            });
            waitForCondition(() -> !Screens.lastError.isEmpty(), 5000);
            assertTrue(Screens.lastError.contains("401"));
            // Dismiss error dialog if open
            loginScenario.onActivity(activity -> clickTopButton("Gerai"));

            // 2f. Desktop role (owner = COMPANY_OWNER) rejected on mobile LoginActivity
            Screens.lastNotice = "";
            loginScenario.onActivity(activity -> {
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(0).setText("owner");
                edits.get(1).setText("owner");
                Button loginBtn = findButton(activity.getWindow().getDecorView(), "Prisijungti");
                loginBtn.setEnabled(true);
                loginBtn.performClick();
            });
            waitForCondition(() -> Screens.lastNotice.contains("klientams ir prižiūrėtojams"), 5000);
            assertTrue(Screens.lastNotice.contains("klientams ir prižiūrėtojams"));
        }

        // 3. Registration UI checks + creating brand new Client in MariaDB User table
        String candidateUsername = "paulius_klientas";
        if (syncError(api, "POST", "/api/auth/login", Api.json("username", candidateUsername, "password", "Paulius123!")) == null) {
            candidateUsername = "paulius_" + (System.currentTimeMillis() % 100000);
        }
        final String newClientUsername = candidateUsername;
        try (ActivityScenario<Registration> regScenario = ActivityScenario.launch(Registration.class)) {
            // 3a. Short password (< 8 chars)
            Screens.lastNotice = "";
            regScenario.onActivity(activity -> {
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(0).setText(newClientUsername);
                edits.get(1).setText("12345");
                edits.get(2).setText("Paulius");
                edits.get(3).setText("Kazlauskas");
                edits.get(4).setText("paulius.kazlauskas@petcare.lt");
                edits.get(5).setText("+37061234567");
                findButton(activity.getWindow().getDecorView(), "Registruotis").performClick();
            });
            assertTrue(Screens.lastNotice.contains("Slaptažodis turi būti bent 8 simbolių"));

            // 3b. Invalid email format
            Screens.lastNotice = "";
            regScenario.onActivity(activity -> {
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(1).setText("Paulius123!");
                edits.get(4).setText("blogas-el-pastas");
                findButton(activity.getWindow().getDecorView(), "Registruotis").performClick();
            });
            assertTrue(Screens.lastNotice.contains("teisingą el. paštą"));

            // 3c. Duplicate username rejected by server (HTTP 409)
            Screens.lastError = "";
            regScenario.onActivity(activity -> {
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(0).setText("klientas");
                edits.get(1).setText("Paulius123!");
                edits.get(2).setText("Paulius");
                edits.get(3).setText("Kazlauskas");
                edits.get(4).setText("paulius.kazlauskas@petcare.lt");
                edits.get(5).setText("+37061234567");
                findButton(activity.getWindow().getDecorView(), "Registruotis").performClick();
            });
            waitForCondition(() -> !Screens.lastError.isEmpty(), 5000);
            assertTrue(Screens.lastError.contains("409") || Screens.lastError.contains("exists"));
            regScenario.onActivity(activity -> clickTopButton("Gerai"));

            // 3d. Valid Client registration -> persists to MariaDB User table
            Screens.lastNotice = "";
            regScenario.onActivity(activity -> {
                List<EditText> edits = findEditTexts(activity.getWindow().getDecorView());
                edits.get(0).setText(newClientUsername);
                edits.get(1).setText("Paulius123!");
                edits.get(2).setText("Paulius");
                edits.get(3).setText("Kazlauskas");
                edits.get(4).setText("paulius.kazlauskas@petcare.lt");
                edits.get(5).setText("+37061234567");
                Button btn = findButton(activity.getWindow().getDecorView(), "Registruotis");
                btn.setEnabled(true);
                btn.performClick();
            });
            waitForCondition(() -> Screens.lastNotice.contains("Paskyra sukurta"), 5000);
        }

        // 4. Employee flow: Schedule UI validation checks + creating WorkSchedule & ScheduleBlock in DB
        String empToken = syncLogin(api, sessionManager, "lab2_darbuotojas_01", "klientas");
        assertNotNull(empToken);
        api.token(empToken);
        assertTrue(sessionManager.isLoggedIn());
        assertEquals("EMPLOYEE", sessionManager.getCurrentUser().getRole());
        assertNull(sessionManager.getCurrentUser().getPassword());

        try (ActivityScenario<WorkspaceActivity> empScenario = ActivityScenario.launch(WorkspaceActivity.class)) {
            waitForButton(empScenario, "Darbo grafikas", 5000);
            empScenario.onActivity(activity -> findClickable(activity.getWindow().getDecorView(), "Darbo grafikas").performClick());
            waitForButton(empScenario, "+ Darbo diena, valandos ir pertrauka", 5000);

            // 4a. Test invalid work hours (end before start) in scheduleForm UI dialog
            Screens.lastNotice = "";
            empScenario.onActivity(activity -> {
                findButton(activity.getWindow().getDecorView(), "+ Darbo diena, valandos ir pertrauka").performClick();
            });
            waitForTopButton("Išsaugoti", 3000);
            empScenario.onActivity(activity -> {
                List<EditText> dialogEdits = findTopWindowEditTexts();
                dialogEdits.get(0).setText("17:00");
                dialogEdits.get(1).setText("09:00");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> !Screens.lastNotice.isEmpty(), 3000);
            assertEquals("Patikrinkite darbo valandas, pertrauką ir vietų skaičių", Screens.lastNotice);
            // Dialog stays open on validation error — dismiss cleanly before closing scenario
            empScenario.onActivity(activity -> clickTopButton("Atšaukti"));

            // Create WorkSchedule & lunch break ScheduleBlock for a future workday
            LocalDate testBookingDate = LocalDate.now().plusDays(10);
            String testBookingDateStr = testBookingDate.toString();
            JSONObject ws = syncObject(api, "POST", "/api/employees/3/schedule",
                    Api.json("dayOfWeek", testBookingDate.getDayOfWeek().getValue(), "workDate", testBookingDateStr,
                            "startTime", "09:00", "endTime", "17:00", "capacity", 3));
            assertTrue(ws.optInt("id") > 0);
            JSONObject sb = syncObject(api, "POST", "/api/employees/3/blocks",
                    Api.json("startAt", testBookingDateStr + "T12:00:00", "endAt", testBookingDateStr + "T13:00:00", "reason", "Pietų pertrauka"));
            assertTrue(sb.optInt("id") > 0);
        }

        // 5. Client UI flow: Pet dialog check & creation, Service search checks, CompanyAdapter -> ServicesActivity flow, PublicComment check & creation
        String clientToken = syncLogin(api, sessionManager, newClientUsername, "Paulius123!");
        assertNotNull(clientToken);
        api.token(clientToken);
        assertTrue(sessionManager.isLoggedIn());
        assertEquals("CLIENT", sessionManager.getCurrentUser().getRole());
        assertEquals(newClientUsername, sessionManager.getCurrentUser().getUsername());
        assertNull(sessionManager.getCurrentUser().getPassword());

        try (ActivityScenario<WorkspaceActivity> clientScenario = ActivityScenario.launch(WorkspaceActivity.class)) {
            waitForButton(clientScenario, "Mano augintiniai", 5000);

            // 5a. Pet UI dialog: test empty name check, then create Pet "Reksas" via UI dialog!
            clientScenario.onActivity(activity -> findClickable(activity.getWindow().getDecorView(), "Mano augintiniai").performClick());
            waitForButton(clientScenario, "+ Pridėti augintinį", 5000);

            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "+ Pridėti augintinį").performClick());
            waitForTopButton("Išsaugoti", 3000);
            clientScenario.onActivity(activity -> clickTopButton("Išsaugoti"));
            waitForCondition(() -> !Screens.lastNotice.isEmpty(), 3000);
            assertEquals("Įveskite augintinio vardą", Screens.lastNotice);

            // Dialog stays open on validation error so user can fill fields without re-opening
            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> {
                List<EditText> petEdits = findTopWindowEditTexts();
                petEdits.get(0).setText("Reksas");
                petEdits.get(1).setText("Biglis");
                petEdits.get(2).setText("Draugiškas ir aktyvus šuo");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> "Išsaugota".equals(Screens.lastNotice), 5000);
            waitForButtonContaining(clientScenario, "Reksas", 5000);

            // Go back to Home
            clientScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "← Atgal").performClick());
            waitForButton(clientScenario, "Paslaugų paieška", 5000);

            // 5b. Service Search UI validation checks (modern compact search + Filters & Sort dialogs)
            clientScenario.onActivity(activity -> findClickable(activity.getWindow().getDecorView(), "Paslaugų paieška").performClick());
            waitForButton(clientScenario, "⚙ Filtrai", 5000);

            // Open Filters modal dialog
            clientScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "⚙ Filtrai").performClick());
            waitForTopButton("Taikyti filtrus", 3000);

            // Check minPrice > maxPrice
            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> {
                View top = WindowInspector.getGlobalWindowViews().get(WindowInspector.getGlobalWindowViews().size() - 1);
                findEditTextByHint(top, "Kaina nuo (€)").setText("50");
                findEditTextByHint(top, "Kaina iki (€)").setText("10");
                clickTopButton("Taikyti filtrus");
            });
            assertEquals("Neteisingas kainos intervalas", Screens.lastNotice);

            // Check duration <= 0
            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> {
                View top = WindowInspector.getGlobalWindowViews().get(WindowInspector.getGlobalWindowViews().size() - 1);
                findEditTextByHint(top, "Kaina nuo (€)").setText("");
                findEditTextByHint(top, "Kaina iki (€)").setText("");
                findEditTextByHint(top, "Trukmė iki (min)").setText("0");
                clickTopButton("Taikyti filtrus");
            });
            assertEquals("Paslaugos trukmė turi būti teigiamas minučių skaičius", Screens.lastNotice);

            // Check rating > 5
            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> {
                View top = WindowInspector.getGlobalWindowViews().get(WindowInspector.getGlobalWindowViews().size() - 1);
                findEditTextByHint(top, "Trukmė iki (min)").setText("");
                findEditTextByHint(top, "Įvertinimas nuo (1–5)").setText("7");
                clickTopButton("Taikyti filtrus");
            });
            assertEquals("Įvertinimas turi būti nuo 1 iki 5", Screens.lastNotice);

            // Check availability date without time
            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> {
                View top = WindowInspector.getGlobalWindowViews().get(WindowInspector.getGlobalWindowViews().size() - 1);
                findEditTextByHint(top, "Įvertinimas nuo (1–5)").setText("");
                findFirstCheckBox(top).setChecked(true);
                findEditTextByHint(top, "Data * (YYYY-MM-DD)").setText("2026-12-02");
                clickTopButton("Taikyti filtrus");
            });
            assertEquals("Nurodykite datą ir laiką", Screens.lastNotice);

            // Check invalid date/time format
            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> {
                View top = WindowInspector.getGlobalWindowViews().get(WindowInspector.getGlobalWindowViews().size() - 1);
                findEditTextByHint(top, "Data * (YYYY-MM-DD)").setText("2026-99-99");
                findEditTextByHint(top, "Laikas * (HH:mm)").setText("10:00");
                clickTopButton("Taikyti filtrus");
            });
            assertEquals("Neteisingas datos (YYYY-MM-DD) arba laiko (HH:mm) formatas", Screens.lastNotice);

            // Clear & apply filters dialog to close it
            clientScenario.onActivity(activity -> {
                clickTopButton("Išvalyti");
                clickTopButton("Taikyti filtrus");
            });
            waitForButtonContaining(clientScenario, "Šunų vedžiojimas parke", 5000);

            // Open Sort dialog -> choose Atstumas -> opens Location dialog -> check city required & GPS validation
            clientScenario.onActivity(activity -> findClickableContaining(activity.getWindow().getDecorView(), "Kaina ↑").performClick());
            waitForCondition(() -> {
                AtomicReference<Boolean> found = new AtomicReference<>(false);
                InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                    List<View> roots = WindowInspector.getGlobalWindowViews();
                    if (!roots.isEmpty() && findClickableContaining(roots.get(roots.size() - 1), "Atstumas") != null) {
                        found.set(true);
                    }
                });
                return found.get();
            }, 3000);
            clientScenario.onActivity(activity -> {
                View top = WindowInspector.getGlobalWindowViews().get(WindowInspector.getGlobalWindowViews().size() - 1);
                findClickableContaining(top, "Atstumas").performClick();
            });
            waitForTopButton("Taikyti", 3000);

            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> clickTopButton("Taikyti"));
            assertEquals("Pasirinkite pradžios miestą", Screens.lastNotice);

            Screens.lastNotice = "";
            clientScenario.onActivity(activity -> {
                View top = WindowInspector.getGlobalWindowViews().get(WindowInspector.getGlobalWindowViews().size() - 1);
                Spinner citySpinner = findSpinnerByContentDescription(top, "Miestas *");
                assertNotNull(citySpinner);
                citySpinner.setSelection(citySpinner.getCount() - 1); // "Tikslios koordinatės (GPS)"
                findEditTextByHint(top, "Atstumas iki (km)").setText("10");
                clickTopButton("Taikyti");
            });
            assertEquals("Atstumo paieškai nurodykite teisingą platumą ir ilgumą", Screens.lastNotice);

            clientScenario.onActivity(activity -> clickTopButton("Atšaukti"));
            waitForButtonContaining(clientScenario, "Šunų vedžiojimas parke", 5000);

            // Go back to Home and verify CompanyAdapter + ListView
            clientScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "← Atgal").performClick());
            waitForButton(clientScenario, "Įmonės ir vieši komentarai", 5000);
            clientScenario.onActivity(activity -> findClickable(activity.getWindow().getDecorView(), "Įmonės ir vieši komentarai").performClick());

            waitForCondition(() -> {
                AtomicReference<Boolean> ready = new AtomicReference<>(false);
                clientScenario.onActivity(activity -> {
                    ListView lv = activity.findViewById(R.id.companyList);
                    if (lv != null && lv.getAdapter() instanceof CompanyAdapter && lv.getAdapter().getCount() >= 3) {
                        ready.set(true);
                    }
                });
                return ready.get();
            }, 5000);

            clientScenario.onActivity(activity -> {
                ListView lv = activity.findViewById(R.id.companyList);
                CompanyAdapter adapter = (CompanyAdapter) lv.getAdapter();
                Company first = adapter.getItem(0);
                assertNotNull(first);
                assertEquals("Vilniaus gyvūnų priežiūra", first.getName());
                View row = adapter.getView(0, null, lv);
                assertEquals("Vilniaus gyvūnų priežiūra", ((TextView) row.findViewById(R.id.companyName)).getText().toString());
                assertEquals("Kodas: #1", ((TextView) row.findViewById(R.id.companyCode)).getText().toString());
            });
        }

        // 6. Test Lecturer's ServicesActivity receiving company_id = 1 via Intent and filtering company services
        Intent companyServicesIntent = new Intent(context, ServicesActivity.class);
        companyServicesIntent.putExtra("company_id", 1);
        try (ActivityScenario<ServicesActivity> servicesScenario = ActivityScenario.launch(companyServicesIntent)) {
            waitForButtonContaining(servicesScenario, "Šunų vedžiojimas parke", 5000);
            servicesScenario.onActivity(activity -> {
                assertNotNull(findClickableContaining(activity.getWindow().getDecorView(), "Vieši komentarai ir klausimai"));
            });
        }

        // 7. Test PublicComment empty check & creation via WorkspaceActivity initial_route="comments"
        Intent commentsIntent = new Intent(context, WorkspaceActivity.class);
        commentsIntent.putExtra("initial_route", "comments");
        commentsIntent.putExtra("initial_arg", "1");
        try (ActivityScenario<WorkspaceActivity> commentScenario = ActivityScenario.launch(commentsIntent)) {
            waitForButton(commentScenario, "+ Klausimas ar komentaras", 5000);

            // Empty comment check
            Screens.lastNotice = "";
            commentScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "+ Klausimas ar komentaras").performClick());
            waitForTopButton("Išsaugoti", 3000);
            commentScenario.onActivity(activity -> clickTopButton("Išsaugoti"));
            waitForCondition(() -> !Screens.lastNotice.isEmpty(), 3000);
            assertEquals("Užpildykite visus laukus", Screens.lastNotice);

            // Dialog stays open on empty comment check — enter text directly and save
            Screens.lastNotice = "";
            commentScenario.onActivity(activity -> {
                findTopWindowEditTexts().get(0).setText("Ar turite laisvų vietų gruodžio 2 d. ryte?");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> "Išsaugota".equals(Screens.lastNotice), 5000);
            waitForButtonContaining(commentScenario, "Ar turite laisvų vietų gruodžio 2 d. ryte?", 5000);
        }

        try (ActivityScenario<WorkspaceActivity> profiles = ActivityScenario.launch(WorkspaceActivity.class)) {
            waitForButton(profiles, "Prižiūrėtojai", 5000);
            profiles.onActivity(a -> findClickable(a.getWindow().getDecorView(), "Prižiūrėtojai").performClick());
            JSONObject provider = syncObject(api, "GET", "/api/providers/3", null);
            String name = provider.getString("firstName") + " " + provider.getString("lastName");
            waitForButtonContaining(profiles, name, 5000);
            profiles.onActivity(a -> findClickableContaining(a.getWindow().getDecorView(), name).performClick());
            waitForButton(profiles, "Vieši klausimai ir komentarai", 5000);
            profiles.onActivity(a -> findButton(a.getWindow().getDecorView(), "Vieši klausimai ir komentarai").performClick());
            waitForButton(profiles, "+ Klausimas ar komentaras", 5000);
            profiles.onActivity(a -> findButton(a.getWindow().getDecorView(), "+ Klausimas ar komentaras").performClick());
            waitForTopButton("Išsaugoti", 3000);
            String question = "Individualaus prižiūrėtojo klausimas " + System.currentTimeMillis();
            profiles.onActivity(a -> {
                findTopWindowEditTexts().get(0).setText(question);
                clickTopButton("Išsaugoti");
            });
            waitForButtonContaining(profiles, question, 5000);
            profiles.recreate();
            waitForButtonContaining(profiles, question, 5000);
        }

        // Add reply to the newly created comment
        org.json.JSONArray commentsArr = syncList(api, "/api/companies/1/comments");
        int lastCommentId = commentsArr.optJSONObject(commentsArr.length() - 1).optInt("id");
        JSONObject replyComment = syncObject(api, "POST", "/api/companies/1/comments",
                Api.json("body", "Domina šunų vedžiojimas 10:00 val.", "parentId", lastCommentId));
        assertTrue(replyComment.optInt("id") > 0);

        // Lookup newly created Pet "Reksas"
        org.json.JSONArray myPets = syncList(api, "/api/pets");
        int petId = myPets.optJSONObject(0).optInt("id");
        assertTrue(petId > 0);

        // 8. Check booking outside working hours (22:00) is rejected, then book valid slot 10:00 on future test date
        String bookingDateStr = LocalDate.now().plusDays(10).toString();
        String outsideHoursError = syncError(api, "POST", "/api/reservations",
                Api.json("date", bookingDateStr, "time", "22:00", "petId", petId, "serviceId", 1, "employeeId", 3));
        assertNotNull("Booking outside schedule must be rejected", outsideHoursError);

        JSONObject reservation = syncObject(api, "POST", "/api/reservations",
                Api.json("date", bookingDateStr, "time", "10:00", "petId", petId, "serviceId", 1, "employeeId", 3));
        int reservationId = reservation.optInt("id");
        assertTrue(reservationId > 0);

        // 9. Send chat Message via WorkspaceActivity messages UI dialog
        Intent messagesIntent = new Intent(context, WorkspaceActivity.class);
        messagesIntent.putExtra("initial_route", "messages");
        messagesIntent.putExtra("initial_arg", reservation.toString());
        try (ActivityScenario<WorkspaceActivity> msgScenario = ActivityScenario.launch(messagesIntent)) {
            waitForButton(msgScenario, "+ Siųsti žinutę", 5000);
            Screens.lastNotice = "";
            msgScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "+ Siųsti žinutę").performClick());
            waitForTopButton("Išsaugoti", 3000);
            msgScenario.onActivity(activity -> {
                List<EditText> edits = findTopWindowEditTexts();
                edits.get(0).setText("Atvykimas 10:00");
                edits.get(1).setText("Sveiki, atvesiu Reksą sutartu laiku!");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> "Išsaugota".equals(Screens.lastNotice), 5000);
        }

        // 10. Employee care execution via UI dialogs: confirm -> start -> CareLog checks & save -> Incident dialog -> Dog Photo upload -> finish
        api.token(empToken);
        syncAction(api, "POST", "/api/reservations/" + reservationId + "/status", Api.json("status", "CONFIRMED"));
        syncAction(api, "POST", "/api/reservations/" + reservationId + "/care/start", null);
        JSONObject inProgressRes = syncObject(api, "GET", "/api/reservations/" + reservationId, null);

        Intent careIntent = new Intent(context, WorkspaceActivity.class);
        careIntent.putExtra("initial_route", "care");
        careIntent.putExtra("initial_arg", inProgressRes.toString());
        try (ActivityScenario<WorkspaceActivity> careScenario = ActivityScenario.launch(careIntent)) {
            waitForButton(careScenario, "Įrašyti atliktus veiksmus", 5000);

            // 10a. Empty care actions check
            Screens.lastNotice = "";
            careScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "Įrašyti atliktus veiksmus").performClick());
            waitForTopButton("Išsaugoti", 3000);
            careScenario.onActivity(activity -> {
                List<EditText> edits = findTopWindowEditTexts();
                edits.get(0).setText("");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> !Screens.lastNotice.isEmpty(), 3000);
            assertEquals("Įrašykite atliktus veiksmus", Screens.lastNotice);

            // 10b. Dialog stays open after empty check — test negative distance
            Screens.lastNotice = "";
            careScenario.onActivity(activity -> {
                List<EditText> edits = findTopWindowEditTexts();
                edits.get(0).setText("Pavedžiotas Vingio parke");
                edits.get(1).setText("-3.5");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> !Screens.lastNotice.isEmpty(), 3000);
            assertEquals("Neteisingas atstumas", Screens.lastNotice);

            // 10c. Dialog stays open with typed actions preserved — fix distance and save CareLog
            Screens.lastNotice = "";
            careScenario.onActivity(activity -> {
                List<EditText> edits = findTopWindowEditTexts();
                edits.get(0).setText("Pavedžiotas Vingio parke 20 min, pagirdytas ir pamaitintas");
                edits.get(1).setText("2.8");
                CheckBox fedBox = findTopWindowCheckBox();
                if (fedBox != null) fedBox.setChecked(true);
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> "Išsaugota".equals(Screens.lastNotice), 5000);

            // 10d. Register Incident via UI dialog
            Screens.lastNotice = "";
            careScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "Užregistruoti incidentą").performClick());
            waitForTopButton("Išsaugoti", 3000);
            careScenario.onActivity(activity -> {
                findTopWindowEditTexts().get(0).setText("Trumpai sulojo ant dviračio, greitai nurimo.");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> "Išsaugota".equals(Screens.lastNotice), 5000);
        }

        // 10e. Upload a realistic illustrated Beagle dog PNG photo
        File dogPhotoFile = createDogIllustrationPng(context);
        CountDownLatch uploadLatch = new CountDownLatch(1);
        AtomicReference<Exception> uploadErr = new AtomicReference<>();
        api.upload(context, "/api/reservations/" + reservationId + "/care/photos", Uri.fromFile(dogPhotoFile), (val, err) -> {
            uploadErr.set(err);
            uploadLatch.countDown();
        });
        assertTrue(uploadLatch.await(10, TimeUnit.SECONDS));
        assertNull(uploadErr.get());

        // Finish care -> COMPLETED
        syncAction(api, "POST", "/api/reservations/" + reservationId + "/care/finish", null);
        JSONObject completedRes = syncObject(api, "GET", "/api/reservations/" + reservationId, null);

        // 10f. Verify HCI/ŽKS Care Report screen renders human-friendly timestamps (NO 'T') and color-blind-safe Lithuanian status (NO '(COMPLETED)')
        api.token(clientToken);
        Intent completedCareIntent = new Intent(context, WorkspaceActivity.class);
        completedCareIntent.putExtra("initial_route", "care");
        completedCareIntent.putExtra("initial_arg", completedRes.toString());
        try (ActivityScenario<WorkspaceActivity> reportScenario = ActivityScenario.launch(completedCareIntent)) {
            waitForButtonContaining(reportScenario, "Peržiūrėti nuotrauką 1", 5000);
            reportScenario.onActivity(activity -> {
                String rendered = collectAllText(activity.getWindow().getDecorView());
                assertTrue("Expected color-blind-safe Lithuanian status badge", rendered.contains("★ Užbaigta"));
                assertFalse("Raw English enum code must not appear in UI", rendered.contains("(COMPLETED)"));
                assertFalse("Raw ISO-8601 'T' timestamp must not appear in UI: " + rendered,
                        rendered.matches("(?s).*\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}.*"));
                assertTrue("Expected clean human-readable timestamp yyyy-MM-dd HH:mm",
                        rendered.matches("(?s).*\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}.*"));
            });
        }

        // 11. Client Review UI checks (rating out of 1..5, valid 5-star review, and 409 duplicate check)
        api.token(clientToken);
        Intent reviewsIntent = new Intent(context, WorkspaceActivity.class);
        reviewsIntent.putExtra("initial_route", "reviews");
        reviewsIntent.putExtra("initial_arg", completedRes.toString());
        try (ActivityScenario<WorkspaceActivity> revScenario = ActivityScenario.launch(reviewsIntent)) {
            waitForButton(revScenario, "+ Palikti atsiliepimą", 5000);

            // Rating 9 (> 5) check
            Screens.lastNotice = "";
            revScenario.onActivity(activity -> findButton(activity.getWindow().getDecorView(), "+ Palikti atsiliepimą").performClick());
            waitForTopListView(3000);
            revScenario.onActivity(activity -> clickFirstListItemInTopWindow()); // "Prižiūrėtojas"
            waitForTopButton("Išsaugoti", 3000);
            revScenario.onActivity(activity -> {
                List<EditText> edits = findTopWindowEditTexts();
                edits.get(0).setText("9");
                edits.get(1).setText("Per didelis balas");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> !Screens.lastNotice.isEmpty(), 3000);
            assertEquals("Įveskite įvertinimą nuo 1 iki 5", Screens.lastNotice);

            // Dialog stays open after rating=9 check — correct rating to 5 and save
            Screens.lastNotice = "";
            revScenario.onActivity(activity -> {
                List<EditText> edits = findTopWindowEditTexts();
                edits.get(0).setText("5");
                edits.get(1).setText("Puiki priežiūra, Reksas grįžo laimingas ir sotus!");
                clickTopButton("Išsaugoti");
            });
            waitForCondition(() -> "Išsaugota".equals(Screens.lastNotice), 5000);
        }

        // Duplicate review rejected by server (HTTP 409)
        String dupReviewErr = syncError(api, "POST", "/api/reservations/" + reservationId + "/reviews",
                Api.json("rating", 4, "comment", "Antras bandymas", "targetUserId", 3));
        assertNotNull(dupReviewErr);
        assertTrue(dupReviewErr.contains("409"));
    }

    private static File createDogIllustrationPng(Context context) throws Exception {
        File file = new File(context.getCacheDir(), "reksas_dog_photo.png");
        Bitmap bmp = Bitmap.createBitmap(480, 360, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Sky & park grass
        p.setColor(Color.rgb(214, 238, 252));
        c.drawRect(0, 0, 480, 240, p);
        p.setColor(Color.rgb(142, 198, 128));
        c.drawRect(0, 240, 480, 360, p);

        // Body
        p.setColor(Color.rgb(208, 152, 92));
        c.drawOval(new RectF(150, 200, 330, 325), p);

        // Floppy Beagle ears
        p.setColor(Color.rgb(122, 74, 38));
        c.drawOval(new RectF(130, 95, 195, 220), p);
        c.drawOval(new RectF(285, 95, 350, 220), p);

        // Head
        p.setColor(Color.rgb(224, 172, 112));
        c.drawCircle(240, 145, 72, p);

        // White muzzle blaze
        p.setColor(Color.rgb(250, 244, 234));
        c.drawOval(new RectF(205, 135, 275, 205), p);

        // Eyes & nose
        p.setColor(Color.rgb(36, 26, 20));
        c.drawCircle(214, 132, 8, p);
        c.drawCircle(266, 132, 8, p);
        c.drawOval(new RectF(226, 154, 254, 174), p);

        // Red collar
        p.setColor(Color.rgb(198, 52, 46));
        c.drawRoundRect(new RectF(188, 206, 292, 224), 8, 8, p);

        try (FileOutputStream out = new FileOutputStream(file)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return file;
    }

    private static String syncLogin(Api api, SessionManager sessionManager, String username, String password) throws Exception {
        JSONObject res = syncObject(api, "POST", "/api/auth/login", Api.json("username", username, "password", password));
        JSONObject user = res.optJSONObject("user");
        if (user != null) {
            assertTrue("SessionManager must persist logged-in user", sessionManager.saveUser(user.toString()));
        }
        return res.optString("token");
    }

    private static JSONObject syncObject(Api api, String method, String path, JSONObject body) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<JSONObject> result = new AtomicReference<>();
        AtomicReference<Exception> error = new AtomicReference<>();
        api.object(method, path, body, (val, err) -> {
            result.set(val);
            error.set(err);
            latch.countDown();
        });
        assertTrue("Timeout waiting for " + method + " " + path, latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) throw error.get();
        return result.get();
    }

    private static org.json.JSONArray syncList(Api api, String path) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<org.json.JSONArray> result = new AtomicReference<>();
        AtomicReference<Exception> error = new AtomicReference<>();
        api.list(path, (val, err) -> {
            result.set(val);
            error.set(err);
            latch.countDown();
        });
        assertTrue("Timeout waiting for GET " + path, latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) throw error.get();
        return result.get();
    }

    private static void syncAction(Api api, String method, String path, JSONObject body) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Exception> error = new AtomicReference<>();
        api.action(method, path, body, (val, err) -> {
            error.set(err);
            latch.countDown();
        });
        assertTrue("Timeout waiting for " + method + " " + path, latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) throw error.get();
    }

    private static String syncError(Api api, String method, String path, JSONObject body) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Exception> error = new AtomicReference<>();
        api.object(method, path, body, (val, err) -> {
            error.set(err);
            latch.countDown();
        });
        assertTrue("Timeout waiting for " + method + " " + path, latch.await(10, TimeUnit.SECONDS));
        return error.get() != null ? error.get().getMessage() : null;
    }

    private static void waitForButton(ActivityScenario<? extends Activity> scenario, String text, long timeoutMs) throws Exception {
        waitForCondition(() -> {
            AtomicReference<Boolean> found = new AtomicReference<>(false);
            scenario.onActivity(activity -> {
                if (findClickable(activity.getWindow().getDecorView(), text) != null) found.set(true);
            });
            return found.get();
        }, timeoutMs);
    }

    private static void waitForButtonContaining(ActivityScenario<? extends Activity> scenario, String substring, long timeoutMs) throws Exception {
        waitForCondition(() -> {
            AtomicReference<Boolean> found = new AtomicReference<>(false);
            scenario.onActivity(activity -> {
                if (findClickableContaining(activity.getWindow().getDecorView(), substring) != null) found.set(true);
            });
            return found.get();
        }, timeoutMs);
    }

    private static void waitForTopButton(String text, long timeoutMs) throws Exception {
        waitForCondition(() -> {
            AtomicReference<Boolean> found = new AtomicReference<>(false);
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                List<View> roots = WindowInspector.getGlobalWindowViews();
                for (int i = roots.size() - 1; i >= 0; i--) {
                    if (findButton(roots.get(i), text) != null) {
                        found.set(true);
                        break;
                    }
                }
            });
            return found.get();
        }, timeoutMs);
    }

    private static void waitForTopListView(long timeoutMs) throws Exception {
        waitForCondition(() -> {
            AtomicReference<Boolean> found = new AtomicReference<>(false);
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                List<View> roots = WindowInspector.getGlobalWindowViews();
                if (!roots.isEmpty() && findFirstListView(roots.get(roots.size() - 1)) != null) {
                    found.set(true);
                }
            });
            return found.get();
        }, timeoutMs);
    }

    private static void clickTopButton(String text) {
        List<View> roots = WindowInspector.getGlobalWindowViews();
        for (int i = roots.size() - 1; i >= 0; i--) {
            Button b = findButton(roots.get(i), text);
            if (b != null) {
                b.performClick();
                return;
            }
        }
    }

    private static List<EditText> findTopWindowEditTexts() {
        List<View> roots = WindowInspector.getGlobalWindowViews();
        if (roots.isEmpty()) return new ArrayList<>();
        return findEditTexts(roots.get(roots.size() - 1));
    }

    private static CheckBox findTopWindowCheckBox() {
        List<View> roots = WindowInspector.getGlobalWindowViews();
        if (roots.isEmpty()) return null;
        return findFirstCheckBox(roots.get(roots.size() - 1));
    }

    private static void clickFirstListItemInTopWindow() {
        List<View> roots = WindowInspector.getGlobalWindowViews();
        if (roots.isEmpty()) return;
        ListView lv = findFirstListView(roots.get(roots.size() - 1));
        if (lv != null && lv.getAdapter() != null && lv.getAdapter().getCount() > 0) {
            View child = lv.getChildAt(0) != null ? lv.getChildAt(0) : lv.getAdapter().getView(0, null, lv);
            lv.performItemClick(child, 0, lv.getAdapter().getItemId(0));
        }
    }

    private static void waitForCondition(java.util.concurrent.Callable<Boolean> condition, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(condition.call())) return;
            Thread.sleep(150);
        }
        assertTrue("Condition timed out after " + timeoutMs + " ms", condition.call());
    }

    private static View findClickable(View root, String text) {
        if (root instanceof Button) {
            Button b = (Button) root;
            if (b.getText() != null && b.getText().toString().equalsIgnoreCase(text)) return b;
        } else if (root instanceof ViewGroup && root.isClickable()) {
            if (containsExactText(root, text)) return root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View found = findClickable(vg.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static View findClickableContaining(View root, String sub) {
        if (root instanceof Button) {
            Button b = (Button) root;
            if (b.getText() != null && b.getText().toString().toLowerCase(java.util.Locale.ROOT)
                    .contains(sub.toLowerCase(java.util.Locale.ROOT))) return b;
        } else if (root instanceof ViewGroup && root.isClickable()) {
            if (containsSubstringText(root, sub)) return root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View found = findClickableContaining(vg.getChildAt(i), sub);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static boolean containsExactText(View root, String text) {
        if (root instanceof TextView) {
            CharSequence cs = ((TextView) root).getText();
            if (cs != null && cs.toString().equalsIgnoreCase(text)) return true;
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                if (containsExactText(vg.getChildAt(i), text)) return true;
            }
        }
        return false;
    }

    private static boolean containsSubstringText(View root, String sub) {
        String lower = sub.toLowerCase(java.util.Locale.ROOT);
        if (root instanceof TextView) {
            CharSequence cs = ((TextView) root).getText();
            if (cs != null && cs.toString().toLowerCase(java.util.Locale.ROOT).contains(lower)) return true;
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                if (containsSubstringText(vg.getChildAt(i), sub)) return true;
            }
        }
        return false;
    }

    private static String collectAllText(View root) {
        StringBuilder sb = new StringBuilder();
        collectTextRecursive(root, sb);
        return sb.toString();
    }

    private static void collectTextRecursive(View root, StringBuilder out) {
        if (root instanceof TextView) {
            CharSequence cs = ((TextView) root).getText();
            if (cs != null && cs.length() > 0) {
                if (out.length() > 0) out.append('\n');
                out.append(cs);
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) collectTextRecursive(vg.getChildAt(i), out);
        }
    }

    private static Button findButton(View root, String text) {
        if (root instanceof Button) {
            Button b = (Button) root;
            if (b.getText() != null && b.getText().toString().equalsIgnoreCase(text)) return b;
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                Button found = findButton(vg.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static CheckBox findFirstCheckBox(View root) {
        if (root instanceof CheckBox) return (CheckBox) root;
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                CheckBox found = findFirstCheckBox(vg.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static ListView findFirstListView(View root) {
        if (root instanceof ListView) return (ListView) root;
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                ListView found = findFirstListView(vg.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static List<EditText> findEditTexts(View root) {
        List<EditText> list = new ArrayList<>();
        collectEditTexts(root, list);
        return list;
    }

    private static void collectEditTexts(View root, List<EditText> out) {
        if (root instanceof EditText) out.add((EditText) root);
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) collectEditTexts(vg.getChildAt(i), out);
        }
    }

    private static EditText findEditTextByHint(View root, String hint) {
        for (EditText et : findEditTexts(root)) {
            if (et.getHint() != null && et.getHint().toString().equals(hint)) return et;
        }
        return null;
    }

    private static Spinner findSpinnerByContentDescription(View root, String desc) {
        if (root instanceof Spinner) {
            CharSequence cd = root.getContentDescription();
            if (cd != null && cd.toString().equals(desc)) return (Spinner) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                Spinner found = findSpinnerByContentDescription(vg.getChildAt(i), desc);
                if (found != null) return found;
            }
        }
        return null;
    }
}
