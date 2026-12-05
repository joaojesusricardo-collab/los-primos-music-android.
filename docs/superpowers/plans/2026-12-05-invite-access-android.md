# Invite Access Gate (Android) — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** O app só abre para quem resgatou um código de convite válido; revalida o acesso no servidor e bloqueia (inclusive a reprodução) quando o painel revoga.

**Architecture:** `AccessRepository` (singleton Hilt) guarda estado no DataStore e fala com a API via OkHttp + kotlinx.serialization. `MainActivity` mostra `AccessGateScreen` enquanto `accessState != Granted`; `MusicService` consulta o mesmo repositório antes de tocar. Revalidação em background com `WorkManager` a cada 24 h.

**Tech Stack:** Kotlin, Compose M3, Hilt, DataStore, OkHttp 4 (já no projeto), kotlinx.serialization (já no projeto), WorkManager (`androidx.work:work-runtime-ktx` 2.9.1 + `androidx.hilt:hilt-work`), JUnit4 + MockWebServer para o repositório.

**Spec:** `docs/superpowers/specs/2026-12-05-invite-access-design.md`

## Global Constraints

- Opção A: sem carência; qualquer instalação sem token cai no gate.
- Grace offline: 7 dias desde `AccessLastValidatedKey`; passado isso, gate com mensagem "Conecte-se à internet para confirmar seu acesso".
- Revalidação: em cada abertura (assíncrona, sem bloquear UI se há token) e a cada 24 h (WorkManager, rede obrigatória).
- `ACCESS_API_URL` em `BuildConfig` (debug e release apontam para produção na Vercel).
- `install_id`: UUID v4 gerado uma vez e salvo em `InstallIdKey`.
- Textos pt-BR (default `values/` em inglês + `values-pt-rBR`). Mensagens do gate por código de erro:
  `invalid_code` → "Código inválido", `invite_expired` → "Este convite expirou", `invite_exhausted` → "Este convite já foi usado", `invite_disabled` → "Este convite foi desativado", `device_blocked` → "Este aparelho foi bloqueado", `rate_limited` → "Muitas tentativas. Tente em 1 hora", rede → "Sem conexão. Tente novamente".
- Estados do gate ao voltar: `blocked` → "Seu acesso foi bloqueado", `expired` → "Seu acesso venceu", `revoked` → "Este aparelho foi removido".

## Review Focus

1. Erro 5xx ou timeout no `validate` não pode derrubar quem já tinha acesso (trata como offline) → teste em Task 2.
2. Resposta `blocked` durante reprodução em segundo plano para a música e limpa a fila → teste manual em Task 4.
3. Rotação de tela/recriação da Activity durante o resgate não perde o campo nem dispara dois resgates → `rememberSaveable` + estado no ViewModel, verificação manual em Task 3.
4. Relógio do aparelho adiantado/atrasado não deve causar `expired` local: a decisão de vencimento é sempre do servidor; o app só compara `server_time` recebido → teste em Task 2.
5. Shortcut/intent de busca (ACTION_SEARCH) com app sem acesso deve cair no gate, não na busca → verificação manual em Task 3.

---

### Task 1: Cliente HTTP e modelos da API

**Files:**
- Create: `app/src/main/java/com/losprimos/music/access/AccessApi.kt`, `access/AccessModels.kt`
- Modify: `app/build.gradle.kts` (`buildConfigField("String","ACCESS_API_URL","\"https://los-primos-access.vercel.app\"")`, deps WorkManager)
- Test: `app/src/test/java/com/losprimos/music/access/AccessApiTest.kt` (MockWebServer; adicionar `testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")`)

**Interfaces:**
- Produces: `@Serializable data class RedeemRequest(code, install_id, device_name, model, android_version, app_version)`, `RedeemResponse(token, device_id, access_expires_at: String?)`, `ValidateResponse(status, access_expires_at: String?, server_time)`, `ApiError(error, message)`; `sealed class AccessResult<out T> { Success(value), Failure(code: String, message: String, httpStatus: Int), Network(cause: Throwable) }`; `class AccessApi(baseUrl: String, client: OkHttpClient) { suspend fun redeem(req): AccessResult<RedeemResponse>; suspend fun validate(token: String, appVersion: String): AccessResult<ValidateResponse> }`.

- [ ] **Step 1:** Testes: 200 do redeem → `Success` com token; 404 `{error:"invalid_code"}` → `Failure("invalid_code", …, 404)`; 503 → `Failure("server_error", …, 503)`; socket fechado → `Network`.
- [ ] **Step 2:** `./gradlew :app:testFossDebugUnitTest --tests '*AccessApiTest*'` → FAIL. Implementar (`Dispatchers.IO`, timeouts 15 s). → PASS. Commit `feat(access): api client`.

### Task 2: AccessRepository e estado

**Files:**
- Create: `access/AccessRepository.kt`, `access/AccessState.kt`
- Modify: `constants/PreferenceKeys.kt` (`AccessTokenKey`, `AccessStatusKey`, `AccessExpiresAtKey`, `AccessLastValidatedKey`, `AccessDeniedReasonKey`, `InstallIdKey`), `di/AppModule.kt` (prover `AccessApi` e `AccessRepository` singleton)
- Test: `app/src/test/.../AccessRepositoryTest.kt` (DataStore em arquivo temporário + `AccessApi` fake)

**Interfaces:**
- Produces: `sealed class AccessState { object Loading; object Granted; data class Denied(reason: String?) }` com `reason` ∈ {`none`, `blocked`, `expired`, `revoked`, `offline_grace_expired`}; `class AccessRepository(dataStore, api, clock: () -> Long) { val state: StateFlow<AccessState>; suspend fun redeem(code: String, deviceInfo: DeviceInfo): AccessResult<Unit>; suspend fun validateNow(appVersion: String): AccessState; fun hasToken(): Boolean; suspend fun clear(reason: String) }`; `data class DeviceInfo(deviceName, model, androidVersion, appVersion)`.

- [ ] **Step 1:** Testes: sem token → `Denied(none)`; redeem Success salva token/expiração/lastValidated e estado vira `Granted`; validate `active` atualiza `lastValidated`; `blocked`/`expired`/`revoked` limpam token e viram `Denied(reason)`; `Network` ou `Failure(server_error,5xx)` com lastValidated há 2 dias → continua `Granted`; com lastValidated há 8 dias → `Denied(offline_grace_expired)` mantendo o token; `expired` só vem do servidor (expiração local no passado com servidor `active` → `Granted`).
- [ ] **Step 2:** Rodar → FAIL. Implementar. → PASS. Commit `feat(access): repository and state`.

### Task 3: Tela de acesso e integração na MainActivity

**Files:**
- Create: `ui/screens/access/AccessGateScreen.kt`, `ui/screens/access/AccessGateViewModel.kt`
- Modify: `MainActivity.kt` (envolver o conteúdo: `when (accessState) { Loading -> splash escuro; Denied -> AccessGateScreen; Granted -> conteúdo atual }`; `LaunchedEffect(Unit) { repository.validateNow(...) }` se `hasToken()`), `res/values/strings.xml`, `res/values-pt-rBR/strings.xml`, `res/values-es/strings.xml`

**Interfaces:**
- Consumes: `AccessRepository.state`, `redeem`, `validateNow`.
- Produces: `AccessGateScreen(viewModel = hiltViewModel())`; ViewModel com `uiState: StateFlow<GateUiState(code: String, loading: Boolean, error: String?)>`, `onCodeChange(raw)` (mantém só `A-Z0-9`, uppercase, máx. 8, exibe `XXXX-XXXX`), `submit()`.

- [ ] **Step 1:** Teste de ViewModel (`AccessGateViewModelTest`): `onCodeChange("ab-cd1 2x")` → `code == "ABCD12X"`; `submit()` com 7 chars → erro "Código incompleto" sem chamar repo; falha `invalid_code` → mensagem mapeada; sucesso → `loading=false`, `error=null`.
- [ ] **Step 2:** Rodar → FAIL. Implementar. → PASS.
- [ ] **Step 3:** UI: fundo `background`, logo 96 dp, título "Acesso por convite" (`headlineMedium`), subtítulo muted, `OutlinedTextField` com `VisualTransformation` do hífen e teclado `Characters`, botão `Button` largo "Entrar" (loading = `CircularProgressIndicator`), texto de erro em `error`, rodapé "Peça seu código a quem te convidou". Mensagem de `Denied(reason)` em card acima do campo.
- [ ] **Step 4:** Integrar na `MainActivity` (dentro de `LosPrimosTheme`, antes do `Box` principal). Build CI verde. Verificação manual: app sem token → gate; ACTION_SEARCH → gate; código válido → entra; relançar → entra direto. Commit `feat(access): invite gate screen`.

### Task 4: Gate no serviço de mídia e revalidação periódica

**Files:**
- Create: `access/AccessValidationWorker.kt`
- Modify: `playback/MusicService.kt` (injetar `AccessRepository`; em `onCreate` observar `state`: ao virar `Denied` → `player.stop(); player.clearMediaItems()`; antes de `player.prepare()` em `playQueue`/intents de mídia, se `state.value !is Granted` → ignorar e `Toast`), `App.kt` (agendar `PeriodicWorkRequest` 24 h, `NetworkType.CONNECTED`, `ExistingPeriodicWorkPolicy.KEEP`), `AndroidManifest.xml` (provider do WorkManager com Hilt se necessário)

**Interfaces:**
- Consumes: `AccessRepository.state`, `validateNow`.
- Produces: `@HiltWorker class AccessValidationWorker : CoroutineWorker` → `Result.success()` sempre (resultado vai para o estado).

- [ ] **Step 1:** Teste do worker com `TestListenableWorkerBuilder` chamando repo fake: `doWork()` invoca `validateNow` uma vez.
- [ ] **Step 2:** Implementar worker, agendamento e gate no serviço. Build CI verde.
- [ ] **Step 3:** Manual: tocar música, bloquear no painel, forçar validação (reabrir app) → música para, gate "Seu acesso foi bloqueado"; desbloquear → reabrir → entra. Commit `feat(access): service gate and periodic validation`.

### Task 5: Entrega

- [ ] **Step 1:** `LOS_PRIMOS_ANDROID.md`: seção "Controle de acesso" (fluxo, chaves DataStore, URL da API, como testar).
- [ ] **Step 2:** Commit, push, CI, baixar APK `los-primos-music-v6-access.apk`, enviar ao usuário com os passos: criar convite no painel → instalar APK → digitar código.
