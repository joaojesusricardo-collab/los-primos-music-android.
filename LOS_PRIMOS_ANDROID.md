# Los Primos Music Android — derivacao InnerTune

## Linhagem e origem

- Projeto original: https://github.com/z-huang/InnerTune
- Branch-base: dev
- Remote de origem: upstream (somente leitura)
- Fork de trabalho: joaojesusricardo-collab/los-primos-music-android.
- Branch de trabalho: dev
- O checkout Android permanece como repositorio Git independente em android/inner-tune-app dentro do projeto web no ambiente Hermes.

## Ambiente

- VPS: Ubuntu 24.04, usada apenas para orquestracao e armazenamento dos arquivos.
- GitHub CLI: instalado em /opt/data/bin/gh, com checksum validado.
- Configuracao persistente do GitHub CLI: /opt/data/home/.config/gh
- Autorizacao: GitHub CLI device flow, solicitada sob demanda pelo Hermes no Telegram. Nao enviar PATs ou tokens por mensagens.
- Compilacao: GitHub Actions em runner hospedado, sem Android SDK/Java/Gradle instalados na VPS.

## Build

- Java: 17
- Android Gradle Plugin: 8.6.0
- Kotlin: 2.0.10
- Flavor inicial: foss
- Tarefa: ./gradlew --no-daemon --stacktrace assembleFossDebug
- Saida esperada: app/build/outputs/apk/foss/debug/*.apk
- Workflow: .github/workflows/build-foss-apk.yml
- Nome do artefato: innertune-foss-debug-apk
- Retencao do artefato: 14 dias

## Operacao pelo Telegram

Quando o usuario solicitar trabalho que exija acesso ao GitHub:
1. Verificar a autenticacao do GitHub CLI.
2. Se necessario, iniciar o device flow e enviar URL/codigo temporario apenas no DM privado ja pareado do proprietario.
3. O usuario aprova no site oficial https://github.com/login/device. Nunca solicitar que envie um PAT pelo Telegram.
4. Confirmar a autenticacao e operar somente no fork e branch dev.
5. Informar progresso em percentuais e evidencias; nao declarar build concluido sem verificar o run e o artefato.
6. Enviar o APK pelo Telegram se o recurso de envio de arquivos estiver disponivel; caso contrario, enviar o link do run e orientacoes para baixar o artefato.

## Licenca e distribuicao

A origem declara GPL-3.0. Preservar LICENSE, avisos de copyright e creditos. Antes de distribuir uma versao derivada, cumprir as obrigacoes da GPL-3.0, inclusive disponibilizar o codigo-fonte correspondente.

## Proximas customizacoes

1. Definir identidade visual e nome final.
2. Definir applicationId proprio antes de distribuicao.
3. Atualizar icones, strings e metadados.
4. Configurar assinatura de release e versionamento.
5. Validar instalacao, reproducao, login, downloads e Android Auto.
