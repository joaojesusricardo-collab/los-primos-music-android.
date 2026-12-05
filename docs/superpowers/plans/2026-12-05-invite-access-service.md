# Invite Access Service (painel + API) — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Serviço `los-primos-access` na Vercel: API de resgate/validação de convites para o app e painel admin para gerir convites e aparelhos, com dados no Supabase.

**Architecture:** Next.js 15 (App Router, TypeScript) num repositório novo. Route Handlers em `app/api/v1/*` usam o cliente Supabase com service role (server only) e emitem JWT HS256 para os aparelhos. Painel em `app/(admin)/*` protegido por Supabase Auth (e-mail/senha) + allowlist `ADMIN_EMAILS`. Toda regra de negócio em `lib/access/*.ts`, testada com Vitest sem banco (repositório injetado).

**Tech Stack:** Next.js 15, React 19, TypeScript, Tailwind CSS 4, `@supabase/supabase-js` 2, `@supabase/ssr`, `jose` (JWT), `zod`, Vitest. Node 20. npm.

**Spec:** `docs/superpowers/specs/2026-12-05-invite-access-design.md` (repo Android; cópia em `docs/spec.md` no repo novo).

## Global Constraints

- Repositório privado `joaojesusricardo-collab/los-primos-access`, branch `main`.
- Código de convite: 8 caracteres do alfabeto `ABCDEFGHJKMNPQRSTUVWXYZ23456789` (sem 0/O/1/I/L), exibido `XXXX-XXXX`, aceito sem hífen e sem distinção de caixa.
- Erros da API em JSON `{ "error": "<code>", "message": "<pt-BR>" }` com HTTP 400/401/403/404/429.
- Códigos de erro do `redeem`: `invalid_code`, `invite_expired`, `invite_exhausted`, `invite_disabled`, `device_blocked`, `rate_limited`.
- Status do `validate`: `active | blocked | expired | revoked`.
- Limite: 10 resgates falhos por `install_id` por hora → `rate_limited` (429).
- Offline/grace e revalidação de 24 h são regras do app, não deste serviço.
- Segredos só em variáveis de ambiente do servidor; nada com prefixo `NEXT_PUBLIC_` além de URL e chave anônima do Supabase.
- Textos do painel e mensagens em pt-BR. Paleta Meia-noite & Platina: bg `#0A0D14`, surface `#12161F`/`#1A2130`, texto `#EAEEF4`, muted `#8A93A3`, accent `#AEB9C9`, deep `#2A3C5C`.

## Review Focus

1. Código digitado com hífen, minúsculas ou espaços (`"abcd-efgh "`) deve resgatar igual a `ABCDEFGH` → teste em Task 3.
2. Reinstalação: mesmo `install_id` + mesmo código não consome novo uso nem cria segundo aparelho → teste em Task 3.
3. Aparelho `blocked` tentando código novo continua bloqueado (não burla) → teste em Task 3.
4. `access_expires_at` no passado deve responder `expired` mesmo com token válido → teste em Task 4.
5. Login no painel com e-mail fora de `ADMIN_EMAILS` deve ser recusado mesmo com conta Supabase válida → teste em Task 6.

---

### Task 1: Repositório, scaffold Next.js e infra

**Files:**
- Create: repo `los-primos-access` (Next.js scaffold), `docs/spec.md`, `README.md`, `.env.example`, `vitest.config.ts`
- Infra: projeto Supabase `los-primos-access` (org `vpqfnfovddjpbxrpnmme`, região `sa-east-1`); projeto Vercel `los-primos-access` (team `team_WG2ccCHXuFpaiiF109JAAWwM`) ligado ao repo.

**Interfaces:**
- Produces: variáveis `NEXT_PUBLIC_SUPABASE_URL`, `NEXT_PUBLIC_SUPABASE_ANON_KEY`, `SUPABASE_SERVICE_ROLE_KEY`, `ACCESS_TOKEN_SECRET`, `ADMIN_EMAILS` na Vercel; `lib/env.ts` exportando `env` tipado (zod) com essas chaves.

- [ ] **Step 1:** `gh api user/repos -f name=los-primos-access -F private=true`; `add_repo` com push; clonar em `/home/user/los-primos-access`.
- [ ] **Step 2:** `npx create-next-app@latest . --ts --tailwind --app --src-dir=false --eslint --no-import-alias` (sem turbopack flags extras); adicionar `vitest`, `jose`, `zod`, `@supabase/supabase-js`, `@supabase/ssr`.
- [ ] **Step 3:** Copiar o spec para `docs/spec.md`; escrever `.env.example` com as 5 variáveis; `lib/env.ts` com `z.object` e `ACCESS_TOKEN_SECRET: z.string().min(32)`.
- [ ] **Step 4:** `npm run build` passa; `npx vitest run` passa (0 testes). Commit `chore: scaffold next.js app`. Push `main`.
- [ ] **Step 5:** Supabase `create_project`; aguardar `ACTIVE_HEALTHY`; `get_project_url` + `get_publishable_keys` (anon/publishable).
- [ ] **Step 6:** Vercel `create_git_project` (repo, teamId); `create_project_env` com `NEXT_PUBLIC_SUPABASE_URL`, `NEXT_PUBLIC_SUPABASE_ANON_KEY` (plain), `ACCESS_TOKEN_SECRET` (gerado com `openssl rand -hex 32`, sensitive), `ADMIN_EMAILS` (e-mail do dono, plain), `SUPABASE_SERVICE_ROLE_KEY` (placeholder `PENDING`, sensitive — o usuário troca no painel da Vercel).
- [ ] **Step 7:** Verificar deploy em `get_deployment`/`list_deployments` = READY (página padrão).

### Task 2: Schema do banco

**Files:**
- Create: `supabase/migrations/0001_access.sql` (também aplicado via `apply_migration`), `lib/db/types.ts`

**Interfaces:**
- Produces: tabelas `invites`, `devices`, `access_events` conforme spec; tipos TS `Invite`, `Device`, `AccessEvent`, enums `InviteStatus = 'active'|'disabled'`, `DeviceStatus = 'active'|'blocked'`, `EventType = 'redeem'|'validate_ok'|'validate_denied'|'blocked'|'unblocked'|'extended'|'removed'`.

- [ ] **Step 1:** Escrever a migração: `create extension if not exists pgcrypto`; `invites(id uuid pk default gen_random_uuid(), code text unique not null, label text not null default '', max_uses int, uses int not null default 0, expires_at timestamptz, access_days int, status text not null default 'active' check (status in ('active','disabled')), created_at timestamptz not null default now())`; `devices(id uuid pk, invite_id uuid references invites(id), install_id text unique not null, device_name text not null default '', model text not null default '', android_version text not null default '', app_version text not null default '', status text not null default 'active' check (status in ('active','blocked')), access_expires_at timestamptz, token_version int not null default 1, last_seen_at timestamptz, created_at timestamptz not null default now())`; `access_events(id bigserial pk, device_id uuid references devices(id) on delete cascade, install_id text, type text not null, detail text, ip text, created_at timestamptz not null default now())`; índices em `devices(invite_id)`, `access_events(install_id, created_at)`; `alter table ... enable row level security` nas três (sem políticas).
- [ ] **Step 2:** `apply_migration(project_id, "access_schema", sql)`; `list_tables` mostra as 3 tabelas com RLS on.
- [ ] **Step 3:** `lib/db/types.ts` com os tipos acima. Commit `feat(db): access schema`.

### Task 3: Lógica de resgate (`redeem`) com testes

**Files:**
- Create: `lib/access/codes.ts`, `lib/access/repo.ts` (interface), `lib/access/redeem.ts`, `lib/access/errors.ts`
- Test: `tests/codes.test.ts`, `tests/redeem.test.ts` (repositório em memória `tests/fakeRepo.ts`)

**Interfaces:**
- Produces:
  - `normalizeCode(input: string): string` (remove não-alfanuméricos, uppercase) e `formatCode(code: string): string` (`XXXX-XXXX`), `generateCode(): string` (8 chars do alfabeto permitido, `crypto.getRandomValues`).
  - `interface AccessRepo { findInviteByCode(code): Promise<Invite|null>; findDeviceByInstallId(id): Promise<Device|null>; findDeviceById(id): Promise<Device|null>; createDevice(d: NewDevice): Promise<Device>; updateDevice(id, patch: Partial<Device>): Promise<Device>; incrementInviteUses(inviteId): Promise<void>; countFailedRedeems(installId, sinceIso): Promise<number>; logEvent(e: NewEvent): Promise<void>; }`
  - `class AccessError extends Error { constructor(public code: string, public status: number, message: string) }`
  - `redeem(repo: AccessRepo, input: RedeemInput, now: Date): Promise<{ device: Device; accessExpiresAt: string|null }>` com `RedeemInput = { code, install_id, device_name, model, android_version, app_version, ip? }`.

- [ ] **Step 1:** Testes de `codes.test.ts`: `normalizeCode(" abcd-efgh ") === "ABCDEFGH"`; `formatCode("ABCDEFGH") === "ABCD-EFGH"`; `generateCode()` tem 8 chars todos no alfabeto e 100 chamadas não repetem.
- [ ] **Step 2:** Rodar → FAIL (módulo inexistente). Implementar `codes.ts`. Rodar → PASS.
- [ ] **Step 3:** Testes de `redeem.test.ts` com `FakeRepo`:
  - código inexistente → `AccessError('invalid_code', 404)`;
  - `expires_at` passado → `invite_expired` (410→ usar 400);
  - `uses >= max_uses` → `invite_exhausted`;
  - `status='disabled'` → `invite_disabled`;
  - sucesso cria device com `access_expires_at = now + access_days` (ou null) e `uses` incrementa;
  - mesmo `install_id` + mesmo código → devolve device existente, `uses` não muda;
  - mesmo `install_id` + código novo válido → device atualizado (`invite_id`, `access_expires_at`), `uses` do novo convite incrementa;
  - device `blocked` + qualquer código → `device_blocked` (403), sem alteração;
  - 10 falhas na última hora → `rate_limited` (429) antes de consultar o código;
  - cada falha registra evento `validate_denied`/`redeem` conforme o caso (sucesso: `redeem`).
- [ ] **Step 4:** Rodar → FAIL. Implementar `errors.ts`, `repo.ts`, `redeem.ts`. Rodar → PASS. Commit `feat(access): redeem logic`.

### Task 4: Tokens e validação (`validate`)

**Files:**
- Create: `lib/access/token.ts`, `lib/access/validate.ts`
- Test: `tests/token.test.ts`, `tests/validate.test.ts`

**Interfaces:**
- Produces: `signDeviceToken(secret: string, deviceId: string, tokenVersion: number): Promise<string>`; `verifyDeviceToken(secret, token): Promise<{ sub: string; v: number } | null>`; `validate(repo, input: { token: string; app_version: string; ip?: string }, secret: string, now: Date): Promise<{ status: 'active'|'blocked'|'expired'|'revoked'; access_expires_at: string|null; server_time: string }>`.

- [ ] **Step 1:** `token.test.ts`: roundtrip sign/verify devolve `{sub, v}`; token alterado → `null`; segredo diferente → `null`.
- [ ] **Step 2:** Rodar → FAIL. Implementar com `jose` (`SignJWT`, alg HS256, sem `exp`). Rodar → PASS.
- [ ] **Step 3:** `validate.test.ts`: token inválido → `revoked`; device inexistente → `revoked`; `v !== token_version` → `revoked`; `status='blocked'` → `blocked`; `access_expires_at < now` → `expired`; caso bom → `active`, `last_seen_at` e `app_version` atualizados, evento `validate_ok`; casos negativos registram `validate_denied`.
- [ ] **Step 4:** Rodar → FAIL. Implementar. Rodar → PASS. Commit `feat(access): device tokens and validate`.

### Task 5: Repositório Supabase e rotas da API

**Files:**
- Create: `lib/db/supabaseAdmin.ts`, `lib/access/supabaseRepo.ts`, `app/api/v1/redeem/route.ts`, `app/api/v1/validate/route.ts`, `app/api/v1/health/route.ts`
- Test: `tests/routes.test.ts` (chama os handlers com `Request` e repo fake via injeção `createHandlers(repo, secret)`)

**Interfaces:**
- Consumes: `redeem`, `validate`, `AccessRepo`, `env`.
- Produces: `createSupabaseRepo(client: SupabaseClient): AccessRepo`; `POST /api/v1/redeem` body validado com zod → 200 `{ token, device_id, access_expires_at }`; `POST /api/v1/validate` com `Authorization: Bearer` → 200 `{ status, access_expires_at, server_time }` (401 se sem header); `GET /api/v1/health` → `{ ok: true }`.

- [ ] **Step 1:** `routes.test.ts`: body inválido → 400 `invalid_request`; `AccessError` vira `{error, message}` com o status do erro; sucesso devolve token verificável com `verifyDeviceToken`; validate sem header → 401.
- [ ] **Step 2:** Rodar → FAIL. Implementar `lib/api/handlers.ts` com `createHandlers(repo, secret)` e as rotas delegando (repo = `createSupabaseRepo(supabaseAdmin)`); `supabaseAdmin` usa `SUPABASE_SERVICE_ROLE_KEY` com `auth: { persistSession: false }`. Rodar → PASS.
- [ ] **Step 3:** `npm run build`; commit `feat(api): redeem and validate routes`; push; `curl https://<deploy>/api/v1/health` → `{ok:true}`.

### Task 6: Autenticação do painel

**Files:**
- Create: `lib/supabase/server.ts`, `lib/supabase/client.ts`, `lib/auth/admin.ts`, `middleware.ts`, `app/login/page.tsx`, `app/login/actions.ts`
- Test: `tests/admin.test.ts`

**Interfaces:**
- Produces: `isAdminEmail(email: string|undefined, allowlist: string): boolean` (case-insensitive, separador vírgula); `requireAdmin(): Promise<{ email: string }>` (redirect `/login` se não logado; `/login?error=forbidden` se fora da lista); middleware protege tudo exceto `/login`, `/api/*`, `_next`, assets.

- [ ] **Step 1:** `admin.test.ts`: `isAdminEmail("Dono@X.com", "dono@x.com, outro@y.com") === true`; e-mail ausente → false; não listado → false.
- [ ] **Step 2:** Rodar → FAIL. Implementar. Rodar → PASS.
- [ ] **Step 3:** `/login`: formulário e-mail/senha com ações "Entrar" e "Criar conta" (signUp permitido; só e-mails da allowlist passam no `requireAdmin`). Layout escuro com a paleta. Commit `feat(admin): login with Supabase Auth`.
- [ ] **Step 4:** Deploy; abrir `/` redireciona para `/login`.

### Task 7: Painel — convites

**Files:**
- Create: `app/(admin)/layout.tsx` (sidebar: Resumo, Convites, Aparelhos, Sair), `app/(admin)/page.tsx`, `app/(admin)/invites/page.tsx`, `app/(admin)/invites/new/page.tsx`, `app/(admin)/invites/[id]/page.tsx`, `app/(admin)/invites/actions.ts`, `lib/access/admin.ts`, `components/ui/*` (Button, Card, Badge, Table, Input)
- Test: `tests/adminInvites.test.ts`

**Interfaces:**
- Produces em `lib/access/admin.ts`: `createInvite(repo, { label, expires_at?, max_uses?, access_days? }): Promise<Invite>` (gera código único, até 5 tentativas); `disableInvite(repo, id)`; `listInvites(repo)`; `summary(repo, now): { activeInvites, activeDevices, blockedDevices, expiringIn7Days }`; `whatsappShareUrl(code, appUrl?): string` (`https://wa.me/?text=` com mensagem pt-BR contendo `formatCode(code)`). `AccessRepo` ganha `createInvite`, `updateInvite`, `listInvites`, `listDevices(filter?)`, `getInvite`, `countForSummary`.

- [ ] **Step 1:** Testes: `createInvite` retorna código válido e `status='active'`; colisão de código tenta de novo; `summary` conta certo num repo fake com 2 convites/3 devices (1 blocked, 1 vencendo em 3 dias); `whatsappShareUrl` contém o código formatado codificado.
- [ ] **Step 2:** Rodar → FAIL. Implementar. Rodar → PASS.
- [ ] **Step 3:** Páginas: lista com código, etiqueta, usos/limite, validade, status, botões Copiar / WhatsApp / Desativar; formulário "Novo convite" (etiqueta, validade do convite [date], limite de usos [number], validade do acesso em dias [number, vazio = sem prazo]); detalhe do convite lista seus aparelhos. Resumo com 4 cards.
- [ ] **Step 4:** `npm run build`; commit `feat(admin): invites pages`; deploy; criar um convite real pelo painel.

### Task 8: Painel — aparelhos

**Files:**
- Create: `app/(admin)/devices/page.tsx`, `app/(admin)/devices/actions.ts`, `components/DeviceRow.tsx`
- Modify: `lib/access/admin.ts`
- Test: `tests/adminDevices.test.ts`

**Interfaces:**
- Produces: `blockDevice(repo, id)` (status blocked + evento), `unblockDevice(repo, id)`, `extendDevice(repo, id, { days?: number; until?: string }, now)` (base = max(now, access_expires_at)), `endDeviceAccess(repo, id, now)` (`access_expires_at = now`), `removeDevice(repo, id)` (`token_version + 1`, status blocked, evento `removed`), `renameDevice(repo, id, name)`.

- [ ] **Step 1:** Testes: extend +30 a partir de hoje quando vencido; +30 a partir do vencimento futuro quando ativo; `until` define data exata; `removeDevice` incrementa `token_version`; block/unblock alternam status e registram eventos.
- [ ] **Step 2:** Rodar → FAIL. Implementar. Rodar → PASS.
- [ ] **Step 3:** Página: tabela (nome, modelo, convite, status, validade, último acesso) com filtro Ativos/Bloqueados/Vencidos e ações Bloquear/Desbloquear, +30 dias, +90 dias, Até data…, Encerrar agora, Renomear, Remover (confirmação).
- [ ] **Step 4:** Build; commit `feat(admin): devices management`; deploy.

### Task 9: Verificação ponta a ponta e entrega

- [ ] **Step 1:** Com `SUPABASE_SERVICE_ROLE_KEY` real na Vercel (passo do usuário), `curl -X POST /api/v1/redeem` com um código criado no painel → 200 com token; `curl /api/v1/validate` com o token → `active`; bloquear no painel → `blocked`; desbloquear → `active`; remover → `revoked`.
- [ ] **Step 2:** `README.md`: variáveis, como rodar local, como criar o primeiro admin, fluxo de uso.
- [ ] **Step 3:** Commit `docs: readme`; push; registrar URL de produção para o app Android (`ACCESS_API_URL`).
