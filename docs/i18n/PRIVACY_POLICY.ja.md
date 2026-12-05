# OhmBench — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージ ID:** `io.appfactory.ohmbench`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. オフライン優先の計算処理
カラーコード・SMD デコード、オームの法則、分圧回路、LED 制限抵抗、555 タイマー、RC/RL フィルタ、IPC-2221 PCB 配線幅、ピン配置、BOM 管理、保存済み計算はすべて **端末内で 100% ローカル処理** されます。

## 2. 広告・トラッカー完全ゼロ
OhmBench には **広告 SDK**、**行動分析**、**サードパーティ製トラッキングライブラリ** は一切含まれていません。

## 3. オープンソースのオフラインモード (`foss` フレーバー)
F-Droid、IzzyOnDroid、GitHub Releases で配布される `foss` ビルドは **`INTERNET` 権限を一切宣言しません**。保存した抵抗値、BOM 項目、設定は端末内のローカルストレージのみに保持されます。

## 4. 任意のクラウド同期と AI アドバイザー (`play` フレーバー)
アカウントログインは完全に任意です。Google Play 版で Google またはメールでサインインした場合、保存した計算と BOM 項目を専用のクラウド領域 (`ohm-bench` Firestore データベース) に同期できます。任意の回路アドバイザーで **分析** をタップした場合に限り、入力したプロンプトと部品値が Firebase AI Logic へ送信されます。**設定** からいつでもログアウトやアカウント・同期データの完全削除が可能です。

## 5. ローカル管理とデータポータビリティ
CSV、PDF、JSON でのエクスポートやアプリ内での即時削除、または [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#ohm-bench) を通じて、常にユーザー自身がデータを完全に管理できます。[Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#ohm-bench) もあわせてご確認ください。

## 6. 技術上の免責事項
OhmBench は参考および設計支援ツールです。基板製造や通電の前には必ずメーカーのデータシートおよび電気規格で公差、定格電力、放熱、安全クリアランスを確認してください。
