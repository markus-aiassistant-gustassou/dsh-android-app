# DSH para Android

App Android pequeno que abre a interface web do [DeepSeek Harness](https://github.com/deepseek-ai/dsh)
publicada pelo proxy do DSH, com o Basic Auth resolvido no aparelho. Não é um
cliente nativo do DSH: ele encapsula a mesma interface web que o navegador
mostraria, com atalhos e avisos que faltam no navegador.

## O que o app faz

- Abre o endereço configurado, inclusive por Tailscale, sem exibir o diálogo de
  usuário e senha a cada abertura.
- Guarda endereço, usuário e senha no armazenamento privado do aplicativo; a
  senha fica cifrada com AES/GCM em uma chave do AndroidKeyStore.
- Mostra a tela **Credenciais**, com endereço, usuário, senha e **Testar
  conexão**, e a tela **Configurar**, com os ajustes de exibição.
- As configurações são modulares: barra lateral, modo toque, puxar para
  atualizar, silêncio, tela ligada, avisos, bloqueio do app, compartilhamento e
  atalho de recarregar têm interruptor mestre. Cada opção dependente só fica
  ativa quando o módulo principal está ligado. O botão **Restaurar padrões**
  volta ao estado inicial sem apagar endereço, usuário, senha, sessão ou
  perfis salvos.
- Quatro funções opcionais ficam desligadas por padrão: **Voltar fecha painéis
  do DSH** (em Tela e gestos), **Reconectar sozinho** e **Recuperar o WebView
  sozinho** (em Conta e recuperação) e **Segundo plano só durante a tarefa**
  (em Avisos, dependente do aviso em segundo plano).
- A versão 0.25.0 acrescentou seis módulos. Ficam desligados por padrão:
  **Shell mobile** (em Aparência e toque), **Ditado por voz no campo de
  mensagem** (em Aparência e toque),
  **Downloads nativos do DSH** (em Integrações) e **Trocar de endereço
  sozinho** (em Conta e recuperação). **Compatibilidade com WebView antiga**
  (em Conta e recuperação) e **Enter cria nova linha no celular** (em
  Aparência e toque) vêm ligados por padrão e podem ser desligados.
- Com **Shell mobile** ligado, a página bloqueia zoom e repique, recolhe o
  compositor quando ele perde o foco, compacta a linha de ações, esconde as
  abas de conversa enquanto o teclado está aberto e deixa os menus de gatilho
  do compositor, como o de habilidades, com o texto completo e quebrando em
  várias linhas quando precisa. O cartão de pergunta do chat também usa a
  largura disponível, com as opções e descrições quebrando em várias linhas.
- A linha de botões abaixo do campo de mensagem fica em uma linha só, também
  com o modo Plano ligado. Em telas estreitas, o chip Plano vira só ícone e,
  em linhas muito estreitas, os botões da linha usam 36 px em vez de 44 px.
  Isso vale sempre e não tem opção em Configurar.
- O app fala inglês, português do Brasil, espanhol e chinês simplificado. O
  idioma vem do Android, inclusive do idioma por app nas configurações do
  sistema; o app não tem seletor próprio. Telas, opções, avisos, diagnóstico,
  notas de atualização e o rótulo injetado no compositor seguem o idioma
  escolhido, e os textos técnicos preservam os mesmos marcadores de formato.
- Com **Enter cria nova linha** ligado, o Enter do teclado abre uma linha em
  vez de enviar; o botão de enviar continua igual. Esse módulo não depende do
  Shell mobile e vem ligado por padrão.
- Com **Ditado por voz** ligado, aparece um botão de microfone no compositor.
  Ele abre o serviço de reconhecimento de voz do aparelho e insere o texto no
  campo de mensagem, sem enviar. Se o aparelho não tiver serviço de
  reconhecimento disponível, o app avisa.
- A biblioteca de prompts agora vive no plugin **Central de Skills** e funciona
  em qualquer acesso ao DSH, inclusive no navegador, com os mesmos prompts e as
  skills escolhidas. O menu antigo e sua opção em Configurar foram removidos.
  Na primeira abertura desta versão, os prompts criados no aparelho são
  enviados uma vez ao plugin central; os três prompts iniciais não são
  reexportados.
- Com **Downloads nativos do DSH** ligado (padrão desde a 0.41.0), arquivos
  baixados pela página usam o gerenciador do Android e vão para
  `Downloads/DSH`, inclusive os arquivos apresentados no chat com o botão
  Baixar do plugin `dsh-present-download`. Links `blob:` e `data:`
  também são salvos, com o nome do arquivo quando a página informa. Nomes com
  `?`, `#` ou `%` são mantidos literalmente, no máximo cinco blobs ficam
  abertos ao mesmo tempo e um arquivo acima de 100 MB avisa que é grande
  demais. Ao terminar, um download `blob:` ou `data:` gera uma notificação
  que abre o arquivo salvo. Um download blob que fica 5 minutos sem receber
  dados é fechado e apagado, em vez de continuar aceitando blocos.
- Com **Abrir links no navegador do app** ligado (padrão), as páginas do
  painel **Navegador** do DSH abrem dentro do próprio painel lateral direito
  do DSH, numa área nativa do app com barra de endereço, Voltar, Avançar,
  Recarregar e abertura no navegador do sistema. Isso vale também para sites
  que recusam aparecer dentro de uma moldura de página e mostravam erro de
  página indisponível no painel. O cabeçalho de abas continua sendo o do
  DSH, e trocar de aba esconde o navegador sem perder a página. Essa área
  só acompanha a posição do painel enquanto ele está visível; fechado, não
  fica varrendo a página do DSH a cada quadro. Ela nunca usa o usuário e a
  senha do servidor, recusa endereços dos servidores
  do DSH configurados e certificados inválidos, e bloqueia conexões WebSocket
  para esses servidores, inclusive as abertas por Workers e Shared Workers.
  Quando a lista de servidores muda, a página aberta é recarregada com a regra
  nova ou retirada se agora apontar para um servidor DSH; Recarregar, Voltar e
  Avançar conferem a mesma proteção. A área usa o mesmo armazenamento do
  WebView do app, então não é um perfil separado de navegação. Se o Android
  System WebView for antigo demais para aplicar o bloqueio no início do
  documento, o painel pede atualização em vez de abrir a página. Desligar a opção devolve o
  comportamento antigo do painel. Upload de arquivo fica de fora desta
  área, e download nela abre no navegador do sistema.
- Com **Trocar de endereço sozinho** ligado, o app guarda até cinco endereços
  alternativos com o mesmo usuário e a mesma senha. Se o endereço atual
  falhar, ele testa os outros e usa o primeiro que responder. Se todos
  falharem, o painel de erro avisa que nenhum endereço respondeu. Os
  alternativos só valem com o módulo ligado. O Basic Auth continua funcionando
  ao trocar de servidor, inclusive no failover.
- Em **Conta e recuperação**, **Perfis de acesso** guarda até cinco conexões
  nomeadas, cada uma com endereço, endereços alternativos, usuário e senha
  próprios. A conexão já configurada vira o primeiro perfil na atualização;
  os demais são adicionados pelo usuário. Tocar num perfil inativo aplica a
  conexão e recarrega a página; renomear não mexe na conexão. Trocar de perfil
  limpa cookies e histórico do servidor anterior, e a lista nunca mostra a
  senha. O botão **Trocar perfil de acesso** da barra lateral abre um painel
  inferior com alça de arrasto e título, no visual dos menus, com a cor de
  destaque, o nome e o endereço sem os
  dados de acesso de cada perfil, confirmação no perfil ativo e botões para
  cancelar, escolher um servidor do perfil ativo e abrir **Gerenciar
  perfis**. Cada linha usa um ícone conforme o nome do perfil (monitor,
  celular, casa ou maleta, com pessoa como padrão), e o ícone de servidores
  fica só no cabeçalho do painel inferior. Os outros perfis podem ser editados, renomeados ou excluídos, sendo
  que o único perfil salvo não pode ser excluído.
- Em **Conta e recuperação**, **Endereços alternativos** abre a lista para
  edição e **Diagnóstico da conexão** mostra versão do app, Android, WebView,
  endereços, estado da rede, avisos, permissões, estado do armazenamento da
  senha, estado da otimização de bateria e testa a conexão, sem exibir senha
  nem cookie.
- O diagnóstico também informa se há VPN/Tailscale ativa. A reconexão
  automática escuta a subida de uma rede nova ou da VPN e tenta de novo depois
  de 0,3 s, juntando rede padrão e VPN numa única tentativa e zerando a espera
  crescente; ao retomar o app com redes já ativas, não reconecta nem zera a
  espera. O painel de erro separa a falta de internet de uma internet ativa sem
  VPN/Tailscale e, para cada tipo de falha, mostra o que conferir primeiro,
  testa a conexão quando ajuda e oferece só os botões daquele caso (Abrir
  Tailscale, Credenciais, Recuperação e Diagnóstico), nunca a página padrão
  de erro do WebView. Durante qualquer carga ou nova tentativa, uma tela
  nativa de conexão cobre o WebView, que só aparece depois de carregar sem
  erro; se a carga passar de 30 segundos sem terminar, a tela de ajuda abre.
- Os avisos de pergunta, plano e fim de resposta têm resposta rápida nas
  notificações, além dos botões de autorização. O compartilhamento aceita
  texto, links, imagens, PDFs, documentos comuns e vários arquivos, enviados
  ao compositor em blocos, com cópia temporária segura e limpeza automática.
  O menu de compartilhamento só oferece o app para os tipos aceitos; vídeos e
  áudios ficam de fora.
- **Configurar > Barra lateral** pode mostrar um botão de troca rápida de
  perfil de acesso, ligado por padrão, que lista os perfis salvos e marca o
  ativo. Na mesma janela há atalhos para **Gerenciar perfis** e **Servidores**
  (os endereços alternativos do perfil ativo, quando houver mais de um
  configurado). No failover, um aviso informa o host escolhido. O toque longo
  em link ou imagem abre um menu nativo para copiar, abrir no navegador ou
  baixar a imagem, inclusive quando ela está incorporada com endereço `blob:`
  ou `data:`. Quando a imagem é um link, copiar e abrir usam o endereço do
  link, e baixar usa a imagem. O módulo **Vibração leve
  em gestos e respostas** vem ligado por padrão.
- O app publica um bloco nas Configurações Rápidas do Android com o estado da
  sessão/monitoramento e atalhos opcionais no ícone para **Ditar para o DSH**
  e **Nova conversa**.
- Os scripts injetados no WebView economizam trabalho durante respostas em
  streaming: o mudo reage a eventos de reprodução em vez de manter um
  observador no documento, observadores ficam desligados quando o recurso
  está inativo, a atualização dos painéis é agrupada por frame e os toques só
  verificam conteúdo horizontal quando há um painel do DSH aberto.
- Com a prévia do plano do DSH ocupando a tela no celular, a seleção de texto
  fica restrita ao plano, para o **Selecionar tudo** nativo copiar só o plano.
  Fechar a prévia ou trocar de aba devolve a seleção normal à conversa.
- Em **Conta e recuperação**, os botões **Exportar perfis** e **Importar
  perfis** levam os perfis salvos para um arquivo versionado e trazem de
  volta. A exportação pede uma senha escolhida por você e grava tudo
  (configurações, opções de Segurança e perfis de acesso) cifrado com ela;
  a importação pede a mesma senha. Se a senha for perdida, o arquivo não
  poderá ser aberto. Arquivos exportados pela 0.56.0 e pela 1.0.0 continuam
  importando sem senha, mas só trazem as configurações antigas, sem
  Segurança nem perfis de acesso, e os campos novos escritos à mão nesses
  arquivos são ignorados. A importação valida nomes, configurações
  repetidas, perfis iguais ao **Padrão** e o limite de 20 perfis, renomeia
  conflitos de nome com segurança e mostra quantos entraram e quantos foram
  ignorados. A leitura e a gravação do arquivo acontecem fora da thread da
  interface.
- Os botões da barra lateral ignoram o segundo toque rápido no mesmo botão:
  a engrenagem abre uma única tela Configurar, e silenciar, tela cheia,
  recarregar, trocar perfil, painéis, esconder ou mostrar a barra e a bolinha
  flutuante não repetem nem desfazem o toque. Esconder e mostrar a barra
  dividem a mesma guarda, porque os dois botões ocupam o mesmo ponto da tela.
- A barra lateral protege os gestos do sistema nas bordas dentro do limite de
  200 dp. A alça de restaurar usa ícone de cor contrastante com o tema e, por
  padrão, fundo transparente; a opção **Seta da barra oculta com fundo
  transparente**, em **Configurar > Barra lateral**, pode ser desligada para
  devolver o fundo semitransparente.
- Com o celular deitado, a barra fixa vai para a borda superior, esteja ela
  escolhida à esquerda ou à direita. A opção **Barra no topo na horizontal**,
  em **Configurar > Barra lateral**, vem ligada por padrão e pode ser
  desligada para a barra continuar na lateral também deitado; o menu
  flutuante não muda.
- No modo toque, os botões do cabeçalho ficam maiores e continuam alinhados
  com o título do chat. No navegador embutido, o X de fechar a aba mantém o
  tamanho original para não sair do lugar. O tamanho do texto do DSH em
  Configurar vale na conversa inteira, na hora e ao reabrir o app. Desligar
  o modo toque devolve todos os botões ao tamanho padrão do DSH, inclusive
  em telas estreitas.
- Arrastar a partir da borda esquerda para a direita abre o painel esquerdo do
  DSH; da direita para a esquerda abre o direito. A faixa de início tem 48 dp
  de cada lado, então não é preciso começar exatamente no limite da tela. Com
  um painel aberto, arrastar o painel de volta para a borda do lado fecha. A
  seta e a alça da barra nativa continuam tendo prioridade. Se o toque começar
  em uma tabela ou em qualquer conteúdo que passe da largura da tela, o arrasto
  rola esse conteúdo em vez de fechar o painel. O gesto pode ser desligado no
  cartão **Tela e gestos**.
- Com uma página de plugin aberta e nenhum painel lateral na frente, arrastar
  a página para a esquerda fecha e volta à sessão anterior. Durante o gesto,
  atrás do painel aparece uma cópia da conversa que estava aberta, então não
  há tela preta enquanto ele se move. Depois de 16 dp de deslocamento, a
  página acompanha o dedo; ao soltar, ela termina de sair e a conversa
  aparece. O gesto não começa com diálogo, menu, campo de texto,
  seleção de texto ou conteúdo com rolagem horizontal por baixo do dedo, nem
  sem uma sessão anterior, e fica disponível assim que a página de plugin
  aparece. Ele tem um interruptor próprio, **Arrasto para fechar página de
  plugin**, em **Configurar > Tela e gestos**, ligado por padrão e
  independente do arrasto dos painéis. Com a página de plugin na frente,
  arrastar da borda esquerda para a direita abre o painel esquerdo do DSH,
  também em tela larga pelo botão visível da barra recolhida.
- Nas telas **Configurar** e nas páginas de seção, arrastar a página para a
  direita também fecha e volta à tela anterior. A página acompanha o dedo
  sobre um fundo escurecido. Soltar depois de cerca de um quarto da largura ou
  com um deslize rápido fecha; soltar antes devolve a página ao lugar. Campos
  de texto, interruptores, controles deslizantes e áreas que rolam na
  horizontal continuam com o gesto próprio. O botão voltar e o voltar do
  sistema não mudam. O arrasto pode ser desligado no interruptor **Arrasto
  para fechar Configurar**, em **Configurar > Tela e gestos**, ligado por
  padrão.
- Em **Configurar > Tela e gestos**, o módulo opcional **Tela cheia** oculta a
  barra de notificações e a barra de navegação enquanto o DSH está aberto. A
  janela usa edge-to-edge com insets modernos: o conteúdo se estende até
  todas as bordas da tela, inclusive atrás do furo da câmera, sem faixa
  preta no lugar da barra de status nem nas laterais em paisagem; só um
  recorte inferior continua virando padding. Deslizar da borda superior
  mostra as barras por alguns instantes sem redimensionar nem deslocar o
  WebView. Com o teclado aberto, o Android mantém a barra de navegação visível
  e a página sobe acima do teclado. Em
  **Configurar > Barra lateral**, a opção **Mostrar botão de tela cheia na
  barra** adiciona um ícone ao lado dos de silenciar e recarregar; ele alterna a
  tela cheia e pode ser arrastado para outro slot.
- Em **Configurar > Tela e gestos**, a opção **Tabelas em tela cheia** (ligada
  por padrão) coloca um botão no canto superior direito de cada tabela em
  resposta do modelo. O botão tem fundo transparente e fica dentro da área
  do chat, logo abaixo do cabeçalho e das abas, sem cobrir a barra superior
  ao rolar; quando a tabela sai da área visível, o botão some. Tocar no botão
  abre a tabela ocupando a tela inteira, vira o celular para a horizontal e
  esconde as barras do sistema e a barra lateral nativa; fechar pelo X ou
  pelo Voltar devolve a orientação e a interface de antes. Tabelas em
  mensagens do usuário não recebem o botão.
- Em **Configurar > Barra lateral**, a opção **Mostrar botões de painéis do
  DSH na barra** (desligada por padrão) adiciona dois ícones que abrem e
  fecham o painel esquerdo e o painel direito do DSH com um toque, mesmo com
  o arrasto das bordas desligado. Os ícones podem ser arrastados para outro
  slot, como os demais botões da barra.
- O painel lateral esquerdo usa uma rolagem única para a lista inteira de
  workspaces e conversas; com muitos itens, o app remove o limite de altura
  que escondia os últimos workspaces.
- No celular, o popup de confirmação para excluir uma sessão aparece na frente
  da barra lateral esquerda quando ela está aberta.
- Para não abrir uma lista enorme de checkboxes, a tela começa com o perfil
  **Padrão** e os perfis salvos pelo usuário. Um perfil salvo guarda todas
  as configurações: tema, barra, texto, avisos, comportamento, as opções de
  Segurança e os perfis de acesso com endereço, usuário e senha. Cada seção abre na própria página: a tela inicial mostra
  sete linhas com um resumo do estado atual e, quando a seção tem um
  interruptor principal, ele fica na linha. Ao tocar numa seção, a página dela
  abre com as opções daquela seção; o botão voltar e o voltar do sistema
  retornam à lista no mesmo lugar.
- A lupa no canto superior direito da lista inicial abre o campo
  **Buscar nas configurações**, que filtra
  as opções por título, resumo, nome do cartão e valores dos seletores (como
  os nomes dos temas), ignorando maiúsculas e acentos. Durante a busca os
  perfis somem e só as seções com correspondência aparecem; tocar numa seção
  abre a página dela já rolada até a linha correspondente, e buscar pelo nome
  da seção abre o topo da página. Os botões **Verificar atualização**,
  **Notas de atualização** e **Restaurar padrões**, no fim da lista inicial,
  aparecem quando a busca casa com o nome deles e funcionam direto dali.
  Limpar a busca devolve os perfis e todas as seções. Buscar, sozinho, não
  muda nenhuma configuração.
- Se a barra lateral for desligada, um botão discreto de engrenagem no canto
  superior direito continua abrindo **Configurar**, para religar a barra sem
  perder o acesso às configurações.
- Na lista inicial de **Configurar**, depois das sete seções, o botão
  **Verificar atualização** consulta
  a release mais nova no GitHub, baixa o APK com progresso, valida o arquivo e
  abre o instalador do Android. A verificação escolhe o APK compatível com a
  build instalada (debug ou release) e exige o SHA-256 completo quando a API
  informa o digest. O Android sempre pede a confirmação final e a permissão de
  instalar apps desconhecidos.
- Quando houver atualização disponível, uma bolinha azul aparece no canto
  superior direito da engrenagem, na barra lateral ou no botão de configurações
  com a barra desligada, e uma caixa azul no topo de **Configurar** oferece os
  botões **Atualizar** e fechar. O app também mostra uma notificação do Android
  com a versão nova; tocar nela abre **Configurar**. Escolher **Recuperação**
  ou **Credenciais** ali chega à tela principal mesmo com o app fechado. A
  notificação aparece uma vez para cada versão e, fechada, não volta até sair
  outra versão. Fechar o banner esconde só a caixa para aquela versão.
  Em **Conta e recuperação**, **Notificações de atualização** controla a
  verificação automática, a bolinha e o banner; **Banner de atualização nas
  configurações** desliga apenas a caixa; **Avisar no Android quando houver
  atualização** desliga apenas a notificação do Android. A verificação
  automática acontece ao abrir o app e a cada 12 horas enquanto ele está em
  execução, respeitando o intervalo: voltar ao app antes de 12 horas não dispara
  nova consulta. Falha de rede não ocupa o intervalo nem gera aviso; dentro da
  mesma sessão, uma nova tentativa automática espera 15 minutos, inclusive no
  agendador periódico, e a bolinha azul atualiza quando a checagem silenciosa
  encontra uma versão nova.
- Avisa quando o Tailscale está desligado e oferece um botão para abrir o app do
  Tailscale.
- A engrenagem da barra abre **Configurar**, que reúne tema, posição, altura
   e animação da barra, tela ligada, silêncio, visibilidade dos botões,
   credenciais, recuperação, a opção de puxar para atualizar e os avisos. No
   fim da lista inicial aparecem as linhas **Verificar atualização**,
   **Notas de atualização**, com o histórico de versões, e **Restaurar
   padrões**, agrupadas em **Sobre e manutenção** e seguidas da versão do app.
   Não há botão de salvar: as opções são aplicadas na hora.
- A tela **Configurar** usa os componentes Material 3 oficiais com a nova
  paleta inspirada no Securo: fundo suave, títulos de grupo, ícones em
  quadrados arredondados, linhas limpas e cartões só no perfil, no banner e nos
  avisos. Diálogos e campos seguem o tema claro e escuro. A seção **Aparência
  e toque** reúne Tema, **Cor de destaque**, Modo toque, Tamanho do texto do
  DSH, Vibração leve, Shell mobile, Enter cria nova linha e Ditado por voz. A
  cor de destaque tem seis opções (Índigo, Esmeralda, Âmbar, Rosa, Azul e
  Dinâmica (sistema)), vale para Configurar, seus diálogos, as telas Material
  3, os painéis inferiores e os destaques da tela principal e da barra lateral,
  entra nos perfis e volta ao Índigo em **Restaurar padrões**. A opção Dinâmica
  segue o papel de parede do sistema quando o aparelho oferece cores
  dinâmicas; sem suporte, fica o Índigo. Os interruptores são MaterialSwitch
  e as escolhas abrem um diálogo de opção única em uma linha clicável, sem
  lista suspensa. O conteúdo do DSH e as notificações não mudam.
- Puxar o topo da tela para baixo recarrega a página, como nos navegadores,
  mas só na faixa superior (a área das abas). No resto da tela, o chat rola
  normalmente. A opção **Puxar o topo da tela para baixo recarrega o DSH**
  liga ou desliga o gesto em Configurar.
- Avisa no celular quando o DSH pede autorização, faz uma pergunta, pede
  revisão de plano ou termina uma resposta. No aviso de fim de resposta, o
  título traz o nome do chat que terminou. Os avisos são locais e funcionam
  com o app aberto ou em segundo plano. Com o app fechado de vez, eles não
  chegam; para isso seria preciso um envio de notificação pelo servidor.
  Se o Android encerrar a tela principal com o app atrás, o serviço mantém um
  ouvinte oculto do DSH e o fecha quando você volta.
  Avisos gerados por esse ouvinte não mostram botões de aprovar, recusar ou
  responder; eles informam e abrem o app. O fim do turno também encerra o
  serviço e libera os bloqueios de tela quando eles não são mais necessários.
  Se o Android encerrar o monitoramento em segundo plano, um aviso próprio,
  com som e ícone na barra de status, informa isso. Esse aviso usa um canal
  separado da notificação fixa do serviço, que continua discreta.
  A tela **Configurar** reúne os controles de aviso, inclusive a opção de
  continuar avisando em segundo plano e a de manter a conexão com a tela
  desligada, que gasta mais bateria. As travas de tela desligada só ficam
  ativas enquanto há turno ou cartão pendente, com renovação de uma hora.
- As respostas rápidas nas notificações só são aplicadas com o app vivo e o
  WebView disponível. Se a ação falhar, o aviso não é apagado e o app mostra
  que não foi possível responder, em vez de perder uma resposta digitada.
- Com **Segundo plano só durante a tarefa** ligado, o serviço de avisos em
  primeiro plano só fica ativo enquanto o DSH está trabalhando ou esperando uma
  aprovação, pergunta ou plano, e para quando o turno termina sem pendência.
- Com **Reconectar sozinho** ligado, o app tenta recarregar a página quando a
  conexão falha e quando a rede volta, com espera crescente entre tentativas;
  não tenta em segundo plano. Se o teste de conexão automático responder bem
  mas a página continuar falhando, o app recarrega uma vez e depois mostra o
  diagnóstico sem repetir a recarga sozinho. Com **Recuperar o WebView
  sozinho** ligado, a interface é recriada quando o WebView trava, até 3
  vezes em 60 segundos.
- Com **Voltar fecha painéis do DSH** ligado, o botão voltar fecha o painel
  lateral aberto antes de qualquer outra ação. Quando há um chat aberto na
  barra lateral direita, o voltar fecha primeiro o painel esquerdo, se estiver
  aberto, e depois o painel direito, sempre mostrando o chat principal e sem
  sair do app, mesmo com a opção desligada. O botão voltar nunca restaura a barra
  nativa oculta. Dentro de um subagente, o voltar retorna à conversa mãe. Numa
  página de plugin, no diálogo de Configurações do DSH ou num painel lateral de
  plugin, o voltar fecha essa superfície e retorna à sessão que você estava
  usando antes; sem sessão anterior, mostra o aviso de sair e o segundo toque
  em até 2 segundos fecha o app. A saída da página de plugin é animada em
  180 ms: o painel do plugin desliza inteiro para a esquerda e sai da tela,
  com o fundo acompanhando o texto, como a gaveta esquerda do DSH, revelando
  o chat por baixo. O arrasto para a esquerda acompanha o dedo e, ao soltar,
  conclui essa saída. Só
  depois disso ele navega no histórico do WebView e, sem histórico,
  mostra na parte de baixo o aviso **Aperte Voltar mais uma vez para sair**; o
  segundo toque em até 2 segundos fecha o app. O interruptor **Voltar duas
  vezes para sair**, em **Tela e gestos**, vem ligado por padrão e, desligado,
  faz o voltar fechar o app na hora. A seta, a alça e os gestos continuam
  controlando a barra.
- As notificações de autorização têm os botões **Permitir** e **Rejeitar**.
  A resposta é feita no cartão aberto do DSH, sem trazer o app para a frente
  quando ele ainda está vivo em segundo plano.
- Em **Configurar**, a opção **Esconder o texto dos avisos na tela bloqueada**
  troca o conteúdo sensível por um aviso curto enquanto o aparelho está
  bloqueado.
- Recebe texto, links, imagens, PDFs, documentos comuns e vários arquivos
  compartilhados por outros apps. Texto e legenda vão para o campo de
  mensagem sem enviar sozinho; arquivos entram no compositor em blocos, usando
  o campo de arquivo do DSH ou o seletor automático como reserva. Se o texto
  não puder ser inserido, o app copia e avisa para colar. O compartilhamento
  inclui as permissões de leitura dos arquivos encaminhados e pode ser
  desligado em Integrações; o DSH some da lista de destinos do Android.
- Em **Segurança**, a opção **Pedir desbloqueio ao abrir o app** usa biometria
  ou a senha do aparelho na abertura e depois do tempo escolhido: 1 minuto,
  imediatamente ao sair, 5 minutos ou somente ao abrir. Uma opção separada e
  desligada por padrão nessa mesma seção impede captura de tela e esconde o
  conteúdo do cartão de apps recentes nas telas principal, de conexão e de
  diagnóstico enquanto o bloqueio está ligado.
- No toque longo no ícone do app aparecem os atalhos opcionais **Recarregar**,
  **Ditar para o DSH** e **Nova conversa**, além de **Configurar**, que fica
  sempre disponível para servir de porta de entrada às configurações.
- Segue o tema do sistema, com a barra branca no claro e preta no
  escuro, e permite forçar claro ou escuro no **Tema** em Configurar. Ao
  trocar o tema, a tela principal é recriada e reabre o mesmo endereço do
  servidor ativo, inclusive o alternativo escolhido pelo failover.
- As barras de status e de navegação seguem o tema do app: brancas no claro e
  pretas no escuro, com ícones escuros ou claros conforme o fundo. A cor é
  reaplicada ao abrir e ao voltar do segundo plano para evitar que o Xiaomi
  restaure a barra branca. No Android 15 ou mais novo, o edge-to-edge mantém
  essas cores com um fundo próprio, inclusive em tela cheia e nas telas
  secundárias, sem alterar o fundo delas.
- A barra pode ficar na esquerda ou na direita, e o padrão é a direita. Ela
  vira um painel flutuante sobre o DSH, com o comprimento escolhido em
  Configurar (2, 4, 6 ou 8 atalhos), centralizado e com cantos internos
  arredondados. Os botões ficam divididos acima e abaixo da seta, e a alça de
  abrir, quando a barra está oculta, tem fundo transparente por padrão e ícone
  na cor contrastante com o tema. A alça tem 64 dp de desenho, 48 dp de largura
  e 112 dp de altura de toque, junto à borda da tela, então o arrasto para abrir
  a barra pega mesmo começando um pouco acima ou abaixo da seta ou bem na borda.
  Desligue **Seta da barra oculta com fundo
  transparente** em **Configurar > Barra lateral** para usar o fundo
  semitransparente. O deslize lateral da barra, dos botões e das setas fica
  desligado por padrão: a barra só abre e fecha com toque. Ligue **Arrastar a
  barra para abrir e fechar** em **Configurar > Barra lateral** para arrastar a
  seta da barra oculta e mostrar a barra, e deslizar a barra, os botões ou a
  seta para o lado para escondê-la. Com essa opção ligada, a área de toque da
  seta cobre a faixa da borda na altura dela, então puxar a seta abre a barra
  lateral nativa e não o painel do DSH; a seta que esconde a barra aceita
  arrasto horizontal para os dois lados. Com a opção desligada, a barra só abre
  e fecha com toque. Segure e arraste um ícone
  para mudar a ordem; a ordem fica salva. O arrasto troca o ícone de posição
  com o slot de destino, então dá para deixar um espaço vazio entre os botões.
  Com 2 atalhos, a barra mostra exatamente duas posições; os botões que não
  cabem ficam ocultos e a engrenagem continua sempre visível. Arrastar um
  ícone visível preserva a posição dos botões ocultos, e um toque longo
  cancelado não deixa o arrasto preso.
- Opcional e desligado por padrão, **Menu flutuante da barra** em
  **Configurar > Barra lateral** transforma a barra no comportamento do menu
  flutuante de apps de acesso remoto: ela vira uma bolinha arrastável
  encaixada na borda mais próxima, o toque expande os mesmos botões na mesma
  ordem e, sem tocar na barra por 3 segundos, ela volta sozinha para a
  bolinha. A posição fica salva e se ajusta quando o teclado abre. Desligar a
  opção devolve a barra ao encaixe fixo na borda, como hoje. A alça central
  da forma expandida fica sobre a barra e o toque nela recolhe para a bolinha.
- A barra lateral flutua sobre o DSH, sem diminuir a largura do navegador. Em
  **Configurar**, a seção **Aparência e toque** liga ou desliga os botões
  maiores e escolhe o tamanho do texto do DSH: Normal, Grande ou Muito grande.
  A barra também se ajusta quando o teclado do celular abre.
- A página começa silenciada. O botão de silenciar alterna o som, inclusive de
  elementos de áudio e WebAudio já conectados, sem precisar recarregar a
  página, e pode ser escondido nas configurações; o controle de silenciar fica
  sempre na tela **Configurar**. O botão de tela cheia, quando ligado em
  **Configurar**, aparece na barra do mesmo jeito e alterna as barras do
  sistema.
- Toque na seta para esconder a barra com animação. Com **Arrastar a barra para
  abrir e fechar** ligado, arrastar a barra para fora ou a seta para os dois
  lados também a esconde, e arrastar a alça mostra a barra. Toque na alça
  para mostrar de novo. O botão voltar não reabre a barra.
- Permite escolher a velocidade da animação da barra na tela **Configurar**:
  Rápida, Normal ou Lenta.
- Abre links de outros domínios no navegador, aceita anexos pelo seletor do
  sistema e mantém o botão voltar navegando dentro do DSH.

## Requisitos

- Android 13 (API 33) ou superior.
- O proxy do DSH acessível pelo aparelho (por exemplo, pelo IP do Tailscale).
- Tailscale instalado e conectado no aparelho, quando o endereço for o IP do
  Tailscale.

Na primeira vez, o app do Tailscale pede login na sua conta e a autorização de
VPN do Android. Depois disso, basta conectar a VPN e abrir o app do DSH.

## Configuração

Na primeira abertura, a tela **Credenciais** pede:

1. **Endereço**: o host do proxy. Pode ser `100.x.y.z:3080`, `http://100.x.y.z:3080`
   ou qualquer outro host que aponte para o proxy. O `http://` é adicionado
   automaticamente quando você não digita o esquema.
2. **Usuário** e **Senha**: credenciais do Basic Auth do proxy. Se o proxy
   estiver sem autenticação, deixe os dois em branco.

Toque em **Testar conexão** para conferir antes de salvar. A tela
**Credenciais** edita o perfil de acesso ativo; para guardar outras conexões e
alternar entre elas, use **Configurar > Conta e recuperação > Perfis de
acesso**. A tela **Configurar**
mostra os perfis salvos e sete seções, cada uma na
própria página:
**Aparência e toque**, **Barra lateral**, **Avisos**, **Tela e gestos**,
**Segurança**, **Integrações** e **Conta e recuperação**. Cada seção tem um
resumo do estado atual na linha da lista e a página correspondente abre ao
tocar. Dentro das páginas, os títulos curtos agrupam opções relacionadas. Os
módulos vêm da lista central `ModuleRegistry`; as opções dependentes ficam
desabilitadas com uma explicação.

O botão **Salvar configurações atuais como perfil** pede um nome e guarda as
configurações de uso, inclusive as opções de Segurança e os perfis de acesso
(com endereço, usuário e senha de cada um e qual está ativo). O botão
**Opções** de cada perfil permite renomear, atualizar com as configurações
atuais ou excluir. Tocar num perfil salvo aplica o conjunto na hora: se ele
substituir perfis de acesso já existentes, o app confirma antes; se ele
desligar o bloqueio do app (ou a confirmação para desligar proteção),
com a guarda ligada o app pede sua biometria ou a senha do aparelho e
cancelar não muda nada. Quando a conexão ativa muda, a tela principal
recarrega como na troca de perfil de acesso. Quando as configurações atuais batem com os
padrões de fábrica, a tela mostra **Perfil atual: Padrão** mesmo sem linha
para ele na lista, e voltar aos padrões é pelo botão **Restaurar padrões**
da página inicial. Se as configurações atuais não corresponderem a nenhum
perfil salvo, a tela mostra **Perfil atual: Personalizado**.
Os perfis ficam num arquivo de preferências separado e continuam guardados
depois de **Restaurar padrões**. As opções são aplicadas na hora: o tema
escolhido muda a própria tela Configurar imediatamente e o DSH recebe as
demais alterações por trás, sem recarregar a página. Ao mudar o tema, a tela
principal é recriada e volta no endereço ativo, sem acionar o bloqueio imediato
do app nem interromper o serviço de avisos em segundo plano, e a versão do app
aparece no fim da tela.
O cartão **Tela e gestos** tem o interruptor **Arrasto das bordas para abrir
painéis do DSH**, ligado por padrão, e o **Voltar duas vezes para sair**,
também ligado por padrão.

Em **Conta e recuperação**, o botão **Endereços alternativos** aceita um
endereço por linha, normaliza e valida cada linha e guarda no máximo cinco
endereços, sem repetir o primário. Eles continuam guardados depois de
**Restaurar padrões**, assim como o endereço primário e as credenciais. O
diagnóstico da conexão fica na mesma tela e não inclui senha nem cookie no
relatório copiado.

O teste consulta `/__dsh-status` quando o servidor oferece esse diagnóstico. Se
receber 404, ele testa a mesma página que o WebView abre, com os cookies e a
identificação de navegador do WebView, e mostra conectado quando ela abre
normalmente, sem exigir que o servidor seja o proxy deste app. Quando usuário e
senha estão em branco, o teste não envia o cabeçalho `Authorization`; a leitura
da resposta tem teto de 64 KiB.

## Como compilar

Pré-requisitos: JDK 17, Android SDK com `platforms;android-36` e
`build-tools;36.0.0`, e Gradle 8.11.1 (o wrapper cuida disso).

```bash
echo "sdk.dir=/caminho/do/Android/Sdk" > local.properties
./gradlew :app:assembleDebug
```

O APK sai em `app/build/outputs/apk/debug/app-debug.apk`. O build de debug é
assinado pela chave de debug do ambiente.

Para gerar o build de release com R8 e remoção de recursos, configure a
assinatura fora do repositório em um `keystore.properties` na raiz (com
`storeFile`, `storePassword`, `keyAlias` e `keyPassword`) ou nas variáveis
`DSH_KEYSTORE_FILE`, `DSH_KEYSTORE_PASSWORD`, `DSH_KEY_ALIAS` e
`DSH_KEY_PASSWORD`. O arquivo `keystore.properties` e os keystores ficam no
`.gitignore`; sem essa configuração o Gradle ainda gera o APK de release sem
assinatura para conferir o R8 localmente.

```bash
./gradlew :app:assembleRelease
```

A partir da 1.0.0 o APK publicado na release é o build de release assinado,
com o nome `dsh-android-1.0.0-release.apk`. Quem vem de builds `-debug.apk`
anteriores precisa exportar os perfis antes de desinstalar a versão debug,
porque a assinatura é diferente; depois instala o APK de release e importa os
perfis. Da 1.0.0 em diante, as próximas versões usam a mesma chave de release
e atualizam por cima normalmente.

Para conferir os avisos do lint e rodar os testes em debug e release:

```bash
./gradlew :app:lintDebug
./gradlew :app:testDebugUnitTest :app:testReleaseUnitTest
```

O roteiro manual de testes fica em [docs/CHECKLIST.md](docs/CHECKLIST.md).

## Como instalar

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Segurança e limitações

- O app fala HTTP puro com o proxy. Quem protege o caminho é o Tailscale
  (WireGuard). Se o endereço for usado fora de uma rede confiável, os dados
  trafegam sem TLS. A tela de conexão avisa quando o endereço HTTP está fora
  de uma rede privada ou do Tailscale, sem impedir o salvamento. O
  `network_security_config.xml` libera tráfego claro para os endereços
  configuráveis (privados ou Tailscale), mas certificados SSL/TLS inválidos
  continuam recusados com um erro próprio de certificado.
- O endereço, o usuário e a senha ficam em um arquivo próprio, separado das
  opções de interface e excluído do backup. A senha fica no sandbox do
  aplicativo, cifrada com AES/GCM em uma chave do AndroidKeyStore, e o valor
  antigo em texto é migrado automaticamente na primeira leitura. Se o keystore do aparelho estiver indisponível, o app
  continua funcionando sem travar e mostra um aviso visível ao salvar a senha.
  O backup do app está desligado
  (`allowBackup="false"`), e as regras de `dataExtractionRules` e
  `backupRules` também excluem as preferências e a pasta `app_webview`, para
  não copiar a senha, os cookies nem o armazenamento do WebView para fora do
  aparelho.
- O WebView não acessa arquivos locais. As credenciais só são entregues para o
  endereço primário e, com **Trocar de endereço sozinho** ligado, para os
  endereços alternativos configurados; sempre no mesmo host, porta e esquema.
  Um endereço alternativo guardado não recebe credenciais enquanto o módulo
  estiver desligado. A ponte JavaScript só aceita mensagens do quadro
  principal e de origens dos servidores configurados; os downloads em blocos
  aguardam confirmação antes do próximo bloco. A ponte é registrada uma única
  vez ao abrir o app; quando a lista de endereços configurados muda, a página é
  recarregada para o documento não ficar ligado à ponte antiga.
- O bloqueio do app protege a abertura, o WebView e também Configurar,
  Credenciais e Diagnóstico, inclusive quando essas telas são abertas por
  notificação. Enquanto o desbloqueio está pendente, o conteúdo sensível fica
  coberto e as credenciais só são preenchidas depois da autenticação. No
  primeiro uso, sem endereço configurado, Credenciais abre sem pedir
  desbloqueio. O pedido de desbloqueio prefere a biometria forte quando o
  aparelho a tem, cai para a mais fraca quando não tem, e reúne a senha do
  aparelho; se
  ele falhar sem cancelamento do usuário, o botão **Desbloquear** reabre o
  pedido. Os botões **Permitir** e **Rejeitar** da notificação continuam
  funcionando sem desbloquear o aparelho.
- Ao voltar de uma tela secundária dentro do tempo configurado, o app encerra
  a contagem de segundo plano, então abrir outra tela interna depois não
  provoca bloqueio inesperado.
- Links externos só são entregues ao Android com esquemas http, https, mailto
  ou tel. Navegações de iframes externos ficam dentro do WebView e não abrem o
  navegador por conta própria.
- As ações da notificação dependem dos atributos internos do cartão de
  autorização do DSH. Se o cartão não estiver disponível, o app avisa para
  abrir o DSH e responder manualmente.
- O compartilhamento aceita texto, links, imagens, PDFs, documentos comuns e
  vários arquivos. Os arquivos são copiados para um diretório temporário do
  cache do app, com limite de 50 MB por arquivo e 100 MB no total, e esse
  diretório é limpo ao terminar, ao iniciar outro compartilhamento ou ao
  fechar a tela.
- A exportação de perfis grava todas as configurações, inclusive opções de
  Segurança e perfis de acesso com endereço e usuário, dentro de um arquivo
  cifrado com a senha escolhida ao exportar (PBKDF2 com HMAC-SHA256 e
  AES-GCM); a senha do arquivo não fica guardada no aparelho. As senhas dos
  perfis de acesso só vão nesse arquivo quando a opção Incluir senhas dos
  perfis de acesso ao exportar está ligada; o padrão é desligado, e a senha
  é digitada de novo depois de importar. Arquivos antigos da 0.56.0/1.0.0,
  sem senha e sem credenciais, continuam importando sem pedir senha. Os
  arquivos protegidos novos só abrem na 1.1.0 ou em versões seguintes.
- Os downloads HTTP usam o gerenciador do Android e ficam em `Downloads/DSH`.
  Arquivos apresentados no chat baixam pela rota autenticada do plugin
  `dsh-present-download`, com o nome vindo do `Content-Disposition`.
  Arquivos `blob:` e `data:` passam pela ponte da página, têm limite de
  100 MB e vão para a mesma pasta, inclusive quando a imagem é baixada pelo
  menu de contexto, com a extensão derivada do tipo real do arquivo. MIME
  ausente ou curinga não inventa a extensão `.bin`; downloads sem resposta da
  ponte expiram e mostram aviso. Arquivos temporários órfãos de downloads
  interrompidos são limpos ao abrir o app. O arquivo salvo de um download
  `blob:` ou `data:` gera uma notificação que abre o arquivo; sem permissão
  de notificações, volta o aviso curto de arquivo salvo.
- O ditado por voz depende do serviço de reconhecimento do aparelho. O app não
  grava áudio; a gravação acontece na atividade do serviço de voz do sistema.
  O idioma do reconhecimento segue o idioma do app (inglês, português,
  espanhol ou chinês).
- A compatibilidade com WebView antiga define `crypto.randomUUID` e
  `AbortSignal.any` quando faltam. No Android System WebView sem injeção no
  início do documento, o script é aplicado um pouco mais tarde, ao carregar a
  página. Desligar o módulo impede novas injeções, mas não remove funções já
  definidas na página aberta.
- A opção de esconder o texto na tela bloqueada depende da configuração de
  notificações do Android.
- A atualização consulta apenas o repositório oficial, valida o SHA-256 quando
  a API fornece, confere pacote, versão e assinatura do APK e abre o instalador
  do Android. O sistema exige confirmação e a permissão de instalar apps
  desconhecidos. Se a assinatura do APK mudar, a atualização é recusada.
- Os avisos dependem dos atributos internos da interface do DSH. Uma
  atualização do DSH pode mudar esses atributos; o checklist manual tem um
  teste para detectar isso.
- O build de release fica disponível para assinatura local; o APK de debug
  continua sendo usado para desenvolvimento. Quem vem de builds `-debug.apk`
  antigas deve exportar os perfis antes de desinstalar a versão debug, porque a
  assinatura de release é diferente e o Android não atualiza por cima.
- Este é um projeto pessoal, sem vínculo oficial com o DeepSeek Harness.

## Ícone

O ícone é a marca do DeepSeek, obtida da própria interface do DSH, e é usada
aqui apenas para identificar o serviço. Este projeto não é oficial.
O ícone adaptativo inclui uma camada monocromática com a silhueta da baleia
para o tema de ícones do Android 13+.

## Estrutura

O código Java fica em pacotes por funcionalidade. As telas dependem de `config`, `web` e dos controladores; as regras puras não dependem de Activity, WebView nem view.

```
app/src/main/
├── AndroidManifest.xml
├── java/dev/markus/dsh/
│   ├── DshApp.java                 ciclo de vida do app e bloqueio
│   ├── config/                     preferências, módulos, perfis e catálogo de Configurar
│   │   ├── AppConfig.java          preferências e configuração
│   │   ├── CredentialCipher.java   cifra da senha no AndroidKeyStore
│   │   ├── CredentialFormat.java   formato versionado v1 do valor cifrado
│   │   ├── AppModules.java         leitura e gravação dos módulos
│   │   ├── ModuleId.java           identificadores e dependências dos módulos
│   │   ├── ModuleRegistry.java     catálogo de módulos
│   │   ├── ModuleRules.java        regras puras de ativação dos módulos
│   │   ├── ProfileSettings.java    campos e valores do perfil Padrão
│   │   ├── AppProfiles.java        lê e aplica as configurações de um perfil
│   │   ├── CustomProfile.java      identidade, nome e configurações de um perfil
│   │   ├── CustomProfileCodec.java texto versionado de um perfil
│   │   ├── CustomProfileBundleCodec.java arquivo texto de vários perfis
│   │   ├── CustomProfileImportRules.java regras de importação e conflitos
│   │   ├── CustomProfileRules.java validação de nome e quantidade de perfis
│   │   ├── CustomProfileStore.java arquivo separado dos perfis salvos
│   │   ├── SettingsCatalog.java    cartões e linhas da tela Configurar
│   │   └── SettingOptions.java     conversões das opções de Configurar
│   ├── web/                        integração com o WebView
│   │   ├── DshWebViewClient.java   navegação, autenticação e erros do WebView
│   │   ├── DshChromeClient.java    progresso, console e arquivos do WebView
│   │   ├── DshNotifyBridge.java    ponte DSHNotify usada pelos scripts da página
│   │   ├── NotifyBridgeRules.java  regras puras do registro da ponte DSHNotify
│   │   ├── PageScripts.java        scripts e estilos injetados no WebView
│   │   ├── PageFeatures.java       único lugar que aplica os módulos na página
│   │   ├── PageState.java          fotografia dos módulos da página
│   │   ├── EdgeSwipeLayout.java    captura o arrasto das bordas sobre o WebView
│   │   ├── EdgeSwipeRules.java     regra pura dos gestos de abrir e fechar
│   │   ├── ContextMenuRules.java   regra pura do menu de link/imagem
│   │   ├── GestureExclusionRules.java faixas de exclusão de gesto do sistema
│   │   ├── HapticRules.java        códigos leves de retorno háptico
│   │   ├── TopPullSwipeRefresh.java puxar para atualizar só na faixa superior
│   │   ├── TouchStyle.java         tamanhos de texto e CSS gerado
│   │   └── RecoveryRules.java      regra pura do limite de recuperação do WebView
│   ├── connection/                 endereços, autenticação, reconexão e failover
│   │   ├── UrlRules.java           normalização e validação do endereço
│   │   ├── ServerRules.java        regra pura de mesmo servidor
│   │   ├── ServerAddresses.java    endereços alternativos e ordem de failover
│   │   ├── CredentialsProbe.java   teste HTTP, teto de leitura e fallback para a página principal
│   │   ├── FailoverController.java dono da thread e do cancelamento do failover
│   │   ├── ReconnectController.java reconexão automática e callback de rede
│   │   ├── ReconnectRules.java     espera crescente e filtro de redes já ativas
│   │   ├── ConnectivityInspector.java lê redes ativas e VPN
│   │   ├── ConnectivityRules.java  classifica online, VPN e sem rede
│   │   ├── ConnectionMessages.java mensagens do teste de conexão
│   │   └── UserAgent.java          User-Agent do WebView
│   ├── main/                       tela principal e colaboradores
│   │   ├── MainActivity.java       ciclo de vida, eventos e ligação entre partes
│   │   ├── BackNavigationRules.java regra pura do botão voltar
│   │   ├── BackExitRules.java      regra pura da saída com dois toques
│   │   ├── ServerSessionRouter.java endereço ativo, failover e reconexão
│   │   ├── ExternalIntentsCoordinator.java compartilhamento rico, atalhos, aprovação, resposta rápida, voz e arquivo
│   │   ├── MainViews.java          progresso, erro e cores do tema
│   │   ├── MainNotifyListener.java traduz a ponte DSHNotify para a tela principal
│   │   ├── MainActivityRef.java    acesso da tela principal por outras telas
│   │   ├── KeyboardWatcher.java    detecta a abertura do teclado
│   │   └── WebActionRetrier.java   tentativas de compartilhar texto e aprovar
│   ├── sidebar/                    barra lateral nativa
│   │   ├── SideBarController.java  instalação, visibilidade e persistência
│   │   ├── SideBarLayout.java      geometria pura dos slots
│   │   ├── SideBarDragController.java arrasto dos ícones e destaque do slot
│   │   └── SideBarOrder.java       slots, ordem, vazios e troca
│   ├── settings/                   Configurar
│   │   ├── SetupActivity.java      perfis, permissões, diálogos e atualização
│   │   ├── SettingsDetailActivity.java página própria de cada seção
│   │   ├── SettingsPanel.java      lista de seções, linhas e resumos
│   │   └── ProfileSection.java     lista de perfis e diálogos
│   ├── credentials/CredentialsActivity.java
│   ├── diagnostics/                DiagnosticsActivity.java, DiagnosticsRules.java
│   ├── lock/                       LockActivity.java, LockRules.java
│   ├── integrations/               compartilhamento, atalhos, voz, bloco rápido e ShareRules/TileRules
│   ├── downloads/                  NativeDownload.java, DownloadRules.java
│   ├── notifications/              NotificationCenter, NotificationRules, NotifyService e receptor
│   ├── updates/                    fluxo, consulta, download, validação e aviso de atualização
│   └── ui/                         ChangelogActivity.java, ThemeUtil.java, FullscreenController.java
└── res/                            layouts, textos, tema, ícones, scripts e estilos injetados e changelog.html

app/src/test/java/dev/markus/dsh/  711 testes JVM das regras puras e dos recursos injetados
docs/CHECKLIST.md
```

## Licença

MIT. Veja [LICENSE](LICENSE). Avisos e licenças de terceiros, incluindo os
ícones do Google Material Design Icons usados nos menus, estão em
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
