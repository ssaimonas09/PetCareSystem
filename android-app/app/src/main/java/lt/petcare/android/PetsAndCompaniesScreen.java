package lt.petcare.android;

import android.app.AlertDialog;
import android.content.Intent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;

import lt.petcare.android.model.Company;
import static lt.petcare.android.PetCareLabels.*;

import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Handles pet management (CRUD) and company directory + threaded public comments screens. */
final class PetsAndCompaniesScreen {
    private final WorkspaceActivity host;

    PetsAndCompaniesScreen(WorkspaceActivity host) {
        this.host = host;
    }

    void pets() {
        host.screen("pets", "Mano augintiniai");
        LinearLayout page = host.page();
        Screens.button(page, "+ Pridėti augintinį", v -> petForm(null));
        Screens.sectionTitle(page, "AUGINTINIŲ SĄRAŠAS");
        LinearLayout listSlot = new LinearLayout(host);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(listSlot);
        Screens.loading(listSlot, "Kraunami augintiniai...");
        WorkspaceActivity.ScreenState petsScreen = host.currentScreen();
        host.list("/api/pets", items -> {
            listSlot.removeAllViews();
            if (items.length() == 0) {
                LinearLayout empty = Screens.card(listSlot);
                Screens.label(empty, "Augintinių dar nėra. Pridėkite pirmą augintinį, kad galėtumėte rezervuoti paslaugas.", false);
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject pet = items.optJSONObject(i);
                if (pet == null) continue;
                String breed = Screens.str(pet, "breed");
                String details = speciesLabel(Screens.str(pet, "species"))
                        + (breed.isEmpty() ? "" : " (" + breed + ")")
                        + "  •  " + sizeLabel(Screens.str(pet, "size"));
                String desc = Screens.str(pet, "description");
                String subtitle = details + (desc.isEmpty() ? "" : "\n" + desc);
                String petName = Screens.str(pet, "name");
                Screens.AvatarSlot avatar = Screens.petMenuCard(listSlot, speciesIcon(Screens.str(pet, "species")),
                        petName, subtitle, v -> petActions(pet));
                int petId = pet.optInt("id");
                avatar.setClick("Pakeisti " + petName + " nuotrauką",
                        v -> host.startPetPhotoPicker(petId));
                String photoUrl = Screens.str(pet, "photoUrl");
                if (!photoUrl.isEmpty()) {
                    host.api().bitmap(photoUrl, 256, (bitmap, err) -> {
                        if (err == null && bitmap != null && host.currentScreen() == petsScreen) {
                            avatar.setPhoto(bitmap);
                        }
                    });
                }
            }
        });
    }

    private void petActions(JSONObject pet) {
        int petId = pet.optInt("id");
        String path = "/api/pets/" + petId;
        String photoUrl = Screens.str(pet, "photoUrl");
        boolean hasPhoto = !photoUrl.isEmpty();
        String petName = Screens.str(pet, "name");
        List<String> options = new ArrayList<>();
        options.add(hasPhoto ? "📷 Pakeisti augintinio nuotrauką" : "📷 Pridėti augintinio nuotrauką");
        if (hasPhoto) {
            options.add("🖼 Peržiūrėti nuotrauką");
            options.add("Pašalinti nuotrauką");
        }
        options.add("Redaguoti");
        options.add("Ištrinti");
        new AlertDialog.Builder(host)
                .setTitle(petName)
                .setItems(options.toArray(new String[0]), (d, choice) -> {
                    String selected = options.get(choice);
                    if (selected.startsWith("📷")) host.startPetPhotoPicker(petId);
                    else if (selected.startsWith("🖼")) host.showPhoto(petName, photoUrl);
                    else if ("Pašalinti nuotrauką".equals(selected))
                        Screens.confirm(host, "Pašalinti augintinio nuotrauką?",
                                () -> host.changed("DELETE", path + "/photo", null, this::pets));
                    else if ("Redaguoti".equals(selected)) petForm(pet);
                    else Screens.confirm(host, "Ištrinti augintinį?", () -> host.changed("DELETE", path, null, this::pets));
                })
                .show();
    }

    private void petForm(JSONObject pet) {
        ScrollView scroll = new ScrollView(host);
        LinearLayout column = new LinearLayout(host);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 18);
        column.setPadding(pad, Screens.dp(host, 10), pad, Screens.dp(host, 4));
        scroll.addView(column);

        EditText nameInput = Screens.field(column, "Vardas", pet == null ? "" : Screens.str(pet, "name"));
        Spinner speciesSpinner = host.choice(column, "Rūšis", SPECIES_NAMES);
        if (pet != null) {
            for (int i = 0; i < SPECIES_CODES.length; i++) {
                if (SPECIES_CODES[i].equals(Screens.str(pet, "species"))) speciesSpinner.setSelection(i);
            }
        }
        EditText breedInput = Screens.field(column, "Veislė", pet == null ? "" : Screens.str(pet, "breed"));
        Spinner sizeSpinner = host.choice(column, "Dydis", SIZE_NAMES);
        if (pet != null) {
            for (int i = 0; i < SIZE_CODES.length; i++) {
                if (SIZE_CODES[i].equals(Screens.str(pet, "size"))) sizeSpinner.setSelection(i);
            }
        }
        EditText descInput = Screens.paragraph(column, "Aprašymas", pet == null ? "" : Screens.str(pet, "description"));

        AlertDialog dialog = new AlertDialog.Builder(host)
                .setTitle(pet == null ? "Naujas augintinis" : "Redaguoti augintinį")
                .setView(scroll)
                .setPositiveButton("Išsaugoti", null)
                .setNegativeButton("Atšaukti", null)
                .create();
        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String petName = nameInput.getText().toString().trim();
            if (petName.isEmpty()) {
                Screens.notice(host, "Įveskite augintinio vardą");
                return;
            }
            String species = SPECIES_CODES[Math.max(0, speciesSpinner.getSelectedItemPosition())];
            String size = SIZE_CODES[Math.max(0, sizeSpinner.getSelectedItemPosition())];
            JSONObject body = Api.json("name", petName, "species", species,
                    "breed", breedInput.getText().toString().trim(), "size", size,
                    "description", descInput.getText().toString().trim());
            dialog.dismiss();
            host.changed(pet == null ? "POST" : "PUT", pet == null ? "/api/pets" : "/api/pets/" + pet.optInt("id"), body, this::pets);
        }));
        dialog.show();
    }

    void companies() {
        host.screen("companies", "Įmonės");
        LinearLayout page = host.page();
        Screens.sectionTitle(page, "PASIRINKITE ĮMONĘ");
        LinearLayout loadingSlot = new LinearLayout(host);
        loadingSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(loadingSlot);
        Screens.loading(loadingSlot, "Kraunamos įmonės...");
        ListView companiesListView = new ListView(host);
        companiesListView.setId(R.id.companyList);
        companiesListView.setDivider(null);
        companiesListView.setDividerHeight(0);
        companiesListView.setSelector(android.R.color.transparent);
        page.addView(companiesListView);
        host.list("/api/companies", items -> {
            loadingSlot.removeAllViews();
            List<Company> companiesListFromJson = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                JSONObject c = items.optJSONObject(i);
                if (c != null) companiesListFromJson.add(Company.fromJson(c));
            }
            if (companiesListFromJson.isEmpty()) {
                LinearLayout empty = Screens.card(loadingSlot);
                Screens.label(empty, "Įmonių šiuo metu nėra.", false);
                return;
            }
            ListView companies = host.findViewById(R.id.companyList);
            if (companies == null) return;
            CompanyAdapter adapter = new CompanyAdapter(host, companiesListFromJson);
            companies.setAdapter(adapter);
            int totalHeight = 0;
            int widthSpec = View.MeasureSpec.makeMeasureSpec(
                    Math.max(1, host.getResources().getDisplayMetrics().widthPixels - Screens.dp(host, 36)),
                    View.MeasureSpec.EXACTLY);
            for (int i = 0; i < adapter.getCount(); i++) {
                View itemView = adapter.getView(i, null, companies);
                itemView.measure(widthSpec, View.MeasureSpec.UNSPECIFIED);
                totalHeight += itemView.getMeasuredHeight();
            }
            totalHeight += Screens.dp(host, 16);
            companies.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, totalHeight));
            long[] lastClick = {0L};
            companies.setOnItemClickListener((parent, view, position, id) -> {
                long now = System.currentTimeMillis();
                if (now - lastClick[0] < 500) return;
                lastClick[0] = now;
                Intent intent = new Intent(host, ServicesActivity.class);
                intent.putExtra("company_id", companiesListFromJson.get(position).getId());
                host.startActivity(intent);
            });
        });
    }

    void providers() {
        host.screen("providers", "Prižiūrėtojai");
        LinearLayout page = host.page();
        Screens.sectionTitle(page, "PRIŽIŪRĖTOJŲ SĄRAŠAS");
        LinearLayout listSlot = new LinearLayout(host);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(listSlot);
        Screens.loading(listSlot, "Kraunami prižiūrėtojai...");
        host.list("/api/providers", items -> {
            listSlot.removeAllViews();
            if (items.length() == 0) {
                LinearLayout empty = Screens.card(listSlot);
                Screens.label(empty, "Prižiūrėtojų šiuo metu nėra.", false);
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject provider = items.optJSONObject(i);
                if (provider == null) continue;
                String name = Screens.str(provider, "firstName") + " " + Screens.str(provider, "lastName");
                Screens.menuCard(listSlot, "🐾", name, Screens.str(provider, "description"),
                        v -> provider(provider.optInt("id")));
            }
        });
    }

    void provider(int id) {
        host.screen("provider", Integer.toString(id), "", "Prižiūrėtojo profilis");
        LinearLayout page = host.page();
        LinearLayout contentSlot = new LinearLayout(host);
        contentSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(contentSlot);
        Screens.loading(contentSlot, "Kraunamas profilis...");
        WorkspaceActivity.ScreenState requested = host.currentScreen();
        host.api().object("GET", "/api/providers/" + id, null, (provider, error) -> {
            if (requested != host.currentScreen()) return;
            if (error != null) { host.fail(error); return; }
            contentSlot.removeAllViews();
            String fullName = (Screens.str(provider, "firstName") + " " + Screens.str(provider, "lastName")).trim();
            String desc = Screens.str(provider, "description");
            String rating = provider.isNull("averageRating")
                    ? "Dar nėra įvertinimų"
                    : String.format(java.util.Locale.ROOT, "★ %.1f / 5.0 (%d atsiliep.)",
                    provider.optDouble("averageRating"), provider.optInt("reviewCount"));
            Screens.heroCard(contentSlot, "🐾 Gyvūnų prižiūrėtojas", fullName, desc.isEmpty() ? rating : desc);
            LinearLayout infoCard = Screens.card(contentSlot);
            Screens.sectionTitle(infoCard, "ĮVERTINIMAS");
            Screens.badge(infoCard, rating,
                    provider.isNull("averageRating") ? Screens.BG_CANVAS : Screens.SURFACE_AMBER,
                    provider.isNull("averageRating") ? Screens.TEXT_SECONDARY : Screens.TEXT_AMBER);
            Screens.button(contentSlot, "Vieši klausimai ir komentarai", v -> comments(id, true));
        });
    }

    void comments(int companyId) { comments(companyId, false); }

    void comments(int id, boolean individual) {
        String path = "/api/" + (individual ? "providers/" : "companies/") + id + "/comments";
        host.screen(individual ? "provider-comments" : "comments", Integer.toString(id), "", "Vieši komentarai");
        Runnable refresh = () -> comments(id, individual);
        LinearLayout page = host.page();
        Screens.button(page, "+ Klausimas ar komentaras", v -> commentForm(path, null, null, refresh));
        Screens.sectionTitle(page, "DISKUSIJA");
        LinearLayout listSlot = new LinearLayout(host);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(listSlot);
        Screens.loading(listSlot, "Kraunami komentarai...");
        host.list(path, items -> {
            listSlot.removeAllViews();
            if (items.length() == 0) {
                LinearLayout empty = Screens.card(listSlot);
                Screens.label(empty, "Komentarų dar nėra. Užduokite pirmą klausimą!", false);
                return;
            }
            // Build recursive tree order (DFS by parentId) so replies always appear directly beneath their parent
            java.util.LinkedHashMap<Integer, JSONObject> byId = new java.util.LinkedHashMap<>();
            java.util.LinkedHashMap<Integer, List<JSONObject>> children = new java.util.LinkedHashMap<>();
            List<JSONObject> roots = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                JSONObject c = items.optJSONObject(i);
                if (c != null) byId.put(c.optInt("id"), c);
            }
            for (JSONObject c : byId.values()) {
                int pid = c.isNull("parentId") ? 0 : c.optInt("parentId", 0);
                if (pid == 0 || !byId.containsKey(pid)) {
                    roots.add(c);
                } else {
                    children.computeIfAbsent(pid, k -> new ArrayList<>()).add(c);
                }
            }
            ArrayDeque<CommentRow> pending = new ArrayDeque<>();
            pushComments(pending, roots, 0);
            HashSet<Integer> rendered = new HashSet<>();
            while (!pending.isEmpty()) {
                CommentRow row = pending.pop();
                int commentId = row.comment.optInt("id");
                if (!rendered.add(commentId)) continue;
                renderComment(listSlot, path, refresh, row.comment, row.depth);
                List<JSONObject> replies = children.get(commentId);
                if (replies != null) pushComments(pending, replies, row.depth + 1);
            }
        });
    }

    private static final class CommentRow {
        final JSONObject comment;
        final int depth;
        CommentRow(JSONObject comment, int depth) { this.comment = comment; this.depth = depth; }
    }

    private static void pushComments(ArrayDeque<CommentRow> stack, List<JSONObject> comments, int depth) {
        for (int i = comments.size() - 1; i >= 0; i--) stack.push(new CommentRow(comments.get(i), depth));
    }

    private void renderComment(LinearLayout page, String path, Runnable refresh, JSONObject comment, int depth) {
        String prefix = depth > 0 ? "↳ " : "";
        boolean deleted = comment.optBoolean("deleted");
        boolean edited = !Screens.str(comment, "editedAt").isEmpty();
        String author = Screens.str(comment, "authorName");
        String time = Screens.formatDateTime(Screens.str(comment, "createdAt"));
        String header = (author.isEmpty() ? "" : (author + " • ")) + time + (edited && !deleted ? " • redaguota" : "");
        String bodyText = deleted ? "[Pašalintas komentaras]" : Screens.str(comment, "body");
        String display = prefix + bodyText + (header.isEmpty() ? "" : ("\n" + header));
        int fill = deleted ? Screens.BG_CANVAS : (depth > 0 ? Screens.SURFACE_MINT : Screens.SURFACE_CARD);
        int border = depth > 0 ? 0xFFB8DCCB : Screens.BORDER_SOFT;
        int textColor = deleted ? Screens.TEXT_HINT : Screens.TEXT_PRIMARY;
        Screens.tintedCardButton(page, display, fill, border, textColor, Math.min(depth, 5) * 14,
                deleted ? null : v -> commentActions(path, refresh, comment));

    }

    private void commentActions(String path, Runnable refresh, JSONObject comment) {
        if (comment.optBoolean("deleted")) return;
        List<String> options = new ArrayList<>();
        options.add("Atsakyti");
        if (comment.optInt("authorId") == host.myId()) options.add("Redaguoti");
        new AlertDialog.Builder(host)
                .setItems(options.toArray(new String[0]), (d, index) -> {
                    if (index == 0) commentForm(path, comment.optInt("id"), null, refresh);
                    else commentForm(path, null, comment, refresh);
                })
                .show();
    }

    private void commentForm(String path, Integer parentId, JSONObject current, Runnable refresh) {
        host.form(current == null ? "Komentaras" : "Redaguoti komentarą",
                new String[]{"Tekstas"},
                new String[]{current == null ? "" : Screens.str(current, "body")},
                a -> {
                    JSONObject body = Api.json("body", a[0]);
                    if (parentId != null) try { body.put("parentId", parentId); } catch (Exception ignored) {}
                    host.changed(current == null ? "POST" : "PUT",
                            current == null ? path : path + "/" + current.optInt("id"), body, refresh);
                });
    }
}
