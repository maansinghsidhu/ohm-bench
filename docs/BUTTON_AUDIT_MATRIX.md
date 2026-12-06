# OhmBench — Complete Button, Feature & Screen Audit Matrix

- **Package**: `io.appfactory.ohmbench` (FOSS) / `com.ohmbench` (Play)
- **Screens**: 8 (`Resistor`, `SMD`, `Calc`, `Lab`, `Bench`, `Settings`, `Subscription`, `Auth`) + 4 Dialogs (`LanguagePickerDialog`, `ClearBenchDataDialog`, `LogoutConfirmDialog`, `DeleteAccountHostDialog`, `LegalDocumentDialog`) + 3 Native Superpowers (`OhmBenchWidget`, `ResistorDecoderTileService`, `shortcuts.xml`)
- **Audit Scope**: Every interactive button, chip, toggle, canvas tap target, input, and navigation item verified against real source implementation.

---

## 1. Global Navigation & Top Bar (`AppRoot.kt`)

| Control / `testTag` | Screen | Expected Real Function | Code Status & Notes |
|---|---|---|---|
| `top_bar_pro_badge` | TopAppBar (when Pro) | Opens `SubscriptionScreen` overlay | ✅ Fixed (added `testTag("top_bar_pro_badge")`) |
| `top_bar_settings_button` | TopAppBar | Opens `SettingsScreen` overlay | ✅ Real & Verified |
| `nav_resistor` | Bottom NavigationBar | Navigates to Axial Resistor Decoder | ✅ Real & Verified |
| `nav_smd` | Bottom NavigationBar | Navigates to SMD & EIA-96 Chip Decoder | ✅ Real & Verified |
| `nav_calc` | Bottom NavigationBar | Navigates to Calculators (Ohm's Law, S/P, LED, Divider, PCB/Battery) | ✅ Real & Verified |
| `nav_lab` | Bottom NavigationBar | Navigates to Pinouts, 555/Filter Sim & AI Advisor | ✅ Real & Verified |
| `nav_bench` | Bottom NavigationBar | Navigates to Saved Bench & BOM Notebook | ✅ Real & Verified |

---

## 2. Resistor Screen (`ResistorScreen.kt` & `ResistorViewModel.kt`)

| Control / `testTag` | Expected Real Function | Code Status & Notes |
|---|---|---|
| `dismiss_onboarding_button` | Dismisses onboarding tip banner & persists `onboardingDismissed=true` in DataStore | ✅ Real & Verified |
| `band_count_4` | Switches to 4-band resistor mode & updates defaults + E-series | ✅ Real & Verified |
| `band_count_5` | Switches to 5-band precision resistor mode | ✅ Real & Verified |
| `band_count_6` | Switches to 6-band resistor mode with Temp Coeff (ppm/°C) | ✅ Real & Verified |
| `resistor_save_button` | Saves decoded resistor entry to Room DB (`BenchRepository`) & shows `resistor_saved_banner` | ✅ Real & Verified |
| `resistor_body_canvas` | Detects tap X coordinate on axial resistor body and selects nearest band slot with haptic detent | ✅ Real & Verified |
| `band_slot_0` .. `band_slot_5` | Selects active band slot `0..N-1` and filters valid colors in palette | ✅ Real & Verified |
| `color_swatch_<color>` | Assigns color to active band, recomputes ohms/tolerance/range/E12/E24/E96, updates Glance widget prefs | ✅ Real & Verified |
| `reverse_ohms_input` + `reverse_apply_button` | Parses resistance (e.g. `4.7k`, `220`, `1M`), computes color bands, or shows `resistor_reverse_error` on invalid/out-of-range input | ✅ Real & Verified |

---

## 3. SMD Decoder Screen (`SmdScreen.kt` & `SmdViewModel.kt`)

| Control / `testTag` | Expected Real Function | Code Status & Notes |
|---|---|---|
| `smd_code_input` | Live-decodes 3-digit, 4-digit, R-notation, EIA-96 (96-entry table), or 0 Ω jumper; shows `smd_invalid_hint` if invalid | ✅ Real & Verified |
| `smd_save_button` | Saves decoded SMD value to Room DB (`BenchRepository`) & shows `smd_saved_banner` | ✅ Real & Verified |
| `smd_sample_472`, `smd_sample_103`, `smd_sample_4R7`, `smd_sample_01C`, `smd_sample_1002`, `smd_sample_68B`, `smd_sample_000` | Applies sample code to input & chip canvas and updates decoded resistance + explanation | ✅ Real & Verified |

---

## 4. Calculators Screen (`CalcScreen.kt`, `CalcProSections.kt` & `CalcViewModel.kt`)

| Control / `testTag` | Sub-tool | Expected Real Function | Code Status & Notes |
|---|---|---|---|
| `calc_tool_ohms_law` | Selector | Switches to Ohm's Law & Power Solver | ✅ Real & Verified |
| `calc_tool_series_parallel` | Selector | Switches to Series/Parallel Resistor-Capacitor calculator | ✅ Real & Verified |
| `calc_tool_led` | Selector | Switches to LED Current-Limiting Resistor solver | ✅ Real & Verified |
| `calc_tool_divider` | Selector | Switches to Pro Voltage Divider Optimizer (or Pro Gate) | ✅ Real & Verified |
| `calc_tool_pcb_battery` | Selector | Switches to Pro IPC-2221 PCB Trace & Battery Runtime (or Pro Gate) | ✅ Real & Verified |
| `ohms_voltage_input`, `ohms_current_input`, `ohms_resistance_input`, `ohms_power_input` | Ohm's Law | Solves V, I, R, P and 2× wattage rating from any 2 positive inputs | ✅ Real & Verified |
| `ohms_clear_button` | Ohm's Law | Clears all 4 Ohm's Law inputs so user can solve any new pair (e.g. R+P or V+R) | ✅ Added & Fixed (was missing 1-tap clear) |
| `ohms_save_button` | Ohm's Law | Saves Ohm's Law result to Bench Room DB | ✅ Real & Verified |
| `sp_capacitor_switch` | Series/Parallel | Toggles between Resistor (Ω) and Capacitor (µF) dualistic formulas | ✅ Real & Verified |
| `sp_values_input` | Series/Parallel | Parses comma/space-separated values and updates series/parallel equivalents | ✅ Real & Verified |
| `sp_save_button` | Series/Parallel | Saves Series/Parallel result to Bench Room DB | ✅ Real & Verified |
| `led_preset_red`, `led_preset_green`, `led_preset_white` | LED Resistor | Sets LED Vf (`2.0`, `2.2`, `3.2`) and recalculates nearest E24 & exact R | ✅ Fixed (`testTag`s added) |
| `led_supply_input`, `led_forward_input`, `led_current_input`, `led_count_input` | LED Resistor | Updates LED parameters and warns on under-voltage or low headroom | ✅ Fixed (`testTag`s added) |
| `led_save_button` | LED Resistor | Saves LED resistor spec to Bench Room DB | ✅ Fixed (`testTag` added) |
| `pro_gate_unlock_button` | Pro Gate | Unlocks Pro Preview tier via `EntitlementRepository` (`FlowRow` prevents clipping) | ✅ Fixed (`FlowRow` layout) |
| `pro_gate_view_plans_button` | Pro Gate | Opens `SubscriptionScreen` | ✅ Real & Verified |
| `div_vin_input`, `div_vout_input` | Voltage Divider (Pro) | Updates Vin/Target Vout and ranks top E-series resistor pairs | ✅ Fixed (`testTag`s added) |
| `div_series_e12`, `div_series_e24`, `div_series_e96` | Voltage Divider (Pro) | Switches E-series table and recomputes resistor pairs | ✅ Fixed (`testTag`s added) |
| `div_save_button` | Voltage Divider (Pro) | Saves top divider pair to Bench Room DB | ✅ Fixed (`testTag` added) |
| `pcb_current_input`, `pcb_rise_input`, `pcb_copper_input` | PCB Trace (Pro) | Computes IPC-2221 external/internal width (mil/mm) & 0.3 mm via capacity | ✅ Fixed (`testTag`s added) |
| `pcb_save_button` | PCB Trace (Pro) | Saves PCB trace spec to Bench Room DB | ✅ Real & Verified |
| `batt_cap_input`, `batt_active_input`, `batt_sleep_input`, `batt_duty_input` | Battery Runtime (Pro) | Computes 85% derated runtime in hours and days | ✅ Fixed (`testTag`s added) |
| `battery_save_button` | Battery Runtime (Pro) | Saves Battery runtime spec to Bench Room DB | ✅ Real & Verified |

---

## 5. Lab Screen (`LabScreen.kt`, `LabProSections.kt`, `LabViewModel.kt`, `LocalizedCircuitAdvisor.kt`)

| Control / `testTag` | Sub-tab | Expected Real Function | Code Status & Notes |
|---|---|---|---|
| `lab_tab_pinouts` | Selector | Opens Offline Component Pinout Reference | ✅ Real & Verified |
| `lab_tab_simulator` | Selector | Opens 555 Timer & Filter Bode Simulator (or Pro Gate) | ✅ Real & Verified |
| `lab_tab_ai_advisor` | Selector | Opens AI Circuit & Component Advisor (or Pro Gate) | ✅ Real & Verified |
| `pinout_search_input` | Pinouts | Filters 6 pinout cards across both localized & English title/package/summary/ratings/pins | ✅ Fixed (localized `packageType`, `keyRatings`, & localized search) |
| `timer_mode_astable`, `timer_mode_monostable` | Simulator (Pro) | Switches 555 oscilloscope between Astable and Monostable pulse simulation | ✅ Real & Verified |
| `timer_r1_input`, `timer_r2_input`, `timer_cap_input` | Simulator (Pro) | Recomputes 555 freq, duty, T-High, T-Low & live oscilloscope canvas | ✅ Fixed (`testTag`s added) |
| `timer_save_button` | Simulator (Pro) | Saves 555 timing result to Bench Room DB | ✅ Fixed (`testTag` added) |
| `filter_topo_rc_low_pass`, `filter_topo_rc_high_pass`, `filter_topo_rl_low_pass`, `filter_topo_lc_resonant` | Simulator (Pro) | Switches filter topology & redraws Bode magnitude plot + cutoff/tau | ✅ Fixed (`testTag`s added) |
| `filter_r_input`, `filter_cap_input`, `filter_ind_input` | Simulator (Pro) | Updates filter cutoff frequency, tau, and Bode plot | ✅ Fixed (`testTag`s added) |
| `filter_save_button` | Simulator (Pro) | Saves filter spec to Bench Room DB | ✅ Real & Verified |
| `advisor_topic_resistor_substitution`, `advisor_topic_thermal_derating`, `advisor_topic_timer_and_filter`, `advisor_topic_pcb_and_power` | AI Advisor (Pro) | Selects engineering analysis topic | ✅ Fixed (`testTag`s added) |
| `advisor_target_input`, `advisor_notes_input` | AI Advisor (Pro) | Sets target resistance/frequency and circuit notes | ✅ Fixed (`testTag`s added) |
| `ai_advisor_run_button` | AI Advisor (Pro) | Runs Gemini (Play when provisioned) or Localized Offline Heuristic Advisor across all 13 locales | ✅ Fixed (localized FOSS/fallback advisor across all 13 locales) |

---

## 6. Bench Screen (`BenchScreen.kt`, `BenchSettingsSection.kt` & `BenchViewModel.kt`)

| Control / `testTag` | Expected Real Function | Code Status & Notes |
|---|---|---|
| `bench_open_settings_button` | Opens `SettingsScreen` overlay | ✅ Real & Verified |
| `bench_open_subscription_button` | Opens `SubscriptionScreen` overlay | ✅ Real & Verified |
| `bom_project_input`, `bom_refdes_input`, `bom_value_input`, `bom_pkg_input`, `bom_qty_input` | Edits BOM line draft (persisted in `SavedStateHandle`) | ✅ Fixed (`testTag`s added) |
| `bom_add_button` | Inserts BOM item into Room DB, increments RefDes (`R1`->`R2`), shows `bom_export_message` | ✅ Real & Verified |
| `bom_export_csv_button` | Writes formula-safe CSV to `cache/exports/` and launches Android share sheet | ✅ Real & Verified |
| `bom_export_pdf_button` | Renders A4 schematic spec + BOM PDF via `PdfDocument` and launches share sheet | ✅ Real & Verified |
| `bom_delete_button_<idx>` | Deletes BOM item from Room DB | ✅ Fixed (`testTag`s added) |
| `calc_delete_button_<idx>` | Deletes saved calculation from Room DB (with localized category badges) | ✅ Fixed (`testTag`s & localized category display) |

---

## 7. Settings, Subscription & Auth Screens (`SettingsScreen.kt`, `SettingsDialogs.kt`, `SubscriptionScreen.kt`, `AuthScreen.kt`)

| Control / `testTag` | Screen | Expected Real Function | Code Status & Notes |
|---|---|---|---|
| `settings_back_button` | Settings | Returns from Settings overlay | ✅ Real & Verified |
| `settings_sign_in_button` | Settings (Play) | Opens `AuthScreen` | ✅ Real & Verified |
| `settings_sync_now_button`, `settings_logout_button`, `settings_delete_account_button` | Settings (Play signed-in) | Cloud sync, Logout confirmation dialog, 2-step Delete Account flow | ✅ Real & Verified |
| `settings_open_subscription_button` | Settings | Opens `SubscriptionScreen` | ✅ Real & Verified |
| `theme_mode_system`, `theme_mode_dark`, `theme_mode_light` | Settings | Persists theme mode in DataStore and updates `OhmBenchTheme` live | ✅ Real & Verified |
| `dynamic_color_switch` | Settings | Persists Material You dynamic color preference | ✅ Real & Verified |
| `settings_haptics_switch` | Settings | Persists tactile haptic detent preference | ✅ Real & Verified |
| `default_band_4`, `default_band_5`, `default_band_6` | Settings | Persists default band count & syncs Resistor screen | ✅ Fixed (`testTag`s added) |
| `default_eseries_e12`, `default_eseries_e24`, `default_eseries_e96` | Settings | Persists default E-series & syncs Voltage Divider | ✅ Fixed (`testTag`s added) |
| `settings_language_card` | Settings | Opens `LanguagePickerDialog` (`lang_option_<tag>`, `language_dialog_cancel_button`) | ✅ Fixed (`testTag`s added) |
| `settings_export_backup_button` | Settings | Exports JSON backup via `BackupCodec` + `ShareHelper` | ✅ Fixed (localized `bench_export_error`) |
| `settings_clear_cache_button` | Settings | Opens `ClearBenchDataDialog` (`confirm_clear_cache_button`, `cancel_clear_cache_button`) | ✅ Fixed (unique cancel `testTag`s) |
| `settings_privacy_button`, `settings_terms_button`, `settings_licenses_button` | Settings | Opens `LegalDocumentDialog` (`legal_dialog_title`, `legal_dialog_close_button`) | ✅ Real & Verified |
| `settings_rate_button`, `settings_share_button`, `settings_feedback_button` | Settings | Opens GitHub/Play URL, Sharesheet, or Feedback `mailto:` intent | ✅ Real & Verified |
| `settings_developer_toggle` -> `pro_preview_switch` | Settings | Expands Developer card & toggles `Free <-> Pro` tier in `EntitlementRepository` | ✅ Real & Verified |
| `subscription_back_button` | Subscription | Returns from Subscription overlay | ✅ Real & Verified |
| `plan_card_monthly`, `plan_card_yearly`, `plan_card_lifetime` | Subscription | Selects plan option | ✅ Fixed (`maxLines=2` preventing clipping) |
| `subscription_upgrade_button`, `subscription_restore_button`, `subscription_manage_button` | Subscription | Activates Pro preview / refreshes entitlements / opens Play subscriptions | ✅ Real & Verified |
| `subscription_terms_button`, `subscription_privacy_button` | Subscription | Opens Terms / Privacy `LegalDocumentDialog` (`FlowRow` wrapping) | ✅ Fixed (`FlowRow` wrapping) |
| `auth_back_button`, `auth_continue_offline_button` | Auth | Returns from Auth overlay | ✅ Real & Verified |
| `auth_google_button`, `auth_mode_signin`, `auth_mode_signup`, `auth_submit_button`, `auth_forgot_password_button`, `auth_password_visibility_toggle` | Auth (Play) | Google Credential Manager / Email auth / Password reset dialog | ✅ Real & Verified |

---

## 8. Native Android Superpowers

| Component | Expected Real Function | Code Status & Notes |
|---|---|---|
| `OhmBenchWidget` + `OhmBenchWidgetReceiver` | Glance home widget displaying `lastDecodedResistor`, `lastDecodedBands`, Ohm's law summary, and deep links to Resistor & SMD tabs | ✅ Real & Verified |
| `ResistorDecoderTileService` | Quick Settings tile launching `MainActivity` with `ROUTE_RESISTOR` | ✅ Real & Verified |
| `shortcuts.xml` (`resistor_bands`, `smd_decoder`, `led_resistor`) | Static launcher shortcuts deep-linking to Resistor, SMD, and LED Calculator | ✅ Real & Verified |
