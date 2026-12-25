"""Opens a world to try the trading in, with Operator's Armory, BEI and Show Me What This Is. It is built the first time and kept after that.

Delete neoforge-26.3/run/play/saves to start over. With the word hidden it runs on the isolated desktop, takes two pictures and quits.
It takes the newest built Operator's Armory; OE_ARMORY picks a checkout of it.
"""
import os
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FOLDER = ROOT / "neoforge-26.3"
TOOLS = Path.home() / ".claude" / "tools"
BASH = r"C:\Program Files\Git\usr\bin\bash.exe"
# bash started directly, as from PowerShell, does not have its own tools on the path
os.environ["PATH"] = str(Path(BASH).parent) + os.pathsep + os.environ["PATH"]


def built(folder):
    jars = [p for p in (folder / "build/libs").glob("*.jar") if not any(w in p.name for w in ("sources", "api", "dev"))]
    return str(max(jars, key=lambda p: p.stat().st_mtime))


# the newest built Armory, from its checkout or one of its worktrees
armory = ROOT.parent / "OperatorsArmory"
checkouts = [Path(os.environ["OE_ARMORY"])] if "OE_ARMORY" in os.environ else [armory, *armory.glob(".claude/worktrees/*")]
newest = max((c / "neoforge-26.3" for c in checkouts if list((c / "neoforge-26.3/build/libs").glob("oa-*.jar"))), key=lambda c: Path(built(c)).stat().st_mtime)
others = [newest]
others += [ROOT.parent / folder for folder in ("BEI/versions/mc26.3/neoforge", "SMWTI/versions/mc26.3/neoforge")]
cache = Path.home() / ".gradle/caches/modules-2/files-2.1/com.itmecasey/arceffects"
effects = max((p for p in cache.rglob("arceffects-26.3-neoforge-*.jar") if "sources" not in p.name), key=lambda p: p.stat().st_mtime)
jars = ";".join([built(folder) for folder in others] + [str(effects)])
subprocess.run([sys.executable, str(TOOLS / "showcase-options.py"), str(FOLDER / "run/play")], check=True)
gradle = [(TOOLS / "gradle-slot.sh").as_posix(), "./gradlew", "runClient", "-PdevTools", f"-PdevJars={jars}", "--no-daemon"]
if "hidden" not in sys.argv:
    game = subprocess.Popen([BASH, *gradle], cwd=FOLDER, env=os.environ | {"OE_PLAY": "1", "OE_RUN": "run/play"})
    subprocess.run(["powershell", "-NoProfile", "-File", str(TOOLS / "place-window.ps1"), "-Session", "Operators Exchange", "-Wait", "300"], check=False)
    sys.exit(game.wait())
DESKTOP = "OperatorsExchangeTest"
launcher = ["powershell", "-NoProfile", "-File", str(TOOLS / "launch-isolated.ps1"), "-Desktop", DESKTOP, "-WorkDir", str(ROOT)]
log = Path(os.environ["LOCALAPPDATA"]) / "launch-isolated" / f"{DESKTOP}.log"
log.unlink(missing_ok=True)
line = " ".join(f'"{part}"' for part in [BASH, *gradle])
subprocess.run([*launcher, "-Run", "-RunDir", str(FOLDER / "run/play"), "-Command", f'cd /d "{FOLDER}" && set "OE_PLAY=shot"&& set "OE_RUN=run/play"&& {line}'], stdout=subprocess.DEVNULL, check=False)
text = ""
try:
    end = time.time() + 400
    while time.time() < end and "BUILD SUCCESSFUL" not in text and "BUILD FAILED" not in text:
        time.sleep(3)
        text = log.read_text(encoding="utf-8", errors="replace") if log.exists() else ""
finally:
    subprocess.run([*launcher, "-Kill"], stdout=subprocess.DEVNULL, check=False)
done = "OE-PLAY ready" in text and "BUILD SUCCESSFUL" in text
print("ready" if done else "NOT READY: " + str(log))
sys.exit(not done)
