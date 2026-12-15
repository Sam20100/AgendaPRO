# AgendaPro

Aplicativo Android nativo desenvolvido em **Kotlin** e **Jetpack Compose** com foco em organização de agendamentos, controle de receita semanal/mensal e máxima economia de bateria e memória.

---

## Documentação Técnica

Acesse o documento completo com a arquitetura do sistema, tokens de design OLED, estrutura de diretórios e plano de expansão multiplataforma:

👉 **[Abrir Documentação Técnica Completa (PDF)](docs/documentacao_tecnica_agendapro.pdf)**

---

## Principais Características

- **Execução Estrita em Primeiro Plano:** Zero serviços rodando ocultos no sistema (`ON_RESUME` / `ON_PAUSE`), garantindo consumo mínimo de RAM e bateria.
- **Interface Bento *All-Black* OLED:** Design minimalista projetado para telas OLED com suporte a temas adaptativos.
- **Lançamento Inteligente:** Registro rápido de serviços manualmente ou por comando de voz integrado ao **Gemini 2.5 Flash**.
- **Controle Financeiro Automático:** Cálculo imediato de faturamento semanal e mensal diretamente na tela principal.
- **Privacidade e Ciclo Limpo:** Sincronização via **Cloud Firestore** com higienização automática de registros após **90 dias**.

---

## Stack Tecnológica

- **Linguagem:** Kotlin (JVM 17)
- **Interface:** Jetpack Compose (Material 3 + MVVM)
- **Compatibilidade:** Android 8.0 (API 26) até Android 17 (API 35)
- **Backend & Nuvem:** Firebase Authentication, Cloud Firestore e Google AI SDK

---

## Autoria

Desenvolvido por **Samuel Marques**.

