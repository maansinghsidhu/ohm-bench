# OhmBench — 저항 · SMD 전자 공학

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![라이선스](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![플랫폼](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![플레이버](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![오프라인](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`)는 메이커, 전기·전자 엔지니어, 학생 및 취미 제작자를 위해 설계된 오프라인 우선 전자 공학 워크벤치입니다. 인터넷이나 추적 없이 Android에서 정밀한 계산과 저항 해독을 제공합니다.

## 주요 기능
- **저항 색띠 디코더**: 4/5/6색띠 저항의 값, 허용 오차, 온도 계수 지원.
- **SMD 저항 디코더**: EIA-24, EIA-96 및 3/4자리 코드 해독.
- **기본 계산기**: 옴의 법칙, 전압 분배기, LED 전류 제한 저항.
- **고급 Pro 도구**: 555 타이머, PCB 트레이스 폭 (IPC-2221), RC/RL 필터, CSV/PDF 내보내기 지원 BOM 관리자, 저장된 계산 보관함.
- **네이티브 Android 기능**: Glance 위젯, 빠른 설정 타일, 앱 바로가기.

## 개인정보 보호 약속
- **광고 및 추적기 제로**: `foss` 및 `play` 버전 모두 동일 적용.
- **FOSS 버전**: 네트워크 권한 없이 기기 내에서 100% 오프라인 작동.
- **개인정보 처리방침**: [PRIVACY_POLICY.ko.md](PRIVACY_POLICY.ko.md)

## 소스에서 빌드하기
요구 사항: JDK 17 및 Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
