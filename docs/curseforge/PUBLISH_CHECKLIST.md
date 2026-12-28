# CurseForge Publishing Checklist — Create: Modern Industry v1.0.2

Manual upload sheet (no credentials/API upload configured in this repo).

## 1. Project Setup Fields

| Field | Value |
|---|---|
| **Project Name** | `Create: Modern Industry` |
| **Game** | `Minecraft` → `Mods` |
| **Summary** *(134 chars, max 150)* | `Kinetic Create addon with Project PACER pulsed thermal power, a 65,536 SU 5x5x1 Mega Steam Turbine, 5 overhead machines & steam loops.` |
| **Primary Category** | `Create` *(under Technology → Addons)* |
| **Additional Categories** | `Technology`, `Processing`, `Energy, Fluid, and Item Transport` |
| **License** | `MIT License` |
| **Source Code URL** | `https://github.com/Zet5798/create-modern-industry` |
| **Issue Tracker URL** | `https://github.com/Zet5798/create-modern-industry/issues` |
| **Mod Avatar** | `docs/curseforge/media/avatar-512.png` (`512×512` RGBA PNG — exceeds `400×400` min) |
| **Description Format** | `Markdown` — paste contents of `docs/curseforge/DESCRIPTION.md` |

## 2. File Upload Fields (`v1.0.2`)

| Field | Value |
|---|---|
| **JAR File** | `build/libs/modernindustry-1.0.2.jar` (PACER and Ponder fixes) |
| **SHA-256** | `9caf411bf0fc75e21d8936b141eeff100f47e5846cfcfefd4ec7f019b5cb7f8f` |
| **Display Name** | `Create: Modern Industry 1.0.2 (MC 1.21.1)` |
| **Release Type** | `Release` |
| **Minecraft Version** | `1.21.1` |
| **Mod Loader** | `NeoForge` |
| **Environment** | Client + Server (`BOTH`) |
| **Changelog** | Paste contents of `docs/curseforge/CHANGELOG_1.0.2.md` (Markdown) |

## 3. Relations (Dependencies)

| Mod | Relation Type |
|---|---|
| **Create** (`slug: create`, `6.0.0+` / tested `6.0.4–6.0.10`) | **Required Dependency** |
| **Just Enough Items (JEI)** (`slug: jei`) | **Optional Dependency** |

## 4. Gallery Upload Order (Images Tab)

Upload from `docs/curseforge/media/` and **star image #1 ("Feature Media")** so it leads the carousel:

1. `01-hero-pacer-mega.jpg` ★ **Featured** — *Project PACER `7×7×7` pulse chamber alongside the `5×5×1` Mega Steam Turbine (`65,536 SU @ 64 RPM`).*
2. `02-mega-turbine-closeup.jpg` — *Close-up of the `5×5×1` Mega Steam Turbine: `3×3` octagonal shroud, 12-blade rotor, and thickened kinetic shaft.*
3. `03-pacer-controls.jpg` — *Create-native PACER control station: Gas Scrubber mode lamp, Redstone Link, Fluid Valve, Display Link, and lectern-ready Operator's Manual.*
4. `04-overhead-machines.jpg` — *All 5 overhead processing actors mounted 2 blocks above real Create `Basin` and `Depot` setups.*
5. `05-steam-and-radial-power.jpg` — *Rankine steam boiler (`Fuel Burner` + `Industrial Turbine` + `Reaction Vat`) and 4-cylinder Radial Fuel Engine (`8,192 SU`).*
6. `06-rock-salt-dome.jpg` — *Overworld Rock Salt Dome cutaway (non-ore geological feature, toggleable in config).*
7. `07-mega-ponder.jpg` — *Built-in `pacer_mega` Ponder scene teaching the `5×5×1` frame, steam manifolds, and `Threshold Switch` exhaust monitoring.*
8. `08-manual-ponder.jpg` — *Built-in `pacer_manual` Ponder scene teaching two-pulse Manual mode with `Fluid Valve` + `Gearshift` + `Redstone Link`.*

> **Note:** Do **not** upload `docs/foundry/pacer/*`, `docs/foundry/integration/*`, or `docs/foundry/items.png` to CurseForge — those pre-`1.0.0` images show the old `3×3×5` Mega Turbine and removed blocks/refined metals. If you also want to add `docs/showcase/*.jpg`, caption them clearly as stylized renders with decorative background blocks.

## 5. Pre-Submission Moderation Check

- [ ] Description is in English and matches the `v1.0.2` JAR (no removed blocks/items claimed).
- [ ] All external links (GitHub repo, Issue Tracker, Modpack API docs, MIT License) sit strictly at the **bottom** of the description.
- [ ] Avatar is `512×512` PNG, square `1:1`, original artwork (no Mojang/Minecraft logo).
- [ ] Featured hero image is starred and clearly depicts real `v1.0.0` Project PACER + `5×5×1` Mega Steam Turbine visuals.
- [ ] Verify CurseForge auto-detected `neoforge.mods.toml` dependencies (`create`, `neoforge`, `minecraft`) and double-check Relations tab manually.

## 6. Completed in `v1.0.1` (Optional Next Polish)

- ~~Update `PacerStories.CAVITY` (`Poured Concrete` → `vanilla concrete`)~~ — Done in `v1.0.1`.
- ~~Replace embedded `src/main/resources/logo.png` (`256×256`) with `512×512`~~ — Done in `v1.0.1`.
- ~~Add `includeEmptyDirs = false` to `tasks.named('jar', Jar)` in `build.gradle`~~ — Done in `v1.0.1`.
- Optional future: align `neoforge` versionRange in `META-INF/neoforge.mods.toml` from `[21.1.0,)` to `[21.1.172,)`, and consider recapturing `08-manual-ponder.jpg` if you want the updated Pulse 2 text shown in the Ponder frame (screenshot #8 currently shows the Link setup step, so it stays accurate!).
