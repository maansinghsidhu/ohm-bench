# OhmBench — Direnç ve SMD Laboratuvarı

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Lisans](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![Varyantlar](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![Çevrimdışı](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`), maker'lar, elektrik-elektronik mühendisleri, öğrenciler ve hobi sahipleri için geliştirilmiş çevrimdışı öncelikli bir elektronik çalışma tezgahıdır. İnternet bağlantısı veya izleme olmadan Android'de hassas hesaplamalar ve direnç çözme sunar.

## Özellikler
- **Direnç Renk Kodu Çözücü**: Tolerans ve sıcaklık katsayısı hesaplamalı 4, 5 ve 6 bantlı direnç desteği.
- **SMD Direnç Kodu Çözücü**: EIA-24, EIA-96 ve 3/4 haneli yüzey montajlı direnç kodları.
- **Temel Hesaplayıcılar**: Ohm yasası, gerilim bölücü ve LED akım sınırlama direnci.
- **Pro Gelişmiş Araçlar**: 555 zamanlayıcı, PCB hat genişliği (IPC-2221), RC/RL filtreler, CSV/PDF dışa aktarmalı BOM yöneticisi ve kayıtlı hesaplama arşivi.
- **Yerel Android Özellikleri**: Glance widget'ları, Hızlı Ayarlar kutucuğu ve uygulama kısayolları.

## Gizlilik Garantisi
- **Sıfır Reklam ve İzleyici**: Hem `foss` hem `play` sürümlerinde.
- **FOSS Sürümü**: Ağ izni yoktur; her şey yerel depolamada %100 çevrimdışı çalışır.
- **Gizlilik Politikası**: [PRIVACY_POLICY.tr.md](PRIVACY_POLICY.tr.md).

## Kaynaktan Derleme
Gereksinimler: JDK 17 ve Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
