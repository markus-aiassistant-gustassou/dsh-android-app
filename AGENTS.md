# dsh-android-app

App Android do DSH. O histórico de versões, correções e validações fica na skill `dsh-android-app`. Este arquivo guarda só as regras operacionais que valem ao mexer no projeto.

## Ferramentas e shell

- Ao extrair SDK Android ou build-tools com `python3 zipfile`, porque não há `unzip` no container, rode `chmod +x` nos binários antes de chamar o `sdkmanager`. Não use `set -o pipefail` em pipeline que começa com `yes`. (LRN-20261214-008)
- Ao rodar `pm` ou `settings` dentro de um laço `while read ... < arquivo`, acrescente `</dev/null` ao comando. Se aparecer "Failed transaction", rode o comando fora do laço e compare o stdin. (LRN-20261213-007)
- Ao usar `adb shell` com `run-as` e `sh -c`, envolva toda a invocação remota em aspas duplas locais e use aspas simples dentro: `adb shell "run-as pkg sh -c 'cmd1; cmd2'"`. (LRN-20261217-013)

## Testes no aparelho

- Se `adb exec-out screencap -p` ou `screencap` mais `pull` gerar arquivo de 0 bytes, trate a tela como FLAG_SECURE. Não repita a captura nem insista no uiautomator dump. Peça ao usuário para interagir no aparelho ou mude de caminho, como outro método de login ou outra tela. (LRN-20261214-010)
- Ao rodar `adb shell am start` em testes, coloque `-n <pacote>/<atividade>` antes de `-a` e dos extras, e envolva o comando inteiro entre aspas. (LRN-20261214-012)
- Ao testar toque em notificação ou shade no adb, use `input touchscreen tap x y` e confirme `posttimeToFirstClickMs` e a activity de topo. Não conclua que o PendingIntent falhou se `input tap` não abrir nada. (LRN-20261216-017)

## Código do app

- Ao alterar o listener de toque da barra lateral, não substitua por `null` nem por ouvinte genérico com `performClick`. Mantenha os ouvintes reais instalados e leia a opção do módulo dentro deles no evento. (LRN-20261216-016)

Regras movidas do AGENTS.md global em 23 de dezembro de 2026.
