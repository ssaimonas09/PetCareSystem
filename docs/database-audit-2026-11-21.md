# PetCareSystem duomenų bazės auditas ir taisymai — 2026-11-21

## Apimtis

Patikrinta `pet_care_coursework` (MariaDB 10.4.28), schemos ir migracijų SQL, darbalaukio bei REST JPA. Prieš taisymą gyvojoje bazėje vykdytos tik skaitymo užklausos, tada padaryta SQL kopija. `database/requirements-integrity.sql` išbandyta atskiroje bazės kopijoje ir naujoje tuščioje bazėje, o paskui pritaikyta gyvajai bazei.

## Duomenų būklė

Yra visos 16 sistemos lentelių: 5 vartotojai, 3 įmonės, 2 paslaugos, 5 augintiniai, 3 rezervacijos, 2 žinutės (viena jų atsiliepimas) ir 3 darbo grafiko įrašai. Visi slaptažodžiai saugomi `pbkdf2-sha256` maišos pavidalu. Tai atitinka slaptažodžio maišos reikalavimą; BCrypt pateiktas tik kaip pavyzdys.

Patikrintuose įrašuose nerasta netinkamų vaidmenų, augintinių savininkų, darbuotojų priskyrimų, rezervacijų dalyvių ar datų, pakartotinių atsiliepimų, netinkamų atsiliepimo taikinių, neigiamų kainų, blogų grafiko intervalų, skirtingų įmonių komentarų medžio ryšių ar atsiliekančių ID skaitiklių. Atskiras SQL bandymas parodė, kad naujas indeksas atmeta dublikuotą atsiliepimą net kai `reviewSlot` neperduodamas (klaida 1062), o `CHECK` atmeta neigiamą kainą (klaida 4025).

## Kas pataisyta

| Pradinis trūkumas | Pataisymas |
|---|---|
| `reviewSlot` galėjo būti `NULL`, todėl unikalus indeksas leido pakartotinį atsiliepimą. | Pridėtas iš rezervacijos ir siuntėjo apskaičiuojamas `reviewIdentity` bei unikalus indeksas. |
| Privalomi vartotojo ir rezervacijos laukai galėjo būti `NULL`; bazė neapribojo įvertinimų, kainų, trukmės bei grafiko intervalų. | Pridėti `NOT NULL` ir šeši `CHECK` apribojimai. |
| Tekstinės rezervacijos datos ir laiko formatą bei vienai datai skirto grafiko savaitės dieną tikrino vien programos. | Pridėti dar du `CHECK` apribojimai: tikra kalendorinė `YYYY-MM-DD` data, `HH:mm` laikas ir grafiko datos bei savaitės dienos atitikimas. Atskiri neteisingų reikšmių bandymai atmesti klaida 4025. |
| Darbalaukio Hibernate automatiškai keitė bendrą schemą (`update`). | Abi programos naudoja `validate`; jų JPA modeliai patikrinti su nauja schema. |

## Ribos pagal kursinio reikalavimus

- Rezervacijos data ir laikas tebėra tekstiniai laukai, bet bazė dabar tikrina jų tikrą datą ir `HH:mm` formatą. Funkciniai kursinio reikalavimai konkrečių SQL tipų nenurodo. Perėjimas prie `DATE` ir `TIME` būtų atskiras abiejų modelių bei užklausų keitimas.
- Tarp kelių lentelių esančias taisykles, pavyzdžiui, kad augintinis priklausytų rezervacijos klientui, tikrina programų kodas. Paprasti SQL `CHECK` apribojimai tokių ryšių nepatikrina; esami įrašai taisyklių nepažeidžia.
- Gyvoje bazėje nėra `COMPANY_OWNER`, `CareLog` ar `CarePhoto` įrašų. Tai nėra schemos trūkumas: reikiamos lentelės ir vartotojo tipas yra, o funkcijos tikrintos izoliuotuose testuose.

Patikrų metu nauja tuščia schema veikė su REST `ddl-auto=validate` (sveikatos užklausa grąžino `UP`) ir darbalaukio JPA `validate`; migracija pakartotinai paleista atskiroje bazėje be klaidų. Įrašų kiekiai yra vieno momento patikra.
