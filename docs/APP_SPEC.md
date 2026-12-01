# OhmBench (`io.appfactory.ohmbench`) — Product & Engineering Spec

- **Slug**: `ohm-bench`
- **Cluster**: Electronics Engineering & Maker Workbench
- **Tagline**: Ad-free offline resistor & SMD decoder, Ohm's law, voltage divider, 555 timer & PCB trace workbench.
- **Primary ASO Keyword**: `resistor color code calculator offline no ads`
- **Secondary ASO Keywords**: `electronics calculator electrodoc alternative`, `smd resistor decoder eia 96 offline`, `ohms law voltage divider led calculator`, `555 timer pcb trace width calculator`

## Design Archetype & Visual Identity
Matte Solder-Mask PCB & Oscilloscope Lab — solder-mask emerald-slate (#0C1A16) / schematic vellum (#F4F6F4) surfaces, ENIG gold-pad (#D97706) & oscilloscope trace-green (#22C55E), Space Grotesk headings + IBM Plex Mono engineering notation (Ω/kΩ/MΩ/µF/nF), and an interactive Canvas Tappable Axial Resistor Body & SMD Chip Renderer.

## Native Android Superpower
Glance Widget ('Quick Resistor & Ohm's Law Reference') + Quick Settings Tile ('Resistor Decoder') + App Shortcuts ('Resistor Bands', 'SMD Decoder', 'LED Resistor').

## Core Hardware / Algorithmic Engine
Pure-Kotlin Electronics Engine: 4/5/6-band resistor forward & reverse E12/E24/E96 standard-value matcher, SMD 3-digit/4-digit/EIA-96 decoder, Ohm's Law & Power solver, Voltage Divider E-series pair optimizer, LED series resistor & power-rating solver, RC/RL/LC cutoff frequency & 555 astable/monostable solver, IPC-2221 PCB trace width solver, Room DB (exportSchema = true) for saved bench calculations.

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- Interactive 4, 5, and 6-band Axial Resistor Color Code Decoder & Reverse Value-to-Color Lookup (zero ads)
- SMD Resistor Decoder supporting 3-digit, 4-digit, R-notation, and full 96-entry EIA-96 lookup table
- Ohm's Law, Power Dissipation, Series/Parallel Resistor-Capacitor, and LED Current-Limiting Calculators
- Standard E12 / E24 / E96 nearest-component value finder with tolerance range display
- Offline Component Pinout Quick-Reference cards (555, LM317, 78xx, MOSFET, ESP32/Arduino headers)

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- Voltage Divider Optimal E-Series Pair Finder (finds exact 2-resistor combinations within target % error)
- Interactive 555 Timer Astable/Monostable & RC/RLC Filter Bode-Plot Waveform Canvas Simulator
- IPC-2221 PCB Trace Width, Via Current & Battery-Life Runtime Estimator
- Project Bill-of-Materials (BOM) Bench Notebook with CSV & Printable Schematic Spec PDF Export
- AI Circuit & Component Advisor (Gemini via Firebase AI Logic in src/play/, offline rule engine in src/foss/): recommends E-series resistor substitutions, thermal power derating, and 555/RC filter tuning.

## PRO Tier AI Feature (Firebase AI Logic / Gemini in `src/play/`, Offline Heuristic in `src/foss/`)
AI Circuit & Component Advisor (Gemini via Firebase AI Logic in src/play/, offline rule engine in src/foss/): recommends E-series resistor substitutions, thermal power derating, and 555/RC filter tuning.

## Required Maestro E2E Flows
- `.maestro/launch-and-resistor-bands.yaml`
- `.maestro/smd-decoder-and-ohms-law.yaml`
- `.maestro/pro-preview-and-555-simulator.yaml`
