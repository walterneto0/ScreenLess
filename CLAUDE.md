# ScreenLess
Android, Kotlin, Compose. Instalado por adb. minSdk 30. Sem Device Owner.
Testes: `./gradlew testDebugUnitTest` (RulesTest, ScheduleTest, LimitTest, AutoFreeTest).
Método e decisões de base: SKILL.md.
A decisão de bloquear fica em `Rules.reason` (pura); `Policy` só junta os dados.
Fatia atual: 3b (docs/specs/limite-diario.md), falta conferir em aparelho. Depois: 4, barreira de desinstalação.
