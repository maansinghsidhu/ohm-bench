# OhmBench — مختبر المقاومات وSMD

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![الترخيص](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![المنصة](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![الإصدارات](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![دون اتصال](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) هو مختبر إلكترونيات يعمل دون اتصال أولاً، صُمم للمبتكرين ومهندسي الكهرباء والطلاب والهواة. يوفر حسابات دقيقة وفك شفرة المقاومات على Android دون إنترنت أو تتبع.

## الميزات
- **مفكك ألوان المقاومات**: دعم المقاومات ذات 4 و5 و6 نطاقات مع التسامح ومعامل الحرارة.
- **مفكك مقاومات SMD**: رموز EIA-24 وEIA-96 والرموز ذات 3 و4 أرقام.
- **الحاسبات الأساسية**: قانون أوم، مقسم الجهد، ومقاومة تحديد تيار LED.
- **أدوات Pro المتقدمة**: مؤقت 555، عرض مسار PCB (IPC-2221)، مرشحات RC/RL، مدير BOM مع تصدير CSV/PDF وأرشيف الحسابات المحفوظة.
- **ميزات Android الأصلية**: أدوات Glance، مربع الإعدادات السريعة، واختصارات التطبيق.

## ضمان الخصوصية
- **بلا إعلانات ولا متتبعات**: في كلتا النسختين (`foss` و`play`).
- **نسخة FOSS**: دون إذن شبكة؛ كل شيء يعمل 100% دون اتصال على التخزين المحلي.
- **سياسة الخصوصية**: [PRIVACY_POLICY.ar.md](PRIVACY_POLICY.ar.md).

## البناء من المصدر
المتطلبات: JDK 17 وAndroid SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
