# OhmBench — Widerstands- & SMD-Werkbank

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Lizenz](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![Plattform](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![Varianten](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![Offline](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) ist eine Offline-Elektronikwerkbank für Maker, Elektroingenieure, Studierende und Bastler. Sie liefert präzise Berechnungen und Widerstands-Dekodierung direkt auf Android ohne Internet oder Tracking.

## Funktionen
- **Farbcode-Decoder**: 4-, 5- und 6-Ring-Widerstände samt Toleranz und Temperaturkoeffizient.
- **SMD-Decoder**: EIA-24-, EIA-96- sowie 3- und 4-stellige SMD-Codes.
- **Basisrechner**: Ohmsches Gesetz, Spannungsteiler und LED-Vorwiderstand.
- **Pro-Werkzeuge**: 555-Timer, PCB-Leiterbahnbreite (IPC-2221), RC-/RL-Filter, BOM-Manager mit CSV-/PDF-Export und Berechnungsarchiv.
- **Native Android-Funktionen**: Glance-Widgets, Schnelleinstellungs-Kachel und App-Verknüpfungen.

## Datenschutzgarantie
- **Keine Werbung & keine Tracker**: In beiden Varianten (`foss` und `play`).
- **FOSS-Variante**: Ohne Internet-Berechtigung; alles läuft 100 % offline auf dem Gerät.
- **Datenschutzerklärung**: [PRIVACY_POLICY.de.md](PRIVACY_POLICY.de.md).

## Aus dem Quellcode bauen
Voraussetzungen: JDK 17 und Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
