# OhmBench — 色环电阻与贴片实验室

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![许可证](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![平台](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![构建变体](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![离线隐私](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) 是一款离线优先的电子工程工作台，专为创客、电子工程师、学生及硬件爱好者打造，在 Android 设备上无需联网或追踪即可提供精准计算与电阻解码。

## 功能特性
- **色环电阻解码器**：支持 4 环、5 环、6 环电阻，含容差与温度系数计算。
- **贴片电阻（SMD）解码器**：支持 EIA-24、EIA-96 以及 3 位/4 位贴片代码。
- **基础计算器**：欧姆定律、分压器、LED 限流电阻计算。
- **Pro 进阶工具**：555 定时器、PCB 线宽计算 (IPC-2221)、RC/RL 滤波器、支持 CSV/PDF 导出的 BOM 清单管理与计算存档。
- **Android 原生能力**：Glance 桌面微件、快速设置磁贴与应用快捷方式。

## 隐私保证
- **零广告零追踪**：`foss` 与 `play` 双版本均无任何广告与追踪。
- **FOSS 版本**：无网络权限，全部功能 100% 本地离线运行。
- **隐私政策**：[PRIVACY_POLICY.zh-CN.md](PRIVACY_POLICY.zh-CN.md)

## 从源码构建
环境要求：JDK 17 与 Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`)。

```bash
./gradlew assembleFossDebug
```
