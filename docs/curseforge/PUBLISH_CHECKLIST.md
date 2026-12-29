# CurseForge Publishing Checklist — Create: Modern Industry v2.0.0

Manual upload sheet (no credentials/API upload configured in this repo).

## 1. Project Setup Fields

| Field | Value |
|---|---|
| **Project Name** | `Create: Modern Industry` |
| **Game** | `Minecraft` → `Mods` |
| **Summary** | `Build a Create factory with nine machines, a hand-started steam plant, underground salt cavities and a 65,536 SU Mega Steam Turbine.` |
| **Primary Category** | `Create` *(under Technology → Addons)* |
| **Additional Categories** | `Technology`, `Processing`, `Energy, Fluid, and Item Transport` |
| **License** | `MIT License` |
| **Source Code URL** | `https://github.com/Zet5798/create-modern-industry` |
| **Issue Tracker URL** | `https://github.com/Zet5798/create-modern-industry/issues` |
| **Mod Avatar** | `docs/curseforge/media/avatar-512.png` (`512×512` RGBA PNG — exceeds `400×400` min) |
| **Description Format** | `Markdown` — paste contents of `docs/curseforge/DESCRIPTION.md` |

## 2. File Upload Fields (`v2.0.0`)

| Field | Value |
|---|---|
| **JAR File** | `build/libs/modernindustry-2.0.0.jar` (PACER surface plant) |
| **SHA-256** | `a323beffa9bb3b7f5f44460108f6af828109f3854a525888d6d5099c76aa95b3` |
| **Display Name** | `Create: Modern Industry 2.0.0 (MC 1.21.1)` |
| **Release Type** | `Release` |
| **Minecraft Version** | `1.21.1` |
| **Mod Loader** | `NeoForge` |
| **Environment** | Client + Server (`BOTH`) |
| **Changelog** | Paste contents of `docs/curseforge/CHANGELOG_2.0.0.md` (Markdown) |

## 3. Relations (Dependencies)

| Mod | Relation Type |
|---|---|
| **Create** (`slug: create`, `6.0.0+` / tested `6.0.4–6.0.10`) | **Required Dependency** |
| **Just Enough Items (JEI)** (`slug: jei`) | **Optional Dependency** |

## Gallery

Use the following images from [media](media) in order. The first six are new 1280 × 720 Minecraft 1.21.1 captures on Create 6.0.10 with shaders off. The viewing platform, extra gantry and viewing wall are scenery. The Dissolver runs on a separate demonstration rig. The [archive](archive) contains earlier layouts and concept art and is excluded from this release.

| Order | Image | Gallery caption |
|---|---|---|
| 1 · Featured | [Arched dome](media/01-pacer-surface.png) | A glass dome houses the surface controls beside the turbine hall. |
| 2 | [Borehole drop](media/02-borehole-drop.png) | A pulse charge passes a window in the 16-ring borehole. |
| 3 | [Dissolver](media/03-cavity-dissolver.png) | Water and rotation drive the Cavity Dissolver through Rock Salt. |
| 4 | [Rock Salt chamber](media/04-salt-cavity.png) | Inward-facing nozzles spray the chamber as a charge enters from above. |
| 5 | [Condenser](media/05-condenser.png) | Six connected Reaction Vats condense spent steam for the return line. |
| 6 | [Mega Hall](media/06-mega-hall.png) | The Mega Steam Turbine supplies up to 65,536 SU at 64 RPM. |
| 7 | [Overhead machines](media/07-overhead-machines.jpg) | Five processing machines work over Create Basins and Depots. |
| 8 | [Steam and radial engines](media/08-steam-and-radial-power.jpg) | A boiler, Industrial Turbine and radial Fuel Engine power the workshop. |
| 9 | [Geology](media/09-rock-salt-dome.jpg) | A cutaway shows a Rock Salt deposit in the Overworld. |

## Publication status

Local kit only. Before upload, confirm the approved release is on the default branch so the guide and schematic links in the project description resolve to 2.0.0. Compare the upload checksum with [RELEASE.md](../../RELEASE.md). Keep the previous file available for players running 1.x chambers.
