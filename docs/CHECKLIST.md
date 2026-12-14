# Checklist manual do app DSH Android

Roteiro para conferir uma versão nova no aparelho. Marque cada item.

## Preparação

- [ ] `adb reverse tcp:8080 tcp:3080`
- [ ] `node /tmp/dl/provision.mjs http://127.0.0.1:8080`
- [ ] `adb install -r app/build/outputs/apk/debug/app-debug.apk`

## Primeira abertura

- [ ] Limpar os dados (`adb shell pm clear dev.markus.dsh`) e abrir: a tela **Credenciais** aparece.
- [ ] Endereço vazio: **Salvar e abrir** avisa que falta o endereço.
- [ ] Endereço inválido (`ftp://host`): o teste avisa.
- [ ] Endereço, usuário e senha válidos: **Testar conexão** mostra "Conectado".
- [ ] **Salvar e abrir**: a interface do DSH aparece.

## Configurar

- [ ] A engrenagem abre **Configurar** direto, sem menu.
- [ ] Tema: **Escuro** deixa a barra preta e os ícones claros; **Claro** deixa a barra branca e os ícones escuros, sem recarregar a página.
- [ ] Posição: **Esquerda** e **Direita** movem a barra.
- [ ] Altura da barra: **2**, **4**, **6** e **8 atalhos** mudam o comprimento, com os botões acima e abaixo da seta.
- [ ] Com **2 atalhos**, a barra fica curta, mostra no máximo dois botões e não deixa botão sobrando nas extremidades; a engrenagem continua visível.
- [ ] Velocidade: **Rápida**, **Normal** e **Lenta** mudam a animação.
- [ ] **Manter tela ligada** fica salvo.
- [ ] **Silenciar a página** reflete no botão da barra.
- [ ] **Mostrar botão de silenciar** e **Mostrar botão de recarregar**: desmarcar esconde o botão; marcar devolve.
- [ ] **Credenciais** abre a tela de endereço e senha.
- [ ] **Recuperação** abre a página do proxy.
- [ ] **Notas de atualização** abre o histórico de versões, com a versão atual no topo.
- [ ] **Puxar o topo da tela para baixo recarrega o DSH** está marcada e o gesto funciona.
- [ ] A versão aparece no fim da tela.
- [ ] Não existe botão **Salvar**; voltar aplica as opções.

## Atualizar puxando

- [ ] Com a página no topo, puxar de cima para baixo mostra o indicador e recarrega o DSH.
- [ ] O gesto só funciona na faixa superior; no chat, arrastar rola a conversa sem recarregar.
- [ ] Com a página rolada para baixo, puxar não recarrega; só rola.
- [ ] Desmarcar a opção em Configurar desliga o gesto.
- [ ] Marcar de novo religa.

## Avisos

- [ ] Em **Configurar**, a seção **Avisos** aparece com os quatro controles e o botão de permissão.
- [ ] No Android 13 ou superior, **Permitir notificações** abre o pedido do sistema.
- [ ] Com a permissão concedida, o estado muda para **Notificações permitidas**.
- [ ] Com o app aberto e a tela ligada, pedir uma autorização não gera notificação.
- [ ] Minimizar o app e pedir uma autorização: a notificação **O DSH pede autorização** aparece.
- [ ] Aprovar pelo app: a notificação de autorização some.
- [ ] Fazer uma pergunta ao agente e minimizar: a notificação **O DSH tem uma pergunta** aparece.
- [ ] Pedir revisão de plano e minimizar: a notificação **O DSH quer revisar um plano** aparece.
- [ ] Pedir uma tarefa longa e minimizar: a notificação **O DSH terminou** aparece ao final.
- [ ] Tocar na notificação abre o app na conversa.
- [ ] Desmarcar **Avisar quando o agente terminar a resposta**: só autorizações, perguntas e planos notificam.
- [ ] Desmarcar **Continuar avisando com o app em segundo plano**: a notificação fixa some e o app deixa de avisar minimizado.
- [ ] Negar a permissão: a tela avisa que as notificações estão bloqueadas e nada é notificado.
- [ ] `adb shell dumpsys notification --noredact | grep dev.markus.dsh` mostra os canais `dsh_atencao`, `dsh_mensagens` e `dsh_servico`.
- [ ] `adb forward tcp:9222 localabstract:webview_devtools_remote_<pid>` e o console da página mostra `[DSHNotify] pronto`.

## Toque

- [ ] Com a barra lateral visível, o botão **Abrir barra lateral direita** do DSH, o menu **Mais ações** e o botão **Enviar** ou **Parar** ficam livres e tocáveis.
- [ ] Esconder e mostrar a barra devolve e reserva o espaço sem cobrir o DSH.
- [ ] Barra à esquerda e barra à direita reservam o lado certo.
- [ ] **Modo toque** ligado aumenta os botões do cabeçalho, do composer, das abas e da barra direita; desligado volta ao tamanho padrão.
- [ ] **Tamanho do texto do DSH** em Normal, Grande e Muito grande muda o chat sem estourar o layout.
- [ ] Com o teclado aberto e a barra visível, a barra cabe na altura restante e o composer fica acima do teclado.
- [ ] Com a barra direita do DSH aberta, os botões de Dividir, Sair da tela cheia e Recolher ficam tocáveis e a barra abre em tela cheia.
- [ ] Com a conversa rolada até o fim e o modo toque ligado, a última mensagem fica acima do composer.

## Barra lateral

- [ ] A barra fica centrada, com o comprimento da largura da tela.
- [ ] A seta esconde; a alça mostra.
- [ ] A alça de abrir, com a barra oculta, tem fundo transparente.
- [ ] Segurar o recarregar, o silenciar e a engrenagem por meio segundo e arrastar muda a ordem.
- [ ] A ordem continua igual depois de fechar e abrir o app.
- [ ] Com 4 atalhos, arrastar a engrenagem para o 4º slot deixa o 3º vazio, formando Recarregar, Mudo, vazio e Configurações.
- [ ] Arrastar a engrenagem de volta para o 3º slot funciona com a mesma facilidade, e o 4º fica vazio.
- [ ] A ordem com o espaço vazio continua igual depois de fechar e abrir o app.
- [ ] Os toques e os deslizes continuam funcionando depois do arrasto.
- [ ] O botão de recarregar recarrega.
- [ ] O botão de silenciar alterna o som e o ícone.
- [ ] A engrenagem abre **Configurar**.

## Rotação

- [ ] Girar para paisagem: a barra cabe na altura e os três botões aparecem.
- [ ] Voltar para retrato: a barra volta ao tamanho normal.
- [ ] A página não recarrega ao girar.

## Erros

- [ ] Remover o `adb reverse` e recarregar: o painel de erro aparece.
- [ ] **Credenciais** no painel abre a tela certa.
- [ ] **Tentar de novo** volta a carregar.
- [ ] **Recuperação** abre a página do proxy.

## WebSocket

- [ ] `adb forward tcp:9222 localabstract:webview_devtools_remote_<pid>`
- [ ] `node /tmp/dl/ws-check.mjs` mostra handshake 101 e 10 frames em cada direção.

## Release

- [ ] Baixar o APK da release e conferir o status 200 e o sha256.
- [ ] `adb shell dumpsys package dev.markus.dsh | grep versionName` mostra a versão publicada.
