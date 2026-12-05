# Los Primos Music Android — derivação InnerTune

## Linhagem e origem

- Projeto original: https://github.com/z-huang/InnerTune
- Branch-base: dev
- Remote de origem: upstream (somente leitura)
- Fork de trabalho: joaojesusricardo-collab/los-primos-music-android.
- Branch ativa: claude/compassionate-euler-7ldhrq
- Namespace Kotlin: `com.losprimos.music`
- ApplicationId: `com.losprimos.music` (debug: `com.losprimos.music.debug`)

> **Codinome de trabalho.** O nome final da marca ainda não foi definido.
> Toda a cadeia de rebrand (strings, ícone, cores, splash, updater) já está
> isolada e documentada em README.md, de forma que a definição final seja
> uma mudança pontual, não um replace global.

## Ambiente

- VPS: Ubuntu 24.04, apenas para orquestração.
- GitHub CLI: /opt/data/bin/gh, com checksum validado.
- Configuração persistente: /opt/data/home/.config/gh
- Autorização: device flow pelo Hermes (Telegram). Nunca enviar PATs pelo canal.
- Compilação: GitHub Actions em runner hospedado.

## Build

- Java: 17
- Android Gradle Plugin: 8.6.0
- Kotlin: 2.0.10
- Min SDK: **27 (Android 8.1 Oreo MR1)**
- Target / Compile SDK: 35 (Android 15)
- Flavor inicial: `foss`
- Tarefa: `./gradlew --no-daemon --stacktrace assembleFossDebug`
- Saída: `app/build/outputs/apk/foss/debug/*.apk`
- Workflow: `.github/workflows/build-foss-apk.yml`
- Artefato: `innertune-foss-debug-apk` (renomear quando a identidade for finalizada)
- Retenção: 14 dias

## Compatibilidade

Min SDK foi elevado de 24 para 27 para alinhar com a instrução explícita de
"compatível a partir do Android 8.1". Implicações:

- Cobertura estimada do Play ≥ 95% dos dispositivos ativos em 2026.
- Funciona sem fallback para APIs Oreo+ (notification channels, adaptive icons nativos, foreground service tipado, SplashScreen compat).
- Material You dinâmico só ativa em API 31+; abaixo disso o app usa `SchemeTonalSpot` a partir de `DefaultThemeColor` (`#BE2D33`).

## Refatorações visuais aplicadas

1. **Namespace Kotlin**: `com.zionhuang.music` → `com.losprimos.music` em todas as sources (main/foss/full/debug).
2. **Theme Compose**: `InnerTuneTheme` → `LosPrimosTheme`.
3. **Theme XML**: `Theme.InnerTune` → `Theme.LosPrimos` + `Theme.LosPrimos.Starting` (SplashScreen compat).
4. **Dark mode nativo em XML**: criado `values-night/styles.xml` e `values-night/colors.xml` — elimina o flash branco pré-Compose.
5. **Cor semente**: `#4285F4` (Google Blue) → `#BE2D33` (deep red neutro, independe de qualquer nome final).
6. **Launcher**: fundo `#FFFFFF` → `#BE2D33`, foreground re-colorido para branco.
7. **Splash screen**: implementado com `androidx.core:core-splashscreen` 1.0.1 + `installSplashScreen()` em `MainActivity.onCreate`.
8. **Window background**: deixou de ser `#ffffff` hardcoded e virou `@color/window_background` (theme-aware).
9. **About screen**: título agora usa `stringResource(R.string.app_name)` e inclui atribuição GPL ao upstream.
10. **Updater**: aponta para o fork (`joaojesusricardo-collab/los-primos-music-android.`).
11. **Discord RPC**: "Listening to InnerTune" → "Listening to Los Primos Music".
12. **Versão**: resetada para `1.0.0-alpha01` (versionCode 1).

## Licença e distribuição

Origem declara GPL-3.0. `LICENSE`, avisos de copyright e crédito ao autor
original foram preservados no About screen. Antes de distribuir binário:

1. Disponibilizar o código-fonte correspondente publicamente.
2. Configurar keystore próprio em `signingConfigs.release` (via GitHub Secrets).
3. Criar workflow `build-foss-release.yml` assinado.
4. Checar que a flavor `foss` continua sem Firebase/ML Kit (requisito F-Droid).

## Identidade visual aplicada

Logo oficial importada do repositório iOS (`joaojesusricardo-collab/los-primos-music-ios`,
`Resources/Assets.xcassets/LosPrimosLogo.imageset/los_primos_logo.png`) e usada como
fonte para toda a paleta:

| Token | Light | Dark |
|---|---|---|
| `brand_gold` (seed Material 3) | `#D4A017` | `#F5C542` |
| `brand_wine` (acento) | `#5A1A1E` | `#8B1A1E` |
| `brand_black` (bar/background) | `#0D0D0D` | `#0D0D0D` |
| `splash_background` | `#0D0D0D` | `#0D0D0D` |
| `window_background` | `#FFF8E7` (creme quente) | `#0D0D0D` |

Assets gerados (script em `scratchpad/gen_icons.py`):

- `drawable-nodpi/launcher_foreground.png` (432×432, logo centralizado com safe zone 66dp)
- `drawable-nodpi/splash_logo.png` (512×512 para o SplashScreen API)
- `mipmap-{mdpi…xxxhdpi}/ic_launcher.png` + `ic_launcher_round.png` (48/72/96/144/192 px, fundo `#0D0D0D`)
- `.webp` originais do upstream removidos

## Melhorias aplicadas nesta iteração

- **Tipografia custom** (`Typography.kt`) — escala Material 3 Expressive com headlines SemiBold e displays com negative letter-spacing.
- **Splash logo refinado** — vetor com 3 anéis concêntricos tonal-translucent + spindle vermelho.
- **CI**: `setup-java@v4 → v5`, cache-read-only quando não é `dev`, artefato renomeado `los-primos-music-foss-debug-apk`.
- **Gradle**: `kotlinOptions` → `compilerOptions` no root, `buildDir` → `layout.buildDirectory` (elimina 2 warnings de deprecation).
- **Jetifier desabilitado** (`android.enableJetifier=false`) — speedup ~20% no build sem perda funcional.
- **Material3** `1.3.0-rc01 → 1.3.0` (release estável).

## Redesign premium (v5)

Spec: `docs/superpowers/specs/2026-12-05-premium-redesign-design.md`.

| Área | Implementação |
|---|---|
| Paleta | Meia-noite & Platina (`MidnightDark/LightColorScheme` em `ui/theme/Theme.kt`); tema por capa da música agora é opt-in |
| Tipografia | Manrope (OFL, `res/font/manrope.ttf`, variável) em toda a escala tipográfica |
| Navegação | 3 abas — Início · Buscar (`explore`) · Biblioteca (`library`) — em `PremiumNavigationBar` flutuante |
| Biblioteca | `LibraryScreen` com chips (Músicas/Artistas/Álbuns/Playlists), filtro persistido em `LibraryFilterKey` |
| Buscar | `ExploreScreen`: cards (lançamentos, humor, histórico, stats, conta) + buscas recentes |
| Início | Header da marca + hero card (1ª quick pick) ou card de boas-vindas |
| Player | Mini player em pílula flutuante, halo radial, botão play com glow |
| Compat | Shortcuts/aba padrão antigos (Músicas/Álbuns/Playlists) abrem Biblioteca com o filtro certo |

Desvio da spec: chip "Tudo" da Biblioteca não implementado (ver próximos passos).

## Controle de acesso por convite (v6)

Spec: `docs/superpowers/specs/2026-12-05-invite-access-design.md`. Serviço: repositório
`joaojesusricardo-collab/los-primos-access` (Next.js na Vercel + Supabase), painel em
`https://los-primos-access.vercel.app`.

| Peça | Onde |
|---|---|
| Cliente HTTP | `access/AccessApi.kt` (OkHttp, JSON manual via kotlinx `JsonObject`, timeout 15 s) |
| Estado/persistência | `access/AccessRepository.kt` + chaves `AccessTokenKey`, `AccessStatusKey`, `AccessExpiresAtKey`, `AccessLastValidatedKey`, `AccessDeniedReasonKey`, `InstallIdKey` |
| Tela | `ui/screens/access/AccessGateScreen.kt` (`AccessGateHost` envolve todo o conteúdo em `MainActivity`) |
| Reprodução | `MusicService` recusa `playQueue/playNext/addToQueue` e para o player quando o estado vira `Denied` |
| Revalidação | ao abrir (se há token) e a cada 24 h via `AccessValidationWorker` (WorkManager + Hilt) |
| URL da API | `BuildConfig.ACCESS_API_URL` (`app/build.gradle.kts`) |

Regras: sem token → gate (sem carência para instalações antigas); offline tolerado por
7 dias desde a última validação; vencimento decidido só pelo servidor; `blocked/expired/revoked`
limpam o token e mostram a razão no gate.

Testes: `./gradlew :app:testFossDebugUnitTest` (MockWebServer + DataStore em arquivo temporário).
Fluxo manual: criar convite no painel → instalar APK → digitar código → bloquear no painel →
reabrir app → gate "Seu acesso foi bloqueado".

## Próximas customizações

1. Definir nome e identidade visual finais.
2. Substituir `applicationId` se o nome final diferir de "los primos".
3. Atualizar ícone adaptativo com a marca final.
4. Traduzir strings "InnerTune" remanescentes nas ~35 locales (`values-*`) — pendente de execução (classifier bloqueou sweep em massa).
5. Configurar assinatura de release e versionamento.
6. Validar MediaBrowserService no Desktop Head Unit.
7. Adicionar Glance widget com capa + controle play/pause.
8. Onboarding (3 screens: boas-vindas, permissão de notificação, YT login opcional).
9. Quick Settings tile (play/pause).
10. Lyrics UX "karaokê" (linha ativa display large, tap-to-seek).
11. Crash reporting FOSS-friendly (Sentry / ACRA).
