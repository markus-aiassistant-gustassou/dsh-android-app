# Checklist manual do app DSH Android

Roteiro para conferir uma versão nova no aparelho. Marque cada item.

## Triagem em 26/12/2026 (leia antes de usar os roteiros antigos)

Os roteiros das primeiras seções foram escritos versão a versão e nunca foram marcados por completo (são mais de 550 itens abertos, a maioria repetida entre versões). Na triagem desta data eles ficam em três grupos:

1. **Superados pela arquitetura atual:** itens que falam de cartões expansíveis e acordeão na tela Configurar (substituídos pelas páginas próprias de seção na 0.42.0), dos perfis automáticos removidos na 0.22.0 e de comportamentos descritos só para versões antigas. Tratar como histórico, não como pendência.
2. **Cobertos pelas seções de release mais novas:** quando o mesmo comportamento aparece em vários roteiros, vale a conferência mais recente dele nas seções a partir da 0.38 e nas releases 1.2.x, que registram o que foi exercitado no aparelho. Na dúvida entre duas descrições do mesmo comportamento, a mais nova é a que vale.
3. **Pendências vivas:** as confirmações no Xiaomi 14T nomeadas em cada seção de release, o smoke da build de release assinada no aparelho, o renderer morto ao vivo, o failover com todos os endereços mortos ao vivo, os fluxos de bloqueio do app em aparelho com trava de tela, a renovação real dos locks após 60 minutos de tela apagada, a cota `dataSync` em Android 15/16 e a conferência pelo CDP do ramo de troca de acesso ao aplicar perfil.

Esta nota não marca nenhum item antigo como feito: item só vira `[x]` quando a seção da release correspondente registra a conferência.

## Preparação

- [ ] `adb reverse tcp:8080 tcp:3080`
- [ ] `node /tmp/dl/provision.mjs http://127.0.0.1:8080`
- [ ] `adb install -r app/build/outputs/apk/debug/app-debug.apk`

## Primeira abertura

- [ ] Limpar os dados (`adb shell pm clear dev.markus.dsh`) e abrir: a tela **Credenciais** aparece.
- [ ] Endereço vazio: **Salvar e abrir** avisa que falta o endereço.
- [ ] Endereço inválido (`ftp://host`): o teste avisa.
- [ ] Endereço, usuário e senha válidos: **Testar conexão** mostra "Conectado".
- [ ] Em um servidor sem `/__dsh-status`, o teste não fica preso no 404: ele confere a mesma página que o WebView abre, com os mesmos cookies e identificação de navegador, e mostra conectado.
- [ ] **Salvar e abrir**: a interface do DSH aparece.
- [ ] Em servidor com Basic Auth, a primeira abertura autentica e carrega a página sem cancelar o pedido de autenticação antes do primeiro carregamento.

## Configurar

- [ ] A engrenagem abre **Configurar** direto, sem menu.
- [ ] Tema: **Escuro** deixa a barra preta e os ícones claros; **Claro** deixa a barra branca e os ícones escuros. Ao trocar o tema, a tela principal é recriada e volta no mesmo endereço do servidor ativo, inclusive quando um alternativo do failover está em uso.
- [ ] Tema escuro: a barra de navegação fica preta com ícones claros, inclusive no Xiaomi 14T. Tema claro: fica branca com ícones escuros.
- [ ] Sair do app e voltar: a barra de navegação continua com a cor do tema.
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
- [ ] A tela começa com o perfil **Padrão**, a lista de perfis salvos e os sete cartões fechados: **Aparência e toque**, **Barra lateral**, **Avisos**, **Tela e gestos**, **Segurança**, **Integrações** e **Conta e recuperação**. Os perfis **Completo**, **Enxuto** e **Silencioso** não aparecem mais.
- [ ] Cada cartão mostra um resumo do estado atual; tocar no cartão abre os detalhes e tocar em outro fecha o anterior.
- [ ] Salvar com tema, posição ou ordem da barra, tamanho do texto e avisos diferentes do padrão e aplicar **Padrão**: tema, barra, texto, avisos e comportamento voltam ao padrão. Bloqueio do app, privacidade na tela bloqueada e credenciais não mudam.
- [ ] Salvar as configurações atuais com um nome: o perfil aparece marcado e o texto mostra **Perfil atual: nome**. Mudar qualquer configuração salva tira a marca e mostra outro perfil ou **Personalizado**.
- [ ] Tentar salvar nome vazio, com mais de 30 caracteres, repetido ou igual ao **Padrão**: a mensagem aparece dentro do diálogo e ele continua aberto.
- [ ] Salvar dois perfis, aplicar um, mudar uma configuração e usar **Opções > Atualizar com configurações atuais**: reaplicar o perfil restaura a mudança nova.
- [ ] **Opções > Renomear** troca o nome mantendo o perfil selecionado.
- [ ] **Opções > Excluir** pede confirmação, remove o perfil e não altera as configurações atuais.
- [ ] Aplicar um perfil salvo que muda só a ordem da barra não recarrega o DSH. Se o perfil muda o tema, a página é recriada e volta no endereço ativo, e a barra nativa fica na ordem salva ao voltar.
- [ ] Fechar e abrir o app: os perfis salvos continuam guardados.
- [ ] Desligar o cartão **Barra lateral** pelo interruptor esconde a barra e a alça; posição, altura, velocidade e botões ficam desabilitados, e Configurar continua acessível pelo atalho fixo do ícone. Religar devolve a barra sem recarregar o DSH.
- [ ] Com a barra lateral desligada, o botão discreto de engrenagem no canto superior direito abre Configurar; religar a barra faz o botão sumir.
- [ ] Desligar **Modo toque** no cartão **Aparência e toque** remove os botões maiores, desabilita o tamanho do texto e volta o texto ao normal. Religar restaura.
- [ ] Desligar o interruptor mestre do cartão **Avisos** para o serviço em segundo plano, cancela avisos e desabilita os filhos com a explicação de ligar a opção principal. Religar preserva as escolhas anteriores.
- [ ] Tocar em **Restaurar padrões** e confirmar: as configurações voltam ao padrão, endereço, usuário, senha, sessão e perfis salvos continuam iguais.
- [ ] Salvar endereços alternativos, tocar em **Restaurar padrões** e confirmar que o primário, os alternativos, credenciais, sessão e perfis continuam guardados.
- [ ] Não existe botão **Salvar** para os cartões; as opções são aplicadas na hora. O diálogo de perfil tem seu próprio botão **Salvar**.
- [ ] Trocar o tema em Configurar muda a própria tela Configurar imediatamente, mantendo o cartão aberto e a posição da rolagem; ao voltar, o DSH foi recriado e reabriu o endereço ativo.
- [ ] Com Configurar aberto, mudar texto, modo toque ou um interruptor e conferir pelo WebView que o DSH de trás já recebeu a alteração, sem esperar voltar.
- [ ] Tocar em **Restaurar padrões** com Configurar aberto: a tela Configurar volta ao tema claro e o DSH de trás já volta ao texto normal.
- [ ] Salvar endereços alternativos, ativar **Trocar de endereço sozinho**, deixar o primário fora do ar para usar um alternativo e trocar o tema: a página recriada continua no servidor alternativo ativo.

## Bordas, telas secundárias e voltar

- [ ] Em aparelho Android 15 ou 16, abrir **Credenciais**, **Configurar**, **Diagnóstico**, **Notas de atualização** e o bloqueio do app: o conteúdo não fica sob a barra de status, o recorte de câmera ou a barra de navegação.
- [ ] Em **Configurar**, tocar em um campo de texto: o teclado não cobre o campo e a rolagem continua alcançando os cartões.
- [ ] Em aparelho Android 13 ou 14, as barras continuam com a cor do tema e o conteúdo respeita as bordas.
- [ ] Com **Voltar fecha painéis do DSH** ligado, o gesto de voltar fecha o painel aberto; sem painel, volta no WebView e, sem histórico, mostra o aviso e pede um segundo toque para sair. A barra nativa oculta não é reaberta pelo voltar; para mostrá-la use a alça ou a seta.
- [ ] No bloqueio do app, voltar cancela o desbloqueio e encerra a tarefa sem mostrar a tela anterior.

## Shell mobile, Enter e voz

- [ ] Em **Configurar > Aparência e toque**, conferir **Shell mobile** e **Ditado por voz** desligados por padrão; **Enter cria nova linha no celular** vem ligado por padrão e não fica desabilitado quando **Shell mobile** está desligado.
- [ ] Ligar **Shell mobile** com Configurar aberto: pelo WebView, `document.documentElement.classList.contains('dsh-mobile-shell')` vira verdadeiro e `document.getElementById('dsh-mobile-shell-style')` existe, sem recarregar a página.
- [ ] Com **Shell mobile** ligado, a página não faz repique ao puxar além do fim, o compositor vazio fica com altura de uma linha quando perde o foco e volta a crescer ao ser tocado; os botões do compositor continuam com os mesmos alvos de toque do modo toque.
- [ ] Com **Shell mobile** ligado, abrir o menu de habilidades no compositor (digitar `/dsh`): cada linha ocupa a largura do card e mostra nome e descrição inteiros, quebrando linha quando preciso; tocar numa opção continua inserindo o comando e os botões do compositor continuam com o limite de largura.
- [ ] Abrir o teclado tocando no compositor: a classe `dsh-keyboard-open` aparece no `html` e as abas de conversa somem; fechar o teclado devolve as abas.
- [ ] Com **Enter cria nova linha** ligado, abrir o teclado, digitar texto e pressionar Enter no teclado real: o texto continua no compositor com uma nova linha e não é enviado; o botão de enviar continua enviando.
- [ ] Desligar **Shell mobile** e repetir o Enter: continua criando nova linha, sem os ajustes visuais do Shell.
- [ ] Com o teclado físico ou Shift+Enter, o comportamento do DSH continua igual.
- [ ] Ligar **Ditado por voz**: o botão de microfone aparece no compositor, com o rótulo **Ditar mensagem por voz**.
- [ ] Tocar no microfone em aparelho com serviço de reconhecimento: abre o reconhecimento, o texto falado entra no compositor sem enviar e cancelar não altera o rascunho.
- [ ] Tocar no microfone em aparelho sem serviço de reconhecimento disponível: aparece o aviso de indisponibilidade, sem quebrar a página. No Moto G52 de desenvolvimento o aviso foi observado; confirmar o ditado no Xiaomi 14T.
- [ ] Desligar o módulo de voz: o botão de microfone e o estilo são removidos na hora.

## Idiomas e controles

- [ ] Em **Configurar > Aparência e toque**, ligar e desligar uma opção individual: o controle é o `MaterialSwitch`, com o rótulo à esquerda e o resumo abaixo, sem `CheckBox`; o resumo continua mudando ao alternar o cartão.
- [ ] Trocar o idioma do sistema ou o idioma do app no Android para inglês, português do Brasil, espanhol e chinês simplificado: Configurar, Credenciais, Diagnóstico, Notas de atualização, ações de notificação e rótulo do botão de voz acompanham o idioma sem precisar recarregar o app.
- [ ] Em cada idioma, conferir que os botões e rótulos não ficam cortados, que o changelog mostra a versão mais nova e que a integração com notificações continua igual.
- [ ] Desligar o modo toque e o Shell mobile: os textos continuam no idioma do sistema; o app não oferece seletor de idioma próprio.
- [ ] No Android, abrir **Configurações do sistema > Apps > DSH > Idioma** e conferir os quatro idiomas; trocar o idioma por ali muda o app na hora.

## Atualizar puxando

- [ ] Com a página no topo, puxar de cima para baixo mostra o indicador e recarrega o DSH.
- [ ] O gesto só funciona na faixa superior; no chat, arrastar rola a conversa sem recarregar.
- [ ] Com a página rolada para baixo, puxar não recarrega; só rola.
- [ ] Desmarcar a opção em Configurar desliga o gesto.
- [ ] Marcar de novo religa.

## Avisos

- [ ] Abrir o cartão **Avisos** em Configurar e conferir o interruptor mestre, os quatro tipos, as opções de ações, privacidade, segundo plano, tela desligada e o botão de permissão.
- [ ] No Android 13 ou superior, **Permitir notificações** abre o pedido do sistema.
- [ ] Com a permissão concedida, o estado muda para **Notificações permitidas**.
- [ ] Com o app aberto e a tela ligada, pedir uma autorização não gera notificação.
- [ ] Minimizar o app e pedir uma autorização: a notificação **O DSH pede autorização** aparece.
- [ ] Aprovar pelo app: a notificação de autorização some.
- [ ] Com a notificação de autorização visível, tocar em **Permitir** ou **Rejeitar** responde o cartão do DSH sem abrir o app.
- [ ] Com **Continuar avisando com o app em segundo plano** desligado e o app minimizado, tocar em **Permitir** ou **Rejeitar** na notificação responde o cartão do DSH e o WebView volta a ficar pausado enquanto o app continua em segundo plano.
- [ ] Tocar na ação depois que o cartão já fechou mostra **Não foi possível responder** e, ao tocar nela, abre o app.
- [ ] Fazer uma pergunta ao agente e minimizar: a notificação **O DSH tem uma pergunta** aparece.
- [ ] Pedir revisão de plano e minimizar: a notificação **O DSH quer revisar um plano** aparece.
- [ ] Pedir uma tarefa longa e minimizar: a notificação traz no título o nome do chat mais **terminou** (por exemplo, **Nome do chat terminou**) ao final.
- [ ] Pedir uma tarefa longa com streaming contínuo e minimizar: a notificação aparece ao final com o nome do chat no título, sem o debounce adiar indefinidamente a varredura.
- [ ] Terminar uma resposta em conversa sem nome legível (conversa nova em branco): o título volta a **O DSH terminou**.
- [ ] Pedir uma tarefa longa, trocar de conversa ou abrir um painel antes do fim e minimizar: o título traz o nome do chat que estava executando.
- [ ] Subagente em tela cheia terminando com o app minimizado: o título traz o nome do subagente como aparece no cabeçalho dele.
- [ ] Subagente na barra lateral direita terminando com o app minimizado: o título volta ao genérico, sem o nome da conversa principal ao redor.
- [ ] Tocar na notificação abre o app na conversa.
- [ ] Desmarcar **Avisar quando o agente terminar a resposta**: só autorizações, perguntas e planos notificam.
- [ ] Desmarcar **Avisar sobre perguntas** e confirmar que autorizações, planos e fim de resposta continuam notificando.
- [ ] Desmarcar **Mostrar Permitir e Rejeitar na notificação** e confirmar que a notificação de autorização chega sem os botões.
- [ ] Marcar **Esconder o texto dos avisos na tela bloqueada** e provocar uma autorização: `adb shell dumpsys notification --noredact` mostra a notificação pública com **DSH** e **Toque para abrir o DSH.**, sem o texto sensível.
- [ ] Com a mesma opção ligada, terminar uma resposta: a versão pública do aviso de fim de turno continua genérica, sem o nome do chat.
- [ ] Desmarcar **Continuar avisando com o app em segundo plano**: a notificação fixa some e o app deixa de avisar minimizado.
- [ ] Com **Continuar avisando com o app em segundo plano** ligado e **Segundo plano só durante a tarefa** desligado, o serviço `NotifyService` fica ativo mesmo com o DSH parado.
- [ ] Ligar **Segundo plano só durante a tarefa**: com o DSH parado, o serviço para; ao aparecer `[data-chat-running]` ou um cartão de autorização, pergunta ou plano, o serviço inicia; ao terminar sem pendência, o serviço para e o aviso de fim de turno já foi postado.
- [ ] Desligar **Continuar avisando com o app em segundo plano**: a opção **Segundo plano só durante a tarefa** fica desabilitada e o serviço para.
- [ ] Negar a permissão: a tela avisa que as notificações estão bloqueadas e nada é notificado.
- [ ] `adb shell dumpsys notification --noredact | grep dev.markus.dsh` mostra os canais `dsh_atencao`, `dsh_mensagens` e `dsh_servico`.
- [ ] `adb forward tcp:9222 localabstract:webview_devtools_remote_<pid>` e o console da página mostra `[DSHNotify] pronto`.

## Compartilhamento e atalhos

- [ ] Abrir o cartão **Integrações** e conferir os interruptores de compartilhamento e atalho.
- [ ] Compartilhar texto do Chrome ou de outro app para o DSH com o app aberto: o texto aparece no campo de mensagem e não é enviado.
- [ ] Repetir com o app fechado: o texto aparece depois que o DSH carrega.
- [ ] Se o campo não aparecer, o texto é copiado e o aviso **Texto copiado. Cole no DSH.** aparece.
- [ ] Segurar o ícone do DSH: aparecem os atalhos **Recarregar o DSH** e **Configurar o DSH**.
- [ ] Tocar em **Recarregar o DSH** recarrega a página e tocar em **Configurar o DSH** abre a tela de configurações.
- [ ] Desligar **Receber texto compartilhado de outros apps** e conferir com `adb shell cmd package query-activities -a android.intent.action.SEND -t text/plain` que o DSH saiu da lista; religar devolve.
- [ ] Desligar o atalho **Recarregar** e conferir no toque longo do ícone que só **Configurar o DSH** aparece; religar devolve.

## Downloads nativos

- [ ] Em **Configurar > Integrações**, conferir **Downloads nativos do DSH** ligado por padrão.
- [ ] Com o módulo desligado, clicar em um link de download mantém o comportamento anterior de abrir fora.
- [ ] Ligar o módulo e baixar um arquivo HTTP do mesmo servidor do DSH: o arquivo aparece em `Downloads/DSH`, com nome e conteúdo corretos, e o gerenciador do Android mostra a notificação de conclusão.
- [ ] Arquivo apresentado no chat: tocar em **Baixar** no cartão (plugin `dsh-present-download`) e conferir o arquivo em `Downloads/DSH` com nome, inclusive com acento, e conteúdo corretos. O botão aparece mesmo sem área de trabalho no servidor.
- [ ] Baixar um arquivo `blob:` com `download="nome.txt"` na página: o arquivo aparece em `Downloads/DSH` com esse nome e o conteúdo correto.
- [ ] Baixar um arquivo `data:` com nome sugerido: o arquivo aparece em `Downloads/DSH` com nome seguro e extensão pelo tipo.
- [ ] Tentar baixar pela página um arquivo acima de 100 MB: o app avisa e não cria arquivo parcial.
- [ ] Fechar o app durante um download HTTP: o gerenciador do Android continua o download.
- [ ] Iniciar um download `blob:` ou `data:` grande e usar o app durante a cópia: a página continua respondendo e o aviso de arquivo salvo aparece ao terminar. Se a gravação falhar, aparece o aviso de falha do download.
- [ ] Fechar o app logo depois de finalizar um download `blob:` ou `data:`: a cópia em segundo plano termina e o fechamento não trava.

## Navegador no app

- [ ] Em **Configurar > Integrações**, conferir **Abrir links no navegador do app** ligado por padrão e desligar/religar sem recarregar o DSH.
- [ ] Tocar em **Navegador** no guia da barra lateral direita: o painel nativo já abre dentro do painel do DSH, com barra de endereço própria, sem painel vazio do DSH antes e sem tela separada; o cabeçalho de abas continua sendo o do DSH.
- [ ] No painel, digitar `https://www.rottentomatoes.com/m/gremlins` e carregar dentro do painel do DSH (não no iframe e não em tela separada).
- [ ] No painel: Voltar, Avançar e Recarregar funcionam; o voltar do sistema volta uma página no histórico do navegador e, sem histórico, segue a regra do DSH (fechar painel ou sair).
- [ ] Trocar para outra aba do painel direito e voltar à aba **Navegador**: a página continua onde estava. Abrir uma segunda aba Navegador mantém históricos separados, e fechar a aba encerra a sessão dela.
- [ ] Recolher e reabrir o painel direito: o painel nativo acompanha o encaixe, sem sobras nem deslocamento; rotacionar e abrir o teclado com o painel aberto mantém o encaixe, e os gestos de borda e a barra lateral nativa continuam funcionando.
- [ ] Link externo do chat com destino **Barra lateral no aplicativo**: abre dentro do painel do DSH, não em tela separada.
- [ ] O botão de abrir no navegador do sistema abre a mesma página fora do app.
- [ ] Link com `target=_blank` (ou `window.open`) carrega no mesmo painel.
- [ ] Digitar o endereço do servidor do DSH (primário, alternativo ou de outro perfil de acesso): o painel recusa com aviso e não carrega.
- [ ] Site com certificado inválido: a página não abre e aparece o erro de conexão segura.
- [ ] Sem internet: aparece o painel nativo de erro com **Tentar de novo**; ao voltar a conexão, recarregar funciona.
- [ ] Com o bloqueio do app ligado, a capa de bloqueio cobre o navegador ao abrir o app e ao voltar do fundo.
- [ ] Com **Abrir links no navegador do app** desligado, o painel Navegador volta ao comportamento anterior (iframe do DSH).
- [ ] Conferir no Xiaomi 14T (visual e toque) antes de declarar pronto no aparelho do usuário.
- [x] No Moto G52 (29/12/2026), build de depuração 1.3.0 instalada por cima: no painel **Navegador** do DSH, `https://www.rottentomatoes.com/m/gremlins` abriu a tela nativa do app com a página carregada (notas 87% e 78%); o Voltar do sistema retornou ao DSH e o painel mostrou o aviso **Aberto no navegador do app**.
- [x] No Moto G52 (29/12/2026), build de depuração 1.4.0 instalada por cima: tocar em **Navegador** abriu o painel nativo dentro do painel direito do DSH (cabeçalho de abas do DSH por cima, barra de endereço própria abaixo); `https://www.rottentomatoes.com/m/gremlins` carregou dentro do painel; trocar para a aba **Começar** escondeu o navegador e voltar à aba manteve a página carregada no mesmo lugar.

## Endereços alternativos, failover e diagnóstico

- [ ] Em **Configurar > Conta e recuperação**, abrir **Endereços alternativos** e conferir o endereço primário, o campo de várias linhas e a ajuda.
- [ ] Salvar uma linha inválida: a mensagem aponta a linha e o diálogo continua aberto.
- [ ] Salvar o endereço primário ou um repetido: a mensagem explica o problema e o diálogo continua aberto.
- [ ] Salvar lista válida: o diálogo fecha e o valor fica guardado; reabrir mostra os endereços salvos e **Restaurar padrões** não os apaga.
- [ ] Com **Trocar de endereço sozinho** desligado, colocar o primário fora do ar: o app mostra o erro e não usa os alternativos.
- [ ] Ligar **Trocar de endereço sozinho**, deixar o primário fora do ar e um alternativo funcionando: ao carregar ou tocar em **Tentar de novo**, o app testa os endereços e abre o alternativo sem limpar cookies nem trocar o primário salvo.
- [ ] Com todos os endereços fora do ar, o painel de erro aparece normalmente.
- [ ] Se o servidor responder 401 em um endereço, o app mostra o erro de credenciais e não continua testando os outros.
- [ ] Desligar **Trocar de endereço sozinho** enquanto está no alternativo: o app volta ao primário e não usa mais os alternativos.
- [ ] Abrir **Diagnóstico da conexão**: mostra versão do app, Android, WebView, endereço primário, alternativos, endereço ativo, módulos, rede e avisos, sem senha nem cookie.
- [ ] Tocar em **Testar conexão** no diagnóstico: mostra conectado com a versão do DSH ou o erro correspondente.
- [ ] Tocar em **Copiar**: o relatório vai para a área de transferência com o mesmo texto.
- [ ] Tocar em **Testar conexão** e fechar a tela em seguida: a tarefa é cancelada sem travar nem deixar a thread pendente.
- [ ] Em **Conta e recuperação**, conferir **Compatibilidade com WebView antiga** ligada por padrão; desligar e religar o módulo não quebra a página.

## Segurança

- [ ] Sem bloqueio de tela configurado no aparelho, a opção **Pedir desbloqueio ao abrir o app** aparece desabilitada com o texto para configurar uma senha.
- [ ] Com PIN ou senha configurados no aparelho, marcar a opção, fechar e abrir o app: o desbloqueio é pedido antes de mostrar o DSH.
- [ ] Sair para a tela inicial e voltar em menos de 60 segundos: o app não pede desbloqueio.
- [ ] Sair para a tela inicial, esperar mais de 60 segundos e voltar: o app pede desbloqueio.
- [ ] Trocar **Quando pedir o bloqueio** para **Imediatamente ao sair** e confirmar que voltar de segundo plano já pede desbloqueio.
- [ ] Trocar para **Somente ao abrir** e confirmar que sair e voltar não pede desbloqueio, mas abrir o app de novo pede.
- [ ] Cancelar o desbloqueio: o app fecha sem mostrar a conversa.
- [ ] Com o bloqueio ativo e o app bloqueado, tocar na notificação de atualização abre Configurar somente depois do desbloqueio; no app frio ou após o timeout de fundo, nenhum conteúdo aparece antes.
- [ ] Com o bloqueio ativo e o app bloqueado, abrir Configurar, Credenciais e Diagnóstico pede desbloqueio antes de mostrar a tela; os campos de Credenciais não aparecem preenchidos antes da autenticação.
- [ ] Com o app já desbloqueado, navegar entre Configurar, Credenciais e Diagnóstico não pede desbloqueio de novo.
- [ ] Cancelar o desbloqueio em Configurar, Credenciais ou Diagnóstico encerra a tarefa sem mostrar a tela anterior.
- [ ] No primeiro uso, sem endereço configurado, Credenciais abre sem pedido de desbloqueio.
- [ ] Com biometria cadastrada, o pedido único permite usar biometria ou a senha do aparelho.
- [ ] Fechar o pedido por erro ou cancelamento do sistema mantém a tela de bloqueio aberta e o botão **Desbloquear** reabre o pedido; cancelar pelo usuário encerra o app sem mostrar a tela anterior.
- [ ] Desmarcar a opção e confirmar que o app volta a abrir sem pedir desbloqueio.
- [ ] Ao terminar o teste em aparelho de desenvolvimento, remover o PIN temporário do aparelho.

## Atualização

- [ ] Na lista inicial de **Configurar**, depois das sete seções, tocar em **Verificar atualização**.
- [ ] Com a versão instalada igual à release mais nova, aparece o aviso de que o app já está atualizado.
- [ ] Com uma release mais nova publicada, aparece o diálogo com a versão e o botão **Baixar e instalar**.
- [ ] Tocar em **Baixar e instalar** mostra a barra de progresso.
- [ ] Ao terminar, o instalador do Android abre com o APK.
- [ ] Na primeira vez, o Android pede para permitir instalar apps desconhecidos para o DSH; negar cancela a instalação e avisar que a permissão é necessária.
- [ ] Permitir e confirmar a instalação; reabrir o app e conferir a versão nova no rodapé de Configurar.
- [ ] Tocar de novo em **Verificar atualização** e confirmar que agora está atualizado.
- [ ] Sem internet ou com erro do GitHub, aparece a mensagem de falha e a opção **Abrir no navegador**.
- [ ] Cancelar o download remove o arquivo parcial.
- [ ] Credenciais e configurações continuam iguais depois da atualização.
- [ ] Em **Configurar > Conta e recuperação**, conferir o novo interruptor **Avisar no Android quando houver atualização** ligado por padrão, abaixo de **Banner de atualização nas configurações** e acima de **Verificar atualização**.
- [ ] Com uma versão instalada antiga e uma release mais nova publicada, abrir o app: a notificação do Android **Atualização disponível** aparece com a versão nova; tocar nela abre **Configurar** com o banner de atualização.
- [ ] Fechar a notificação e reabrir o app com a mesma versão pendente: a notificação não volta. Quando surgir outra versão, ela aparece de novo.
- [ ] Desligar **Avisar no Android quando houver atualização**: a notificação some e não volta ao abrir; a bolinha e o banner continuam. Religar com a atualização ainda pendente faz a notificação aparecer de novo.
- [ ] Desligar **Notificações de atualização**: a notificação some, o interruptor de aviso no Android fica desabilitado e a verificação para; religar preserva o valor do filho.
- [ ] Reabrir o app menos de 12 horas depois da última verificação: nenhuma nova consulta ao GitHub é feita, inclusive ao voltar de Configurar.
- [ ] Deixar o app aberto por 12 horas ou reabri-lo depois de mais de 12 horas: a verificação automática roda de novo.
- [ ] Tocar em **Verificar atualização** dentro do intervalo de 12 horas continua fazendo a verificação manual normalmente.
- [ ] Com as notificações do app bloqueadas nas configurações do Android, a notificação de atualização não aparece; a bolinha e o banner continuam.
- [ ] Instalar um APK de versão igual ou superior à pendente e abrir o app: notificação, bolinha e banner somem sem nova checagem.
- [ ] Salvar um perfil com **Avisar no Android quando houver atualização** desligado, mudar o interruptor e aplicar o perfil: o valor volta. **Restaurar padrões** religa o interruptor.
- [ ] Em **Conta e recuperação**, conferir **Reconectar sozinho** e **Recuperar o WebView sozinho** desligados por padrão.
- [ ] Ligar **Reconectar sozinho**: derrubar a conexão, abrir o painel de erro e devolver a conexão antes da próxima tentativa; a página volta a carregar sem toque, com espera crescente entre tentativas. Em segundo plano, o app não fica tentando; desligar o módulo cancela tentativas.
- [ ] Ligar **Recuperar o WebView sozinho** e provocar um crash do renderer: a interface é recriada e a página volta a carregar sozinha; quatro crashes em 60 segundos param no painel de erro e **Tentar de novo** libera o limite. Desligado, o painel de erro continua sendo o comportamento padrão.

## Toque

- [ ] A barra lateral flutua sobre o DSH e não diminui a largura do navegador.
- [ ] Esconder e mostrar a barra não redimensiona o navegador.
- [ ] Com a barra visível, o botão **Abrir barra lateral direita** do DSH fica coberto; esconder a barra libera o botão.
- [ ] **Modo toque** ligado aumenta os botões do cabeçalho (36 px), do composer (44 px), do campo de texto (48 px) e da barra direita (36 px); desligado volta ao tamanho padrão.
- [ ] Com o modo toque ligado, o título do chat fica na mesma altura dos botões do cabeçalho, tanto o menu à esquerda quanto os ícones à direita.
- [ ] Com o navegador embutido aberto e o modo toque ligado, o X de fechar a aba fica dentro da aba e alinhado ao título; os demais botões da barra direita continuam com 36 px.
- [ ] **Tamanho do texto do DSH** em Normal, Grande e Muito grande muda o chat sem estourar o layout.
- [ ] Com o teclado aberto e a barra visível, a barra cabe na altura restante e o composer fica acima do teclado.
- [ ] Com a barra direita do DSH aberta, os botões de Dividir, Sair da tela cheia e Recolher ficam tocáveis e a barra abre em tela cheia.
- [ ] Com a conversa rolada até o fim e o modo toque ligado, a última mensagem fica acima do composer.

## Barra lateral

- [ ] A barra fica centrada, com o comprimento da largura da tela.
- [ ] A seta esconde; a alça mostra.
- [ ] Em **Configurar > Barra lateral**, **Arrastar a barra para abrir e fechar** vem desligado por padrão. Com ele desligado, tocar na seta esconde a barra e tocar na alça mostra; deslizar a barra, um botão, a seta ou a alça para o lado não esconde nem mostra a barra nem abre o painel direito do DSH.
- [ ] Ligar **Arrastar a barra para abrir e fechar**: deslizar a barra, um botão ou a seta para o lado esconde a barra; com a barra oculta, arrastar a alça mostra a barra. Deslizar para dentro na barra ou na seta não abre o painel do DSH.
- [ ] Desligar de novo sem reiniciar o app: tocar continua abrindo e fechando, e arrastar volta a ser ignorado.
- [ ] Segurar um ícone por meio segundo e arrastar continua reordenando os ícones com a opção desligada e com a opção ligada.
- [ ] A alça de abrir, com a barra oculta, tem fundo transparente.
- [ ] A alça que mostra a barra tem 64 dp de desenho e 112 dp de altura de toque: arrastar começando um pouco acima ou abaixo da seta mostra a barra quando o deslize está ligado (e não faz nada quando desligado), sem abrir o painel direito do DSH; deslizar na borda mais longe da alça continua abrindo o painel.
- [ ] Com **Seta da barra oculta com fundo transparente** desligado, a alça mostra o fundo arredondado de 64 dp de altura, sem esticar para 112 dp.
- [ ] Segurar o recarregar, o silenciar e a engrenagem por meio segundo e arrastar muda a ordem.
- [ ] A ordem continua igual depois de fechar e abrir o app.
- [ ] Com 4 atalhos, arrastar a engrenagem para o 4º slot deixa o 3º vazio, formando Recarregar, Mudo, vazio e Configurações.
- [ ] Arrastar a engrenagem de volta para o 3º slot funciona com a mesma facilidade, e o 4º fica vazio.
- [ ] A ordem com o espaço vazio continua igual depois de fechar e abrir o app.
- [ ] Os toques continuam funcionando depois do arrasto.
- [ ] Tocar nos botões da barra lateral mostra o efeito visual nativo de toque (ripple).
- [ ] O botão de recarregar recarrega.
- [ ] O botão de silenciar alterna o som e o ícone.
- [ ] A engrenagem abre **Configurar**.

## Painéis do DSH pelo arrasto

- [ ] Em **Configurar > Tela e gestos**, o interruptor **Arrasto das bordas para abrir painéis do DSH** vem ligado e o resumo do cartão mostra **Borda: sim**.
- [ ] Com os dois painéis fechados, deslizar da borda esquerda para a direita abre o painel esquerdo do DSH.
- [ ] Deslizar da borda direita para a esquerda abre o painel direito do DSH.
- [ ] O painel abre durante o arrasto, antes de soltar o dedo; soltar depois não fecha nem alterna o painel que já abriu.
- [ ] Os dois gestos funcionam no alto, no meio e embaixo, não só nos botões do cabeçalho.
- [ ] Com o painel esquerdo aberto, arrastar o painel em direção à borda esquerda fecha. Com o painel direito aberto, arrastar em direção à borda direita fecha.
- [ ] Com um painel aberto e uma tabela ou bloco mais largo que a tela, arrastar horizontalmente sobre esse conteúdo, inclusive do centro até a borda, rola o conteúdo e não fecha o painel.
- [ ] Logo depois de abrir um painel sobre uma tabela larga, arrastar horizontalmente de imediato continua rolando a tabela, sem fechar o painel por engano.
- [ ] O fechamento também começa durante o arrasto para a borda, antes de soltar o dedo.
- [ ] O painel aberto pelo botão do próprio DSH também fecha pelo arrasto.
- [ ] Com um painel já aberto, o gesto de abrir não alterna nem fecha o painel; fechar é arrastando para a borda.
- [ ] Começar perto das bordas e rolar para cima ou para baixo continua rolando o chat, sem abrir nem fechar painel.
- [ ] Tocar em links e botões perto das bordas continua funcionando.
- [ ] A seta da barra nativa e a alça que abre a barra continuam com o comportamento antigo. Tocar ou arrastar na área da alça que mostra a barra só mostra a barra, sem abrir nem fechar painel do DSH.
- [ ] Ligar **Voltar fecha painéis do DSH** em **Tela e gestos**: com o painel esquerdo aberto, o botão voltar fecha o painel sem recarregar nem sair; o mesmo para o direito; com os painéis fechados, o voltar volta no WebView e, sem histórico, pede o segundo toque para sair.
- [ ] Com **Voltar fecha painéis do DSH** ligado e a barra nativa oculta, abrir o painel esquerdo e voltar: o painel fecha e a barra continua oculta; voltar de novo navega no WebView ou pede o segundo toque para sair, sem mostrar a barra nativa. Repetir com o painel direito.
- [ ] Desligar **Voltar fecha painéis do DSH**: o botão voltar mantém o comportamento anterior, exceto com um chat aberto na barra lateral direita, que continua fechando pelo voltar.
- [ ] A barra e a seta nativas não abrem o painel do DSH pelo arrasto; os painéis abrem e fecham pelas bordas da tela fora da barra ou pelos botões do próprio DSH.
- [ ] Desligar o interruptor em **Tela e gestos** impede abrir e fechar painéis pelas bordas; a seta e a alça continuam funcionando.
- [ ] Religar o interruptor, sair de Configurar e abrir o app de novo: o gesto volta a funcionar e o valor fica salvo.
- [ ] Pedir para conferir no Xiaomi 14T se a faixa é confortável e se a navegação por gestos do sistema não atrapalha.
- [ ] Com muitos workspaces no painel esquerdo, rolar até o fim: a lista inteira desce até a última conversa e o último workspace, sem parar no meio nem precisar de uma rolagem separada dentro da lista.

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

## Revisão interna 0.26.0

- [ ] Abrir o app e confirmar que a página do DSH carrega e a barra lateral aparece.
- [ ] Abrir Configurar pelo ícone da barra e voltar; conferir que a página não recarrega.
- [ ] Alterar o tamanho do texto em Configurar e confirmar que o DSH atrás recebe a mudança sem recarregar.
- [ ] Arrastar um ícone da barra para outro slot e conferir que a ordem continua salva depois de reabrir o app.
- [ ] Iniciar um download blob grande, fechar o app durante a cópia e confirmar que o fechamento não trava.
- [ ] Com failover ligado, remover o endereço alternativo em uso: o app deve voltar ao primário.
- [ ] Pedir confirmação no Xiaomi 14T sobre o teclado, a barra lateral e o arrasto dos ícones.

## Tela cheia e botão na barra

- [ ] Em **Configurar > Tela e gestos**, ligar **Tela cheia**: a barra de notificações e a barra de navegação somem e o DSH ocupa a tela inteira.
- [ ] Conferir que não sobra uma borda preta no topo, no lugar da barra de notificações, nem no aparelho com recorte de câmera.
- [ ] Na primeira vez, o Android mostra o aviso **Visualização em tela cheia** com **Entendi**; depois disso as barras ficam ocultas.
- [ ] Deslizar da borda de cima para baixo mostra as barras por alguns instantes e elas somem de novo.
- [ ] Com as barras aparecendo por um instante, a página não muda de tamanho nem dá salto visual. Conferir no Moto com `dumpsys activity top` que o `EdgeSwipeLayout` continua com a altura da tela inteira.
- [ ] No modo normal (tela cheia desligada), o teclado também sobe o compositor e o conteúdo respeita as barras de status e navegação.
- [ ] Abrir o teclado em tela cheia: o composer fica acima do teclado e o Android mostra a barra de navegação enquanto o teclado está aberto; ao fechar o teclado, a tela cheia volta.
- [ ] Em **Configurar > Barra lateral**, ligar **Mostrar botão de tela cheia na barra**: o ícone aparece na barra lateral e pode ser arrastado para outro slot.
- [ ] Tocar no ícone alterna entre tela cheia e normal, troca o desenho do ícone e mostra a descrição certa.
- [ ] Fechar e abrir o app com a tela cheia ligada: o ícone já aparece como **Sair da tela cheia**.
- [ ] Desligar o módulo **Tela cheia** em Tela e gestos: as barras voltam e o ícone da barra passa a mostrar o desenho de entrar em tela cheia.
- [ ] Arrastar da borda esquerda começando a uns 100 px do limite: o painel esquerdo abre (a faixa agora tem 48 dp).

## Revisão 0.31.0

- [ ] Em **Diagnóstico da conexão**, com o Tailscale ligado, aparece **VPN/Tailscale: ativa**; ao desligar o Tailscale e recarregar o diagnóstico, aparece **VPN/Tailscale: desligada**.
- [ ] Desligar o Wi-Fi e os dados móveis: o painel de erro fala em falta de internet e esconde **Abrir Tailscale**.
- [ ] Com internet funcionando mas sem VPN/Tailscale, o painel de erro fala que o Tailscale pode estar desligado e mantém **Abrir Tailscale**.
- [ ] Com **Reconectar sozinho** ligado e o painel de erro visível, subir o Tailscale: a tentativa acontece em cerca de 0,3 s, sem esperar o intervalo crescente.
- [ ] Com o DSH emitindo uma resposta longa, os avisos e o botão de voz continuam aparecendo sem piscar ou redesenhar a cada token.
- [ ] Baixar um blob grande (por exemplo, acima de 20 MB) em **Downloads nativos** e confirmar que o arquivo chega íntegro e o app não converte o arquivo inteiro de uma vez.
- [ ] Em Android 15/16, o gesto de voltar do sistema e o arrasto das bordas do DSH continuam funcionando nas laterais; o gesto não é roubado pelo sistema na faixa dos painéis.
- [ ] Ocultar o monitoramento em segundo plano pelo limite do sistema (ou simular o timeout em Android 15/16): aparece a notificação **Monitoramento em segundo plano encerrado** e tocar nela reabre o app; ao voltar, o estado do serviço não fica preso como ligado.
- [ ] Tema claro e escuro: a alça de mostrar a barra aparece legível sobre a página, com fundo semitransparente e ícone contrastante, sem tint branco fixo.
- [ ] Atualizar da 0.30.0 para a 0.31.0 sem limpar dados: o app continua autenticando sem pedir a senha de novo; em `run-as dev.markus.dsh cat shared_prefs/dsh.xml`, a chave `pass` começa com `v1:`.
- [ ] Salvar novas credenciais: a chave `pass` continua com prefixo `v1:` e o login funciona.
- [ ] Receber aviso de pergunta, plano ou fim de resposta com **Ações rápidas** ligadas: a notificação oferece **Responder**; enviar a resposta insere o texto no compositor e envia a mensagem.
- [ ] Com o app vivo mas a página em erro ou o WebView sem o botão de envio, a resposta rápida mostra **Não foi possível responder** em vez de fingir sucesso.
- [ ] Se a página ainda não carregou ou o app está aguardando desbloqueio, a resposta rápida fica pendente e é aplicada assim que o DSH abre; com o app fechado, destruído ou o WebView morto, a notificação mostra **Não foi possível responder** e o texto não fica guardado só na memória.
- [ ] Compartilhar um link com assunto igual ao início do texto: o assunto não aparece duplicado no compositor.
- [ ] Compartilhar uma imagem, um PDF e um documento comum: cada arquivo aparece anexado no compositor do DSH; testar também vários arquivos de uma vez.
- [ ] Tentar compartilhar arquivo acima do limite de 50 MB ou mais de 10 arquivos: aparece o aviso apropriado e nada quebra.
- [ ] Depois de anexar, o diretório temporário `cache/share_inbox` é limpo; fechar o app durante um compartilhamento também limpa os temporários.
- [ ] Ligar **Mostrar seletor de servidores na barra**: o ícone aparece e pode ser arrastado; tocar mostra primário e alternativos com o ativo marcado e, ao escolher outro, a página recarrega no endereço selecionado.
- [ ] Com **Trocar de endereço sozinho** ligado, ao cair para um alternativo aparece um aviso com o host escolhido.
- [ ] Toque longo em um link: menu com **Copiar link** e **Abrir no navegador**. Toque longo em imagem: acrescenta **Baixar imagem** e o arquivo vai para `Downloads/DSH` respeitando o módulo de downloads.
- [ ] Toque longo em texto comum não é capturado: a seleção normal de texto e os menus do DSH continuam funcionando.
- [ ] Com **Vibração leve em gestos e respostas** ligado, abrir/fechar painéis e o fim de um turno dão retorno háptico curto; desligado, não vibram.
- [ ] Adicionar o bloco **Abrir DSH** nas Configurações Rápidas: ele mostra **Sessão ativa** quando o monitoramento/sessão está ativo e abre o app ao tocar, inclusive em Android 13/14 no caminho de reserva.
- [ ] Ligar os atalhos **Ditar para o DSH** e **Nova conversa** no ícone: Ditar abre o reconhecimento de voz quando a página carrega; Nova conversa abre o painel lateral e aciona a nova sessão.
- [ ] Em **Configurar**, **Exportar perfis** gera `dsh-perfis.txt`; abrir o arquivo e confirmar que não há endereço, usuário, senha nem chaves de segurança.
- [ ] **Importar perfis** com nomes e configurações repetidos, nomes longos e mais perfis que o limite: o toast mostra quantos entraram e quantos foram ignorados, conflitos de nome são renomeados e os perfis válidos aparecem na lista.
- [ ] Importar perfis em um aparelho com 20 perfis salvos: nenhum novo entra e o resumo mostra todos como ignorados.

## Revisão 0.32.0

- [ ] Em **Configurar > Conta e recuperação**, conferir **Notificações de atualização** e **Banner de atualização nas configurações** ligados por padrão, logo acima de **Verificar atualização**.
- [ ] Com uma atualização pendente e a barra lateral ligada, a bolinha azul aparece no canto superior direito da engrenagem no slot atual; arrastar a engrenagem para outro slot mantém a bolinha escondida durante o arrasto e a recoloca no destino.
- [ ] Ocultar a barra lateral esconde a bolinha; com o módulo **Barra lateral** desligado, a bolinha aparece no canto superior direito do botão flutuante de configurações.
- [ ] Tema claro e escuro: a bolinha mantém preenchimento azul e borda contrastante; o banner de Configurar fica azul claro com texto escuro no claro e azul escuro com texto claro no escuro.
- [ ] O banner aparece no topo de Configurar acima do título e dos perfis, com título, versão, **Atualizar** e o botão de fechar de 48 dp.
- [ ] Tocar em fechar esconde o banner na hora e mantém a bolinha; reabrir Configurar não mostra o mesmo banner. Quando surgir uma versão mais nova que a descartada, o banner volta.
- [ ] Com o banner aberto, tocar em **Atualizar** abre o diálogo de atualização sem buscar o GitHub de novo quando o release ainda está em memória; depois de matar e reabrir o app, o mesmo toque cai na verificação manual.
- [ ] Desligar **Banner de atualização nas configurações** esconde só o banner e mantém a bolinha; desligar **Notificações de atualização** esconde bolinha e banner, desabilita o interruptor filho e cancela a checagem silenciosa pendente. Religar preserva o valor do filho.
- [ ] Com a verificação manual ou silenciosa encontrando versão nova, bolinha e banner atualizam juntos. Em falha de rede, a verificação silenciosa não mostra erro nem avança o horário da última checagem.
- [ ] Salvar um perfil com os dois módulos desligados, mudar os interruptores e aplicar o perfil: os dois valores voltam. **Restaurar padrões** religa os dois e preserva o estado de atualização próprio.
- [ ] Instalar um APK de versão igual ou superior à pendente e reabrir: bolinha e banner somem sem nova checagem.

## Revisão 0.32.1

- [ ] Esconder a barra lateral nativa pela seta ou pelo gesto e, com o DSH aberto, pressionar o botão voltar: o app não reabre a barra. Ele volta no histórico do WebView ou, sem histórico, sai.
- [ ] Abrir o app com a barra nativa já oculta e pressionar voltar: a barra continua oculta.
- [ ] Com **Voltar fecha painéis do DSH** ligado, abrir um painel do DSH, ocultar a barra nativa e voltar: o painel do DSH fecha primeiro e a barra nativa continua oculta; o voltar seguinte navega no WebView ou sai.
- [ ] Mostrar a barra nativa somente pela seta, pela alça ou pelo gesto de deslizar a alça.
- [ ] Com a barra nativa visível e pressionar voltar: a barra não é afetada e o voltar segue o histórico do WebView ou sai.

## Revisão 0.33.0

- [ ] Em **Configurar > Barra lateral**, conferir **Seta da barra oculta com fundo transparente** ligada por padrão.
- [ ] Esconder a barra lateral pela seta ou pelo gesto: a alça de mostrar a barra fica só com o ícone, sem o fundo arredondado, nos temas claro e escuro.
- [ ] Desligar a opção com Configurar aberto e voltar ao DSH: a alça volta a mostrar o fundo arredondado semitransparente; religar deixa o fundo transparente de novo, sem recarregar a página.
- [ ] Salvar um perfil com a opção desligada, ligar a opção e aplicar o perfil: o valor desligado volta. **Restaurar padrões** religa a opção.
- [ ] Com a barra visível, a alça não aparece; a seta de ocultar continua na barra e os toques e gestos da alça continuam funcionando.

## Revisão 0.33.1

- [ ] Em **Painel da sessão**, abrir um subagente e pressionar o voltar do Android: o app continua aberto e mostra a conversa mãe.
- [ ] Na conversa mãe, sem histórico do WebView nem painel aberto, pressionar o voltar segue o comportamento anterior e fecha o app.
- [ ] Em **Plug-ins**, abrir a página de configuração de um plugin (por exemplo, **Subagente** ou **Flashcards**) e pressionar o voltar do Android: o app continua aberto e volta para a lista de plugins.
- [ ] Com **Voltar fecha painéis do DSH** ligado e um painel lateral aberto dentro de um subagente ou página de plugin, o primeiro voltar fecha o painel e o seguinte usa o voltar interno do DSH.
- [ ] No tema claro e escuro, os botões de voltar do DSH continuam visíveis e tocáveis depois da correção.

## Revisão 0.35.0

- [ ] A tela **Configurar** usa Material 3, com `MaterialSwitch` e escolhas em diálogo de opção única em linha clicável (desde 0.56.0; antes eram `Switch` e `Spinner` nativos).
- [ ] Tema claro e escuro: contraste bom, barras corretas e alvos de 48 dp.
- [ ] O acordeão anima, mantém um cartão aberto e preserva estado ao recriar.
- [ ] Tema forçado vence o modo noturno do sistema nos dois sentidos.
- [ ] Diálogos de perfil, endereços e restaurar padrões usam o tema Material.
- [ ] Banner de atualização no topo, com fechar de 48 dp, em claro e escuro.
- [ ] Inglês, português, espanhol e chinês sem textos cortados.
- [ ] Barra lateral, MainActivity e WebView iguais; engrenagem abre Configurar.
- [ ] Conferir no Moto G52 e pedir conferência visual no Xiaomi 14T.

## Revisão 0.37.1

- [ ] Abrir a barra lateral esquerda do DSH, tocar em **Ações de sessão** de uma conversa de teste, tocar em **Excluir sessão** e confirmar que o popup de confirmação aparece na frente da barra lateral, com título e botões visíveis e tocáveis.
- [ ] Fechar o popup por **Cancelar** ou pelo X sem confirmar a exclusão e conferir que a conversa continua na lista.
- [ ] Conferir que a lista de workspaces do painel esquerdo continua rolando normalmente com muitos itens.

## Revisão 0.37.2

- [ ] Com **Shell mobile** ligado, abrir um cartão de pergunta do chat com opções e descrições longas: o texto das opções usa a largura do cartão e quebra em várias linhas, sem corte na direita.
- [ ] Conferir que os botões do cartão de pergunta continuam tocáveis e que os textos dos menus de gatilho do compositor continuam legíveis.

## Revisão 0.37.3

- [ ] Com **Arrastar a barra para abrir e fechar** ligado e a barra oculta, conferir que a seta fica afastada da borda (pelo menos 28 dp) e que arrastar essa seta para dentro abre a barra.
- [ ] Tocar na seta oculta continua abrindo a barra.
- [ ] Com a barra visível, arrastar a seta que a esconde para dentro e para fora esconde a barra; tocar na seta continua escondendo.
- [ ] Arrastar o fundo da barra para fora esconde a barra; arrastar para dentro não a esconde.
- [ ] Com a opção desligada, a seta volta para a borda; arrastar a seta ou a barra não abre nem esconde; tocar na seta ainda abre e fecha.
- [ ] Repetir com a barra à esquerda e à direita e depois de girar a tela.
- [ ] Pedir ao usuário do Poco X7 Pro para confirmar que, com a opção ligada, arrastar a seta abre e fecha a barra. O `input swipe` do ADB pode não reproduzir o gesto de voltar do HyperOS, então essa confirmação é obrigatória.

## Revisão 0.37.4

- [ ] Com a barra oculta e a opção de arrasto ligada, a seta fica junto à borda como antes, com o ícone a 24 dp da borda, e a área de toque cobre 48 dp de largura a partir da borda.
- [ ] Puxar a seta começando bem na borda abre a barra lateral nativa e não abre o painel direito do DSH.
- [ ] Repetir com a barra à esquerda.
- [ ] Com a opção desligada, puxar a seta não abre a barra nem o painel do DSH; tocar na seta abre.
- [ ] Com o fundo da seta ligado, o fundo arredondado continua com 36 dp de largura e 64 dp de altura visual.
- [ ] Puxar a borda fora da altura da seta, por exemplo no terço superior, continua abrindo o painel direito do DSH.
- [ ] Arrastar a seta que fecha a barra para dentro e para fora esconde a barra.
- [ ] Pedir confirmação no Poco X7 Pro, que usa navegação por 3 botões, de que a seta voltou para junto da borda, que puxar a seta abre a barra nativa e que o painel direito do DSH não abre por engano.

## Revisão 0.38.0

- [ ] Em **Painel da sessão**, abrir um subagente e pressionar o voltar do Android: o app continua aberto e mostra a conversa mãe.
- [ ] Abrir um chat de subagente na barra lateral direita (pelo botão de setinha do subagente) e, com **Voltar fecha painéis do DSH** desligado, pressionar o voltar do Android: o painel direito fecha e o chat principal aparece, sem fechar o app.
- [ ] Com **Voltar fecha painéis do DSH** desligado, deixar o painel esquerdo aberto e um chat aberto na barra lateral direita ao mesmo tempo: o primeiro voltar fecha o painel esquerdo e o segundo fecha o painel direito, sem sair do app.
- [ ] Na conversa principal, sem histórico do WebView nem painel aberto, pressionar voltar uma vez: aparece na parte de baixo o aviso **Aperte Voltar mais uma vez para sair** e o app continua aberto. Pressionar de novo em menos de 2 segundos: o app fecha.
- [ ] Esperar mais de 2 segundos depois do aviso e pressionar voltar de novo: o aviso aparece outra vez e o app não fecha.
- [ ] Com um painel do DSH aberto ou dentro de um subagente, o primeiro voltar faz a ação do chat, como fechar o painel ou voltar para a conversa mãe, sem mostrar o aviso de saída.
- [ ] Desligar **Voltar duas vezes para sair** em **Configurar > Tela e gestos**: na conversa principal, sem histórico nem painel aberto, um toque em voltar fecha o app na hora, sem aviso. Religar e conferir que o aviso volta.
- [ ] Conferir o aviso e o interruptor em inglês, português, espanhol e chinês.

## Revisão 0.38.2

- [ ] Com a página começada silenciada, tocar um áudio comum e um áudio de WebAudio, desmutar pela barra e confirmar que o som começa ou volta; mutar e desmutar de novo continua alternando o mesmo áudio sem recarregar.
- [ ] Abrir um áudio de WebAudio com a página já desmutada, depois mutar pela barra: o som para; desmutar restaura.
- [ ] Com PIN ou biometria cadastrados, abrir o bloqueio do app: o mesmo pedido aceita biometria ou a senha do aparelho, sem botão separado de senha.
- [ ] Fechar o pedido de desbloqueio por erro ou cancelamento do sistema e tocar em **Desbloquear**: o pedido reabre; cancelar pelo usuário encerra o app sem revelar a tela anterior.
- [ ] Durante uma resposta longa em streaming, abrir e fechar os painéis do DSH e rolar uma tabela horizontal: os gestos continuam respondendo e a página não recalcula o layout a cada trecho recebido.
- [ ] Com **Reconectar sozinho** ligado e o painel de erro visível, ir para segundo plano e voltar com Wi-Fi e Tailscale ativos: a tentativa não acontece duas vezes e a espera crescente não é zerada.
- [ ] Ainda com o painel de erro visível, desligar e religar a rede ou o Tailscale: ocorre uma única tentativa de reconexão depois de cerca de 0,3 s.
- [ ] Em um servidor sem Basic Auth, deixar usuário e senha em branco e tocar em **Testar conexão** nas Credenciais e no Diagnóstico: o teste não recebe 401 por cabeçalho de autorização vazio; com usuário ou senha preenchidos, a autenticação continua funcionando.
- [ ] Responder rapidamente a uma notificação com o app fechado ou o WebView morto: a notificação **Não foi possível responder** aparece em vez de a resposta ficar só na memória.
- [ ] Com o app aguardando desbloqueio, responder a uma notificação e desbloquear em seguida: a resposta é aplicada quando o DSH abre.
- [ ] Conferir que as respostas rápidas para pergunta, plano e fim de resposta continuam funcionando com o app vivo.

## Revisão 0.38.3

- [ ] Com **Tela cheia** ligada, conferir que os controles do topo do DSH não ficam atrás da câmera frontal e que deslizar a borda para mostrar as barras não redimensiona nem desloca a página.
- [ ] Compartilhar um vídeo ou áudio pelo menu do Android: o DSH não aparece como destino. Compartilhar uma ou várias imagens, PDFs ou documentos: o DSH continua aparecendo e recebendo os arquivos.
- [ ] Com **Verificar atualização**, confirmar que a versão instalada igual à release mostra que está atualizada e que uma versão mais nova escolhe o APK compatível com a build (debug em debug, release em release).
- [ ] Cancelar a verificação ou o download de atualização logo ao começar: não aparece erro e não sobra APK parcial em `cache/updates`.
- [ ] Com **Downloads nativos do DSH** ligado, baixar um arquivo `blob:` ou `data:` e confirmar que ele salva em `Downloads/DSH`; forçar o fechamento do app durante o download e, ao reabrir, conferir que `cache/downloads` não mantém arquivos `*.tmp`.
- [ ] Abrir e fechar Configurar e retomar o app algumas vezes: modo toque, Shell mobile, avisos e scripts continuam aplicados na página aberta.
- [ ] Conferir o changelog da 0.38.3 nos quatro idiomas.

## Revisão 0.38.4

- [ ] Com o bloqueio do app ligado em **Imediato** e a tela desbloqueada, trocar o tema, aplicar um perfil e restaurar padrões em **Configurar**: o pedido de biometria ou senha não aparece no meio da ação e, depois de recriar a tela, o app continua desbloqueado.
- [ ] Com **Avisos em segundo plano** ligado e o serviço ativo, trocar o tema em **Configurar**: a notificação fixa do serviço continua e `dumpsys activity services dev.markus.dsh/.notifications.NotifyService` mostra o serviço rodando depois da recriação.
- [ ] Com **Downloads nativos do DSH** ligado, tocar e segurar uma imagem embutida com endereço `blob:` e outra com endereço `data:` e escolher **Baixar imagem**: as duas salvam em `Downloads/DSH` com a extensão correta para o tipo real da imagem.
- [ ] Segurar uma imagem com endereço que não seja HTTP, `blob:` ou `data:` e escolher **Baixar imagem**: aparece o aviso de falha do download sem criar arquivo.
- [ ] Com o painel de erro de rede aberto, confirmar que ele continua visível e que a página não recebe os scripts do app nem fica marcada como carregada.
- [ ] Em um aparelho Android 14 ou mais novo que impeça o início do serviço em primeiro plano, abrir o app com **Avisos em segundo plano** ligado: o estado do serviço fica desligado e o WebView pausa ao ir para segundo plano, sem manter o app acordado por engano.
- [ ] Em **Configurar**, abrir e fechar os cartões sem tocar em nenhum seletor: não há aplicação de configuração nem recriação da tela. Trocar tema, posição, altura, animação, tamanho do texto e tempo de bloqueio: cada opção só é gravada quando o valor muda.
- [ ] Importar um arquivo de perfis com um perfil igual ao **Padrão** e outro diferente: o perfil padrão entra como ignorado e só o diferente é criado.
- [ ] Arrastar um ícone da barra lateral para outro slot e abrir e fechar um perfil que só muda a ordem: a ordem salva é respeitada sem redesenhar a barra de forma extra.
- [ ] Com a barra lateral aparecendo ou sumindo, abrir e fechar o teclado: uma animação não interrompe a outra e a barra termina no estado correto, visível ou oculta.
- [ ] Conferir o changelog da 0.38.4 nos quatro idiomas.

## Revisão 0.38.5

- [ ] Durante uma resposta longa em streaming, rolar o chat, abrir e fechar painéis, alternar o mudo e usar o botão de voz: a página continua responsiva e o comportamento visível de mudo, voz, painéis, voltar e avisos não muda.
- [ ] Com o botão de voz já visível e a opção ligada, confirmar durante streaming que ele continua aparecendo e respondendo sem atraso perceptível; desligar e religar a opção em **Configurar** faz o botão sumir e voltar.
- [ ] Com os painéis do DSH fechados, tocar e arrastar na página não cruza chamadas desnecessárias de conteúdo horizontal; com um painel aberto, deslizar uma tabela horizontal continua rolando a tabela sem fechar o painel.
- [ ] Abrir e fechar painéis e o chat de subagente durante streaming: o estado dos painéis, o botão voltar e as notificações continuam chegando normalmente.
- [ ] Sair da página ou recarregar durante uma resposta em streaming: não ficam timers nem observadores pendentes atrapalhando a próxima carga.
- [ ] Conferir o changelog da 0.38.5 nos quatro idiomas.

## Revisão 0.38.6

- [ ] Em Android 15 ou 16, conferir nos temas claro e escuro que as barras de status e navegação da tela principal ficam com a cor certa tanto normal quanto em tela cheia, incluindo o recorte da câmera.
- [ ] Ainda em Android 15 ou 16, abrir Configurar, Credenciais, Diagnóstico e Notas de atualização: as barras ficam com a cor do tema e o fundo central dessas telas não muda.
- [ ] Abrir e fechar o teclado na tela principal, inclusive com tela cheia e em tela dividida: o WebView acompanha os insets de IME, a barra lateral se ajusta e não há ciclo de redimensionamento nem piscar das barras.
- [ ] Com **Avisos em segundo plano** e **Manter conexão com a tela desligada** ligados, deixar o DSH ocioso e conferir que não há `WakeLock` `DSH:avisos` ativo; iniciar um turno e confirmar que a trava aparece durante a atividade e é liberada ao terminar.
- [ ] Com o app em uma página do servidor configurado, confirmar que notificações, estado dos painéis, botão voltar, voz e downloads `blob:` e `data:` continuam funcionando pela nova ponte JSON.
- [ ] Abrir uma página ou `iframe` de outra origem e confirmar que ele não consegue chamar a ponte `DSHNotify` nem alterar painéis, avisos ou downloads.
- [ ] Baixar um arquivo `blob:` grande em **Downloads nativos do DSH**: os blocos são confirmados em sequência e o arquivo chega íntegro em `Downloads/DSH`.
- [ ] Em **Diagnóstico**, conferir **Armazenamento da senha**: vazio sem senha salva, criptografado depois de salvar as credenciais, texto simples se o Keystore falhar e ilegível quando a senha não puder ser decifrada.
- [ ] Conferir o changelog da 0.38.6 nos quatro idiomas.

## Revisão 0.38.7

- [ ] Abrir o app, ir para a tela inicial e voltar, depois abrir e fechar os painéis esquerdo e direito pelo botão e pelo arrasto: o app continua na mesma tela, sem fechar nem reiniciar.
- [ ] Com a página carregada, arrastar da borda esquerda para a direita e da direita para a esquerda para abrir e fechar os dois painéis várias vezes seguidas: não há fechamento inesperado nem tela de erro do WebView.
- [ ] Ainda com a página aberta, editar os endereços alternativos em **Conta e recuperação** e salvar: a página recarrega e, depois, abrir e fechar os painéis e conferir que os avisos continuam funcionando.
- [ ] Conferir o changelog da 0.38.7 nos quatro idiomas.

## Revisão 0.38.8

- [ ] Com **Reconectar sozinho** ligado e o painel de erro visível, desligar e religar o Tailscale/VPN no aparelho: a reconexão tenta de novo depois de a VPN voltar.
- [ ] Com o bloqueio do app em 1 minuto, minimizar em **Configurar**, voltar em 10 s, esperar o relógio passar de 1 minuto com o app aberto e abrir outra tela interna: o app não bloqueia no meio do uso. Minimizar por mais de 1 minuto e voltar: o app bloqueia.
- [ ] Com **Shell mobile** ligado, abrir o teclado no compositor, voltar ao app depois de fechar o teclado e conferir em `html` que `dsh-keyboard-open` desapareceu; abrir e fechar o teclado de novo e ver as abas sumirem e voltarem.
- [ ] Com **Segundo plano só durante a tarefa** ligado, iniciar uma resposta, provocar erro de rede ou recarregar sem carregar a página e confirmar que o serviço deixa de ficar ativo e as travas da tela desligada são liberadas.
- [ ] Com a página do DSH aberta, criar um `iframe` apontando para outro domínio e confirmar que o navegador externo não abre; tocar num link externo de quadro principal com http/https continua abrindo o navegador.
- [ ] Segurar um toque longo num ícone da barra lateral e, sem soltar, puxar a gaveta de notificações para cancelar o gesto: o botão não é clicado e a barra não é escondida.
- [ ] Em idioma com layout RTL, a bolinha de atualização continua no canto superior direito da engrenagem.
- [ ] Baixar uma imagem do menu de contexto cujo endereço não termina em extensão: o arquivo não é salvo como `.bin` por causa de um MIME curinga.
- [ ] Cancelar um download de atualização e iniciar outro em seguida: os dois arquivos temporários são distintos e o cancelamento não apaga o download novo.
- [ ] Simular falha na verificação automática de atualização (modo avião) e retomar o app algumas vezes na mesma sessão: não há nova consulta ao GitHub a cada retomada; a verificação manual continua funcionando.
- [ ] Exportar e importar perfis: o resultado é o mesmo de antes e a tela não congela durante o diálogo do provedor de arquivos.
- [ ] Conferir o changelog da 0.38.8 nos quatro idiomas.

## Revisão 0.38.9

- [ ] Com Basic Auth e um servidor alternativo configurado, trocar do primário para o alternativo e voltar: o login é aceito nos dois sentidos. Repetir com o primário fora do ar para exercitar o failover.
- [ ] Tocar na notificação de atualização com o app fechado, abrir **Configurar** e escolher **Recuperação**: a tela principal carrega o caminho de recuperação. Repetir escolhendo **Credenciais**, salvar e confirmar que a tela principal continua aberta.
- [ ] No Android 13, tocar no bloco das Configurações Rápidas: o app abre em primeiro plano.
- [ ] Em **Configurar**, abrir o diálogo de permissão de notificações, deixar o app ser recriado ou bloqueado e voltar: não há fechamento inesperado. Voltar para **Diagnóstico** depois de mudar uma permissão: o relatório mostra o estado novo.
- [ ] Com a página carregada, alterar silêncio, toque e texto; recarregar e voltar do segundo plano. Confirmar que os avisos continuam funcionando e que o script de compatibilidade não é injetado em outra origem.
- [ ] Com um botão da barra oculto, esconder e reordenar os ícones visíveis; reexibir o botão oculto e conferir que a posição dele foi preservada. Durante um toque longo, abrir o teclado ou cancelar o toque: o botão não é clicado e não fica arrastando.
- [ ] Baixar arquivo cujo nome tenha `?`, `#` ou `%20`: o nome salvo preserva os caracteres permitidos. Tentar um blob com mais de 100 MB: aparece o aviso de arquivo grande demais.
- [ ] Segurar uma imagem que é link. **Copiar link** e **Abrir no navegador** usam o link pai; **Baixar imagem** baixa a imagem.
- [ ] Simular falha na checagem automática de atualização e esperar 15 minutos com o app aberto: a próxima tentativa ocorre nesse intervalo. Quando uma checagem silenciosa encontrar versão nova com o app aberto, a bolinha da engrenagem acende.
- [ ] Compartilhar uma imagem ou documento e texto de outro app: o DSH recebe o arquivo com permissão de leitura e o texto no compositor.
- [ ] Abrir e fechar diálogos de endereços, perfis, menu de contexto e seletor de servidor e girar ou fechar a tela: não aparece aviso de janela vazada no log.
- [ ] Conferir o changelog da 0.38.9 nos quatro idiomas.

## Revisão 0.38.10

- [ ] Abrir um plano no celular em retrato, confirmar que a prévia do plano ocupa a tela, segurar uma palavra do plano e escolher **Selecionar tudo**, copiar e colar num local vazio: aparece apenas o texto do plano, sem mensagens da conversa, sem o cartão de revisão e sem rótulos do painel.
- [ ] Ainda com o plano aberto, arrastar as alças de seleção para cima e para baixo: a seleção não alcança a conversa atrás do painel. Confirmar que o texto do plano continua selecionável e que os botões de copiar dos blocos de código continuam funcionando.
- [ ] Fechar a prévia do plano, trocar para outra aba da barra lateral direita e abrir outro painel em tela cheia sem plano: a conversa e o campo de texto voltam a permitir seleção normal.
- [ ] Em modo paisagem ou em tela larga em que o painel direito não fica em tela cheia, confirmar que a conversa continua selecionável ao lado do plano.
- [ ] Se o painel do plano fechar sozinho durante um arrasto horizontal de alça, registrar o problema no `EdgeSwipeLayout`; a correção da seleção não impede esse acompanhamento.
- [ ] Pedir a confirmação dos três primeiros itens no Xiaomi 14T, aparelho do usuário.
- [ ] Conferir o changelog da 0.38.10 nos quatro idiomas.

## Biblioteca de prompts (0.38.11)

- [ ] Com o teclado fechado e o campo de mensagem vazio, ligar **Biblioteca de prompts no campo de mensagem** em **Configurar > Aparência e toque**. O botão de lista aparece numa única vez na linha dos controles do compositor, entre o modo de acesso e o seletor de modelo, e some ao desligar a opção sem recarregar a página.
- [ ] Tocar no botão e escolher cada uma das três instruções: o texto aparece no campo de mensagem, o que já estava escrito é preservado e nada é enviado. O primeiro toque deve funcionar com o teclado fechado.
- [ ] Cancelar o menu ou voltar pelo botão do Android não altera o campo de mensagem. Com a opção desligada, uma mensagem antiga da ponte não abre o menu.
- [ ] Religar a opção e trocar de conversa: há um só botão e ele abre o menu no chat atual. Com o menu aberto, sair da tela não deixa janela presa nem aviso.
- [ ] Trocar o idioma do app e conferir rótulo, menu e instruções nos quatro idiomas, restaurando o idioma e as preferências originais. Conferir o changelog da 0.38.11 nos quatro idiomas.
- [ ] Pedir ao usuário a conferência visual e de toque no Xiaomi 14T.

## Biblioteca de prompts editável (0.38.12)

- [ ] Abrir o menu pela primeira vez: aparecem **Prompt 1**, **Prompt 2** e **Prompt 3** com os textos antigos de cada um. O cartão tem cantos arredondados, segue o tema claro ou escuro do DSH, abre acima do botão sem cobrir o teclado e fecha ao tocar fora ou apertar Escape.
- [ ] Tocar num prompt pelo menu com o teclado aberto: o texto entra no rascunho sem enviar, o teclado continua aberto e um segundo prompt acrescenta ao final sem apagar o primeiro. Um prompt com duas linhas mantém a quebra de linha no compositor.
- [ ] Em **Adicionar prompt**, tentar salvar com nome ou texto vazios e depois com um nome repetido: os erros aparecem sem apagar o que foi digitado. Salvar um prompt novo: ele aparece no menu, continua no mesmo lugar depois de encerrar e abrir o app e pode ser inserido no compositor.
- [ ] Em **Remover prompt**, cancelar uma remoção: o prompt continua no lugar. Confirmar a remoção de um prompt criado: ele some e não volta depois de encerrar e abrir o app. Remover todos: o menu mostra **Nenhum prompt salvo** e só a ação de adicionar; reabrir o app e usar **Restaurar padrões** não recria os três prompts.
- [ ] Desligar o módulo com o menu aberto: botão, menu e estilo somem na hora e uma mensagem antiga da ponte não insere prompt nem abre o formulário. Trocar de conversa com o menu aberto não deixa o cartão preso; girar a tela ou recriar a tela não deixa diálogo aberto nem janela vazada no log.
- [ ] Conferir os textos novos nos quatro idiomas e o changelog da 0.38.12 nos quatro idiomas, restaurando o idioma e as preferências originais.
- [ ] Pedir ao usuário a conferência visual e de toque no Xiaomi 14T.

## Teclado no menu de prompts (0.38.13)

- [ ] Com o teclado fechado, tocar no botão da biblioteca: o menu abre na hora, acima do botão, e o teclado continua fechado. Tocar fora do menu fecha o cartão sem abrir o teclado.
- [ ] Com o teclado aberto, tocar no botão da biblioteca: o menu abre e o teclado continua aberto, com o campo de mensagem ainda focado. Tocar no botão de novo para fechar o menu também mantém o teclado aberto.
- [ ] Com o teclado fechado, abrir o menu e escolher um prompt: o campo de mensagem recebe o foco, o teclado abre e o texto aparece depois que o layout assenta, sem perder a primeira inserção e sem duplicar o texto.
- [ ] Com o teclado aberto e um rascunho já preenchido, escolher um prompt: o teclado continua aberto e o texto é acrescentado na hora, sem apagar o rascunho. Repetir com um prompt de duas linhas.
- [ ] Conferir o changelog da 0.38.13 nos quatro idiomas e pedir ao usuário a confirmação visual e de toque no Xiaomi 14T.

## Biblioteca no plugin central (0.38.14)

- [ ] Em **Configurar > Aparência e toque**, confirmar que **Biblioteca de prompts no campo de mensagem** não aparece mais. No compositor do DSH não existe botão nativo antigo; o único botão da biblioteca vem do plugin **Central de Skills**, igual no navegador e no app.
- [ ] Com um prompt criado no menu antigo do app salvo no aparelho, atualizar para a 0.38.14 e abrir o DSH com o plugin Central de Skills atualizado: o prompt criado aparece uma vez na biblioteca do plugin. **Prompt 1**, **Prompt 2** e **Prompt 3** não são reimportados.
- [ ] Apagar esse prompt no plugin, fechar e abrir o app de novo: ele não volta. Abrir o navegador: os prompts são os mesmos do app.
- [ ] Desligar temporariamente o plugin ou deixá-lo indisponível e abrir o app: nenhum aviso aparece e a migração continua pendente. Religar o plugin e abrir o app de novo: os prompts criados no app são importados uma única vez.
- [ ] Abrir o menu da biblioteca no app com o teclado fechado e aberto: o botão do plugin não abre nem fecha o teclado ao abrir ou fechar o menu, e escolher um prompt preserva o comportamento já validado. Conferir também a janela de escolha de skills.
- [ ] Conferir o changelog da 0.38.14 nos quatro idiomas, incluindo a frase sobre a remoção e a integração ao plugin central, e pedir ao usuário a confirmação visual e de toque no Xiaomi 14T.

## Busca em Configurar (0.39.0)

- [ ] Abrir Configurar: o campo **Buscar nas configurações** aparece abaixo da introdução, com ícone de lupa, e os perfis continuam visíveis com o campo vazio.
- [ ] Abrir o cartão Barra lateral, voltar ao topo e digitar `voz` na busca: os perfis somem, só o cartão Aparência e toque fica aberto mostrando **Ditado por voz**, e os demais cartões somem.
- [ ] Apagar com o botão de limpar do campo: os perfis voltam e o cartão Barra lateral volta aberto, como estava antes da busca.
- [ ] Digitar `configuracao` sem acento e `NOTIFICACOES` sem acento: as opções correspondentes aparecem igual às formas acentuadas.
- [ ] Digitar o nome de um cartão, como `barra lateral`: o cartão inteiro aparece, com todas as linhas.
- [ ] Digitar um termo sem resultado: aparece **Nenhuma configuração encontrada para a busca.** e nenhum cartão fica visível.
- [ ] Com a busca ativa, mudar um interruptor dentro do resultado e conferir pelo DSH atrás que a mudança foi aplicada na hora, sem recarregar a página.
- [ ] Com a busca ativa, usar um seletor dentro do resultado, como tema ou tamanho do texto, e conferir o efeito.
- [ ] Com a busca ativa (`diagnostico`), tocar em **Diagnóstico da conexão**: a tela de diagnóstico abre normalmente.
- [ ] Com uma opção desligada pelo módulo pai dentro do resultado, conferir que o aviso de precisar ligar a opção principal continua aparecendo e o interruptor continua desabilitado.
- [ ] Girar a tela e trocar o tema em Configurar com a busca ativa: o texto digitado e o resultado continuam, e limpar depois devolve o cartão aberto antes da busca.
- [ ] Fechar Configurar e abrir de novo: a busca começa vazia, os perfis aparecem e nenhum cartão fica aberto por padrão.
- [ ] Conferir o campo de busca, o aviso de nenhum resultado e o botão de limpar nos quatro idiomas, e pedir ao usuário a confirmação visual e de toque no Xiaomi 14T.
- [ ] Conferir o changelog da 0.39.0 nos quatro idiomas.

## Compositor em uma linha (0.41.1)

- [x] Com o modo Plano desligado, a linha de botões abaixo do campo de mensagem fica em uma linha só, com modelo e enviar à direita. Conferido no Moto G52 pelo DevTools do WebView (432 px), com `sameLine` e sem sobreposição entre botões.
- [x] Com o modo Plano ligado, o chip Plano aparece sem o texto em telas estreitas (ícone colorido, 44 px na largura nativa e 36 px em 360 px e 320 px) e a linha continua em uma linha só, sem o grupo da direita cair para baixo.
- [x] Desligar e religar o modo Plano sem recarregar a página: a linha continua em uma linha nos dois estados.
- [x] Em largura emulada de 360 px e de 320 px pelo DevTools do WebView, com o modo Plano ligado: uma linha só, botão enviar dentro do cartão e nenhum botão da linha abaixo de 36 px, sem sobreposição entre botões.
- [x] Com o modo toque desligado, a linha também fica em uma linha só com o modo Plano ligado. Na 0.41.1 isso foi conferido removendo o CSS de toque pelo DevTools, sem mudar a preferência no aparelho; o recarregamento devolveu o estilo.
- [x] Abrir o menu de permissão a partir da linha: o menu renderiza com largura legível (230 px) e fecha ao tocar de novo no botão.
- [ ] Abrir o menu de modelo a partir da linha: o menu renderiza com largura legível e fecha ao tocar fora.
- [ ] Com a conversa em andamento, o botão Parar continua visível na mesma linha.
- [ ] Conferir o compositor embutido na barra lateral direita do DSH, quando disponível: sem corte dos botões.
- [x] Conferir o changelog da 0.41.1 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação visual no Xiaomi 14T com o modo Plano ligado e as mesmas configurações de tamanho de tela e de fonte da captura original.

## Tamanho do texto do DSH (0.41.2)

- [x] Com o modo toque ligado, mudar **Tamanho do texto do DSH** para Grande em Configurar, com o chat atrás: a conversa aumenta na hora, sem recarregar. Conferido no Moto G52: o seletor e o interruptor aplicam na hora com o chat atrás, e a troca do estilo em tempo real, sem recarregar a página, levou a variável do `body` e o texto da conversa de 14 px para 18 px e de volta.
- [x] Com Muito grande: a conversa aumenta mais (18 px medido no `body` e no texto), sem estourar o layout nem cortar botões.
- [x] Voltar para Normal: a conversa volta ao tamanho normal na hora (14 px medido).
- [x] Fechar e abrir o app com Grande ou Muito grande salvo: o texto continua no tamanho escolhido depois do carregamento (conferido nos três tamanhos, reabrindo o app no Moto G52).
- [x] Conferir pelo DevTools do WebView que o `body` (e não só o `html`) recebe a variável nova e que o elemento de texto da conversa acompanha. Antes da correção, o `html` recebia 16 px e o `body` continuava em 14 px inline do DSH, com o texto em 14 px.
- [x] Desligar e religar o modo toque: os botões voltam ao tamanho padrão (32 px no compositor e 28 px no cabeçalho) e depois ao tamanho maior (44 px e 36 px), na hora.
- [x] Conferir o changelog da 0.41.2 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação no Xiaomi 14T, nos tamanhos Grande e Muito grande.

## Botões maiores em tela estreita (0.41.3)

- [x] Com o modo Plano ligado e largura emulada de 360 px, desligar o modo toque em Configurar: os botões do compositor encolhem para o tamanho padrão do DSH. Conferido no Moto G52 removendo o CSS de toque pelo DevTools, que é o mesmo estado que a troca em Configurar produz: botões de 36 px ligados e 32 px desligados, com os textos de permissão, plano e modelo em 28 px de altura desligados.
- [x] Com o modo toque desligado nessas larguras, a linha continua em uma linha só, sem sobreposição e sem cortar o botão enviar.
- [x] Religar o modo toque: os botões da linha voltam ao piso de 36 px em até 360 px e a 44 px acima disso.
- [x] Em 320 px, com o modo toque nos dois estados: uma linha só e enviar dentro do cartão.
- [x] Conferir o changelog da 0.41.3 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação no Xiaomi 14T, desligando e religando Botões maiores com telas estreitas.

## Tela cheia sem faixa no topo (0.41.4)

- [x] No Moto G52, tema escuro, ligar a tela cheia pelo botão da barra lateral: as barras somem e o cabeçalho do DSH fica encostado na borda superior, sem faixa preta vazia no topo. Conferido por captura e por `dumpsys window displays` com as duas barras em `visible=false`.
- [x] No Moto G52, tema claro, mesmo caminho: sem a faixa branca vazia no topo. Conferido por captura, com o cabeçalho no topo da tela.
- [x] Desligar a tela cheia pelo botão: as barras do sistema voltam com ícones e o conteúdo volta ao padding normal. Conferido no Moto G52 com as duas barras de volta em `visible=true`.
- [x] Com a tela cheia ligada, deslizar da borda superior: as barras aparecem por instantes sem redimensionar o WebView e somem de novo sozinhas. Conferido no Moto G52: `visible=true` logo após o gesto e `visible=false` 4 s depois.
- [x] Com a tela cheia ligada, abrir o teclado: o compositor sobe acima dele e a barra de navegação visível é o comportamento atual do sistema com teclado. Conferido por captura no Moto G52.
- [x] Em paisagem com a tela cheia ligada: o conteúdo se estende ao topo e o recorte lateral continua virando padding. Conferido por captura no Moto G52, com a faixa do recorte lateral à esquerda no tema claro.
- [x] Conferir o changelog da 0.41.4 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação no Xiaomi 14T, ligando a tela cheia pelo botão da barra lateral.

## Configurar em páginas por seção (0.42.0)

- [x] Abrir Configurar: a tela inicial mostra só busca, perfis, banner quando há atualização e a lista fechada das sete seções, cada uma com título, resumo atual e seta; Barra lateral, Avisos e Segurança também mostram o interruptor principal na linha. Conferido no Moto G52 por captura e pela árvore de acessibilidade, com os cabeçalhos anunciados pelo conteúdo acessível de abrir a seção.
- [x] Abrir as sete páginas uma a uma (Aparência e toque, Barra lateral, Avisos, Tela e gestos, Segurança, Integrações e Conta e recuperação) e voltar pelo botão **Voltar** da página e pelo voltar do sistema: cada página mostra o cabeçalho da seção com resumo e interruptor principal quando existe, e o retorno volta à lista na mesma rolagem. Conferido no Moto G52 nas sete.
- [x] Tocar no interruptor principal da lista não abre a página: desligar Barra lateral na lista mantém Configurar aberto e desliga. Abrir a página com ela desligada mostra o aviso de ligar a opção principal e desabilita seletores e interruptores; religar pelo interruptor dentro da página reabilita tudo e, ao voltar, a lista mostra o interruptor de volta ligado e o resumo atualizado. Conferido no Moto G52; a sincronização do interruptor da lista ao retornar foi corrigida durante esta conferência.
- [x] Trocar o tema para Escuro dentro da página Aparência e toque: a página é recriada escura na mesma seção, e ao voltar a lista também está escura, com a busca preservada. Conferido no Moto G52 por captura nas duas telas.
- [x] Buscar `voz`: os perfis somem e aparecem só as linhas **Aparência e toque** e **Integrações**; tocar em Aparência e toque abre a página dessa seção. Buscar `restaurar padrões`: aparece só **Conta e recuperação** e tocar abre a página já rolada, com **Restaurar padrões** visível. Buscar o nome de uma seção abre o topo da página. Conferido no Moto G52.
- [x] Buscar `zzzz`: aparece **Nenhuma configuração encontrada para a busca.** e nenhuma seção fica visível. Limpar pelo botão do campo devolve perfis e todas as seções. Conferido no Moto G52.
- [x] Na página Conta e recuperação, tocar em **Endereços alternativos**: a página fecha e o diálogo abre na tela inicial de Configurar; cancelar fecha o diálogo sem salvar. Conferido no Moto G52.
- [x] Na página Conta e recuperação, tocar em **Diagnóstico da conexão**: o Diagnóstico abre por cima da página e o voltar retorna para a página Conta e recuperação, não para a lista. Conferido no Moto G52 com `dumpsys`.
- [x] Na página Conta e recuperação, tocar em **Verificar atualização**: a página fecha e a verificação roda a partir da tela inicial, sem janela presa. Conferido no Moto G52 pelo retorno à raiz; o aviso final é o mesmo fluxo já usado na raiz.
- [x] Página Segurança no Moto G52, sem senha na tela do aparelho: interruptor principal desabilitado, aviso para configurar uma senha no aparelho primeiro e seletor de tempo desabilitado. Conferido no Moto G52.
- [x] Página Avisos com a permissão já concedida no aparelho: a linha de permissão mostra o estado de notificações permitidas, e a página lista os interruptores e a ação de bateria normalmente. Conferido no Moto G52 pela leitura da página.
- [x] Trocar o idioma do app para inglês, espanhol e chinês simplificado: a lista e a página de detalhes mostram os textos novos traduzidos, incluindo o botão voltar e o conteúdo acessível de abrir a seção. Depois, o idioma foi devolvido ao padrão do sistema e as preferências do Moto G52 foram restauradas, com o arquivo `dsh.xml` idêntico ao backup. Conferido no Moto G52.
- [x] Conferir o changelog da 0.42.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Mudar o tamanho do texto do DSH dentro da página Aparência e toque e conferir pelo CDP que o `body` e a conversa acompanham na hora, como na 0.41.2. O bind é o mesmo; falta o reteste nesta navegação.
- [ ] Ciclo completo do bloqueio do app com a página de detalhes aberta, em aparelho com credencial de tela configurada: o Moto G52 de desenvolvimento não tem senha na tela, então o interruptor aparece desabilitado e a guarda da página, igual à da raiz, não foi exercitada no aparelho.
- [ ] Tocar direto em **Credenciais**, **Recuperação** e **Restaurar padrões** na página Conta e recuperação: os três passam pelo mesmo resultado para a raiz já conferido com Endereços alternativos e Verificar atualização, e os diálogos continuam sendo os da raiz; falta a conferência do toque direto.
- [ ] Pedir ao usuário a confirmação visual e de toque no Xiaomi 14T: lista curta, abertura das sete páginas, interruptores principais na lista e nas páginas, busca com foco e os quatro idiomas.

## Página aberta pela busca ao trocar o tema (0.42.1)

- [x] No Moto G52 em paisagem, abrir Aparência e toque pela busca `voz`, rolar até o seletor de tema no topo e trocar o tema: na 0.42.0 a página saltava de volta para a linha da busca, com o cabeçalho fora da tela. Conferido na 0.42.0 instalada, com o cabeçalho sumido depois da troca.
- [x] Mesmo caminho na 0.42.1: trocar de Escuro para Claro mantém a página no topo, com cabeçalho e seletor de tema visíveis e o resumo da seção atualizado. Conferido no Moto G52 em paisagem por captura e árvore de acessibilidade.
- [x] Restaurar o aparelho depois dos testes: rotação automática ligada de novo, retrato, e preferências com `dsh.xml` idêntico ao backup tirado antes da sessão. Conferido no Moto G52.
- [x] Conferir o changelog da 0.42.1 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação no Xiaomi 14T, trocando o tema dentro de uma seção aberta pela busca.

## Revisão 0.43.0

- [x] Abrir Configurar: a lista inicial mostra os três botões **Verificar atualização**, **Notas de atualização** e **Restaurar padrões** depois das sete seções e antes da versão, com o mesmo visual de antes. **Verificar atualização** abre o fluxo de atualização, **Notas de atualização** abre o histórico de versões e **Restaurar padrões** pede confirmação e volta aos padrões preservando endereço, credenciais, endereços alternativos, sessão e perfis salvos. Conferido no Moto G52 por captura: os três botões no fim da lista inicial, antes do rodapé Versão 0.43.0.
- [x] Abrir a página **Conta e recuperação**: os três botões não aparecem mais ali; continuam os interruptores de reconexão, recuperação do WebView, failover, compatibilidade e avisos de atualização, além de Endereços alternativos, Diagnóstico da conexão, Credenciais e Recuperação. Conferido no Moto G52 pela árvore de acessibilidade da página inteira, sem os três botões.
- [x] Buscar `restaurar padrões` na lista inicial: os perfis somem, nenhuma seção precisa abrir e o bloco com os três botões aparece na própria lista inicial, com os toques funcionando dali. Buscar `escuro`: encontra **Tema** em Aparência e toque. Buscar `muito grande`: encontra o tamanho do texto. Buscar `zzzz`: mostra o aviso de nenhum resultado e esconde o bloco de botões. Limpar a busca devolve perfis, seções e os três botões. Conferido no Moto G52: `escuro` mostrou só Aparência e toque; `restaurar padrões` mostrou só o bloco dos três botões na lista inicial.
- [ ] Com um plano aberto em tela cheia no celular, deslizar para a direita a partir da área do plano (inclusive arrastando uma alça de seleção): o painel direito não fecha. Fora do plano, o gesto de fechar continua funcionando, e fechar a prévia do plano devolve o gesto ao normal. A regra pura e a classe `dsh-plan-preview-fullscreen` têm testes; o arrasto com o dedo no plano real ficou para o Xiaomi 14T.
- [x] Em **Configurar > Barra lateral**, ligar **Mostrar botões de painéis do DSH na barra**: os dois ícones novos aparecem na barra; tocar no esquerdo abre o painel esquerdo e tocar de novo fecha; o mesmo para o direito. Segurar e arrastar um deles muda a ordem sem abrir o painel. Desligar Arrasto das bordas mantém os botões abrindo e fechando. Desligar o módulo novo esconde os ícones sem recarregar a página. Conferido no Moto G52: interruptor liga na hora, ícones aparecem na barra com descrição Abrir painel, tocar no direito abre o painel (descrição vira Fechar painel direito) e tocar de novo fecha.
- [ ] Com **Ditado por voz** ligado no Moto G52, tocar no microfone: aparece o aviso de indisponibilidade, porque o aparelho de desenvolvimento não tem serviço de reconhecimento. Confirmar o ditado no Xiaomi 14T em português e, se der, em outro idioma do app. A troca do idioma fixo para o idioma do app tem teste puro; o reconhecimento em si segue sem exercício no aparelho de desenvolvimento.
- [x] Baixar um arquivo `blob:` ou `data:` com **Downloads nativos** ligado: aparece a notificação de arquivo baixado e tocar nela abre o arquivo de `Downloads/DSH`. Com a permissão de notificações negada, volta só o aviso curto de arquivo salvo. Conferido no Moto G52: download disparado pela ponte salvou o txt em Downloads/DSH, a notificação 1007 no canal dsh_downloads apareceu na gaveta e o toque abriu o seletor de apps para o arquivo.
- [ ] Com uma versão nova disponível para o teste, tocar em **Verificar atualização** na lista inicial com Configurar visível: bolinha e banner atualizam juntos ao fim da checagem, sem precisar sair e voltar. Com o botão na raiz, a checagem manual nasce no mesmo lugar do callback do banner; sem release mais nova para testar no aparelho, ficou como conferência de código.
- [x] Abrir **Diagnóstico da conexão**: o relatório mostra a linha de otimização de bateria coerente com o sistema (permitida ou restrita), sem senha nem cookie. Conferido no Moto G52 por captura: linha de otimização de bateria ativa presente no relatório.
- [x] Conferir o changelog da 0.43.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação visual e de toque no Xiaomi 14T: três botões na lista inicial, busca por valores nos seletores, botões de painel, plano em tela cheia e abertura do download pela notificação.

## Lupa de busca em Configurar (0.43.1)

- [x] Abrir Configurar: nenhum campo de busca ocupa o topo da lista inicial e a lupa fica no canto superior direito, na linha do título. Tocar na lupa abre o campo já focado, com o teclado aberto, e o ícone vira fechar. Conferido no Moto G52 por captura nos temas claro e escuro.
- [x] Com o campo aberto, digitar `escuro`: o filtro se comporta como antes (só Aparência e toque). Tocar no ícone de fechar: a consulta é limpa, os perfis e todas as seções voltam, o campo some e o teclado fecha. O botão limpar dentro do campo continua apagando o texto sem fechar. Conferido no Moto G52.
- [x] Com uma consulta digitada, trocar o tema dentro de uma página de seção e voltar, e girar a tela com a busca aberta: o campo continua aberto com o mesmo texto. Fechar Configurar e abrir de novo sem consulta restaurada: a lupa nasce fechada, sem campo. Conferido no Moto G52: tema Escuro dentro de Aparência e toque manteve o campo aberto com `voz` na raiz escura, a paisagem manteve `escuro`, e a reabertura nasceu fechada.
- [x] Conferir o changelog da 0.43.1 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação visual no Xiaomi 14T a partir da tela de Configurar no escuro: lupa no canto superior direito, campo ao tocar, teclado sem cobrir o campo e retorno ao estado fechado.

## Cartão de perfis sem Padrão e sem exportar/importar (0.43.2)

- [x] Abrir Configurar: o cartão de perfis não mostra mais a linha **Padrão** nem os botões **Exportar perfis** e **Importar perfis**. Sem perfil salvo, aparecem só o texto de nenhum perfil salvo e o botão de salvar. Com um perfil salvo, ele aparece com o radio e o botão Opções como antes. Conferido no Moto G52 por captura e pela árvore de acessibilidade, sem perfil e com o perfil de teste salvo.
- [x] Com as configurações nos padrões de fábrica, o estado continua dizendo **Perfil atual: Padrão**, sem radio marcado na lista. Depois de salvar um perfil e aplicar, o estado mostra o nome dele com o radio marcado. Depois de mudar uma configuração salva, o estado volta a **Personalizado**. Conferido no Moto G52.
- [x] Tocar em **Restaurar padrões** na página inicial e confirmar: as configurações voltam ao padrão e o estado passa a **Padrão**, preservando credenciais, endereços alternativos e perfis salvos. Conferido no Moto G52.
- [x] Abrir **Conta e recuperação**: aparecem **Exportar perfis** e **Importar perfis** logo depois de Recuperação. Sem perfil salvo, Exportar mostra o aviso de nenhum perfil. Com perfil salvo, exportar gera o arquivo de texto (`dsh-perfis.txt`) sem endereço nem senha, e importar esse arquivo mostra o resumo de importados e ignorados sem duplicar o perfil. Conferido no Moto G52: exportação salvou o arquivo em Downloads sem credenciais, a importação do mesmo arquivo voltou sem duplicar o perfil de teste e os dois arquivos de preferências foram restaurados idênticos ao backup ao fim.
- [x] Conferir o changelog da 0.43.2 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação visual no Xiaomi 14T: cartão de perfis limpo com o perfil salvo dele marcado e os botões na página Conta e recuperação.

## Segurança com opções desligadas por padrão (0.44.0)

- [x] Abrir **Segurança**: a página mostra, nesta ordem, o seletor **Quando pedir o bloqueio**, **Pedir biometria para desligar o bloqueio**, **Esconder botões de ação dos avisos com o bloqueio ligado**, **Esconder o texto dos avisos na tela bloqueada** (movida de Avisos) e **Mostrar avisos e estado de segurança**. Todos os interruptores novos nascem desligados e, sem mexer em nada, o comportamento continua igual ao da 0.43.2. Conferido no Moto G52 pela árvore de acessibilidade: mestre desabilitado por falta de trava de tela no aparelho de desenvolvimento, filhos do bloqueio desabilitados, aviso de segurança ligado desligado e sem nota de estado.
- [x] Abrir **Avisos**: a linha **Esconder o texto dos avisos na tela bloqueada** não aparece mais ali. A página fica com os oito interruptores de antes. Conferido no Moto G52.
- [x] Ligar **Mostrar avisos e estado de segurança**: a página Segurança mostra a nota com o estado da senha salva e o backup desligado, e a tela **Credenciais** mostra o estado da senha salva no lugar do aviso de espera. Desligar de novo esconde a nota sem recarregar. Conferido no Moto G52: nota e tela mostraram a senha protegida com a chave do aparelho, e desligar devolveu a página ao estado anterior.
- [x] Buscar `biometria para desligar` na lista inicial: só o cartão Segurança aparece, e tocar nele abre a página já na opção. Conferido no Moto G52.
- [x] Com um aviso de segurança ligado nas preferências, salvar um perfil de teste e exportar pela página Conta: o arquivo `dsh-perfis.txt` não contém nenhuma chave de segurança (`appLock`, `confirmDisableLock`, `hideActionsWhenLocked`, `notifyPrivate`, `securityWarnings`), mesmo com o aviso ligado. Conferido no Moto G52: a preferência estava ligada no aparelho, o arquivo exportado teve zero ocorrências das chaves e o arquivo de teste foi apagado no fim.
- [x] Suíte completa, lint e build de debug: 339 testes JVM sem falhas, lint sem erros e paridade de idiomas com 375 strings. Preferências do Moto G52 restauradas idênticas ao backup ao fim, com `diff` limpo nos três arquivos.
- [x] Conferir o changelog da 0.44.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação no Xiaomi 14T, que tem trava de tela: ligar **Bloqueio do app** e **Pedir biometria para desligar o bloqueio**, depois tentar desligar o bloqueio e cancelar o pedido (o interruptor volta ligado e o bloqueio continua), confirmar com biometria ou senha do aparelho, e repetir desligando a própria opção de confirmação. Com **Esconder botões de ação dos avisos com o bloqueio ligado** ligado, conferir que a notificação de autorização não mostra Permitir, Rejeitar nem responder, que tocar numa ação antiga deixada na gaveta não responde nada, e que a tela de bloqueio aparece ao reabrir o app. O Moto G52 de desenvolvimento não tem trava de tela configurada, então o mestre nasce desabilitado ali e esses caminhos não puderam ser exercitados nele. A regra pura das ações tem testes; o pedido de biometria usa o mesmo construtor já usado na tela de bloqueio.

## Botão Restaurar padrões no cartão de perfil (0.44.1)

- [x] Abrir **Configurar**: o cartão **Perfil** mostra o botão **Restaurar padrões** no canto superior direito, ao lado do título, sem sobrepor o texto. O texto do cartão agora fala só dos perfis salvos, sem citar o perfil Padrão: "Os perfis salvos guardam aparência, barra, notificações e comportamento, sem mexer em segurança, privacidade nem credenciais." Conferido no Moto G52 por captura no tema claro e pela árvore de acessibilidade.
- [x] Tocar no botão novo: abre a mesma confirmação do botão da lista inicial, avisando que endereço, usuário, senha, sessão e perfis salvos são mantidos. Confirmar volta as configurações aos padrões e recria a tela, com o estado mostrando **Perfil atual: Padrão** e o endereço continuando conectado. Conferido no Moto G52 pelo caminho completo de confirmar. As preferências do aparelho foram restauradas idênticas ao backup ao fim, com `diff` limpo nos três arquivos.
- [x] Suíte completa, lint e build de debug: 342 testes JVM sem falhas e paridade de idiomas com 375 strings.
- [x] Conferir o changelog da 0.44.1 nos quatro idiomas. Entradas conferidas nos quatro arquivos e a paridade de idiomas passou na suíte.
- [ ] Pedir ao usuário a confirmação visual no Xiaomi 14T: botão Restaurar padrões no canto superior direito do cartão de perfil nos temas claro e escuro, sem sobrepor o título, e o texto novo do cartão.

## Painel direito com plano fecha pelo arrasto (0.44.2)

- [x] Com o documento do plano aberto no painel direito em tela cheia e sem seleção ativa, arrastar da esquerda para a direita sobre o texto fecha o painel. Conferido no Moto G52 com o APK novo: o mesmo arrasto não fechava na 0.44.1. A causa era a guarda da 0.43.0, que bloqueava o fechamento da direita sempre que um `[data-plan-preview]` estava visível no painel em tela cheia; agora a guarda só bloqueia enquanto o toque arrasta a alça de uma seleção dentro do plano.
- [x] Com texto selecionado no plano, arrastar a alça direita da seleção para a direita além do limiar não fecha o painel e a seleção cresce. Conferido no Moto G52: a seleção avançou de uma palavra para o trecho arrastado e o painel continuou aberto.
- [x] Arrasto partindo do título do plano fecha o painel depois de limpa a seleção. Conferido no Moto G52.
- [x] Aba comum do painel direito (Começar) continua fechando pelo arrasto da esquerda para a direita. Conferido no Moto G52 com captura antes e depois.
- [x] Painel esquerdo continua abrindo pela borda esquerda e fechando pelo arrasto para a esquerda. Conferido no Moto G52.
- [x] Com **Arrasto das bordas** desligado nas preferências, o arrasto sobre o painel direito aberto não fecha o painel. Conferido no Moto G52 com a preferência gravada só para o teste e as preferências restauradas idênticas ao backup ao fim (hash igual).
- [x] Suíte completa, lint e build de debug: 344 testes JVM sem falhas.
- [x] Conferir o changelog da 0.44.2 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Pedir ao usuário a confirmação com o dedo no Xiaomi 14T: com um plano aberto no painel direito, arrastar o texto da esquerda para a direita fecha o painel, e arrastar a alça de uma seleção no plano ajusta a seleção sem fechar. A alça de seleção é do WebView e do sistema, então o aparelho do usuário é a conferência final.

## Diff no painel direito fecha pelo arrasto (0.44.3)

- [x] Com um diff aberto no painel direito em modo unificado e linhas longas cortadas na direita, arrastar da esquerda para a direita sobre as linhas fecha o painel. Reproduzido antes da correção no Moto G52 com a 0.44.1 e a 0.44.2: o painel continuava aberto. A causa é a detecção de conteúdo horizontal do `panel_state.js`: as colunas do diff têm `overflow-x: scroll` com linhas de largura intrínseca, então todo toque sobre as linhas era tratado como rolagem horizontal e o gesto de fechar era abandonado. Agora o corpo do diff (`[data-review-view]`) é isento dessa detecção.
- [x] No modo dividido do mesmo diff (arquivo com adições e remoções, duas colunas com barras horizontais próprias), arrastar sobre uma coluna fecha o painel. Conferido no Moto G52 com `activity_setup.xml` (+23 -4): a vista virou `split` com 2 colunas `[data-diff-side]` e o arrasto sobre a coluna esquerda fechou o painel.
- [x] Fora do diff, a prioridade de rolagem horizontal continua: com o painel esquerdo aberto, arrastar sobre um elemento largo sintético inserido na conversa rolou o elemento (`scrollLeft` de 0 para 80 com arrasto de 200 px) e o painel continuou aberto. O elemento de teste foi removido da página ao fim.
- [x] Regressão do plano (0.44.2): com o plano aberto no painel direito, arrastar a alça de uma seleção continua sem fechar o painel (a seleção cresceu) e arrastar pelo texto sem seleção continua fechando. Conferido no Moto G52.
- [x] Suíte completa, lint e build de debug: 345 testes JVM sem falhas.
- [x] Conferir o changelog da 0.44.3 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Pedir ao usuário a confirmação com o dedo no Xiaomi 14T: abrir um diff no painel direito, nos modos unificado e dividido, e fechar arrastando da esquerda para a direita sobre as linhas. A captura do relato veio de lá.

## Correções da revisão externa (0.44.4)

- [x] Basic Auth só para o host do servidor ativo quando a navegação principal ainda não é conhecida. A conferência é a suíte com o caso novo de `isActiveHost` e a abertura normal no Moto G52.
- [x] Tela Credenciais avisa sempre que a senha salva está em texto plano, mesmo com **Avisos de segurança** desligado. Strings reutilizadas nos quatro idiomas.
- [x] Failover avisa no painel de erro quando todos os endereços falham, com a string `failover_all_failed` nos quatro idiomas.
- [x] Downloads mantêm MIME com charset e ganham extensões para documentos e código; `data:` sem tipo salvo vira `.txt`.
- [x] Arquivo compartilhado com tipo genérico é resolvido pela extensão antes da cópia; o inbox não é mais limpo com timeout de 30 segundos durante o upload.
- [x] Resposta de notificação retida só por 5 minutos e só quando a tela é recriada.
- [x] Limpeza do inbox em segundo plano, transferência de compartilhamento com descritor aberto e blocos de 128 KB, cache de sessão da senha limpo ao bloquear o app, cold start sem IPC repetido de componente e atalhos, regex estática na busca, leitura de perfil sem copiar o mapa inteiro e fim do `getAllNetworks()`.
- [x] Suíte completa, lint e build de debug: 349 testes JVM sem falhas, lint sem erros de código. APK de teste instalado por cima no Moto G52: abertura fria em 988 ms, `MainActivity` no topo, conversa restaurada na captura e nenhum crash recente no logcat.
- [x] Conferir o changelog da 0.44.4 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Conferir no Moto G52 os fluxos manuais desta leva: failover com todos os endereços mortos mostrando o painel novo, compartilhamento de um arquivo grande pelo fallback de seletor, arquivo com MIME genérico resolvido pela extensão, resposta de notificação após recriação por troca de tema e aviso de senha em texto plano com fixture controlada.
- [ ] Pedir ao usuário a confirmação no Xiaomi 14T do aviso de senha em texto plano e do failover sem resposta. O aparelho de desenvolvimento não tem trava de tela nem o cenário de Keystore indisponível.

## Segurança opcional e avisos (0.45.0)

- [x] Módulo novo de tela segura em **Segurança**, desligado por padrão, filho de **Pedir desbloqueio ao abrir o app** e fora dos perfis salvos. Catálogo, regras de módulo e exclusão de perfil cobertos pelos testes existentes atualizados.
- [x] `FLAG_SECURE` aplicado nas telas principal, de conexão e de diagnóstico só com o módulo ligado. Conferido no Moto G52 com o módulo desligado: a captura da abertura do DSH saiu normal, com a tela de carregamento visível.
- [x] Aviso de HTTP fora de rede privada ou do Tailscale na tela de configurações de conexão, sem bloquear o salvamento. A regra pura das faixas (loopback, faixas privadas usuais de rede local, faixa CGNAT do Tailscale e `*.ts.net`) está testada em `UrlRulesTest`.
- [x] Pedido de desbloqueio prefere biometria forte quando o aparelho a aceita via `canAuthenticate`, com reserva para a biometria fraca atual.
- [x] Suíte completa, lint e build de debug: 350 testes JVM sem falhas. APK de teste instalado por cima no Moto G52: abertura em 908 ms e `versionName=0.45.0`.
- [x] Conferir o changelog da 0.45.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Pedir ao usuário a confirmação no Xiaomi 14T: com **Pedir desbloqueio ao abrir o app** e a nova opção de captura ligados, o cartão do app nos recentes fica em branco e a captura de tela falha; desligar a opção devolve a captura normal.
- [ ] Pedir ao usuário a confirmação no Xiaomi 14T do pedido de desbloqueio com biometria forte. O Moto G52 de desenvolvimento não tem trava de tela, então o prompt real não foi exercitado aqui.

## Credenciais em arquivo próprio (0.46.0)

- [x] Endereço, usuário, senha, endereços alternativos e a marca de senha ilegível saíram do `dsh.xml` para o arquivo `dsh_credentials`, excluído das duas regras de backup e das duas seções de extração.
- [x] Migração automática na primeira leitura, conferida no Moto G52: instalado por cima da versão anterior com as credenciais no arquivo antigo, ao abrir a 0.46.0 o `dsh_credentials.xml` foi criado com endereço, usuário e senha, o `dsh.xml` ficou sem a senha, e a conversa abriu normal sem pedir login de novo.
- [x] **Restaurar padrões** mantém o login: toque real em Configurar, Restaurar padrões e OK, com credenciais continuando no arquivo novo e a tela principal voltando ao topo. As preferências do Moto foram restauradas idênticas ao backup ao fim (SHA-256 igual) e as cópias locais foram apagadas.
- [x] A API pública de `AppConfig` (endereço, usuário, senha e salvamento) não mudou, então Credenciais, Diagnóstico, failover e tela principal não precisaram de ajuste. A ferramenta local de provisionamento de teste passou a escrever no arquivo novo.
- [x] Suíte completa, lint e build de debug: 350 testes JVM sem falhas. `versionName=0.46.0` no Moto G52.
- [x] Conferir o changelog da 0.46.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Reinstalar uma versão anterior por cima da 0.46.0 e conferir que ela volta à tela de conexão sem travar. A leitura legada no arquivo antigo continua valendo por uma release para quem nunca abriu a nova; quem já migrou precisa digitar de novo ao voltar, porque a senha saiu do arquivo antigo.

## Build Java 17 e R8 (0.47.0)

- [x] `compileOptions` em Java 17 nos dois lados, com suíte completa verde (350 testes JVM) e lint sem erros de código. O APK debug da 0.47.0 instala e abre normal no Moto G52.
- [x] Build release com `minifyEnabled true` e `shrinkResources true`, apoiado nas regras de consumidor das bibliotecas e num `proguard-rules.pro` mínimo. O `assembleRelease` local gerou o APK release sem assinatura com cerca de 2,9 MB, contra cerca de 15 MB do debug publicado. A CI passa a montar o release em toda rodada.
- [x] O artefato publicado continua sendo o APK debug, como até aqui. Nada de comportamento muda nesta versão.
- [x] Conferir o changelog da 0.47.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Adoção de `record` nas classes de dados puras: adiada até haver chave de assinatura para instalar o APK release no aparelho e fazer o smoke com o código encolhido pelo R8. O nível de linguagem 17 já está valendo sem records novos.
- [ ] Lotes próprios seguintes, cada um com release separada: divisão da `MainActivity` em `DownloadBridgeController` e `WebContextMenuController`, e migração das telas de plataforma para AppCompat, Material e `ActivityResultLauncher` com plano próprio.

## Revisão completa da 0.47.0: regressões e ajustes finos (0.47.1)

- [x] Rastreador de VPN ativa no processo (`VpnNetworkTracker` registrado no `DshApp`), consultado por `ConnectivityInspector` e pelo snapshot de redes do `ReconnectController`. No Moto G52 a tela de Diagnóstico mostrou "VPN/Tailscale: ativa" e o teste de conexão respondeu conectado, com a autorização calculada dentro do executor de segundo plano.
- [x] `StepUpPrompt` testa só `BIOMETRIC_STRONG` isolado para preferir a biometria forte, mantendo o conjunto fraco com credencial do aparelho como reserva.
- [x] `passUncached` fora da thread principal no Diagnóstico e no failover, este último por supplier calculado dentro da tarefa do `FailoverController`.
- [x] `UrlRules.isPrivateOrLocalHost` aceita IPv6 local entre colchetes: loopback, ULA e link-local, com IPv6 público fora. Caso novo no `UrlRulesTest`.
- [x] `ExternalIntentsCoordinator`: `transferInput` volátil, fechamento sincronizado com a leitura e `onMainFrameError` usando `cancelFileTransfer()`.
- [x] `onFailoverAllFailed` mostra o botão Tailscale conforme `ConnectivityRules.shouldOfferTailscale`.
- [x] Um aviso por download na faixa 1100 a 1199, com contador atômico em `NotificationRules`. No Moto G52, dois downloads blob terminaram com avisos 1100 e 1101 e arquivos distintos em Downloads/DSH; os arquivos de teste foram apagados depois.
- [x] Ajustes finos: `SecureScreen.apply` no `onCreate` e no `onResume` de Credenciais e Diagnóstico, `commit()` antes de remover as credenciais legadas na migração, e o aviso de HTTP público concatenado ao estado da senha na abertura de Credenciais.
- [x] Suíte completa, lint e builds: 352 testes JVM sem falhas. `versionName=0.47.1` no Moto G52, instalado por cima da 0.47.0, abrindo normal.
- [x] Conferir o changelog da 0.47.1 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Reconferir em split tunnel de verdade, sem exit node: diagnóstico continua dizendo VPN ativa com Wi-Fi ou 4G como rede ativa, e retomar o app com erro visível não zera a espera crescente. No Moto a rede ativa já era a VPN, então esse cenário ficou para conferência manual.
- [ ] Confirmar no Xiaomi 14T o prompt de confirmação ao desligar proteção em aparelho com só rosto fraco mais PIN.
- [ ] Conferir no aparelho o painel de todos os endereços mortos com o botão Tailscale visível, o envio grande interrompido por erro no meio seguido de um novo envio, e o aviso de HTTP público junto do estado da senha em Credenciais.

## Revisão completa da 0.47.0: traduções (0.48.0)

- [x] Passada editorial nas traduções de inglês, espanhol e chinês simplificado: corrigidos os rótulos confirmados da revisão e as ocorrências do mesmo padrão achadas na varredura por glossário, incluindo Reload, Update, Light e Reply em inglês, Tailscale, desbloquear e credenciais em espanhol, e recarregar, tema claro, credenciais e os resumos ligada e desligada em chinês. Nenhuma chave nova e nenhum marcador mudou.
- [x] Mojibake do changelog chinês reparado: configuracao, blob: e data:, a conjunção entre itens e o trecho iniciado por cirílico, comparando cada versão com o inglês. O guarda novo no `LocalizationResourcesTest` afirma os valores corrigidos e a ausência dos padrões corrompidos.
- [x] Suíte completa, lint e builds: 353 testes JVM sem falhas, com a segunda corrida de `LocalizationResourcesTest` usando `--rerun-tasks`. `versionName=0.48.0` no Moto G52, instalado por cima da 0.47.1.
- [x] Conferência no Moto G52 nos três idiomas traduzidos com `cmd locale set-app-locales`: a descrição do atalho Recarregar apareceu corrigida em inglês, espanhol e chinês, sem crash, e o idioma foi restaurado ao padrão do sistema ao fim.
- [x] Conferir o changelog da 0.48.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos.

## Revisão completa da 0.47.0: refinamentos (0.48.1)

- [x] `SettingsPanel.bindSpinner` registra o listener na hora, sem `spinner.post`, confiando na guarda da seleção inicial que já existia. No Moto G52 a página Aparência abriu com o seletor de tema mostrando Seguir o sistema, o dropdown abriu as três opções e tocar na opção atual manteve a escolha sem recriar a tela.
- [x] `UpdateChecker` não segue mais redirecionamentos, e `UpdateDownloader` só aceita URL final em `github.com` ou em host terminado em `.githubusercontent.com` sobre HTTPS, conferida antes de salvar. As threads avulsas das duas classes ficam como estão, porque o cancelamento já é tratado e a frequência é baixa.
- [x] `AppShortcuts` define rank por posição e compara os atalhos publicados por mapa de id, com rank na comparação, então reordenação do launcher não força regravações à toa nem perde a ordem pretendida.
- [x] `DownloadRules.extensionForMime` devolve vazio para MIME concreto fora do mapa e mantém `bin` só para `application/octet-stream`. Casos novos no `DownloadRulesTest` para tipos de texto e SQL sem extensão inventada.
- [x] `CredentialsProbe` normaliza a base uma vez (barra final não duplica o caminho do status) e monta o `Accept-Language` a partir do idioma recebido, sem duplicar o fallback. Casos novos no `CredentialsProbeTest`.
- [x] Suíte completa, lint e builds: 356 testes JVM sem falhas. `versionName=0.48.1` no Moto G52, instalado por cima da 0.48.0, abrindo normal.
- [x] Conferir o changelog da 0.48.1 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Conferir no aparelho o toque muito rápido num seletor logo ao abrir a página em aparelho mais lento, trocando de fato a opção e conferindo a gravação.
- [ ] Depois de publicar a 0.48.1, conferir em Conta e recuperação o Verificar atualização contra o GitHub de verdade, e se houver versão nova, o download dela até antes do instalador.

## Reorganização interna: controladores da tela principal (0.49.0)

- [x] `DownloadBridgeController` novo no pacote principal, com a sessão blob da ponte, o nome pendente com validade de 5 segundos e o `DownloadListener`. A `MainActivity` mantém delegados finos com os mesmos nomes `bridgeDownload*`, então o `MainNotifyListener` não mudou.
- [x] `WebContextMenuController` novo no pacote principal, com o toque longo em link, imagem e imagem que é link, o diálogo e o `dismissDialog()` chamado no mesmo ponto do `onDestroy` anterior.
- [x] Suíte completa, lint e builds: 356 testes JVM sem falhas, sem caso novo, porque a mudança não altera comportamento. A `MainActivity` saiu de 1.723 para 1.594 linhas já descontando as fábricas dos controladores.
- [x] No Moto G52, a 0.49.0 instalada por cima abriu normal, um download blob de teste salvou em Downloads/DSH pela ponte nova e o toque longo real num link sintético abriu o menu Copiar link e Abrir no navegador. Arquivo de teste apagado ao fim.
- [x] Conferir o changelog da 0.49.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Conferir com o dedo no Xiaomi 14T o toque longo em imagem, imagem que é link e baixar imagem, que no Moto só foram exercitados no caminho de link.

## Menu flutuante da barra estilo Remote Desk (0.50.0)

- [x] Módulo novo `SIDEBAR_FLOATING_MENU` (`sidebarFloatingMenu`, desligado por padrão, filho de `SIDEBAR`) com linha no cartão Barra lateral e textos nos quatro idiomas. Desligado, a barra lateral é exatamente a anterior: nenhum caminho legado mudou.
- [x] Regras puras novas em `FloatingBarRules`, adaptadas do `PointerMath` do Remote Desk: encaixe na borda maior por retrato e paisagem, velocidade limitada a 4000 px por segundo, troca entre barra e bolinha preservando o centro, clamp da posição e posição normalizada persistida. Doze casos novos em `FloatingBarRulesTest`.
- [x] No Moto G52, com o módulo ligado por preferência só para o teste: a barra abriu expandida na borda direita, recolheu sozinha para a bolinha de 48 dp após cerca de 3 segundos sem toque, o toque na bolinha expandiu de volta com os mesmos botões, e o arrasto da bolinha para o meio da tela encaixou na borda esquerda na altura da soltura. Preferências restauradas idênticas ao backup ao fim (SHA-256 igual), com a barra legado de volta na borda direita.
- [x] Suíte completa, lint e builds: 368 testes JVM sem falhas. `versionName=0.50.0` no Moto G52.
- [x] Conferir o changelog da 0.50.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Conferir com o dedo no Xiaomi 14T: arrasto e encaixe da bolinha, impulso ao soltar, recolhimento automático durante o uso real, bolinha com o teclado aberto, reordenação expandida e o ponto de aviso de atualização sobre a bolinha recolhida.

## Correção do menu flutuante (0.50.1)

- [x] Relato do usuário reproduzido no Moto G52 com a 0.50.0: ao desligar o menu flutuante e fechar a barra antiga pela seta, a alça `restoreBar` saía da tela (nenhum nó da barra no dump e captura sem barra nem seta). Causa: a translação que posiciona a bolinha nunca era zerada na volta ao caminho antigo. Partida fria trazia a alça de volta, confirmando o resíduo só na sessão aberta.
- [x] Segundo defeito da mesma leva, visto em captura: com a barra flutuante expandida, a alça central `floatingGrip` ficava escondida atrás da barra (elevation de 4 dp no XML), então tocar nela não recolhia nem arrastava. Correção: elevation de 8 dp na alça e reset de translação e de descrição de acessibilidade da alça antiga na troca de modo, cobertos por `FloatingBarTransitionGuardTest` (3 casos, vistos falhando antes).
- [x] No Moto G52 com a correção, nas bordas direita e esquerda, pela tela Configurar: ligar o flutuante, desligar, fechar pela seta e a alça permaneceu na tela com limites dentro da tela, reabrindo a barra ao toque. Toque na alça central expandida recolheu para a bolinha, o arrasto da bolinha encaixou na borda e a rotação manteve a alça visível. Descrição de acessibilidade da alça voltou a ser a da barra antiga.
- [x] Suíte completa, lint e build: 371 testes JVM sem falhas. Preferências do aparelho restauradas idênticas ao backup (SHA-256 igual).
- [x] Conferir o changelog da 0.50.1 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Conferir com o dedo no Xiaomi 14T: repetir a sequência do relato (ligar o flutuante, desligar e fechar pela seta) e confirmar que a seta permanece na tela, além do toque e do arrasto da alça central com a barra expandida.

## Disconnected travado e altura da barra (0.50.2)

- [ ] Relato de outro aparelho na 0.50.1, sem o problema na 0.48.0: a pílula laranja Disconnected do DSH fica sem parar ao recarregar pelo botão da barra flutuante e ao trocar de app, mesmo com Reconectar sozinho e Recuperar o WebView sozinho ligados; e a Altura da barra não muda para 4 atalhos, presa em 8 ao reabrir a página. Modelo e versão do Android do aparelho não foram informados.
- [x] Mecanismo do Disconnected confirmado no cliente do DSH servido na página (`dsh-client-connection`): o controlador lê `navigator.onLine` ao instalar a vigia de rede e escuta `online` e `offline`; com a rede indisponível ele emite `disconnected` e espera o evento, sem nova tentativa. Se a carga começar com o navegador vendo nenhuma rede e nenhuma transição acontecer depois, a pílula fica para sempre.
- [x] Correção do seletor: o ouvinte de seleção do Spinner em `SettingsPanel.bindSpinner` voltou a ser registrado via `spinner.post`, como na 0.48.0, logo depois da seleção inicial. A 0.48.1 trocou para registro imediato confiando só na guarda de posição, e um evento inicial tardio pode gravar o valor anterior por cima da escolha em algumas versões do Android.
- [x] Correção da rede do WebView: `MainActivity.syncWebViewNetworkAvailable()` chama `web.setNetworkAvailable(...)` com a conectividade real do Android lida por `ConnectivityInspector` (inclui a VPN do `VpnNetworkTracker`), em `loadPath`, na carga inicial com URL salva e no `onResume` depois do `web.onResume()`, além do puxar para atualizar. Testes de guarda em `SettingsSpinnerGuardTest` (2 casos, vistos falhando antes).
- [x] No Moto G52 com a correção: escolher 4 atalhos gravou a preferência, mostrou o resumo 4 e a barra mediu 720 px de altura (`[940,832][1080,1552]`); depois de recarregar pelo botão da barra e de sair e voltar ao app, `navigator.onLine` continuou `true` e a página pronta pelo CDP, sem erro de ponte no logcat. Os sintomas não reproduziram no Moto G52 nem antes da correção, então a confirmação final depende do aparelho do relatante.
- [x] Suíte completa, lint e build: 373 testes JVM sem falhas.
- [x] Conferir o changelog da 0.50.2 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Confirmar no aparelho do relatante, com a 0.50.2 instalada: recarregar pelo botão da barra flutuante e trocar de app não deixam mais a pílula Disconnected, e escolher 4 atalhos muda a altura e permanece ao reabrir Configurar. Se o Disconnected continuar, pedir o teste de ligar e desligar o modo avião com o app aberto e o modelo com a versão do Android.
- [ ] Conferir com o dedo no Xiaomi 14T: escolher 4 atalhos na página Barra lateral e recarregar pelo botão da barra.

## Revisão do código: estado de erro, intenções pendentes, downloads e conectividade (0.51.0)

- [x] `clearPageState()` chamado nos quatro caminhos de erro do quadro principal, inclusive `showAuthError` e `onRendererGone`; o renderer morto também cancela intenções pendentes e não mostra mais o botão do Tailscale de forma fixa.
- [x] `onMainFrameError` cancela os quatro retriers e pausa o WebView retomado temporariamente para resposta ou aprovação; `dispatchApprovalAction` agora checa Activity encerrada.
- [x] `applyReplyAction` lê a URL atual uma única vez e o menu de contexto tem fallback de 250 ms quando o WebView não devolve o endereço do link, além de limpar o Handler no `onDestroy`.
- [x] Cancelamento, falha e conclusão de blob não dependem mais da página configurada, e sessões ociosas expiram em 5 minutos em `NativeDownload`.
- [x] `ConnectivityInspector` consulta as VPNs rastreadas quando falta capacidade de internet, separada da marcação de VPN ativa.
- [x] Testes de guarda novos em `MainErrorStateGuardTest` e `ConnectivityGuardTest` (7 casos, vistos falhando antes); suíte com 380 testes JVM, lint sem erros e build de debug.
- [x] No Moto G52: app abriu em 1,2 s sem crash, `navigator.onLine=true` e hooks ativos pelo CDP; um download blob de 1 MB interrompido por recarga não deixou temporário em `cache/downloads` e um segundo download de 4 KB salvou em `Downloads/DSH` com sucesso. Arquivo de teste removido e túnel CDP fechado ao fim.
- [x] Conferir o changelog da 0.51.0 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Confirmar no aparelho do relatante com a 0.51.0 instalada se a pílula Disconnected e a altura da barra presa em 8 deixam de ocorrer; se persistir, pedir modelo, versão do Android e o teste de alternar o modo avião com o app aberto.
- [ ] Conferir no Moto ou no Xiaomi os fluxos manuais de erro de autenticação, renderer morto e toque longo em imagem que é link, não exercitados nesta conferência.

## Revisão do código: barra lateral e menu flutuante (0.51.1)

- [x] `SideBarOrder.swapVisible` filtra chaves ocultas reinseridas por `fitOrder` antes de gravar a ordem; caso novo em `SideBarOrderTest` reproduziu `reload` duplicado e a perda da engrenagem antes da correção.
- [x] `updateBadgeVisibility` usa `floatingEnabled ? !floatingCollapsed : !barHidden` e `Host.isBarHidden()` devolve o estado recolhido no modo flutuante, mantendo ponto de aviso e reordenação com `barHidden` legado.
- [x] `buildLayout` calcula a altura útil menos os paddings de insets; `isHideSwipe` usa o lado real da bolinha; tocar durante a animação de encaixe reconcilia o centro lógico com a translação visual; `SideBarController.destroy()` é chamado no `onDestroy`.
- [x] `SideBarDragController` captura slots, contagem acima e altura da barra uma vez em `beginSideDrag`, reutilizando até soltar.
- [x] Testes de guarda novos em `FloatingBarGuardTest` (6 casos) e 1 caso novo em `SideBarOrderTest`, todos vistos falhando antes; suíte com 387 testes JVM, lint sem erros e build de debug.
- [x] No Moto G52: com `barHidden=true`, `barSlots=8`, `sidebarFloatingMenu=true` e atualização pendente, a bolinha e a barra expandida mantiveram o ponto azul; a barra expandida com teclado aberto ficou em `[940,553][1080,1833]`, dentro da área útil; desligar o flutuante, mostrar a barra e ocultar pela seta deixou a alça legada visível em `[960,1052][1080,1332]`. Preferências restauradas idênticas ao backup e túnel CDP removido.
- [x] Conferir o changelog da 0.51.1 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Conferir com o dedo no Xiaomi 14T e no Moto o arrasto longo de reordenação com a barra flutuante expandida e o deslize para ocultar com a bolinha encaixada na borda oposta; a emulação por `input touchscreen motionevent` não reproduziu o toque longo de 400 ms de forma confiável.

## Revisão do código: scripts injetados e BFCache (0.51.2)

- [x] `panel_state.js` zera `last = '00'` no `pagehide` e reenvia `panelState`, voltar, chat lateral e seleção de plano no `pageshow` com `event.persisted`.
- [x] `notify.js` envia `dismiss` de aprovação, pergunta e plano e zera as três chaves no `pagehide`, e chama `scan()` no `pageshow` persisted.
- [x] `mute.js` instala os listeners de `pagehide`/`pageshow` uma única vez sob `window.__dshMuteLifecycle` e deixou de atribuir `el.volume` ao silenciar e desmutar, preservando o volume definido pela página.
- [x] `voice.js` desconecta o `MutationObserver` e zera `observing` no `pagehide`, e reativa em `pageshow` persisted quando o ditado está ligado.
- [x] `PageScripts.appendShareFileChunk` testa `f.received+bytes.length>f.size` antes de empurrar o bloco e somar `f.received`.
- [x] Testes de guarda novos em `BfcacheScriptGuardTest` (5 casos, vistos falhando antes); `node --check` nos scripts, suíte com 392 testes JVM, lint sem erros e build de debug.
- [x] Conferir o changelog da 0.51.2 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Conferência no Moto G52 e no Xiaomi 14T pendente porque o aparelho de desenvolvimento estava ocupado por outro chat no momento desta leva: recarregar e voltar do BFCache com painel aberto e avisos antigos, alternar silêncio com mídia de volume baixo e interromper envio de arquivo por tamanho.

## Revisão do código: configurações, credenciais, notificações e atualizações (0.51.3)

- [x] `SettingsPanel` guarda `pendingStepUp` e oferece `shutdown()` chamado no `onDestroy` de `SetupActivity` e `SettingsDetailActivity`, com guarda de Activity destruída no sucesso.
- [x] `AppProfiles.applyOption` restringe tema a 0, 1 ou 2 e normaliza a duração da animação por `SettingOptions`; `AppConfig.ensureCredentialsMigrated` usa `remove.commit()` antes de marcar a migração concluída.
- [x] `UrlRules.validate` recusa `user:pass@host` e `UrlRules.redactUserInfo` oculta credenciais embutidas no relatório e na cópia do Diagnóstico.
- [x] `SettingsDetailActivity.onResume` recria quando o modo escuro efetivo diverge; a busca filtra individualmente os três botões da raiz; `ProfileSection` dispensa o `PopupMenu` no `shutdown()` e captura o snapshot de perfis na thread principal antes de exportar.
- [x] `UpdateNoticeManager.cancelPendingCheck` preserva `lastAttemptMs` e `cancelInFlightCheck` interrompe só a consulta em andamento; verificação manual mantém o timer e chama `syncUpdateNotification` ao achar versão nova.
- [x] `NotificationCenter.refreshVisibleAlerts` limpa avisos do DSH ao alternar `NOTIFY_PRIVATE` ou `LOCK_HIDE_NOTIFICATION_ACTIONS`, sem tocar no FGS nem no aviso de atualização; `SetupActivity` para o serviço antes de `cancelAll`; `NotifyService.updateLocks` protege o `WifiLock` e libera o wake lock na falha; `DshTileService.refresh` atualiza o bloco quando sessão ou serviço mudam; `UpdateDownloader` checa cancelamento nos callbacks postados.
- [x] Testes de guarda novos em `SettingsFinalReviewGuardTest` (12 casos) e 2 casos novos em `UrlRulesTest`, vistos falhando antes; suíte com 407 testes JVM, lint sem erros e build de debug.
- [x] No Moto G52: app abriu em 1,0 s sem crash, e buscar "notas" em Configurar mostrou só o botão **Notas de atualização** entre as ações da raiz. Preferências restauradas idênticas ao backup.
- [x] Conferir o changelog da 0.51.3 nos quatro idiomas. Entradas conferidas nos quatro arquivos.
- [ ] Conferir no aparelho com trava de tela: prompt de confirmação ao desligar proteção durante troca de tema, perfil importado com valores fora da faixa, URL com usuário e senha no Diagnóstico, retry de 15 minutos após erro de atualização, notificação do Android após verificação manual e ações/privacidade aplicadas a avisos já visíveis.

## Perfis de acesso (0.52.0)

- [x] Núcleo novo em `config`: `AccessProfile`, `AccessProfileRules` (até 5 perfis, nome de 1 a 30 caracteres, único sem diferenciar maiúsculas, nome inicial pelo host), `AccessProfileCodec` versão 1 com Properties e `AccessProfileStore` no arquivo separado `dsh_access.xml`, excluído de backup e transferência. Senha gravada com `CredentialCipher`; nenhuma senha em lista, log ou diagnóstico.
- [x] Migração idempotente: a conexão já configurada em `dsh_credentials` vira o único perfil inicial; nenhum perfil "PC", "Celular" ou local é criado automaticamente. `AppConfig.save` e `AppConfig.setAlternativeUrls` mantêm o perfil ativo sincronizado com o espelho.
- [x] Telas `AccessProfilesActivity` e `AccessProfileEditorActivity` em `credentials`, com bloqueio do app, tela segura, teste de conexão e validação. Entrada **Perfis de acesso** em Configurar > Conta e recuperação. O botão `sideServers` virou **Trocar perfil de acesso** na barra, ligado por padrão, com **Gerenciar perfis** e **Servidores**; a descrição acessível inclui o nome do perfil ativo.
- [x] Troca de perfil em caminho único na `MainActivity` (`reloadActiveAccess`): ativa o perfil, limpa cookies quando a conexão muda, cancela reconexão e failover, recalcula origens e re-registra a ponte, reseta o roteador para o primário, limpa o histórico do WebView ao carregar a nova página e recarrega. Testes novos em `AccessProfileRulesTest`, `AccessProfileCodecTest` e `AccessProfileGuardTest`, além de casos em `SettingsCatalogTest`, `ModuleRulesTest` e `ProfileSettingsTest`; `SideBarOrderTest` já cobria a inserção do botão.
- [x] Validação local: 419 testes JVM sem falhas, lint 0 erros (avisos e dica restantes já existiam), `assembleDebug` concluído e paridade de locales com 415 strings, 6 arrays e 2 plurais nos quatro idiomas.
- [x] Conferir o changelog da 0.52.0 nos quatro idiomas e atualizar o README.
- [ ] Verificação manual em aparelho pendente porque este ambiente não tem acesso ao Moto G52 nem ao Xiaomi 14T: instalar por cima da 0.51.3 e conferir a migração com um único perfil de nome derivado do host e `dsh_credentials.xml` idêntico; adicionar um segundo perfil, testar a conexão e alternar pelo botão da barra nos dois sentidos; conferir cookies, histórico e ponte `DSHNotify`; testar o limite de 5 perfis e a recusa do sexto; editar, renomear, excluir inativo e ativo e recusar excluir o único; conferir persistência após `am force-stop`; testar Restaurar padrões e perfis de aparência sem mexer nos perfis de acesso; conferir os quatro idiomas e os temas claro e escuro; testar bloqueio do app em aparelho com trava de tela.
- [x] Publicação 0.52.0 (versionCode 117): commit fb64ad2 na `main`, release pública v0.52.0. O primeiro APK publicado foi compilado em outro ambiente com uma chave de depuração diferente e o app instalado recusava a atualização com a mensagem "A assinatura do APK é diferente da assinatura do app instalado". O APK foi recompilado neste ambiente com a chave original, instalado por cima da 0.51.3 no Moto G52 e conferido com `versionName=0.52.0`. Pelo fluxo do próprio app na 0.51.3, a verificação baixou o APK corrigido e abriu o instalador do Android com "Quer atualizar esse app?", sem erro de assinatura. Asset substituído na release v0.52.0: `dsh-android-0.52.0-debug.apk` de 15122847 bytes e SHA-256 c89be1301d2c128b5ab2efdd168ab08e0b6acdf951ec7a617d77b891eee68948, com download público HTTP 200, tamanho e hash iguais ao arquivo local e certificado igual ao da 0.51.3. A CI do GitHub Actions passou no commit final da `main`.

- [x] Revisão manual parcial em 24/12 no Moto G52 (0.52.0): T01 passou (um perfil migrado pelo host, `dsh_credentials.xml` com hash inalterado), limite de 5 recusou o sexto com aviso e voltou a aceitar após excluir, validação de nome vazio e duplicado e de URL com esquema inválido funcionou, teste de conexão falhou em porta fechada e conectou a servidor local, perfil inativo não trocou a conexão ativa, a troca pela barra mostrou o perfil no aviso e manteve histórico 1 e ganchos ativos pelo CDP, e Credenciais e Endereços alternativos gravaram no perfil ativo e no espelho. Ficaram pendentes edição e renomeação do ativo, cookies por CDP, persistência após fechar, Restaurar padrões, perfis de aparência, os quatro idiomas, tema e bloqueio do app. Preferências do Moto restauradas idênticas ao backup.

## Endereço incompleto recusado (0.52.1)

- [x] `UrlRules.normalize` deixou de prepôr `http://` quando o texto já começa com `http:` ou `https:` mesmo sem `//`; assim, `validate` já não transforma `http:` em `http://http:` ao validar um valor normalizado. Credenciais, editor de perfil e store recusam `http://`, `https://` e `http:3080` em vez de salvar host `http`. Teste novo `recusaHostVazioMesmoDepoisDeNormalizar` em `UrlRulesTest`, visto falhando antes da correção.
- [x] Validação local: 420 testes JVM sem falhas, lint 0 erros, `assembleDebug` concluído.
- [x] Publicação 0.52.1 (versionCode 118): commit b7f3cd4 na `main`, hashes local e remoto idênticos, release pública v0.52.1 com `dsh-android-0.52.1-debug.apk` de 15123295 bytes e SHA-256 2c9ce456c7a34548303e0a6795838946e036a1a3eb7be0ffeb41c99e5b7baedc e download público HTTP 200 com tamanho e SHA-256 iguais ao local. O APK foi instalado por cima da 0.52.0 no Moto G52, conferido com `versionName=0.52.1` e certificado igual ao das releases anteriores; a CI do GitHub Actions passou no commit b7f3cd4.

## Bateria, rede e telas Material 3 (0.55.0)

- [x] Quatro lotes sem dependência nova no Gradle, executados em ordem, cada um com testes escritos antes (vermelho conferido) e suíte completa verde ao fim: 488 testes JVM sem falhas, lint 0 erros, `node --check` nos quatro scripts alterados e `assembleDebug` concluído.
- [x] Lote 1: `ensureCredentialsMigrated` marca a flag também sem migração pendente, `passUncached` sincroniza o perfil ativo após cada gravação de senha ou da marca de ilegível, `pass()` não fixa senha vazia em cache com erro de leitura. `reloadActiveAccess` com limpeza espera o callback de `removeAllCookies` (com geração contra troca rápida de perfil) antes de flush, reset e recarga. `onResume` retoma o WebView antes de reaplicar configurações quando o tema não exige recriação. `SecureScreen.apply` nas telas de configuração em `onCreate`, `buildContent` e `onResume`, e ao mudar bloqueio ou tela segura, aplicar perfil e restaurar padrões. Aviso não é mais suprimido com a tela acesa bloqueada sobre o app (regra pura `shouldSuppressWhileVisible`). Download de APK aborta no teto de 150 MB ou no tamanho declarado.
- [x] Lote 2: `NotificationRules.shouldKeepService` recebeu `appVisible` e o serviço só roda em segundo plano; `onPause` sincroniza antes de pausar o WebView e `bridgeSessionState` pausa o WebView quando o serviço para em segundo plano no modo inteligente. `PageFeatures.applyLive` compara os dez campos de `PageState`. Helpers de estilo usam `(document.head||document.documentElement)` e `applyTextSize` não insere tag vazia. `notify.js` captura o nome do chat só na transição ou com o nome vazio; `panel_state.js` checa largura antes do estilo computado; `mute.js` sem `this.volume = 0` no patch de `play`; `download.js` com erro no início recusado, `addEventListener` único com fallback e blocos de 258 KB.
- [x] Lote 3: `HttpAuthRules` e `WebErrorRules` puras (desafios já respondidos com credenciais não contam como falha; `ERROR_UNSUPPORTED_SCHEME` ignorado). `CredentialsProbe` registra a conexão ativa e `FailoverController.cancel()` desconecta na hora, captura `RejectedExecutionException` retornando falso e avisa `onAllFailed()` em `RuntimeException` sem cancelamento. ETag persistido em `UpdateNoticeStore`, `If-None-Match` só sem pendência sem release em memória, e 304 com pendência reaproveita o cache ou falha sem apagar o aviso. Sidebar flutuante persiste recolhido/expandido, reconcilia o centro pela bolinha só recolhida e pela alça expandida, e `SideBarController.onPause()` é chamado pela `MainActivity`.
- [x] Lote 4: popups de seleção extraídos para `MainPickerDialogs` com `Host` e `dismissAll()` no `onDestroy`. Credenciais, Perfis de acesso, editor de perfil e Diagnóstico viraram `AppCompatActivity` com tema `@style/AppTheme.Settings`, `ThemeUtil.applySettings` e `MaterialAlertDialogBuilder` onde havia diálogo. Mensagens de formulário unificadas em `CredentialFormMessages`, usado por Credenciais, editor e Configurar. `VpnNetworkTracker.snapshot()` sem o `synchronized` redundante.
- [ ] Conferir no Moto G52: telas migradas abrem nos temas claro e escuro com a cor de destaque configurada (Credenciais, Perfis de acesso, editor e Diagnóstico); popups de trocar perfil e servidor abrem e trocam a conexão; aprovar com tela acesa bloqueada mostra o aviso; barra flutuante recolhida e expandida sobrevive a fechar e reabrir o app; troca rápida de perfil de acesso não recarrega com cookies do servidor anterior.
- [ ] Conferir no Xiaomi 14T: mesmos itens visuais e de toque, com o dedo, nos dois temas, incluindo a alça da barra flutuante perto das bordas superior e inferior.
- Publicação 0.55.0 (versionCode 123): commit 8aae278 na `main`, com hashes local e remoto idênticos; APK debug 15201175 bytes, SHA-256 `28c7c8b698500a86a569d50f5de2c9531691b171292ae0f59c2c546fdfb23106`, download público HTTP 200 com tamanho e hash iguais ao local; assinatura de depuração original conferida (`apksigner`, certificado SHA-256 `705f8c9e9667401b202eb452e1206ccd40a71c655c8322ec7fdf2ddf2283d641`); `versionName=0.55.0` instalado no Moto G52 por cima da 0.54.2 e app aberto pela tela principal (TotalTime 1143 ms); release v0.55.0 publicada.

## Ícone de notificação com a baleia (0.54.2)

- [x] O ícone pequeno das notificações agora é a silhueta da baleia do DeepSeek. Desenho novo `res/drawable/ic_notification_whale.xml`: vetor branco de 24 dp com `fillType="evenOdd"`, corpo opaco e barriga e olho vazados, traçado a partir de `res/drawable-nodpi/ic_launcher_deepseek.png` por limiar de escuridão com simplificação de contorno; o ponto do olho foi descartado porque em 24 dp ele vira ruído. O PNG do launcher não serve direto como ícone pequeno porque o fundo é opaco (alfa 255 na imagem toda) e o Android tinge o ícone só pela forma.
- [x] Os sete construtores de `NotificationCenter` usam `R.drawable.ic_notification_whale`: aviso principal, versão pública de privacidade, falha de ação, notificação do serviço, timeout do serviço, atualização disponível e download salvo. Canais, ids, cor de destaque, ações e deduplicação não mudaram.
- [x] O sino continua no bloco de Configurações Rápidas (`AndroidManifest.xml`) e no ícone da seção Avisos em Configurar (`SettingsPanel.iconForCard`); nenhum dos dois arquivos mudou.
- [x] Guarda nova `NotificationIconGuardTest` (3 casos), vista falhando antes da implementação: vetor da baleia branco, 24 dp e `evenOdd` com pelo menos três subcaminhos dentro do viewport; sete usos da baleia e nenhum do sino em `NotificationCenter`; sino preservado no manifesto, no `SettingsPanel` e em `ic_notification.xml`. Suíte completa: 450 testes JVM sem falhas, lint 0 erros.
- [x] No Moto G52: APK de depuração instalado por cima da 0.54.1, app aberto em cerca de 1,5 s, permissão de avisos já concedida. A notificação do serviço (id 2001) apareceu na seção silenciosa da gaveta com a baleia reconhecível (recorte ampliado conferido), e o registro do sistema mostra `icon=RESOURCE id=0x7f0800bb`, que o `aapt2 dump resources` confirma ser `drawable/ic_notification_whale`. Na barra de status a baleia ficou atrás do ponto de excesso, porque há mais ícones silenciosos que cabem. As cinco preferências do aparelho ficaram idênticas ao backup (SHA-256 conferido, sem restauração necessária).
- [ ] Conferir no Xiaomi 14T, com o dedo, a baleia na barra de status e na gaveta com um aviso comum (aprovação, pergunta, plano ou fim de turno), nos temas claro e escuro e com cor de destaque trocada; confirmar também a tela bloqueada com privacidade ligada.
- Publicação 0.54.2 (versionCode 122): commit 1e91388 na `main`, com hashes local e remoto idênticos; APK debug 15190707 bytes, SHA-256 `9887af1f33302c980bbbbb1076887efbef56c8b26b77238ac8283d908fc420e7`, download público HTTP 200 com tamanho e hash iguais ao local; assinatura de depuração original conferida (`apksigner`, certificado SHA-256 `70:5f:8c:9e:96:67:40:a7...`); `versionName=0.54.2` instalado no Moto G52 por cima da 0.54.1 e app aberto com a notificação do serviço ativa; release v0.54.2 publicada.

## Ícone próprio por perfil de acesso no popup (0.54.1)

- [x] As linhas de perfil não repetem mais o `ic_servers` do cabeçalho. `AccessProfileIconRules` (pura) traduz o nome do perfil para um tipo: a primeira palavra reconhecida da esquerda para a direita decide, com monitor para computador, pc, desktop, notebook, laptop, mac e imac; celular para celular, telefone, phone, smartphone, moto, galaxy, iphone e android; casa para casa, home e lar; maleta para trabalho, work, escritorio, office e empresa; e conta como padrão para nome vazio, nulo ou sem combinação. Normalização sem acentos e sem maiúsculas vem de `SettingsSearchRules.normalize`.
- [x] `MainActivity.pickerIconFor` mapeia o tipo para `ic_device_monitor`, `ic_device_phone`, `ic_home`, `ic_work` ou `ic_account`, e `inflatePickerRow` recebe o desenho da linha. As linhas do seletor de servidores continuam com `ic_servers`, e o cabeçalho dos dois popups mantém o ícone de servidores uma única vez. O layout `item_access_profile_picker.xml` nasce com `ic_account`.
- [x] Guarda em `AccessProfileGuardTest` e teste puro novo `AccessProfileIconRulesTest` (4 casos): os cinco tipos, maiúsculas e acentos, a regra da primeira palavra reconhecida e o retorno para conta. Suíte completa: 447 testes JVM sem falhas, lint 0 erros, paridade com 436 strings, 7 arrays e 2 plurais.
- [x] No Moto G52, com backup das cinco preferências em `/tmp` e restauração por SHA-256 idêntico: perfis temporários Computador, Celular e Casa lado a lado com monitor, celular e casa nos temas claro e escuro, marca no perfil ativo e cabeçalho com o ícone de servidores uma única vez. Preferências restauradas e backups temporários apagados ao fim.
- [ ] Conferir no Xiaomi 14T, com o dedo, os ícones dos perfis de verdade Computador e Celular no popup, nos temas claro e escuro.
- Publicação 0.54.1 (versionCode 121): commit f187952 na `main`, com hashes local e remoto idênticos; APK debug 15189115 bytes, SHA-256 `188ac375e53ef3ca407da2fb3f09ee247fbc8fc00e848de77f2ca63f598a29c6`, download público HTTP 200 com tamanho e hash iguais ao local; assinatura de depuração original conferida; `versionName=0.54.1` instalado no Moto G52; release v0.54.1 publicada.

## Popup de trocar perfil de acesso renovado (0.54.0)

- [x] O seletor aberto pelo botão `sideServers` virou um `Dialog` customizado em `MainActivity.showAccessProfileSelector`, com layout `dialog_access_profiles.xml` e linhas `item_access_profile_picker.xml`: ícone em quadrado tingido com o contêiner da cor de destaque, nome do perfil, endereço com `UrlRules.redactUserInfo`, confirmação `ic_check_circle` no perfil ativo e altura mínima de 64 dp. O rodapé tem Cancelar, Servidores em tom suave somente quando há mais de um servidor configurado, e Gerenciar perfis preenchido na cor primária, todos com 48 dp.
- [x] O seletor de servidores usa o mesmo padrão em `showServerSelector` com `dialog_server_selector.xml`: título existente, endereço sem dados embutidos, marca no endereço ativo e Cancelar, chamando `selectManualServer` com o endereço original.
- [x] Comportamento preservado: guardas de `sessionRouter` nulo e lista vazia, fechamento do diálogo anterior, campos `Dialog` dispensados no `onDestroy`, toque no perfil ativo só fecha, toque em outro perfil chama `switchAccessProfile` sem alteração, Gerenciar abre `AccessProfilesActivity` com `REQ_ACCESS_PROFILES` e Servidores condiciona a `configuredServers().size() > 1`.
- [x] `ThemeUtil.accentContainerColor` e `accentOnContainerColor` novos mapeiam as cinco cores nos dois modos. O popup aplica as cores por código a partir de `ThemeUtil.isDark` e `accentIndex`, porque a MainActivity usa o tema de plataforma e não os atributos Material dos menus. Textos do layout usam `?android:attr/textColorPrimary` e `textColorSecondary`.
- [x] Guarda nova em `AccessProfileGuardTest` (5 casos): os dois seletores inflam os layouts novos, usam `UrlRules.redactUserInfo` na exibição, mantêm troca e gerenciamento, dispensam os campos no `onDestroy`, têm alvos de toque nos layouts e não usam mais `setSingleChoiceItems`. Suíte completa: 443 testes JVM sem falhas, lint 0 erros e paridade com 436 strings, 7 arrays e 2 plurais.
- [x] No Moto G52, com backup das cinco preferências em `/tmp` e restauração por SHA-256 idêntico: popup claro com Índigo conferido em captura; tema escuro forçado para o teste com Esmeralda conferido em captura; dois perfis temporários conferidos com nome e endereço; botão Servidores visível com endereço alternativo temporário e seletor de servidores aberto e cancelado; Gerenciar perfis abriu a tela de gerenciamento; tocar no perfil ativo só fechou; tocar no perfil temporário gravou `activeId=2` e recarregou. Preferências restauradas e backups temporários apagados ao fim.
- [x] O popup **Opções** ao lado do perfil em Configurar usa `ThemeOverlay.Dsh.ProfilePopupMenu` sobre `Widget.Material3.PopupMenu`, com fundo `bg_profile_options_popup.xml` arredondado em 16 dp na cor `colorSurface` com contorno, gravidade no fim e a ação Excluir em `ForegroundColorSpan` na cor de erro do tema. `ProfileSection.showProfileOptions` continua com o mesmo `activePopup`, dispensado no `shutdown` e antes de outro popup ou diálogo. Guarda nova em `SettingsFinalReviewGuardTest`.
- [x] No Moto G52, com perfil temporário criado pela tela e preferências restauradas por SHA-256 idêntico: popup de Opções conferido em captura no tema claro e no escuro, com Excluir em vermelho nos dois.
- [ ] Conferir no Xiaomi 14T, com o dedo, o popup nos temas claro e escuro, a troca entre dois perfis de verdade e o seletor de servidores com endereços reais.
- [ ] Se o visual da tela Gerenciar perfis e do editor continuar destoando, redesenhar essas telas em etapa própria. Nesta leva elas ficaram fora do escopo, como aprovado no plano.
- Publicação 0.54.0 (versionCode 120): commits 4b3020f e c511c84 na `main`, com hashes local e remoto idênticos; APK debug 15182753 bytes, SHA-256 `9bbdcc61081b42f808dfea2646727d79805042d7feaaaa18225470b451e9fa5f`, download público HTTP 200 com tamanho e hash iguais ao local; assinatura de depuração original conferida; `versionName=0.54.0` instalado no Moto G52; release v0.54.0 publicada com o popup de Opções já incluído.

## Menus renovados e cor de destaque (0.53.0)

- [x] Paleta própria de Configurar em `colors.xml` e `themes.xml`, com cinco cores de destaque nos modos claro e escuro e sobreposições de tema. Teste novo `AccentPaletteTest` confere os dez pares e o contraste WCAG; a paleta base também é conferida em claro e escuro.
- [x] Estrutura de Configurar em linhas limpas: seção com ícone em quadrado arredondado, resumo, interruptor e seta; página com cabeçalho próprio, títulos de grupo e linhas sem cartão em volta. O cartão cinza por seção saiu; ficam cartão de perfil, banner e chamadas de aviso. Ícones novos do Google Material Design Icons entraram com `THIRD_PARTY_NOTICES.md` e `licenses/APACHE-2.0.txt`.
- [x] A seção **Aparência e toque** mantém Tema, Modo toque, Tamanho do texto do DSH, Vibração leve, Shell mobile, Enter cria nova linha e Ditado por voz, agora agrupados em Visual, Toque e leitura, e Celular e entrada. A linha nova **Cor de destaque** tem o texto de apoio, `Spinner` nativo e bolinha decorativa com a cor escolhida.
- [x] `Cor de destaque` é uma opção inteira em `AppConfig` (`accentColor`, padrão Índigo), campo de `ProfileSettings`, captura e aplicação em `AppProfiles`, validação em `SettingOptions` e busca indexada em `SettingsPanel`. `AppConfig.resetDefaults` limpa a cor e os perfis antigos sem a chave continuam aceitos.
- [x] Recriação de Configurar ao trocar tema ou cor: `SetupActivity` e `SettingsDetailActivity` comparam o modo escuro e o índice de cor aplicados e recriam uma vez, preservando rolagem e busca. A MainActivity e o WebView não são recriados pela cor. As guardas antigas de `SettingsPanel`, `bindSpinner`, `ProfileResetLayoutTest` e `SettingsFinalReviewGuardTest` continuam passando; `SettingsAppearanceGuardTest` cobre o mapeamento da cor na busca e na gravação, a recriação e o campo de perfil.
- [x] No Moto G52 (0.53.0 de teste, versionCode 119): Configurar e as sete páginas abriram em português, espanhol, chinês e inglês, nos temas claro e escuro. A lupa abriu o campo arredondado, buscar `esmeralda` mostrou Aparência e toque e abriu a página já na linha Cor de destaque. Trocar Índigo para Esmeralda gravou `accentColor=1`, recriou a página mantendo a rolagem e recoloriu a raiz e os interruptores; trocar a cor para Azul e aplicar um perfil salvo com Esmeralda voltou para Esmeralda e recriou a tela. O interruptor mestre de Barra lateral alternou na lista sem abrir a página e o mestre desligado mostrou o aviso e os filhos desabilitados. Endereços alternativos abriu o diálogo e cancelou sem alterar dados.
- [x] Fonte do sistema em 200%: o título Perfil deixou de se espremer contra Restaurar padrões e o botão passou a quebrar em duas linhas; a página Aparência e toque manteve cabeçalho, seletores e interruptores legíveis, sem corte.
- [x] Correções da revisão fresca do diff: o rótulo de uma opção não é mais um alvo de toque separado, então tocar no texto não alterna um filho desabilitado; as chamadas de aviso passaram a usar a superfície de cartão, com contraste AA; o resumo das seções deixou de ser limitado a três linhas; e o changelog foi corrigido para dizer que a barra lateral mantém o comportamento com o acabamento novo de superfície e borda.
- [x] Preferências do Moto restauradas idênticas ao backup em `dsh.xml`, `dsh_profiles.xml`, `dsh_credentials.xml`, `dsh_access.xml` e `dsh_update_notice.xml` (SHA-256 iguais), idioma do app de volta ao padrão e fonte em 100%.
- [x] Suíte completa, lint e build: 437 testes JVM sem falhas, lint 0 erros, `assembleDebug` concluído e paridade de idiomas confirmada em 436 strings, 7 arrays e 2 plurais. Changelog 0.53.0 conferido nos quatro idiomas.
- [ ] Conferir no Xiaomi 14T, com o dedo, os temas claro e escuro, a leitura em fonte grande, o toque nas linhas e setas, a troca de cor e a sensação geral dos menus.
- [ ] Conferir no Moto G52 o seletor de arquivos de Exportar perfis e Importar perfis levando `setting.accentColor` no arquivo gerado; o ida e volta do códec já está coberto por teste JVM e o perfil com cor foi salvo e aplicado pela tela.
- [ ] Conferir visualmente no Moto ou no Xiaomi o diálogo de confirmação de Restaurar padrões e o estado vazio da busca com o tema novo.
- [x] Publicação 0.53.0 (versionCode 119): commits c2b2d5b e e582b22 na `main`, com hashes local e remoto idênticos. APK debug final de 15167187 bytes e SHA-256 7cc555d9ee4c727cdf0957bd386a713bded3ebd0e569adbe1b9df72be83322c1, com certificado de depuração original (70:5F:8C:9E:96:67:40:1B:20:2E:B4:52:E1:20:6C:CD:40:A7:1C:65:5C:83:22:EC:7F:DF:2D:DF:22:83:D6:41). O APK foi instalado por cima no Moto G52 (versionName=0.53.0) e abriu em 0,98 s sem crash novo; o download público da release v0.53.0 respondeu HTTP 200 com tamanho e SHA-256 iguais ao arquivo local. A CI do GitHub Actions passou no commit e582b22.

## Modernização visual Material 3 (0.56.0)

- [x] No Moto G52 (Android 13), a 0.56.0 foi instalada por cima da 0.55.0 e abriu na tela principal; Configurar abriu nos temas claro e escuro, com `MaterialSwitch`; o diálogo de Tema mostrou Seguir o sistema, Claro e Escuro; o diálogo de Cor de destaque mostrou as seis opções; escolher Dinâmica (sistema) gravou `accentColor=5`, recriou a página e aplicou as cores dinâmicas claras e escuras no preview, nos ícones e nos controles; o painel inferior de perfil abriu com alça, título, cartão ativo destacado e check, Gerenciar perfis e Cancelar, e fechou no Cancelar; Credenciais abriu com campos com contorno, ícone de exibir senha e botões Material; as preferências originais foram restauradas com SHA-256 idêntico ao backup.
- Publicação 0.56.0 (versionCode 124): commits 38951c3 (lote 1), f6ee86c (lote 2), 815260f (lote 3), 99fc841 (lote 4) e 7c9fa38 (versão, changelogs, README e checklist) na `main`, com hashes local e remoto idênticos em cada envio e CI verde nos cinco commits (51938022277, 51938735092, 51941477009, 51942278664 e 51943785639). APK debug de 15207954 bytes, SHA-256 `f42efe66abdf146da5bf75adf835e2b8325ad2f8d7050cc9619d08b46abfb1ec`, release v0.56.0 publicada com download público HTTP 200 e tamanho e hash iguais ao arquivo local; assinatura de depuração original conferida (`apksigner`, certificado `705f8c9e9667401b202eb452e1206ccd40a71c655c8322ec7fdf2ddf2283d641`); `versionName=0.56.0` instalado no Moto G52 por cima da 0.55.0.
- [ ] Abrir Configurar nos temas claro e escuro e conferir os `MaterialSwitch`, as escolhas em diálogo (Tema, Cor de destaque, Barra lateral, Animação, Tamanho do texto e Tempo de bloqueio), o estado desligado pelo pai com alpha 0.5 e a busca filtrando os seis rótulos de cor.
- [ ] Credenciais, Perfis de acesso, editor de perfil, Diagnóstico e diálogos de nome e endereços: campos com contorno, toggle de senha, botões Material e hierarquia de ações.
- [ ] Diálogo de atualização: barra de progresso Material nos modos indeterminado e determinado.
- [ ] Em Aparência e toque, conferir as cinco paletas fixas e Dinâmica (sistema) nos temas claro e escuro, o preview de cor e o fallback sem cores dinâmicas.
- [ ] Trocar a cor de destaque nas configurações e voltar à tela principal sem recriá-la: conferir retry, barra de progresso, bolinha de atualização, destaque de arrasto e a barra lateral.
- [ ] Bottom sheets de perfil, servidor e menu de contexto: alça de arrasto, título, destaque do item ativo, gerenciar perfis, cancelar, tocar fora, voltar do sistema, girar a tela com o painel aberto e ausência de `WindowLeaked`.
- [ ] Tela principal nos temas claro e escuro, em tela cheia e em janela normal, com o painel de erro, ícone de status, botões e `btnTailscale` condicional; barra de progresso de 3 dp sem margem.
- [ ] Busca com as três velocidades e rotação durante a transição; abrir e fechar a barra nos dois lados; modo flutuante com encaixe e recolhimento; ícones de tela cheia e silêncio na abertura fria e nas trocas.
- [ ] Perfis antigos sem accent e perfis com accent 5; exportar e importar perfis; conferir nos quatro idiomas.
- [ ] Conferir no Xiaomi 14T, com o dedo, os mesmos itens visuais e de toque.

## Release

- [x] Baixar o APK da release e conferir o status 200 e o sha256. Na 0.41.1: status 200, 14943445 bytes e sha256 igual ao arquivo local. Na 0.41.2: status 200, 14943263 bytes e sha256 igual ao arquivo local. Na 0.41.3: status 200, 14943791 bytes e sha256 igual ao arquivo local. Na 0.41.4: status 200, 14944315 bytes e sha256 igual ao arquivo local. Na 0.42.0: status 200, 14954556 bytes e sha256 igual ao arquivo local. Na 0.42.1: status 200, 14954884 bytes e sha256 igual ao arquivo local. Na 0.43.0: status 200, 15177086 bytes e sha256 igual ao arquivo local. Na 0.43.1: status 200, 14977313 bytes e sha256 igual ao arquivo local. Na 0.43.2: status 200, 14976189 bytes e sha256 igual ao arquivo local. Na 0.44.0: status 200, 14993429 bytes e sha256 igual ao arquivo local. Na 0.44.1: status 200, 14994361 bytes e sha256 igual ao arquivo local. Na 0.44.2: status 200, 14995277 bytes e sha256 igual ao arquivo local. Na 0.44.3: status 200, 14995605 bytes e sha256 igual ao arquivo local. Na 0.44.4: status 200, 15003037 bytes e sha256 igual ao arquivo local. Na 0.45.0: status 200, 15008709 bytes e sha256 igual ao arquivo local. Na 0.46.0: status 200, 15010141 bytes e sha256 igual ao arquivo local. Na 0.47.0: status 200, 15016893 bytes e sha256 igual ao arquivo local. Na 0.47.1: status 200, 15022041 bytes e sha256 igual ao arquivo local. Na 0.48.0: status 200, 15022369 bytes e sha256 igual ao arquivo local. Na 0.48.1: status 200, 15024405 bytes e sha256 igual ao arquivo local. Na 0.49.0: status 200, 15028605 bytes e sha256 igual ao arquivo local. Na 0.50.0: status 200, 15104873 bytes e sha256 igual ao arquivo local. Na 0.50.1: status 200, 15048820 bytes e sha256 igual ao arquivo local. Na 0.50.2: status 200, 15050340 bytes e sha256 igual ao arquivo local.
- [x] `adb shell dumpsys package dev.markus.dsh | grep versionName` mostra a versão publicada. Na 0.41.1: `versionName=0.41.1` no Moto G52. Na 0.41.2: `versionName=0.41.2` no Moto G52. Na 0.41.3: `versionName=0.41.3` no Moto G52. Na 0.41.4: `versionName=0.41.4` no Moto G52. Na 0.42.0: `versionName=0.42.0` no Moto G52. Na 0.42.1: `versionName=0.42.1` no Moto G52. Na 0.43.0: `versionName=0.43.0` no Moto G52. Na 0.43.1: `versionName=0.43.1` no Moto G52. Na 0.43.2: `versionName=0.43.2` no Moto G52. Na 0.44.0: `versionName=0.44.0` no Moto G52. Na 0.44.1: `versionName=0.44.1` no Moto G52. Na 0.44.2: `versionName=0.44.2` no Moto G52. Na 0.44.3: `versionName=0.44.3` no Moto G52. Na 0.44.4: `versionName=0.44.4` no Moto G52. Na 0.45.0: `versionName=0.45.0` no Moto G52. Na 0.46.0: `versionName=0.46.0` no Moto G52. Na 0.47.0: `versionName=0.47.0` no Moto G52. Na 0.47.1: `versionName=0.47.1` no Moto G52. Na 0.48.0: `versionName=0.48.0` no Moto G52. Na 0.48.1: `versionName=0.48.1` no Moto G52. Na 0.49.0: `versionName=0.49.0` no Moto G52. Na 0.50.0: `versionName=0.50.0` no Moto G52. Na 0.50.1: `versionName=0.50.1` no Moto G52. Na 0.50.2: `versionName=0.50.2` no Moto G52.

## Lançamento 1.0.0 (build release)

Pré-requisitos: configurar `keystore.properties` na raiz (fora do Git) ou as
variáveis `DSH_KEYSTORE_FILE`, `DSH_KEYSTORE_PASSWORD`, `DSH_KEY_ALIAS` e
`DSH_KEY_PASSWORD`; rodar `./gradlew clean testDebugUnitTest testReleaseUnitTest lint assembleRelease`;
conferir com `apksigner verify --print-certs` que o APK é assinado pela chave
de release escolhida. Sem keystore local, o `assembleRelease` gera somente o
APK sem assinatura para validar R8 e `shrinkResources`.

- [ ] Instalação limpa do APK de release em aparelho sem o app: abre Credenciais, salva endereço/usuário/senha, testa conexão e carrega o DSH.
- [ ] Quem vem de `-debug.apk`: exportar os perfis antes, desinstalar a build debug, instalar o release e importar os perfis pelo seletor SAF; confirmar que o arquivo escolhido aparece mesmo em gerenciadores que só expõem `application/octet-stream`.
- [ ] Migração de preferências do debug para release: confirmar que o release limpo não herda dados do debug e que os perfis importados aplicam tema, accent, barra, texto e avisos.
- [ ] Basic Auth: primeiro carregamento sem diálogo do sistema, sub-recursos pedindo autenticação ao mesmo tempo sem erro falso, senha errada bloqueando após o limite configurado e senha correta voltando a abrir.
- [ ] Failover: primário fora, alternativo vivo; com **Trocar de endereço sozinho** ligado, o failover escolhe o alternativo antes de qualquer reconnect de 3 s; com todos mortos, o painel de erro aparece e só então o reconnect automático é agendado se **Reconectar sozinho** estiver ligado.
- [ ] Erro SSL/TLS: servir um certificado inválido em um endereço HTTPS configurado; o app deve cancelar a conexão e mostrar a mensagem de certificado inválido na tela principal, nunca prosseguir; voltar a um servidor válido em **Tentar de novo**.
- [ ] Barra flutuante em retrato e paisagem: expandir, recolher por 3 s e arrastar nos dois lados; a bolinha deve continuar encaixada na borda, com os quatro cantos arredondados e o ponto de atualização com borda da superfície; ao arrastar expandida, o estado recolhido deve persistir ao reabrir.
- [ ] Tela cheia e edge-to-edge no Android 13 e 15/16: ligar e desligar a tela cheia, girar a tela, conferir recorte inferior/teclado sem faixa perdida, barras transientes por gesto e o WebView voltando estável.
- [ ] Notificações: pedir permissão, gerar aprovação/pergunta/plano/fim de turno, usar **Permitir**, **Rejeitar** e **Responder**; com o app bloqueado aguardando autenticação, confirmar que a resposta não some em silêncio e mostra o aviso para abrir/desbloquear ou responder manualmente.
- [ ] Bloqueio por biometria: ativar **Bloquear o app**, sair e voltar; LockActivity única (`singleTop`), tela segura, erro de biometria visível, cancelamento encerrando a tarefa e sobrevivência a rotação/mudança de uiMode.
- [ ] Downloads via Tailscale: HTTP pelo DownloadManager em `Downloads/DSH`, `blob:`/`data:` pela ponte (inclusive o exportTree que revoga a URL logo depois do clique), menu de contexto e desligar **Downloads nativos** para confirmar que o gancho de clique para de agir.
- [ ] Fluxo de atualização via GitHub Releases: **Verificar atualização**, baixar APK com validação de tamanho/SHA-256/GitHub redirects, permissão de instalar apps desconhecidos, recriar a tela e manter a instalação pendente ao voltar.
- Publicação 1.0.0 (versionCode 125): commit 9868252 na `main`, com hash local e remoto idênticos. Release v1.0.0 publicada com o asset único `dsh-android-1.0.0-release.apk` de 3.228.783 bytes, SHA-256 `cc3301dc1086ca402d08e3773282b6c87769ba6882a408783ce4359caf98152a`, assinado com certificado de release SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246` (keystore configurado fora do repositório e fora do Git). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local; tag `v1.0.0` apontando para o commit 9868252 da `main`. A tentativa de publicar um asset `-debug.apk` paralelo foi removida por decisão do usuário de manter um único APK de release; builds `-debug.apk` antigas precisam de migração manual única: exportar perfis antes de desinstalar, instalar o APK de release e importar os perfis. Da 1.0.0 em diante as próximas releases reutilizam a mesma chave de release e atualizam por cima. Conferência manual no aparelho da build release assinada ficou pendente.


## Perfis completos com perfis de acesso e exportação protegida (1.1.0)

- [ ] Criar um segundo perfil de acesso, mudar as opções de Segurança (bloqueio do app, tempo de bloqueio, privacidade e avisos de segurança), esconder a barra e mover a barra flutuante; salvar como perfil; alterar tudo; aplicar o perfil e conferir a restauração completa, inclusive os perfis de acesso e o ativo, sem reabrir o app. Se a conexão ativa mudar, a tela principal recarrega.
- [ ] Aplicar um perfil anterior à criação de um perfil de acesso (o perfil removeria o atual): aparece a confirmação de substituição; cancelar não altera nada; confirmar restaura o conjunto do perfil.
- [ ] Em aparelho com trava de tela, com a confirmação para desligar proteção ligada: aplicar um perfil que desliga o bloqueio do app pede biometria ou senha; cancelar ou dar erro não altera nada; confirmar aplica.
- [ ] Exportar perfis com senha: o arquivo não contém endereço, usuário, senha nem valores de configuração legíveis (conferir abrindo o texto). Importar com a senha errada mostra o erro dentro do diálogo e permite tentar de novo; com a senha certa, os perfis entram.
- [ ] Importar um arquivo exportado pela 0.56.0 ou 1.0.0: não pede senha, importa só as configurações antigas e ignora campos novos escritos à mão no arquivo.
- [ ] Conferir barra oculta e barra flutuante aplicadas por perfil sem reabrir o app, nos temas claro e escuro e nos quatro idiomas.
- [ ] No Xiaomi 14T, com o dedo: salvar e aplicar perfil completo, confirmar substituição de perfis de acesso e o pedido de biometria ao desligar o bloqueio por perfil.
- Publicação 1.1.0 (versionCode 126): commit a7582b3 na `main`, com hashes local e remoto idênticos. Release v1.1.0 publicada com o asset único `dsh-android-1.1.0-release.apk` de 3254711 bytes, SHA-256 `12d1346b9e3ee2c4df800b6cebecf03d91aec721b5d4567128901f6d2c36ba01`, assinado com o mesmo certificado de release da 1.0.0 (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 576 testes JVM sem falhas em debug e release, lint sem erros de código. Conferência manual no aparelho ficou pendente nos itens acima.

## Tela de ajuda para erros de conexão (1.2.0)

- [x] Tailscale desligado, abertura a frio no Moto G52: o painel de ajuda abre na hora pela pré-checagem, sem a página padrão do WebView e sem a espera longa de conexão. Título, lista com o passo de abrir o Tailscale, detalhes com VPN desligada e botões Tentar de novo, Testar conexão, Abrir Tailscale e Diagnóstico. O botão Abrir Tailscale abre o aplicativo (declarado `<queries>` no manifesto; antes retornava “não encontrado” pela visibilidade de pacotes do Android). Conectar e tocar em Tentar de novo carrega o DSH.
- [x] Tailscale desligado no meio da sessão e recarregar pela barra lateral: o mesmo painel abre na hora.
- [x] Sem internet nenhuma (VPN desligada e Wi-Fi desligado, operado pelo USB): painel de falta de internet, detalhes “Sem rede”, e só Tentar de novo, Testar conexão e Diagnóstico visíveis.
- [x] VPN ligada sem rota para o servidor: painel de servidor que não respondeu com código -8 nos detalhes, teste automático “Sem resposta” e botão Recuperação visível.
- [x] Senha errada salva: painel de autenticação com botão Credenciais visível e teste manual respondendo “Usuário ou senha recusados”. Preferências restauradas ao fim, com SHA-256 iguais ao backup.
- [x] Servidor HTTPS inválido na porta HTTP: painel de conexão segura com código -11, aviso para não prosseguir e botão Credenciais para corrigir o endereço.
- [x] Resposta HTTP 503 de servidor externo: painel de erro do servidor, teste automático “O servidor respondeu 503” e código HTTP 503 nos detalhes.
- [x] Tema escuro (`cmd uimode night yes`), paisagem com o painel rolável e texto do sistema em 1.3: nada cortado além da barra lateral existente sobrepondo a borda direita, como no painel anterior.
- [x] Idiomas por aplicativo `en`, `es` e `zh-CN`: título, lista, diagnóstico, detalhes e botões sem corte. A frase em espanhol reaproveitada com “escala de cola” foi corrigida para Tailscale.
- [x] Botão Diagnóstico do painel abre a tela de Diagnóstico da conexão, que mostra a versão do WebView Chrome 159 e o estado VPN/Tailscale desligada no momento do teste.
- [x] **Reconectar sozinho** ligado com o painel visível: religar o Tailscale e voltar ao app carregou o DSH sem toque em Tentar de novo, dentro do intervalo crescente da reconexão. Com o módulo desligado, a volta é pelo toque manual.
- [ ] Xiaomi 14T: conferir o painel nos temas claro e escuro com o dedo.
- [ ] Renderer do WebView morto ao vivo: conferir o tipo de interface e a recuperação automática com o módulo ligado (o caminho está coberto pelos guardas de teste).
- [ ] Failover com todos os endereços mortos ao vivo: conferir o tipo de falha de todos os endereços no painel.
- [ ] Instalação da build de release assinada no aparelho (migração única do debug) e fumaça completa pela release.
- Publicação 1.2.0 (versionCode 127): commit 3454e6a na `main`, com hashes local e remoto idênticos. Release v1.2.0 publicada com o asset único `dsh-android-1.2.0-release.apk` de 3278035 bytes, SHA-256 `75ee3cd3c2797865f498911e747853a79379a8d8e70254ca602b82c5615119eb`, assinado com o mesmo certificado de release da 1.0.0 e da 1.1.0 (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 598 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, paridade de idiomas em 478 strings nos quatro conjuntos e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.0 instalada por cima da 0.56.0; a instalação da release assinada no aparelho segue pendente no item acima.

## Senhas dos perfis de acesso opcionais ao exportar (1.2.1)

- [x] Conta e recuperação: a opção **Incluir senhas dos perfis de acesso ao exportar** aparece no grupo Perfis, desligada, logo antes de **Exportar perfis**. Buscar pelo título na busca de Configurar encontra a opção. Conferido no Moto G52: interruptor com `checked=false` na árvore e na captura, busca "senhas dos perfis" mostrando só Conta e recuperação e abrindo a página já na linha.
- [x] Com a opção desligada, exportar: o diálogo avisa que o arquivo vai sem as senhas dos perfis de acesso. Depois de mudar a senha de um perfil de acesso no aparelho e importar o arquivo, o perfil volta com nome, endereço e usuário, e o editor abre a senha em branco, sem o aviso de senha ilegível. Conferido no Moto G52 com perfil de acesso e perfil salvo de teste: o conteúdo decifrado no computador com a senha do arquivo mostrou senha vazia nos perfis de acesso, a importação mostrou "1 importado, 0 ignorado", e o editor do perfil de teste abriu com nome, endereço e usuário preenchidos e a senha em branco, só com o aviso de HTTP.
- [x] Com a opção ligada, exportar: o diálogo avisa que as senhas vão no arquivo, e o conteúdo decifrado no computador com a senha do arquivo mostra a senha do perfil de teste presente, como na 1.1.0. Conferido no Moto G52 nos dois diálogos e na decifragem.
- [x] Senha errada do arquivo continua mostrando o erro dentro do diálogo e permitindo tentar de novo. Conferido no Moto G52 na importação do arquivo exportado com a opção desligada: o erro apareceu no diálogo e a senha certa importou em seguida; o diálogo e a decifragem são os mesmos nos dois modos.
- [x] Temas claro e escuro conferidos no interruptor e os quatro idiomas conferidos no interruptor, com o diálogo de exportar conferido em português e inglês e o de importar em português. Conferido no Moto G52 nos temas claro e escuro por captura, com o idioma do app em inglês, espanhol e chinês simplificado na página de Conta; idioma do aparelho restaurado ao padrão do sistema e modo noturno desligado ao fim.
- [ ] No Xiaomi 14T, com o dedo: ligar e desligar a opção e conferir os dois diálogos de exportação.
- Publicação 1.2.1 (versionCode 128): commit 2dced7a na `main`, com hashes local e remoto idênticos. Release v1.2.1 publicada com o asset único `dsh-android-1.2.1-release.apk` de 3282307 bytes, SHA-256 `4c1244fdaf8666f8e46486130bc461d13368ca8ab279f63be10ba4195e54ccba`, assinado com o mesmo certificado de release da 1.0.0, da 1.1.0 e da 1.2.0 (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 605 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, paridade de idiomas em 481 strings nos quatro conjuntos e varredura de privacidade com 0 achados (o hook de push também varreu com 0). A conferência no Moto G52 desta seção usou a build de debug 1.2.1 instalada por cima da 1.2.0; quem vem de build debug antiga faz a migração manual única para a release, como na 1.0.0.

## Serviço em segundo plano: crash ao sair e voltar rápido e locks de tela desligada (1.2.2)

- [x] Crash `ForegroundServiceDidNotStartInTimeException` reproduzido no Moto G52 com build instrumentada pelos logs `[DEBUG-fgs1]`: 50 ciclos de HOME e reabrir com 0,05 s entre sair e voltar produziram 8 crashes do NotifyService, e o log mostrou paradas entrando antes da criação do serviço com vários starts enfileirados na thread principal. Com a correção (portão de start pendente, `RUNNING` só depois do `startForeground` e reconciliação sem intento novo) e a instrumentação removida, os mesmos 50 ciclos terminaram sem crash novo no `logcat -b crash`.
- [x] Locks de tela desligada acompanham a sessão com o serviço já rodando: com `notifyScreenOff` ligado só para o teste e um sinal sintético de `[data-chat-running]` inserido pela página, o `dumpsys power` mostrou o `PARTIAL_WAKE_LOCK 'DSH:avisos'` do pacote e o `dumpsys wifi` mostrou o `WifiLock{DSH:avisos}` em casa com o app em segundo plano. Ao remover o sinal e sair de novo, o histórico do `dumpsys power` registrou a liberação (`REL DSH:avisos`) e a lista de Wi-Fi locks voltou vazia. Preferências do aparelho restauradas com SHA-256 idêntico ao backup.
- [ ] Renovação real dos locks após a sessão passar de 60 minutos com a tela apagada (a regra de renovação na metade do timeout está coberta por teste JVM; a espera longa com tela apagada fica pendente).
- [ ] No Xiaomi 14T, com o dedo: sair e voltar muito rápido com os avisos de segundo plano ligados confere que o app não fecha; turno longo com a tela apagada por mais de uma hora continua avisando ao terminar. Em Android 15 ou 16, conferir também a hipótese da cota `dataSync` no modo não inteligente.
- Publicação 1.2.2 (versionCode 129): commit 415194b na `main`, com hashes local e remoto idênticos. Release v1.2.2 publicada com o asset único `dsh-android-1.2.2-release.apk` de 3284559 bytes, SHA-256 `2a908a9680bff6c9022219c0c0ab9878fd61ba7d1a4dd76accfded5c83d6b076`, assinado com o mesmo certificado de release da 1.0.0, da 1.1.0, da 1.2.0 e da 1.2.1 (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 611 testes JVM sem falhas em debug e release, lint sem erros de código, builds debug e release concluídas e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.2 instalada por cima da 1.2.1; a instalação da release assinada no aparelho segue pendente no item geral acima.

## Crash ao trocar endereço, intenções pendentes e erros de ponte (1.2.3)

- [x] Crash nativo do WebView reproduzido no Moto G52 no braço que troca endereço alternativo com a página carregada, duas vezes (26/12 às 23:29 e 23:32, horário de São Paulo), com o mesmo `pc 0x5d5952c` em `libwebviewchromium.so` e endereço de falha `0x18` dos crashes de 24/12. Braços de sanidade (ciclos de HOME, arrastar painéis, puxar para atualizar e rotação) e de alternar a VPN ficaram limpos, e alternar só a compatibilidade do WebView duas vezes também ficou limpo. Depois da correção (ponte registrada uma única vez com a regra coringa, validação de origem no callback), o mesmo braço repetiu sem crash e com o mesmo PID; a ponte foi conferida pelo CDP (`window.DSHNotify` exposto e ganchos ativos) e um download pela ponte salvou o arquivo certo. Antes da regra coringa, o conjunto vazio foi testado no aparelho e não expôs a ponte à página, por isso a regra final é `"*"`.
- [x] Retentadores de share, atalho, aprovação e resposta são cancelados no início de cada navegação, sem limpar os campos pendentes, que voltam a aplicar no fim da nova carga (guarda em `PendingIntentsRecreationGuardTest`). A resposta rápida de notificação ficou presa à sessão da conversa no JS da inserção (guarda em `ScriptBehaviorTest`).
- [x] Intenções pendentes sobrevivem à morte do processo: com `always_finish_activities` ligado, um texto compartilhado enviado durante a carga foi inserido no compositor ao reabrir o app depois da destruição (conferido pelo CDP com marcador no campo). As preferências do aparelho foram restauradas com SHA-256 idêntico ao backup nos três arquivos (`dsh`, `dsh_credentials` e `dsh_access`).
- [x] Erro SSL de sub-recurso não abre mais o painel de tela cheia (decisão pura em `WebErrorRules` com testes), o timer de reconexão só age com o erro visível como o aviso de rede já fazia, e 401 de quadro principal sem desafio de autenticação passa a abrir a ajuda de credenciais pela regra pura nova.
- [x] Download blob com tamanho declarado diferente do escrito é recusado sem arquivo final nem temporário, e com tamanhos iguais salva em `Downloads/DSH` com o conteúdo certo, pela ponte manual via CDP no Moto G52 (arquivos de teste apagados ao fim). Desligar downloads nativos no meio também interrompe na leitura do código e na guarda de teste.
- [x] Teste automático de conexão contra failover em paralelo foi verificado sem mudança de comportamento: `loadPath` já cancela o failover e o sucesso do teste passa por `retryNow` e `hideError`, que cancela o teste, então os dois já se cancelavam pelos caminhos de recarga; uma guarda nova fixa esse cancelamento mútuo.
- [ ] No Xiaomi 14T, com o dedo: trocar endereço alternativo e perfil de acesso com chat aberto e resposta em andamento sem fechar o app; responder pela notificação trocando de conversa no meio; servidor local com 401 seco abrindo a ajuda de credenciais; share de arquivo (não só texto) com o app morto durante a carga.
- [ ] Braço bloqueado da investigação do crash (trocar endereço com a carga barrada por falta de rede) não foi rodado porque desligar o Wi-Fi derruba o ADB sem fio do aparelho de desenvolvimento; o re-registro da ponte que causava o crash foi removido por completo, então esse caminho não existe mais no código.
- Publicação 1.2.3 (versionCode 130): commit 24bef44 na `main`, com hashes local e remoto idênticos. Release v1.2.3 publicada com o asset único `dsh-android-1.2.3-release.apk` de 3287471 bytes, SHA-256 `48a06c1dc41b23329af3cffa7bfe25ee596a1f5dc5ac1fb4581c679e16478fd2`, assinado com o mesmo certificado de release das versões 1.0.0 a 1.2.2 (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 615 testes JVM sem falhas em debug e release, lint sem erros de código (16 avisos e 1 dica já aceitos), builds debug e release concluídas e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.3.

## Perfis fiéis, senha preservada ao renomear e barra que respeita os espaços (1.2.4)

- [x] Renomear o perfil de acesso sem tocar na senha não descasa mais o perfil de configurações salvo: conferido no Moto G52 salvando um perfil de configurações pela tela, renomeando só o nome do acesso no editor e voltando à raiz de Configurar com o perfil ainda marcado como atual e o texto `Perfil atual` com o nome dele. Antes da correção, a senha era recifrada a cada salvamento e o snapshot guardado deixava de bater.
- [x] Aplicar perfil que troca o acesso ativo chama a aplicação imediata das configurações também nesse ramo, antes do recarregamento do acesso (guarda em `SetupSyncGuardTest`).
- [x] Arrastar ícone no ramo compacto da barra troca só as duas posições visíveis e preserva os demais botões e os espaços vazios escolhidos (teste JVM novo em `SideBarOrderTest`, visto falhando antes com o mute saindo do índice 2 para o 1).
- [x] Cancelar o arrasto da bolinha flutuante não encaixa na borda nem salva a posição, e destruir a tela durante um arrasto não reagenda mais o recolhimento automático (guardas em `FloatingBarGuardTest`).
- [x] Bolinha flutuante recolhida expõe um alvo só de acessibilidade (a alça antiga sai da árvore quando recolhida) e todos os botões reordenáveis anunciam a dica de arrasto nos dois estados do módulo de deslize (guardas em `FloatingBarGuardTest`).
- [x] Diálogo de endereços alternativos sobrevive à troca do tema do sistema com o texto digitado: conferido no Moto G52 digitando um endereço no diálogo e alternando `cmd uimode night yes`, com o diálogo reaberto já com o texto. A importação com senha pendente volta a abrir o diálogo de senha ao recriar, pelo estado salvo do `ProfileSection`.
- [x] Tocar no perfil já atual não reaplica nem pede biometria, perfil antigo com um campo só só casa como atual perto dos padrões (testes novos em `CustomProfileRulesTest`, com o caso antigo ajustado para a semântica nova), e arquivo legado corrompido na importação mostra falha em vez de zero importados (guardas em `SettingsFinalReviewGuardTest`).
- [ ] No Xiaomi 14T, com o dedo: arrasto cancelado da bolinha no meio, TalkBack na bolinha recolhida parando uma vez só no ponto, aplicar perfil que troca de servidor conferindo tema e barra já na volta, e importar arquivo legado de um campo só conferindo o rótulo de atual.
- [ ] Conferência pelo CDP, com Configurar aberto, da página principal atrás recebendo tema e barra na hora ao aplicar perfil que troca o acesso ativo (a correção está coberta por guarda; o comportamento ao vivo atrás da tela de configurações não foi exercitado nesta leva).
- Publicação 1.2.4 (versionCode 131): commit 10b23c4 na `main`, com hashes local e remoto idênticos. Release v1.2.4 publicada com o asset único `dsh-android-1.2.4-release.apk` de 3289811 bytes, SHA-256 `e676f72d95e64ae4a3450a863cb8fe9ddfa78d643bc3df9315591751faef89b4`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 627 testes JVM sem falhas em debug e release, lint sem erros de código (16 avisos e 1 dica já aceitos), builds debug e release concluídas e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.4; as preferências do aparelho foram restauradas com SHA-256 idênticos aos backups.

## Atualização sem falso atualizado, diagnóstico sem resultado velho e traduções (1.2.5)

- [x] O ETag da release só é gravado depois que a resposta é validada e já existe um desfecho (versão nova com APK compatível ou já atualizado válido): guarda em `UpdateEtagGuardTest` exige a persistência depois do parse do corpo nos dois caminhos de retorno, e a gravação antiga logo após o HTTP 200 saiu. A costura comportamental com servidor sequencial não coube nos testes JVM atuais (a consulta lê o ETag de `SharedPreferences` via `Context`), então a prova desta leva é a guarda de ordem mais a leitura do caminho completo do 304; o roteiro com servidor falso sequencial segue como conferência manual possível por quem tiver um servidor de releases de teste.
- [x] O diagnóstico limpa a linha do resultado anterior ao voltar à tela (`onResume`) e desabilita o botão de copiar durante o teste, reabilitando ao concluir (guardas em `SettingsFinalReviewGuardTest`).
- [x] Com a senha ilegível, a marca só é regravada na transição de legível para ilegível; pedidos repetidos de autenticação não repetem as duas escritas (guarda em `SettingsFinalReviewGuardTest`). Não há Robolectric no projeto e a dependência não foi adicionada só para este item, então a contagem de escritas no aparelho não foi exercitada.
- [x] Endereço malformado com dados de acesso embutidos é redigido na exibição e na cópia (casos novos em `UrlRulesTest`: autoridade com espaço removida mantendo hospedeiro e porta, texto sem esquema com arroba vira marcador, malformado sem segredo fica intacto).
- [x] Cinco traduções corrigidas com os quatro idiomas conferidos por teste: o exemplo de endereço em espanhol agora é igual ao inglês nos quatro conjuntos (guarda nova em `LocalizationResourcesTest` exigindo o mesmo exemplo com padrão de letras), o status de teste em espanhol usa o gerúndio, e os três rótulos em chinês ganharam os termos de linha de texto, endereço atual e troca automática de endereço. A revisão de sentido das telas em espanhol e chinês no aparelho ficou como conferência visual pendente no Xiaomi.
- [x] Checklist manual triado em 26/12/2026 com a nota no topo do arquivo: roteiros superados pela arquitetura de páginas, comportamentos cobertos pelas seções de release mais novas e as pendências vivas nomeadas, sem marcar item antigo como feito sem a conferência registrada.
- [ ] No Xiaomi 14T, com o dedo: diagnóstico testando, saindo para Credenciais, trocando o endereço e voltando sem o resultado antigo na tela nem na cópia; telas de Credenciais e Diagnóstico em espanhol e chinês só para conferir o sentido das traduções novas.
- Publicação 1.2.5 (versionCode 132): commit 471305a na `main`, com hashes local e remoto idênticos. Release v1.2.5 publicada com o asset único `dsh-android-1.2.5-release.apk` de 3291203 bytes, SHA-256 `c33b425148bd9af98beb7fd842ea2f0c726965c64e8571f0c002e783b87cd43b`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 632 testes JVM sem falhas em debug e release, lint sem erros de código (16 avisos e 1 dica já aceitos), builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados.

## Seletor de espaço que reabria ao tocar para digitar logo ao abrir o app (1.2.6)

- [x] Causa provada no Moto G52 com laço de reprodução (toques reais por adb e por CDP, sonda de eventos na página): na abertura fria a caixa nasce em modo gatilho (`aria-haspopup=menu`, não editável) enquanto a lista de espaços carrega; o clique sintético do toque chega antes da resolução e abre o seletor pelo clique do cartão do compositor; quando a lista termina, cerca de 300 ms depois no Moto, a caixa vira editor focado e o seletor continua aberto por cima. Antes da correção: 3 de 10 aberturas frias com toque real e 2 de 8 com toque por CDP terminaram com menu aberto e editor focado. Escolher pelo chip e tocar fora para fechar funcionavam nos cenários vizinhos.
- [x] Correção em `panel_state.js` (sempre injetado na carga): ao sair do modo gatilho para editável com o foco no editor e o seletor do chip aberto, um `pointerdown` sintético fora do menu pede o fechamento pelo handler do próprio DSH; e um clique na caixa ainda em modo gatilho em até 600 ms depois de um fechamento por toque fora é cancelado só nesse gesto. O chip continua abrindo o seletor na hora e o teclado não é interceptado. Guarda nova em `PanelScrollGuardTest` (`panelScriptClosesWorkspacePickerWhenComposerBecomesEditable`), vista vermelha antes da correção.
- [x] Verificação no Moto G52 com a build corrigida: laço de abertura fria 15 de 15 sem o seletor aberto após o toque (em 4 rodadas o clique abriu o seletor e a resolução o fechou em seguida); escolher espaço pelo chip, tocar fora e digitar, e o caminho da Nova sessão verdes em 3 rodadas cada; captura com teclado aberto, cursor na caixa e nenhum seletor por cima. Preferências restauradas com SHA-256 igual ao backup.
- [ ] No Xiaomi 14T, com o dedo, logo ao abrir o app: tocar na caixa de texto para digitar sem o seletor abrir nem ficar aberto, e abrir o seletor pelo chip do espaço conferindo que abre e fecha pelo toque fora.
- Publicação 1.2.6 (versionCode 133): commit 882d6a6 na `main`, com hashes local e remoto idênticos. Release v1.2.6 publicada com o asset único `dsh-android-1.2.6-release.apk` de 3292659 bytes, SHA-256 `ef478f9a85741ad98785690e71fd9eb7d7262167ae2dc83013970b808e29e09a`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 633 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.6; as preferências do aparelho foram restauradas com SHA-256 igual ao backup.

## Tela cheia deitado sem faixa lateral (1.2.7)

- [x] Causa no código: no ramo da tela cheia de `FullscreenController`, `cutout.left` e `cutout.right` viravam padding do conteúdo e o fundo pintava a faixa com a cor da barra do sistema. Em paisagem o furo da câmera fica numa lateral e a margem de segurança dele (cerca de 48 dp no Xiaomi 14T da captura do relato) ocupava a altura inteira. Guarda nova em `FullscreenInsetGuardTest` (`fullscreenBranchDoesNotPadAnyEdgeForCutoutExceptBottom`), vista vermelha antes da correção e verde depois.
- [x] No Moto G52, build de debug 1.2.7 com a tela cheia ligada por preferência editada (backup das seis preferências com SHA-256 anotado antes): paisagem nos dois sentidos sem faixa preta pura nas laterais por medição de pixels da captura (colunas da antiga faixa com a cor de fundo do tema, faixa pura zero nos dois lados) e conteúdo encostando nas bordas; `dumpsys window displays` com status bar e navigation bar em `visible=false` nos dois sentidos; barra lateral do DSH e barra nativa alcançáveis nas bordas. Tema claro do app em paisagem sem faixa separando o conteúdo da borda.
- [x] Regressões no Moto G52: em pé com a tela cheia ligada o WebView ocupa (0,0) a (1080,2400), sem faixa no topo; com a tela cheia desligada o WebView volta a (0,105) a (1080,2280) respeitando as barras; teclado aberto em paisagem sobe o compositor acima dele. Preferências restauradas com SHA-256 iguais aos backups, rotação automática e modo noturno automático devolvidos.
- [ ] No Xiaomi 14T, com o dedo: ligar a tela cheia, deitar o celular nos dois sentidos e conferir que o app ocupa a tela toda, restando só o furo físico da câmera.
- Publicação 1.2.7 (versionCode 134): commit 70ef5aa na `main`, com hashes local e remoto idênticos. Release v1.2.7 publicada com o asset único `dsh-android-1.2.7-release.apk` de 3293315 bytes, SHA-256 `13fbf06537a59f57b5e6e875bc78371d66dbff51b4c8b47b167957f8d21d65a5`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 633 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.7; as preferências do aparelho foram restauradas com SHA-256 iguais ao backup.

## Barra lateral no topo na horizontal (1.2.8)

- [x] Regra pura nova em `SideBarLayout.topLandscape` e casos de comprimento e centro horizontal em `SideBarLayoutTest`; gestos verticais de esconder no topo em `SideBarDragRulesTest`; módulo novo ligado por padrão e dependente de `SIDEBAR` em `ModuleRulesTest`; linha em Configurar &gt; Barra lateral logo depois de **Posição da barra** em `SettingsCatalogTest`; padrão nos perfis em `ProfileSettingsTest`; guardas de layout, animação e arrasto em `SideBarTopLandscapeGuardTest`. Todos vistos em vermelho antes da implementação e verdes depois. O rótulo e o resumo novos existem nos quatro idiomas.
- [x] No Moto G52, build de debug 1.2.8 (backup das seis preferências com SHA-256 anotado antes e restaurado no fim): retrato com a barra à direita continua vertical; paisagem nos dois sentidos (`user_rotation` 1 e 3, com a rotação automática desligada no teste) coloca a barra no topo centralizada, horizontal, com seta para cima e cantos inferiores arredondados, sem corte; posição esquerda também vai ao topo na paisagem; com **Barra no topo na horizontal** desligada por preferência editada, a paisagem volta à lateral direita escolhida, e religada volta ao topo; tema claro do app em paisagem sem faixa separando a barra do conteúdo.
- [x] No Moto G52: menu flutuante continua solto na borda esquerda na paisagem (não vai ao topo); barra do topo escondida pela seta sobe e some, a alça aparece no topo central e tocar nela restaura a barra; arrastar o ícone de recarregar com toque longo na barra do topo mostra o ícone flutuante e a linha de destaque roxa sobre o slot destino e salva a nova ordem (`gear,mute,reload,...`). Preferências restauradas com SHA-256 iguais aos backups, rotação automática e modo noturno automático devolvidos.
- [ ] No Xiaomi 14T, com o dedo: deitar o celular nos dois sentidos com a posição esquerda e a direita e conferir a barra no topo, desligar a opção de conferir a volta à lateral e religar.

## Tabelas do modelo em tela cheia (1.2.9)

- [x] Regra do voltar com a tabela aberta antes de tudo em `BackNavigationRulesTest`; módulo ligado por padrão em `ModuleRulesTest`; linha em Tela e gestos em `SettingsCatalogTest`; padrão nos perfis em `ProfileSettingsTest`; guardas de seletor só do modelo, sobreposição de tela inteira, injeção, ponte, restauração nativa e supressão da barra lateral em `TableFullscreenGuardTest`, vistos em vermelho antes da implementação.
- [x] No Moto G52, build de debug 1.2.9 (preferências com backup e restauração por SHA-256): numa página com uma tabela sintética dentro de `[data-chat-flow-kind="assistant-step"]` e outra em mensagem do usuário (`data-message-bubble`), o botão de 44 px com o rótulo "Abrir tabela em tela cheia" apareceu só no canto superior direito da tabela do modelo e nenhum botão na do usuário. O clique avisou a ponte, o app pediu paisagem (`mCurrentOrientation=1`), a sobreposição ocupou 960x432 (a tela inteira), as barras de status e navegação ficaram `visible=false` e a barra lateral sumiu. Com 12 colunas a tabela passou a 1782 px e o contêiner rolou na horizontal (`scrollWidth` 1798 > `clientWidth` 960). Fechar pelo X (toque real no botão "Fechar tabela") e pelo voltar do Android fechou a sobreposição e devolveu o retrato (`mCurrentOrientation=0`, 432x870), as barras e a barra lateral.
- [x] Correção achada no teste: sair da tabela com `setRequestedOrientation(UNSPECIFIED)` deixava o aparelho preso na horizontal quando a rotação automática estava ligada, porque o Android não gira sozinho com o aparelho parado. Agora `restoreRequestedOrientation` devolve `UNSPECIFIED` só com a rotação automática ligada e, com ela desligada, fixa na orientação concreta do aparelho (`currentConcreteOrientation`); a volta ao retrato foi conferida nos dois caminhos.
- [x] Opt-out conferido: com `tableFullscreen=false` gravado só no teste, a página recarregada não tinha script, estilo nem botão (`hook` `undefined`, `style` falso, 0 botões).
- [ ] No Moto G52: conferir o ciclo com a opção ligada por Configurar &gt; Tela e gestos (desligar com a tabela aberta fecha e restaura, religar devolve os botões sem recarregar), os dois sentidos da paisagem, Tela cheia ligada e desligada, barra lateral fixa/lateral/flutuante, temas claro e escuro, e a página com erro ou recarregada sem deixar o app preso em paisagem. O aparelho de teste não tinha uma tabela real de resposta do modelo; a conferência usou tabela sintética na estrutura do DSH.
- [ ] No Xiaomi 14T, com o dedo: abrir uma tabela real de resposta do modelo, conferir a tela cheia em paisagem, fechar e confirmar a volta da interface; desligar e religar a opção em Configurar.
- Publicação 1.2.9 (versionCode 136): commit 4021412 na `main`, com hashes local e remoto idênticos. Release v1.2.9 publicada com o asset único `dsh-android-1.2.9-release.apk` de 3306370 bytes, SHA-256 `3ff969656a1ad2417ddd2d5024449e77eed552f70874466de89d0d82a247a030`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 654 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.9; as preferências do aparelho foram restauradas com SHA-256 iguais ao backup.
- Publicação 1.2.8 (versionCode 135): commit f1fcca3 na `main`, com hashes local e remoto idênticos. Release v1.2.8 publicada com o asset único `dsh-android-1.2.8-release.apk` de 3297599 bytes, SHA-256 `e711c66f38c1a5680045f17d7fdace3bed7f95f443327e6f5659725096e0768dc`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 646 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.8; as preferências do aparelho foram restauradas com SHA-256 iguais ao backup.

## Voltar de plugin, Configurações e painel lateral para a sessão (1.2.10)

- [x] Nova ação `RETURN_TO_SESSION` em `BackNavigationRulesTest`: Configurações do DSH e página global de plugin com sessão anterior retornam à sessão antes do breadcrumb e do histórico; sem sessão anterior vão para a saída com confirmação. Painel lateral direito que não é chat de subagente retorna à sessão quando há anterior e preserva o caminho antigo sem anterior; tela cheia de tabela, chat lateral e fechamento de painéis continuam com prioridade. Visto em vermelho antes da implementação.
- [x] Guardas em `PluginBackNavigationGuardTest`, `BackNavigationScriptTest`, `ScriptBehaviorTest` e `MainErrorStateGuardTest`: `panel_state.js` guarda a última sessão de `[data-conversation-session]`, detecta `[data-global-panel]` e `[data-shortcut-modal="settings"]`, avisa `pluginBackState` pela ponte e expõe `window.__dshReturnToSession` com Escape para o modal do topo, toggle `[data-sidebar-right-toggle]` e clique na linha `[data-row-key^="session:"]`; o estado zera em `pagehide`, erro de quadro principal e início de página.
- [x] No Moto G52, com build de debug 1.2.10 instalada: abrir Plugins (lista e detalhe de um plugin) a partir de uma sessão conhecida e apertar Voltar uma vez, conferindo retorno à mesma sessão sem aviso de sair; abrir Configurações do DSH sobre o chat e Voltar, conferindo fechamento do diálogo e retorno à sessão; com "Voltar fecha painéis" desligado, abrir um painel lateral de plugin e Voltar, conferindo painel fechado e chat visível. Conferido no aparelho nesta sessão (uso autorizado mesmo com o aparelho reservado por outro chat): lista e detalhe de plugin voltaram à mesma sessão pelo estado da página conferido via CDP, sem sair do app; Configurações do DSH fecharam e voltaram à mesma sessão; painel lateral direito em tela cheia sem chat fechou e o chat apareceu. Preferências restauradas com SHA-256 iguais ao backup tirado antes do teste.
- [ ] No Moto G52, caso sem sessão anterior: abrir página de plugin ou Configurações sem conversa anterior e conferir o primeiro Voltar com o aviso "Aperte Voltar mais uma vez para sair", o segundo toque em até 2 segundos fechando, e o toque único após a janela mostrando o aviso de novo; com a confirmação desligada, um toque fecha direto. Não reproduzido no aparelho: o DSH sempre abre uma sessão ao carregar a página, então não houve estado sem sessão anterior para exercitar. O caminho está coberto por `BackNavigationRulesTest` e por um harness Node descartável executando o `panel_state.js` real, com 8 verificações e saída 0 (estado sem superfície, linha da sessão, Escape nas Configurações, toggle do painel lateral, retorno falso sem caminho e modal do topo).
- [x] Regressões no Moto G52: tabela em tela cheia fecha primeiro; painéis com a opção ligada continuam fechando; chat de subagente na barra lateral fecha; breadcrumb de subagente em tela cheia volta à conversa mãe; conversa normal mantém a confirmação de saída. Conferido no aparelho: na conversa normal o primeiro Voltar mostrou a janela Toast do sistema (conferida por `dumpsys window windows`) e o app continuou aberto; o segundo Voltar dentro de 2 segundos saiu do app. Tabela em tela cheia e os dois caminhos de subagente seguem cobertos pelos testes puros e pelas conferências das versões 1.2.9 e anteriores, sem mudança de comportamento nesta versão.
- [ ] No Xiaomi 14T, com o dedo: abrir Plugins a partir de um chat, voltar e conferir retorno à sessão; abrir Configurações do DSH e um painel lateral de plugin e voltar pelo botão do sistema.
- Publicação 1.2.10 (versionCode 137): commit 0b29da8 na `main`, com hashes local e remoto idênticos. Release v1.2.10 publicada com o asset único `dsh-android-1.2.10-release.apk` de 3308594 bytes, SHA-256 `9bf69520f8608d14d6e6ed837dd8ceeb718a290ab416f2543a8bb4ca3d1c9713`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 667 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.10; as preferências do aparelho foram restauradas com SHA-256 iguais ao backup.

## Transição ao voltar do plugin para o chat (1.2.11)

- [x] Guardas em `PluginBackNavigationGuardTest` (1 caso novo) e `PluginBackTransitionCssTest` novo (3 casos), vistos em vermelho antes da implementação (4 falhas) e verdes depois: `panel_state.js` usa `startViewTransition` com a classe `dsh-plugin-back-transition`, detecção de movimento reduzido, espera da troca do painel (`waitForPluginExit`), trava durante a transição, limpeza em `transition.finished` e no `pagehide`, e clique direto na linha da sessão como reserva; o CSS nomeia `[data-global-panel]`, desliza a fotografia antiga para `translateX(-100%)` com `--ds-transition-duration-slow` e `--ds-ease-in-out`, mantém a raiz parada, usa o fundo `--dsw-alias-bg-base` e desliga a animação com movimento reduzido; a injeção `applyPluginBackCss` entra em `applyAfterLoad` logo depois de `applyPanelState`, sem condição.
- [x] Harness Node descartável executando o `panel_state.js` real sobre DOM simulado: 14 verificações com saída 0 (caminho animado com clique único e limpeza da classe, clique direto sem suporte à API, clique direto com movimento reduzido, segundo Voltar ignorado durante a transição, retorno falso sem linha da sessão e Configurações fechando com Escape sem animar o plugin).
- [x] Suíte: 671 testes JVM sem falhas em debug e release, lint com 0 erros (18 avisos e 1 dica já existentes), builds de debug e release concluídas, `node --check` limpo nos scripts da pasta `res/raw` e varredura de privacidade com 0 achados.
- [x] No Moto G52, build de debug 1.2.11: com a lista de Plugins aberta a partir de uma sessão, gravação de quadros em sequência durante um Voltar (capturas repetidas enquanto o painel sai) mostra o painel do plugin quase todo fora à esquerda no quadro do meio, com só a borda direita visível, e o chat parado por baixo; o estado conferido via CDP confirma `startViewTransition` como função, o estilo `dsh-plugin-back-style` presente na página, remoção da classe ao fim e volta à mesma sessão. O painel lateral direito continuou fechando pelo Voltar com o slide próprio do DSH, e na conversa normal o primeiro Voltar abriu a janela Toast do sistema sem fechar o app. Preferências restauradas com SHA-256 iguais ao backup tirado antes do teste, e túneis e arquivos temporários removidos.
- [ ] No Xiaomi 14T, com o dedo: voltar da lista de Plugins e do detalhe de um plugin conferindo o deslize para a esquerda com o chat por baixo, nos temas claro e escuro.
- Publicação 1.2.11 (versionCode 138): commit fa20c52 na `main`, com hashes local e remoto idênticos. Release v1.2.11 publicada com o asset único `dsh-android-1.2.11-release.apk` de 3310138 bytes, SHA-256 `3f432e028c46583eae1150f8e46a6e6b89274163e613db9ccd4770f9132f77bb`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 671 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.11; as preferências do aparelho foram restauradas com SHA-256 iguais ao backup.

## Fundo do painel ao voltar do plugin (1.2.12)

- [x] Causa e correção do ghosting no Plugin market e na página Plugins, onde só o texto desliza e o fundo fica para trás. O painel nomeado `[data-global-panel]` (`.mainPanel`) não tem fundo próprio; a cor de fundo fica no `.frame`, um ancestral fora da fotografia da transição, e o token `--dsw-alias-bg-base` é definido no `body` (`design-platform.css`), enquanto os pseudo-elementos `::view-transition-*` herdam do `html`, então o fundo declarado neles era inválido e transparente. Correção só no `plugin_back.css`: `background-color: var(--dsw-alias-bg-base)` na regra do painel com a classe `dsh-plugin-back-transition`, onde o token resolve nos temas claro e escuro e passa a fazer parte da fotografia que desliza, e remoção do fundo do `::view-transition-old(dsh-plugin-panel)`. Fora da transição o painel continua transparente e a página não muda.
- [x] Teste novo `cssPaintsPanelBackgroundInsideBodyScope` em `PluginBackTransitionCssTest`, visto em vermelho antes da correção (1 falha) e verde depois, exigindo a cor de fundo dentro do bloco do painel e nenhum `background` no bloco do pseudo-elemento antigo. Animação, raiz parada e movimento reduzido seguem cobertos pelos testes que já existiam, sem afrouxar nenhum.
- [x] Suíte: 672 testes JVM sem falhas em debug e release, lint com 0 erros (18 avisos e 1 dica já existentes), builds de debug e release concluídas, `node --check` limpo nos scripts da pasta `res/raw` e varredura de privacidade com 0 achados.
- [x] No Moto G52, build de debug 1.2.12 (tema escuro do aparelho): nas páginas Plugins e Plugin market, a cor computada do painel sem a classe da transição é transparente (`rgba(0, 0, 0, 0)`) e com a classe é `rgb(21, 21, 23)`, igual à cor de fundo computada do `body`. Com a duração temporariamente alongada para 2 segundos via CDP, a gravação de quadros do Voltar mostra nas duas páginas o painel como bloco opaco deslizando para a esquerda, cortando o conteúdo na borda em movimento, sem texto fantasma do plugin sobre o chat; a mesma sessão antes e depois e a classe removida ao fim. Com a duração normal, o Voltar das duas páginas voltou à mesma sessão, o painel lateral direito continuou fechando pelo Voltar e na conversa normal o primeiro Voltar abriu a janela Toast do sistema sem fechar o app. Preferências restauradas com SHA-256 iguais ao backup tirado antes do teste, e túneis e arquivos temporários removidos.
- [ ] No Xiaomi 14T, com o dedo: voltar do Plugin market e da página Plugins conferindo que o fundo do painel acompanha o texto no deslize, nos temas claro e escuro.
- Publicação 1.2.12 (versionCode 139): commit d95d999 na `main`, com hashes local e remoto idênticos. Release v1.2.12 publicada com o asset único `dsh-android-1.2.12-release.apk` de 3310590 bytes, SHA-256 `98bdffac5f61a995272b3e880462d275df479f3bd643fc05b5dd16e0427dbccd`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 672 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.12; as preferências do aparelho foram restauradas com SHA-256 iguais ao backup.

## Página padrão do WebView nunca aparece (1.2.13)

- [x] Causa do relato com o DSH reiniciando: depois de um erro, o WebView guardava a página padrão do Chromium (`net::ERR_EMPTY_RESPONSE`) e o método que escondia o painel de erro tornava o WebView visível antes de toda nova carga, então essa página antiga aparecia durante o retry, a reconexão, o failover e o teste de conexão. Correção estrutural na tela principal: o WebView nasce invisível no XML e só fica visível em `revealWebContent()`, chamado no fim de `onPageFinished` sem erro registrado. Toda carga passa antes pelo modo Conectando nativo (`prepareMainFrameLoad`), e todo erro de quadro principal passa pela porta única `showMainFrameError`, que mantém o WebView invisível.
- [x] Cobertura ampliada em `WebErrorRules`: todo erro de quadro principal é entregue ao painel nativo, inclusive esquema não suportado (-10), com o filtro mantido apenas para sub-recurso; HTTP de quadro principal abre painel para qualquer 400 a 599, exceto 401 com desafio de autenticação, que segue no fluxo de autenticação e termina em painel se falhar; 408 e 429 classificam como erro do servidor. Carga que não termina em 30 segundos é interrompida pelo vigia `LOAD_TIMEOUT_MS` e tratada como erro de rede -8, reusando classificação, failover e reconexão. Eventos `chrome-error://` e `about:` nunca mostram o WebView nem preparam carga.
- [x] Testes: casos novos e atualizados em `WebErrorRulesTest` (entrega de todo erro de quadro principal, painel para todos os 4xx e 5xx, classificação 408 e 429), guarda nova `WebSurfaceGuardTest` (7 casos: WebView invisível no XML, visível só no reveal, preparação antes de toda carga inclusive no puxar para atualizar, vigia de 30 segundos cancelado na pausa e removido no destroy e reagendado no resume, eventos de erro ignorados, painel de conexão só com recursos), e guardas atualizadas em `MainErrorPanelGuardTest`, `ReconnectFailoverGuardTest` e `MainMaterial3GuardTest`. Novos textos `connecting_title` e `connecting_text` nos quatro idiomas, com paridade conferida.
- [x] No Moto G52, build de debug 1.2.13, servidor Node local pelo `adb reverse tcp:18080` com modos trocados por arquivo: conexão fechada sem resposta na abertura fria mostra o painel "O DSH não respondeu" (código -1 no aparelho, teste automático "Sem resposta"), nunca a página padrão; tocar em Tentar de novo com o servidor lento (9 s) mantém a tela "Conectando ao DSH…" até a resposta chegar e a página aparecer; HTTP 404 mostra a ajuda genérica com HTTP 404 nos detalhes, HTTP 503 mostra "O servidor do DSH falhou" com HTTP 503, 401 sem desafio e 401 com desafio e senha errada mostram "Usuário ou senha recusados" com o botão Credenciais; carga travada abre a ajuda com código -8 aos 30 segundos do vigia. Com as preferências restauradas, o DSH real abriu pela Tailscale e o botão Recarregar da barra recarregou em cerca de 3 segundos. As oito preferências do aparelho foram restauradas com SHA-256 iguais ao backup tirado antes, o túnel foi removido e o servidor de teste, encerrado pelo PID exato.
- [x] Achado da conferência no aparelho: o erro HTTP do quadro principal chega antes de `onPageStarted`, e a primeira versão desta mudança preparava a carga nesse evento limpando a marca de falha, o que revelava o corpo do 404 e do 503. Correção: `onPageStarted` não prepara carga quando ela já falhou ou o painel de erro está visível. Guarda nova em `WebSurfaceGuardTest` exige a condição. O gesto de puxar para atualizar segue o mesmo caminho de preparação do recarregar pela barra, conferido por guarda de código.
- [ ] No Xiaomi 14T, com o dedo: reiniciar o DSH ou desligar o Tailscale com o app aberto e conferir que, ao tocar em Tentar de novo, só aparecem as telas próprias do app, nos temas claro e escuro.
- Publicação 1.2.13 (versionCode 140): commit 5715f1d na `main`, com hashes local e remoto idênticos. Release v1.2.13 publicada com o asset único `dsh-android-1.2.13-release.apk` de 3325083 bytes, SHA-256 `2e78eeb19aa127f47aff11d8d5f1512a34756f6fdbcd36a227255e8d936a1916`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao arquivo local. Suíte: 680 testes JVM sem falhas em debug e release, lint sem erros de código, builds debug e release concluídas, `node --check` limpo nos scripts e varredura de privacidade com 0 achados. A conferência no Moto G52 desta seção usou a build de debug 1.2.13 instalada por cima da 1.2.12, com as preferências restauradas com SHA-256 iguais ao backup; a instalação da release assinada no aparelho segue pendente no item geral.

## Revisão completa: WebView, perfis, barra, serviços e skill (1.2.14)

- [x] Texto compartilhado e resposta de notificação não são mais aplicados duas vezes quando `onNewIntent` e `onResume` chamam a mesma ação com a chamada JavaScript em voo: `WebActionRetrier` passou a tratar a chamada em andamento como ocupada (`running`, limpo antes do callback), e a aprovação ganhou a mesma guarda. Teste novo em `MainLifecycleFixesGuardTest`.
- [x] Renderer morto: `onRenderProcessGone` agora destrói o WebView (remove da árvore, desliga clientes e ponte, anula `web` e `pageScripts`) pelo método compartilhado `destroyWebView()`, usado também no `onDestroy`; o painel de erro e os botões Tentar de novo e recuperação seguem recriando a Activity.
- [x] Voltar com retorno à sessão que falha no script não zera mais a confirmação de saída: `handleBack` preserva `lastExitBackAt` no ramo `RETURN_TO_SESSION`, então o segundo toque dentro de 2 segundos sai do app com **Voltar duas vezes para sair** ligado.
- [x] `clearPageState` e `onPageStarted` zeram os estados dos painéis laterais e sincronizam barra lateral e gesto de borda, eliminando painel fantasma que prendia o Voltar e os botões de painel depois de erro.
- [x] Aprovação tocada pela notificação com o painel de erro visível agora falha na hora com o aviso para abrir o DSH e responder manualmente, em vez de ficar pendente e rodar numa carga posterior.
- [x] Troca de servidor ou de perfil de acesso (`reloadActiveAccess` com limpeza) e troca de endereço na tela Credenciais agora limpam, além de cookies e histórico, o armazenamento web (`WebStorage.deleteAllData`), o cache e as credenciais HTTP do WebView.
- [x] Erro de sub-recurso (rede ou HTTP) não encerra mais o indicador do puxar para atualizar: o gesto só para em erro do quadro principal.
- [x] Navegação no meio da transferência de arquivos cancela só a transferência ativa (`cancelFileTransfer` em `onPageStarted`), preservando os arquivos pendentes para reaplicar no fim da nova carga.
- [x] Barra lateral: reordenação na barra do topo usa o comprimento do eixo; o recolhimento automático da bolinha flutuante não roda nem grava `barHidden` com a barra suprimida na tabela em tela cheia; a pausa assenta a visibilidade final da barra; o selo de atualização usa o comprimento calculado do topo, não a largura anterior à rotação.
- [x] Tabela em tela cheia: o botão fica limitado ao espaço visível ao rolar, e a saída com rotação automática desligada volta à orientação guardada ao entrar (`TableOrientationRules`), nunca à paisagem atual pedida pela tabela.
- [x] Perfis: `findCurrent` compara `accessProfiles` quando o perfil salvo tem o campo; a importação detecta duplicatas no formato portátil antes de recifrar (importar o mesmo arquivo com senhas duas vezes não duplica); a lista de chaves do arquivo legado v1 foi congelada na 1.0.0, então campos novos injetados à mão são ignorados; valores inválidos são ignorados já na decodificação.
- [x] Serviço, downloads e avisos: falha de `startForeground` e paradas do serviço avisam a MainActivity uma vez; temporários blob ativos ficam num registro de processo (`ActiveTempRegistry`) para a limpeza de uma instância nova não apagar a cópia em andamento da antiga; fim de turno só é descartado quando outra sessão está visível na tela.
- [x] Suíte: 711 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts, paridade em 489 strings nos quatro idiomas e varredura de privacidade com 0 achados.
- [ ] No Moto G52, com a reserva livre: compartilhar texto e responder pela notificação com o app aberto em segundo plano uma vez só; renderer morto ao vivo com Tentar de novo recriando a tela; perfil que só troca perfis de acesso aparecendo como não atual e aplicando ao tocar; importar duas vezes o mesmo arquivo com senhas sem duplicar; reordenar ícone na barra do topo em paisagem; bolinha flutuante fora da tabela após 3 segundos; sair da tabela em paisagem com rotação automática desligada voltando ao retrato; pausar no meio da animação de esconder a barra e voltar com o estado certo.
- [ ] No Xiaomi 14T, com o dedo: os mesmos fluxos manuais desta seção nos temas claro e escuro.
- Publicação 1.2.14 (versionCode 141): commits 17f597f, fef2149, fd9dcde, 3753e61 e eca107b na `main`, hashes local e remoto idênticos (HEAD eca107b61654ed47b15cb324b0d70689bc6ec134). Release v1.2.14 publicada com o asset único `dsh-android-1.2.14-release.apk` de 3328779 bytes, SHA-256 `f5c580202689caf7e98a6199813f81db67d5f2928f98abc79819788a7e53324e`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 711 testes JVM sem falhas em debug e release, lint sem erros, builds debug e release concluídas, `node --check` limpo nos scripts, paridade em 489 strings nos quatro idiomas e varredura de privacidade com 0 achados. A conferência no Moto G52 ficou pendente porque a reserva do aparelho é de outro chat (itens acima); a instalação da release assinada no aparelho segue pendente no item geral.
- Publicação 1.3.0 (versionCode 142): commit b76edf7 na `main`, hashes local e remoto idênticos (HEAD b76edf74a51b0a5e2a604c6b4e7e2f7b727e0d29). Release v1.3.0 publicada com o asset único `dsh-android-1.3.0-release.apk` de 3350642 bytes, SHA-256 `945097580fd832ac10baede3a7d23c984364ff2579524b461ef70269234fd712`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 732 testes JVM sem falhas em debug e release, lint com 0 erros (20 avisos, 1 dica), builds debug e release concluídas, `node --check` limpo nos scripts, paridade em 506 strings nos quatro idiomas e varredura de privacidade com 0 achados. Conferência no Moto G52 feita com a build de depuração instalada por cima: painel Navegador do DSH delegou `https://www.rottentomatoes.com/m/gremlins` para a tela nativa, a página carregou e o Voltar retornou ao DSH com o aviso no painel. A instalação da release assinada no aparelho segue pendente no item geral, e a conferência visual e de toque no Xiaomi 14T segue pendente.
- Publicação 1.4.0 (versionCode 143): commit 09f5a17 na `main`, hashes local e remoto idênticos (HEAD 09f5a1742f52236f487852bd95c99f6ed7e4d83e). Release v1.4.0 publicada com o asset único `dsh-android-1.4.0-release.apk` de 3354154 bytes, SHA-256 `7cbb602a3b07573e9da1c77e9971d6d7cd9fcd21bba1e395b8cb1a594e4658fd`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 736 testes JVM sem falhas em debug e release, lint com 0 erros (21 avisos, 1 dica), builds debug e release concluídas, `node --check` limpo nos scripts, paridade em 504 strings nos quatro idiomas e varredura de privacidade com 0 achados. Conferência no Moto G52 feita com a build de depuração instalada por cima: o painel nativo abriu dentro do painel direito do DSH sem tela separada, a página do Gremlins carregou dentro do painel e trocar de aba e voltar manteve a página no mesmo lugar. A instalação da release assinada no aparelho segue pendente no item geral, e a conferência visual e de toque no Xiaomi 14T segue pendente.

## Botão da tabela dentro da área do chat (1.4.1)

- [x] Causa: o botão de tela cheia da tabela era posicionado com `position: fixed` limitado à janela inteira, então ao rolar a tabela para trás do cabeçalho ele subia sobre a barra superior do chat (título e abas). Correção em `table_fullscreen.js`: `visibleBoundsFor` usa o ancestral `[data-conversation-scroll]` da tabela intersectado com a janela; o botão só aparece quando a tabela intersecta essa área, fica preso dentro dela com folga de 8 px, e some quando a área não comporta o botão. Fundo do botão transparente em repouso e no toque (`.dsh-table-fs-btn`), sem mudar o X da tela cheia.
- [x] No Moto G52 (30/12/2026, reserva deste chat), build de depuração 1.4.1 instalada por cima (`versionName=1.4.1`): como a sessão aberta era em branco, a conferência do botão foi feita pelo CDP do WebView com tabela sintética dentro de `[data-conversation-scroll]`, sem enviar mensagem nova. Com a tabela rolada para trás do cabeçalho (topo da tabela em -34,9 px CSS), o botão ficou em 54 px, logo abaixo do cabeçalho (que termina em 46 px), com fundo computado `rgba(0, 0, 0, 0)`; a captura da página mostra o botão dentro da área do chat, abaixo da linha de ícones do cabeçalho. Levando a tabela para fora da área visível (base em -44,5 px contra topo do contêiner em 46 px), o botão sumiu (`display: none`); removida a tabela sintética, nenhum botão restou. A abertura em tela cheia pelo toque segue coberta pelos testes puros e guardas existentes, sem mudança de comportamento.
- [ ] No Xiaomi 14T, com o dedo: o mesmo roteiro acima, nos temas claro e escuro.
- Publicação 1.4.1 (versionCode 144): commit 750036a na `main`, hashes local e remoto idênticos (HEAD 750036a2e1425ea3e0fb75a186f144dd0e822251). Release v1.4.1 publicada com o asset único `dsh-android-1.4.1-release.apk` de 3354726 bytes, SHA-256 `03026f61f5ca5d96af398e0300925a9d50e4a8d19c293c4fc5345553d67ba030`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 737 testes JVM sem falhas em debug e release, lint com 0 erros (21 avisos, 1 dica), builds debug e release concluídas, `node --check` limpo nos scripts, paridade em 504 strings nos quatro idiomas e varredura de privacidade com 0 achados. A instalação da release assinada no aparelho segue pendente no item geral, e a conferência visual e de toque no Xiaomi 14T segue pendente.

## Revisão completa: navegador, segurança, rede e avisos (1.4.2)

- [x] Navegador embutido: o corpo desmontado pelo DSH ao trocar de aba não é mais confundido com aba fechada; a aba continua viva enquanto o indicador `[data-dockkit-tab]` existir na sessão. `browser_delegate.js` guarda `handled`, URL e iframe por entrada, só esvazia o iframe quando a ponte confirma o envio e, ao remontar, manda `attach` sem URL; `BrowserPaneManager` não recarrega sessão existente, guarda a última URL ao descartar por limite e a usa se a sessão renascer. Desligar `IN_APP_BROWSER` restaura o `src` dos iframes e limpa o estado; religar volta a delegar.
- [x] Oclusão e Voltar: `elementFromPoint` no centro da aba oculta o painel nativo sob modal, Configurações, plugin e tabela em tela cheia; a tela cheia também chama `setSuspended(true/false)`, e `pauseWeb` não é desfeito pelo `onResume` enquanto suspenso. `BackNavigationRules` ganhou `BROWSER_BACK` depois de `PAGE_BACK` e antes de `WEB_BACK`; `MainActivity.handleBack` deixou de chamar o painel antes das regras. Causa da falha anterior: o `handleBack` consultava o histórico do navegador antes de tela cheia, Configurações, painéis e plugin.
- [x] Segurança do navegador: `BrowserTabSession` desliga cookies de terceiros, usa `shouldInterceptRequest` para devolver 403 a qualquer pedido HTTP(S) a servidor DSH configurado (inclusive subrecurso, iframe e redirecionamento) e captura popup em WebView de transporte sem JavaScript e sem armazenamento antes de qualquer requisição de rede. `BrowserUrlRules.isConfiguredServerRequest` centraliza a regra. WebSocket não é coberto por `shouldInterceptRequest` e continua como limite documentado.
- [x] Restaurar padrões: `SetupActivity.confirmResetSecurity()` chama `ProfileApplyRules.requiresResetSecurityConfirmation(AppProfiles.capture(this), isDeviceSecure())`; com `LOCK_CONFIRM_DISABLE` ligado em aparelho seguro, abre `StepUpPrompt` com os textos já existentes e só reseta após sucesso. O prompt pendente é cancelado no `onDestroy`.
- [x] Bloqueio: `LockActivity.cancelAuth()` devolve `AppLockGuard.RESULT_USER_CANCELED` (`Activity.RESULT_FIRST_USER`). `AppLockGuard.handleResult` só fecha a tarefa nesse código; em `RESULT_OK` desbloqueia; em qualquer outro cancelamento (como o sistema limpar a LockActivity para entregar uma nova intenção a uma MainActivity singleTask) mantém a cobertura e reabre o pedido, preservando a intenção capturada pelo `onNewIntent`.
- [x] Sonda de conexão: `CredentialsProbe` calcula um prazo total em `System.nanoTime()` por chamada de `test`, compartilhado entre a sonda de status e a da raiz, agenda um watchdog que chama `disconnect()` no vencimento e confere o prazo restante no laço de leitura. O caso de corpo lento que antes prendia o failover agora retorna `UNREACHABLE` dentro do prazo.
- [x] Reconexão, downloads e atualização: `ReconnectRules.NetworkGate.hasActive()` e `ReconnectController.handleNetworkLost` cancelam a retentativa agendada quando a última rede ativa some; `NativeDownload.startBlob` recusa token cujo temporário ainda está em `finishingTemps`; `UpdateDownloader` apaga o APK se o cancelamento chegar depois da verificação ou antes da entrega do callback de conclusão.
- [x] Avisos e aprovação: `ExternalIntentsCoordinator.applyApprovalAction` guarda a decisão nova quando `approvalRetrier` está ocupado e os callbacks comparam o id tentado com a pendência antes de limpar; a decisão mais recente é reaplicada e o id antigo não é repetido por cima. `notify.js` expõe `window.__dshNotifyRescan` e escuta `visibilitychange`; `PageScripts.rescanNotifyForBackground` é chamado no `onPause` da MainActivity depois de `NotificationCenter.setAppVisible(false)` e antes de pausar o WebView, exceto em recriação interna por tema/configuração.
- [x] Consistência: `AppConfig.classifyPassword` avalia a marca de ilegível antes de senha vazia; `ProfileSection` usa `CustomProfileRules.isFactoryDefault` no status Padrão; `ShareReceiveActivity` lê URIs de `received.getClipData()` e continua montando um `ClipData` novo e limpo.
- [x] Testes novos ou ampliados: `ProfileApplyRulesTest` (reset com e sem guarda), `BrowserUrlRulesTest` (subrecurso e credencial embutida no servidor), `BrowserPaneGuardTest` e `BrowserDelegateGuardTest` (segurança, retenção, oclusão, suspensão, `handled`), `BackNavigationRulesTest` (nova prioridade), `CredentialsProbeTest` (corpo lento contra prazo total), `ReconnectRulesTest` e `ReconnectFailoverGuardTest`, `PasswordStorageRulesTest`, `NativeDownloadGuardTest`, `UpdateDownloaderTest`, `LockLifecycleGuardTest`, `SettingsFinalReviewGuardTest`, `ReplyAndShareGuardTest`, `ScriptBehaviorTest` e `MainLifecycleFixesGuardTest`.
- [x] Suíte: 755 testes JVM sem falhas em debug e release (120 arquivos de teste); `lintDebug` com 0 erros, 20 avisos e 1 dica; `lintRelease` com 0 erros, 19 avisos e 1 dica; `assembleDebug` e `assembleRelease` concluídas; `node --check` limpo em todos os scripts de `res/raw`; paridade em 504 strings, 7 arrays e 2 plurais nos quatro idiomas; varredura de privacidade com 0 achados e código de saída 0.
- [x] No Moto G52 (31/12/2026), build de depuração 1.4.2 instalada por cima da 1.4.1 (`versionCode=145`, `versionName=1.4.2`), via CDP do WebView e aba sintética de teste, sem enviar mensagem na conversa: o painel nativo abriu e carregou `https://example.com/` (alvo `Example Domain`); naveguei o WebView nativo para `https://example.org/`, removi e recriei o corpo da aba com o iframe apontando para `https://example.com/` depois de 2,6 s, e o alvo nativo permaneceu em `https://example.org/` (página preservada, sem recarga pela URL do iframe). Um overlay sintético opaco no centro da aba fez o painel nativo sumir e, ao removê-lo, voltar com o mesmo `https://example.org/`. A lista de alvos do CDP continuou em `https://example.org/` depois de `tableFullscreen open=true`, `input keyevent 4` e `open=false`; o Voltar fechou a tela cheia (o painel nativo ficou suspenso no modo paisagem e voltou ao normal) sem navegar o histórico do navegador. A orientação física voltou para retrato e o encaminhamento CDP foi removido.
- [x] No Moto G52, aviso de cartão ao ir para segundo plano: com um `div[data-approval-key]` sintético inserido no DOM via CDP, o `dumpsys notification` não listava o pacote com o app visível; depois de `input keyevent 3` (Home) passou a listar a notificação do cartão; ao voltar ao app e remover o cartão, deixou de listar. As mesmas listas e o DOM sintético foram limpos, o app foi reiniciado e o log recente não mostrou falha fatal.
- [ ] No Xiaomi 14T, com o dedo: repetir a troca de aba, a oclusão por Configurações e tabela em tela cheia, o Voltar na tela cheia e o aviso de cartão ao ir para segundo plano, nos temas claro e escuro.
- [ ] Em aparelho com PIN ou senha: Restaurar padrões com "Confirmar ao desativar" ligado deve pedir biometria/PIN e cancelar sem apagar nada; abrir notificação, atalho ou compartilhamento com o pedido de bloqueio em tela deve reabrir o bloqueio sem fechar o app nem perder a ação. O Moto G52 usado nesta rodada não tem trava de tela, então esse caminho não foi exercitado no aparelho.
- Publicação 1.4.2 (versionCode 145): commit 89f20db167c062d4416f774b2bdbd1d4d8e1a142 na `main`, hashes local e remoto idênticos. Release v1.4.2 publicada com o asset único `dsh-android-1.4.2-release.apk` de 3360738 bytes, SHA-256 `a1fae1b0285eb2147ad8da3e81bb57667e2f02d42e9ec81405fb34c91c31dd87`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 755 testes JVM sem falhas em debug e release; `lintDebug` com 0 erros, 20 avisos e 1 dica; `lintRelease` com 0 erros, 19 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo nos scripts; paridade em 504 strings, 7 arrays e 2 plurais nos quatro idiomas; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52 e a conferência no Xiaomi 14T seguem pendentes, assim como Restaurar padrões e o bloqueio em aparelho com PIN ou senha, pois o Moto G52 usado nesta rodada não tem trava de tela.

## Lotes de correção: blob, WebSocket e avisos em segundo plano (1.4.3)

- [x] Lote 1, commit e30f83f: `DownloadRules.BLOB_SESSION_IDLE_MS` e `isBlobSessionExpired`; `NativeDownload` guarda `lastActivityMs`, renova no `appendBlob`, aplica a expiração em `startBlob`, `appendBlob` e `finishBlob`, agenda a próxima expiração no `Handler` principal e cancela a varredura no `shutdown`. Sessão parada há mais de 5 minutos é fechada, apagada e não aceita mais blocos nem conclusão. Testes novos em `DownloadRulesTest` e `NativeDownloadGuardTest`.
- [x] Lote 2, commit 60fb9cd: `BrowserWebSocketRules` normaliza host e porta efetiva dos servidores DSH (inclusive IPv6 e porta padrão), bloqueia `ws` e `wss` e gera um script que envolve `WebSocket` e `WebSocketStream`, preservando protótipo, constantes e URLs inválidas para o comportamento nativo. `BrowserTabSession` registra o script com `WebViewCompat.addDocumentStartJavaScript`, troca quando a lista de servidores muda, remove ao destruir e recusa abrir HTTP(S) com a nova mensagem `browser_error_webview_update` quando o WebView não suporta `DOCUMENT_START_SCRIPT`. Testes em `BrowserWebSocketRulesTest`, `BrowserPaneGuardTest` e paridade nos quatro idiomas.
- [x] Lote 2 no Moto G52 (31/12/2026, build de depuração): página local servida em `http://127.0.0.1:18080` pelo PC com `adb reverse tcp:18080 tcp:18080`, aberta por aba sintética no painel nativo via CDP. A página mostrou `blocked=SecurityError:Conexao WebSocket bloqueada pelo app` para `ws://<servidor-DSH-configurado>:3080/socket`, `allowed=constructed` para `ws://example.com/socket` e `stream=SecurityError:Conexao WebSocket bloqueada pelo app`; `window.__dshWebSocketBlocked` era `true`. O túnel e o encaminhamento foram removidos e o app foi reiniciado.
- [x] Lote 3, commit 59fe56d: `BackgroundSessionRules` decide o início e o recuo de 5 s até 60 s; `BackgroundNotifyHost` cria WebView sem interface no serviço, carrega a página atual do DSH, valida mesma origem e Basic Auth com as credenciais guardadas, cancela certificado inválido, injeta `notify.js` e entrega `post`, `dismiss` e `sessionState` ao `NotificationCenter`. `DshNotifyBridge` passou a usar `Handler` principal sem `Activity`; `HttpAuthRules` ficou acessível ao host. `MainActivity` inicia o host apenas em destruição pelo sistema com página carregada, mesma origem e serviço rodando, não limpa `SESSION_ACTIVE` nem para o serviço nesse caso, e encerra o host no `onResume`. `NotifyService` para o host em start recusado, timeout, tarefa removida e `onDestroy`. Guardas em `BackgroundSessionRulesTest` e `BackgroundHostGuardTest`.
- [x] Lote 3 no Moto G52: a opção de desenvolvedor "Não manter atividades" não destruiu a Activity nesta ROM, embora `always_finish_activities=1` estivesse gravado; por isso o caminho real de `onDestroy` do sistema não foi observado no aparelho, apenas coberto por regra e guardas. Para provar o host sem essa destruição, um hook temporário de depuração (removido do código antes do commit) iniciou `NotifyService.startBackgroundHost` 1,5 s depois de ir para a tela inicial. O serviço criou uma segunda página DSH (alvo CDP com `timeOrigin` mais novo, `visibility=visible`, `innerWidth=0` e `innerHeight=0`); um `div[data-approval-key]` sintético inserido só nela gerou notificação (`NotificationRecord` do app passou de 1 para 3 e caiu para 2 ao remover o cartão, sobrando serviço e resumo de grupo), e ao voltar ao app o alvo do host foi destruído, restando um único WebView. `always_finish_activities` foi restaurada para o valor original (`null`); o hook não está no código commitado.
- [x] Suíte: 767 testes JVM sem falhas em debug e release (123 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; `assembleDebug` e `assembleRelease` concluídas; `node --check` limpo; paridade em 505 strings, 7 arrays e 2 plurais nos quatro idiomas; build final de depuração 1.4.3 (`versionCode=146`, `versionName=1.4.3`) instalada no Moto G52 e aberta sem falha fatal.
- [ ] No Xiaomi 14T, com o dedo: repetir o teste de WebSocket e o retorno ao app depois do aviso de fundo, nos temas claro e escuro.
- [ ] Em aparelho com PIN ou senha e em aparelho onde a destruição da Activity pelo sistema seja observável: confirmar o host de fundo sem hook, Restaurar padrões e o bloqueio.
- Publicação 1.4.3 (versionCode 146): commits e30f83f (Lote 1), 60fb9cd (Lote 2), 59fe56d (Lote 3) e 4e138a3 (versão, changelogs, README e checklist) na `main`, com hashes local e remoto idênticos nos envios. Release v1.4.3 publicada com o asset único `dsh-android-1.4.3-release.apk` de 3370958 bytes, SHA-256 `34148e0b860c57f4e0904704f6fcf4e0799bf0651cea76313ed69e8d125ec034`, assinado com o mesmo certificado de release das versões anteriores (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 767 testes JVM sem falhas em debug e release; `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo nos scripts; paridade em 505 strings, 7 arrays e 2 plurais nos quatro idiomas; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52, a conferência no Xiaomi 14T, o gatilho real de destruição da Activity pelo sistema (a opção Não manter atividades não o reproduziu nesta ROM) e os fluxos de Restaurar padrões e bloqueio em aparelho com PIN ou senha seguem pendentes.

## Revisão de bugs e fechamento de brechas (1.4.4)

- [x] Navegador embutido: `BrowserWebSocketRules.documentStartScript` passou a bloquear `Worker` e `SharedWorker` com `SecurityError`, além de `WebSocket` e `WebSocketStream`. Como todo Worker pode abrir WebSocket fora do objeto global da janela, todos os Workers ficam bloqueados na área. `pageActionAfterServerChange` decide entre conservar, recarregar, retirar a página que virou servidor DSH ou retirar quando falta suporte; `BrowserTabSession` recarrega, limpa para `about:blank` ou mostra erro, e Recarregar, Voltar, Avançar e popup passam por `ensureWebSocketRuleForLoad`. O `onPageStarted` de `about:blank` não esconde mais o erro.
- [x] Backup e credenciais: `backup_rules.xml` e os dois blocos de `data_extraction_rules.xml` excluem `<exclude domain="root" path="app_webview" />`, além das seis preferências. `AccessProfileStore.ensureMigrated` compara o perfil ativo com o espelho por `AccessProfileRules.mirrorMatches` e regrava o espelho divergente sem decifrar a senha.
- [x] Renderer e perfis: `MainActivity.recreateAfterResultIfRendererGone` recria a Activity nos retornos de bloqueio, Configurar, Credenciais e Perfis quando o renderer morreu, preservando a ação pendente. `StableProperties` grava os textos versionados sem data e com chaves ordenadas; `CustomProfileCodec` normaliza o retrato antigo de perfis de acesso ao ler; perfis já salvos voltam a casar, a duplicata é detectada e o rádio do perfil ativo não desmarca.
- [x] Avisos e ajustes: o host de fundo usa `NotificationCenter.notifyFromBackground`, sem botões de ação que dependem da tela viva; o receptor só apaga o aviso depois de `MainActivityRef` aceitar o despacho; `onSessionState` chama `NotifyService.sync`; filhos de `APP_LOCK` em aparelho sem bloqueio de tela mostram a orientação certa; idioma nulo ou `und` na voz cai para inglês.
- [x] Testes: 774 testes JVM sem falhas em debug e release (123 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; `assembleDebug` e `assembleRelease` concluídas; `node --check` limpo; paridade em 505 strings, 7 arrays e 2 plurais nos quatro idiomas. Testes novos cobrem o snapshot estável, a normalização do perfil antigo, o mirror, o rádio, a voz, o texto do bloqueio, a decisão de troca de servidores, o Worker no script, a remoção do aviso antes do erro e o retorno após renderer morto.
- [x] Moto G52 (31/12/2026, build de depuração 1.4.4, `versionCode=147`): o renderer foi derrubado com `Page.crash` pelo CDP e o painel INTERFACE apareceu; em Configurar > Conta e recuperação > Recuperação, a tela voltou ao painel de autenticação em vez de ficar em Conectando. O perfil antigo `TesteC1`, que aparecia como Personalizado, voltou a `Perfil atual: TesteC1`; tocar no rádio marcado o manteve marcado. Segurança mostrou nas linhas filhas a orientação de configurar a senha do aparelho. No painel nativo, página local em `http://127.0.0.1:18080` mostrou `Worker=SecurityError: Recurso bloqueado pelo app`, `SharedWorker=ausente` e `WebSocketExterno=construido`; o painel, o túnel e o servidor de teste foram removidos.
- [ ] No Xiaomi 14T, com o dedo: conferir o rádio do perfil, os textos de Segurança e o aviso do host de fundo nos temas claro e escuro.
- [ ] Em aparelho com bloqueio de tela e no caminho observável de destruição da Activity: conferir o host de fundo sem hook, os avisos sem botões e o encerramento do serviço ao terminar o turno. A transferência real entre aparelhos também não foi exercitada; a exclusão de `app_webview` foi conferida nas regras e nos testes.
- Publicação 1.4.4 (versionCode 147): commit d329c969518dc6339790b8fc05c75f5d003f416f na `main`, com hash local e remoto idênticos. Release `v1.4.4` publicada com o asset único `dsh-android-1.4.4-release.apk` de 3373970 bytes, SHA-256 `f7f8706b01e46d34a7bb1222a672855f81b9077d89db6d7c1156fc2e577db92e`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 774 testes JVM sem falhas em debug e release; `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release assinado concluídas; `node --check` limpo; paridade em 505 strings, 7 arrays e 2 plurais nos quatro idiomas; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52 segue pendente porque o aparelho está com a build de depuração, de assinatura diferente.

## Correções de confiabilidade (1.4.5)

- [x] Botão da tabela após o histórico: `table_fullscreen.js` cancelou a atualização pendente e passou a religar o observador no `pageshow` persistido, sem esperar rolagem ou toque. Em Chromium com o cache de retorno do histórico ligado, a página voltou com `persisted=sim`, continuou com 1 botão sem rolagem e a tabela nova recebeu o segundo botão. No WebView do Moto sob CDP a página voltou com `persisted=nao` e recarregou por inteiro; nesse caso o botão também apareceu, mas a prova do cache de histórico continua sendo a do Chromium.
- [x] Navegador embutido sem laço constante: `browser_delegate.js` passou a sincronizar por mutação, clique, rolagem, redimensionamento, retorno do histórico e pedido do app; só mantém um acompanhamento por quadro da aba já anexada. Com 20 abas e painel fechado, a medição em Chromium ficou em zero busca, zero posição, zero toque e zero quadro do delegado durante 2 s. Com o painel aberto, 120 quadros em 2 s fizeram 120 leituras de posição e 120 testes de toque, sem busca nas outras abas; o `attach` de renovação saiu perto de 3 s. Desligar o módulo mandou `hide`, devolveu o `src` original do iframe e zerou o trabalho. No Moto, a página local com painel fechado também ficou em zero consultas durante 2 s; o painel de teste, o túnel e o servidor foram removidos. A revisão encontrou uma aba fechada em segundo plano que não recebia `dispose` com outra ainda anexada; o temporizador de descarte de 2,1 s foi adicionado e a simulação passou a mostrar `dispose` da aba removida com a outra ainda anexada. A guarda está em `BrowserDelegateGuardTest`.
- [x] Aviso de fim do monitoramento: `NotificationRules.CHANNEL_SERVICE_ALERTS` (`dsh_servico_avisos`) foi criado com `IMPORTANCE_DEFAULT` e sem selo. `NotificationCenter.notifyServiceTimeout` publica nele e chama `ensureChannels`; a notificação fixa do serviço continua no canal `dsh_servico`, mínimo. No Moto, `dumpsys notification` mostrou `dsh_servico_avisos` com importância 3 e `dsh_servico` com importância 1. O canal tem nome e descrição nos quatro idiomas. Disparar o timeout real do Android não foi feito.
- [x] Recarga automática limitada: `ProbeRetryGate` autoriza a primeira sonda bem-sucedida e nega as seguintes até novo armamento; sonda falha não consome a chance. `MainActivity` arma na carga concluída, no teste manual, na troca de perfil ou credencial e na escolha manual de servidor; `showMainFrameError` não arma mais. Os testes cobrem a sequência e as guardas impedem o retorno do armamento dentro do erro. A tela de diagnóstico continua aparecendo em cada erro.
- [x] Testes: 781 testes JVM sem falhas em debug e release (125 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; paridade em 507 strings, 7 arrays e 2 plurais nos quatro idiomas.
- [x] Moto G52 (31/12/2026, build de depuração 1.4.5, `versionCode=148`): instalada por cima da build de depuração 1.4.4, com `versionCode=148` e `versionName=1.4.5`; canais novos criados; página sintética em `http://127.0.0.1:18081` aberta no painel nativo via ponte e CDP mostrou 1 botão antes da navegação, zero consultas do delegado em 2 s com o painel fechado, e 2 botões depois de inserir outra tabela após a volta pelo histórico. O WebView não restaurou do cache de histórico nessa volta; a página recarregou e o botão voltou pelo próprio carregamento.
- [ ] Confirmar em Android WebView sem depuração anexada se o cache de histórico é usado e se o botão retorna pelo `pageshow`. Sob CDP, o Moto não usou o cache.
- [ ] Ver o aviso de timeout do serviço em si aparecer no sistema. O canal e a importância foram conferidos no aparelho; o timeout real do Android não foi forçado.
- [ ] Continuam pendentes as conferências anteriores: carga normal do DSH no Moto com credencial aceita, instalação da release assinada no Moto, conferência com o dedo no Xiaomi 14T, host de fundo sem hook e transferência real entre dois aparelhos.
- Publicação 1.4.5 (versionCode 148): commit d761a67ff73d9a6143a87b431147bc39d30061b1 na `main`, com hash local e remoto idênticos. Release `v1.4.5` publicada com o asset único `dsh-android-1.4.5-release.apk` de 3377166 bytes, SHA-256 `cc67dd51a85820af2d718d3b3de127edd07e5ea322bd431e9479b81d78be3073`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 781 testes JVM sem falhas em debug e release (125 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release assinado concluídas; `node --check` limpo; paridade em 507 strings, 7 arrays e 2 plurais nos quatro idiomas; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52, a carga normal do DSH com credencial aceita e as demais conferências de aparelho seguem pendentes.

## Configurar arrastável para a direita (1.5.0)

- [x] Gesto: `SwipeDismissRules` separa as decisões puras (início só à direita com dominância horizontal, progresso limitado, fechamento a partir de 25% da largura ou 800 dp/s, escurecimento que zera nas pontas). `SwipeDismissLayout` acompanha o dedo, desenha um fundo escurecido atrás, usa `VelocityTracker` e `ValueAnimator`, fecha uma vez só, volta ao lugar ao soltar antes do limite e cancela o gesto ao pausar, mudar a largura ou desanexar.
- [x] Controles preservados: o gesto não começa em `EditText`, `TextInputLayout`, `CompoundButton` (inclui `MaterialSwitch`), `AbsSeekBar`, `Slider` ou `RangeSlider` do Material nem em view que role na horizontal; também fica desligado com explorador de toque e com mais de um dedo. A guarda `SettingsSwipeDismissGuardTest` protege essas exclusões.
- [x] Tema e janela: `SetupActivity` e `SettingsDetailActivity` usam os estilos translúcidos `AppTheme.Settings.Swipe` e `.Dark`, com o tema inicial também translúcido no manifesto. `ThemeUtil.applySwipeSettings` aplica destaque e cor dinâmica; `applySwipeSystemBars` usa `SystemBarScrimDrawable` sem preencher o centro, então só as faixas das barras ficam opacas. As outras telas continuam com os temas e fundos opacos.
- [x] Layout e fechamento: os dois `ScrollView` foram envolvidos por `SwipeDismissLayout` e receberam o fundo normal do tema. O fechamento pelo arrasto não define resultado, desliga a transição de fechamento do sistema (API 34+ por `overrideActivityTransition`; API 33 por `overridePendingTransition`) e o `onPause` cancela um arrasto pendente. Sem permissão, módulo ou string de interface nova.
- [x] Testes: 791 testes JVM sem falhas em debug e release (127 arquivos); `lintDebug` e `lintRelease` com 0 erros, 22 e 21 avisos e 1 dica; builds debug e release concluídas; paridade em 507 strings, 7 arrays e 2 plurais nos quatro idiomas. Testes novos: `SwipeDismissRulesTest` e `SettingsSwipeDismissGuardTest`; guardas de tema e de manifesto atualizadas para exigir os dois temas translúcidos e manter as demais telas opacas.
- [x] Moto G52 (31/12/2026, build de depuração 1.5.0, `versionCode=149`): arrasto parcial com o dedo preso por `input motionevent` mostrou Configurar deslocada, a tela principal escurecida atrás e as barras fixas; soltar antes do limite devolveu a página ao lugar; arrasto completo fechou e voltou à MainActivity. O mesmo ocorreu em Avisos, inclusive com arrasto parcial revelando Configurar atrás. Rolar na vertical funcionou; arrastar sobre um interruptor não moveu a página e o interruptor continuou tratando o toque; a busca recebeu texto com o teclado aberto, arrastar dentro do campo não moveu a página e Configurar fechou mesmo com a busca e o teclado abertos. O tema escuro foi conferido com `cmd uimode night yes` e o aparelho foi restaurado para `auto` no tema claro. O interruptor de aviso alterado no teste foi religado. O gesto também foi conferido com o layout escuro.
- [ ] No Xiaomi 14T, com o dedo: conferir o arrasto na raiz e em uma página de seção, o retorno antes do limite, o fechamento com a busca/teclado e os temas claro e escuro. A sensação de abertura/fechamento e eventual animação dupla não pode ser avaliada só por capturas estáticas do Moto.
- [x] Diálogo Tema sobre Aparência e toque: um arrasto sobre o diálogo aberto não moveu nem fechou a página de trás; o diálogo saiu e a opção continuou **Seguir o sistema**. Dois toques no voltar do sistema retornaram de Aparência e toque para Configurar e depois para a tela principal.
- [ ] O gesto iniciado na borda com navegação por gestos do Android não foi exercitado no Moto, que usa três botões; o componente não altera as faixas de gesto do sistema.
- Publicação 1.5.0 (versionCode 149): commit 99e064cdb7bbf4f5996dc2ae27b5b60f4e294e3c na `main`, com hash local e remoto idênticos. Release `v1.5.0` publicada com o asset único `dsh-android-1.5.0-release.apk` de 3382334 bytes, SHA-256 `c7ee0d1d18ee2ee0f662598c7bec8cf0e8fa71b21649ab180c68af9a5bc8b788`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 791 testes JVM sem falhas em debug e release (127 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release assinado concluídas; paridade em 507 strings, 7 arrays e 2 plurais nos quatro idiomas; varredura de privacidade com 0 achados. O Xiaomi 14T, o gesto na borda com navegação por gestos e as conferências anteriores de aparelho seguem pendentes.

## Toque duplo na barra lateral (1.5.1)

- [x] Regra: `SideBarTapGate` aceita um toque por botão a cada 500 ms; um toque recusado não renova a janela e cada botão tem a própria instância. `SideBarDragController.installSideDrag` coloca a guarda no `OnClickListener`, então toque e acessibilidade passam por ela.
- [x] Botões diretos: `SideBarController.installTap` protege a engrenagem de reserva, esconder/mostrar a barra e a bolinha flutuante. Esconder e mostrar compartilham a mesma guarda porque ocupam o mesmo ponto da tela; sem isso, mostrar a barra e tocar de novo no mesmo lugar escondia a barra. O teste no Moto mostrou esse caso antes do ajuste.
- [x] Configurações: `MainActivity.openSettings` usa `settingsLaunchPending`, marcado antes de abrir `SetupActivity` e limpo em `onResume`, então dois toques não empilham duas telas mesmo com a abertura lenta.
- [x] Testes: 799 testes JVM sem falhas em debug e release (129 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; paridade em 507 strings, 7 arrays e 2 plurais nos quatro idiomas. Testes novos: `SideBarTapGateTest` e `SideBarTapGuardTest`.
- [x] Moto G52 (31/12/2026, build de depuração 1.5.1, `versionCode=150`): dois toques em 133 ms na engrenagem deixaram uma única `SetupActivity` em `dumpsys activity activities`; dois toques em 200 ms em silenciar mudaram o botão uma vez; trocar perfil abriu um único painel; ocultar com dois toques em 185 ms deixou a barra oculta; mostrar com dois toques em 132 ms deixou a barra visível. No ajuste anterior, mostrar e tocar de novo no mesmo ponto escondia a barra de volta; agora fica visível.
- [ ] No Xiaomi 14T, com o dedo: conferir toque duplo na engrenagem, em silenciar, em ocultar/mostrar e na bolinha flutuante. Os botões de tela cheia, painéis e bolinha estavam desligados na configuração do Moto nesta rodada.
- [ ] Continua pendente a conferência manual dos botões de recarregar, tela cheia, painéis e bolinha flutuante, que usam a mesma guarda mas não foram acionados no aparelho.
- Publicação 1.5.1 (versionCode 150): commit 392fca1f7a5964db0bf2608ac46846f9bfdb2020 na `main`, com hash local e remoto idênticos. Release `v1.5.1` publicada com o asset único `dsh-android-1.5.1-release.apk` de 3383086 bytes, SHA-256 `7a5a0aaaaa1da1ccdbaaf88119adedc76e816c14731459cd1f471871ff125d85`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 799 testes JVM sem falhas em debug e release (129 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release assinado concluídas; paridade em 507 strings, 7 arrays e 2 plurais nos quatro idiomas; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52 e a conferência no Xiaomi 14T seguem pendentes.

## Página de plugin arrastável para a esquerda (1.6.0)

- [x] Script: `panel_state.js` ganhou `window.__dshDismissPluginPage`, separado de `window.__dshReturnToSession`, que fecha a página pelo mesmo clique na sessão e pela mesma animação de saída do botão Voltar, sem passar pelo aviso de sair. O evento `pluginBackState` passou a levar `swipeAvailable`, verdadeiro só com página visível, sessão anterior, sem Configurações, diálogo ou menu visível e sem transição em andamento. O toque inicial na página também bloqueia campo editável, seleção de texto ativa e conteúdo com rolagem horizontal.
- [x] Gesto nativo: `EdgeSwipeRules.CloseTarget` distingue painel esquerdo, painel direito e página de plugin; painéis abertos têm prioridade e a página só é alvo com os dois fechados. `EdgeSwipeLayout` arma o fechamento de plugin apenas com `swipeAvailable`, e `MainActivity` chama `PageScripts.dismissPluginPageBySwipe`, que executa `__dshDismissPluginPage`, em vez do caminho de voltar. O estado é zerado ao iniciar a página, limpar a página e no `pagehide`.
- [x] Testes: 809 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo em todos os scripts. Testes novos: `PluginSwipeGuardTest` e casos em `EdgeSwipeRulesTest`; guardas de plugin, ciclo de vida, erro e versão atualizadas.
- [x] Moto G52 (31/12/2026, build de depuração 1.6.0, `versionCode=151`, instalada por cima da 1.5.1): servidor local via túnel e painel real de Plug-ins. Arrasto real de (700, 1800) a (150, 1800) em 400 ms fechou a página e voltou à sessão anterior, com `globalPanel=false` e sem aviso de sair. Captura durante um arrasto lento de 3 s mostrou a página deslocada para a esquerda e o chat atrás; o WebView contava 5 animações ativas (`getAnimations`). Gesto curto de 30 px, para a direita, iniciado no campo de busca e vertical mantiveram a página aberta. Com o painel esquerdo aberto sobre o plugin, o primeiro arrasto fechou só o painel e o segundo fechou o plugin. Com um menu aberto, a página recebeu `swipeAvailable=false` e `swipeAvailable=true` ao fechar o menu; a página não fechou. Abrir plugin com painel direito aberto escondeu o painel direito (`rightOpen=false` nas mensagens), então não houve no aparelho um caso com os dois visíveis. Com `panelSwipe=false` nas preferências, o arrasto manteve o plugin aberto; o módulo foi restaurado ao padrão.
- [ ] Sem sessão anterior: recarregar o DSH sempre reabriu uma sessão, então o gesto sem sessão não foi observado no aparelho. Fica coberto pelo estado `swipeAvailable` e pelas guardas; o botão Voltar manteve o comportamento antigo nos testes JVM.
- [ ] Navegação por gestos nas bordas: o Moto usa três botões; a exclusão do voltar do sistema para o arrasto de plugin segue a mesma faixa dos painéis e precisa ser conferida no Xiaomi 14T.
- [ ] Xiaomi 14T, com o dedo: conferir o arrasto em página de plugin a partir do centro e perto das bordas, o retorno antes do limite, gesto curto, vertical, campo de busca, menu aberto e módulo desligado.
- [x] O teste do Moto usou o painel real de Plug-ins e servidor local; as preferências do aparelho foram restauradas com hashes idênticos e os túneis CDP e de rede foram removidos.
- Publicação 1.6.0 (versionCode 151): commit 33941ac4df7ded0385fd2805c7b10ba3aa669797 na `main`, com hash local e remoto idênticos. Release `v1.6.0` publicada com o asset único `dsh-android-1.6.0-release.apk` de 3384934 bytes, SHA-256 `8453783c69907dc3a5937642f5a965a44475e1781d8fe1176e783a7160c069e4`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 809 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52 (o aparelho ficou com a build de depuração 1.6.0), a conferência no Xiaomi 14T, o gesto sem sessão anterior e o arrasto a partir das bordas com navegação por gestos seguem pendentes.

## Opções separadas para os arrastos (1.7.0)

- [x] Opções: `SETTINGS_SWIPE` (`settingsSwipe`) controla o arrasto que fecha Configurar e as páginas de seção; `PLUGIN_SWIPE` (`pluginSwipe`) controla o arrasto que fecha a página de plugin; `PANEL_SWIPE` (`panelSwipe`) continua controlando apenas abrir e fechar os painéis laterais. As três vêm ligadas por padrão, aparecem em **Tela e gestos** e entram nos perfis personalizados.
- [x] Configurar: `SwipeDismissLayout` ganhou `setSwipeEnabled`; o gesto só começa com o interruptor ligado. `SetupActivity` e `SettingsDetailActivity` aplicam `SETTINGS_SWIPE` ao abrir, ao voltar para a tela, ao alternar o interruptor e ao reconstruir a interface, inclusive ao aplicar perfil.
- [x] Plugin: `EdgeSwipeLayout` tem permissões separadas para painel e plugin, e `EdgeSwipeRules.closingTarget` recebe as duas permissões. `MainActivity` usa `PLUGIN_SWIPE` no fechamento da página e na exclusão de gestos. Com `PANEL_SWIPE` desligado, a borda direita só fica fora do voltar do sistema enquanto a página de plugin está disponível para fechar; painéis abertos continuam tendo prioridade.
- [x] Textos: nome e descrição próprios em português, inglês, espanhol e chinês; a descrição do arrasto dos painéis voltou a falar só dos painéis.
- [x] Testes: 813 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo. Guardas novas ou ampliadas: `SettingsCatalogTest`, `ProfileSettingsTest`, `ModuleRulesTest`, `EdgeSwipeRulesTest`, `PluginSwipeGuardTest` e `SettingsSwipeDismissGuardTest`.
- [x] Moto G52 (31/12/2026, build de depuração 1.7.0, `versionCode=152`, instalada por cima da 1.6.0): em Configurar > Tela e gestos, os dois interruptores novos apareceram ligados. Desligar **Arrasto para fechar Configurar** gravou `settingsSwipe=false` e o arrasto para a direita na página Tela e gestos não fechou a tela; religar gravou `true` e o arrasto seguinte voltou a fechar. Desligar **Arrasto para fechar página de plugin** gravou `pluginSwipe=false`; com o painel lateral ainda ligado, o arrasto na página real de Plug-ins a manteve aberta. Com `pluginSwipe=true` e `panelSwipe=false`, a página fechou pelo arrasto e a borda esquerda não abriu o painel. As preferências do aparelho foram restauradas com hashes idênticos e os túneis CDP e de rede removidos.
- [ ] Xiaomi 14T, com o dedo: conferir os três interruptores, os dois arrastos com cada opção ligada e desligada e, com navegação por gestos, a borda direita ao fechar a página de plugin com o arrasto dos painéis desligado.
- [ ] A instalação da release assinada 1.7.0 no Moto G52 não foi feita; o aparelho ficou com a build de depuração. A publicação desta versão será registrada abaixo.
- Publicação 1.7.0 (versionCode 152): commit 56c2554c773ae80400005f27d95656ccc14960f1 na `main`, com hash local e remoto idênticos. Release `v1.7.0` publicada com o asset único `dsh-android-1.7.0-release.apk` de 3389326 bytes, SHA-256 `2b12db9be3c0c026fe3b6b833d5c143c5f08abb5725144b7f72fd4ba8370e89b`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 813 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52, a conferência no Xiaomi 14T e as demais pendências de aparelho continuam em aberto.

## Resposta mais rápida no arrasto de plugin (1.7.1)

- [x] Gesto nativo: `EdgeSwipeLayout` ganhou `PLUGIN_CLOSE_DISTANCE_DP = 16`, separado dos 36 dp dos painéis; `EdgeSwipeRules.closingTarget` ganhou sobrecarga com `panelDistance` e `pluginDistance`. A proporção de 1,5 e as guardas de painel, campo, menu, diálogo, seleção e rolagem horizontal não mudaram.
- [x] Saída: `plugin_back.css` passou de 300 ms com `--ds-ease-in-out` para 180 ms com `cubic-bezier(0.2, 0, 0, 1)`, mantendo o fundo do tema e `prefers-reduced-motion` sem animação.
- [x] Script: `panel_state.js` ganhou um `MutationObserver` de atributos, com `subtree`, que reenvia `pluginBackState` na hora para `data-global-panel`, `data-conversation-session`, `aria-modal`, `data-menu-popup` e `hidden`, sem esperar os 200 ms do agrupamento. `waitForPluginExit` usa `MutationObserver` e prazo de 600 ms, sem laço de 16 ms.
- [x] Testes: 816 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; verificador da skill OK. Guardas novas ou ampliadas em `EdgeSwipeRulesTest`, `PluginSwipeGuardTest` e `PluginBackTransitionCssTest`.
- [x] Moto G52 (31/12/2026, build de depuração 1.7.1, `versionCode=153`): com servidor local e o painel real de Plug-ins, o mesmo arrasto de (700,1800) a (150,1800) em 350 ms foi comparado com a 1.7.0 instrumentada pelo CDP, sem alterar o app. Na 1.7.0: disparo do gesto aos 42,1 ms, animação pronta aos 163 ms e fim aos 495,7 ms. Na 1.7.1 final: disparo aos 18,9 ms, animação pronta aos 127,2 ms e fim aos 396,4 ms. O rastro de `getAnimations()` mostrou `dsh-plugin-back-out` com duração de 180 ms, contra 300 ms antes.
- [x] Moto G52, guardas do gesto na 1.7.1: arrasto curto de 30 px manteve a página aberta e um arrasto de 60 px fechou (antes o limite era cerca de 90 px). Arrasto vertical, arrasto começado dentro do campo de busca e arrasto com o menu do plugin aberto mantiveram a página aberta; depois de fechar o menu, o arrasto normal fechou. Abrir o plugin e arrastar em seguida: o aviso `pluginBackState` com `swipeAvailable=true` saiu entre 106 e 155 ms depois do toque no botão Plug-ins, antes dos 337 ms observados com o agrupamento antigo de 200 ms.
- [ ] Arrasto iniciado cerca de 250 ms depois de abrir o plugin ainda foi ignorado em algumas tentativas no Moto; a partir de cerca de 300 ms fechou. O tempo restante parece vir do processamento do WebView e da página no aparelho. Conferir no Xiaomi 14T um arrasto imediato após abrir o plugin.
- [ ] Xiaomi 14T, com o dedo: conferir o limiar de 16 dp, a animação de 180 ms, campo de busca, menu, vertical, arrasto curto, arrasto imediato após abrir o plugin e os três interruptores de arrasto das versões anteriores.
- [ ] A instalação da release assinada 1.7.1 no Moto G52 não foi feita; o aparelho ficou com a build de depuração 1.7.1. A publicação desta versão será registrada abaixo.
- Publicação 1.7.1 (versionCode 153): commit e326aec26ff84e694f516506d1192477655caa8d na `main`, com hash local e remoto idênticos. Release `v1.7.1` publicada com o asset único `dsh-android-1.7.1-release.apk` de 3390150 bytes, SHA-256 `833a7ab163ed35b388532be4f909457638ed3a9b57aea9879e90af4ad8726ab2`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 816 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52, a conferência no Xiaomi 14T e as demais pendências de aparelho continuam em aberto.

## Arrasto de plugin acompanhando o dedo (1.7.2)

- [x] Gesto nativo: `EdgeSwipeLayout` trocou `onPluginPageSwipe` por `onPluginPageDrag(progress)` e `onPluginPageDragEnd(commit)`. O plugin começa a acompanhar o dedo depois de 16 dp, recebe um progresso por movimento e termina ao soltar; o cancelamento por outro dedo, o módulo desligado e a página deixando de aceitar o gesto devolvem o painel. O fechamento dos painéis laterais continua com o disparo único de 36 dp.
- [x] Ligação: `PageScripts` ganhou `dragPluginPage(progress)` e `endPluginPageDrag(commit)`; `MainActivity` usa `canDrivePluginSwipe`, `dragPluginPageBySwipe` e `endPluginPageDragBySwipe` com as mesmas guardas de módulo, Configurações, painéis, sessão anterior e `swipeAvailable`.
- [x] Script: `panel_state.js` ganhou `__dshPluginDrag(progresso)` e `__dshPluginDragEnd(commit)`, que movem o painel real com `translate3d`. Ao soltar, ele anima até -100% em 54 a 110 ms conforme o progresso e chama `row.click()` 16 ms depois; `waitForPluginExit` limpa o estado quando a conversa aparece. `pluginDragBlocked` grava a guarda do `touchstart` e sobrevive ao `touchcancel` da interceptação. `__dshDismissPluginPage` saiu; o botão voltar mantém a View Transition de 180 ms.
- [x] Testes: 816 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; verificador da skill OK; varredura de privacidade com 0 achados.
- [x] Moto G52 (31/12/2026, build de depuração com o gesto novo, `versionCode=154` na validação final): arrasto lento de 1500 ms mostrou o painel em `translate3d(-91,9px, 0px)` no meio do movimento, com 64 atualizações de progresso aceitas. Arrasto padrão de 350 ms: primeiro movimento aos 29,4 ms, soltura aos 336,5 ms e conversa montada aos 424,5 ms. Arrasto rápido de 100 ms: primeiro movimento aos 8,1 ms, soltura aos 101,4 ms e conversa montada aos 187,5 ms. Na 1.7.1 o movimento só começava aos 127,2 ms e o arrasto padrão terminava aos 396,4 ms; agora o painel acompanha o dedo e a espera depois de soltar ficou em cerca de 88 ms no arrasto padrão.
- [x] Moto G52, guardas: arrasto curto de 30 px não moveu nem fechou; arrasto começado no campo de busca não foi aceito; arrasto vertical não fechou; com o menu aberto o arrasto não fechou, e o arrasto normal depois fechou; o APK final 1.7.2 fechou no arrasto rápido de 100 ms. Preferências restauradas com SHA-256 idêntico e túneis removidos.
- [ ] Xiaomi 14T, com o dedo: conferir o painel acompanhando o dedo, o fundo do tema aparecendo atrás durante o arrasto, a conclusão ao soltar, campo de busca, menu, vertical, arrasto curto, arrasto imediato após abrir o plugin e os três interruptores de arrasto.
- [ ] A instalação da release assinada 1.7.2 no Moto G52 não foi feita; o aparelho ficou com a build de depuração. A publicação desta versão será registrada abaixo.
- Publicação 1.7.2 (versionCode 154): commit 71ba6b4352efd19cd9ef283dcb748ed3c8b949a8 na `main`, com hash local e remoto idênticos. Release `v1.7.2` publicada com o asset único `dsh-android-1.7.2-release.apk` de 3391810 bytes, SHA-256 `0daaeef6aedb6a1ce05fcea187dbc7976904c7d05b790bf0d26dc5275af8afb6`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 816 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; varredura de privacidade com 0 achados. A instalação da release assinada no Moto G52, a conferência no Xiaomi 14T e as demais pendências de aparelho continuam em aberto.

## Cópia da conversa atrás do plugin (1.7.3)

- [x] Script: `panel_state.js` passou a guardar o nó da conversa removido pelo DSH ao abrir a página de plugin, quando há `[data-global-panel]` na tela. `sanitizeConversationSnapshot` apaga diálogos e menus internos e limpa os seletores estáveis pedidos por scripts (`data-conversation-session`, `data-composer-input`, `data-composer-seat`, `data-composer-card`, `data-composer-overlay`, `data-approval-key`, `data-approval-scroll`, `data-question-key`, `data-question-scroll`, `data-plan-review-key`, `data-chat-running`, `data-row-key`, `data-sidebar-chat`, `data-shortcut-modal`, `data-menu-popup` e `aria-modal`), marcando `aria-hidden` e `inert`. `data-conversation-scroll` fica para manter a altura, e `rememberConversationScroll` guarda a rolagem no evento `scroll`.
- [x] Arrasto: no primeiro `__dshPluginDrag`, `showConversationSnapshot` coloca a cópia em `[data-dsh-conversation-cache]` antes do `[data-global-panel]`, com fundo do tema e a coluna central em `position: relative`; o painel fica `relative`, `z-index: 1` e fundo opaco `var(--dsw-alias-bg-base)`, com os estilos restaurados por `restorePluginDragStyles`. A cópia sai ao concluir a saída, ao cancelar o arrasto, ao remontar a conversa ou no `pagehide`. Sem cópia guardada, o gesto volta a revelar só o fundo do tema.
- [x] Testes direcionados: `PluginSwipeGuardTest` cobre as funções do cache, a limpeza de seletores e o observador nomeado; suíte completa, lint e builds serão registrados na linha de publicação abaixo.
- [x] Moto G52 (31/12/2026, build de depuração com o cache): no meio de um arrasto lento de 1500 ms, o anfitrião da cópia estava presente com 432x870 px, 140 nós e zero seletores estáveis pedidos por scripts; o painel estava opaco em `rgb(21, 21, 23)` e deslocado -90,5 px. A captura mostrou a conversa na faixa revelada, sem tela preta. Depois de fechar: sem anfitrião de cópia, sem estilo no painel e com uma única `[data-conversation-session]` montada. Preferências restauradas com SHA-256 idêntico e túneis removidos.
- [ ] Xiaomi 14T, com o dedo: conferir a conversa aparecendo atrás do painel durante o arrasto, sem tela preta, inclusive com a conversa rolada; conferir também o botão voltar e o arrasto imediato após abrir o plugin.
- [ ] A instalação da release assinada 1.7.3 no Moto G52 não foi feita; o aparelho ficou com a build de depuração. A publicação desta versão será registrada abaixo.
- Publicação 1.7.3 (versionCode 155): commit 356027a87075890ecbd5b14f306a56de41a2d9c6 na `main`, com hash local e remoto idênticos. Release `v1.7.3` publicada com o asset único `dsh-android-1.7.3-release.apk` de 3393522 bytes, SHA-256 `be6632df7285152af2004c1c0859a15255b37969bdcfa95f52e35a853c681ffe`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local. Suíte: 817 testes JVM sem falhas em debug e release (130 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; verificador da skill OK; varredura de privacidade com 0 achados. O APK final 1.7.3 foi instalado no Moto G52 para validação rápida do arrasto, sem instalar a release assinada específica.

## Abrir o painel esquerdo na página de plugin (1.7.4)

- [x] Regra e gesto nativo: `EdgeSwipeRules.pluginOpeningSide` devolve o lado esquerdo somente com `PANEL_SWIPE` ligado, nenhum painel aberto, início na faixa esquerda e movimento para a direita de pelo menos 28 dp com a proporção horizontal de 1,5. `EdgeSwipeLayout` consulta essa regra no modo de fechamento de plugin depois que `closingTarget` devolve nulo, mantendo antes as guardas de conteúdo horizontal e movimento vertical; `closingTarget` e o fechamento para a esquerda não mudaram.
- [x] Abertura do painel: `PageScripts.openPanel` tenta `[data-sidebar-opener]` e, se nenhum for utilizável, `[data-sidebar-toggle]` visível e alcançável; para no primeiro clique e mantém o seletor do painel direito. Em tela larga é o botão da barra recolhida. `panel_state.js`, `MainActivity` e a ponte não mudaram.
- [x] Testes: 823 testes JVM sem falhas em debug e release (131 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release concluídas; `node --check` limpo; verificador da skill OK; varredura de privacidade com 0 achados. Novos: casos em `EdgeSwipeRulesTest`, guarda em `PluginSwipeGuardTest` e `PanelOpenGuardTest`.
- [x] Chromium no DSH real: em 393 px de largura, na página Configurações do plugin, `[data-sidebar-opener]` foi clicado e abriu a barra; em 850 px, com a barra recolhida, `[data-sidebar-toggle]` visível foi clicado e abriu, sem clicar no botão escondido.
- [x] Moto G52 (01/01/2027, build de depuração 1.7.4, `versionCode=156`, instalada por cima da 1.7.3): com servidor local por túnel e o painel real de Plug-ins em Flashcards > Configurações, o arrasto real da borda esquerda para a direita abriu o painel esquerdo sobre a página (`collapsed=false`, `sidebarDialog=true`, página de plugin ainda presente). Com o painel aberto, o arrasto para a esquerda fechou só o painel; arrasto vertical e arrasto curto da borda não abriram; arrasto para a esquerda no centro fechou a página e voltou à sessão; o mesmo arrasto iniciado perto da borda direita, fora da barra nativa, fechou a página sem abrir o painel direito. Em paisagem (870 px de largura), o arrasto da borda esquerda abriu a barra recolhida pelo botão visível. Com `panelSwipe=false` nas preferências, a borda esquerda não abriu o painel e o arrasto para a esquerda continuou fechando a página. Preferências restauradas com SHA-256 idêntico ao backup e túneis removidos.
- [ ] Xiaomi 14T, com o dedo: conferir o arrasto da borda esquerda para a direita na página de configurações de um plugin, o fechamento da página para a esquerda, o gesto vertical e o arrasto curto.
- [ ] A instalação da release assinada 1.7.4 no Moto G52 não foi feita; o aparelho ficou com a build de depuração.
- Publicação 1.7.4 (versionCode 156): commit fe730eee69ac4c7f9a6f71094ae8b14313fed6a3 na `main`, com hash local e remoto idênticos. Release `v1.7.4` publicada com o asset único `dsh-android-1.7.4-release.apk` de 3394386 bytes, SHA-256 `9c4543ccba074f2e203de2a42bb4a04905bd7650c5a31d5e73ba0d6136364afd`, mesmo certificado de release (SHA-256 `30af32429b08195124013a1d56c3e71d07ace6956a8dc1ede58df86c41bc4246`). Download público respondido com HTTP 200, tamanho e SHA-256 iguais ao local; a tag `v1.7.4` aponta para o mesmo commit da `main`. Suíte: 823 testes JVM sem falhas em debug e release (131 arquivos); `lintDebug` com 0 erros, 22 avisos e 1 dica; `lintRelease` com 0 erros, 21 avisos e 1 dica; builds debug e release assinado concluídas; `node --check` limpo; verificador da skill OK; varredura de privacidade com 0 achados. O APK final 1.7.4 foi instalado no Moto G52 para validação rápida do arrasto, sem instalar a release assinada específica; a conferência no Xiaomi 14T segue pendente.
