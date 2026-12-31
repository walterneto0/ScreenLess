# Redesenho das telas
Muda a apresentação. As regras de bloqueio continuam as mesmas.
## Por que
As ações de um mesmo app estavam em duas telas (24 h em uma, horário e limite em outra), a lista misturava avisos, ajustes e apps com o mesmo peso, e achar um app exigia rolar tudo.
## Organização
- **Início:** a primeira linha responde "o que está bloqueado agora?". Depois: busca fixa, permissões essenciais que faltam, bloqueios (celular todo e vídeos curtos), apps com regra e os outros apps.
- **App:** horário, limite diário, participação no bloqueio geral e, embaixo, bloquear por 24 h. "Celular todo" usa a mesma tela, só com o horário.
- **Ajustes:** todas as permissões que faltam e a desinstalação.
- **App bloqueado:** nome, tempo restante, voltar ao início e, com menos destaque, desbloquear.
## Busca
- Filtra ao digitar, sem diferenciar acentos nem maiúsculas; procura também nos vídeos curtos.
- Voltar limpa a busca. Sem resultado, a tela diz isso e oferece limpar.
## Regras visuais
- Lista em vez de cartões; hierarquia por peso e cor do texto; sem enfeites.
- Verde só no que está ligado e na ação principal; carmim só no tempo de bloqueio e na remoção; laranja só no que falta ativar.
- Mudança que só vale depois sempre diz quando vale.
- Alvos de toque de 48 dp ou mais; textos acompanham o tamanho de fonte do celular.
## Aceite (em emulador, Android 17)
- [x] Bloquear por 24 h, horário, limite, bloqueio geral e vídeos curtos funcionam pelas telas novas
- [x] Busca com acento, sem resultado e limpar
- [x] Claro, escuro e fonte 200%
- [x] Nada escondido pelo teclado ou pelas barras do sistema
- [ ] Conferir as telas no Redmi
## Limite
Deitado, o teclado cobre "Salvar" no horário até ser fechado.
