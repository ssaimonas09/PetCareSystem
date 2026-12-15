# Kursinio reikalavimai ir parodymo vietos

Šis dokumentas susieja dėstytojos 13 kursinio punktų su projektu. `WhatTheHell` kopija yra `android-app`, originalas Downloads aplanke nebuvo redaguotas.

| Nr. | Įgyvendinimas | Kaip parodyti |
|---|---|---|
| 1 | JavaFX desktop, Spring Boot REST API, Android klientas, bendra MariaDB | Paleisti MySQL, REST serverį, desktop ir Android. Sukurtą augintinį arba rezervaciją pamatyti abiejose sąsajose. |
| 2 | Slaptažodžių maišos `PasswordUtil`, REST `AuthController` ir `TokenFilter`, desktop `LoginController` | Prisijungti teisingai ir neteisingai; DB `User.passwordHash` nėra paprastas slaptažodis. |
| 3 | REST prieigos tikrinimas ir „Desktop“ užklausos atrenka duomenis pagal rolę, įmonę ir žinutės gavėją. | Vadovu atidaryti rezervacijas ir žinutes. Kitos įmonės rezervacijos ir darbuotojui asmeniškai siųsta žinutė vadovui nerodomos. |
| 4 | `Client`, `Employee`, `CompanyOwner`, `Administrator` | DB `User` ir modelio klasės, prisijungimas skirtingomis rolėmis. |
| 5 | Administratorius valdo naudotojus, įmones, adresus, augintinius, paslaugas, rezervacijas, grafikus ir susijusius įrašus. | Atidaryti „Company addresses“, sukurti, pakeisti ir pašalinti adreso įrašą. „Care and comments“ lange galima tvarkyti priežiūros įrašus, nuotraukas ir komentarus. |
| 6 | `ServiceController.list` filtrai ir rikiavimas; Android paieškos ekranas | Android pasirinkti miestą, kainą, rūšį, dydį, datą, laiką ir rikiavimą. |
| 7 | Desktop `ServiceFormController`, `ScheduleWindow`, `MainController.handleServiceHistory`; API paslaugų CRUD | Vadovu pakeisti paslaugos kainą, tipą, gyvūnų apribojimus, vietą, darbuotojus, aktyvumą ir peržiūrėti istoriją. |
| 8 | Abiem programoms bendras „EmployeeCalendar“ tikrina darbuotojo pamainas, pertraukas, atostogas ir vienu metu užimtų vietų skaičių. | Nustatyti dvi vietas ir įrašyti dvi gretimas pusvalandžio rezervacijas. Valandos paslauga telpa į antrą vietą. Ją užsakius, tas laikas dingsta iš kalendoriaus ir paieškos. |
| 9 | `ReservationStatus`, `ReservationRules`, API būsenos maršrutas | Patvirtinti rezervaciją, pradėti ir užbaigti paslaugą; stebėti būsenos pokytį. |
| 10 | „Android“ ir „Desktop“ žinutės susietos su rezervacija, siuntėju ir gavėju. Sąraše matoma perskaitymo bei redagavimo būsena. | Klientu išsiųsti žinutę vadovui. Vadovu pasirinkti paryškintą žinutę ir spausti „Mark as read“. Pakeitus savo atsakymo tekstą, pirmojo perskaitymo laikas išlieka. |
| 11 | `CareLog`, `CarePhoto`, `Incident`, Android vykdymo ekranas | Prižiūrėtojas užrašo veiksmus, atstumą, maitinimą, incidentą ir JPG/PNG nuotrauką. |
| 12 | `Review`, API dalyvio ir unikalumo taisyklės, `RatingController`, Android atsiliepimai | Užbaigti rezervaciją, įvertinti, pabandyti pateikti antrą atsiliepimą (409). |
| 13 | Įmonės ir prižiūrėtojo profiliai turi atskirus komentarų medžius. Atsakymas nurodo to paties profilio tėvinį komentarą. | „Android“ pasirinkti „Prižiūrėtojai“, profilį ir „Vieši klausimai ir komentarai“. Vadovas atsako per „Profile comments“, administratorius pašalina komentarą palikdamas jo atsakymus. |

## Patikros rezultatai ir ribos

### 2026-12-01 visų 13 punktų patikra

Praėjo visi 42 automatiniai testai. Iš jų 18 tikrino darbalaukio programą ir „Hibernate“, 13 tikrino REST API, 9 buvo „Android“ vienetiniai testai, o 2 vyko „Android“ emuliatoriuje.

- Administratoriaus lange „Company addresses“ adresas sukurtas, pakeistas ir pašalintas. Langas atidarytas pakartotinai. Įmonės vadovas per „Edit Service“ pakeitė kainą, palikęs tuščius neprivalomus laukus. Išsaugota kaina patikrinta duomenų bazėje.
- Kalendorius, paieška ir rezervacijos kūrimas vienodai įvertino dvi gretimas rezervacijas, darbuotojo pajėgumą ir pamainą, kuri baigiasi vidurnaktį. Užpildžius paskutinę vietą, laikas dingo iš paieškos, o bandymas rezervuoti dar kartą buvo atmestas.
- Pagal trijų bandomųjų paslaugų duomenis patikrinta rezultatų eilė rikiuojant pagal kainą, atstumą, įvertinimą ir populiarumą. Paieškos rezultatų atstumai taip pat atitiko pasirinktą 25 km ribą.
- Gavėjas pažymėjo vadovui skirtą žinutę perskaityta. Pakartotinai ją atidarius ir autoriui pakeitus tekstą, pirmojo perskaitymo laikas išliko. Patikrinta, kad vadovas mato tik savo įmonės rezervacijas ir jam prieinamas žinutes.
- Emuliatoriuje atidarytas konkretaus prižiūrėtojo profilis ir paskelbtas klausimas išliko atkūrus ekraną. Patikrinta dešimties lygių atsakymų gija, autoriaus redagavimas, vadovo atsakymas įmonės profilyje ir administratoriaus moderavimas išsaugant atsakymus.

Papildomai [visos rezervacijos eigos bandymas](../rest-api/smoke_coursework.py) atskiroje „MariaDB“ bazėje sėkmingai patikrino kelią nuo registracijos ir paieškos iki nuotraukos įkėlimo, paslaugos užbaigimo ir abiejų dalyvių atsiliepimų. Po schemos atnaujinimo vietinėje kursinio bazėje sutapo ankstesnių komentarų ir darbo grafikų įrašų skaičiai bei kontrolinės sumos. „Hibernate“ schemos patikra taip pat praėjo.

### Ankstesnės patikros

- **2026-11-28 galutinė ataskaita ir patikra:** suvienodintas `shared/src/main/java` domeno modelis, pridėta rezervacijos atmetimo ir atšaukimo priežastis (`Reservation.statusReason`, privaloma atmetant ir darbuotojui atšaukiant), tiesioginiai **„Pradėti paslaugą“** (`CONFIRMED`) ir **„Užbaigti paslaugą“** (`IN_PROGRESS`) mygtukai rezervacijos detalių lange, privatus gautų atsiliepimų sąrašas (`GET /api/ratings/users/{id}/reviews`, `selfOrAdmin` 403 IDOR apsauga, tik `reviewActive=true`) ir Android read-only ekranas **„Mano atsiliepimai“** paspaudus pagrindinio ekrano įvertinimo kortelę (su orientacijos pasukimo atkūrimu). Visi **38/38** automatiniai testai žali (`14/14` Desktop + Hibernate live DB `validate`, `13/13` REST API, `9/9` Android unit, `2/2` Android emuliatoriaus E2E), o gyvoje MariaDB bazėje `pet_care_coursework` (13 vartotojų, 4 įmonės, 8 paslaugos, 8 augintiniai, 15 rezervacijų, 10 žinučių / 6 atsiliepimai, 8 priežiūros žurnalai) ir emuliatoriuje patikrintos visos eigos be `AndroidRuntime:E` klaidų.
- Pakartotinis 1–13 punktų auditas: 5 punkto „Desktop“ spraga pašalinta pridėjus `AdminRecordsWindow`. Izoliuotoje JavaFX integracijoje patikrinti trijų naujų JPA modelių CRUD veiksmai, administratoriaus lango duomenų peržiūra ir tai, kad įmonės vadovas jo nemato. Funkcijų padengimą pagal kiekvieną punktą rodo aukščiau pateikta lentelė.
- 2026-11-21 DB vientisumo migracija `database/requirements-integrity.sql` pritaikyta bendrai bazei po bandymų kopijoje. Aštuoni `CHECK` apribojimai saugo įvertinimus, kainas, grafikus ir rezervacijos datą bei laiką; generuotas unikalus raktas DB lygiu atmeta pakartotinį atsiliepimą net be kliento perduoto `reviewSlot`. Naujoje schemoje REST ir JavaFX JPA `validate` praėjo, visas REST smoke scenarijus pakartotas, o bendra bazė išsaugojo 5 vartotojus, 3 rezervacijas ir 2 žinutes.
- 2026-11-21 po pataisų: JavaFX įprasti ir vadovo integracinis testai, REST modulio surinkimas ir Android `:app:assembleDebug` praėjo. Izoliuotoje `petcare_fix_verify_20261121` schemoje REST smoke testas papildomai patikrino vienkartinės grafiko datos ribą, vienalaikių rezervacijų vietų skaičių ir administratoriaus PNG nuotraukos keitimą. Android emuliatoriaus eiga po šių pataisų nebuvo kartota. JavaFX prisijungimas dabar leidžia tik ADMIN ir COMPANY_OWNER; klientai ir darbuotojai naudojasi Android.
- Desktop `./mvnw test`, `./mvnw test -Dtest=JavaFxCompanyOwnerAndRolesIntegrationTest -Dpetcare.db.it=true`, REST API `./mvnw -f rest-api/pom.xml test` ir Android `:app:assembleDebug` praėjo 2026-11-19. Naujas APK įdiegtas emuliatoriuje.
- Emuliatoriuje su izoliuota MariaDB schema (`petcare_ui_verify`, po patikros pašalinta) nuosekliai per Android ekranus patikrinta visa grandinė:
  1. Prižiūrėtoju (`lab2_darbuotojas_01`) per **Darbo grafikas** lango dialogus sukurta darbo laiko taisyklė (`Diena 5 • 09:00:00–17:00:00 • vietų 2`) ir pertrauka (`2026-11-20T12:00:00–2026-11-20T13:00:00 • Pietu_pertrauka`).
  2. Klientu (`klientas`) per **Paslaugų paieška** pasirinkta paslauga, per kalendorių pasirinkta `2026-11-20` data, pasirinktas pagal grafiką apskaičiuotas laisvas laikas (`09:00 • ONA ONAITE`, įvertinus `12:00–13:00` pertrauką), priskirtas augintinis ir sukurta rezervacija.
  3. Klientu prie rezervacijos išsiųsta žinutė; prižiūrėtoju ji matoma su žyma `● NEPERSKAITYTA` ir pažymėta perskaityta.
  4. Kitu klientu (`eiga_klientas_1811`) prisijungus per Android emuliatorių patvirtinta, kad svetimi augintiniai ir svetimos rezervacijos nerodomi.
  5. Prižiūrėtoju rezervacija patvirtinta (`CONFIRMED`), pradėta paslauga (`IN_PROGRESS`), įrašyti atlikti veiksmai, atstumas (`3.5 km`) ir maitinimas (`true`), užregistruotas incidentas, per Android failų pasirinkimo langą įkelta PNG nuotrauka ir paslauga užbaigta (`COMPLETED`).
  6. Abiem rezervacijos dalyviams (prižiūrėtojui ir klientui) per Android dialogus pateikti `5` balų atsiliepimai, o perkrovus programėlę (`force-stop` ir `start`) patvirtintas sesijos bei įrašų išliekamumas.
- JavaFX įmonės vadovo (`COMPANY_OWNER`) ir rolių izoliavimo eiga patikrinta automatiniu integraciniu testu `JavaFxCompanyOwnerAndRolesIntegrationTest` su izoliuota MariaDB schema (`petcare_jfx_verify`, po testo pašalinta): blokuoto vartotojo atmetimas, vadovo prieiga tik prie savo įmonės, darbuotojų, paslaugų, rezervacijų ir žinučių, darbuotojo sukūrimas (`UserFormController`), paslaugos sukūrimas su trukme ir apribojimais (`ServiceFormController`), darbuotojo grafiko bei pertraukos įrašymas (`WorkSchedule`, `ScheduleBlock`) ir rezervacijos būsenos keitimas (`ReservationFormController.setStatusOnly()`).
- 2026-11-19 izoliuotoje `petcare_smoke_20261119` schemoje `rest-api/smoke_coursework.py` sėkmingai perėjo visą API eigą ir 401/403/409 atmetimus. Testo schema po patikros pašalinta.
- Nuotraukų katalogas konfigūruojamas `petcare.upload-dir`; izoliuotas serveris naudojo atskirą `/tmp` katalogą.
- Paslaugos prieinamumas priklauso nuo įvestų `WorkSchedule` taisyklių. Kai grafikas tuščias, laisvų laikų sąrašas tuščias – tai laukiamas rezultatas.
- Android emuliatorius naudoja `10.0.2.2` host adresui (`http://10.0.2.2:8080`), o fiziniam telefonui reikia LAN IP ir REST serverio bind į `0.0.0.0`. Už vietinio tinklo ribų reikia HTTPS.
