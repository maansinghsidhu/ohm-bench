# OhmBench — Laboratorio de Resistencias y SMD

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Licencia](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![Plataforma](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![Variantes](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![Sin conexión](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) es un banco de trabajo electrónico offline de alta precisión diseñado para fabricantes, ingenieros eléctricos, estudiantes y aficionados. Ofrece decodificación de resistencias y herramientas de diseño directamente en tu dispositivo Android sin internet ni rastreo.

## Funciones
- **Decodificador de códigos de color**: Resistencias de 4, 5 y 6 bandas con tolerancia y coeficiente térmico.
- **Decodificador SMD**: Códigos EIA-24, EIA-96 y de 3 y 4 dígitos.
- **Calculadoras esenciales**: Ley de Ohm, divisor de tensión y resistencia limitadora para LED.
- **Herramientas avanzadas Pro**: Temporizador 555, ancho de pista PCB (IPC-2221), filtros RC/RL, gestor de BOM con exportación CSV/PDF y archivo de cálculos guardados.
- **Superpoderes nativos de Android**: Widgets Glance, mosaico de Ajustes Rápidos y accesos directos de la app.

## Garantía de privacidad
- **Sin anuncios ni rastreadores**: En ambas variantes (`foss` y `play`).
- **Variante FOSS**: Sin permiso de red; todo funciona 100 % sin conexión en almacenamiento local.
- **Política de privacidad**: [PRIVACY_POLICY.es.md](PRIVACY_POLICY.es.md).

## Compilar desde el código fuente
Requisitos: JDK 17 y Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
