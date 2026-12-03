# OhmBench — Laboratorio Resistori e SMD

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Licenza](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![Piattaforma](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![Varianti](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![Offline](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) è un banco di lavoro elettronico offline progettato per maker, ingegneri elettronici, studenti e hobbisti. Offre calcoli precisi e decodifica resistori su Android senza connessione internet né tracciamento.

## Funzionalità
- **Decoder codici colore**: Resistori a 4, 5 e 6 bande con tolleranza e coefficiente di temperatura.
- **Decoder SMD**: Codici EIA-24, EIA-96 e a 3 o 4 cifre.
- **Calcolatori essenziali**: Legge di Ohm, partitore di tensione e resistore limitatore per LED.
- **Strumenti Pro avanzati**: Timer 555, larghezza tracce PCB (IPC-2221), filtri RC/RL, gestore BOM con export CSV/PDF e archivio calcoli salvati.
- **Funzionalità native Android**: Widget Glance, riquadro Impostazioni Rapide e scorciatoie app.

## Garanzia di privacy
- **Zero pubblicità e tracciatori**: In entrambe le varianti (`foss` e `play`).
- **Variante FOSS**: Senza permesso di rete; tutto funziona al 100% offline in locale.
- **Informativa sulla privacy**: [PRIVACY_POLICY.it.md](PRIVACY_POLICY.it.md).

## Compilazione dal sorgente
Requisiti: JDK 17 e Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
