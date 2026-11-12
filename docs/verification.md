# LAB1/LAB2 patikra macOS

Projektas naudoja Java 21, Maven, JavaFX ir vietinę MySQL duomenų bazę `pet_care_coursework` per XAMPP. DB ryšio nustatymai yra `src/main/resources/META-INF/persistence.xml`.

1. XAMPP valdymo lange paleiskite MySQL.
2. Projekto kataloge paleiskite `./mvnw clean test`. Tai patikrina modelio taisykles be DB bandymo įrašų.
3. Paleiskite `./mvnw test -Dpetcare.db.it=true`. Integracinis testas laikinai sukuria susietus įrašus, patikrina, kad rezervuota paslauga tik tampa neaktyvi, ir pašalina tik savo bandymo įrašus.
4. Paleiskite `./mvnw javafx:run`. Prisijunkite esamu administratoriaus vartotoju. Pagrindiniame lange patikrinkite `Users`, `Pets`, `Companies`, `Services`, `Reservations` ir `Related records` korteles. Įmonės vadovas mato tik savo įmonės darbuotojus, paslaugas ir rezervacijas.

DB įrašų skaičių galite patikrinti Terminale:

```sh
/Applications/XAMPP/xamppfiles/bin/mysql -u root -h 127.0.0.1 -P 3306 -e "SELECT 'User' AS model, COUNT(*) AS rows_found FROM pet_care_coursework.User UNION ALL SELECT 'Company', COUNT(*) FROM pet_care_coursework.Company UNION ALL SELECT 'Pet', COUNT(*) FROM pet_care_coursework.Pet UNION ALL SELECT 'Service', COUNT(*) FROM pet_care_coursework.Service UNION ALL SELECT 'Reservation', COUNT(*) FROM pet_care_coursework.Reservation UNION ALL SELECT 'Address', COUNT(*) FROM pet_care_coursework.Address UNION ALL SELECT 'Message', COUNT(*) FROM pet_care_coursework.Message UNION ALL SELECT 'Incident', COUNT(*) FROM pet_care_coursework.Incident;"
```

Jei XAMPP administratoriaus slaptažodis pakeistas, MySQL komandai pridėkite `-p` ir slaptažodį įveskite atskirame raginime. Testas niekada netrina esamų vartotojų ar kitų tavo įrašų.
