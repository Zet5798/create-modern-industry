---
name: mod-verify
description: Mandatory automated headless verification pipeline for Create: Modern Industry (runData, build, GameTests, dedicated server smoke check, Create 6.0.10 import check, and texture contact-sheet audit).
---

# Create: Modern Industry — Verification Skill

Run these commands after making changes; do not offload automatable checks to `HUMAN_QA.md`.

## 1. Datagen + Build
```bash
./gradlew runData --offline && ./gradlew build --offline
```
- Never hand-edit `src/generated/resources`.
- Confirm `build/libs/modernindustry-*.jar` succeeds with zero compile errors.

## 2. Headless GameTests
```bash
./gradlew runGameTestServer --offline
```
- Must pass **all** required tests (`defaultBatch`, `configToggle`, `configPause`).
- When adding or modifying behavior (Belts, Depots, Basins, ports, buckets, `BoilerHeater`, cooling, NBT round-trip, config clamping, asset integrity), add or update a GameTest first.

## 3. Dedicated Server Smoke Test (when touching common/server code)
```bash
timeout 50s ./gradlew runServer --offline > /tmp/modernindustry-runserver.log 2>&1; true
grep -E "Done \(|recipes|advancements|RuntimeDistCleaner|NoClassDefFoundError|modernindustry.*ERROR|Exception" /tmp/modernindustry-runserver.log | head -n 25
```
- Must print `Done (...)!` with zero `RuntimeDistCleaner`, `NoClassDefFoundError`, or `modernindustry` errors.

## 4. Create `6.0.10` / Ponder `1.0.82` Compatibility Check
```bash
python3 - <<'PY'
import os, re, zipfile, io
jar = os.environ["CREATE_6010_JAR"]
classes = set()
def scan(zf):
    for n in zf.namelist():
        if n.endswith(".class"): classes.add(n[:-6].replace("/", "."))
        elif n.startswith("META-INF/jarjar/") and n.endswith(".jar"):
            with zipfile.ZipFile(io.BytesIO(zf.read(n))) as inn: scan(inn)
with zipfile.ZipFile(jar) as z: scan(z)
pat = re.compile(r"^\s*import\s+((?:com\.simibubi\.create|net\.createmod|dev\.engine_room\.flywheel|com\.tterrag\.registrate)\.[A-Za-z0-9_.$]+);", re.M)
imps = {m for r,_,fs in os.walk("src/main/java") for f in fs if f.endswith(".java") for m in pat.findall(open(os.path.join(r,f)).read()) if not m.endswith(".*")}
missing = [i for i in sorted(imps) if i not in classes and not any((".".join(i.split(".")[:k])+"$"+"$".join(i.split(".")[k:])) in classes for k in range(len(i.split("."))-1,0,-1))]
print("Imports:", len(imps), "Missing in Create 6.0.10:", missing)
PY
```
- Must report `Missing in Create 6.0.10: []`.

## 5. Texture Contact-Sheet Audit (when adding or editing PNGs)
- Render new/modified 16×16 textures at 4×–8× nearest-neighbor on a dark background into the artifact scratch directory and inspect them with `read_file` before declaring art complete.
- Never copy the jar into `.minecraft/versions/.../mods/` unless explicitly asked.
