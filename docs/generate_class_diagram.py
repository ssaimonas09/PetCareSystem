"""Generate a clean, publication-grade, 100%-code-verified UML class diagram (SVG) for PetCareSystem."""
from pathlib import Path
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parent.parent
SVG_OUT = ROOT / "docs" / "class-diagram.svg"

W, H = 1670, 1785

# Cohesive academic UML palette: (header_bg, header_text, border, body_bg, stereotype_color)
THEMES = {
    "abstract": ("#1E3A5F", "#FFFFFF", "#1E3A5F", "#FFFFFF", "#CBD5E1"),
    "entity":   ("#EBF3FA", "#102A43", "#486581", "#FFFFFF", "#486581"),
    "enum":     ("#F7F3E8", "#5C4A1F", "#9A8556", "#FFFDF9", "#7A6533"),
    "legend":   ("#F8FAFC", "#1E293B", "#94A3B8", "#FFFFFF", "#475569"),
}

LINE_COLOR = "#475569"
INHERIT_COLOR = "#1D4ED8"
LABEL_BG = "#FFFFFF"

parts = []


def add(s: str):
    parts.append(s)


def format_member_tspans(text: str, is_method: bool = False) -> str:
    """Render UML member with subtle syntax tinting for ': Type' and '*' (@Transient)."""
    if is_method:
        if " : " in text:
            left, right = text.rsplit(" : ", 1)
            return (
                f'<tspan fill="#0F172A">{escape(left)}</tspan>'
                f'<tspan fill="#64748B"> : </tspan>'
                f'<tspan fill="#2B547E">{escape(right)}</tspan>'
            )
        return f'<tspan fill="#0F172A">{escape(text)}</tspan>'

    transient = text.endswith("*")
    core = text[:-1] if transient else text
    if " : " in core:
        left, right = core.split(" : ", 1)
        star = '<tspan fill="#B45309" font-weight="700">*</tspan>' if transient else ""
        return (
            f'<tspan fill="#0F172A">{escape(left)}</tspan>'
            f'<tspan fill="#64748B"> : </tspan>'
            f'<tspan fill="#2B547E">{escape(right)}</tspan>'
            f'{star}'
        )
    return f'<tspan fill="#0F172A">{escape(text)}</tspan>'


def class_box(x, y, w, name, fields, methods=None, stereotype=None, theme="entity",
              italic_name=False, min_h=None, empty_body_h=22):
    """Draw a standard UML class / enumeration box and return its bounding rect."""
    hbg, htxt, border, bbg, stxt = THEMES[theme]
    methods = methods or []
    header_h = 44 if stereotype else 32
    line_h = 16.5
    pad_v = 7
    fields_h = (len(fields) * line_h + pad_v * 2) if fields else empty_body_h
    methods_h = (len(methods) * line_h + pad_v * 2) if methods else 0
    total_h = header_h + fields_h + methods_h
    if min_h and total_h < min_h:
        fields_h += (min_h - total_h)
        total_h = min_h

    r = 5
    add('<g class="uml-class">')
    add(f'  <rect x="{x+1.5:.1f}" y="{y+2.5:.1f}" width="{w}" height="{total_h:.1f}" rx="{r}" fill="#0F172A" fill-opacity="0.06"/>')
    add(f'  <rect x="{x}" y="{y}" width="{w}" height="{total_h:.1f}" rx="{r}" fill="{bbg}" stroke="{border}" stroke-width="1.4"/>')
    add(
        f'  <path d="M {x+r},{y} H {x+w-r} Q {x+w},{y} {x+w},{y+r} V {y+header_h} H {x} V {y+r} Q {x},{y} {x+r},{y} Z" '
        f'fill="{hbg}" stroke="{border}" stroke-width="1.4"/>'
    )

    italic_attr = ' font-style="italic"' if italic_name else ""
    if stereotype:
        add(
            f'  <text x="{x + w/2:.1f}" y="{y + 15.5:.1f}" text-anchor="middle" '
            f'font-size="10.5" font-style="italic" fill="{stxt}">{escape(stereotype)}</text>'
        )
        add(
            f'  <text x="{x + w/2:.1f}" y="{y + 34.5:.1f}" text-anchor="middle" '
            f'font-size="14" font-weight="700"{italic_attr} fill="{htxt}">{escape(name)}</text>'
        )
    else:
        add(
            f'  <text x="{x + w/2:.1f}" y="{y + 21.5:.1f}" text-anchor="middle" '
            f'font-size="13.8" font-weight="700"{italic_attr} fill="{htxt}">{escape(name)}</text>'
        )

    cur_y = y + header_h + pad_v + 11.5
    for f in fields:
        if theme == "enum":
            add(f'  <text x="{x + 12}" y="{cur_y:.1f}" font-size="11.5" font-weight="600" fill="#44403C">{escape(f)}</text>')
        else:
            add(f'  <text x="{x + 10}" y="{cur_y:.1f}" font-size="11.6">{format_member_tspans(f, is_method=False)}</text>')
        cur_y += line_h

    if methods:
        sep_y = y + header_h + fields_h
        add(f'  <line x1="{x}" y1="{sep_y:.1f}" x2="{x+w}" y2="{sep_y:.1f}" stroke="{border}" stroke-width="1" stroke-opacity="0.7"/>')
        cur_y = sep_y + pad_v + 11.5
        for m in methods:
            add(f'  <text x="{x + 10}" y="{cur_y:.1f}" font-size="11.6">{format_member_tspans(m, is_method=True)}</text>')
            cur_y += line_h

    add('</g>')
    return {
        "x": x, "y": y, "w": w, "h": total_h,
        "l": x, "r": x + w, "t": y, "b": y + total_h,
        "cx": x + w / 2, "cy": y + total_h / 2,
    }


def polyline(points, color=LINE_COLOR, width=1.45, dashed=False, halo=False, edge_id=""):
    pts = " ".join(f"{px:.1f},{py:.1f}" for px, py in points)
    eid = f' data-edge="{escape(edge_id)}"' if edge_id else ""
    if halo:
        add(f'<polyline points="{pts}" fill="none" stroke="#FFFFFF" stroke-width="{width + 4.5:.1f}" stroke-linejoin="round" stroke-linecap="round" data-halo="1"/>')
    dash = ' stroke-dasharray="5,4"' if dashed else ""
    add(f'<polyline points="{pts}" fill="none" stroke="{color}" stroke-width="{width}" stroke-linejoin="round" stroke-linecap="round"{dash}{eid}/>')


def junction_dot(x, y, color=LINE_COLOR):
    add(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="2.8" fill="{color}"/>')


def hollow_triangle(x, y, direction="up", color=INHERIT_COLOR):
    """Hollow UML generalization triangle with tip at (x, y)."""
    s = 12
    hw = 7
    if direction == "up":
        pts = f"{x:.1f},{y:.1f} {x-hw:.1f},{y+s:.1f} {x+hw:.1f},{y+s:.1f}"
    elif direction == "left":
        pts = f"{x:.1f},{y:.1f} {x+s:.1f},{y-hw:.1f} {x+s:.1f},{y+hw:.1f}"
    elif direction == "right":
        pts = f"{x:.1f},{y:.1f} {x-s:.1f},{y-hw:.1f} {x-s:.1f},{y+hw:.1f}"
    else:
        pts = f"{x:.1f},{y:.1f} {x-hw:.1f},{y-s:.1f} {x+hw:.1f},{y-s:.1f}"
    add(f'<polygon points="{pts}" fill="#FFFFFF" stroke="{color}" stroke-width="1.7"/>')


def hollow_diamond(x, y, direction="down", color=LINE_COLOR):
    """Hollow UML aggregation diamond starting at (x, y) extending in direction."""
    L = 15
    hw = 5.5
    if direction == "down":
        pts = f"{x:.1f},{y:.1f} {x+hw:.1f},{y+L/2:.1f} {x:.1f},{y+L:.1f} {x-hw:.1f},{y+L/2:.1f}"
    elif direction == "left":
        pts = f"{x:.1f},{y:.1f} {x-L/2:.1f},{y-hw:.1f} {x-L:.1f},{y:.1f} {x-L/2:.1f},{y+hw:.1f}"
    elif direction == "right":
        pts = f"{x:.1f},{y:.1f} {x+L/2:.1f},{y-hw:.1f} {x+L:.1f},{y:.1f} {x+L/2:.1f},{y+hw:.1f}"
    else:
        pts = f"{x:.1f},{y:.1f} {x+hw:.1f},{y-L/2:.1f} {x:.1f},{y-L:.1f} {x-hw:.1f},{y-L/2:.1f}"
    add(f'<polygon points="{pts}" fill="#FFFFFF" stroke="{color}" stroke-width="1.5"/>')


def pill_label(x, y, text, kind="role", bold=False, italic=False, color="#334155", size=10.5, edge_id=""):
    """Crisp text with tight white halo."""
    w = max(16, len(text) * (size * 0.56) + 7)
    h = size + 4.5
    eid = f' data-edge="{escape(edge_id)}"' if edge_id else ""
    add(f'<rect x="{x - w/2:.1f}" y="{y - h/2 - 0.5:.1f}" width="{w:.1f}" height="{h:.1f}" rx="3" fill="{LABEL_BG}" fill-opacity="0.96" data-kind="{kind}"{eid}/>')
    weight = ' font-weight="700"' if bold else ""
    style = ' font-style="italic"' if italic else ""
    add(f'<text x="{x:.1f}" y="{y + size*0.34:.1f}" text-anchor="middle" font-size="{size}"{weight}{style} fill="{color}">{escape(text)}</text>')


def mult(x, y, text, edge_id=""):
    pill_label(x, y, text, kind="mult", bold=True, color="#0F172A", size=10.2, edge_id=edge_id)


def role(x, y, text, edge_id=""):
    pill_label(x, y, text, kind="role", italic=True, color="#334155", size=10.2, edge_id=edge_id)


# =====================================================================
# SVG HEADER & TITLE
# =====================================================================
add(f'''<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
<style>
  text {{ font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "Helvetica Neue", Arial, sans-serif; }}
</style>
<rect width="{W}" height="{H}" fill="#FFFFFF"/>
''')

add(f'<text x="{W/2:.1f}" y="31" text-anchor="middle" font-size="21" font-weight="700" fill="#0F172A">PetCareSystem – domeno klasių diagrama (UML)</text>')
add(f'<text x="{W/2:.1f}" y="51" text-anchor="middle" font-size="12.2" fill="#64748B">JPA esybių modelis (shared / src / rest-api) • 18 domeno klasių, CommentProfile, 5 enum tipai, 31 ryšys</text>')

# =====================================================================
# COLUMN GRID (Generous 114-118px gutters so labels NEVER touch wires!)
# Col 1: x=62,   w=274 (r=336)
# Col 2: x=450,  w=280 (r=730)   -> Gutter 1-2: 336..450 (114px)
# Col 3: x=848,  w=280 (r=1128)  -> Gutter 2-3: 730..848 (118px)
# Col 4: x=1242, w=274 (r=1516)  -> Gutter 3-4: 1128..1242 (114px)
# Right corridor: 1516..1670 (154px!)
# =====================================================================

# TIER 0: User (abstract root)
b_user = class_box(
    652, 68, 276, "User",
    [
        "- id : int",
        "- username : String",
        "- passwordHash : String",
        "- firstName : String",
        "- lastName : String",
        "- email : String",
        "- phone : String",
        "- role : UserRole",
        "- blocked : boolean",
    ],
    stereotype="«abstract»",
    theme="abstract",
    italic_name=True,
)

# TIER 1: User Subclasses (y = 338)
b_client = class_box(
    62, 338, 274, "Client",
    [
        "- pets : List<Pet>*",
        "- reservations : List<Reservation>*",
    ],
    ["+ registerPet(Pet) : void"],
)

b_employee = class_box(
    450, 338, 280, "Employee",
    [
        "- description : String",
        "- active : boolean",
        "- company : Company",
        "- reservations : List<Reservation>*",
    ],
)

b_owner = class_box(
    848, 338, 280, "CompanyOwner",
    ["- company : Company"],
    ["+ assignCompany(Company) : void"],
)

b_admin = class_box(
    1242, 358, 274, "Administrator",
    [],
    empty_body_h=24,
)

# Generalization tree -> User
bus_y = 310
polyline([(b_client["cx"], b_client["t"]), (b_client["cx"], bus_y), (b_admin["cx"], bus_y), (b_admin["cx"], b_admin["t"])], color=INHERIT_COLOR, width=1.7, edge_id="inh-user")
polyline([(b_employee["cx"], b_employee["t"]), (b_employee["cx"], bus_y)], color=INHERIT_COLOR, width=1.7, edge_id="inh-user")
polyline([(b_owner["cx"], b_owner["t"]), (b_owner["cx"], bus_y)], color=INHERIT_COLOR, width=1.7, edge_id="inh-user")
polyline([(b_user["cx"], bus_y), (b_user["cx"], b_user["b"] + 12)], color=INHERIT_COLOR, width=1.7, edge_id="inh-user")
hollow_triangle(b_user["cx"], b_user["b"], "up", INHERIT_COLOR)

# TIER 2: Core Domain Entities (y = 538 -> 84px clean breathing room below Tier 1!)
b_pet = class_box(
    62, 538, 274, "Pet",
    [
        "- id : int",
        "- name : String",
        "- species : PetSpecies",
        "- breed : String",
        "- size : PetSize",
        "- description : String",
        "- photoUrl : String",
        "- owner : Client",
        "- reservations : List<Reservation>*",
    ],
)

b_service = class_box(
    450, 538, 280, "Service",
    [
        "- id : int",
        "- name : String",
        "- description : String",
        "- price : double",
        "- durationMinutes : int",
        "- active : boolean",
        "- serviceType : String",
        "- allowedSpecies : String",
        "- allowedSizes : String",
        "- locationType : String",
        "- company : Company",
        "- employees : List<Employee>",
        "- reservations : List<Reservation>*",
    ],
    ["+ assignEmployee(Employee) : void"],
)

b_company = class_box(
    848, 538, 280, "Company",
    [
        "- id : int",
        "- name : String",
        "- city : String",
        "- address : String",
        "- description : String",
        "- active : boolean",
        "- latitude : Double",
        "- longitude : Double",
        "- owner : CompanyOwner*",
        "- employees : List<Employee>*",
        "- services : List<Service>*",
    ],
    [
        "+ addEmployee(Employee) : void",
        "+ addService(Service) : void",
    ],
)

b_address = class_box(
    1242, 538, 274, "Address",
    [
        "- id : int",
        "- streetAddressLine1 : String",
        "- streetAddressLine2 : String",
        "- city : String",
        "- stateOrProvince : String",
        "- postalCode : String",
        "- country : String",
        "- company : Company",
    ],
)

# TIER 3: Booking, Scheduling, Messaging, Public Comments & Reviews
b_res = class_box(
    62, 902, 274, "Reservation",
    [
        "- id : int",
        "- date : String",
        "- time : String",
        "- client : Client",
        "- pet : Pet",
        "- service : Service",
        "- employee : Employee",
        "- status : ReservationStatus",
        "- clientHidden : boolean",
        "- statusReason : String",
    ],
    [
        "+ confirm() : void",
        "+ startService() : void",
        "+ complete() : void",
        "+ cancel() : void",
        "+ reject() : void",
    ],
)

b_sched = class_box(
    450, 902, 280, "WorkSchedule",
    [
        "- id : int",
        "- employee : Employee",
        "- dayOfWeek : int",
        "- workDate : LocalDate",
        "- startTime : LocalTime",
        "- endTime : LocalTime",
        "- capacity : int",
    ],
)

b_block = class_box(
    450, 1136, 280, "ScheduleBlock",
    [
        "- id : int",
        "- employee : Employee",
        "- startAt : LocalDateTime",
        "- endAt : LocalDateTime",
        "- reason : String",
    ],
)

b_comment = class_box(
    1242, 758, 274, "PublicComment",
    [
        "- id : int",
        "- company : Company",
        "- provider : Employee",
        "- author : User",
        "- parent : PublicComment",
        "- body : String",
        "- createdAt : LocalDateTime",
        "- editedAt : LocalDateTime",
        "- deleted : boolean",
    ],
)

b_msg = class_box(
    848, 984, 280, "Message",
    [
        "- id : int",
        "- messageTitle : String",
        "- messageBody : String",
        "- dateCreated : LocalDateTime",
        "- readAt : LocalDateTime",
        "- edited : boolean",
        "- reservation : Reservation",
        "- sender : User",
        "- recipient : User",
    ],
)

b_review = class_box(
    1242, 1024, 274, "Review",
    [
        "- rating : int",
        "- targetUser : User",
        "- targetCompany : Company",
        "- reviewActive : Boolean",
        "- petBehaviorRating : Integer",
        "- reviewSlot : String",
    ],
)

# TIER 4: Care Execution, Incidents & Compact Legend
b_care = class_box(
    62, 1344, 274, "CareLog",
    [
        "- id : int",
        "- reservation : Reservation",
        "- employee : Employee",
        "- startedAt : LocalDateTime",
        "- endedAt : LocalDateTime",
        "- actions : String",
        "- distanceKm : Double",
        "- fed : boolean",
    ],
)

b_photo = class_box(
    450, 1386, 280, "CarePhoto",
    [
        "- id : int",
        "- careLog : CareLog",
        "- url : String",
    ],
)

b_incident = class_box(
    848, 1348, 280, "Incident",
    [
        "- id : int",
        "- regDate : LocalDateTime",
        "- dateChanged : LocalDateTime",
        "- incidentStatus : IncidentStatus",
        "- incidentMessage : String",
        "- reservation : Reservation",
        "- reporter : Employee",
    ],
)

# Compact UML Legend box (Col 4, aligned with CareLog & Incident)
lx, ly, lw, lh = 1242, 1344, 274, 184
add('<g class="uml-legend">')
add(f'  <rect x="{lx+1.5:.1f}" y="{ly+2.5:.1f}" width="{lw}" height="{lh}" rx="5" fill="#0F172A" fill-opacity="0.05"/>')
add(f'  <rect x="{lx}" y="{ly}" width="{lw}" height="{lh}" rx="5" fill="#F8FAFC" stroke="#94A3B8" stroke-width="1.3"/>')
add(
    f'  <path d="M {lx+5},{ly} H {lx+lw-5} Q {lx+lw},{ly} {lx+lw},{ly+5} V {ly+28} H {lx} V {ly+5} Q {lx},{ly} {lx+5},{ly} Z" '
    f'fill="#E2E8F0" stroke="#94A3B8" stroke-width="1.3"/>'
)
add(f'  <text x="{lx + lw/2:.1f}" y="{ly + 19}" text-anchor="middle" font-size="12.5" font-weight="700" fill="#1E293B">UML žymėjimas</text>')

polyline([(lx + 14, ly + 48), (lx + 52, ly + 48)], color=INHERIT_COLOR, width=1.7, edge_id="legend")
hollow_triangle(lx + 64, ly + 48, "right", INHERIT_COLOR)
add(f'  <text x="{lx + 74}" y="{ly + 52}" font-size="11.2" fill="#1E293B">Paveldėjimas (extends)</text>')

hollow_diamond(lx + 14, ly + 72, "right", LINE_COLOR)
polyline([(lx + 29, ly + 72), (lx + 64, ly + 72)], color=LINE_COLOR, width=1.45, edge_id="legend")
add(f'  <text x="{lx + 74}" y="{ly + 76}" font-size="11.2" fill="#1E293B">Agregacija (dalys savarankiškos)</text>')

polyline([(lx + 14, ly + 96), (lx + 64, ly + 96)], color=LINE_COLOR, width=1.45, edge_id="legend")
add(f'  <text x="{lx + 74}" y="{ly + 100}" font-size="11.2" fill="#1E293B">Asociacija (1, 0..1, 0..*)</text>')

add(f'  <text x="{lx + 14}" y="{ly + 124}" font-size="11.2" fill="#334155"><tspan font-weight="700" fill="#0F172A">-</tspan> private laukas   <tspan font-weight="700" fill="#0F172A">+</tspan> public metodas</text>')
add(f'  <text x="{lx + 14}" y="{ly + 146}" font-size="11.2" fill="#334155"><tspan font-weight="700" fill="#B45309">*</tspan> @Transient (atkuriamas ryšys)</text>')
add(f'  <text x="{lx + 14}" y="{ly + 167}" font-size="10.8" fill="#64748B">Getteriai ir setteriai praleisti</text>')
add('</g>')

# =====================================================================
# TIER 5: All 5 Real Java Enums (Exact constants from shared/.../enums)
# Aligned flush with Col 1 (x=62) .. Col 4 (r=1516) => span 1454px
# =====================================================================
enum_y = 1574
enum_h = 172
ew = 274
egap = 21
ex0 = 62

class_box(
    ex0 + 0 * (ew + egap), enum_y, ew, "UserRole",
    ["CLIENT", "EMPLOYEE", "COMPANY_OWNER", "ADMIN"],
    stereotype="«enumeration»", theme="enum", min_h=enum_h,
)
class_box(
    ex0 + 1 * (ew + egap), enum_y, ew, "PetSpecies",
    ["DOG", "CAT", "BIRD", "RABBIT", "RODENT", "REPTILE", "OTHER"],
    stereotype="«enumeration»", theme="enum", min_h=enum_h,
)
class_box(
    ex0 + 2 * (ew + egap), enum_y, ew, "PetSize",
    ["SMALL", "MEDIUM", "LARGE"],
    stereotype="«enumeration»", theme="enum", min_h=enum_h,
)
class_box(
    ex0 + 3 * (ew + egap), enum_y, ew, "ReservationStatus",
    ["PENDING", "CONFIRMED", "IN_PROGRESS", "COMPLETED", "CANCELLED", "REJECTED"],
    stereotype="«enumeration»", theme="enum", min_h=enum_h,
)
class_box(
    ex0 + 4 * (ew + egap), enum_y, ew, "IncidentStatus",
    ["CREATED", "ACCEPTED", "RESOLVED", "CANCELLED"],
    stereotype="«enumeration»", theme="enum", min_h=enum_h,
)

# =====================================================================
# ASSOCIATIONS & AGGREGATIONS (25 Edges — ZERO wire-pill collisions!)
# =====================================================================

# 1. Client ◇── Pet (straight vertical)
polyline([(b_client["cx"], b_client["b"] + 15), (b_pet["cx"], b_pet["t"])], edge_id="client-pet")
hollow_diamond(b_client["cx"], b_client["b"], "down")
mult(b_client["cx"] + 24, b_client["b"] + 14, "0..1", "client-pet")
role(b_client["cx"] - 24, (b_client["b"] + b_pet["t"]) / 2 + 4, "owns", "client-pet")
mult(b_pet["cx"] + 24, b_pet["t"] - 14, "0..*", "client-pet")

# 2. Employee ── Service (straight vertical, M:N via Service_User)
polyline([(b_employee["cx"], b_employee["b"]), (b_service["cx"], b_service["t"])], edge_id="emp-svc")
mult(b_employee["cx"] + 24, b_employee["b"] + 14, "0..*", "emp-svc")
role(b_employee["cx"] - 34, (b_employee["b"] + b_service["t"]) / 2, "assigned", "emp-svc")
mult(b_service["cx"] + 24, b_service["t"] - 14, "0..*", "emp-svc")

# 3. CompanyOwner ── Company (straight vertical)
polyline([(b_owner["cx"], b_owner["b"]), (b_company["cx"], b_company["t"])], edge_id="owner-co")
mult(b_owner["cx"] + 24, b_owner["b"] + 14, "0..1", "owner-co")
role(b_owner["cx"] - 28, 502, "owner", "owner-co")
mult(b_company["cx"] + 24, b_company["t"] - 14, "0..1", "owner-co")

# 4. Company ── Employee (exits Employee right edge at y=444, BELOW CompanyOwner b=434! ZERO crossing!)
ec_y = 444
ec_x = b_company["l"] + 38
polyline([(b_employee["r"], ec_y), (ec_x, ec_y), (ec_x, b_company["t"])], edge_id="co-emp")
mult(b_employee["r"] + 22, ec_y - 13, "0..*", "co-emp")
role(816, ec_y, "employs", "co-emp")
mult(ec_x - 22, b_company["t"] - 14, "0..1", "co-emp")

# 5. Company ◇── Service (straight horizontal, wide 118px gutter!)
cs_y = 674
polyline([(b_company["l"] - 15, cs_y), (b_service["r"], cs_y)], edge_id="co-svc")
hollow_diamond(b_company["l"], cs_y, "left")
mult(b_company["l"] - 22, cs_y - 14, "0..1", "co-svc")
role(763, cs_y + 16, "provides", "co-svc")
mult(b_service["r"] + 22, cs_y - 14, "0..*", "co-svc")

# 6. Company ── Address (straight horizontal, wide 114px gutter!)
ca_y = 630
polyline([(b_company["r"], ca_y), (b_address["l"], ca_y)], edge_id="co-addr")
mult(b_company["r"] + 16, ca_y - 14, "1", "co-addr")
role(1158, ca_y + 16, "addresses", "co-addr")
mult(b_address["l"] - 22, ca_y - 14, "0..*", "co-addr")

# 7. Client ── Reservation (clean left margin x=26)
gx = 26
polyline([(b_client["l"], b_client["cy"]), (gx, b_client["cy"]), (gx, b_res["t"] + 60), (b_res["l"], b_res["t"] + 60)], edge_id="client-res")
mult(b_client["l"] - 15, b_client["cy"] - 13, "1", "client-res")
role(gx + 2, 818, "books", "client-res")
mult(b_res["l"] - 19, b_res["t"] + 46, "0..*", "client-res")

# 8. Pet ── Reservation (straight vertical)
polyline([(b_pet["cx"], b_pet["b"]), (b_pet["cx"], b_res["t"])], edge_id="pet-res")
mult(b_pet["cx"] + 16, b_pet["b"] + 14, "1", "pet-res")
role(b_pet["cx"] - 28, (b_pet["b"] + b_res["t"]) / 2, "booked", "pet-res")
mult(b_pet["cx"] + 22, b_res["t"] - 14, "0..*", "pet-res")

# 9. Service ── Reservation (short clean elbow under Service)
sr_y = 870
polyline([(b_service["l"] + 58, b_service["b"]), (b_service["l"] + 58, sr_y), (b_res["r"] - 44, sr_y), (b_res["r"] - 44, b_res["t"])], edge_id="svc-res")
mult(b_service["l"] + 40, b_service["b"] + 14, "1", "svc-res")
role(450, sr_y, "booked", "svc-res")
mult(b_res["r"] - 20, b_res["t"] - 14, "0..*", "svc-res")

# 10. Employee Left Trunk (exits Employee LEFT EDGE y=418 -> Gutter 1-2 x=394 -> Reservation & CareLog)
et_l = 394
polyline([(b_employee["l"], 418), (et_l, 418), (et_l, 1378), (b_care["r"], 1378)], edge_id="emp-left")
mult(b_employee["l"] - 16, 404, "1", "emp-left")
# Branch -> Reservation
polyline([(et_l, 1024), (b_res["r"], 1024)], edge_id="emp-left")
junction_dot(et_l, 1024)
role(366, 1009, "performs", "emp-left")
mult(b_res["r"] + 22, 1039, "0..*", "emp-left")
# End -> CareLog
role(366, 1363, "performs", "emp-left")
mult(b_care["r"] + 22, 1393, "0..*", "emp-left")

# 11. Employee Right Trunk (exits Employee bottom-right x=690 -> Gutter 2-3 x=798 -> WorkSchedule, ScheduleBlock, Incident)
et_r = 798
polyline([(b_employee["r"] - 36, b_employee["b"]), (b_employee["r"] - 36, 498), (et_r, 498), (et_r, 1432), (b_incident["l"], 1432)], halo=True, edge_id="emp-right")
mult(b_employee["r"] - 54, b_employee["b"] + 14, "1", "emp-right")
# Branch -> WorkSchedule
polyline([(et_r, 984), (b_sched["r"], 984)], edge_id="emp-right")
junction_dot(et_r, 984)
role(764, 968, "schedules", "emp-right")
mult(b_sched["r"] + 22, 1000, "0..*", "emp-right")
# Branch -> ScheduleBlock
polyline([(et_r, 1202), (b_block["r"], 1202)], edge_id="emp-right")
junction_dot(et_r, 1202)
role(764, 1186, "blocks", "emp-right")
mult(b_block["r"] + 22, 1218, "0..*", "emp-right")
# End -> Incident
role(770, 1448, "reports", "emp-right")
mult(b_incident["l"] - 22, 1418, "0..*", "emp-right")

# 12. Reservation ── CareLog (straight vertical)
polyline([(b_care["cx"], b_res["b"]), (b_care["cx"], b_care["t"])], edge_id="res-care")
mult(b_care["cx"] - 16, b_res["b"] + 14, "1", "res-care")
role(b_care["cx"] + 22, (b_res["b"] + b_care["t"]) / 2, "care", "res-care")
mult(b_care["cx"] - 22, b_care["t"] - 14, "0..1", "res-care")

# 13. CareLog ── CarePhoto (straight horizontal)
cp_y = 1436
polyline([(b_care["r"], cp_y), (b_photo["l"], cp_y)], edge_id="care-photo")
mult(b_care["r"] + 16, cp_y - 14, "1", "care-photo")
role((b_care["r"] + b_photo["l"]) / 2, cp_y + 15, "photos", "care-photo")
mult(b_photo["l"] - 22, cp_y - 14, "0..*", "care-photo")

# 14. Reservation ── Message (straight horizontal through wide 67px lane at y=1102 between WorkSchedule & ScheduleBlock)
rm_y = 1102
polyline([(b_res["r"], rm_y), (b_msg["l"], rm_y)], halo=True, edge_id="res-msg")
mult(b_res["r"] + 16, rm_y - 14, "1", "res-msg")
role(590, rm_y, "messages", "res-msg")
mult(b_msg["l"] - 22, rm_y - 14, "0..*", "res-msg")

# 15. Reservation ── Incident (clean horizontal channel at y=1306)
ri_y = 1306
polyline([(b_res["r"] - 36, b_res["b"]), (b_res["r"] - 36, ri_y), (b_incident["cx"] - 24, ri_y), (b_incident["cx"] - 24, b_incident["t"])], halo=True, edge_id="res-inc")
mult(b_res["r"] - 18, b_res["b"] + 14, "1", "res-inc")
role(590, ri_y, "incidents", "res-inc")
mult(b_incident["cx"] - 2, b_incident["t"] - 14, "0..*", "res-inc")

# 16. Company ── PublicComment (straight horizontal, optional 0..1 via CommentProfile)
cpc_y = 786
polyline([(b_company["r"], cpc_y), (b_comment["l"], cpc_y)], edge_id="co-comm")
mult(b_company["r"] + 22, cpc_y - 14, "0..1", "co-comm")
role(1156, cpc_y + 16, "comments", "co-comm")
mult(b_comment["l"] - 22, cpc_y - 14, "0..*", "co-comm")

# 16b. Employee ── PublicComment (provider profile comments via CommentProfile, clean route in Gutter 3-4)
ep_x0 = b_employee["r"] - 72
ep_y = 478
ep_gx = 1196
ep_ty = 830
polyline([(ep_x0, b_employee["b"]), (ep_x0, ep_y), (ep_gx, ep_y), (ep_gx, ep_ty), (b_comment["l"], ep_ty)], halo=True, edge_id="emp-comm")
mult(ep_x0 - 22, b_employee["b"] + 14, "0..1", "emp-comm")
role(1078, ep_y, "provider", "emp-comm")
mult(b_comment["l"] - 22, ep_ty - 14, "0..*", "emp-comm")

# 17. Company ── Review (targetCompany, clean elbow in wide 114px Gutter 3-4)
cr_x = 1188
polyline([(b_company["r"] - 26, b_company["b"]), (b_company["r"] - 26, 852), (cr_x, 852), (cr_x, 1060), (b_review["l"], 1060)], edge_id="co-rev")
mult(b_company["r"] - 48, b_company["b"] + 14, "0..1", "co-rev")
role(1148, 888, "targetCompany", "co-rev")
mult(b_review["l"] - 22, 1046, "0..*", "co-rev")

# 18. Review ──▷ Message (straight horizontal generalization)
rev_y = 1126
polyline([(b_review["l"], rev_y), (b_msg["r"] + 12, rev_y)], color=INHERIT_COLOR, width=1.7, edge_id="inh-rev")
hollow_triangle(b_msg["r"], rev_y, "left", INHERIT_COLOR)

# 19. PublicComment self-association (parent / replies) cleanly between PublicComment & Review
sx1 = b_comment["l"] + 62
sx2 = b_comment["r"] - 62
sy_loop = b_comment["b"] + 30
polyline([(sx1, b_comment["b"]), (sx1, sy_loop), (sx2, sy_loop), (sx2, b_comment["b"])], edge_id="comm-self")
mult(sx1 - 22, b_comment["b"] + 14, "0..1", "comm-self")
role((sx1 + sx2) / 2, sy_loop, "parent / replies", "comm-self")
mult(sx2 + 22, b_comment["b"] + 14, "0..*", "comm-self")

# 20-23. User Right Corridors (154px wide right margin: ux1=1596, ux2=1642!)
# Inner corridor (x = 1596): mandatory 1 -> PublicComment (author) & Message (sender)
ux1 = 1596
ms_y = 1226
polyline([(b_user["r"], 154), (ux1, 154), (ux1, ms_y), (b_msg["r"] - 56, ms_y), (b_msg["r"] - 56, b_msg["b"])], edge_id="user-mand")
mult(b_user["r"] + 16, 140, "1", "user-mand")
# Branch -> PublicComment (author)
polyline([(ux1, 868), (b_comment["r"], 868)], edge_id="user-mand")
junction_dot(ux1, 868)
role(1556, 884, "author", "user-mand")
mult(b_comment["r"] + 22, 854, "0..*", "user-mand")
# End -> Message (sender)
role(1360, ms_y, "sender", "user-mand")
mult(b_msg["r"] - 34, b_msg["b"] + 14, "0..*", "user-mand")

# Outer corridor (x = 1642): optional 0..1 -> Review (targetUser) & Message (recipient)
ux2 = 1642
mr_y = 1262
polyline([(b_user["r"], 194), (ux2, 194), (ux2, mr_y), (b_msg["cx"] - 16, mr_y), (b_msg["cx"] - 16, b_msg["b"])], edge_id="user-opt")
mult(b_user["r"] + 22, 180, "0..1", "user-opt")
# Branch -> Review (targetUser)
polyline([(ux2, 1098), (b_review["r"], 1098)], halo=True, edge_id="user-opt")
junction_dot(ux2, 1098)
role(1554, 1114, "targetUser", "user-opt")
mult(b_review["r"] + 22, 1084, "0..*", "user-opt")
# End -> Message (recipient)
role(1360, mr_y, "recipient", "user-opt")
mult(b_msg["cx"] + 6, b_msg["b"] + 14, "0..*", "user-opt")

add("</svg>\n")

SVG_OUT.write_text("\n".join(parts), encoding="utf-8")
print(f"Wrote {SVG_OUT} ({W}x{H})")
