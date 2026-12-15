# Pet Care Android

Android programėlė (`lt.petcare.android`), naudojanti kursinio `rest-api` serverį ir bendrą `pet_care_coursework` MariaDB duomenų bazę.

## Paleidimas

1. Paleiskite XAMPP MySQL ir pritaikykite `database/rest-api-extension.sql` (jei tai nauja DB).
2. Iš projekto šaknies paleiskite `./mvnw -f rest-api/pom.xml spring-boot:run`.
3. Android Studio atidarykite `android-app/` ir paleiskite API 36 emuliatoriuje. Komandinis APK kūrimas:

   ```bash
   cd android-app
   ANDROID_HOME="$HOME/Library/Android/sdk" JAVA_HOME=$(/usr/libexec/java_home -v 21) bash gradlew :app:assembleDebug
   ```

4. Prisijungimo ekrane serverio adresas emuliatoriui yra `http://10.0.2.2:8080`. Telefonui tame pačiame vietiniame tinkle įveskite `http://KOMPIUTERIO_IP:8080`, o REST serverį paleiskite su `--server.address=0.0.0.0` (pavyzdžiui, `./mvnw -f rest-api/pom.xml spring-boot:run -Dspring-boot.run.arguments=--server.address=0.0.0.0`). Viešame tinkle naudokite HTTPS.

Sukurti naują paskyrą gali klientas. Prižiūrėtojo ir vadovo paskyras sukuria administratorius per desktop arba API.

## Funkcijos

- Klientas: registracija, prisijungimas, augintinių CRUD, paslaugų filtrai ir rikiavimas, laisvų laikų pasirinkimas, rezervacijos kūrimas/keitimas/atšaukimas, žinutės, atsiliepimai ir vieši komentarai.
- Prižiūrėtojas: jam priskirtos rezervacijos, patvirtinimas, darbo dienos/valandos, pertraukos ir atostogos, paslaugos pradžia/pabaiga, atlikti veiksmai, atstumas, pamaitinimas, incidentai, JPG/PNG nuotrauka, žinutės, atsiliepimai apie klientą.
- Android siunčia Bearer žetoną kiekvienai apsaugotai REST užklausai. Po atsijungimo žetonas panaikinamas serveryje.

## Patikra

`bash gradlew :app:assembleDebug --offline` praėjo. APK: `app/build/outputs/apk/debug/app-debug.apk`.

API ir desktop testus paleiskite iš projekto šaknies: `./mvnw -f rest-api/pom.xml test` ir `./mvnw test`. Nuoseklų LAB3 pavyzdį rasite `rest-api/lab3-check.http`.
