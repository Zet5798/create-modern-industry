# Minimal Human Checks (Subjective / Shader-Only)

All functional checks (recipes, Belt/Depot/Basin processing, dedicated side gas ports, fluid buckets, `BoilerHeater`, `Steam` turbine, `Reaction Vat` condensing, Display Links, comparators, NBT round-trips, config clamping, asset/texture integrity, dedicated server boot, and Create `6.0.10` import compatibility) are verified automatically via `./gradlew runGameTestServer --offline` and `.agents/skills/mod-verify/SKILL.md`.

See the [factory report](docs/FACTORY_TEST.md) for measured shader performance and Ponder playback. The remaining judgments are subjective.

- [ ] **Shader-pack look & contrast:** inspect the glowing `Fuel Burner` grate, thickened `Electrorefining` chain/cradle, solid brass-framed status bezels (`Industrial Turbine` & `Fuel Engine`), pipe flanges, and translucent `Steam` / `Synthetic Fuel` / `Volatile Electrolyte` under your Iris/Euphoria shader pack.
- [ ] **Audio comfort:** confirm machine, `Fuel Burner`, `Fuel Engine`, and `Industrial Turbine` volume balance feels pleasant at default `machine.soundVolume = 0.5`.
- [ ] **Live Ponder feel:** consider pacing and readability at your preferred GUI scale. Automated playback ran faster than normal to check every keyframe.
