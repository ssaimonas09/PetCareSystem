# PetCareSystem REST API

Tai atskiras Spring Boot serveris Android programėlei. Jis su JavaFX naudoja tą pačią `pet_care_coursework` MariaDB bazę per JPA/Hibernate. Lab3 „vairuotoją“ šioje temoje atitinka `Employee` (gyvūnų prižiūrėtojas).

## Paleidimas

1. XAMPP paleiskite **MySQL Database**.
2. Vieną kartą iš pagrindinio projekto katalogo pritaikykite papildomą schemą (esamų duomenų netrina):

   ```bash
   /Applications/XAMPP/xamppfiles/bin/mysql -u root pet_care_coursework < database/rest-api-extension.sql
   /Applications/XAMPP/xamppfiles/bin/mysql -u root pet_care_coursework < database/requirements-integrity.sql
   ```

3. Paleiskite serverį:

   ```bash
   ./mvnw -f rest-api/pom.xml spring-boot:run
   ```

4. `GET http://127.0.0.1:8080/api/health` turi grąžinti `{"status":"UP"}`. `ddl-auto=validate` schemą tikrina, o ne kuria.

Serveris pagal nutylėjimą klausosi tik `127.0.0.1`. Android emuliatoriuje naudokite `10.0.2.2:8080`; fiziniam telefonui nustatykite `server.address=0.0.0.0` ir naudokite kompiuterio LAN adresą. Prisijungimo duomenis viešame tinkle siųskite tik su HTTPS.

## Postman ir prisijungimas

**Postman neprivalomas.** IntelliJ atidarykite [requests.http](requests.http) ir spauskite žalią trikampį prie norimos užklausos. Pradėkite nuo `Health`, tada `Login`; prisijungimo užklausa išsaugo žetoną tolesnėms užklausoms. Įveskite savo slaptažodį vietoje `CIA_IRASYK_SAVO_SLAPTAZODI`. Alternatyva terminale: `curl http://127.0.0.1:8080/api/health`.

Jei dabar atsiskaitote **tik LAB3**, atidarykite [lab3-check.http](lab3-check.http): ten 11 nuoseklių užklausų su klientų ir prižiūrėtojų CRUD. Esamų duomenų netrinkite – failas sukuria ir pašalina atskirus bandymo įrašus.

Importuokite [PetCare.postman_collection.json](PetCare.postman_collection.json). Atlikite **Register client** arba naudokite esamą vartotoją, tada **Login**. Kolekcija gautą `token` įrašo automatiškai. Kitose užklausose siunčiamas `Authorization: Bearer {{token}}`. Žetonas galioja 30 dienų; `POST /api/auth/logout` jį panaikina. DB saugoma tik žetono SHA-256 maiša. Slaptažodžiai saugomi kaip sūdyti PBKDF2-SHA256 maišos. Užblokuotas vartotojas negali prisijungti arba naudoti seno žetono.

`400` – netinkama įvestis, `401` – reikia prisijungti, `403` – nepakanka teisių, `404` – nerasta, `409` – verslo taisyklės arba ryšių konfliktas.

## Endpointai

Visi keliai prasideda `/api`. Tik `/health`, `/auth/register` ir `/auth/login` nereikalauja žetono.

| Sritis | Keliai |
|---|---|
| Prisijungimas | `POST /auth/register`, `POST /auth/login`, `GET /auth/me`, `POST /auth/logout` |
| Klientai | `GET/POST /clients`, `GET/PUT/DELETE /clients/{id}` |
| Prižiūrėtojai | `GET/POST /employees`, `GET/PUT/DELETE /employees/{id}`, saugus profilis `GET /providers[/{id}]` |
| Vadovai ir administratoriai | `/company-owners[/{id}]`, `/admin/users`, `PATCH /admin/users/{id}/blocked` |
| Įmonės ir gyvūnai | `/companies[/{id}]`, `/pets[/{id}]` su GET/POST/PUT/DELETE |
| Paslaugos | `/services[/{id}]` su GET/POST/PUT/DELETE |
| Rezervacijos | `/reservations[/{id}]` su GET/POST/PUT/DELETE; `PATCH /reservations/{id}/status` |
| Grafikas | `/employees/{id}/schedule`, `/employees/{id}/blocks`; `GET /services/{id}/slots?date=YYYY-MM-DD` |
| Žinutės | `/reservations/{id}/messages[/{messageId}]`, `POST .../{messageId}/read` |
| Priežiūros eiga | `/reservations/{id}/care`, `POST .../care/start`, `POST .../care/finish`, `POST .../care/photos` |
| Incidentai | `/reservations/{id}/incidents[/{incidentId}]` |
| Atsiliepimai | `/reservations/{id}/reviews[/{reviewId}]`; `/ratings/companies/{id}`, `/ratings/users/{id}` |
| Vieši komentarai | `/companies/{id}/comments[/{commentId}]` (`parentId` – tėvinis komentaras) |

`POST /care/photos` priima PNG/JPEG `multipart/form-data` lauką `file` (iki 5 MB). Administratorius gali pakeisti įkeltą nuotrauką `PUT /care/photos/{photoId}` su tokiu pačiu `file` lauku. Failai pagal nutylėjimą saugomi `rest-api/uploads/`, į Git neįtraukiami; katalogą galima pakeisti `petcare.upload-dir` parametru. Atsarginė kopija turi apimti ir failus. Android programėlės projektas yra [android-app](../android-app/README.md). Rezervacijos būseną galima keisti `PATCH` arba `POST /api/reservations/{id}/status` (Android `HttpURLConnection` naudoja `POST`).

Pilną REST eigą galima tikrinti [smoke_coursework.py](smoke_coursework.py) atskiroje, išmetamoje duomenų bazės schemoje. Skriptas kuria įrašus ir todėl reikalauja `PETCARE_SMOKE_ACK_DISPOSABLE=YES`; prieš paleidžiant būtina įsitikinti, kad `127.0.0.1:8082` serveris jungiasi tik prie bandymų schemos ir naudoja atskirą `petcare.upload-dir` katalogą.

### Paslaugų paieška

`GET /api/services` priima `@RequestParam`: `text`, `serviceType`, `minPrice`, `maxPrice`, `city`, `latitude`, `longitude`, `radiusKm`, `date`, `time`, `species`, `size`, `minDurationMinutes`, `maxDurationMinutes`, `minRating`, `locationType`, `available`, `active`, `sort`. Rikiavimas: `name`, `price`, `duration`, `distance`, `rating`, `popularity`. Atstumui būtinos įmonės koordinatės; prieinamumui – data ir laikas.

Pavyzdys: `GET /api/services?city=Vilnius&species=DOG&size=SMALL&minPrice=5&maxPrice=50&sort=price`.

### Taisyklės

- Klientas mato tik savo profilį, gyvūnus ir rezervacijas. Vadovas valdo savo įmonę, jos paslaugas, darbuotojus ir grafiką. Prižiūrėtojas mato jam priskirtą darbą. Administratorius valdo visą sistemą.
- Rezervacijai parinktas gyvūnas turi priklausyti klientui, prižiūrėtojas turi priklausyti paslaugos įmonei ir būti jai priskirtas. Laisvas laikas skaičiuojamas pagal grafiką, blokus, paslaugos trukmę ir vietų skaičių.
- Klientas gali redaguoti savo laukiančią arba patvirtintą rezervaciją. `DELETE` ją atšaukia ir paslepia klientui, tačiau istoriją palieka. Paslaugos su rezervacijų istorija trynimas grąžina `409` ir pažymi paslaugą neaktyvia.
- Žinutės turi siuntėją, gavėją, išsiuntimo/perskaitymo laiką ir redagavimo būseną. `unread` skaičiuojamas prisijungusiam gavėjui.
- Atsiliepimas leidžiamas tik po `COMPLETED` rezervacijos ir tik jos dalyviui, vieną kartą dalyviui. Klientas vertina įmonę arba prižiūrėtoją; prižiūrėtojas – klientą ir gyvūno elgesį. Vidurkis skaičiuojamas tik iš aktyvių atsiliepimų.
- ID skiriami iš bendros `EntityIdCounter` lentelės, todėl po trynimo nesikartoja.

## Lab3 parodymas

- `HealthController`: web servisas veikia ir grąžina JSON.
- `ClientController` ir `EmployeeController`: abiejų prašytų objektų CRUD.
- `@PathVariable`: `/api/clients/2`; `@RequestParam`: `/api/services?city=Vilnius`; `@RequestBody`: JSON kūnas `POST /api/pets`.
- `JpaRepository` saugo duomenis toje pačioje DB kaip JavaFX. `TokenFilter` prieš kontrolerį tikrina žetoną ir blokavimo būseną.

Dėstytojos pavyzdinė Android programa kreipėsi į seną `/validateUser`. `android-app` yra to pavyzdžio kopija, prijungta prie šio API: ji naudoja `POST /api/auth/login`, `Authorization: Bearer ...` ir `INTERNET` leidimą.
