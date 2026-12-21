"""
End-to-end test of the whole Vector web journey (Phase 2 flow plus the Phase 3 screens) in a real browser (Chrome via Playwright)
against the real Java backend and the Vite dev server. No mocks.

It starts both servers itself, records every /api request and response, takes
screenshots, restarts the backend mid-test to prove persistence, and stops the
backend to check the error state.

Run:  python3 e2e/flow_test.py        (needs: JDK 17+, Node, python playwright, Chrome)
"""
import json, os, re, secrets, shutil, signal, subprocess, sys, tempfile, time, urllib.request
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "e2e" / "artifacts"
SHOTS = ART / "screenshots"
BASE = "http://127.0.0.1:5173"
CHROME = os.environ.get("CHROME", shutil.which("google-chrome") or shutil.which("chromium") or "")

passed, failed, api_log, console_errors = 0, 0, [], []
expect_errors = {"on": False}
CURATOR_TOKEN = secrets.token_hex(16)  # generated per run, never stored

def check(cond, name):
    global passed, failed
    if cond: passed += 1; print(f"  PASS  {name}")
    else: failed += 1; print(f"  FAIL  {name}")

def wait_http(url, timeout=40):
    end = time.time() + timeout
    while time.time() < end:
        try:
            urllib.request.urlopen(url, timeout=2); return True
        except Exception: time.sleep(0.4)
    return False

class Backend:
    def __init__(self, data): self.data, self.proc = data, None
    def start(self):
        env = dict(os.environ, VECTOR_DATA_DIR=str(self.data), VECTOR_PORT="8080", VECTOR_CURATOR_TOKEN=CURATOR_TOKEN)
        self.proc = subprocess.Popen(["java", "-jar", "vector-api.jar"], cwd=ROOT / "backend", env=env,
                                     stdout=open(ART / "backend.log", "a"), stderr=subprocess.STDOUT)
        assert wait_http("http://127.0.0.1:8080/api/v1/health"), "backend did not start"
    def stop(self):
        if self.proc: self.proc.terminate(); self.proc.wait(10); self.proc = None
        time.sleep(0.5)

def shot(page, name, full=True):
    page.wait_for_timeout(250)
    page.screenshot(path=str(SHOTS / f"{name}.png"), full_page=full)

def record(response):
    url = response.url
    if "/api/v1/" not in url: return
    req = response.request
    try: body = response.text()
    except Exception: body = ""
    api_log.append({"method": req.method, "path": url.split("5173", 1)[-1], "status": response.status,
                    "request": req.post_data, "response": body})

def visible(locator, timeout=6000):
    try:
        expect(locator).to_be_visible(timeout=timeout); return True
    except AssertionError:
        return False

def no_overflow(page):
    return page.evaluate("document.documentElement.scrollWidth <= window.innerWidth + 1")

PAGE = {"p": None}

def mark():
    return len(api_log)

def last_api(method, pattern, since=0, timeout=8):
    """Newest recorded API call matching method and path pattern, made at or after index `since`.
    Waits (letting the browser process events) until such a call has been recorded."""
    end = time.time() + timeout
    while True:
        for e in reversed(api_log[since:]):
            if e["method"] == method and re.search(pattern, e["path"]): return e
        if time.time() > end: return None
        PAGE["p"].wait_for_timeout(100)

PREFER = ["logs", "bottleneck", "focused, solo", "faster or more reliable", "cleans and loads", "Hardening",
          "deploys and monitors", "Occasionally", "Some is fine", "stay in software", "home server", "outage"]

def pick_option(page, category):
    boxes = page.get_by_role("checkbox")
    if boxes.count():
        # multi-choice subject question: enjoy the first two listed subjects
        for i in range(min(2, boxes.count() - 1)): boxes.nth(i).click()
        return
    opts = page.get_by_role("radio")
    n = opts.count()
    texts = [opts.nth(i).inner_text() for i in range(n)]
    if "Skill check" in category or "already do" in category:
        prompt = page.locator("h1.question-prompt").inner_text().lower()
        idx = 0 if "electronics" in prompt else 2 if "programming" in prompt else 1
    elif "Time you have" in category: idx = 1
    elif "subjects" in category.lower(): idx = 0
    else:
        idx = next((i for i, t in enumerate(texts) for k in PREFER if k.lower() in t.lower()), 0)
    opts.nth(min(idx, n - 1)).click()

def main():
    for d in (ART, SHOTS): d.mkdir(parents=True, exist_ok=True)
    for f in SHOTS.glob("*.png"): f.unlink()
    (ART / "backend.log").write_text("")
    data = Path(tempfile.mkdtemp(prefix="vector-e2e-"))
    subprocess.run(["sh", "build.sh"], cwd=ROOT / "backend", check=True, capture_output=True)
    backend = Backend(data); backend.start()
    vite = subprocess.Popen(["npx", "vite", "--host", "127.0.0.1"], cwd=ROOT / "frontend",
                            stdout=open(ART / "vite.log", "w"), stderr=subprocess.STDOUT, start_new_session=True)
    try:
        assert wait_http(BASE + "/api/v1/health"), "vite proxy not reachable"
        with sync_playwright() as pw:
            browser = pw.chromium.launch(executable_path=CHROME, headless=True, args=[
                "--disable-background-networking", "--disable-component-update", "--disable-sync",
                "--no-first-run", "--disable-default-apps", "--disable-features=OptimizationHints,MediaRouter"])
            run(browser, backend)
            browser.close()
    finally:
        os.killpg(vite.pid, signal.SIGTERM)
        backend.stop()
    (ART / "api-log.json").write_text(json.dumps(api_log, indent=2, ensure_ascii=False))
    print(f"\n{passed} passed, {failed} failed  ({len(api_log)} API calls recorded)")
    sys.exit(0 if failed == 0 else 1)

def run(browser, backend):
    ctx = browser.new_context(viewport={"width": 1440, "height": 900})
    page = ctx.new_page()
    PAGE["p"] = page
    page.on("response", record)
    # HTTP error responses the test triggers on purpose (400 validation, 404 not found, backend down)
    # make Chrome log "Failed to load resource"; those are expected. Any other console error, or any
    # uncaught JavaScript exception, fails the test.
    page.on("console", lambda m: m.type == "error" and not expect_errors["on"]
            and not m.text.startswith("Failed to load resource") and console_errors.append(m.text))
    page.on("pageerror", lambda e: console_errors.append(str(e)))

    print("Profile creation")
    page.goto(BASE + "/")
    page.wait_for_url("**/start")
    check(visible(page.get_by_role("heading", name="Find the role behind “software engineer”.")), "a new visitor is sent to profile creation")
    branches = page.locator("#branch option").all_inner_texts()
    check(any("Computer Science" in b for b in branches) and len(branches) == 7, "branch list comes from the API (/meta)")
    shot(page, "01-start", False)
    page.get_by_role("button", name="Create my profile").click()
    check(visible(page.get_by_text("Please enter your name.")) and visible(page.get_by_text("Choose your branch.")),
          "client-side validation shows field errors")
    page.fill("#name", "J" * 61); page.select_option("#branch", "CSE"); page.select_option("#semester", "3")
    m0 = mark()
    page.get_by_role("button", name="Create my profile").click()
    expect(page.get_by_text("Name must be at most 60 characters")).to_be_visible()
    check(last_api("POST", r"/profiles$", m0)["status"] == 400, "server-side validation error (400) is shown next to the field")
    shot(page, "02-validation", False)
    page.fill("#name", "Jayasurya K")
    m0 = mark()
    page.get_by_role("button", name="Create my profile").click()
    page.wait_for_url("**/assessment")
    created = last_api("POST", r"/profiles$", m0)
    check(created["status"] == 201, "profile created through POST /api/v1/profiles (201)")
    pid = json.loads(created["response"])["id"]
    check(page.evaluate("localStorage.getItem('vector.profileId')") == pid, "profile id is kept in this browser")

    print("Assessment")
    expect(page.get_by_role("heading", name="What kind of work pulls you in?")).to_be_visible()
    qset = json.loads(last_api("GET", r"/assessment\?mode=full", m0)["response"])
    check(visible(page.get_by_text(f"{qset['count']} questions about real situations")), f"intro shows the question count from the API ({qset['count']})")
    check("weights" not in last_api("GET", r"/assessment\?mode=full")["response"], "the browser never receives answer weights")
    shot(page, "03-assessment-intro", False)
    page.get_by_role("link", name="Start").click()
    page.wait_for_url("**/assessment/take")
    expect(page.locator("h1.question-prompt")).to_have_text(qset["questions"][0]["prompt"])
    check(page.get_by_role("button", name="Next").is_disabled(), "Next is disabled until an option is chosen")
    shot(page, "04-question", False)
    total = qset["count"]
    for i in range(total):
        expect(page.locator("h1.question-prompt")).to_have_text(qset["questions"][i]["prompt"])
        cat = qset["questions"][i]["category"]
        pick_option(page, cat)
        if i == 4:
            page.reload()
            expect(page.locator("h1.question-prompt")).to_have_text(qset["questions"][5]["prompt"])
            check(page.locator('[role=radio][aria-checked=true]').count() == 0, "after a refresh mid-assessment, it resumes at the first unanswered question")
            page.get_by_role("button", name="Back").click()
            expect(page.locator("h1.question-prompt")).to_have_text(qset["questions"][4]["prompt"])
            check(page.locator('[role=radio][aria-checked=true]').count() == 1, "earlier answers survive the refresh")
        if i < total - 1:
            page.get_by_role("button", name="Next").click()
    m1 = mark()
    page.get_by_role("button", name="See my results").click()
    page.wait_for_url("**/results")
    sub = last_api("POST", r"/assessment$", m1)
    sent = json.loads(sub["request"])
    check(sub["status"] == 200 and sent["mode"] == "full" and len(sent["answers"]) == total
          and all(isinstance(v, int) or (k == "subjects-enjoyed" and isinstance(v, list) and all(isinstance(x, int) for x in v))
                  for k, v in sent["answers"].items()),
          "answers are sent to the server as option indices only; scoring happens in Java")
    check(total == 8 and not any(q["type"] == "skillCheck" for q in qset["questions"]),
          "a semester-3 student answers 8 questions, without the skill check")
    check(sent["answers"].get("subjects-enjoyed") == [0, 1], "two enjoyed subjects are sent as a list")

    print("Results: optional skill check")
    expect(page.get_by_role("heading", name="Your results")).to_be_visible()
    card = page.locator("section.next-step")
    expect(card).to_be_visible()
    check("ready as they are" in card.inner_text() and "skill gaps" in card.inner_text(),
          "results invite an optional skill check and say what it unlocks, without calling results incomplete")
    check(visible(page.get_by_text("Readiness: shown after the skill check")), "readiness waits for the skill check instead of showing 0")
    shot(page, "05a-results-before-skill-check", False)
    card.get_by_role("link", name="Take the skill check").click()
    page.wait_for_url("**/assessment/take?mode=skills&from=results")
    sq0 = json.loads(last_api("GET", r"/assessment\?mode=skills")["response"])
    for i in range(sq0["count"]):
        expect(page.locator("h1.question-prompt")).to_have_text(sq0["questions"][i]["prompt"])
        pick_option(page, sq0["questions"][i]["category"])
        if i < sq0["count"] - 1: page.get_by_role("button", name="Next").click()
    m1 = mark()
    page.get_by_role("button", name="Save").click()
    page.wait_for_url("**/results")
    check(json.loads(last_api("POST", r"/assessment$", m1)["request"])["mode"] == "skills", "the skill check is saved on its own")
    expect(page.get_by_role("heading", name="Your results")).to_be_visible()
    check(page.locator("section.next-step").count() == 0, "after the skill check, the results page returns and the prompt is gone")

    print("Results and recommendations")
    expect(page.get_by_role("heading", name="Your results")).to_be_visible()
    recs = json.loads(last_api("GET", r"/recommendations$", m1)["response"])["recommendations"]
    items = page.get_by_role("option")
    check(items.count() == len(recs), f"all {len(recs)} roles are listed in the API's order")
    check([items.nth(i).locator(".rank-title").inner_text() for i in range(len(recs))] == [r["role"]["title"] for r in recs],
          "the ranked list matches the API ranking exactly")
    b = page.locator("article.result")
    for i in range(3):
        m = recs[i]
        items.nth(i).click()
        expect(b.locator("h2#match-title")).to_have_text(m["role"]["title"])
        check(items.nth(i).get_attribute("aria-selected") == "true", f"#{i+1} {m['role']['title']} opens in the detail panel")
        txt = b.inner_text()
        check(m["band"]["label"] in txt and m["confidence"]["label"] in txt and m["confidence"]["reason"] in txt,
              f"#{i+1} shows the API's fit band, confidence and its reason")
        check(all(r in txt for r in m["reasons"]) and "Why it fits" in txt, f"#{i+1} shows the API's explanations")
        check(all(c in txt for c in m["concerns"]), f"#{i+1} shows the API's concerns ({len(m['concerns'])})")
        check(all(g["area"]["label"] in txt for g in m["gaps"]) and ("covered in" in txt.lower() or not m["gaps"]), f"#{i+1} shows skill gaps with the roadmap stage")
        check(all(a["title"] in txt for a in m["alternatives"]), f"#{i+1} shows the API's alternatives ({len(m['alternatives'])})")
    items.nth(0).click()
    check("?role=" in page.url, "the selected role is kept in the address, so it survives a refresh")
    shot(page, "05-results", False)
    top = recs[0]["role"]

    print("Career profile and skill gaps")
    m2 = mark()
    b.get_by_role("link", name="Read the career profile").click()
    page.wait_for_url(f"**/roles/{top['id']}")
    role = json.loads(last_api("GET", rf"/roles/{top['id']}\?profileId=", m2)["response"])
    expect(page.get_by_role("heading", name=role["title"], level=1)).to_be_visible()
    body = page.locator("main").text_content()
    for heading in ["What the work involves", "Kind of work: this role and your answers", "Skill intelligence",
                    "Your skill gaps", "Related roles", "Where this kind of role exists", "Where it leads"]:
        check(heading in body, f"career profile has '{heading}'")
    check(role["dayInLife"] in body and all(r["title"] in body for r in role["related"]), "profile text and related roles come from the API")
    check(len(role["gaps"]) > 0 and all(g["area"]["label"] in body for g in role["gaps"]), f"all {len(role['gaps'])} skill gaps from the API are listed")
    check(page.locator(".dots-row").count() == len(role["skillTargets"]) and page.locator(".trait-bar .you").count() > 0,
          "skill dots and the trait comparison are drawn")
    check("not a list of current openings" in body.lower(), "employers are labelled as examples, not openings")
    shot(page, "06-career-profile", False)

    print("Roadmap preview, follow, stage detail")
    m3 = mark()
    page.get_by_role("link", name="Preview roadmap").first.click()
    page.wait_for_url(f"**/roadmap/{top['id']}")
    expect(page.get_by_text("You’re previewing this roadmap.")).to_be_visible()
    rm = json.loads(last_api("GET", rf"/roadmaps/{top['id']}$", m3)["response"])
    check(rm["tracked"] is False and page.locator("ol.journey li").count() == len(rm["stages"]), f"preview shows all {len(rm['stages'])} stages from the API")
    check(page.locator(".check input").first.is_disabled(), "progress can't be ticked in a preview")
    shot(page, "07-roadmap-preview", False)
    m4 = mark()
    page.get_by_role("button", name="Follow this roadmap").click()
    expect(page.get_by_text(f"Following the {top['title']} roadmap")).to_be_visible()
    check(last_api("POST", r"/roadmaps$", m4)["status"] == 200, "follow goes through POST /roadmaps")
    expect(page.get_by_role("button", name="Stop following")).to_be_visible()
    rm = json.loads(last_api("GET", rf"/roadmaps/{top['id']}$", m4)["response"])
    cur = next(s for s in rm["stages"] if s["id"] == rm["currentStageId"])
    detail = page.locator("article.stage-panel")
    rail = page.locator("aside.stage-rail")
    expect(detail.get_by_role("heading", name=cur["title"], level=2)).to_be_visible()
    dtext = detail.inner_text()
    check(all(c[:30].lower() in dtext.lower() for c in cur["concepts"]), f"stage shows its {len(cur['concepts'])} concepts in order")
    check(detail.locator("ol.numbered li").count() == len(cur["concepts"]), "concepts are numbered")
    links = detail.locator("table a")
    hrefs = [links.nth(i).get_attribute("href") for i in range(links.count())]
    check(len(hrefs) == len(cur["resources"]) and set(hrefs) == {r["url"] for r in cur["resources"]} and all(h.startswith("https://") for h in hrefs),
          f"stage lists its {len(hrefs)} checked resources with their real URLs")
    check(all(e in dtext for e in cur["exercises"]) and cur["project"] in dtext and cur["deliverable"] in dtext,
          "exercises, project and deliverable are shown")
    rtext = rail.inner_text()
    check(rail.locator(".check input").count() == len(cur["criteria"]) and all(c["text"] in rtext for c in cur["criteria"]),
          f"all {len(cur['criteria'])} completion criteria are shown as checkboxes")
    check(cur["careerLink"] in dtext, "the stage explains how it connects to the career")
    check(page.locator("ol.journey").is_visible() and detail.is_visible() and rail.is_visible(),
          "desktop shows route, stage and checklist side by side")
    shot(page, "08-stage-detail", False)

    print("Progress tracking")
    finished_before = rm["finishedCount"]
    m5 = mark()
    rail.locator(".check input").first.check()
    expect(rail.locator(".check input").first).to_be_checked()
    page.wait_for_timeout(400)
    put = last_api("PUT", rf"/criteria/{cur['id']}/0$", m5)
    check(put and put["status"] == 200 and json.loads(put["request"]) == {"ticked": True}, "ticking a criterion is saved via PUT /criteria")
    rail.get_by_role("button", name="Mark stage complete").click()
    expect(page.get_by_role("alertdialog")).to_be_visible()
    check(f"ticked 1 of {len(cur['criteria'])}" in page.get_by_role("alertdialog").inner_text(), "completing early asks for confirmation, with the count")
    m6 = mark()
    page.get_by_role("button", name="Yes, mark complete").click()
    expect(page.get_by_text(f"“{cur['title']}” marked complete")).to_be_visible()
    stage_put = last_api("PUT", rf"/stages/{cur['id']}$", m6)
    check(stage_put["status"] == 200, "completing a stage is saved via PUT /stages")
    rm2 = json.loads(last_api("GET", rf"/roadmaps/{top['id']}$", m6)["response"])
    check(rm2["finishedCount"] == finished_before + 1 and rm2["currentStageId"] != cur["id"], "progress increases and the route moves to the next stage")
    page.wait_for_url(f"**/roadmap/{top['id']}/{rm2['currentStageId']}")
    check(page.locator(f"ol.journey li.s-DONE").count() >= 1, "the completed stage is drawn as done on the route")
    hours_before = rm2["weeklyHours"]
    m7 = mark()
    page.get_by_role("button", name="More hours per week").click()
    expect(page.get_by_text(f"Pace set to {hours_before + 1} hours a week")).to_be_visible()
    check(last_api("PATCH", r"/profiles/[0-9a-f]{32}$", m7)["status"] == 200, "pace change is saved via PATCH /profiles")
    rm3 = json.loads(last_api("GET", rf"/roadmaps/{top['id']}$", m7)["response"])
    check(rm3["weeklyHours"] == hours_before + 1 and rm3["weeksNeeded"] <= rm2["weeksNeeded"], "changing the pace re-plans on the server")
    m8 = mark()
    with page.expect_popup() as pop:
        page.locator("article.stage-panel table a").first.click()
    pop.value.close()
    expect(page.get_by_text("Recently opened")).to_be_visible()
    check(last_api("POST", r"/resources/.+/opened$", m8)["status"] == 200, "opening a resource is recorded via the API")
    shot(page, "09-progress", False)
    done_stage, next_stage = cur["id"], rm3["currentStageId"]

    print("Persistence: browser refresh")
    m9 = mark()
    page.reload()
    expect(page.locator("article.stage-panel h2")).to_be_visible()
    rm4 = json.loads(last_api("GET", rf"/roadmaps/{top['id']}$", m9)["response"])
    check(rm4["finishedCount"] == rm3["finishedCount"] and rm4["currentStageId"] == next_stage and rm4["weeklyHours"] == hours_before + 1,
          "after a refresh the progress, current stage and pace are unchanged")

    print("Persistence: backend restart")
    backend.stop(); backend.start()
    page.goto(BASE + f"/roadmap/{top['id']}/{done_stage}")
    expect(page.get_by_text("Completed", exact=True).first).to_be_visible()
    check(page.locator("aside.stage-rail .check input").first.is_checked(), "after a backend restart the ticked criterion is still ticked")
    check(page.locator(".who-name").inner_text() == "Jayasurya K", "after a backend restart the profile is still there")
    page.goto(BASE + "/results")
    expect(page.locator("article.result h2#match-title")).to_have_text(top["title"])
    check(True, "after a backend restart the results are identical (same #1)")
    page.goto(BASE + "/")
    expect(page.get_by_text(f"Up next: {rm4['stages'][[s['id'] for s in rm4['stages']].index(next_stage)]['title']}")).to_be_visible()
    check(True, "Today shows the followed roadmap and the next stage")
    shot(page, "10-today", False)

    print("Error and empty states")
    expect_errors["on"] = True
    backend.stop()
    page.goto(BASE + "/results")
    expect(page.get_by_role("alert")).to_be_visible()
    alert = page.get_by_role("alert").inner_text()
    check("Try again" in alert and ("server" in alert.lower()), "with the backend down, a clear error with a retry button is shown")
    shot(page, "11-server-error", False)
    backend.start()
    page.get_by_role("button", name="Try again").click()
    expect(page.get_by_role("heading", name="Your results")).to_be_visible()
    check(True, "Try again recovers once the backend is back")
    expect_errors["on"] = False
    page.goto(BASE + "/roles/astronaut")
    expect(page.get_by_role("alert")).to_contain_text("No role with that id")
    check(True, "an unknown role shows a not-found state")
    page.goto(BASE + f"/roadmap/{top['id']}/not-a-stage")
    expect(page.get_by_text("That stage is not part of this roadmap.")).to_be_visible()
    check(True, "an unknown stage shows a helpful message")

    fresh = browser.new_context(viewport={"width": 1440, "height": 900})
    fp = fresh.new_page()
    fp.goto(BASE + "/roadmap")
    fp.wait_for_url("**/start")
    check(True, "without a profile, protected pages send you to profile creation")
    fp.fill("#name", "Second Student"); fp.select_option("#branch", "ECE"); fp.select_option("#semester", "1")
    fp.get_by_role("button", name="Create my profile").click(); fp.wait_for_url("**/assessment")
    fp.goto(BASE + "/roadmap")
    expect(fp.get_by_text("You’re not following any roadmap yet.")).to_be_visible()
    fp.goto(BASE + "/results")
    expect(fp.get_by_role("heading", name="No results yet")).to_be_visible()
    check(True, "empty states for no roadmap and no results")
    shot(fp, "12-empty-roadmap", False)
    fresh.close()
    check(no_overflow(page), "desktop 1440px has no horizontal overflow")

    print("Responsive: phone (390x844), tablet (768x1024), wide desktop (1920x1080)")
    for label, vp, mobile in [("mobile", {"width": 390, "height": 844}, True), ("tablet", {"width": 768, "height": 1024}, False),
                              ("wide", {"width": 1920, "height": 1080}, False)]:
        c = browser.new_context(viewport=vp, is_mobile=mobile, has_touch=mobile, device_scale_factor=2 if mobile else 1)
        c.add_init_script(f"localStorage.setItem('vector.profileId', '{pid}')")
        mp = c.new_page()
        mp.on("pageerror", lambda e: console_errors.append(str(e)))
        mp.goto(BASE + "/results")
        expect(mp.get_by_role("heading", name="Your results")).to_be_visible()
        check(no_overflow(mp), f"{label}: results fit the screen width")
        if label == "wide":
            check(mp.locator("aside.sidebar").is_visible() and not mp.locator(".topbar").is_visible(), "desktop: persistent sidebar navigation")
        elif mobile:
            check(not mp.locator("aside.sidebar").is_visible() and mp.locator(".menu-btn").is_visible(), "phone: sidebar collapses into a menu")
            mp.locator(".menu-btn").click()
            expect(mp.locator("#drawer")).to_be_visible()
            check(mp.locator("#drawer a").count() >= 8, "phone: the menu holds every section")
            mp.keyboard.press("Escape")
        else:
            check(not mp.locator("aside.sidebar").is_visible() and mp.locator(".topnav").is_visible(), "tablet: top navigation instead of the sidebar")
        shot(mp, f"13-{label}-results", False)
        mp.goto(BASE + f"/roles/{top['id']}")
        expect(mp.get_by_role("heading", name=top["title"], level=1)).to_be_visible()
        check(no_overflow(mp), f"{label}: career profile fits the screen width")
        shot(mp, f"14-{label}-career-profile", False)
        mp.goto(BASE + f"/roadmap/{top['id']}")
        expect(mp.locator("ol.journey")).to_be_visible()
        if mobile:
            check(mp.locator("article.stage-panel").count() == 0, f"{label}: the route is shown on its own first")
            shot(mp, f"15-{label}-route", False)
            mp.locator(f"ol.journey a[href$='/{next_stage}']").click()
            expect(mp.get_by_role("link", name="← All stages")).to_be_visible()
            check(mp.locator("ol.journey").count() == 0, f"{label}: tapping a stage opens its own page with a back link")
        else:
            check(mp.locator("ol.journey").is_visible() and mp.locator("article.stage-panel").is_visible(), f"{label}: route and stage side by side")
        check(no_overflow(mp), f"{label}: stage detail fits the screen width")
        box = mp.locator(".check input").first
        box.scroll_into_view_if_needed(); box.check()
        expect(box).to_be_checked()
        mp.wait_for_timeout(500)
        mp.evaluate("window.scrollTo(0, 0)")
        shot(mp, f"16-{label}-stage", False)
        c.close()

    print("Secondary paths: skill check only, follow limit, unfollow, undo")
    page.goto(BASE + f"/roadmap/{top['id']}/{done_stage}")
    m10 = mark()
    page.get_by_role("button", name="Mark as not done").first.click()
    expect(page.get_by_text("Marked as not done")).to_be_visible()
    check(json.loads(last_api("PUT", rf"/stages/{done_stage}$", m10)["request"]) == {"done": False}, "a completed stage can be marked as not done")
    traits_before = json.loads(last_api("GET", r"/profiles/[0-9a-f]{32}$")["response"])["traits"]
    page.goto(BASE + "/assessment/take?mode=skills")
    sq = json.loads(last_api("GET", r"/assessment\?mode=skills")["response"])
    for i in range(sq["count"]):
        expect(page.locator("h1.question-prompt")).to_have_text(sq["questions"][i]["prompt"])
        page.get_by_role("radio").nth(3).click()
        if i < sq["count"] - 1: page.get_by_role("button", name="Next").click()
    m11 = mark()
    page.get_by_role("button", name="Save").click()
    page.wait_for_url(f"**/roadmap/{top['id']}")
    after = json.loads(last_api("POST", r"/assessment$", m11)["response"])["profile"]
    check(after["traits"] == traits_before and after["skills"]["PROGRAMMING"] == 3 and after["weeklyHours"] == 15,
          "skill-check-only retake changes skills and hours, not work-style answers")
    expect(page.get_by_text(re.compile("marked as already covered from your skill check"))).to_be_visible()
    check(True, "the roadmap re-plans and explains the covered stages")
    others = [m["role"]["id"] for m in recs[1:4]]
    for rid in others[:2]:
        page.goto(BASE + f"/roadmap/{rid}")
        page.get_by_role("button", name="Follow this roadmap").click()
        expect(page.get_by_role("button", name="Stop following")).to_be_visible()
    page.goto(BASE + f"/roadmap/{others[2]}")
    page.get_by_role("button", name="Follow this roadmap").click()
    expect(page.get_by_role("alert")).to_contain_text("You can follow up to 3 roadmaps")
    check(True, "a fourth roadmap is refused with the API's 409 message shown inline")
    check(page.locator("nav[aria-label='Followed roadmaps'] a").count() == 3, "the three followed roadmaps appear as tabs")
    page.goto(BASE + f"/roadmap/{others[0]}")
    page.get_by_role("button", name="Stop following").click()
    page.wait_for_url("**/roadmap/*")
    expect(page.locator("nav[aria-label='Followed roadmaps'] a")).to_have_count(2)
    check(True, "stop following removes the roadmap")
    shot(page, "17-skills-recheck-roadmap")


    print("Discover: career map, sortable table, compare")
    m12 = mark()
    page.goto(BASE + "/discover")
    expect(page.get_by_role("heading", name="Discover roles")).to_be_visible()
    roles = json.loads(last_api("GET", r"/roles$", m12)["response"])["roles"]
    check(page.locator(".map svg [data-role]").count() == len(roles) or page.locator(".map svg g[tabindex]").count() == len(roles),
          f"the career map draws all {len(roles)} roles from the API")
    rows = page.locator("table[aria-label='Role comparison'] tbody tr")
    check(rows.count() == len(roles), "the role table lists every role")
    page.locator(".filter-chip", has_text="Cybersecurity").click()
    check(all("Cybersecurity" in rows.nth(i).inner_text() for i in range(rows.count())) and rows.count() >= 1, "domain filter narrows the table")
    page.get_by_role("button", name="All domains").click()
    page.get_by_role("button", name="Role", exact=True).click()
    names = [rows.nth(i).locator("a").first.inner_text() for i in range(rows.count())]
    check(names == sorted(names), "sorting by role name works")
    for rid in [recs[0]["role"]["id"], recs[1]["role"]["id"]]:
        title = next(r["title"] for r in roles if r["id"] == rid)
        page.get_by_label(f"Compare {title}").click()
        expect(page.get_by_label(f"Compare {title}")).to_be_checked()
    expect(page.locator(".compare")).to_be_visible()
    expect(page.locator(".compare")).to_contain_text(recs[0]["role"]["title"])
    expect(page.locator(".compare")).to_contain_text(recs[1]["role"]["title"])
    ctext = page.locator(".compare").inner_text()
    check(recs[0]["role"]["title"] in ctext and recs[1]["role"]["title"] in ctext and "compare=" in page.url,
          "comparing two roles shows them side by side, kept in the address")
    shot(page, "18-discover-compare", False)

    print("Opportunities: verified programmes, filters, save")
    m13 = mark()
    page.goto(BASE + "/opportunities")
    expect(page.get_by_role("heading", name="Opportunities")).to_be_visible()
    olist = json.loads(last_api("GET", r"/opportunities\?profileId=", m13)["response"])
    shown = page.locator("section.opp-table tbody tr")
    verified = olist["verified"]
    check(olist["liveJobFeed"] is False and olist["listingsAreDemo"] and olist["listings"] == [], "the API says there is no live job feed and sends no demo listings unless asked")
    check(shown.count() == len(verified) and all(o["title"] in page.locator("section.opp-table").inner_text() for o in verified),
          f"only the {len(verified)} verified programmes are shown by default (no fictional listings)")
    page.get_by_label("Search opportunities").fill("summer of code")
    check(shown.count() == 1, "search narrows the list")
    page.get_by_label("Search opportunities").fill("")
    first = verified[0]
    m14 = mark()
    page.get_by_role("button", name=f"Save {first['title']}").click()
    expect(page.get_by_role("button", name=f"Unsave {first['title']}")).to_be_visible()
    check(json.loads(last_api("PUT", rf"/saved/{first['id']}$", m14)["request"]) == {"saved": True}, "saving goes through PUT /saved")
    page.get_by_label(re.compile("Saved only")).check()
    check(shown.count() == 1, "the saved-only filter shows the saved programme")
    page.get_by_label(re.compile("Saved only")).uncheck()
    detail_links = page.locator("aside.opp-detail a[target=_blank]")
    check(detail_links.count() >= 1 and detail_links.first.get_attribute("href").startswith("https://"), "the detail panel links to the official page")
    shot(page, "19-opportunities", False)
    page.get_by_label("Demo listings (fictional)").check()
    expect(page.get_by_text("Demo listings are shown")).to_be_visible()
    check(last_api("GET", r"includeDemo=true")["status"] == 200, "demo listings are only fetched when asked for, and labelled")

    print("Subjects and market notes")
    page.goto(BASE + "/subjects")
    expect(page.get_by_role("heading", name="Subjects")).to_be_visible()
    expect(page.locator("table.matrix tbody tr.sem-row").first).to_be_visible()
    page.wait_for_load_state("networkidle")
    subj = [json.loads(e["response"])["subjects"] for e in api_log if e["method"] == "GET" and "/subjects?branch=CSE" in e["path"] and e["status"] == 200]
    total_subj = sum(len(x) for x in subj[-8:])
    expect(page.locator("table.matrix tbody tr:not(.sem-row)")).to_have_count(total_subj)
    check(len(subj) >= 8,
          f"the subject matrix shows all {total_subj} subjects returned for semesters 1-8")
    page.locator("table.matrix tbody tr:not(.sem-row)").nth(3).click()
    check(subj[-8:][0] and page.locator("aside[aria-label='Subject details'] h2").inner_text() != "", "selecting a subject shows where it is used")
    shot(page, "20-subjects", False)
    m15 = mark()
    page.goto(BASE + "/market")
    expect(page.get_by_role("heading", name="Market notes")).to_be_visible()
    mk = json.loads(last_api("GET", r"/market\?demo=false", m15)["response"])
    check(mk["meaningful"] is False and page.get_by_text("No market statistics yet").is_visible(), "with no real snapshot, no statistics are shown")
    check(page.locator("table.data tbody tr").count() == len(mk["editorialDemand"]), "editorial demand for every role is shown, labelled as editorial")
    page.get_by_label(re.compile("Preview this page with demo data")).check()
    expect(page.get_by_text("Demo preview")).to_be_visible()
    check(True, "demo statistics are shown only on request, with a warning")
    shot(page, "21-market", False)

    print("Profile editing")
    page.goto(BASE + "/profile")
    page.fill("#pname", "Jayasurya Kumar")
    page.select_option("#psem", "4")
    m16 = mark()
    page.get_by_role("button", name="Save changes").click()
    expect(page.get_by_text("Profile saved")).to_be_visible()
    sent = json.loads(last_api("PATCH", r"/profiles/[0-9a-f]{32}$", m16)["request"])
    check(sent["name"] == "Jayasurya Kumar" and sent["semester"] == 4, "profile edits are saved via PATCH /profiles")
    expect(page.locator(".who-name").first).to_have_text("Jayasurya Kumar")
    page.reload()
    check(page.locator("#pname").input_value() == "Jayasurya Kumar" and page.locator("#psem").input_value() == "4", "edits survive a refresh")
    page.fill("#pname", "")
    page.get_by_role("button", name="Save changes").click()
    expect(page.get_by_role("alert").first).to_be_visible()
    check(True, "an empty name is rejected with a visible error")
    page.reload()

    print("Curator tools")
    page.goto(BASE + "/curator")
    csv = (ROOT / "backend" / "test-data" / "opportunities-template.csv").read_text()
    page.fill("#csv", csv)
    expect_errors["on"] = True
    page.fill("#token", "wrong-token-0000000000")
    page.get_by_role("button", name="Import snapshot").click()
    expect(page.get_by_role("alert").first).to_be_visible()
    check(last_api("POST", r"/curator/import$")["status"] in (401, 403), "a wrong curator token is refused")
    expect_errors["on"] = False
    page.fill("#token", CURATOR_TOKEN)
    m17 = mark()
    page.get_by_role("button", name="Import snapshot").click()
    expect(page.get_by_role("status").filter(has_text="Imported")).to_be_visible()
    imp = last_api("POST", r"/curator/import$", m17)
    check(imp["status"] == 200 and json.loads(imp["response"])["applied"], "a valid CSV snapshot is imported")
    check(page.evaluate("JSON.stringify(localStorage) + JSON.stringify(sessionStorage)").find(CURATOR_TOKEN) == -1,
          "the curator token is not stored in the browser")
    page.goto(BASE + "/opportunities")
    expect(page.get_by_text("Backend Developer Intern")).to_be_visible()
    check(True, "imported listings appear on Opportunities with their source")
    page.goto(BASE + "/curator")
    page.fill("#token", CURATOR_TOKEN)
    m18 = mark()
    page.get_by_role("button", name="Go back to demo listings").click()
    page.wait_for_timeout(600)
    check(last_api("POST", r"/curator/reset$", m18)["status"] == 204, "the curator can go back to the demo set")
    check(no_overflow(page), "Phase 3 screens have no horizontal overflow")

    check(not console_errors, f"no JavaScript errors in the console ({console_errors[:3]})")
    ctx.close()

if __name__ == "__main__":
    main()
