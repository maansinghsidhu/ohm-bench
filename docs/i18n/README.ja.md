# OhmBench — 抵抗・SMD 電卓ラボ

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![ライセンス](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![プラットフォーム](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![フレーバー](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![オフライン](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) は、メイカー、電気エンジニア、学生、電子工作ファンのために設計されたオフライン優先の電子回路ワークベンチです。インターネット接続やトラッキングなしで高精度な計算と抵抗デコードを提供します。

## 主な機能
- **抵抗カラーコードデコーダ**: 4本・5本・6本帯の抵抗値、許容差、温度係数に対応。
- **SMD 抵抗デコーダ**: EIA-24、EIA-96、3桁・4桁コードをデコード。
- **基本計算機**: オームの法則、分圧回路、LED 電流制限抵抗。
- **Pro ツール**: 555 タイマー、PCB 配線幅 (IPC-2221)、RC/RL フィルタ、CSV/PDF エクスポート対応 BOM 管理、計算履歴アーカイブ。
- **Android ネイティブ連携**: Glance ウィジェット、クイック設定タイル、アプリショートカット。

## プライバシー保証
- **広告・トラッカーゼロ**: `foss` と `play` の両フレーバーで完全非搭載。
- **FOSS フレーバー**: ネットワーク権限なし、すべて端末内で 100% オフライン動作。
- **プライバシーポリシー**: [PRIVACY_POLICY.ja.md](PRIVACY_POLICY.ja.md)

## ソースからのビルド
要件: JDK 17、Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`)。

```bash
./gradlew assembleFossDebug
```
