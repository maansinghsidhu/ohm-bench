# OhmBench — Laboratoire Résistances & SMD

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Licence](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![Plateforme](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![Variantes](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![Hors ligne](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) est un établi électronique hors ligne conçu pour les makers, ingénieurs en électronique, étudiants et passionnés. Il fournit des calculs précis et le décodage de résistances sur Android sans connexion internet ni suivi.

## Fonctionnalités
- **Décodeur de codes couleur** : Résistances à 4, 5 et 6 anneaux avec tolérance et coefficient de température.
- **Décodeur SMD** : Codes EIA-24, EIA-96 et à 3 ou 4 chiffres.
- **Calculateurs essentiels** : Loi d'Ohm, pont diviseur de tension et résistance de limitation LED.
- **Outils avancés Pro** : Minuteur 555, largeur de piste PCB (IPC-2221), filtres RC/RL, gestionnaire de nomenclature (BOM) avec export CSV/PDF et archive des calculs.
- **Intégration Android native** : Widgets Glance, tuile des Paramètres rapides et raccourcis d'application.

## Garantie de confidentialité
- **Zéro publicité et zéro traceur** : Dans les deux variantes (`foss` et `play`).
- **Variante FOSS** : Sans permission réseau ; tout fonctionne 100 % hors ligne en local.
- **Politique de confidentialité** : [PRIVACY_POLICY.fr.md](PRIVACY_POLICY.fr.md).

## Compiler depuis les sources
Prérequis : JDK 17 et Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
