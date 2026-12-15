# PetCareSystem klasių diagrama

[SVG diagrama](class-diagram.svg) · [PNG diagrama](class-diagram.png) · [SVG generatorius](generate_class_diagram.py) · [Graphviz šaltinis](class-diagram.dot)

Diagramoje tiksliai pagal projekto Java šaltinio kodą pavaizduotos visos **18 JPA domeno esybių** (`16` bendrų esybių ir `CommentProfile` sąsaja `shared/src/main/java/coursework/petcaresystem/model`, `User` darbalaukio `src/` ir Spring Data `Persistable<Integer>` `rest-api/` variantuose, bei `Address` modulyje `src/`) ir visi **5 `enum` tipai** (`shared/src/main/java/coursework/petcaresystem/enums`). Pavaizduoti visi laukai su tiksliais Java tipais, esminiai domeno metodai, 5 paveldėjimo ryšiai, 2 agregacijos ir 24 asociacijos (iš viso 31 ryšys). Įprasti getteriai, setteriai ir UI kontroleriai praleisti dėl skaitomumo.

## Žymėjimas

- `-` reiškia `private` lauką, `+` reiškia `public` domeno metodą, `*` žymi `@Transient` lauką (saugomą tik atmintyje ir atkuriamą iš duomenų bazės nuorodų).
- Mėlynas tuščiaviduris trikampis reiškia paveldėjimą (`extends`). Paveldėjimui kardinalumas netaikomas.
- Linija tarp atskirų objektų reiškia asociaciją su kardinalumu abiejuose galuose (`1` – vienas, `0..1` – nulis arba vienas, `0..*` – nulis arba daugiau).
- Tuščiaviduris rombas ties `Client` ir `Company` reiškia agregaciją: `Pet` ir `Service` turi savo ID ir gali egzistuoti savarankiškai.
- `UserRole`, `PetSpecies`, `PetSize`, `ReservationStatus` ir `IncidentStatus` atvaizduoti kaip `«enumeration»` blokai su tiksliomis Java reikšmėmis.

## Paveldėjimas (5)

`Client → User`, `Employee → User`, `CompanyOwner → User`, `Administrator → User`, `Review → Message`.

## Enum tipai (5)

- `UserRole`: `CLIENT`, `EMPLOYEE`, `COMPANY_OWNER`, `ADMIN`
- `PetSpecies`: `DOG`, `CAT`, `BIRD`, `RABBIT`, `RODENT`, `REPTILE`, `OTHER`
- `PetSize`: `SMALL`, `MEDIUM`, `LARGE`
- `ReservationStatus`: `PENDING`, `CONFIRMED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`, `REJECTED`
- `IncidentStatus`: `CREATED`, `ACCEPTED`, `RESOLVED`, `CANCELLED`

## Agregacijos ir asociacijos (26)

| Ryšys | Rolė | Kairės klasės kiekis | Dešinės klasės kiekis |
|---|---|---|---|
| `Client` ◇– `Pet` | `owns` | `0..1` klientas | `0..*` gyvūnų |
| `Company` ◇– `Service` | `provides` | `0..1` įmonė | `0..*` paslaugų |
| `Company` – `Employee` | `employs` | `0..1` įmonė | `0..*` darbuotojų |
| `Company` – `CompanyOwner` | `owner` | `0..1` įmonė | `0..1` savininkas |
| `Company` – `Address` | `addresses` | `1` įmonė | `0..*` adresų |
| `Service` – `Employee` | `assigned` (`Service_User`) | `0..*` paslaugų | `0..*` darbuotojų |
| `Client` – `Reservation` | `books` | `1` klientas | `0..*` rezervacijų |
| `Pet` – `Reservation` | `booked` | `1` gyvūnas | `0..*` rezervacijų |
| `Service` – `Reservation` | `booked` | `1` paslauga | `0..*` rezervacijų |
| `Employee` – `Reservation` | `performs` | `1` darbuotojas | `0..*` rezervacijų |
| `Employee` – `WorkSchedule` | `schedules` | `1` darbuotojas | `0..*` darbo laiko taisyklių |
| `Employee` – `ScheduleBlock` | `blocks` | `1` darbuotojas | `0..*` nedarbo intervalų |
| `Reservation` – `CareLog` | `care` | `1` rezervacija | `0..1` vykdymo įrašas |
| `Employee` – `CareLog` | `performs` | `1` darbuotojas | `0..*` vykdymo įrašų |
| `CareLog` – `CarePhoto` | `photos` | `1` vykdymo įrašas | `0..*` nuotraukų |
| `Reservation` – `Incident` | `incidents` | `1` rezervacija | `0..*` incidentų |
| `Employee` – `Incident` | `reports` | `1` pranešėjas | `0..*` incidentų |
| `Reservation` – `Message` | `messages` | `1` rezervacija | `0..*` žinučių |
| `User` – `Message` | `sender` | `1` siuntėjas | `0..*` žinučių |
| `User` – `Message` | `recipient` | `0..1` gavėjas | `0..*` žinučių |
| `User` – `Review` | `targetUser` | `0..1` vertinamas naudotojas | `0..*` atsiliepimų |
| `Company` – `Review` | `targetCompany` | `0..1` vertinama įmonė | `0..*` atsiliepimų |
| `Company` – `PublicComment` | `comments` | `0..1` įmonė | `0..*` viešų komentarų |
| `Employee` – `PublicComment` | `provider` | `0..1` prižiūrėtojas | `0..*` viešų komentarų |
| `User` – `PublicComment` | `author` | `1` autorius | `0..*` viešų komentarų |
| `PublicComment` – `PublicComment` | `parent / replies` | `0..1` tėvinis komentaras | `0..*` atsakymų |
