---
name: screenless-app
description: Guia o desenvolvimento do ScreenLess, app de celular limitador de tela (bloqueio total por horário, bloqueio de um app por 24 h, bloqueio de vídeos curtos como Shorts e Reels). Use sempre que o pedido envolver o ScreenLess, limitador de tela, bloqueador de apps, AccessibilityService, overlay de bloqueio, Device Admin, desbloqueio por senha ou barreira de desinstalação, mesmo que o nome ScreenLess não apareça.
---

# ScreenLess

## Decisões de base

- **Plataforma:** somente Android.
- **Uso:** pessoal, instalado por `adb`. Sem Google Play, conta, servidor ou analytics.
- **Stack:** Kotlin com Jetpack Compose, nativo.
- **Código:** o Claude escreve todo o código. Leve ao usuário apenas decisões ambíguas ou importantes (o que muda o comportamento, arrisca o celular ou os dados, ou é difícil de desfazer). Explique em poucas linhas como instalar e testar cada fatia.
- **Controle do aparelho:** AccessibilityService + Device Admin comum. **Não usar Device Owner** nem nada que exija remover contas, restaurar o aparelho ou dar trabalho parecido ao usuário.

## Como trabalhar (método)

1. **Especificação antes do código.** Para cada função, escreva `docs/specs/<funcao>.md`: comportamento, casos de borda, critérios de aceite. Peça aprovação.
2. **Contexto do projeto.** Mantenha um `CLAUDE.md` curto com stack, comandos e decisões tomadas.
3. **Fatias verticais pequenas.** Uma fatia vai da tela até o Kotlin e roda no celular. Um commit por fatia.
4. **Plano, depois execução.** Antes de alterar vários arquivos, apresente o plano em poucas linhas.
5. **Verificação real.** Lógica de regras com testes automatizados. Bloqueio se testa em aparelho físico. Nunca diga que funciona sem ter evidência.
6. **Documentação atual.** APIs de bloqueio mudam entre versões do Android. Consulte a documentação oficial antes de usar ou afirmar algo sobre elas.

Pergunte só o que muda o resultado e não dá para assumir com segurança. Nos demais casos, assuma, avise em uma linha e siga.

## Arquitetura

- **Motor de regras:** funções Kotlin puras, com testes. Entram regras, desbloqueios usados, hora e app em primeiro plano; sai `liberado` ou `bloqueado` com motivo e fim.
- **Persistência:** local, legível pelo serviço com o app fechado.
- **AccessibilityService:** detecta app e tela em uso; bloqueia apps cobrindo com a tela de bloqueio ou voltando ao início.
- **Device Admin:** o Android recusa a desinstalação enquanto o administrador estiver ativo.
- **Religar o serviço:** conceder `WRITE_SECURE_SETTINGS` por `adb shell pm grant`, na mesma sessão da instalação.

## Regras de desbloqueio

- Pedir a senha do celular com `BiometricPrompt` usando só `DEVICE_CREDENTIAL` (sem biometria).
- Sucesso libera o bloqueio por 5 minutos e depois bloqueia de novo, mesmo com o app liberado aberto.
- Máximo de 2 desbloqueios por dia, somando todos os bloqueios. Senha errada ou cancelada não conta.
- O contador zera no fim do bloqueio noturno, não à meia-noite.
- Esgotados os 2, não há botão, menu ou atalho que desbloqueie até o bloqueio terminar.
- O contador sobrevive a reinício. Mudar regras não pode encurtar um bloqueio ativo.

## Barreira de desinstalação

Sempre ativa, mesmo fora dos horários de bloqueio.

- O serviço de acessibilidade sai imediatamente destas telas: desativar o administrador, desligar o próprio serviço, informações do app ScreenLess (desinstalar, forçar parada, limpar dados) e o diálogo de desinstalação dele. O restante das Configurações continua livre.
- Para desinstalar: o usuário pede no app e informa a senha; espera 24 horas, com os bloqueios valendo e o pedido cancelável.
- Depois abre uma janela de 1 hora. Ao confirmar, o app chama `removeActiveAdmin`, para de interceptar e abre a desinstalação. Sem confirmação, o pedido expira.

## Instalação

- Instalar por `adb` e ativar dois itens no celular: serviço de acessibilidade e administrador do dispositivo. Contas permanecem.
- O Modo de Proteção Avançada do Android 17 bloqueia o serviço: precisa estar desligado.

## Ordem de construção

0. **Prova de conceito:** detectar um app escolhido, bloqueá-lo, ativar o Device Admin e impedir a tela de desativação no aparelho do usuário.
1. Bloqueio de um app por 24 h.
2. Senha, 5 minutos e limite de 2.
3. Bloqueio total por horário (início e fim, atravessando a meia-noite).
4. Barreira de desinstalação.
5. Shorts, depois Reels. IDs isolados em um arquivo por app; na dúvida, não bloqueie.

## Casos de borda obrigatórios

- Reinício do celular.
- Mudança manual de hora ou fuso (compare com o relógio monotônico, `elapsedRealtime`, durante o mesmo boot).
- Serviço desligado pelo usuário ou pela economia de bateria do fabricante: religue e avise.
- Tela dividida e picture-in-picture.
- Chamada recebida durante o bloqueio.

## Limites

- Nunca bloqueie chamadas de emergência. Telefone fica sempre liberado.
- O **modo de segurança** desliga apps de terceiros e permite desativar o administrador e desinstalar sem esperar. `adb` e restauração de fábrica também contornam. A barreira segura o impulso, não é inviolável; diga isso.
- A interceptação de telas depende do fabricante e é de melhor esforço.
- Fabricantes alteram o Android: confirme cada restrição no aparelho do usuário.

## Privacidade

Leia da tela apenas o necessário para decidir o bloqueio. Não grave nem envie o conteúdo lido.

## Definição de pronto

Critérios da especificação atendidos, testes passando, casos de borda conferidos em aparelho físico e commit feito.
