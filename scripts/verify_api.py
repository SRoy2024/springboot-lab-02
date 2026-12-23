#!/usr/bin/env python3
"""Run the Lab 02 API checklist against a fresh database, then restart and check persistence."""
import json
import socket
import subprocess
import tempfile
import time
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, build_opener, ProxyHandler

ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / "target" / "campus-equipment-lending-0.0.1-SNAPSHOT.jar"
OPENER = build_opener(ProxyHandler({}))
checks = 0


def check(method, path, expected, payload=None, verify=None):
    global checks
    data = None if payload is None else json.dumps(payload).encode()
    request = Request(base_url + path, data=data, method=method,
                      headers={"Content-Type": "application/json"})
    try:
        with OPENER.open(request, timeout=8) as response:
            status, body = response.status, json.load(response)
    except HTTPError as error:
        status = error.code
        body = json.loads(error.read())
    assert status == expected, (method, path, expected, status, body)
    if verify is not None:
        assert verify(body), (method, path, body)
    checks += 1
    print(f"PASS {method:5} {path} -> {status}", flush=True)
    return body


def start(database, log_path):
    log = log_path.open("w")
    process = subprocess.Popen([
        "java", "-jar", str(JAR), f"--server.port={port}",
        f"--spring.datasource.url=jdbc:h2:file:{database}"
    ], cwd=ROOT, stdout=log, stderr=subprocess.STDOUT)
    try:
        for _ in range(120):
            if process.poll() is not None:
                raise RuntimeError("Application exited during startup")
            try:
                with OPENER.open(base_url + "/api/profiles", timeout=1) as r:
                    if r.status == 200:
                        return process
            except (URLError, TimeoutError, OSError):
                time.sleep(0.5)
        raise RuntimeError("Application did not start within 60 seconds")
    except BaseException:
        print(log_path.read_text())
        stop(process)
        raise
    finally:
        log.close()


def stop(process):
    if process and process.poll() is None:
        process.terminate()
        try:
            process.wait(timeout=20)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()


def same(actual, expected):
    return (set(actual) == set(expected)
            and all(set(actual[k]) == set(v) if k == "tags" else actual[k] == v
                    for k, v in expected.items()))


def includes(items, expected):
    return any(same(item, expected) for item in items)


if not JAR.is_file():
    raise SystemExit("Run mvn clean package before this script.")

with socket.socket() as server:
    server.bind(("127.0.0.1", 0))
    port = server.getsockname()[1]
base_url = f"http://127.0.0.1:{port}"

with tempfile.TemporaryDirectory(prefix="lab2-verification-") as directory:
    folder = Path(directory)
    database = folder / "database"
    log = folder / "app.log"
    process = None
    try:
        process = start(database, log)
        profiles = "/api/profiles"
        listings = "/api/listings"
        p = {"name": "Media Lab Lending Desk", "email": "media-desk@example.test",
             "description": "Camera and audio equipment", "tags": ["media"]}
        p2 = {"name": "Library Lending Desk", "email": "library@example.test",
              "description": "Study tools", "tags": ["books"]}
        check("GET", profiles, 200, verify=lambda x: x == [])
        check("GET", listings, 200, verify=lambda x: x == [])
        created = check("POST", profiles, 201, p)
        pid = created["id"]
        profile = dict(p, id=pid)
        assert pid > 0 and same(created, profile)
        second = check("POST", profiles, 201, p2)
        second_id = second["id"]
        assert second_id != pid
        check("GET", f"{profiles}/{pid}", 200, verify=lambda x: same(x, profile))
        check("GET", profiles, 200, verify=lambda x: len(x) == 2 and includes(x, profile))
        check("GET", profiles + "/search?tag=MeDiA", 200,
              verify=lambda x: len(x) == 1 and same(x[0], profile))
        check("GET", profiles + "/search?tag=med", 200, verify=lambda x: x == [])
        check("GET", profiles + "/search?tag=unmatched", 200, verify=lambda x: x == [])
        check("GET", profiles + "/search?tag=%20", 400)
        check("POST", profiles, 409, dict(p, email="MEDIA-DESK@EXAMPLE.TEST"))
        check("POST", profiles, 400, dict(p, name=" "))
        check("POST", profiles, 400, dict(p, email="not-an-email"))
        check("POST", profiles, 400, dict(p, tags=[None]))
        check("GET", profiles + "/999999", 404)
        check("PUT", f"{profiles}/{pid}", 400, {"name": "Incomplete"})
        check("PUT", f"{profiles}/{pid}", 409, dict(p, email=p2["email"]))
        check("PATCH", f"{profiles}/{pid}", 409, {"email": p2["email"].upper()})
        check("PATCH", f"{profiles}/{pid}", 400, {"name": " "})
        check("GET", f"{profiles}/{pid}", 200, verify=lambda x: same(x, profile))

        item_data = {"name": "Camera CAM-014",
                     "description": "Mirrorless camera kit with battery and bag",
                     "ownerId": pid, "tags": ["camera"]}
        item_created = check("POST", listings, 201, item_data)
        iid = item_created["id"]
        item = dict(item_data, id=iid)
        assert iid > 0 and same(item_created, item)
        check("GET", listings, 200, verify=lambda x: len(x) == 1 and same(x[0], item))
        check("GET", f"{listings}/{iid}", 200, verify=lambda x: same(x, item))
        check("GET", listings + "/search?tag=CaMeRa", 200,
              verify=lambda x: len(x) == 1 and same(x[0], item))
        check("GET", listings + "/search?tag=cam", 200, verify=lambda x: x == [])
        check("GET", listings + "/search?tag=unmatched", 200, verify=lambda x: x == [])
        check("GET", listings + "/search", 400)
        check("GET", f"{listings}/by-owner/{pid}", 200,
              verify=lambda x: len(x) == 1 and same(x[0], item))
        check("GET", f"{listings}/by-owner/{second_id}", 200, verify=lambda x: x == [])
        check("GET", listings + "/by-owner/999999", 404)
        check("GET", listings + "/999999", 404)
        check("POST", listings, 404, dict(item_data, ownerId=999999))
        check("POST", listings, 400, dict(item_data, ownerId=0))
        check("POST", listings, 400, dict(item_data, description=""))
        check("PUT", f"{listings}/{iid}", 400, {"name": "Incomplete"})
        check("PATCH", f"{listings}/{iid}", 404, {"ownerId": 999999})
        check("PUT", f"{listings}/{iid}", 404, dict(item_data, ownerId=999999))
        check("PATCH", f"{listings}/{iid}", 400, {"tags": [" "]})
        check("GET", f"{listings}/{iid}", 200, verify=lambda x: same(x, item))

        replacement = {"name": "Media Production Desk", "email": "media-desk@example.test",
                       "description": "AV equipment", "tags": ["Media", "MEDIA", "Audio"]}
        profile = dict(replacement, id=pid, tags=["media", "audio"])
        check("PUT", f"{profiles}/{pid}", 200, replacement, lambda x: same(x, profile))
        profile["description"] = "AV equipment and accessories"
        check("PATCH", f"{profiles}/{pid}", 200, {"description": profile["description"]},
              lambda x: same(x, profile))
        check("PATCH", f"{profiles}/{pid}", 200, {"name": None, "tags": None},
              lambda x: same(x, profile))
        check("GET", profiles + "/search?tag=MEDIA", 200,
              verify=lambda x: len(x) == 1 and same(x[0], profile))
        check("GET", profiles + "/search?tag=AuDiO", 200,
              verify=lambda x: len(x) == 1 and same(x[0], profile))

        item_replacement = {"name": "Camera CAM-014", "description": "Camera with spare battery",
                            "ownerId": second_id, "tags": ["camera", "video"]}
        item = dict(item_replacement, id=iid)
        check("PUT", f"{listings}/{iid}", 200, item_replacement, lambda x: same(x, item))
        check("GET", f"{listings}/by-owner/{pid}", 200, verify=lambda x: x == [])
        check("GET", f"{listings}/by-owner/{second_id}", 200,
              verify=lambda x: len(x) == 1 and same(x[0], item))
        item["description"] = "Camera, spare battery and bag"
        check("PATCH", f"{listings}/{iid}", 200, {"description": item["description"]},
              lambda x: same(x, item))
        check("PATCH", f"{listings}/{iid}", 200, {"description": None, "ownerId": None},
              lambda x: same(x, item))
        item["tags"] = []
        check("PATCH", f"{listings}/{iid}", 200, {"tags": []}, lambda x: same(x, item))
        item["tags"] = ["camera", "video"]
        check("PATCH", f"{listings}/{iid}", 200, {"tags": ["camera", "video"]},
              lambda x: same(x, item))
        item["ownerId"] = pid
        check("PATCH", f"{listings}/{iid}", 200, {"ownerId": pid}, lambda x: same(x, item))
        check("GET", listings + "/search?tag=ViDeO", 200,
              verify=lambda x: len(x) == 1 and same(x[0], item))

        stop(process)
        process = start(database, log)
        check("GET", f"{profiles}/{pid}", 200, verify=lambda x: same(x, profile))
        check("GET", f"{listings}/{iid}", 200, verify=lambda x: same(x, item))
        check("GET", f"{listings}/by-owner/{pid}", 200,
              verify=lambda x: len(x) == 1 and same(x[0], item))
        check("GET", profiles + "/search?tag=audio", 200,
              verify=lambda x: len(x) == 1 and same(x[0], profile))
        check("GET", listings + "/search?tag=camera", 200,
              verify=lambda x: len(x) == 1 and same(x[0], item))
        print(f"All {checks} HTTP checks passed, including persistence after restart.")
    except BaseException:
        if log.exists():
            print(log.read_text())
        raise
    finally:
        stop(process)
