package lt.petcare.android;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;

public class Registration extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Api api = new Api(this);

        LinearLayout page = Screens.subpage(this, "Registracija", this::finish);
        Screens.heroCard(
                page,
                "🐾 Naujas klientas",
                "Sukurkite paskyrą",
                "Registruokite augintinius, ieškokite priežiūros paslaugų ir rezervuokite laikus vienoje vietoje."
        );

        LinearLayout card = Screens.card(page);
        Screens.sectionTitle(card, "PASKYROS DUOMENYS");
        EditText username = Screens.field(card, "Vartotojo vardas", "");
        EditText password = Screens.field(card, "Slaptažodis (bent 8 simboliai)", "");
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText first = Screens.field(card, "Vardas", "");
        EditText last = Screens.field(card, "Pavardė", "");
        EditText email = Screens.field(card, "El. paštas", "");
        email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText phone = Screens.field(card, "Telefonas", "");
        phone.setInputType(InputType.TYPE_CLASS_PHONE);

        Screens.button(card, "Registruotis", v -> {
            String name = username.getText().toString().trim();
            String mail = email.getText().toString().trim();
            String phoneText = phone.getText().toString().trim();
            if (name.isEmpty() || password.getText().length() < 8
                    || first.getText().toString().trim().isEmpty()
                    || last.getText().toString().trim().isEmpty()
                    || !Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
                Screens.notice(this, "Užpildykite vardą, pavardę, vartotojo vardą ir teisingą el. paštą. Slaptažodis turi būti bent 8 simbolių.");
                return;
            }
            if (name.contains(" ")) {
                Screens.notice(this, "Vartotojo varde negali būti tarpų");
                return;
            }
            if (!phoneText.isEmpty() && !phoneText.matches("^[+0-9\\s()-]{6,20}$")) {
                Screens.notice(this, "Įveskite teisingą telefono numerį (pvz., +37061234567)");
                return;
            }
            Button btn = (Button) v;
            btn.setEnabled(false);
            btn.setText("Kuriama paskyra...");
            api.object("POST", "/api/auth/register", Api.json(
                    "username", name,
                    "password", password.getText().toString(),
                    "firstName", first.getText().toString().trim(),
                    "lastName", last.getText().toString().trim(),
                    "email", mail,
                    "phone", phoneText
            ), (response, error) -> {
                if (error != null) {
                    btn.setEnabled(true);
                    btn.setText("Registruotis");
                    Screens.error(this, error);
                } else {
                    Screens.toast(this, "Paskyra sukurta. Dabar prisijunkite.");
                    finish();
                }
            });
        });
    }
}
