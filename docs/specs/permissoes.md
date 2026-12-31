# Atalhos de permissão
- A tela inicial mostra um atalho só para o que falta: acessibilidade, administrador e, no Xiaomi, janelas em segundo plano.
- O atalho some até 2 s depois de habilitar e volta se a permissão for retirada.
- Sem a permissão do Xiaomi, o app bloqueado volta ao início, sem a tela de bloqueio nem a senha.
- Avisos e religar sozinho aparecem só em Ajustes, também apenas enquanto faltam.
## Limite
A permissão do Xiaomi não tem API pública. Se a consulta falhar, o atalho continua visível.
## Aceite (em aparelho físico)
- [ ] Atalho do Xiaomi abre a tela certa e some ao habilitar
- [x] Tela de bloqueio aparece com a permissão
