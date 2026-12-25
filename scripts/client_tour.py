"""Runs the dev screenshot tour on a real client, hidden and muted, and leaves the frames in neoforge-26.3/run/tour/screenshots.

The client runs through the studio's isolated launcher (its own hidden Windows desktop) and quits by itself when the tour ends.
With the word armory, Operator's Armory runs beside the mod; its folder lies beside this one and is built.
With the word finds only the containers and what lies around are shown.
With viewers and a list such as bei,smwti it starts those mods too and shows the recipe pages and what they say about a crate, a shelf and a radio.
"""
import os
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FOLDER = ROOT / "neoforge-26.3"
RUN = FOLDER / "run" / "tour"
TOOLS = Path.home() / ".claude" / "tools"
DESKTOP = "OperatorsExchangeTest"
RUN.mkdir(parents=True, exist_ok=True)
OPTIONS = RUN / "options.txt"
wanted = {"tutorialStep": "none", "onboardAccessibility": "false", "skipMultiplayerWarning": "true", "joinedFirstServer": "true"}
lines = OPTIONS.read_text().splitlines() if OPTIONS.exists() else []
OPTIONS.write_text("\n".join([l for l in lines if l.split(":")[0] not in wanted] + [f"{k}:{v}" for k, v in wanted.items()]) + "\n")
for old in (RUN / "screenshots").glob("oe_*.png"):
    old.unlink()
LOG = Path(os.environ["LOCALAPPDATA"]) / "launch-isolated" / f"{DESKTOP}.log"
GRADLE = f'"C:\\Program Files\\Git\\usr\\bin\\bash.exe" "{(TOOLS / "gradle-slot.sh").as_posix()}" ./gradlew'
jars = ""
if "armory" in sys.argv:
    armory = Path(os.environ.get("OE_ARMORY", ROOT.parent / "OperatorsArmory"))  # another checkout of it
    newest = lambda files: str(max(files, key=lambda p: p.stat().st_mtime))
    cache = Path.home() / ".gradle/caches/modules-2/files-2.1/com.itmecasey/arceffects"
    jars = f' "-PdevJars={newest((armory / "neoforge-26.3/build/libs").glob("oa-*.jar"))};{newest(p for p in cache.rglob("arceffects-26.3-neoforge-*.jar") if "sources" not in p.name)}"'


extra = sys.argv[sys.argv.index("viewers") + 1].split(",") if "viewers" in sys.argv else []
ours = {"bei": "BEI/versions/mc26.3/neoforge", "smwti": "SMWTI/versions/mc26.3/neoforge"}
devjars = [j for j in jars.partition("-PdevJars=")[2].rstrip('"').split(";") if j]
for mod in extra:
    if mod in ours:
        built = [p for p in (ROOT.parent / ours[mod] / "build/libs").glob("*.jar") if not any(w in p.name for w in ("sources", "api", "dev"))]
        devjars.append(str(max(built, key=lambda p: p.stat().st_mtime)))
jars = f' "-PdevJars={";".join(devjars)}"' if devjars else ""
theirs = ",".join(mod for mod in extra if mod not in ours)
if theirs:
    jars += f" -PdevMods={theirs}"


def launcher(*args):
    subprocess.run(["powershell", "-NoProfile", "-File", str(TOOLS / "launch-isolated.ps1"), "-Desktop", DESKTOP, "-WorkDir", str(ROOT), *args], stdout=subprocess.DEVNULL, check=False)


if LOG.exists():
    LOG.unlink()
launcher("-Run", "-RunDir", str(RUN), "-Command", f'cd /d "{FOLDER}" && set "OE_TOUR={"viewers" if extra else "finds" if "finds" in sys.argv else 1}"&& set "OE_RUN=run/tour"&& {GRADLE} runClient -PdevTools{jars} --no-daemon')
result = 1
read = lambda: LOG.read_text(encoding="utf-8", errors="replace") if LOG.exists() else ""
try:
    deadline = time.time() + 1200
    while time.time() < deadline:
        time.sleep(3)
        text = read()
        if "OE-TOUR done" in text:
            result = 0
            time.sleep(8)
            break
        if any(end in text for end in ("BUILD FAILED", "BUILD SUCCESSFUL", "Loading errors encountered", "Mod loading has failed", "Preparing crash report", "---- Minecraft Crash Report", "OE-TOUR could not delete")):
            break
finally:
    launcher("-Kill")
for line in read().splitlines():
    if any(key in line for key in ("OE-TOUR could", "OE-TOUR good", "Unable to load", "Unable to bake", "Missing model", "Missing block model", "FAILED", "error:", "Exception", "at com.itmecasey")) or "oe:" in line and "WARN" in line:
        print(line[:220])
print("frames:", len(list((RUN / "screenshots").glob("oe_*.png"))), "exit", result)
sys.exit(result)
