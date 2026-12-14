# DSH para Android

App Android pequeno que abre a interface web do [DeepSeek Harness](https://github.com/deepseek-ai/dsh)
publicada pelo proxy do DSH, com o Basic Auth resolvido no aparelho. Não é um
cliente nativo do DSH: ele encapsula a mesma interface web que o navegador
mostraria, com atalhos e avisos que faltam no navegador.

## O que o app faz

- Abre o endereço configurado, inclusive por Tailscale, sem exibir o diálogo de
  usuário e senha a cada abertura.
- Guarda endereço, usuário e senha no armazenamento privado do aplicativo.
- Mostra a tela **Credenciais**, com endereço, usuário, senha e **Testar
  conexão**, e a tela **Configurar**, com os ajustes de exibição.
- Avisa quando o Tailscale está desligado e oferece um botão para abrir o app do
  Tailscale.
- A engrenagem da barra abre **Configurar**, que reúne tema, posição e
  animação da barra, tela ligada, silêncio, visibilidade dos botões,
  credenciais, recuperação e recarregar. No fim aparece a versão do app.
  Não há botão de salvar: as opções valem na hora.
- Segue o tema do sistema, com a barra superior branca no claro e preta no
  escuro, e permite forçar claro ou escuro no **Tema** em Configurar.
- A barra pode ficar no topo ou nas laterais, e o padrão é a direita. Nas
  laterais, ela vira um painel flutuante sobre o DSH, com o comprimento da
  largura da tela, centralizado e cantos internos arredondados. A lateral tem
  uma engrenagem que abre Configurar, um botão de silenciar e um botão de
  recarregar acima dela.
- A página começa silenciada. O botão de silenciar alterna o som e pode ser
  escondido nas configurações; o controle de silenciar fica sempre na tela
  **Configurar**.
- Arraste a barra para cima no topo ou para o lado nas laterais, ou toque na
  seta, para escondê-la com animação. Deslize a alça para dentro, ou toque
  nela, para mostrar de novo. O botão voltar também restaura a barra.
- Permite escolher a velocidade da animação da barra na tela **Configurar**:
  Rápida, Normal ou Lenta.
- Abre links de outros domínios no navegador, aceita anexos pelo seletor do
  sistema e mantém o botão voltar navegando dentro do DSH.

## Requisitos

- Android 8.0 (API 26) ou superior.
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

Toque em **Testar conexão** para conferir antes de salvar. O endereço pode ser
trocado a qualquer momento pela tela **Credenciais**. A tela **Configurar**
reúne tema, posição e animação da barra, tela ligada, silêncio, visibilidade
do botão de silenciar, do botão de recarregar, credenciais, recuperação e
recarregar. As opções valem na hora, e a versão do app aparece no fim da tela.

## Como compilar

Pré-requisitos: JDK 17, Android SDK com `platforms;android-34` e
`build-tools;34.0.0`, e Gradle 8.7 (o wrapper cuida disso).

```bash
echo "sdk.dir=/caminho/do/Android/Sdk" > local.properties
./gradlew :app:assembleDebug
```

O APK sai em `app/build/outputs/apk/debug/app-debug.apk`. O build de debug é
assinado pela chave de debug do ambiente.

## Como instalar

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Segurança e limitações

- O app fala HTTP puro com o proxy. Quem protege o caminho é o Tailscale
  (WireGuard). Se o endereço for usado fora de uma rede confiável, os dados
  trafegam sem TLS.
- A senha fica no sandbox do aplicativo, em texto, nas preferências privadas.
  O backup do app está desligado (`allowBackup="false"`) para não copiar a senha
  para fora do aparelho.
- O APK é de debug e não é publicado em loja.
- Este é um projeto pessoal, sem vínculo oficial com o DeepSeek Harness.

## Ícone

O ícone é a marca do DeepSeek, obtida da própria interface do DSH, e é usada
aqui apenas para identificar o serviço. Este projeto não é oficial.

## Estrutura

```
app/src/main/
├── AndroidManifest.xml
├── java/dev/markus/dsh/
│   ├── AppConfig.java      configuração e validação do endereço
│   ├── MainActivity.java   WebView, Basic Auth, menu e erros
│   └── SetupActivity.java  tela de configuração e teste de conexão
└── res/                    layouts, textos, cores, tema e ícone
```

## Licença

MIT. Veja [LICENSE](LICENSE).
