# OhmBench — रेजिस्टर और SMD लैब

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![लाइसेंस](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![प्लेटफ़ॉर्म](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![संस्करण](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![ऑफ़लाइन](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) मेकर्स, इलेक्ट्रिकल इंजीनियरों, छात्रों और इलेक्ट्रॉनिक्स प्रेमियों के लिए डिज़ाइन किया गया एक ऑफ़लाइन-फ़र्स्ट इलेक्ट्रॉनिक्स वर्कबेंच है। यह बिना इंटरनेट या ट्रैकिंग के Android पर सटीक गणना और रेजिस्टर डिकोडिंग प्रदान करता है।

## विशेषताएँ
- **रेजिस्टर कलर कोड डिकोडर**: टॉलरेंस और तापमान गुणांक सहित 4-बैंड, 5-बैंड और 6-बैंड रेजिस्टर समर्थन।
- **SMD रेजिस्टर डिकोडर**: EIA-24, EIA-96 और 3/4-अंकीय कोड डिकोडिंग।
- **मुख्य कैलकुलेटर**: ओम का नियम, वोल्टेज डिवाइडर और LED करंट-लिमिटिंग रेजिस्टर।
- **Pro उन्नत टूल**: 555 टाइमर, PCB ट्रेस चौड़ाई (IPC-2221), RC/RL फ़िल्टर, CSV/PDF निर्यात सहित BOM प्रबंधक और सहेजे गए गणना संग्रह।
- **नेटिव Android सुविधाएँ**: Glance विजेट, त्वरित सेटिंग टाइल और ऐप शॉर्टकट।

## गोपनीयता गारंटी
- **शून्य विज्ञापन और ट्रैकर**: `foss` और `play` दोनों संस्करणों में।
- **FOSS संस्करण**: बिना इंटरनेट अनुमति के 100% ऑफ़लाइन स्थानीय संग्रहण में चलता है।
- **गोपनीयता नीति**: [PRIVACY_POLICY.hi.md](PRIVACY_POLICY.hi.md).

## सोर्स से बिल्ड करें
आवश्यकताएँ: JDK 17 और Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
