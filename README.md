# OhmBench — Resistor & SMD Lab

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![Flavor](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![Offline](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) is an offline-first, high-craft electronics workbench designed for makers, electrical engineers, students, and DIY enthusiasts. It provides precision calculations, resistor decoding, and workbench tools right on your Android device without requiring internet connectivity or tracking.

---

## Features

### Free Tools
- **Resistor Color Code Decoder**: Support for 4-band, 5-band, and 6-band resistors with tolerance and temperature coefficient calculations.
- **SMD Resistor Code Decoder**: EIA-24, EIA-96, and 3-digit/4-digit surface mount device resistor decoding.
- **Ohm's Law Calculator**: Instantly compute Voltage, Current, Resistance, and Power ($V = I \times R$, $P = V \times I$).
- **Voltage Divider Calculator**: Calculate output voltage and resistor ratios.
- **LED Resistor Calculator**: Determine exact current-limiting resistor values for LEDs given source and forward voltages.

### Pro Features (Unlockable via Free/Pro Preview Switcher)
- **Advanced 555 Timer Calculator**: Astable and monostable circuit design with component frequency/duty-cycle optimization.
- **PCB Trace Width Calculator**: IPC-2221 compliant trace width calculator for internal and external layers.
- **Bill of Materials (BOM) Manager**: Organize components, reference designators, and quantities with CSV/PDF export.
- **Saved Calculations Archive**: Keep a persistent history of frequent workbench computations.

---

## Privacy Guarantee

OhmBench is built with a strict offline-first privacy policy.

| Feature | FOSS Flavor | Play Flavor |
|---|---|---|
| **Ads** | Zero Ads | Zero Ads |
| **Trackers / Analytics** | None | None |
| **Internet Permission** | Removed via Manifest | Optional Sync |
| **Authentication & Backup** | Local Only | Optional Google / Email Sign-In & Cloud Backup |
| **Local Database** | Standard Local Room DB | Standard Local Room DB |

---

## Build from Source

Requirements:
- JDK 17
- Android SDK (compileSdk 35, targetSdk 35, minSdk 26)

To build the FOSS debug APK:
```bash
./gradlew assembleFossDebug
```
