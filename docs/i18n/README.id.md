# OhmBench — Laboratorium Resistor & SMD

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Lisensi](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![Varian](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![Offline](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) adalah meja kerja elektronika offline-first yang dirancang untuk maker, insinyur elektro, mahasiswa, dan penghobi. Aplikasi ini menyediakan perhitungan presisi dan dekode resistor di Android tanpa internet atau pelacakan.

## Fitur
- **Dekoder Kode Warna Resistor**: Mendukung resistor 4, 5, dan 6 pita beserta toleransi dan koefisien suhu.
- **Dekoder Kode Resistor SMD**: EIA-24, EIA-96, dan kode 3/4 digit.
- **Kalkulator Inti**: Hukum Ohm, pembagi tegangan, dan resistor pembatas arus LED.
- **Alat Pro Lanjutan**: Timer 555, lebar jalur PCB (IPC-2221), filter RC/RL, pengelola BOM dengan ekspor CSV/PDF, dan arsip perhitungan tersimpan.
- **Fitur Native Android**: Widget Glance, Tile Pengaturan Cepat, dan pintasan aplikasi.

## Jaminan Privasi
- **Nol Iklan & Pelacak**: Berlaku pada varian `foss` dan `play`.
- **Varian FOSS**: Tanpa izin jaringan; seluruhnya berjalan 100% offline di penyimpanan lokal.
- **Kebijakan Privasi**: [PRIVACY_POLICY.id.md](PRIVACY_POLICY.id.md).

## Kompilasi dari Kode Sumber
Persyaratan: JDK 17 dan Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
