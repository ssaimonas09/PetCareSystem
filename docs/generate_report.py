"""Generate the coursework report from the lecturer's section outline.

Run with the bundled document Python runtime used by Codex.
"""
from pathlib import Path
from PIL import Image
from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_TAB_ALIGNMENT, WD_TAB_LEADER
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.shared import Cm, Pt, RGBColor
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "docs" / "PetCareSystem_kursinio_ataskaita_atnaujinta.docx"
LOGO = ROOT / "docs" / "report-assets" / "vgtu-logo.png"
ANDROID = ROOT / "docs" / "report-assets" / "android-login.png"
DESKTOP = ROOT / "docs" / "report-assets" / "desktop-reservations.png"

doc = Document()
section = doc.sections[0]
section.page_width, section.page_height = Cm(21.59), Cm(27.94)
section.top_margin, section.bottom_margin = Cm(2), Cm(1.5)
section.left_margin, section.right_margin = Cm(3), Cm(1.5)
section.header_distance, section.footer_distance = Cm(0.9), Cm(0.8)
section.different_first_page_header_footer = True

styles = doc.styles
normal = styles["Normal"]
normal.font.name = "Times New Roman"
normal.font.size = Pt(11)
normal.paragraph_format.line_spacing = 1.25
normal.paragraph_format.space_after = Pt(6)
for name, size, before, after in [("Title", 18, 0, 10), ("Heading 1", 14, 15, 8), ("Heading 2", 12, 11, 5), ("Heading 3", 11, 8, 4)]:
    s = styles[name]
    s.font.name = "Times New Roman"
    s.font.size = Pt(size)
    s.font.bold = True
    s.font.color.rgb = RGBColor(0, 0, 0)
    s.paragraph_format.space_before = Pt(before)
    s.paragraph_format.space_after = Pt(after)
    s.paragraph_format.keep_with_next = True
    ppr = s._element.pPr
    if ppr is not None:
        border = ppr.find(qn("w:pBdr"))
        if border is not None: ppr.remove(border)

def p(text="", style=None, center=False):
    x = doc.add_paragraph(style=style)
    x.add_run(text)
    if center: x.alignment = WD_ALIGN_PARAGRAPH.CENTER
    return x

def h(text, level=1):
    return doc.add_heading(text, level)

def toc_entry(title, page="", level=1):
    line = doc.add_paragraph()
    line.paragraph_format.left_indent = Cm(0.55 * (level - 1))
    line.paragraph_format.space_after = Pt(2)
    line.paragraph_format.tab_stops.add_tab_stop(Cm(16.5), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS)
    run = line.add_run(title + "\t" + str(page))
    run.bold = level == 1
    return line

def bullet(text):
    x = doc.add_paragraph(style="List Bullet")
    x.add_run(text)
    return x

def figure(path, caption, width=15.3):
    if path.exists():
        x = doc.add_paragraph()
        x.alignment = WD_ALIGN_PARAGRAPH.CENTER
        x.paragraph_format.keep_with_next = True
        x.add_run().add_picture(str(path), width=Cm(width))
        y = p(caption, center=True)
        y.paragraph_format.space_after = Pt(8)

def android_pair(left, right):
    assets = ROOT / "docs" / "report-assets"
    gallery = assets / "gallery"
    gallery.mkdir(exist_ok=True)
    t = doc.add_table(rows=1, cols=2)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    for cell, (file, caption) in zip(t.rows[0].cells, (left, right)):
        source = assets / file
        if not source.exists():
            continue
        framed = gallery / file
        with Image.open(source) as im:
            rgb = im.convert("RGB")
            # Add a subtle 4px border so light phone surfaces separate crisply from white paper
            border = 4
            canvas = Image.new("RGB", (rgb.width + border * 2, rgb.height + border * 2), (205, 220, 212))
            canvas.paste(rgb, (border, border))
            canvas.save(framed)
        par = cell.paragraphs[0]
        par.alignment = WD_ALIGN_PARAGRAPH.CENTER
        par.paragraph_format.space_before = Pt(2)
        par.paragraph_format.space_after = Pt(2)
        par.paragraph_format.keep_with_next = True
        par.add_run().add_picture(str(framed), width=Cm(4.4))
        cap = cell.add_paragraph(caption)
        cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
        cap.paragraph_format.space_before = Pt(2)
        cap.paragraph_format.space_after = Pt(4)
        for run in cap.runs: run.font.size = Pt(9)

def android_single(file, caption):
    assets = ROOT / "docs" / "report-assets"
    gallery = assets / "gallery"
    gallery.mkdir(exist_ok=True)
    source = assets / file
    if not source.exists():
        return
    framed = gallery / file
    with Image.open(source) as im:
        rgb = im.convert("RGB")
        border = 4
        canvas = Image.new("RGB", (rgb.width + border * 2, rgb.height + border * 2), (205, 220, 212))
        canvas.paste(rgb, (border, border))
        canvas.save(framed)
    par = doc.add_paragraph()
    par.alignment = WD_ALIGN_PARAGRAPH.CENTER
    par.paragraph_format.space_before = Pt(4)
    par.paragraph_format.space_after = Pt(2)
    par.paragraph_format.keep_with_next = True
    par.add_run().add_picture(str(framed), width=Cm(4.4))
    cap = doc.add_paragraph(caption)
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap.paragraph_format.space_before = Pt(2)
    cap.paragraph_format.space_after = Pt(6)
    for run in cap.runs: run.font.size = Pt(9)

table_number = 0

def table(headers, rows, widths=None, caption=None):
    global table_number
    table_number += 1
    if caption:
        label = p(f"{table_number} lentelė. {caption}")
        label.paragraph_format.space_before = Pt(8)
        label.paragraph_format.space_after = Pt(4)
        label.paragraph_format.keep_with_next = True
    t = doc.add_table(rows=1, cols=len(headers))
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    t.style = "Table Grid"
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        border = OxmlElement("w:" + edge)
        border.set(qn("w:val"), "single")
        border.set(qn("w:sz"), "4")
        border.set(qn("w:color"), "D9D9D9")
        borders.append(border)
    t._tbl.tblPr.append(borders)
    if widths:
        for i, width in enumerate(widths): t.columns[i].width = Cm(width)
    for i, head in enumerate(headers):
        t.rows[0].cells[i].text = head
    for row in rows:
        cells = t.add_row().cells
        for i, val in enumerate(row): cells[i].text = str(val)
    for row in t.rows:
        for i, cell in enumerate(row.cells):
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            if widths: cell.width = Cm(widths[i])
            tc_mar = cell._tc.get_or_add_tcPr().first_child_found_in("w:tcMar")
            if tc_mar is None:
                tc_mar = OxmlElement("w:tcMar")
                cell._tc.get_or_add_tcPr().append(tc_mar)
            for side in ("top", "left", "bottom", "right"):
                margin = OxmlElement("w:" + side)
                margin.set(qn("w:w"), "80")
                margin.set(qn("w:type"), "dxa")
                tc_mar.append(margin)
            for par in cell.paragraphs:
                par.paragraph_format.space_after = Pt(2)
                for run in par.runs: run.font.size = Pt(9)
    for cell in t.rows[0].cells:
        shade = OxmlElement("w:shd")
        shade.set(qn("w:fill"), "EEEEEE")
        cell._tc.get_or_add_tcPr().append(shade)
        for par in cell.paragraphs:
            for run in par.runs: run.bold = True
    repeat_header = OxmlElement("w:tblHeader")
    repeat_header.set(qn("w:val"), "true")
    t.rows[0]._tr.get_or_add_trPr().append(repeat_header)
    return t

# Titulinis puslapis pagal pateikto dėstytojos pavyzdžio struktūrą.
if LOGO.exists(): figure(LOGO, "", 3.5)
p("VILNIAUS GEDIMINO TECHNIKOS UNIVERSITETAS", center=True)
p("FUNDAMENTINIŲ MOKSLŲ FAKULTETAS", center=True)
p("INFORMACINIŲ SISTEMŲ KATEDRA", center=True)
for _ in range(5): p()
p("Saimonas Rozenbergas", center=True)
p("PRIf-24/1", center=True)
for _ in range(2): p()
p("GYVŪNŲ PRIEŽIŪROS PASLAUGŲ SISTEMA", style="Title", center=True)
p("Kursinis projektas", center=True)
for _ in range(5): p()
p("Vertino dr. Jūratė Janutėnaitė-Bogdanienė", center=True)
for _ in range(3): p()
p("Vilnius, 2026", center=True)
doc.add_page_break()

h("TURINYS", 1)
TOC_PAGES = {
    "1. Srities analizė": 3,
    "1.1. Pasirinktos temos aktualumas": 3,
    "1.2. Projekto tikslas ir paskirtis": 3,
    "1.3. Pasirinkta Java technologija ir jos pagrindimas": 3,
    "1.4. Sistemos vartotojai ir bendradarbiaujančios sistemos": 3,
    "1.5. Darbinės srities apibendrinimas": 3,
    "2. Sistemos architektūra": 4,
    "2.1. Naudojamos duomenų struktūros": 4,
    "2.2. Papildomai naudojami paketai ir bibliotekos": 7,
    "2.3. Supaprastinta sistemos realizavimo schema": 8,
    "2.4. Pagrindinės sistemos funkcijos": 8,
    "2.4.1. Prisijungimas ir duomenų izoliavimas": 8,
    "2.4.2. Paslaugos paieška ir rezervavimas": 8,
    "2.4.3. Paslaugos vykdymas ir vertinimas": 9,
    "2.4.4. Susirašinėjimas ir vieši komentarai": 9,
    "3. Sukurta sistema ir jos funkcionalumas": 9,
    "3.1. Darbalaukio programa": 9,
    "3.2. Android programėlė": 10,
    "3.3. Sistemos paleidimas ir naudojimas": 17,
    "3.4. Reikalavimų ir patikros suvestinė": 18,
    "4. Projekto apibendrinimas": 19,
}
for item, level in [
    ("1. Srities analizė", 1), ("1.1. Pasirinktos temos aktualumas", 2),
    ("1.2. Projekto tikslas ir paskirtis", 2), ("1.3. Pasirinkta Java technologija ir jos pagrindimas", 2),
    ("1.4. Sistemos vartotojai ir bendradarbiaujančios sistemos", 2),
    ("1.5. Darbinės srities apibendrinimas", 2), ("2. Sistemos architektūra", 1),
    ("2.1. Naudojamos duomenų struktūros", 2), ("2.2. Papildomai naudojami paketai ir bibliotekos", 2),
    ("2.3. Supaprastinta sistemos realizavimo schema", 2), ("2.4. Pagrindinės sistemos funkcijos", 2),
    ("2.4.1. Prisijungimas ir duomenų izoliavimas", 3),
    ("2.4.2. Paslaugos paieška ir rezervavimas", 3),
    ("2.4.3. Paslaugos vykdymas ir vertinimas", 3),
    ("2.4.4. Susirašinėjimas ir vieši komentarai", 3),
    ("3. Sukurta sistema ir jos funkcionalumas", 1), ("3.1. Darbalaukio programa", 2),
    ("3.2. Android programėlė", 2), ("3.3. Sistemos paleidimas ir naudojimas", 2),
    ("3.4. Reikalavimų ir patikros suvestinė", 2), ("4. Projekto apibendrinimas", 1),
]:
    toc_entry(item, TOC_PAGES.get(item, ""), level)
doc.add_page_break()

h("1. SRITIES ANALIZĖ")
h("1.1. Pasirinktos temos aktualumas", 2)
p("Gyvūnų savininkas dažnai turi atskirai ieškoti paslaugų teikėjo, derinti laiką, perduoti informaciją apie gyvūną ir vėliau teirautis, kaip vyko priežiūra. Vienoje sistemoje sujungti paslaugų katalogas, rezervavimas, susirašinėjimas, priežiūros eiga ir atsiliepimai sumažina šių veiksmų skaičių bei leidžia išsaugoti jų istoriją.")
h("1.2. Projekto tikslas ir paskirtis", 2)
p("Projekto tikslas – sukurti gyvūnų priežiūros paslaugų sistemą keturiems vartotojų tipams. Klientas registruoja gyvūnus, randa ir rezervuoja paslaugą. Prižiūrėtojas tvarko darbo laiką ir fiksuoja atliktą priežiūrą. Įmonės vadovas valdo paslaugas bei darbuotojus. Administratorius prižiūri sistemos duomenis. Darbalaukio programa, REST serveris ir Android programėlė naudoja tą pačią reliacinę duomenų bazę.")
h("1.3. Pasirinkta Java technologija ir jos pagrindimas", 2)
p("Darbalaukio sąsaja sukurta JavaFX ir FXML. Web serveriui naudojamas Spring Boot su REST kontroleriais, o duomenų modelis saugomas per JPA ir Hibernate. Android dalis parašyta Java kalba ir su serveriu keičiasi JSON duomenimis per HTTP. MariaDB saugo bendrus objektus bei jų ryšius. Tokia sandara leidžia atskirti naudotojo sąsają nuo duomenų ir taisyklių, o serverio API naudoti ir testavimo įrankiuose.")
h("1.4. Sistemos vartotojai ir bendradarbiaujančios sistemos", 2)
table(["Vartotojas", "Pagrindiniai veiksmai", "Sąsaja"], [
    ("Klientas", "Gyvūnai, paieška, rezervacijos, žinutės, atsiliepimai, komentarai", "Android"),
    ("Prižiūrėtojas", "Grafikas, paskirtos rezervacijos, priežiūros įrašai, incidentai", "Android"),
    ("Įmonės vadovas", "Paslaugos, darbuotojai, rezervacijų istorija, grafikas", "JavaFX"),
    ("Administratorius", "Sistemos duomenų ir paskyrų priežiūra", "JavaFX ir API"),
], [3.0, 9.7, 3.3], "Sistemos naudotojai ir jų sąsajos")
figure(ROOT / "docs" / "architecture.png", "1 pav. Sistemos kontekstas ir duomenų mainai", 15.5)
h("1.5. Darbinės srities apibendrinimas", 2)
p("Klientui priklauso gyvūnai, o įmonė siūlo paslaugas ir turi darbuotojų. Rezervacija susieja klientą, gyvūną, paslaugą ir prižiūrėtoją. Prie rezervacijos kaupiamos žinutės, incidentai, priežiūros duomenys bei atsiliepimai. Darbo grafikas, pertraukos, atostogos ir vienu metu prižiūrimų gyvūnų limitas lemia laisvų laikų skaičiavimą. Vieši komentarai priklauso įmonės arba individualaus prižiūrėtojo profiliui (CommentProfile) ir gali turėti tėvinį komentarą toje pačioje gijoje.")
figure(ROOT / "docs" / "domain-er.png", "2 pav. Supaprastinta esybių ryšių schema", 14.0)

h("2. SISTEMOS ARCHITEKTŪRA")
h("2.1. Naudojamos duomenų struktūros", 2)
p("Domeno modelį sudaro 18 JPA esybių, CommentProfile sąsaja (įgyvendinama Company ir Employee) ir 5 enum tipai: 16 bendrų esybių, sąsaja ir visi 5 enum tipai suvienodinti modulyje shared/src/main/java, kurį kompiliuoja tiek JavaFX darbalaukio programa, tiek Spring Boot REST serveris, abstrakti User klasė pritaikyta abiem moduliams (REST modulyje papildomai įgyvendina Persistable<Integer>), o Address saugoma darbalaukio modulyje. Pagrindiniai objektai yra User ir jo paveldėtojai Client, Employee, CompanyOwner bei Administrator; taip pat Company (su miesto, adreso ir GPS koordinačių latitude/longitude laukais kelio atstumo skaičiavimui), Pet (įskaitant savininko įkeliamos profilio nuotraukos nuorodą photoUrl), Service, Reservation (su statusReason lauku atmetimo ir atšaukimo priežastims), Message (su perskaitymo laiko žyma readAt ir isUnreadFor / markReadNow metodais), Review, Incident, WorkSchedule, ScheduleBlock, CareLog, CarePhoto ir PublicComment (susietas su įmone arba individualiu prižiūrėtoju per company_id / provider_id). User ir Message paveldėjimas saugomas vienoje lentelėje. Service ir Employee daug su daug ryšiui naudojama Service_User lentelė. EntityIdCounter skiria ID taip, kad ištrinto įrašo numeris nebūtų panaudotas pakartotinai.")
p("Duomenų bazės svetimi raktai saugo ryšių vientisumą. Su rezervacijų istorija susijusi paslauga nešalinama fiziškai – ji pažymima neaktyvia. API papildoma migracija prideda sesijų, darbo grafikų, priežiūros įrašų, nuotraukų ir komentarų lenteles bei Company koordinačių, Pet.photoUrl ir Reservation.statusReason stulpelius. Vientisumo migracija (database/requirements-integrity.sql) prideda privalomų laukų ir 9 CHECK reikšmių apribojimus (įskaitant ck_comment_profile, užtikrinantį, kad komentaras priklausytų arba įmonei, arba prižiūrėtojui, bei vidurnakčio pamainos pabaigą WorkSchedule) ir DB lygmens atsiliepimų unikalumą (reviewSlot / reviewIdentity). Tiek augintinių profilio, tiek priežiūros eigos nuotraukų failai (JPG/PNG iki 5 MB) saugomi atskirai diske per bendrą PhotoStorage komponentą, o duomenų bazėje laikoma tik nuoroda.")
table(["Modelio klasė", "Duomenų bazės lentelė ir svarbus ryšys"], [
    ("User, Client, Employee, CompanyOwner, Administrator", "User; rolė skiriama pagal discriminator lauką; Employee įgyvendina CommentProfile"),
    ("Company, Address, Service, Pet", "Company (su latitude/longitude, įgyvendina CommentProfile), Address, Service, Pet (su photoUrl); paslauga ir adresas priklauso įmonei, gyvūnas klientui"),
    ("Reservation", "Reservation; keturi svetimi raktai jungia klientą, gyvūną, paslaugą ir darbuotoją; saugoma būsena ir statusReason priežastis"),
    ("Message, Review", "Message; atsiliepimas yra pranešimo paveldėtojas su unikaliu reviewSlot / reviewIdentity ir nuorodomis į targetUser arba targetCompany"),
    ("WorkSchedule, ScheduleBlock", "Savaitinis arba konkrečios datos grafikas (įskaitant 00:00 pabaigą ir pajėgumą) ir nedarbo intervalai priskirti darbuotojui"),
    ("CareLog, CarePhoto, Incident", "Vykdymo eiga, prižiūrėtojo nuotraukos ir incidentai susieti su rezervacija"),
    ("PublicComment", "company_id arba provider_id (ck_comment_profile) ir parent_id to paties profilio tėviniam komentarui (neribotas gylis)"),
], [5.3, 9.7], "Pagrindiniai modeliai ir jų ryšiai duomenų bazėje")
figure(ROOT / "docs" / "class-diagram.png", "3 pav. Projekto klasių diagrama. Detalesnė SVG versija yra docs/class-diagram.svg", 16.0)
figure(ROOT / "docs" / "report-assets" / "db-phpmyadmin-tables.png", "4 pav. Bendros MariaDB duomenų bazės pet_care_coursework lentelių struktūra phpMyAdmin aplinkoje", 14.5)
figure(ROOT / "docs" / "report-assets" / "db-phpmyadmin-reservation.png", "5 pav. Rezervacijų (Reservation) lentelės įrašai ir svetimųjų raktų ryšiai MariaDB bazėje", 14.5)
h("2.2. Papildomai naudojami paketai ir bibliotekos", 2)
table(["Technologija", "Paskirtis"], [
    ("JavaFX / FXML", "Darbalaukio langai, lentelės, formos ir įvesties valdikliai"),
    ("Spring Boot Web", "REST maršrutai, JSON užklausos ir atsakymai"),
    ("Spring Data JPA / Hibernate", "Objektų saugojimas bendroje MariaDB bazėje (ddl-auto=validate)"),
    ("MySQL Connector/J", "JDBC ryšys su MariaDB (utf8mb4 koduotė)"),
    ("Android SDK", "Kliento ir prižiūrėtojo mobilioji sąsaja"),
], [5.0, 10.0], "Projektui naudojamos technologijos")
h("2.3. Supaprastinta sistemos realizavimo schema", 2)
p("JavaFX MainController valdo pagrindinius skirtukus ir deleguoja teisių patikrą MainAccessPolicy, lentelių filtravimą MainTableFilter, o DB lygmenyje pagal rolę atrinktų objektų įkėlimą MainDataGraphLoader klasėms; RelatedRecordsController valdo adresų langą („Company addresses“), žinučių perskaitymo fiksavimą („Mark as read“), atsiliepimus ir įmonės profilio komentarus („Profile comments“), ScheduleWindow tvarko darbuotojų grafiką, o AdminRecordsWindow – priežiūros įrašus, nuotraukas ir tiek įmonių, tiek prižiūrėtojų viešus komentarus. REST serveryje paslaugų paieška, filtravimas, rikiavimas ir reitingų agregavimas išskirtas į ServiceCatalogService, prižiūrėtojų profiliai – į ProviderController, kelio atstumo skaičiavimas ir adresų pasiūlymai – į GeoRoutingService bei GeoDistance (OSRM/Nominatim su Haversine atsarginiu skaičiavimu), nuotraukų validavimas ir saugojimas – į PhotoStorage, o laisvų laikų ir vienalaikio pajėgumo skaičiavimas – į bendrą shared modulio EmployeeCalendar bei REST Availability komponentus; prisijungimą ir teises saugo ApiAuth bei TokenFilter. Android programėlėje (paketas lt.petcare.android) Api klasė siunčia Bearer žetoną ir naudoja 8 MB LruCache paveikslėlių spartinantįjį podėlį, SessionManager saugo sesiją, CompanyAdapter atvaizduoja įmonių korteles, o WorkspaceActivity funkcionalumas suskaidytas į dedikuotus ekranų modulius: PetsAndCompaniesScreen (įskaitant prižiūrėtojų sąrašą, profilį ir abiejų tipų viešus komentarus), ServiceSearchScreen, ReservationAndCareScreen, ScheduleScreen bei PetCareLabels.")

h("2.4. Pagrindinės sistemos funkcijos", 2)
h("2.4.1. Prisijungimas ir duomenų izoliavimas", 3)
p("Naudotojas įveda vardą bei slaptažodį. Serveris sutikrina slaptažodį su saugoma sūdyta PBKDF2-HMAC-SHA256 maiša (600 000 iteracijų), atmeta užblokuotą paskyrą ir išduoda sesijos žetoną. Kitose Android užklausose žetonas perduodamas Authorization antrašte. Tiek REST kontroleriai, tiek darbalaukio MainDataGraphLoader ir CustomHibernate užklausos jau duomenų bazės lygmenyje atrenka įrašus pagal rolę, įmonę ir žinutės gavėją: klientui tik jo gyvūnai ir rezervacijos, prižiūrėtojui tik paskirtos rezervacijos, o įmonės vadovui tik jo įmonės darbuotojai, paslaugos, rezervacijos ir jam prieinamos žinutės. Atsijungus sesija panaikinama.")
h("2.4.2. Paslaugos paieška ir rezervavimas", 3)
p("Klientas paslaugų paieškoje naudoja 2×3 greitųjų filtrų tinklelį (miestas, gyvūno rūšis, paslaugos tipas, kainos intervalas, atstumas pagal privalomą miesto ir gatvės adresą arba GPS bei laisvas laikas) ir išplėstinių filtrų langą (gyvūno dydis, paslaugos trukmė, minimalus įvertinimas, užsakymų skaičius, teikimo vieta ir aktyvių/neaktyvių paslaugų prieinamumas). REST API filtruoja ir rikiuoja rezultatus pagal kainą, kelio atstumą (km kelio), konkrečios paslaugos įvertinimą (skaičiuojamą iš aktyvių tos paslaugos rezervacijų klientų atsiliepimų; paslaugoms su 0 užsakymų rodoma „Nauja“) arba užsakymų skaičių (populiarumą). Pasirinkus paslaugą kalendoriuje rodoma artimiausia laisva diena ir konkretūs laisvi laikai. Abiem programoms bendras EmployeeCalendar vienodai tikrina darbuotojo pamainas (įskaitant vidurnaktį besibaigiančias), pertraukas, atostogas ir tikslų maksimalų vienu metu užimtų vietų skaičių bet kuriame intervalo momente – todėl dvi gretimos, tarpusavyje nesikertančios rezervacijos neužblokuoja antros laisvos vietos. Kuriant rezervaciją tikrinama gyvūno nuosavybė, darbuotojo priskyrimas paslaugai, grafikas ir laiko užimtumas.")
h("2.4.3. Paslaugos vykdymas ir vertinimas", 3)
p("Rezervacija pereina per būsenas PENDING, CONFIRMED, IN_PROGRESS ir COMPLETED, arba gali būti atmesta (REJECTED) ar atšaukta (CANCELLED). Prižiūrėtojui ar vadovui atmetant užklausą arba prižiūrėtojui atšaukiant patvirtintą rezervaciją privaloma nurodyti priežastį (statusReason), o klientas atšaukdamas gali pateikti neprivalomą priežastį; ji išsaugoma DB ir matoma rezervacijų sąraše bei detalėse. Prižiūrėtojas pradeda darbą, įrašo atliktus veiksmus, nueitą atstumą, maitinimą, incidentą bei nuotrauką ir užbaigia paslaugą. Po įvykdymo dalyvis gali pateikti 1–5 balų atsiliepimą (prižiūrėtojas papildomai vertina ir gyvūno elgesį). Serveris patikrina dalyvavimą ir neleidžia tam pačiam dalyviui pakartotinai vertinti tos pačios rezervacijos, o per GET /api/ratings/users/{id}/reviews vartotojas gali privačiai peržiūrėti tik savo gautus aktyvius atsiliepimus (kitų paskyrų užklausoms taikoma 403 apsauga).")
h("2.4.4. Susirašinėjimas ir vieši komentarai", 3)
p("Žinutė susieta su rezervacija, siuntėju ir gavėju; prie kiekvienos rezervacijos gali susirašinėti gyvūno savininkas, priskirtas prižiūrėtojas ir paslaugų įmonės vadovas. Android žinutės formoje galima pasirinkti gavėją (prižiūrėtoją/klientą arba įmonės vadovą), kortelėse rodomi siuntėjo ir gavėjo vardai, išsiuntimo bei perskaitymo laikas, redagavimo būsena, o neperskaitytos žinutės vizualiai paryškinamos. Įmonės vadovo darbalaukio lange gauta neperskaityta žinutė paryškinama ir gali būti pažymėta perskaityta („Mark as read“), išsaugant pirmojo perskaitymo laiką (readAt) net autoriui vėliau redagavus tekstą. Tiek įmonės, tiek kiekvieno individualaus prižiūrėtojo profilis turi atskirą viešų komentarų medį (CommentProfile / PublicComment). Naudotojas gali palikti klausimą, atsakyti į bet kurį to paties profilio komentarą ir redaguoti savąjį; parent_id ryšys ir rekursinis medžio atvaizdavimas (DFS) leidžia neribotą atsakymų gylį (patikrinta 10 lygių gija), o administratorius gali pašalinti komentarą išsaugodamas jo atsakymus.")

h("3. SUKURTA SISTEMA IR JOS FUNKCIONALUMAS")
h("3.1. Darbalaukio programa", 2)
p("Paleidus JavaFX programą parodomas prisijungimas, skirtas administratoriui ir įmonės vadovui. Administratoriaus pagrindiniame lange yra gyvūnų, įmonių, paslaugų, rezervacijų, susijusių įrašų ir vartotojų skirtukai, atskiras įmonių adresų valdymo langas („Company addresses“, leidžiantis pridėti, redaguoti ir pašalinti atskirus Address įrašus) bei „Care and comments“ valdymo langas priežiūros įrašams, nuotraukoms ir įmonių bei prižiūrėtojų viešiems komentarams moderuoti. Įmonės vadovas mato tik savo įmonės paslaugas, darbuotojus, rezervacijas ir jam skirtas žinutes, keičia paslaugos informaciją ir kainą (įskaitant palikus tuščius neprivalomus laukus), priskiria darbuotojus, nustato grafiką, žymi gautas žinutes perskaitytomis ir atsako į įmonės profilio komentarus („Profile comments“). Formų klaidos rodomos perspėjimo languose.")
figure(DESKTOP, "6 pav. JavaFX pagrindinio lango rezervacijų skirtukas ir administratoriaus valdikliai", 14.2)
figure(ROOT / "docs" / "report-assets" / "desktop-care-comments.png", "7 pav. JavaFX administratoriaus priežiūros įrašų, nuotraukų nuorodų ir viešų komentarų langas", 14.2)
h("3.2. Android programėlė", 2)
p("Android programėlė sukurta taikant vientisą „Botanical Emerald“ HCI/ŽKS dizaino sistemą (aiškios 48 dp paspaudimo zonos, statusų ženkliukai, kortelės, nesukerpami pranešimai ir lietuviškos etiketės). Klientas gali susikurti paskyrą, prisijungti, registruoti gyvūną ir įkelti augintinio profilio nuotrauką (POST /api/pets/{id}/photo). Augintinio nuotrauka automatiškai atvaizduojama kaip apskrita mini profilio piktograma šalia prisijungusio šeimininko vardo pagrindiniame ekrane, prie augintinio kortelės sąraše „Mano augintiniai“ bei rezervacijos detalėse – taip tiek klientas, tiek prižiūrėtojas iš karto mato, apie kurį augintinį kalbama. Paslaugų paieškoje įdiegtas 2×3 greitųjų filtrų tinklelis (Miestas, Rūšis, Tipas, Kaina, Atstumas, Laikas), išplėstinis filtrų langas ir realaus kelio atstumo skaičiavimas (km kelio) pagal privalomą miesto ir gatvės adresą arba GPS koordinates. Klientas pasirenka kalendoriaus dieną ir laisvą laiką, keičia ar atšaukia rezervaciją (su galimybe nurodyti atšaukimo priežastį), susirašinėja su prižiūrėtoju arba įmonės vadovu, peržiūri priežiūros ataskaitą su prižiūrėtojo įkeltomis nuotraukomis, palieka atsiliepimą ir dalyvauja rekursinėse viešų komentarų diskusijose tiek prie įmonių, tiek naujame „Prižiūrėtojai“ skyriuje prie kiekvieno individualaus prižiūrėtojo profilio (su formatuotu įvertinimu „★ 4.7 / 5.0“). Prižiūrėtojas mato paskirtus darbus, gali patvirtinti, atmesti arba atšaukti rezervaciją privalomai nurodydamas priežastį (statusReason), tvarko savo darbo grafiką, pertraukas ir atostogas, fiksuoja priežiūros eigą, incidentus ir per Android failų parinkiklį įkelia priežiūros nuotraukas kaip paslaugos atlikimo įrodymą. Tiek klientas, tiek prižiūrėtojas paspaudę ant pagrindinio ekrano įvertinimo kortelės („★ Mano įvertinimas“) atveria tik skaitymui skirtą ekraną „Mano atsiliepimai“, kuriame rodomi tik paties naudotojo gauti aktyvūs atsiliepimai su vidurkio suvestine ir išsaugoma būsena pasukus ekraną. Visi neleistini veiksmai ir pakartotiniai paspaudimai apsaugojami kliento sąsajoje bei atmetami REST serveryje.")
android_pair(("android-login.png", "8 pav. Prisijungimo ekranas"), ("android-client-home.png", "9 pav. Kliento pradžia su augintinio mini profilio nuotrauka"))
android_pair(("android-client-pets.png", "10 pav. Mano augintiniai su profilio nuotrauka"), ("android-service-search.png", "11 pav. Paslaugų paieška su 2×3 greitųjų filtrų tinkleliu"))
android_pair(("android-service-search-kaunas.png", "12 pav. Paslaugų filtravimas pagal miestą (Kaunas)"), ("android-reservation-details.png", "13 pav. Rezervacijos detalės su augintinio mini nuotrauka"))
android_pair(("android-messages.png", "14 pav. Susirašinėjimas ir neperskaitytos žinutės išskyrimas"), ("android-message-form.png", "15 pav. Trijų šalių žinutės forma (prižiūrėtojas / vadovas)"))
android_pair(("android-comment-thread.png", "16 pav. Rekursinė viešų komentarų ir atsakymų gija"), ("android-provider-profile.png", "17 pav. Prižiūrėtojo profilis su įvertinimu ir viešais komentarais"))
android_pair(("android-companies.png", "18 pav. Įmonių sąrašas (CompanyAdapter)"), ("android-care-photo-preview.png", "19 pav. Priežiūros eigos nuotraukos peržiūra"))
android_pair(("android-employee-home.png", "20 pav. Prižiūrėtojo pradžia su paspaudžiama įvertinimo kortele"), ("android-my-reviews.png", "21 pav. Privati gautų atsiliepimų peržiūra „Mano atsiliepimai“"))
android_single("android-employee-schedule.png", "22 pav. Prižiūrėtojo darbo grafikas, pertraukos ir atostogos")
figure(ROOT / "docs" / "android-navigation.png", "23 pav. Android ekranų navigacija pagal naudotojo vaidmenį", 15.0)
p("Visi 8–22 pav. pateikti ekranai yra realūs ir užfiksuoti dabartiniame Android emuliatoriuje (Medium_Phone_API_36.0, API 36), programėlei veikiant kartu su Spring Boot REST serveriu ir bendra MariaDB duomenų baze. Per Android sąsają ir automatizuotus emuliatoriaus testus patikrinta kliento registracija, augintinio sukūrimas ir profilio nuotraukos įkėlimas, paslaugų filtravimas ir rikiavimas (įskaitant kelio atstumą km kelio), kalendoriaus laisvų laikų pasirinkimas, rezervacijos sukūrimas, keitimas, atmetimas ir atšaukimas su priežastimi, trijų šalių susirašinėjimas, prižiūrėtojo darbo grafiko ir atostogų valdymas, priežiūros eigos bei nuotraukų peržiūra, atsiliepimų pateikimas, privati „Mano atsiliepimai“ peržiūra (įskaitant ekrano pasukimą) ir rekursinės įmonės bei prižiūrėtojo viešų komentarų gijos.")
doc.add_page_break()
table(["Ekranas", "Veiksmai"], [
    ("Prisijungimas ir registracija", "Serverio adreso pasirinkimas, paskyros sukūrimas ir prisijungimas"),
    ("Kliento pradžia ir augintiniai", "Apskrita augintinio mini nuotrauka, augintinių sąrašas, profilio nuotraukos įkėlimas, redagavimas ir trynimas"),
    ("Paslaugų paieška ir detalės", "2×3 greitieji filtrai, išplėstiniai filtrai, kelio atstumas (km kelio), rikiavimas ir paslaugos informacija"),
    ("Kalendorius ir rezervacijos", "Laisvo laiko pasirinkimas (EmployeeCalendar), rezervavimas, keitimas, atšaukimas su priežastimi ir augintinio mini nuotrauka"),
    ("Žinutės ir atsiliepimai", "3 šalių susirašinėjimas su perskaitymo žymomis bei 1–5 balų vertinimas užbaigus rezervaciją"),
    ("Mano atsiliepimai (tik skait.)", "Privati tik prisijungusio naudotojo gautų aktyvių atsiliepimų suvestinė ir sąrašas (su gyvūno elgesio įvertinimu)"),
    ("Prižiūrėtojai ir profilis", "Prižiūrėtojų sąrašas, profilio įvertinimo kortelė ir individualaus prižiūrėtojo viešų komentarų gija"),
    ("Įmonės ir komentarai", "Įmonių kortelės (CompanyAdapter), paslaugų sąrašas, rekursinės įmonės klausimų ir atsakymų gijos"),
    ("Prižiūrėtojo darbai ir grafikas", "Paskirtų darbų patvirtinimas, atmetimas/atšaukimas su privaloma priežastimi, darbo valandos, pertraukos ir atostogos"),
    ("Priežiūros eiga", "Darbo pradžia ir pabaiga, atlikti veiksmai, atstumas, maitinimas, incidentai ir nuotraukos"),
], [5.2, 9.8], "Android programėlės ekranai ir pagrindiniai veiksmai")
h("3.3. Sistemos paleidimas ir naudojimas", 2)
for item in [
    "Paleisti XAMPP MariaDB. Naujai bazei paeiliui importuoti database/schema.sql, database/rest-api-extension.sql ir database/requirements-integrity.sql; senai bazei taikyti README.md nurodytas migracijas (įskaitant Company koordinačių, Pet.photoUrl, Reservation.statusReason ir PublicComment.provider_id stulpelius).",
    "Paleisti REST serverį komanda ./mvnw -f rest-api/pom.xml spring-boot:run (arba su --server.address=0.0.0.0 fiziniam telefonui LAN tinkle) ir patikrinti GET /api/health.",
    "Paleisti darbalaukio programą komanda ./mvnw javafx:run.",
    "Android Studio atidaryti android-app katalogą (paketas lt.petcare.android); emuliatoriaus serverio adresas yra http://10.0.2.2:8080, o fiziniam įrenginiui palaikomas vietinis tinklo adresas per network_security_config.xml.",
    "REST funkcijas galima atskirai išbandyti IntelliJ HTTP Client failais rest-api/lab3-check.http ir rest-api/requests.http.",
]: bullet(item)

doc.add_page_break()
h("3.4. Reikalavimų ir patikros suvestinė", 2)
table(["Nr.", "Reikalavimas ir patikros apimtis"], [
    ("1", "JavaFX, REST API, Android ir bendra MariaDB su vieningu shared/src/main/java domenu: surinkimas, JPA schemos validacija, sąveika."),
    ("2", "Prisijungimas ir slaptažodžių PBKDF2-HMAC-SHA256 maišos (600 000 iteracijų): REST, JavaFX ir Android prisijungimo bei registracijos testai."),
    ("3", "Rolių duomenų ribos ir blokavimas: DB lygmens vadovo užklausų atranka (MainDataGraphLoader), REST 401/403 integraciniai ir IDOR testai, JavaFX vaidmenų testas."),
    ("4", "Keturi vartotojų tipai: klientas ir prižiūrėtojas Android, vadovas ir administratorius JavaFX."),
    ("5", "Administratoriaus CRUD: JPA ir REST veiksmai; JavaFX „Company addresses“ (adresų kūrimas, keitimas, šalinimas), „Care and comments“ ir kiti valdymo langai patikrinti integraciniu testu."),
    ("6", "Paieškos filtrai, 4 rikiavimai (kaina, atstumas, įvertinimas, populiarumas) ir kelio atstumas (km kelio): ServiceCatalogService ir GeoRoutingService testai bei Android 2×3 greitųjų filtrų E2E testas."),
    ("7", "Vadovo paslaugų (įskaitant kainos keitimą tuščiais neprivalomais laukais), darbuotojų, grafiko ir rezervacijų valdymas (neaktyvinimas vietoj šalinimo): JavaFX integracinis testas ir REST."),
    ("8", "Grafikas, pertraukos, atostogos, vidurnakčio pamainos ir tikslus vienalaikio pajėgumo skaičiavimas (/slots): bendras EmployeeCalendar, REST testai, JavaFX ScheduleWindow ir Android ScheduleScreen."),
    ("9", "Rezervacijų būsenos, leistini perėjimai ir statusReason priežastys (atmetimas / atšaukimas): ReservationRulesTest, REST validacijos ir Android eiga."),
    ("10", "Trijų šalių susirašinėjimas (klientas, prižiūrėtojas, įmonės vadovas), perskaitymo fiksavimas tiek Android, tiek vadovo Desktop lange („Mark as read“, išliekantis readAt) ir redagavimo žymos."),
    ("11", "Priežiūros įrašai, incidentai, prižiūrėtojo nuotraukos ir šeimininko augintinio profilio nuotrauka: REST testai (PhotoStorage) bei Android įkėlimas ir peržiūra."),
    ("12", "Atsiliepimo ribojimai (1–5, gyvūno elgesys, vienas per dalyvį), vidurkis ir privati „Mano atsiliepimai“ peržiūra (GET /api/ratings/users/{id}/reviews, 403 apsauga): REST, DB ir Android patikra."),
    ("13", "Atskiros įmonės ir individualaus prižiūrėtojo viešų komentarų gijos (CommentProfile, parent_id, 10+ lygių DFS medis, autoriaus redagavimas, vadovo atsakymai, admin moderavimas išsaugant atsakymus)."),
], [1.2, 13.8], "Kursinio darbo reikalavimų įgyvendinimas ir patikros apimtis")
verification = p("Automatizuotai patikrai (2026-12-01) paleisti visų trijų modulių testai – iš viso 42/42 sėkmingi: JavaFX darbalaukio ir Hibernate gyvos DB schemos validacijos rinkinys (./mvnw test -Dpetcare.db.it=true -Dpetcare.validate.schema=pet_care_coursework – 18/18 testų sėkmingi), Spring Boot REST API integraciniai ir geografinio maršrutizavimo testai (./mvnw -f rest-api/pom.xml test – 13/13 testų sėkmingi: PetCareApiIntegrationTest, GeoRoutingServiceTest ir GeoDistanceTest), Android vienetiniai testai (./gradlew testDebugUnitTest – 9/9 testų sėkmingi) bei Android emuliatoriaus E2E testai (./gradlew connectedDebugAndroidTest – 2/2 testų sėkmingi).")
verification.paragraph_format.space_before = Pt(10)
p("Papildomai atskiroje MariaDB bazėje atliktas visos rezervacijos eigos bandymas (rest-api/smoke_coursework.py) ir galutinė visų 13 punktų patikra: patvirtintas „Company addresses“ adreso kūrimas, keitimas, šalinimas ir pakartotinis lango atidarymas, vadovo paslaugos kainos keitimas tuščiais neprivalomais laukais, bendras EmployeeCalendar dviejų gretimų pusvalandžio rezervacijų ir vidurnakčio pamainos skaičiavimas, 4 rikiavimo kriterijai su 25 km riba, vadovo žinutės pažymėjimas perskaityta išsaugant pirmojo perskaitymo laiką po redagavimo, 10 lygių atsakymų gija įmonės ir prižiūrėtojo profiliuose bei administratoriaus moderavimas išsaugant atsakymus. REST testai patvirtino rolių teises ir kraštutinius atvejus (403, 404, 409, 400, 401), o gyva patikra Android emuliatoriuje patvirtino visas kliento (klientas) ir prižiūrėtojo (darbuotojas) eigas, įskaitant naują „Prižiūrėtojai“ profilį su formatuotu „★ 4.7 / 5.0“ įvertinimu, be jokių AndroidRuntime klaidų logcat žurnale.")
p("Gyvosios MariaDB duomenų bazės pet_care_coursework audite patikrintos visos 16 utf8mb4 lentelių (13 vartotojų su PBKDF2-SHA256 slaptažodžių maišomis, 4 įmonės su GPS koordinatėmis, 8 paslaugos, 8 augintiniai, 15 rezervacijų su statusReason palaikymu, 10 žinučių – iš jų 6 atsiliepimai, 28 darbo grafiko įrašai, 2 nedarbo pertraukos, 8 priežiūros žurnalai, 4 nuotraukos, 2 incidentai, 2 vieši komentarai su provider_id palaikymu ir 1 adresas). Duomenų vientisumo pažeidimų nerasta (0 klaidų), visi 9 SQL CHECK apribojimai ir 13 EntityIdCounter skaitiklių sinchronizuoti, ankstesnių komentarų ir darbo grafikų įrašai po schemos atnaujinimo išliko nepakitę, o tiek JavaFX, tiek REST API modeliai sėkmingai praėjo Hibernate schemos validaciją (ddl-auto=validate).")

h("4. PROJEKTO APIBENDRINIMAS")
p("Sukurta pilnai veikianti gyvūnų priežiūros paslaugų sistema, apimanti JavaFX darbalaukio programą, Spring Boot REST API, Android mobiliąją programėlę (lt.petcare.android) ir bendrą MariaDB duomenų bazę. Visi 1–13 kursinio darbo reikalavimai įgyvendinti ir patikrinti 42 automatizuotais vienetiniais, integraciniais bei Android emuliatoriaus E2E testais, galutine 13 punktų patikra ir gyvos duomenų bazės auditu.")
p("Projekto eigoje atliktas reikšmingas architektūrinis sutvarkymas: bendras domeno modelis (18 JPA esybių, CommentProfile sąsaja, 5 enum tipai) ir laisvų laikų skaičiavimo variklis EmployeeCalendar suvienodinti modulyje shared/src/main/java, JavaFX MainController suskaidytas į pagalbines klases (MainAccessPolicy, MainTableFilter, MainDataGraphLoader su DB lygmens atranka), REST serveryje išskirti ServiceCatalogService, ProviderController, GeoRoutingService ir PhotoStorage komponentai, o Android WorkspaceActivity padalinta į atskirus ekranų modulius (PetsAndCompaniesScreen, ServiceSearchScreen, ReservationAndCareScreen, ScheduleScreen) su vientisa HCI/ŽKS sąsaja, 2×3 greitųjų filtrų paieška su kelio atstumu (km kelio), rezervacijų atmetimo ir atšaukimo priežastimis (statusReason), privačia „Mano atsiliepimai“ peržiūra, trijų šalių susirašinėjimu, atskiromis įmonių ir prižiūrėtojų rekursinių komentarų gijomis bei apskritomis augintinių mini profilio nuotraukomis. Tolimesnėje sistemos plėtroje būtų tikslinga integruoti momentinius pranešimus (Firebase Cloud Messaging), mokėjimų šliuzą ir debesijos failų saugyklą (pvz., S3) nuotraukoms.")

header = section.header.paragraphs[0]
header.paragraph_format.tab_stops.add_tab_stop(Cm(16.5), WD_TAB_ALIGNMENT.RIGHT)
header.add_run("Saimonas Rozenbergas\tGyvūnų priežiūros paslaugų sistema")
for run in header.runs: run.font.size = Pt(9)
footer = section.footer.paragraphs[0]
footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
footer.paragraph_format.space_before = Pt(4)
footer_border = OxmlElement("w:pBdr")
footer_top = OxmlElement("w:top")
for key, value in (("val", "single"), ("sz", "4"), ("color", "B7B7B7"), ("space", "4")):
    footer_top.set(qn("w:" + key), value)
footer_border.append(footer_top)
footer._p.get_or_add_pPr().append(footer_border)
page_field = OxmlElement("w:fldSimple")
page_field.set(qn("w:instr"), "PAGE")
footer._p.append(page_field)

doc.save(OUT)
print(OUT)
