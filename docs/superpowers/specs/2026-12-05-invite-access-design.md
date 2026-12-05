# Controle de acesso por convite — Los Primos Music

Data: 2026-12-05
Repositórios: `joaojesusricardo-collab/los-primos-music-android.` (app) e
`joaojesusricardo-collab/los-primos-access` (novo: painel + API)

## Intenção e porquê

O app é de uso particular, distribuído por APK fora das lojas. O dono quer
decidir **quem** usa e **até quando**: ninguém entra sem um código de
convite, e cada acesso pode ser bloqueado, estendido ou encerrado depois,
a partir de um painel web.

## Metas

- Tela de acesso antes do app: só passa quem digitar um código de convite válido.
- Painel web (só o dono) para: criar convites com validade e limite de usos,
  ver quem ativou (aparelhos), bloquear/desbloquear, estender/encerrar a
  validade de um acesso, ver último uso.
- Revogação vale na próxima verificação do app (abertura ou a cada 24 h em uso).
- Funcionar offline por até 7 dias após a última verificação bem-sucedida.

## Não-metas

- Vários administradores, perfis ou permissões.
- Pagamento/assinatura.
- Proteção contra engenharia reversa do APK (uso entre conhecidos).
- App iOS nesta fase (a API fica pronta para ele).

## Anti-metas

- Travar quem já tem acesso por uma queda momentânea de rede.
- Vazar chave do banco dentro do APK.
- Painel acessível sem login.

## Restrições

- **Vercel** (time `brjricardo`) para o painel + API; **Supabase** para banco e
  login do admin (decisão do usuário).
- App Android em Compose; o gate entra em `MainActivity` antes do `NavHost`.
- Repositório novo e privado no GitHub do usuário.

## Abordagens consideradas

- **A. App fala direto com o Supabase** (chave anônima no APK + RLS + funções
  SQL). Menos peças, mas lógica espalhada em SQL e chave pública no APK.
- **B. App fala só com a API Next.js na Vercel; Supabase atrás** *(escolhida)*.
  Um projeto, um deploy; segredos no servidor; regras em TypeScript num lugar só;
  revogação decidida no servidor a cada verificação.
- **C. Supabase Edge Functions** para a API e Vercel só para o painel. Dois
  deploys e dois lugares de código.

## Decisões de produto (do usuário)

- Gestão completa: validade do convite, limite de usos, validade do acesso de
  cada aparelho, bloqueio e desbloqueio.
- Stack Vercel + Supabase, repositório novo no GitHub.

## Design

### Modelo de dados (Postgres/Supabase)

| Tabela | Campos principais |
|---|---|
| `invites` | `id`, `code` (único, 8 chars, formato `XXXX-XXXX`), `label`, `max_uses` (null = ilimitado), `uses`, `expires_at` (até quando o convite pode ser resgatado; null = sem prazo), `access_days` (validade concedida a cada aparelho ao resgatar; null = sem prazo), `status` (`active`/`disabled`), `created_at` |
| `devices` | `id`, `invite_id`, `install_id` (gerado pelo app, único), `device_name`, `model`, `android_version`, `app_version`, `status` (`active`/`blocked`), `access_expires_at` (null = sem prazo), `token_version`, `last_seen_at`, `created_at` |
| `access_events` | `id`, `device_id`, `type` (`redeem`/`validate_ok`/`validate_denied`/`blocked`/`unblocked`/`extended`), `detail`, `ip`, `created_at` |

RLS ligado em todas as tabelas, sem políticas: só a chave service role (servidor) lê e escreve.

### API (Next.js Route Handlers, Vercel)

- `POST /api/v1/redeem` — `{code, install_id, device_name, model, android_version, app_version}` →
  `{token, device_id, access_expires_at}`. Erros: `invalid_code`, `invite_expired`,
  `invite_exhausted`, `invite_disabled`. Mesmo `install_id` repetindo o mesmo código
  devolve o aparelho existente (reinstalação não consome uso).
- `POST /api/v1/validate` — `Authorization: Bearer <token>`, `{app_version}` →
  `{status: active|blocked|expired|revoked, access_expires_at, server_time}`.
  Atualiza `last_seen_at`.
- Token: JWT HS256 (`ACCESS_TOKEN_SECRET`), payload `{sub: device_id, v: token_version}`,
  sem expiração própria: a validade é sempre decidida no servidor. Bloquear um aparelho
  incrementa `token_version` → token antigo vira `revoked`.
- Limite de tentativas: 10 resgates falhos por `install_id`/hora (contagem em `access_events`).

### Painel (Next.js App Router, Tailwind, mesma paleta Meia-noite & Platina)

- `/login`: e-mail + senha via Supabase Auth; só e-mails em `ADMIN_EMAILS` passam.
- `/`: resumo (convites ativos, aparelhos ativos, bloqueados, vencendo em 7 dias).
- `/invites`: lista + "Novo convite" (etiqueta, validade do convite, limite de usos,
  validade do acesso em dias); botão copiar código e "enviar no WhatsApp"
  (texto pronto com o código); desativar convite.
- `/invites/[id]`: aparelhos daquele convite.
- `/devices`: todos os aparelhos; bloquear/desbloquear, estender validade
  (+30/+90 dias ou data), encerrar agora, renomear; último acesso.

### App Android

- Novo `AccessGateScreen` exibido em `MainActivity` enquanto o estado local não é
  `GRANTED`. Visual premium: logo, "Acesso por convite", campo com máscara
  `XXXX-XXXX`, botão "Entrar", mensagem de erro específica por código.
- Estado em DataStore: `AccessTokenKey`, `AccessStatusKey`, `AccessExpiresAtKey`,
  `AccessLastValidatedKey`, `InstallIdKey`.
- Na abertura: se há token, mostra o app imediatamente e valida em segundo plano;
  resposta `blocked/expired/revoked` → limpa token, para a reprodução e volta ao gate
  com a mensagem. Sem rede: segue liberado se a última validação boa tem < 7 dias;
  passado isso, gate com "conecte-se para confirmar seu acesso".
- Em uso contínuo, revalida a cada 24 h.
- URL da API em `BuildConfig.ACCESS_API_URL`.

### Infra

- Supabase: **novo projeto** `los-primos-access` na org existente, região `sa-east-1`
  (minha escolha, para isolar do projeto que já existe lá; se o plano não permitir
  um segundo projeto, uso um schema `access` no projeto atual).
- Vercel: projeto `los-primos-access` ligado ao repositório; variáveis
  `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `NEXT_PUBLIC_SUPABASE_URL`,
  `NEXT_PUBLIC_SUPABASE_ANON_KEY`, `ACCESS_TOKEN_SECRET`, `ADMIN_EMAILS`.
- Usuário admin criado no Supabase Auth com o e-mail do dono; senha definida por
  ele no primeiro acesso (link de redefinição).

## Decisões do builder após revisão

- **Bloqueio não invalida o token.** `validate` responde `blocked`; o app volta ao
  gate com a mensagem. Desbloquear no painel libera na próxima verificação sem
  redigitar código. "Remover aparelho" incrementa `token_version` → `revoked`.
- **Código novo em aparelho já cadastrado** (mesmo `install_id`): renova o acesso
  (novo `invite_id`, novo `access_expires_at`, status volta a `active` se estava
  `expired`); não passa por cima de `blocked`.
- **Gate fora da Activity**: `MusicService` consulta um `AccessRepository` antes de
  iniciar reprodução (notificação, Android Auto, botões de mídia) e dispara a
  revalidação de 24 h; resposta negativa para a reprodução e limpa a fila.
- **Transição de instalações existentes** (decisão do usuário: opção A, sem
  carência): a versão com gate exige código de todos, inclusive de quem já tinha o
  APK. Ordem de entrega: painel + convites primeiro, APK depois.

## O que fica a cargo do builder

- Biblioteca de JWT e de UI no Next.js; estrutura de pastas.
- Formato exato das mensagens de erro no app e no painel.
- Como gerar `install_id` (UUID persistido no DataStore é suficiente).
- Testes: unitários da lógica de resgate/validação na API; o app é validado manualmente.
