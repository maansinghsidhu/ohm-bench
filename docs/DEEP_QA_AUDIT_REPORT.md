# OhmBench — Deep Button, Feature, Screenshot & 13-Language QA Audit Report

- **App / Package**: OhmBench (`io.appfactory.ohmbench` FOSS / `com.ohmbench` Play)
- **PR**: [maansinghsidhu/ohm-bench#5](https://github.com/maansinghsidhu/ohm-bench/pull/5) (`feat/deep-qa-button-i18n-audit` -> `main`)
- **Verified CI Run (KVM Emulator + Maestro + 13-Locale Sweep)**: [Run #47652645331](https://github.com/maansinghsidhu/ohm-bench/actions/runs/47652645331) (commit `f12810a`, 100% green: Stage 1 in 2m43s, Stage 2 in 19m23s)
- **Target Locales (13)**: `en`, `es`, `pt-BR`, `fr`, `de`, `it`, `ja`, `ko`, `zh-CN`, `hi`, `id`, `tr`, `ar`

---

## 1. Automated CI, Static Analysis, Unit & KVM E2E Results

| Gate | Scope & Result |
|---|---|
| **Stage 1 — Compile, Format & Tests** | `spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest` — **PASSED** (`2m43s`) |
| **Stage 2 — R8 Release, Purity & 16 KB** | Dual-flavor R8 APKs, FOSS binary purity check (0 GMS/Firebase/trackers), 16 KB alignment compliance — **PASSED** |
| **KVM Emulator Maestro E2E (`5/5` Flows)** | API 33 `pixel_6` KVM emulator: `launch-and-resistor-bands` (73.05s), `settings-auth-and-subscription` (101.421s), `smd-decoder-and-ohms-law` (69.836s), `bench-bom-and-clear` (43.068s), `pro-preview-and-555-simulator` (92.636s) — **5/5 PASSED, 0 failures** |
| **i18n Validation (`validate_i18n.py`)** | `python scripts/validate_i18n.py ohm-bench` — **PASS** (100% key coverage, valid format specifiers, `android:supportsRtl="true"`) |
| **Logcat 0-Crash Gate** | Zero `FATAL EXCEPTION` across all 5 Maestro E2E flows and all 13 locale launches |

---

## 2. Bugs & Defects Discovered and Fixed During Audit

### Functional, Code & Localization Fixes
1. **Added 1-Tap Clear Action on Ohm's Law (`CalcScreen.kt`)**: Added `ohms_clear_button` calling `viewModel.updateOhmsInputs("", "", "", "")` so users can immediately clear prefilled fields and enter any 2 new values (e.g., `R=1000`, `P=1` solving `V=31.62 V`, `I=31.62 mA`). Verified via Maestro (`15_calc_ohms_cleared.png`, `16_calc_ohms_solved.png`) and Robolectric (`AppRootUiTest.calc_ohmsLawClearButtonClearsInputsAndSolvesNewPair`).
2. **Localized 100% of Pinout Reference Card Data & Search (`PinoutCatalog.kt`, `LabScreen.kt`)**: Added `packageTypeResMap` and `keyRatingsResMap` across all 13 locales and updated `PinoutsSection` search filtering to match both localized and English technical labels.
3. **Localized AI Circuit Advisor Engine (`LocalizedCircuitAdvisor.kt`, FOSS & Play `PlatformAiAdvisorRepository.kt`)**: Replaced hardcoded English heuristic output in FOSS and Play fallback paths with full 13-locale localized output while preserving pure-Kotlin `CircuitAdvisorEngine` unit tests. Added 13-locale Robolectric verification (`LocalizationTest.localizedCircuitAdvisor_resolvesAllTopicsInEveryLocaleWithoutEnglishFallback`).
4. **Removed Hardcoded Error & Category Badges (`BenchViewModel.kt`, `BenchScreen.kt`)**: Replaced hardcoded `EXPORT_ERROR_MESSAGE` with `R.string.bench_export_error` and localized saved-calculation category badges via `categoryLabelResMap`.
5. **UI Test Tags & Dialog Isolation**: Added missing `testTag` modifiers across TopBar (`top_bar_pro_badge`), LED (`led_preset_*`, `led_save_button`), Voltage Divider (`div_series_*`, `div_save_button`), PCB/Battery (`pcb_current_input`, `battery_save_button`), 555 Timer & Filters (`timer_*`, `filter_*`), AI Advisor (`advisor_topic_*`), BOM (`bom_*`, `calc_delete_button_*`), and Settings/Language dialogs (`default_band_*`, `default_eseries_*`, `lang_option_*`).

### Visual & Layout Defects Caught via Screenshot Inspection and Fixed
1. **Long-Locale Bottom Navigation Truncation (`AppRoot.kt`)**: Initial CI screenshots showed `de` / `es` / `fr` bottom navigation labels truncating cleanly under default M3 sizing. Adjusted `OhmBenchBottomBar` label style to `10.5.sp` with `softWrap = false`; verified zero clipping across all 13 locales in subsequent screenshots.
2. **Arabic RTL Bidirectional Engineering Numerics (`ResistorScreen.kt`, `SmdScreen.kt`, `OhmBenchComponents.kt`, `CalcProSections.kt`)**: Initial `ar_01_home.png` inverted resistance formatting (`kΩ ±5% 10`). Enforced `TextDirection.Ltr` on resistance, tolerance, E-series, divider match, and `MetricPill` numeric readouts while preserving full RTL mirroring (`ar_01_home.png`, `ar_02_settings.png`).
3. **Horizontal Chip & Button Row Clipping (`SettingsScreen.kt`, `CalcScreen.kt`, `LabScreen.kt`, `LabProSections.kt`, `OhmBenchComponents.kt`, `SubscriptionScreen.kt`)**: Replaced fixed horizontal scrollable rows that clipped long German/French/Spanish/Portuguese/Arabic labels with `FlowRow`, eliminating clipped controls across Settings, Calc, Lab, and Subscription cards.
4. **Narrow-Screen `MetricPill` Ellipsis (`OhmBenchComponents.kt`)**: Run `47646329375` `23_calc_pro_pcb.png` truncated IPC-2221 widths (`20.69 mil / 0.5...`). Changed `MetricPill` label/value `maxLines` from `1` to `2`; verified `20.69 mil / 0.525 mm` and `53.82 mil / 1.367 mm` render in full without ellipsis in run `47652645331`.
5. **CI Emulator Stability & Scroll-Target Coverage (`run-maestro-e2e.sh`, `.maestro/pro-preview-and-555-simulator.yaml`)**: Added `dismiss_system_anr()` + `anr_show_background=0` to clear cold-boot `"System UI isn't responding"` modals, and scrolled down/up to off-screen `calc_saved_banner` / `lab_saved_banner` feedback banners in `pro-preview-and-555-simulator.yaml` so all 5/5 flows pass cleanly.

---

## 3. Complete Button & E2E Flow Verification (`43/43` Screenshots)

All 43 screenshots were inspected from `buttons_contact_sheet.png` and individual PNGs in CI artifact `ci-review-artifacts-47652645331`:

### Flow 1 — `launch-and-resistor-bands.yaml` (`73.05s`, PASSED)
- `01_resistor_launch.png`: App cold-launches directly into 4-Band Resistor decoder (`10 kΩ ±5%`) with zero login/paywall gate.
- `02_resistor_tip_dismissed.png`: `dismiss_onboarding_button` removes tip banner and persists state.
- `03_resistor_5band.png`: `band_count_5` switches to 5 bands (`10 kΩ ±1%`) with live band rendering.
- `04_resistor_band_color.png`: `color_swatch_red` updates Band 1 (`20 kΩ ±1%`).
- `05_resistor_6band.png`: `band_count_6` adds temperature coefficient (`100 ppm/°C`).
- `06_resistor_reverse_lookup.png`: Entering `"4.7k"` + `reverse_apply_button` resolves Yellow/Violet/Red (`4.7 kΩ ±5%`).
- `07_resistor_saved.png`: `resistor_save_button` persists entry to Room DB and displays `"Saved 4.7 kΩ to Bench"`.

### Flow 2 — `smd-decoder-and-ohms-law.yaml` (`69.836s`, PASSED)
- `08_smd_default.png`: `nav_smd` renders default `472` (`4.7 kΩ`, `3-Digit`, `±5%`).
- `09_smd_eia96.png`: `smd_sample_01C` decodes `01C` -> `10 kΩ` (`EIA-96 (1%)`).
- `10_smd_r_notation.png`: `smd_sample_4R7` decodes `4R7` -> `4.7 Ω` (`R-Notation`).
- `11_smd_4digit.png`: `smd_sample_1002` decodes `1002` -> `10 kΩ` (`4-Digit`, `±1%`).
- `12_smd_zero_ohm.png`: `smd_sample_000` decodes `000` -> `0 Ω` jumper link.
- `13_smd_saved.png`: Entering `"473"` -> `47 kΩ` and tapping `smd_save_button` persists to Bench (`"Saved SMD 473 to Bench"`).
- `14_calc_ohms_default.png`: `nav_calc` opens Ohm's Law default (`5 V`, `20 mA`, `250 Ω`, `100 mW`, `1/4 W`).
- `15_calc_ohms_cleared.png`: `ohms_clear_button` clears all 4 fields and displays validation prompt.
- `16_calc_ohms_solved.png`: Entering `R=1000`, `P=1` solves `V=31.62 V`... / `I` / `1/2 W` and `ohms_save_button` persists to Bench.
- `17_calc_sp_cap_mode.png`: `calc_tool_series_parallel` + `sp_capacitor_switch` updates to Capacitor mode (`500 pF` series / `2 nF` parallel).
- `18_calc_led_default.png`: `calc_tool_led` opens LED Current-Limiting Resistor (`150 Ω`).
- `19_calc_led_white.png`: `led_preset_white` switches Vf to `3.2 V` (`91 Ω`), and `led_save_button` shows `"Saved LED calculation to Bench"`.

### Flow 3 — `pro-preview-and-555-simulator.yaml` (`92.636s`, PASSED)
- `20_calc_pro_gate.png`: `calc_tool_divider` shows `PRO LOCKED` gate (`Try OhmBench Pro`, `Compare Plans`) in Free tier.
- `21_calc_pro_divider.png`: `pro_gate_unlock_button` unlocks Pro Preview live (`PRO` badge shown in TopBar) and displays E24 matches (`470 kΩ | 910 kΩ`).
- `22_calc_pro_divider_e96.png`: `div_series_e96` switches to E96 (`137 kΩ | 267 kΩ`) and `div_save_button` saves top pair (`"Saved Divider calculation to Bench"`).
- `23_calc_pro_pcb.png`: `calc_tool_pcb_battery` opens IPC-2221 Trace Width (`20.69 mil / 0.525 mm`, `53.82 mil / 1.367 mm`) and `pcb_save_button` persists PCB spec.
- `24_calc_pro_battery.png`: Battery Runtime (`180.9 h` / `7.535 d`) and `battery_save_button` displays `"Saved Battery runtime to Bench"`.
- `25_lab_pinouts.png`: `nav_lab` renders offline Pinout cards (`NE555 / LM555 Timer`, `LM317`, etc.).
- `26_lab_pinouts_filtered.png`: Entering `"ESP32"` in `pinout_search_input` filters cleanly to `ESP32 DevKitC Quick Header`.
- `27_lab_555_astable.png`: `lab_tab_simulator` renders `555 Timer Oscilloscope` Astable waveforms (`1.387 Hz`, `54.81%`).
- `28_lab_555_monostable.png`: `timer_mode_monostable` switches to Monostable (`110 ms`) and `timer_save_button` shows `"Saved 555 Timer result to Bench"`.
- `29_lab_filter_bode.png`: `filter_topo_rc_high_pass` redraws high-pass Bode response (`159.2 Hz`, `1 ms`) and `filter_save_button` shows `"Saved filter Bode result to Bench"`.
- `30_lab_ai_advisor.png`: `lab_tab_ai_advisor` + `advisor_topic_thermal_derating` + `ai_advisor_run_button` produces real offline thermal analysis (`2.344 W Dissipation`, `5 W (Wirewound)`).

### Flow 4 — `settings-auth-and-subscription.yaml` (`101.421s`, PASSED)
- `31_settings_top.png`: `top_bar_settings_button` opens `Settings & Account` (100% Offline FOSS badge, Pro Locked, preferences).
- `32_settings_light_theme.png`: `theme_mode_light` switches immediately to Vellum Light.
- `33_settings_dark_theme.png`: `theme_mode_dark` switches immediately to Solder-Mask Dark.
- `34_settings_language_dialog.png`: `settings_language_card` opens 13-language `LanguagePickerDialog`.
- `35_subscription_free.png`: `settings_open_subscription_button` opens `OhmBench Plans` comparison & plan cards.
- `36_subscription_pro_unlocked.png`: Selecting plan + `subscription_upgrade_button` unlocks `OhmBench Pro Unlocked` preview.
- `37_settings_privacy_dialog.png`: `settings_privacy_button` opens Privacy Policy dialog cleanly.
- `38_settings_developer_expanded.png`: `settings_developer_toggle` expands `Developer & Preview` card showing active `Pro Preview Mode` toggle.

### Flow 5 — `bench-bom-and-clear.yaml` (`43.068s`, PASSED)
- `39_bench_free_saved.png`: Saves `10 kΩ ±5% (4-Band)` on Resistor tab, navigates to `nav_bench`, confirms `[Resistor] 10 kΩ ±5% (4-Band)` listed alongside Pro BOM gate.
- `40_bench_bom_added.png`: Unlocks Pro BOM, inputs `"555 Blinker"`, `"R1"`, `"10 kΩ 1%"`, `"0805"`, `"2"`, taps `bom_add_button`, confirms `"Added R1 (10 kΩ 1%) to BOM"` and auto-incremented RefDes `R2`.
- `41_bench_calc_deleted.png`: `bom_delete_button_0` and `calc_delete_button_0` delete rows cleanly leaving empty BOM & `(0)` saved calculations.
- `42_settings_clear_dialog.png`: `settings_clear_cache_button` opens `Clear Local Bench Data?` confirmation dialog.
- `43_bench_cleared.png`: `confirm_clear_cache_button` clears Room DB and resets onboarding tip visibility.

---

## 4. 13-Language Real Emulator Visual Verification (`26/26` Screenshots)

Inspected `i18n_contact_sheet.png` and individual full-resolution `{locale}_01_home.png` + `{locale}_02_settings.png` captures across all 13 locales:

| Locale | Home (`_01_home.png`) & Settings (`_02_settings.png`) Verdict |
|---|---|
| `en` (English) | Clean reference UI on Home & Settings, zero ANR or overlap. |
| `es` (Español) | Full translation (`Resistencia`, `Cálculo`, `Banco`, `Ajustes y Cuenta`), bottom nav & wrapped theme/band chips render without truncation. |
| `pt-BR` (Português BR) | Full translation (`Bancada`, `Configurações e Conta`), `FlowRow` theme & E-series chips fit cleanly. |
| `fr` (Français) | Full translation (`Résistance`, `Paramètres & Compte`), `Vernis épargne sombre` and `Anneaux` chips wrap cleanly without clipping. |
| `de` (Deutsch) | Full translation (`Widerstand`, `Einstellungen & Konto`), long compound terms (`Lötstopplack Dunkel`, `Standard-Farbringe`) wrap cleanly with zero bottom-nav ellipsis. |
| `it` (Italiano) | Full translation (`Resistore`, `Calcola`, `Impostazioni e Account`), all labels crisp and properly spaced. |
| `ja` (日本語) | Crisp Japanese typography (`オームベンチ`, `設定 & アカウント`, `ソルダーマスク ダーク`), zero mojibake or overflow. |
| `ko` (한국어) | Crisp Hangul typography (`옴벤치`, `설정 & 계정`, `솔더 마스크 다크`), clean alignment and chip wrapping. |
| `zh-CN` (简体中文) | Crisp Simplified Chinese typography (`欧姆工作台`, `设置与账户`, `阻焊深色`), zero clipping or fallback English strings. |
| `hi` (हिन्दी) | Crisp Devanagari script (`ओमबेंच`, `सेटिंग्स और खाता`, `4-बैंड`), clean glyph rendering and chip layout. |
| `id` (Bahasa Indonesia) | Full translation (`Hitung`, `Meja`, `Pengaturan & Akun`), clean layout and zero truncation. |
| `tr` (Türkçe) | Full translation (`Direnç`, `Hesap`, `Tezgah`, `Ayarlar ve Hesap`), Turkish diacritics (`ğ`, `ş`, `ç`, `ı`) render crisply with no nav truncation. |
| `ar` (العربية RTL) | Full RTL layout verified: Arabic header & back chevron mirrored on right, switches placed on leading-RTL left, `FlowRow` chips right-aligned, and engineering metrics (`10 kΩ ±5%`, `E12`/`E24`/`E96`) preserved in LTR BiDi order. |
