# ScreenLess
Android, Kotlin, Compose. Instalado por adb. minSdk 30. Sem Device Owner.
Testes: `./gradlew testDebugUnitTest` (RulesTest, ScheduleTest, LimitTest, AutoFreeTest, BarrierTest, ShortVideoTest, ThemeTest, TextsTest).
Método e decisões de base: skill `screenless-app` (.claude/skills). Origem das skills de terceiros: .claude/skills/ORIGEM.md.
Design: minimalista, sem aparência de IA. `xermio-app-design` guia as telas, `impeccable` simplifica e revisa, `material-3` resolve o Compose.
Se divergirem, valem nesta ordem: decisões do usuário, `screenless-app`, as cores de `Theme.kt`, as outras. Sem cor dinâmica.
Cores: principal #0EC926; alternativas #72C90E, #C9360E, #C90E40, #2F7438. Só em `Theme.kt`. Logo original: docs/design/icon.png.
Telas: `MainActivity` (navegação e dados), `HomeScreen`, `AppScreen`, `SettingsScreen`; peças comuns em `Parts.kt`. Ver docs/specs/design.md.
A decisão de bloquear fica em `Rules.reason` (pura); `Policy` só junta os dados.
Fatia atual: 5 (docs/specs/videos-curtos.md): Shorts, Reels, TikTok, Kwai e Chrome; um arquivo por app. A 4 (docs/specs/barreira.md) ainda tem itens a conferir em aparelho.
Emergência se a barreira errar: arquivo `files/emergencia`, ver a spec.
