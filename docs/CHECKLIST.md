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
- [ ] Velocidade: **Rápida**, **Normal** e **Lenta** mudam a animação.
- [ ] **Manter tela ligada** fica salvo.
- [ ] **Silenciar a página** reflete no botão da barra.
- [ ] **Mostrar botão de silenciar** e **Mostrar botão de recarregar**: desmarcar esconde o botão; marcar devolve.
- [ ] **Credenciais** abre a tela de endereço e senha.
- [ ] **Recuperação** abre a página do proxy.
- [ ] **Puxar o topo da tela para baixo recarrega o DSH** está marcada e o gesto funciona.
- [ ] A versão aparece no fim da tela.
- [ ] Não existe botão **Salvar**; voltar aplica as opções.

## Atualizar puxando

- [ ] Com a página no topo, puxar de cima para baixo mostra o indicador e recarrega o DSH.
- [ ] O gesto só funciona na faixa superior; no chat, arrastar rola a conversa sem recarregar.
- [ ] Com a página rolada para baixo, puxar não recarrega; só rola.
- [ ] Desmarcar a opção em Configurar desliga o gesto.
- [ ] Marcar de novo religa.

## Barra lateral

- [ ] A barra fica centrada, com o comprimento da largura da tela.
- [ ] A seta esconde; a alça mostra.
- [ ] A alça de abrir, com a barra oculta, tem fundo transparente.
- [ ] Segurar o recarregar, o silenciar e a engrenagem por meio segundo e arrastar muda a ordem.
- [ ] A ordem continua igual depois de fechar e abrir o app.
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
