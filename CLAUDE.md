# ScreenLess
Android, Kotlin, Compose. Instalado por adb. minSdk 30. Sem Device Owner.
Testes: `./gradlew testDebugUnitTest` (RulesTest, ScheduleTest, LimitTest, AutoFreeTest, BarrierTest).
Método e decisões de base: SKILL.md.
A decisão de bloquear fica em `Rules.reason` (pura); `Policy` só junta os dados.
Fatia atual: 4 (docs/specs/barreira.md), falta conferir em aparelho. Depois: 5, Shorts e Reels.
Emergência se a barreira errar: arquivo `files/emergencia`, ver a spec.
