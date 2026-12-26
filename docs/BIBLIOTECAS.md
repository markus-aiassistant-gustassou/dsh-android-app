# Bibliotecas de código aberto para o app DSH Android

Análise fechada em 26 de dezembro de 2026, sobre a versão 0.55.0 do app (versionCode 123). O estudo não alterou código, configurações, permissões nem dependências do app. A única entrega é este documento.

## Resumo

O app é uma casca Android para a interface web do DeepSeek Harness. Boa parte das ideias que costumam pedir uma biblioteca já está resolvida dentro do próprio DSH: fórmulas com KaTeX, destaque de código com Shiki, prévia de PDF com PDF.js, exportação de sessão em Markdown e ZIP, tema e fontes, galeria de imagens com visualizador em tela cheia e um plugin de Mermaid instalado no perfil web, ainda sem confirmação de que esteja ativo. Adicionar essas mesmas bibliotecas ao app duplicaria recursos e aumentaria o APK sem acrescentar nada ao usuário.

O que sobrou como candidato real ao app está em três grupos:

| Decisão | Item | Tipo | Custo medido | Observação |
|---|---|---|---|---|
| P0, sem biblioteca | Buscar na página com a API de busca do WebView | Plataforma | 0 byte | A API existe no Android 16 e atende à busca no chat sem JavaScript extra |
| P0, sem biblioteca | Imprimir ou salvar a página em PDF | Plataforma | 0 byte | `PrintManager` e `WebView.createPrintDocumentAdapter` existem no Android 16 |
| P1, condicional | Código QR com ZXing core, lendo uma imagem escolhida pelo usuário e gerando QR | Biblioteca | +552.988 bytes no debug, +430.084 no release | Só entra se houver uma função de QR definida; não usa câmera nem pede permissão nova |
| P2 | Lottie para uma animação nativa | Biblioteca | +484.668 bytes no debug, +382.485 no release | Depende de existir uma arte aprovada; sem animação definida, não instalar |
| P2 | Leitura em voz alta com o `TextToSpeech` do Android | Plataforma | 0 byte | Alternativa local ao Leia em voz alta do DSH; o motor de voz varia por aparelho |
| Evitar | Todas as bibliotecas web de renderização, exportação e tema | Várias | De 17 KB a vários MB | Já cobertas pelo DSH ou redundantes com APIs da plataforma |
| Evitar | CameraX para QR ao vivo | Biblioteca | +9.422.664 bytes no debug, +3.504.148 no release | Pede permissão de câmera e pesa muito; só se o scanner ao vivo for indispensável |

As medidas de tamanho são a diferença de bytes do APK em relação à linha de base de 26/12/2026: 15.201.175 bytes no debug e 3.139.222 bytes no release. O método está detalhado adiante.

## Base atual

- Java 17, Android 13 ou mais novo (`minSdk 33`), compilação e alvo na API 36, Android Gradle Plugin 8.10.1, Gradle 8.11.1.
- Dependências de runtime: AndroidX Core 1.16.0, AppCompat 1.7.0, Material 1.14.0, SwipeRefreshLayout 1.1.0 e WebKit 1.12.1. Testes com JUnit 4.13.2.
- O release usa `minifyEnabled` e `shrinkResources`. O APK publicado é o de debug.
- 119 arquivos Java, sem Kotlin nem Compose na aplicação. O DSH roda em WebView com scripts locais em `res/raw` e a ponte `DSHNotify` por `WebMessageListener`, sem `addJavascriptInterface`.
- Toda função nova do app entra por módulo próprio em `ModuleId`, desligado por padrão, aparece em `SettingsCatalog`, segue os quatro idiomas e precisa de regras puras testadas na JVM.
- Licença do app: MIT. Avisos de terceiros ficam em `THIRD_PARTY_NOTICES.md`, com textos em `licenses/`. O app evita bibliotecas de navegação e de diálogo de terceiros.

## O que o DSH instalado já resolve

Conferido no DSH 0.3.0-rc.4 instalado neste ambiente e no perfil web local. O perfil carrega o bundle `@deepseek-ai/dsh-web-app`, que monta os pacotes de renderização e exportação abaixo. Mermaid e leitura em voz alta apareceram no ambiente, mas com ressalva de ativação:

- `@deepseek-ai/dsh-client-ui-primitives` empacota KaTeX e Shiki no cliente web. Fórmulas e destaque de código já têm renderização no DSH.
- `@deepseek-ai/dsh-client-ui-sidebar-documentpreview` traz o PDF.js embutido para a prévia de PDF no painel lateral.
- `@deepseek-ai/dsh-client-ui-attachment` tem galeria de imagens e visualizador da imagem original em tela cheia.
- `@deepseek-ai/dsh-session-log-export` oferece **Copiar sessão como Markdown**, **Baixar registro da sessão em ZIP** e o comando `/export`.
- `@deepseek-ai/dsh-client-ui-theme` cuida de tema, tamanho e família de fontes e troca de ícones no cliente web.
- `dsh-mermaid` 0.5.3 está instalado como dependência do perfil web, mas não aparece em `dsh.profile.bundles` nem no `cordis.patch.yml` do perfil. O suporte a diagramas Mermaid depende de o plugin estar ativo; vale confirmar no DSH antes de tratar o recurso como disponível.
- `@deepseek-ai/dsh-client-ui-read-aloud` existe no DSH, mas não está montado no bundle web padrão deste perfil. O Leia em voz alta do DSH usa um provedor de voz DeepSeek, com conta e cobrança por caractere, quando ativado.

Essa cobertura vale para este servidor e para este perfil. Outro perfil ou outro servidor pode ter um conjunto diferente de plugins, então a lista deve ser conferida antes de qualquer adoção.

## Critérios da análise

Para entrar na lista, a biblioteca precisou passar por licença, compatibilidade, tamanho, manutenção e encaixe no app.

- Licença: preferência por MIT, Apache 2.0, BSD e ISC. MPL 2.0 só com leitura do texto. GPL, AGPL, SSPL, licença ausente ou restritiva ficam fora.
- Compatibilidade: `minSdk 33`, `compileSdk 36`, Java 17, AGP 8.10.1, Gradle 8.11.1 e R8. Dependência obrigatória de Play Services, SDK fechado ou código remoto fica fora por padrão.
- Tamanho: acréscimo em bytes nos APKs de debug e release. Faixa A até 0,5 MB no release, faixa B de 0,5 a 2 MB, faixa C de 2 a 5 MB e faixa D acima de 5 MB.
- Manutenção: última versão estável e atividade do repositório. Projeto sem atividade há mais de 24 meses ganha sinal de risco. Repositório JitPack conta como ponto extra de suprimento.
- Encaixe: o recurso precisa acrescentar algo que o DSH e o app ainda não façam, caber em um módulo desligado por padrão, caber nas quatro línguas e não pedir permissão sem motivo.
- Prioridade: P0 resolve com plataforma ou biblioteca da faixa A sem permissão nova e com pouco esforço; P1 exige tela, regra ou integração nova, mas tem valor claro; P2 depende de caso de uso ou de protótipo; Evitar reúne licença problemática, redundância, peso, manutenção fraca ou incompatibilidade.

### Como o tamanho foi medido

O projeto foi copiado para uma pasta temporária fora do repositório, com o mesmo conteúdo do commit atual. Lá, cada candidata foi adicionada sozinha ao `app/build.gradle`, com build limpo. As medidas são a diferença em bytes contra a linha de base.

- Debug: sem R8 e sem shrink de recursos, o que inclui classes, recursos e bibliotecas nativas da candidata. É o tamanho que mais se aproxima do APK publicado hoje.
- Release: R8 e shrink de recursos ligados como no projeto. Para a biblioteca não ser removida por não estar em uso, apliquei uma regra de `keep` para o pacote inteiro da candidata. Em bibliotecas com recursos, o shrink pode remover recursos que só seriam referenciados com a integração real, então o número de release é uma estimativa por baixo nesses casos. O debug é o teto completo.
- Falhas de build foram registradas e não viraram número. Elas também mostram o custo de adoção.
- Licenças foram conferidas no arquivo LICENSE do repositório, no campo `<licenses>` do POM do Maven Central ou do Google Maven e no campo `license` do npm, conforme a fonte de cada biblioteca. No ZXing core o POM omite a licença, então valeu o LICENSE do repositório. Versões e datas vieram do `maven-metadata.xml`, das releases do GitHub e do registro npm. Para os artefatos do AndroidX, a data é a última atualização do `maven-metadata`.

As bibliotecas JavaScript foram baixadas do registro npm em 26/12/2026. Para cada uma, o tamanho bruto e o tamanho com gzip nível 9 foram medidos nos arquivos que seriam realmente levados ao WebView, não no pacote inteiro. O `highlight.js` foi medido pelo arquivo minificado do CDNJS, porque o pacote npm não traz um bundle de navegador pronto.

## Candidatas nativas medidas

| Candidata e coordenada | Licença | Versão e data | Acréscimo no debug | Acréscimo no release | Decisão |
|---|---|---|---|---|---:|---|
| [ZXing core](https://github.com/zxing/zxing), `com.google.zxing:core` | Apache 2.0 | 3.6.0, 19/12/2026 | +552.988 bytes | +430.084 bytes | P1, condicional a QR |
| [ZXing Android Embedded](https://github.com/journeyapps/zxing-android-embedded), `com.journeyapps:zxing-android-embedded` | Apache 2.0 | 4.3.0, 25/10/2021 | +622.284 bytes | +508.432 bytes | P2, não recomendado hoje |
| [CameraX](https://developer.android.com/jetpack/androidx/releases/camera), `androidx.camera:*` 4 artefatos | Apache 2.0, com partes BSD 3 | 1.7.0 estável, 16/12/2026 | +9.422.664 bytes | +3.504.148 bytes | P2, evitar no curto prazo |
| [Lottie](https://github.com/airbnb/lottie-android), `com.airbnb.android:lottie` | Apache 2.0 | 6.7.1, 31/10/2025 | +484.668 bytes | +382.485 bytes | P2, só com animação aprovada |
| [Core SplashScreen](https://developer.android.com/jetpack/androidx/releases/splashscreen), `androidx.core:core-splashscreen` | Apache 2.0 | 1.2.0, 05/11/2025 | +90.020 bytes | +22.430 bytes | Evitar biblioteca; a plataforma já resolve |
| [Palette](https://developer.android.com/jetpack/androidx/releases/palette), `androidx.palette:palette` | Apache 2.0 | 1.1.0, 21/10/2026 | +183.534 bytes | +18.102 bytes | Evitar no estado atual |
| [WorkManager](https://developer.android.com/jetpack/androidx/releases/work), `androidx.work:work-runtime` | Apache 2.0 | 2.12.0, 23/09/2026 | +1.594.613 bytes | +719.660 bytes | Evitar |
| [Subsampling Scale Image View, artefato AndroidX](https://github.com/davemorrissey/subsampling-scale-image-view), `com.davemorrissey.labs:subsampling-scale-image-view-androidx` | Apache 2.0 | 3.10.0, 05/01/2020 | +180.372 bytes | +212.472 bytes | Evitar; o DSH já tem visualizador |
| [PhotoView](https://github.com/Baseflow/PhotoView), `com.github.chrisbanes:PhotoView` via JitPack | Apache 2.0 | 2.3.0 no JitPack; último release do GitHub 2.0.0, 18/03/2017 | +52.700 bytes | +101.096 bytes | Evitar; o DSH já tem visualizador |

### QR code

O ZXing core é a candidata mais coerente com um recurso que o DSH web não oferece: ler ou gerar um QR no celular. Ele é Java puro, está ativo e licenciado em Apache 2.0. Lendo uma imagem escolhida pelo seletor do sistema, caberia sem permissão de câmera: o usuário tira a foto ou escolhe a captura do QR e o app decodifica. Gerar um QR também funciona sem permissão.

A função precisa de desenho de produto e de uma regra de segurança. O QR não deve carregar senha do perfil de acesso; o compartilhamento de perfis que já existe também exclui credenciais. O desenho mínimo seria um módulo novo desligado por padrão, com uma tela de leitura por imagem e geração para dados não sensíveis, mais a confirmação do usuário antes de usar o conteúdo lido.

Para leitura ao vivo da câmera há três caminhos:

- ZXing Android Embedded: leve (+0,62 MB no debug, +0,51 MB no release), licença Apache 2.0, mas a última versão é de 2021, usa a câmera antiga e tem 126 issues abertas. É a opção barata e legada.
- CameraX com ZXing core: moderno, mas os quatro artefatos do CameraX somam +9,42 MB no debug e +3,50 MB no release, além de uma tela de preview, permissão de câmera e justificativa de privacidade. O ZXing core ainda soma o próprio tamanho.
- Sem biblioteca: abrir o QR pelo seletor de imagens não faz leitura ao vivo, mas resolve o caso de configuração e de gerar QR para outra pessoa.

A recomendação atual é a leitura por imagem com ZXing core, se o QR for desejado. CameraX só se o scanner ao vivo passar a ser uma função central.

### Lottie e animação

Lottie 6.7.1 é Apache 2.0, está ativo e tem tamanho moderado (+0,48 MB no debug, +0,38 MB no release). O custo escondido está na integração: ele traz `okio` 1.17.6 na dependência de runtime e o build de release falhou no primeiro teste de R8 por falta de `javax.annotation.Nullable` em referências do `okio`. Adicionei `-dontwarn javax.annotation.**` na cópia temporária e o build passou. Numa adoção real, a regra precisa entrar no `proguard-rules.pro` com explicação, e a animação JSON soma tamanho próprio.

A recomendação só se concretiza quando existir uma arte aprovada, por exemplo uma animação curta na abertura ou num estado vazio. O app trabalha com telas simples e respeita o tema e os movimentos minimizados do sistema, então a animação precisa pausar ou simplificar com essa preferência, e não pode ser obrigatória para usar o app.

### Splash, cor dinâmica e trabalho em segundo plano

- Core SplashScreen só faz sentido em Android anterior ao 12. Com `minSdk 33`, a tela de abertura já vem da plataforma. Usar os atributos nativos do tema custa zero byte e evita dependência. A biblioteca foi medida em +90 KB no debug e +22 KB no release, mas o ganho é nulo.
- Palette extrai cores de uma imagem. O app já tem cinco cores de destaque fixas e um tema próprio; usar a cor de uma imagem como sexta opção abriria trabalho de tema nas Activities de plataforma sem ganho visível. +184 KB no debug e +18 KB no release; fica para um desejo concreto de personalização.
- WorkManager agenda tarefas em segundo plano e traz biblioteca de persistência junto. O app já tem verificação periódica em processo e serviço em primeiro plano, com regras de bateria testadas. Aumentar o APK em +1,59 MB no debug e +0,72 MB no release para agendar uma checagem de 12 horas não se justifica. A recomendação é não adotar.

### Visualizador de imagens com zoom

PhotoView e Subsampling Scale Image View serviriam para um visualizador nativo de imagem com pinça e arrasto. As duas são Apache 2.0 e pequenas, mas o DSH já abre a imagem original em tela cheia na galeria e o WebView cuida do caso comum. As duas também estão velhas: Subsampling 3.10.0 é de 2020, e o último release listado no GitHub do PhotoView é de 2017, embora existam versões no JitPack. PhotoView ainda exige acrescentar o JitPack como repositório Gradle, o que mexe na cadeia de suprimento do app. O dispositivo só precisaria desse caminho se o objetivo fosse um visualizador nativo de imagens baixadas, fora da conversa; não há esse caso hoje.

### Manutenção, esforço e risco das candidatas nativas medidas

| Candidata | Manutenção | Esforço de adoção | Risco | Prioridade |
|---|---|---|---|---|
| ZXing core | Ativa, versão estável em 19/12/2026 | Médio: tela de leitura ou geração e regra para dados não sensíveis | Baixo: Java puro, sem permissão de câmera no caminho por imagem | P1, condicional |
| ZXing Android Embedded | Baixa: última versão em 2021, 126 issues abertas | Médio: Activity de captura e permissão de câmera | Alto: câmera antiga, manutenção curta, fluxo legado | P2, não recomendado |
| CameraX | Alta, versão estável de 12/2026 | Alto: preview, permissão, análise de quadros e tela própria | Alto: +3,5 MB no release e nova permissão | P2, evitar no curto prazo |
| Lottie | Alta, versão estável em 31/10/2025 | Baixo a médio: arte, carregamento e regra de R8 | Médio: `okio` transitivo, `javax.annotation` no R8 e movimento reduzido | P2, só com arte aprovada |
| Core SplashScreen | Alta | Baixo, mas não precisa | Baixo, porém o sistema já atende com `minSdk 33` | Evitar a biblioteca |
| Palette | Alta, versão de 21/10/2026 | Médio para mudar o tema das telas de plataforma | Baixo; o ganho visual é pequeno | Evitar no estado atual |
| WorkManager | Alta | Médio: migrar checagens e regras de bateria | Médio: serviço e persistência novos, comportamento em segundo plano | Evitar |
| Subsampling Scale Image View | Baixa: artefato de 2020, repositório com atividade em 2024 | Médio: Activity e leitura de arquivo | Médio: projeto antigo e recurso já coberto pelo DSH | Evitar |
| PhotoView | Baixa: versão 2.3.0 só no JitPack, último release do GitHub em 2017 | Médio: Activity, zoom e repositório JitPack | Médio: projeto antigo, JitPack e recurso já coberto pelo DSH | Evitar |

## Quebras de compatibilidade encontradas

Estas candidatas foram testadas no mesmo projeto temporário e falharam o build ou exigiram atualização de ferramentas:

- Markwon 4.6.2 (Apache 2.0, 2021): o R8 acusou falta de `org.commonmark.ext.gfm.strikethrough.Strikethrough` no caminho de HTML. A extensão CommonMark correspondente precisaria ser adicionada à mão. O DSH já renderiza Markdown, então não vale abrir esse flanco.
- OkHttp 5.5.1 (Apache 2.0, 2026): o artefato `okhttp-android:5.5.1` exige `compileSdk 37`; o projeto está na API 36 com AGP 8.10.1. Não é possível adotar a versão estável sem subir o build inteiro, e o app usa `HttpURLConnection` da plataforma sem necessidade nova de cliente HTTP.
- AndroidX PDF viewer 1.0.0-beta01 (Apache 2.0, 2026): exige `compileSdkExtension 19`, além de ainda ser beta. O DSH já traz o PDF.js na prévia de documentos, então a biblioteca não teria caso de uso no app.
- MPAndroidChart v4.0.1 (Apache 2.0, 28/09/2026, JitPack): a versão nova puxa `androidx.compose.runtime` 1.12.1, exige `compileSdk 37` e AGP 9.1. Também exigiria o JitPack. Para um gráfico simples no diagnóstico, um `View` com `Canvas` resolve sem dependência.
- Tesseract4Android 4.9.0 (Apache 2.0 no wrapper, com bibliotecas nativas próprias): o AAR tem 12.848.454 bytes, 28.794.192 bytes de `.so` descompactados em quatro ABIs (`arm64-v8a`, `armeabi-v7a`, `x86` e `x86_64`), e ainda pede arquivos `traineddata` por idioma. OCR não é função do app e o custo é faixa D. Evitar.
- uCrop 2.2.11 (Apache 2.0 declarado no README, sem arquivo `LICENSE` detectado no repositório; JitPack): edição de imagem não tem caso de uso atual. Se um dia houver recorte, primeiro resolver a licença e comparar com um fluxo sem biblioteca.

## Candidatas de JavaScript e CSS para o WebView

Todas foram medidas como pacotes locais. Nenhuma seria carregada de CDN. As versões, licenças e datas de publicação vieram do registro npm em 26/12/2026.

| Candidata | Licença | Versão e data | Tamanho relevante | Decisão |
|---|---|---|---:|---|
| Mermaid | MIT | 13.0.0, 16/12/2026 | `mermaid.min.js` 2.661.855 bytes, 936.720 gzip; o pacote completo passa de 16,7 MB | Evitar no app; diagramas dependem do plugin `dsh-mermaid` estar ativo |
| KaTeX | MIT | 0.19.2, 25/12/2026 | JS 273.210 bytes, CSS 24.793, fontes 1.076.572 (60 arquivos); total 1.374.575 bytes, 949.502 gzip | Evitar; o DSH já empacota KaTeX |
| Shiki | MIT | 4.8.2, 22/12/2026 | `onig.wasm` 466.610 bytes, 148.252 gzip, mais pacotes de linguagens | Evitar; o DSH já usa Shiki |
| Prism | MIT | 1.30.0, 10/03/2025 | núcleo e 11 linguagens 36.690 bytes, 15.852 gzip, mais tema de 1,3 a 1,8 KB | Evitar; destaque de código já existe no DSH |
| highlight.js | BSD 3 | 11.13.0, 15/12/2026 | bundle minificado 137.589 bytes, 46.274 gzip, CSS de 1.309 | Evitar; mesma sobreposição com Shiki |
| mark.js | MIT | 8.11.1, 11/01/2018 | 16.917 bytes, 5.823 gzip | Evitar; a busca nativa do WebView resolve sem dependência |
| Turndown e plugin GFM | MIT | 7.2.5 (04/11/2026) e 1.0.2 (11/05/2018) | 26.879 + 4.191 bytes, 7.420 + 1.407 gzip | Evitar; o DSH exporta Markdown |
| jsPDF e html2canvas | MIT | 4.2.1 (17/03/2026) e 1.4.1 (22/01/2022) | 420.165 + 198.689 bytes, 132.441 + 46.052 gzip | Evitar; impressão nativa e exportação do DSH cobrem o uso |
| PDF.js | Apache 2.0 | 6.5.438, 01/11/2026 | `pdf.min.mjs` 474.284 bytes e worker 1.271.915; 514.516 gzip no núcleo; com fontes, cmaps, wasm e decodificadores passa de 5,7 MB | Evitar; o DSH já embute PDF.js |
| MathJax | Apache 2.0 | 4.1.3, 03/07/2026 | pacote de 19,97 MB descompactado | Evitar; KaTeX já cobre |
| marked | MIT | 18.4.4, 22/12/2026 | pacote de 789 KB descompactado | Evitar; o DSH já renderiza Markdown |
| DOMPurify | MPL 2.0 ou Apache 2.0 | 3.5.2, 20/12/2026 | pacote de 829 KB descompactado | Só seria útil ao injetar HTML de terceiros; não há esse caso |
| Lucide | ISC | 1.96.0, 23/12/2026 | 2.537 ícones, 1.230.033 bytes de SVG no total; os cinco ícones comuns medidos têm de 315 a 354 bytes e a média de todos é 485 bytes | Copiar só os ícones usados, sem instalar o pacote de 60,9 MB; o app já usa Material Icons |
| Tabler Icons | MIT | 3.62.0, 24/12/2026 | pacote de 12,9 MB descompactado | Mesma orientação: ícone isolado, não pacote |
| Phosphor Icons | MIT | 2.1.2, 31/03/2025 | pacote de 46,3 MB descompactado | Mesma orientação |

A conclusão desta frente é não levar bibliotecas JavaScript de renderização ou exportação para o app. Se faltar um ícone nativo específico, copiar o SVG de Lucide, Tabler ou Material Icons com o aviso de licença custa menos de 1 KB e não cria dependência de runtime.

Manutenção e risco desta frente: Mermaid, KaTeX, Shiki, Prism, highlight.js, Turndown, jsPDF, html2canvas, PDF.js, Lucide, Tabler, Phosphor, marked e DOMPurify têm atividade recente; mark.js está sem versão nova desde 2018, embora o repositório tenha atividade em 2025, e MathJax está ativo, mas é bem mais pesado que o KaTeX. O esforço de integração varia de baixo (Prism, mark.js, Turndown) a alto (Mermaid, KaTeX com fontes, PDF.js com worker e recursos auxiliares). O risco maior é de conflito com o DOM e o CSP do DSH e de duplicar recursos que o DSH já oferece, por isso todas ficam em Evitar no app.

## Recursos da plataforma sem biblioteca

Estes itens foram conferidos no SDK da API 36 instalado e resolvem necessidades que normalmente acabariam numa biblioteca:

- Busca na página: `WebView.findAllAsync`, `findNext`, `clearMatches` e `setFindListener` são APIs públicas. Com uma barra nativa pequena, a busca destaca ocorrências e mostra a contagem, sem `mark.js` e sem JavaScript extra. Rendimento e visual do destaque dependem do WebView e devem ser testados num chat longo e com painéis abertos.
- Imprimir ou salvar PDF: `PrintManager.print` com `WebView.createPrintDocumentAdapter(String)` é API pública. O Android abre o serviço de impressão do sistema, onde dá para imprimir ou salvar em PDF. Não há biblioteca, mas o resultado depende do serviço de impressão instalado e precisa de teste com página dinâmica, tema escuro e chat longo.
- Tela de abertura: a plataforma Android 12 ou mais novo já mostra a tela de abertura a partir do tema. Não é necessário `core-splashscreen`.
- Leitura em voz alta local: `android.text.TextToSpeech` existe desde antes da API 33 e não pede permissão. Seria uma alternativa offline ao Leia em voz alta do DSH, mas o motor de voz pode faltar, a qualidade varia e textos longos precisam ser fatiados. Fica como P2.
- Cor dinâmica do Material: o Material Components 1.14.0 já está no projeto, e a API de cores dinâmicas do Android 12 existe. Aplicar isso nas telas de plataforma exigiria mudar o tema delas; não é um ganho imediato e não precisa de biblioteca nova.

## Outras candidatas avaliadas e não recomendadas

- AndroidX Biometric 1.4.0: o `BiometricPrompt` da plataforma já funciona com `minSdk 33`; a biblioteca não acrescenta nada obrigatório.
- AndroidX ExifInterface 1.4.2 e DocumentFile 1.1.0: só entrariam junto com edição ou cópia de imagens, caso que hoje não existe.
- AndroidX Transition 1.7.2 e ConstraintLayout 2.2.2: o app já recebe `androidx.transition` 1.5.0 e `androidx.activity` 1.8.0 como dependências transitivas. Animações simples não precisam de dependência nova; MotionLayout exigiria ConstraintLayout e não tem uso definido.
- Glide 5.0.10 e Coil 2.7.0 ou 3.x: não há lista nativa de imagens; o WebView carrega as imagens do DSH. Glide 5.0.10 puxa `kotlin-stdlib` 2.4.20, `fragment` 1.9.1 e `exifinterface`, acima do que o app usa hoje, e Coil é pensado para Kotlin e corrotinas. Sem uma lista nativa de imagens, não há ganho.
- Shimmer 0.5.0: o repositório está arquivado e a última versão é de 2019. Evitar.
- HelloCharts 1.5.8: última versão em 2015. Evitar.
- CommonMark 0.33.0: parser Markdown sem caso de uso nativo. Evitar.
- Markwon, OkHttp, AndroidX PDF viewer, MPAndroidChart, Tesseract4Android e uCrop estão nas quebras de compatibilidade acima, com os motivos de cada um.

## Bibliotecas recomendadas, se houver adoção

Hoje não há uma biblioteca que resolva um problema urgente. O quadro muda se o usuário quiser uma ferramenta específica:

1. QR para configuração ou compartilhamento de endereço e perfis sem credenciais: ZXing core, leitura por imagem escolhida no seletor do sistema e geração de QR. Custo faixa A, sem permissão de câmera, licença Apache 2.0, projeto ativo. Se o QR for só para aparência ou para dados que caberiam num link copiável, não vale a tela nova.
2. Animação nativa em abertura, estado vazio ou carregamento: Lottie, só depois de escolher a arte. Custo faixa A, exige regra de R8 para `javax.annotation` e cuidado com movimento reduzido.
3. Visualizador de imagens fora da conversa com zoom por pinça: PhotoView ou Subsampling Scale Image View, somente se o visualizador do DSH não atender e se aceitar a manutenção antiga. Preferir a variante do Maven Central à do JitPack.

Para leitura ao vivo de QR, gráficos, OCR, Markdown nativo, PDF nativo, importação de dados, ícones ou animações decorativas, a decisão é adiar. O custo de peso, permissão, manutenção ou duplicação é maior que o ganho atual.

## Próximos passos sugeridos

Cada item abaixo vira um plano próprio, com aprovação antes de tocar no app:

- Sem biblioteca: buscar na página e imprimir ou salvar PDF. Sugestão de módulos `PAGE_FIND`, em Tela e gestos, e `PRINT_PAGE`, em Integrações, ambos desligados por padrão. Testes puros de estado, strings nas quatro línguas, teste no Moto G52 e confirmação no Xiaomi 14T.
- Com ZXing core, se o QR for aprovado: módulo `QR_CODE`, em Integrações, desligado por padrão; leitura por imagem e geração para dado sem segredo; teste do fluxo com o seletor do sistema e do aviso de conteúdo não confiável.
- Com Lottie, se houver animação desenhada: módulo de movimento em Aparência e toque, com pausa e respeito ao movimento reduzido. Antes disso, a biblioteca não entra.
- Reavaliar a lista quando o DSH mudar de versão, quando o perfil web mudar de plugins ou quando surgir um caso de uso que não exista na interface web.

## Limites desta análise

- O estado do DSH foi conferido no DSH 0.3.0-rc.4 e no perfil web local. O plugin `dsh-mermaid` está instalado no perfil, mas não foi confirmado como ativo; o Leia em voz alta não está no bundle web padrão. Em outro servidor, a cobertura pode ser diferente.
- Nenhum recurso foi testado em aparelho real nesta etapa, porque nenhum código do app foi alterado. Tempo de execução, consumo de memória e aparência dos destinos do WebView e do `PrintManager` ficam para o plano de adoção.
- Os números de release usam R8 e shrink como no projeto, com keep do pacote da biblioteca. Em bibliotecas com recursos, o shrink pode remover recursos que só seriam referenciados com o uso real; o número de debug é o teto completo. Antes de adotar, refazer a medição com a integração real.
- As licenças listadas são das bibliotecas principais. Dependências transitivas, arquivos de fonte e recursos próprios de cada projeto precisam de nova conferência e de aviso em `THIRD_PARTY_NOTICES.md` antes da publicação.
- Os valores de versão, licença e data foram consultados em 26/12/2026 em Maven Central, Google Maven, GitHub e npm. O ecossistema muda; revalidar antes de qualquer adoção.
- O app permanece na 0.55.0. Nenhum arquivo de código, Gradle, manifesto, recurso, teste, configuração, versão ou changelog foi alterado.
