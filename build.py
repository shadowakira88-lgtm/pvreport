#!/usr/bin/env python3
"""Build dist/ from template/app.html.  Usage: python3 build.py "release notes"
Version is read from VERSION; build number = YYMMDDHHMM (UTC+8)."""
import json, sys, pathlib, datetime
R = pathlib.Path(__file__).parent
ver = (R / "VERSION").read_text().strip()
now = datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(hours=8)
build = int(now.strftime("%y%m%d%H%M"))
notes = sys.argv[1] if len(sys.argv) > 1 else json.loads((R / "dist/version.json").read_text()).get("notes", "")
t = (R / "template/app.html").read_text(encoding="utf-8")
(R / "dist").mkdir(exist_ok=True)
for plat, title, name in (("android", "", "PV_String_TC_Android.html"), ("windows", "Windows", "PV_String_TC_Windows.html")):
    h = t.replace("@@TITLE@@", title).replace("@@VERSION@@", ver).replace("@@BUILD@@", str(build)).replace("@@PLATFORM@@", plat)
    (R / "dist" / name).write_text(h, encoding="utf-8")
(R / "dist/version.json").write_text(json.dumps({"version": ver, "build": build, "notes": notes}, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
print("built", ver, build)
