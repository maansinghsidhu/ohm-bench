# Design Identity — OhmBench (`io.appfactory.ohmbench`)

## 1. Visual Archetype & Brand Mood
- **Archetype**: **Tactile Instrument — Matte Solder-Mask PCB & Oscilloscope Lab**
- **Brand Mood**: Precision benchtop electronics lab instrument (Fluke multimeter + Tektronix phosphor trace + ENIG gold-plated emerald solder mask). Crisp hairline PCB silkscreen dividers, high-contrast tabular engineering numerals (`Ω`, `kΩ`, `MΩ`, `µF`, `nF`, `Hz`, `mW`, `mil`), zero clutter, zero glossy SaaS gradients.
- **Anti-Slop Guarantee**: Distinct from every other app in the factory — emerald solder-mask darkroom (`#0C1A16`) paired with schematic vellum light mode (`#F4F6F4`), ENIG gold-pad primary accents (`#D97706` / `#F59E0B`), and oscilloscope phosphor trace-green (`#15803D` / `#22C55E`) for live readings and waveforms.

## 2. Color System (`ui/theme/Color.kt`)
### Dark Mode (Signature Solder-Mask Lab — Default Dark)
- `background` / `surface`: `#0C1A16` (Matte Emerald Solder-Mask)
- `surfaceContainerLowest`: `#07110E` (Deep Oscilloscope Graticule)
- `surfaceContainerLow`: `#11231E` (PCB Substrate)
- `surfaceContainer`: `#162C26` (Component Card)
- `surfaceContainerHigh`: `#1D3730` (Elevated Control Deck)
- `surfaceContainerHighest`: `#25433B` (Active Rail / Chip)
- `primary`: `#F59E0B` (ENIG Gold Pad) — `onPrimary`: `#241400`
- `primaryContainer`: `#452900` — `onPrimaryContainer`: `#FDE68A`
- `secondary`: `#22C55E` (Oscilloscope Phosphor Green) — `onSecondary`: `#032610`
- `secondaryContainer`: `#0F3D22` — `onSecondaryContainer`: `#BBF7D0`
- `tertiary`: `#38BDF8` (Logic Probe Cyan) — `onTertiary`: `#002536`
- `error`: `#F87171` (Thermal Overload Red) — `onError`: `#3B0707`
- `onSurface`: `#E6F1EC` (White Silkscreen Ink)
- `onSurfaceVariant`: `#9AB5AA` (Muted Legend Silkscreen)
- `outline`: `#3A5A50` — `outlineVariant`: `#243D35`

### Light Mode (Schematic Vellum Blueprint)
- `background` / `surface`: `#F4F6F4` (Schematic Vellum)
- `surfaceContainerLowest`: `#FFFFFF` (Clean Spec Sheet)
- `surfaceContainerLow`: `#ECF1EE` (Drafting Table)
- `surfaceContainer`: `#E3EAE6` (Component Card)
- `surfaceContainerHigh`: `#D8E2DC` (Control Well)
- `surfaceContainerHighest`: `#CDD9D2` (Pressed Keycap)
- `primary`: `#B45309` (Deep ENIG Amber-Gold, >= 4.5:1 on light) — `onPrimary`: `#FFFFFF`
- `primaryContainer`: `#FEF3C7` — `onPrimaryContainer`: `#451A03`
- `secondary`: `#15803D` (Lab Trace Emerald, >= 4.5:1 on light) — `onSecondary`: `#FFFFFF`
- `secondaryContainer`: `#DCFCE7` — `onSecondaryContainer`: `#052E16`
- `tertiary`: `#0369A1` (Blueprint Probe Blue) — `onTertiary`: `#FFFFFF`
- `error`: `#B91C1C` (Overload Crimson) — `onError`: `#FFFFFF`
- `onSurface`: `#0F1F1A` (Technical Pen Ink)
- `onSurfaceVariant`: `#3D544C` (Dimension Callout Ink)
- `outline`: `#6E857C` — `outlineVariant`: `#C3D1CB`

### Material You Strategy
- Optional `Dynamic Color` toggle in Settings (default `false` so the signature PCB Solder-Mask & ENIG Gold identity leads every first impression and screenshot).

## 3. Typography (`ui/theme/Type.kt`)
All fonts are bundled locally in `app/src/main/res/font/` under SIL OFL (zero network font downloads):
- **Display & Headings**: `Space Grotesk` (`space_grotesk_regular.ttf`, `space_grotesk_medium.ttf`, `space_grotesk_bold.ttf`) — technical geometric authority.
- **Engineering Numerals & Code**: `IBM Plex Mono` (`plex_mono_regular.ttf`, `plex_mono_medium.ttf`) with `fontFeatureSettings = "tnum"` for resistance readouts, SMD codes, Ohm's law values, frequencies, tolerances, and pin numbers.
- **Body & Labels**: `IBM Plex Sans` (`ibm_plex_sans_regular.ttf`, `ibm_plex_sans_medium.ttf`, `ibm_plex_sans_semibold.ttf`, `ibm_plex_sans_bold.ttf`) — ultra-legible technical datasheet body text.

## 4. Signature Interactive Canvas Controls & Tactile Motion
1. **Interactive Tappable Axial Resistor Body (`ResistorCanvas`)**:
   - Realistic ceramic beige (4-band carbon film) or precision metal-film blue (5/6-band) axial resistor drawn in Compose `Canvas` with metallic tinned-copper leads, subtle cylindrical highlight/shadow, and **directly tappable color bands** with ENIG gold active-band selection halo + `HapticFeedbackType.TextHandleMove` feedback.
   - Smooth `AnimatedContent` numeric roll when resistance value changes.
2. **Interactive SMD Chip Renderer (`SmdChipCanvas`)**:
   - Matte black ceramic chip resistor with brushed silver solder terminations, crisp silkscreen code markings (`472`, `4R7`, `01C`), and live decoded E-series badge.
3. **Oscilloscope 555 Timer & RC/RLC Bode-Plot Canvas (`OscilloscopeCanvas`, Pro)**:
   - Darkroom CRT graticule grid (`#07110E`) with glowing phosphor-green (`#22C55E`) square-wave output + cyan capacitor charge/discharge curve (`1/3 Vcc` to `2/3 Vcc` thresholds) for 555 astable/monostable mode, and dB-vs-log-frequency magnitude response curve with `-3 dB` cutoff crosshair for RC/RL/LC filter mode.

## 5. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget** (`OhmBenchWidget`): "Quick Resistor & Ohm's Law Reference" displaying the latest decoded resistor value + bands, quick E24 reference, and deep-link buttons to Resistor Bands and SMD Decoder.
2. **Quick Settings Tile** (`ResistorDecoderTileService`): One-tap "Resistor Decoder" tile in Android's Quick Settings shade that launches OhmBench directly to the Resistor Decoder tab.
3. **Static App Shortcuts** (`res/xml/shortcuts.xml`): Long-press launcher shortcuts for **Resistor Bands**, **SMD Decoder**, and **LED Resistor** (`ACTION_VIEW` deep-link extras handled in `MainActivity`).

## 6. Navigation, Accessibility & Resilience
- **5-Tab Bottom Navigation Bar** (adaptive `NavigationRail` on expanded screens):
  1. `Resistor` (4/5/6-band Axial Decoder + Reverse Value Lookup + E12/E24/E96 Nearest Finder)
  2. `SMD` (3-digit / 4-digit / R-notation / 96-entry EIA-96 Chip Decoder)
  3. `Calc` (Ohm's Law & Power, Series/Parallel R-C, LED Current-Limiting, + Pro Voltage Divider Pair Optimizer & PCB Trace/Battery Estimator)
  4. `Lab` (Pinout Quick-Reference Cards + Pro 555 Timer / Filter Oscilloscope Simulator + Pro AI Circuit Advisor)
  5. `Bench` (Saved Calculations & Pro BOM Notebook with CSV/PDF Export + Settings, Theme, Dynamic Color, and `Free <-> Pro Preview` Switcher)
- **Zero Friction Launch**: Opens directly into the live 4-band Axial Resistor Decoder (`10 kΩ ±5%`) with a compact dismissible first-run bench tip banner (no blocking carousel, no login wall).
- **Resilience**: `enableEdgeToEdge()`, proper `WindowInsets`, `48.dp` minimum touch targets, `4.5:1` contrast in both themes, `maxLines` + `TextOverflow.Ellipsis` + scrollable layouts for 150% font scaling and landscape rotation, and stable `Modifier.testTag(...)` on all primary controls and navigation items.
