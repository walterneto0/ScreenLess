# Fatia 4: barreira de desinstalação
## Religar o serviço
- Se a acessibilidade for desligada ou travar, o app religa e mostra uma notificação. Só depois de ter sido ativada uma vez.
- Desligada nas Configurações: na hora. Travamento: cerca de 10 s. Rede de segurança: a cada 15 min.
- Exige, uma vez: `adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS`. Sem ela, só avisa.
- No Xiaomi, antes: Opções do desenvolvedor → "Depuração USB (Configurações de segurança)".
- Outros serviços de acessibilidade não são alterados.
## Telas protegidas
- Sai na hora de: desativar o administrador, página do ScreenLess na acessibilidade, informações do app ScreenLess e diálogo de desinstalação dele.
- O resto das Configurações, inclusive "Outras permissões" e notificações, continua livre.
## Saída oficial
- Pedir com a senha do celular; esperar 24 h, com tudo valendo e o pedido cancelável; depois, janela de 1 h.
- "Desinstalar agora" remove o administrador, para a proteção e abre a desinstalação.
- Sem confirmar na janela, o pedido expira. Desistir no diálogo do Android: a proteção volta no fim da janela.
- Aparelho sem senha: o pedido não a exige; a espera continua.
## Emergência
`adb shell "run-as com.screenless mkdir -p files; run-as com.screenless touch files/emergencia"` desliga telas protegidas e religamento.
Apagar o arquivo volta ao normal. Depende de versão debug.
## Limites
Modo de segurança, adb e restauração de fábrica contornam. Reconhecer telas depende do fabricante e é de melhor esforço.
Adiantar o relógio e reiniciar encurta a espera de 24 h.
## Aceite (em aparelho físico)
- [ ] Religa após desligar e após travar
- [ ] As quatro telas são fechadas; o resto das Configurações abre
- [ ] Pedido, cancelamento e desinstalação na janela
- [x] Emergência por adb
