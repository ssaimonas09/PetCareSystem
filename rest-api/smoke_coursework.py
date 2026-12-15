"""Run an end-to-end API check against a disposable MariaDB schema.

Set PETCARE_SMOKE_URL to the server using that schema. The script creates
records and deliberately does not clean them up; drop the disposable schema
after the run. Never point it at the coursework database.
"""

import base64
import datetime as dt
import json
import os
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor

BASE = os.environ.get("PETCARE_SMOKE_URL", "http://127.0.0.1:8082")
if not BASE.startswith("http://127.0.0.1:8082"):
    raise SystemExit("Smoke test requires the isolated server at 127.0.0.1:8082")
if os.environ.get("PETCARE_SMOKE_ACK_DISPOSABLE") != "YES":
    raise SystemExit("Set PETCARE_SMOKE_ACK_DISPOSABLE=YES only after checking port 8082 uses a disposable database")


def request(method, path, body=None, token=None, expected=(200,)):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as response:
            status, raw = response.status, response.read()
    except urllib.error.HTTPError as error:
        status, raw = error.code, error.read()
    if status not in expected:
        raise AssertionError(f"{method} {path}: expected {expected}, got {status}: {raw[:350]!r}")
    try:
        result = json.loads(raw) if raw else None
    except json.JSONDecodeError:
        result = raw
    print(f"OK {status} {method} {path}")
    return result


def login(username, password):
    return request("POST", "/api/auth/login", {"username": username, "password": password})["token"]


def photo_upload(reservation_id, token, admin):
    png = base64.b64decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/lXcAAAAASUVORK5CYII=")
    boundary = "petcare-smoke-boundary"
    body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; "
            "filename=pet.png\r\nContent-Type: image/png\r\n\r\n").encode() + png + f"\r\n--{boundary}--\r\n".encode()
    req = urllib.request.Request(BASE + f"/api/reservations/{reservation_id}/care/photos",
        data=body, headers={"Authorization": "Bearer " + token,
                            "Content-Type": "multipart/form-data; boundary=" + boundary}, method="POST")
    with urllib.request.urlopen(req, timeout=10) as response:
        assert response.status == 201
        result = json.load(response)
    photo_url = result["photoUrls"][0]
    req = urllib.request.Request(BASE + photo_url, headers={"Authorization": "Bearer " + token})
    with urllib.request.urlopen(req, timeout=10) as response:
        assert response.status == 200 and response.read() == png
    photo_id = int(photo_url.rsplit("/", 1)[1])
    replace = urllib.request.Request(BASE + f"/api/reservations/{reservation_id}/care/photos/{photo_id}",
        data=body, headers={"Authorization": "Bearer " + admin,
                            "Content-Type": "multipart/form-data; boundary=" + boundary}, method="PUT")
    with urllib.request.urlopen(replace, timeout=10) as response:
        assert response.status == 200
    print("OK 201 POST care/photos, 200 GET/PUT photo")


def person(username, blocked=False):
    return {"username": username, "password": "SmokeTest123!", "firstName": "Smoke",
            "lastName": "Test", "email": username + "@example.test", "blocked": blocked}


def main():
    tag = uuid.uuid4().hex[:8]
    admin = login("admin", "admin")
    a_name, b_name = "smoke_a_" + tag, "smoke_b_" + tag
    a = request("POST", "/api/auth/register", person(a_name), expected=(201,))
    b = request("POST", "/api/auth/register", person(b_name), expected=(201,))
    blocked = request("POST", "/api/clients", person("smoke_blocked_" + tag, True), admin, (201,))
    request("POST", "/api/auth/login", {"username": blocked["username"], "password": "SmokeTest123!"}, expected=(401,))
    client_a, client_b = login(a_name, "SmokeTest123!"), login(b_name, "SmokeTest123!")
    company = request("POST", "/api/companies", {"name": "Smoke " + tag, "city": "Vilnius",
        "address": "Parko 1", "latitude": 54.6872, "longitude": 25.2797}, admin, (201,))
    owner_data = person("smoke_owner_" + tag) | {"companyId": company["id"]}
    owner = request("POST", "/api/company-owners", owner_data, admin, (201,))
    manager = login(owner_data["username"], owner_data["password"])
    employee_data = person("smoke_employee_" + tag) | {"companyId": company["id"]}
    employee = request("POST", "/api/employees", employee_data, manager, (201,))
    worker = login(employee_data["username"], employee_data["password"])
    service = request("POST", "/api/services", {"name": "Smoke walk " + tag,
        "description": "Disposable test service", "price": 12.5, "durationMinutes": 30,
        "active": True, "companyId": company["id"], "employeeIds": [employee["id"]],
        "serviceType": "WALKING", "allowedSpecies": ["DOG"], "allowedSizes": ["SMALL"],
        "locationType": "PROVIDER"}, manager, (201,))
    day = dt.date.today() + dt.timedelta(days=2)
    rule = request("POST", f"/api/employees/{employee['id']}/schedule", {
        "dayOfWeek": day.isoweekday(), "startTime": "09:00", "endTime": "17:00", "capacity": 1}, worker, (201,))
    pet = request("POST", "/api/pets", {"name": "Smoke dog", "species": "DOG",
        "breed": "Mixed", "size": "SMALL", "description": "Disposable"}, client_a, (201,))
    other_pet = request("POST", "/api/pets", {"name": "Other dog", "species": "DOG",
        "breed": "Mixed", "size": "SMALL"}, client_b, (201,))
    request("GET", f"/api/pets/{pet['id']}", token=client_b, expected=(403,))
    slots = request("GET", f"/api/services/{service['id']}/slots?date={day}", token=client_a)
    assert slots, "Schedule did not produce any available slots"
    selected = slots[0]
    reservation = request("POST", "/api/reservations", {"date": str(day),
        "time": selected["time"], "petId": pet["id"], "serviceId": service["id"],
        "employeeId": employee["id"]}, client_a, (201,))
    rid = reservation["id"]
    assert reservation["petName"] == pet["name"] and reservation["serviceName"] == service["name"]
    request("POST", "/api/reservations", {"date": str(day), "time": selected["time"],
        "petId": other_pet["id"], "serviceId": service["id"],
        "employeeId": employee["id"]}, client_b, (409,))
    request("GET", f"/api/reservations/{rid}", token=client_b, expected=(403,))
    request("GET", f"/api/reservations/{rid}", token=worker)
    assert all(r["id"] != rid for r in request("GET", "/api/reservations", token=client_b))
    message = request("POST", f"/api/reservations/{rid}/messages", {
        "title": "When?", "text": "Please confirm.", "recipientId": employee["id"]}, client_a, (201,))
    inbox = request("GET", f"/api/reservations/{rid}/messages", token=worker)
    assert any(m["id"] == message["id"] and m["unread"] for m in inbox)
    request("POST", f"/api/reservations/{rid}/messages/{message['id']}/read", token=worker)
    direct = request("POST", f"/api/reservations/{rid}/messages",
        {"title": "Vadovui", "text": "Ar rezervacija priimta?", "recipientId": owner["id"]}, client_a, (201,))
    messages_url = f"/api/reservations/{rid}/messages"
    assert all(m["id"] != direct["id"] for m in request("GET", messages_url, token=worker))
    read = request("POST", f"{messages_url}/{direct['id']}/read", token=manager)
    assert read["readAt"] and not read["unread"]
    assert request("POST", f"{messages_url}/{direct['id']}/read", token=manager)["readAt"] == read["readAt"]
    answer = request("POST", messages_url, {"text": "Taip", "recipientId": a["id"]}, manager, (201,))
    assert not answer["unread"] and any(m["id"] == answer["id"] and m["unread"]
        for m in request("GET", messages_url, token=client_a))
    request("POST", f"/api/reservations/{rid}/status", {"status": "CONFIRMED"}, worker)
    request("POST", f"/api/reservations/{rid}/care/start", token=worker)
    request("PUT", f"/api/reservations/{rid}/care", {"actions": "Walked and fed",
        "distanceKm": 1.5, "fed": True}, worker)
    photo_upload(rid, worker, admin)
    request("POST", f"/api/reservations/{rid}/incidents", {"text": "Minor delay"}, worker, (201,))
    request("POST", f"/api/reservations/{rid}/care/finish", token=worker)
    request("POST", f"/api/reservations/{rid}/reviews", {"rating": 5,
        "comment": "Excellent", "targetUserId": employee["id"]}, client_a, (201,))
    request("POST", f"/api/reservations/{rid}/reviews", {"rating": 5,
        "comment": "Duplicate", "targetUserId": employee["id"]}, client_a, (409,))
    request("POST", f"/api/reservations/{rid}/reviews", {"rating": 4,
        "comment": "Good client", "targetUserId": a["id"], "petBehaviorRating": 5}, worker, (201,))
    request("GET", f"/api/reservations/{rid}/reviews", token=client_a)
    summary = request("GET", f"/api/ratings/users/{employee['id']}", token=client_a)
    assert summary["count"] == 1 and summary["average"] == 5.0
    request("PUT", f"/api/employees/{employee['id']}/schedule/{rule['id']}", {
        "workDate": str(day), "startTime": "09:00", "endTime": "17:00", "capacity": 1}, worker)
    next_week = day + dt.timedelta(days=7)
    assert request("GET", f"/api/services/{service['id']}/slots?date={next_week}", token=client_a) == []

    concurrent_time = "10:00"
    def book(args):
        pet_id, token = args
        return request("POST", "/api/reservations", {"date": str(day),
            "time": concurrent_time, "petId": pet_id, "serviceId": service["id"],
            "employeeId": employee["id"]}, token, (201, 409))
    with ThreadPoolExecutor(max_workers=2) as pool:
        list(pool.map(book, [(pet["id"], client_a), (other_pet["id"], client_b)]))
    same_slot = [r for r in request("GET", f"/api/reservations?date={day}", token=admin)
        if r["employeeId"] == employee["id"] and r["time"] == concurrent_time]
    assert len(same_slot) == 1, "Concurrent bookings exceeded capacity"
    demo = {"name": "Demo", "ownerId": a["id"], "species": "CAT", "size": "SMALL"}
    new_pet = request("POST", "/api/pets", demo, admin, (201,))
    pet_url = f"/api/pets/{new_pet['id']}"
    request("PUT", pet_url, demo | {"name": "Pakeistas"}, admin)
    assert request("GET", pet_url, token=client_a)["name"] == "Pakeistas"
    request("DELETE", pet_url, token=admin, expected=(204,))
    request("GET", pet_url, token=admin, expected=(404,))
    check_peak_capacity(day, service, employee, rule, pet, client_a, manager)
    check_profile_threads(company["id"], employee["id"], client_a, client_b, worker, manager, admin)
    request("DELETE", f"/api/services/{service['id']}", token=manager, expected=(409,))
    assert not request("GET", f"/api/services/{service['id']}", token=manager)["active"]
    print("FULL WORKFLOW PASSED")


def check_peak_capacity(day, service, employee, rule, pet, client, manager):
    employee_id = employee["id"]
    request("PUT", f"/api/employees/{employee_id}/schedule/{rule['id']}", {
        "workDate": str(day), "startTime": "09:00", "endTime": "17:00", "capacity": 2}, manager)
    hourly = request("POST", "/api/services", {"name": "Hour " + str(service["id"]), "price": 20,
        "durationMinutes": 60, "active": True, "companyId": service["companyId"], "employeeIds": [employee_id],
        "serviceType": "WALKING", "allowedSpecies": ["DOG"], "allowedSizes": ["SMALL"],
        "locationType": "PROVIDER"}, manager, (201,))
    booking = {"date": str(day), "petId": pet["id"], "employeeId": employee_id}
    request("POST", "/api/reservations", booking | {"time": "10:30", "serviceId": service["id"]}, client, (201,))
    slots = f"/api/services/{hourly['id']}/slots?date={day}"
    assert "10:00" in [s["time"] for s in request("GET", slots, token=client)]
    assert str(day) in [d["date"] for d in request("GET", f"/api/services/{hourly['id']}/available-dates?from={day}", token=client)]
    catalog = (f"/api/services?date={day}&time=10:00&companyId={service['companyId']}&minPrice=20&maxPrice=20"
               "&city=Vilnius&serviceType=WALKING&species=DOG&size=SMALL&locationType=PROVIDER"
               "&minDurationMinutes=60&maxDurationMinutes=60&minRating=5&available=true&sort=price")
    assert hourly["id"] in [s["id"] for s in request("GET", catalog, token=client)]
    request("POST", "/api/reservations", booking | {"time": "10:00", "serviceId": hourly["id"]}, client, (201,))
    assert "10:00" not in [s["time"] for s in request("GET", slots, token=client)]
    assert request("GET", catalog, token=client) == []
    request("POST", "/api/reservations", booking | {"time": "10:00", "serviceId": hourly["id"]}, client, (409,))
    weekly_day = day + dt.timedelta(days=1)
    request("POST", f"/api/employees/{employee_id}/schedule", {"dayOfWeek": weekly_day.isoweekday(),
        "startTime": "09:00", "endTime": "00:00", "breakStart": "12:00", "breakEnd": "13:00",
        "capacity": 1}, manager, (201,))
    weekly = request("GET", f"/api/services/{hourly['id']}/slots?date={weekly_day + dt.timedelta(days=7)}", token=client)
    times = {s["time"] for s in weekly}
    assert {"11:00", "13:00", "23:00"} <= times and "12:00" not in times


def check_profile_threads(company_id, provider_id, author, other, worker, manager, admin):
    company = f"/api/companies/{company_id}/comments"
    provider = f"/api/providers/{provider_id}/comments"
    root = request("POST", provider, {"body": "Individual profile"}, author, (201,))
    assert root["providerId"] == provider_id and root["companyId"] is None
    reply = request("POST", provider, {"parentId": root["id"], "body": "Caregiver reply"}, worker, (201,))
    nested = request("POST", provider, {"parentId": reply["id"], "body": "Follow-up"}, other, (201,))
    assert nested["parentId"] == reply["id"]
    parent = nested
    for level in range(8):
        child = request("POST", provider, {"parentId": parent["id"], "body": "Reply " + str(level)}, other, (201,))
        assert child["parentId"] == parent["id"]
        parent = child
    request("POST", company, {"parentId": root["id"], "body": "wrong thread"}, manager, (404,))
    request("PUT", f"{provider}/{root['id']}", {"body": "Edited by author"}, author)
    request("PUT", f"{provider}/{root['id']}", {"body": "Other user's edit"}, other, (403,))
    request("DELETE", f"{provider}/{root['id']}", token=admin, expected=(204,))
    thread = {c["id"]: c for c in request("GET", provider, token=worker)}
    assert thread[root["id"]]["deleted"] and thread[nested["id"]]["body"] == "Follow-up"
    assert root["id"] not in [c["id"] for c in request("GET", company, token=manager)]


if __name__ == "__main__":
    main()
