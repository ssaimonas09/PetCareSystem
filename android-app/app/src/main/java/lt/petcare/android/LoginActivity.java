package lt.petcare.android;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONObject;

public class LoginActivity extends Activity {
    private Api api;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        api = new Api(this);
        sessionManager = new SessionManager(this);

        if (!api.token().isEmpty() && sessionManager.isLoggedIn()) {
            openWorkspace();
            return;
        }

        LinearLayout page = Screens.page(this, null);
        Screens.heroCard(
                page,
                "🐾 PetCare",
                "Sveiki sugrįžę",
                "Prisijunkite kaip gyvūno savininkas arba prižiūrėtojas, kad galėtumėte patogiai valdyti paslaugas ir rezervacijas."
        );

        LinearLayout formCard = Screens.card(page);
        Screens.sectionTitle(formCard, "PRISIJUNGIMAS");
        EditText username = Screens.field(formCard, "Vartotojo vardas", "");
        EditText password = Screens.field(formCard, "Slaptažodis", "");
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        Button loginButton = Screens.button(formCard, "Prisijungti", v -> {
            if (username.getText().toString().trim().isEmpty() || password.getText().length() == 0) {
                Screens.notice(this, "Įveskite vardą ir slaptažodį");
                return;
            }
            EditText addressField = findViewById(android.R.id.edit);
            String server = addressField != null ? addressField.getText().toString().trim() : api.baseUrl();
            try {
                api.baseUrl(server);
            } catch (IllegalArgumentException badUrl) {
                Screens.notice(this, badUrl.getMessage());
                return;
            }
            Button btn = (Button) v;
            btn.setEnabled(false);
            btn.setText("Jungiamasi...");
            api.object("POST", "/api/auth/login",
                    Api.json("username", username.getText().toString().trim(), "password", password.getText().toString()),
                    (response, error) -> {
                        if (error != null) {
                            btn.setEnabled(true);
                            btn.setText("Prisijungti");
                            Screens.error(this, error);
                            return;
                        }
                        String token = Screens.str(response, "token");
                        if (token.isEmpty()) {
                            btn.setEnabled(true);
                            btn.setText("Prisijungti");
                            Screens.notice(this, getString(R.string.login_failed));
                            return;
                        }
                        JSONObject user = response.optJSONObject("user");
                        String role = Screens.str(user, "role");
                        if (!Api.isMobileRoleAllowed(role)) {
                            api.clear();
                            sessionManager.clearSession();
                            api.revokeToken(token);
                            btn.setEnabled(true);
                            btn.setText("Prisijungti");
                            Screens.notice(this, "Mobilioji programėlė skirta klientams ir prižiūrėtojams. Administratoriai ir įmonių vadovai jungiasi per darbalaukio programą.");
                            return;
                        }
                        if (user == null || !sessionManager.saveUser(user.toString())) {
                            btn.setEnabled(true);
                            btn.setText("Prisijungti");
                            Screens.notice(this, getString(R.string.login_failed));
                            return;
                        }
                        api.token(token);
                        openWorkspace();
                    });
        });

        Screens.secondaryButton(formCard, "Sukurti kliento paskyrą",
                v -> startActivity(new Intent(this, Registration.class)));

        // Technical server settings are tucked behind a clean expandable toggle (ŽKS: hide system internals from regular users).
        LinearLayout serverCard = Screens.card(page);
        serverCard.setVisibility(View.GONE);
        Screens.sectionTitle(serverCard, "RYŠIO NUSTATYMAI");
        Screens.label(serverCard, "Jei jungiatės prie vietinio serverio, įveskite jo adresą (HTTPS arba vietinis tinklas).", false);
        EditText address = Screens.field(serverCard, "Serverio URL", api.baseUrl());
        address.setId(android.R.id.edit);
        Screens.secondaryButton(serverCard, "Išsaugoti serverio adresą", v -> {
            String server = address.getText().toString().trim();
            try {
                api.baseUrl(server);
                sessionManager.clearSession();
                Screens.notice(this, "Adresas išsaugotas");
            } catch (IllegalArgumentException badUrl) {
                Screens.notice(this, badUrl.getMessage());
            }
        });

        Button toggleSettings = Screens.secondaryButton(page, "⚙ Ryšio nustatymai ▾", null);
        toggleSettings.setOnClickListener(v -> {
            boolean open = serverCard.getVisibility() == View.VISIBLE;
            serverCard.setVisibility(open ? View.GONE : View.VISIBLE);
            toggleSettings.setText(open ? "⚙ Ryšio nustatymai ▾" : "⚙ Slėpti ryšio nustatymus ▴");
        });
        // Keep serverCard positioned directly below the toggle button
        page.removeView(serverCard);
        page.addView(serverCard);
        loginButton.setContentDescription("Prisijungti prie paskyros");
    }

    private void openWorkspace() {
        startActivity(new Intent(this, WorkspaceActivity.class));
        finish();
    }
}
