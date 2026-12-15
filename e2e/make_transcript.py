"""Turns e2e/artifacts/api-log.json (recorded by the browser test) into a readable transcript."""
import json, re
from pathlib import Path
ART = Path(__file__).resolve().parent / "artifacts"
log = json.loads((ART / "api-log.json").read_text())

def norm(path):
    p = re.sub(r"[0-9a-f]{32}", "{profileId}", path.split("?")[0])
    return p

def trim(obj, depth=0):
    if isinstance(obj, list):
        out = [trim(x, depth + 1) for x in obj[:2]]
        if len(obj) > 2: out.append(f"… {len(obj) - 2} more")
        return out
    if isinstance(obj, dict):
        return {k: trim(v, depth + 1) for k, v in obj.items()}
    if isinstance(obj, str) and len(obj) > 140: return obj[:137] + "…"
    return obj

seen, lines = set(), ["# Vector Phase 2: API calls made by the browser", "",
    f"Recorded by `e2e/flow_test.py` in Chrome against the running Java API: {len(log)} calls in total.",
    "One example of each distinct call is shown; long lists are cut to two items, long strings to 140 characters.", ""]
for e in log:
    key = (e["method"], norm(e["path"]), e["status"] // 100)
    if key in seen: continue
    seen.add(key)
    lines.append(f"## {e['method']} {e['path'].split('/api/v1',1)[-1].split('?')[0] if False else e['path']} → {e['status']}")
    if e["request"]:
        try: req = json.dumps(trim(json.loads(e["request"])), indent=2, ensure_ascii=False)
        except Exception: req = e["request"]
        lines += ["Request body:", "```json", req, "```"]
    if e["response"]:
        try: res = json.dumps(trim(json.loads(e["response"])), indent=2, ensure_ascii=False)
        except Exception: res = e["response"][:400]
        lines += ["Response:", "```json", res, "```"]
    lines.append("")
(ART / "api-transcript.md").write_text("\n".join(lines))
print(len(seen), "distinct calls")
