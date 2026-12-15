package lt.petcare.android;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import org.json.JSONObject;

import java.util.Locale;

/** Displays a selected company's profile, rating, services, and comments (receives company_id via Intent). */
public class ServicesActivity extends Activity {
    private Api api;
    private SessionManager sessionManager;
    private int companyId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        api = new Api(this);
        sessionManager = new SessionManager(this);

        if (api.token().isEmpty() || !sessionManager.isLoggedIn()) {
            openLogin();
            return;
        }
        companyId = getIntent().getIntExtra("company_id", 0);
        if (companyId <= 0) {
            Screens.toast(this, "Įmonė nepasirinkta");
            finish();
            return;
        }

        LinearLayout page = Screens.subpage(this, "Įmonės profilis", this::finish);

        LinearLayout companyHeader = new LinearLayout(this);
        companyHeader.setOrientation(LinearLayout.VERTICAL);
        page.addView(companyHeader);
        Screens.loading(companyHeader, "Kraunama įmonės informacija...");

        LinearLayout ratingSlot = new LinearLayout(this);
        ratingSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(ratingSlot);

        Screens.secondaryButton(page, "💬 Vieši komentarai ir klausimai", v -> {
            Intent intent = new Intent(ServicesActivity.this, WorkspaceActivity.class);
            intent.putExtra("initial_route", "comments");
            intent.putExtra("initial_arg", Integer.toString(companyId));
            startActivity(intent);
        });

        Screens.sectionTitle(page, "TEIKIAMOS PASLAUGOS");
        LinearLayout servicesContainer = new LinearLayout(this);
        servicesContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(servicesContainer);
        Screens.loading(servicesContainer, "Kraunamos paslaugos...");

        api.object("GET", "/api/companies/" + companyId, null, (company, err) -> {
            companyHeader.removeAllViews();
            if (err != null) {
                handleError(err);
                return;
            }
            String city = Screens.str(company, "city");
            String addr = Screens.str(company, "address");
            String desc = Screens.str(company, "description");
            String location = city + (addr.isEmpty() ? "" : (city.isEmpty() ? addr : " • " + addr));
            String subtitle = location + (desc.isEmpty() ? "" : (location.isEmpty() ? desc : "\n" + desc));
            Screens.heroCard(companyHeader, "🏢 Paslaugų teikėjas", Screens.str(company, "name"), subtitle);
        });

        api.object("GET", "/api/ratings/companies/" + companyId, null, (rating, err) -> {
            if (err != null || rating == null) return;
            ratingSlot.removeAllViews();
            int count = rating.optInt("count", 0);
            if (count > 0 && !rating.isNull("average")) {
                String avg = String.format(Locale.ROOT, "%.1f", rating.optDouble("average"));
                int mod100 = Math.abs(count) % 100;
                int mod10 = Math.abs(count) % 10;
                String suffix = (mod100 >= 11 && mod100 <= 19) ? "atsiliepimų"
                        : (mod10 == 1 ? "atsiliepimas" : (mod10 >= 2 && mod10 <= 9 ? "atsiliepimai" : "atsiliepimų"));
                Screens.badge(ratingSlot, "★ " + avg + " / 5.0  •  " + count + " " + suffix,
                        Screens.SURFACE_AMBER, Screens.TEXT_AMBER);
            } else {
                Screens.badge(ratingSlot, "★ Įvertinimų dar nėra", Screens.SURFACE_MINT, Screens.BRAND_PRIMARY);
            }
        });

        api.list("/api/services?active=true&companyId=" + companyId, (items, err) -> {
            servicesContainer.removeAllViews();
            if (err != null) {
                handleError(err);
                return;
            }
            if (items.length() == 0) {
                LinearLayout empty = Screens.card(servicesContainer);
                Screens.label(empty, "Ši įmonė šiuo metu aktyvių paslaugų neturi.", false);
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject service = items.optJSONObject(i);
                if (service == null) continue;
                String ratingText = service.isNull("averageRating") ? "Nauja paslauga"
                        : "★ " + String.format(Locale.ROOT, "%.1f", service.optDouble("averageRating"));
                String subtitle = String.format(Locale.ROOT, "%.2f €", service.optDouble("price"))
                        + "  •  " + service.optInt("durationMinutes") + " min  •  " + ratingText;
                Screens.menuCard(servicesContainer, "🐾", service.optString("name"), subtitle, v -> {
                    Intent intent = new Intent(ServicesActivity.this, WorkspaceActivity.class);
                    intent.putExtra("initial_route", "service");
                    intent.putExtra("initial_arg", service.toString());
                    startActivity(intent);
                });
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (api != null && (api.token().isEmpty() || !sessionManager.isLoggedIn())) {
            openLogin();
        }
    }

    private void handleError(Exception error) {
        if (error.getMessage() != null && error.getMessage().startsWith("HTTP 401")) {
            api.clear();
            sessionManager.clearSession();
            Screens.toast(this, "Sesija pasibaigė – prisijunkite iš naujo");
            openLogin();
            return;
        }
        Screens.error(this, error);
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
