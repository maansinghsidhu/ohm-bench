# OhmBench — Laboratório de Resistores e SMD

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Licença](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![Plataforma](https://img.shields.io/badge/Platform-Android%2026%2B-green.svg)]()
[![Variantes](https://img.shields.io/badge/Flavor-FOSS%20%2F%20Play-orange.svg)]()
[![Offline](https://img.shields.io/badge/Privacy-100%25%20Offline-success.svg)]()

**OhmBench** (`io.appfactory.ohmbench`) é uma bancada eletrônica offline de alta precisão desenvolvida para makers, engenheiros eletricistas, estudantes e entusiastas. Oferece cálculos precisos e decodificação de resistores no Android sem internet ou rastreamento.

## Recursos
- **Decodificador de código de cores**: Resistores de 4, 5 e 6 faixas com tolerância e coeficiente de temperatura.
- **Decodificador SMD**: Códigos EIA-24, EIA-96 e de 3 ou 4 dígitos.
- **Calculadoras essenciais**: Lei de Ohm, divisor de tensão e resistor limitador de LED.
- **Ferramentas Pro avançadas**: Timer 555, largura de trilha PCB (IPC-2221), filtros RC/RL, gerenciador de BOM com exportação CSV/PDF e histórico salvo.
- **Recursos nativos Android**: Widgets Glance, bloco nas Configurações Rápidas e atalhos do app.

## Garantia de privacidade
- **Zero anúncios e rastreadores**: Em ambas as variantes (`foss` e `play`).
- **Variante FOSS**: Sem permissão de rede; tudo roda 100% offline no armazenamento local.
- **Política de Privacidade**: [PRIVACY_POLICY.pt-BR.md](PRIVACY_POLICY.pt-BR.md).

## Compilar a partir do código-fonte
Requisitos: JDK 17 e Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
./gradlew assembleFossDebug
```
