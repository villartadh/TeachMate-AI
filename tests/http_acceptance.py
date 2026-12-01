import json
import time
import urllib.request
import urllib.error

BASE = "http://127.0.0.1:3100"
for attempt in range(60):
    try:
        with urllib.request.urlopen(BASE, timeout=2) as response:
            if response.status == 200:
                break
    except (OSError, urllib.error.URLError):
        time.sleep(1)
else:
    raise RuntimeError("Production server did not become ready")

for path, marker in [("/", "TeachMate"), ("/lesson-planner", "Lesson Planner"), ("/lesson-library", "Lesson Library"), ("/assessment", "Assessment Generator"), ("/worksheet", "Worksheet Maker"), ("/rubric", "Rubric Creator")]:
    with urllib.request.urlopen(BASE + path, timeout=10) as response:
        assert response.status == 200, path
        assert marker in response.read().decode(), path
        assert response.headers.get('X-Content-Type-Options') == 'nosniff', path
        assert response.headers.get('X-Frame-Options') == 'DENY', path
        assert response.headers.get('Referrer-Policy') == 'no-referrer', path
        assert response.headers.get('X-Powered-By') is None, path
    print("PASS", path)

request = urllib.request.Request(BASE + "/api/generate-lesson", data=b"{}", headers={"Content-Type": "application/json"}, method="POST")
try:
    urllib.request.urlopen(request, timeout=10)
except urllib.error.HTTPError as error:
    assert error.code in (400, 503), error.code
    body = json.loads(error.read())
    assert body.get("success") is False
    assert isinstance(body.get("error"), str)
    print("PASS invalid request rejected")
else:
    raise AssertionError("Invalid request unexpectedly succeeded")

for payload, expected in [({}, 400), ({"gradeLevel":"Grade 5","subject":"Filipino","topic":"Pangngalan","competency":"Identify nouns","count":10,"language":"Filipino"},503)]:
    request = urllib.request.Request(BASE + "/api/generate-assessment", data=json.dumps(payload).encode(), headers={"Content-Type":"application/json"}, method="POST")
    try:
        urllib.request.urlopen(request, timeout=10)
    except urllib.error.HTTPError as error:
        assert error.code == expected, error.code
        assert json.loads(error.read()).get("success") is False
        print("PASS assessment API", expected)
    else:
        raise AssertionError("Unexpected assessment success without credentials")

for payload, expected in [({}, 400), ({"gradeLevel":"Grade 5","subject":"Filipino","topic":"Pangngalan","competency":"Identify nouns","count":10,"language":"Filipino"},503)]:
    request = urllib.request.Request(BASE + "/api/generate-worksheet", data=json.dumps(payload).encode(), headers={"Content-Type":"application/json"}, method="POST")
    try:
        urllib.request.urlopen(request, timeout=10)
    except urllib.error.HTTPError as error:
        assert error.code == expected, error.code
        assert json.loads(error.read()).get("success") is False
        print("PASS worksheet API", expected)
    else:
        raise AssertionError("Unexpected worksheet success without credentials")

for payload, expected in [({}, 400), ({"gradeLevel":"Grade 5","subject":"Filipino","topic":"Pangngalan","competency":"Identify nouns","count":10,"language":"Filipino"},503)]:
    request = urllib.request.Request(BASE + "/api/generate-reviewer", data=json.dumps(payload).encode(), headers={"Content-Type":"application/json"}, method="POST")
    try:
        urllib.request.urlopen(request, timeout=10)
    except urllib.error.HTTPError as error:
        assert error.code == expected, error.code
        assert json.loads(error.read()).get("success") is False
        print("PASS reviewer API", expected)
    else:
        raise AssertionError("Unexpected reviewer success without credentials")

for payload, expected in [({}, 400), ({"gradeLevel":"Grade 5","subject":"Filipino","topic":"Pangngalan","competency":"Identify nouns","task":"Present examples","count":2,"language":"Filipino"},503)]:
    request = urllib.request.Request(BASE + "/api/generate-rubric", data=json.dumps(payload).encode(), headers={"Content-Type":"application/json"}, method="POST")
    try:
        urllib.request.urlopen(request, timeout=10)
    except urllib.error.HTTPError as error:
        assert error.code == expected, error.code
        assert json.loads(error.read()).get("success") is False
        print("PASS rubric API", expected)
    else:
        raise AssertionError("Unexpected rubric success without credentials")

# Reject oversized field values before contacting any provider.
for module in ["lesson", "assessment", "worksheet", "reviewer", "rubric"]:
    payload = {"gradeLevel":"Grade 5","subject":"Filipino","topic":"x"*2001,"competency":"Identify nouns","format":"DLL","count":10,"language":"Filipino"}
    for raw in [json.dumps(payload).encode(), b"{invalid"]:
        request = urllib.request.Request(BASE + "/api/generate-" + module, data=raw, headers={"Content-Type":"application/json"}, method="POST")
        try:
            urllib.request.urlopen(request, timeout=10)
        except urllib.error.HTTPError as error:
            assert error.code == 400, (module,error.code)
            assert json.loads(error.read()).get("success") is False
        else:
            raise AssertionError("Invalid payload accepted: " + module)
    print("PASS malformed and oversized fields", module)

for module in ["lesson","assessment","worksheet","reviewer","rubric"]:
    for data in [b"x"*65537, iter([b"x"*32768,b"x"*32769])]:
        request = urllib.request.Request(BASE + "/api/generate-" + module, data=data, headers={"Content-Type":"application/json"}, method="POST")
        try:
            urllib.request.urlopen(request, timeout=10)
        except urllib.error.HTTPError as error:
            assert error.code == 413, (module,error.code)
            assert json.loads(error.read()).get("success") is False
        else:
            raise AssertionError("Oversized request accepted: " + module)
    print("PASS bounded request body", module)

# Browser cross-origin protection on every generation endpoint.
for module in ["lesson","assessment","worksheet","reviewer","rubric"]:
    for headers in [{"Origin":"https://untrusted.example"},{"Sec-Fetch-Site":"cross-site"}]:
        request = urllib.request.Request(BASE + "/api/generate-" + module, data=b"{}", headers=headers, method="POST")
        try:
            urllib.request.urlopen(request, timeout=10)
        except urllib.error.HTTPError as error:
            assert error.code == 403, (module,error.code)
        else:
            raise AssertionError("Cross-origin generation accepted: " + module)
    print("PASS cross-origin rejection", module)


# Local mode must not allow a public DNS alias, even when it reaches loopback.
for module in ["lesson", "assessment", "worksheet", "reviewer", "rubric"]:
    for headers in [
        {"Host": "untrusted.example:3100", "Origin": "http://untrusted.example:3100"},
        {"Host": "untrusted.example:3100"},
        {"X-Forwarded-Host": "untrusted.example:3100"},
    ]:
        request = urllib.request.Request(BASE + "/api/generate-" + module, data=b"{}", headers=headers, method="POST")
        try:
            urllib.request.urlopen(request, timeout=10)
        except urllib.error.HTTPError as error:
            assert error.code == 403, (module, headers, error.code)
        else:
            raise AssertionError("Host restriction bypassed: " + module)
    request = urllib.request.Request(BASE + "/api/generate-" + module, data=b"{}", headers={"Origin": BASE}, method="POST")
    try:
        urllib.request.urlopen(request, timeout=10)
    except urllib.error.HTTPError as error:
        assert error.code == 400, (module, error.code)
    else:
        raise AssertionError("Invalid loopback request unexpectedly succeeded: " + module)
    print("PASS local hostname restriction and same-origin validation", module)
