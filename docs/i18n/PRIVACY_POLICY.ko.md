# OhmBench — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.ohmbench`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 오프라인 우선 연산
저항 색띠 및 SMD 디코딩, 옴의 법칙, 전압 분배기, LED 제한 저항, 555 타이머, RC/RL 필터, IPC-2221 PCB 트레이스 폭, 핀아웃 참조, BOM 관리, 저장된 계산은 모두 **기기 내에서 100% 로컬로 실행**됩니다.

## 2. 광고 및 추적기 없음
OhmBench에는 **광고 SDK**, **행동 분석**, **서드파티 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈 소스 오프라인 모드 (`foss` 플레이버)
F-Droid, IzzyOnDroid 및 GitHub Releases를 통해 배포되는 오픈 소스 `foss` 빌드는 **`INTERNET` 권한을 전혀 선언하지 않습니다**. 저장된 저항, BOM 항목, 설정은 로컬 기기 저장소에만 보관됩니다.

## 4. 선택적 클라우드 동기화 및 AI 어드바이저 (`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 빌드에서 Google 또는 이메일로 로그인하면 저장된 계산과 BOM 항목을 격리된 클라우드 공간(`ohm-bench` Firestore 데이터베이스)에 동기화할 수 있습니다. 선택적 회로 어드바이저에서 **분석**을 직접 누른 경우에만 입력한 프롬프트와 부품 값이 Firebase AI Logic으로 전송됩니다. **설정**에서 언제든지 로그아웃하거나 계정과 동기화된 데이터를 영구 삭제할 수 있습니다.

## 5. 로컬 제어 및 데이터 이동성
CSV, PDF 또는 JSON 내보내기와 앱 내 직접 삭제 또는 [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#ohm-bench)을 통해 언제든 데이터를 완전히 제어할 수 있습니다. [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#ohm-bench)도 확인할 수 있습니다.

## 6. 엔지니어링 면책 조항
OhmBench는 참고 및 설계 보조 계산 도구입니다. 하드웨어를 제작하거나 전원을 인가하기 전 반드시 제조사 데이터시트와 관련 전기 규격에서 부품 허용 오차, 정격 전력, 방열 및 안전 이격거리를 확인하세요.
