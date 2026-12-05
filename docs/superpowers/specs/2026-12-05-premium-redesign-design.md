# Redesign Premium — Los Primos Music

Data: 2026-12-05
Branch: `claude/compassionate-euler-7ldhrq`

## Intenção e porquê

Hoje o app, apesar do rebrand de cor/logo, mantém a estrutura idêntica à de
qualquer fork do InnerTune: 5 abas na bottom bar, telas densas, visual
funcional. O objetivo é fazer a pessoa sentir, ao abrir, que **não é só mais
um player de YouTube Music** — e sim um app **premium e minimalista**: menos
lugares para ir, cada tela mais encorpada e bonita, com identidade visual
coesa.

## Metas

- Reduzir a navegação principal de **5 abas para 3**: Início · Buscar · Biblioteca.
- Consolidar Músicas/Artistas/Álbuns/Playlists numa **única Biblioteca** com chips de filtro.
- Dar à Busca **aba própria** (hoje é só barra no topo).
- Aplicar tratamento visual premium: hero no Início, nav/mini player flutuantes, player full-bleed com halo.
- Paleta **Meia-noite & Platina** (azul-noite profundo + prata fria) como identidade de cor.
- Tipografia: **Cinzel** (serifada, ecoa o logo) só em títulos grandes; **Inter** no corpo.

## Não-metas

- Não trocar o backend de extração (innertube) — já corrigido via rotação de clientVersion.
- Não implementar onboarding, widget, QS tile, Android Auto nesta fase (ficam para depois).
- Não mexer em assinatura de release.
- Não alterar os módulos biblioteca (innertube/kugou/lrclib/kizzy).

## Anti-metas (o que seria fracasso mesmo "funcionando")

- Esconder a Busca atrás de ícone (ação primária em app de música precisa estar visível).
- Quebrar deep links / shortcuts existentes que apontam para rotas antigas.
- Deixar o APK sem compilar entre fases.
- Perder funcionalidade das 4 telas de biblioteca ao consolidá-las.

## Restrições

- Jetpack Compose + Material 3, Navigation Compose. minSdk 27.
- A bottom bar hoje é `NavigationBar` em `MainActivity.kt`; as rotas vêm de
  `Screens.kt` (`MainScreens = [Home, Songs, Artists, Albums, Playlists]`).
- Existem shortcuts (`xml-v25/shortcuts.xml`) e intent actions
  (`com.losprimos.music.action.SONGS/ALBUMS/PLAYLISTS`) que abrem rotas atuais —
  precisam continuar funcionando (redirecionar para Biblioteca com o filtro certo).

## Decisões tomadas (minhas chamadas, a confirmar)

- **Tema**: dark por padrão **respeitando o sistema** (não forçado).
- **Hero** no Início: mantido.
- **Cinzel**: só em títulos grandes (brand, section headers, título do player); corpo em Inter.
- **Paleta Meia-noite & Platina** (escolha do usuário):
  - Dark: bg `#0A0D14`, surface `#12161F`/`#1A2130`/`#232C40`, on `#EAEEF4`, muted `#8A93A3`, line `#242C3A`, accent `#AEB9C9`, accent-bright `#D7DEE8`, deep `#2A3C5C`.
  - Light: bg `#F2F5FA`, surfaces creme-azulados, accent `#3A4A66`.

## Abordagens consideradas

- **A (escolhida)**: 3 abas (Início/Buscar/Biblioteca) + Biblioteca com chips.
  Mais trabalho (consolidar 4 telas), mas é o layout premium real.
- **B**: 2 abas (Início/Biblioteca), Busca como ícone. Descartada: esconde a busca.
- **C**: manter 5 abas, só reskin. Descartada: não entrega o "menos abas".

## Fases de implementação (cada fase deixa o APK compilável)

### Fase 1 — Tema & tipografia (base visual, baixo risco)
- Trocar `DefaultThemeColor` e o esquema para a paleta Meia-noite & Platina.
- Ajustar `Typography.kt`: Cinzel via `res/font/` (downloadable ou bundled) só
  nos estilos `display*`/`headline*`; Inter (ou default) no resto.
- Resultado: app atual com a cara nova de cor/tipo, 5 abas ainda.

### Fase 2 — Navegação 3 abas
- `Screens.kt`: `MainScreens = [Home, Search, Library]`. Novas rotas `search`
  (aba) e `library`.
- `MainActivity.kt`: NavigationBar com 3 itens; estilo flutuante (cantos
  arredondados, inset, sombra).
- Manter as rotas antigas (`songs`, `artists`, `albums`, `playlists`) como
  destinos navegáveis diretos (para shortcuts/intents), mas fora da bottom bar.

### Fase 3 — Tela Biblioteca consolidada
- Novo `LibraryScreen` com `FilterChip` row (Tudo/Músicas/Artistas/Álbuns/
  Playlists) reaproveitando os ViewModels e composables de item existentes.
- "Tudo" mostra atalhos (Curtidas, Baixadas) + itens recentes mesclados.

### Fase 4 — Aba Buscar
- `SearchScreen` dedicada: barra + buscas recentes + grid de gêneros, caindo
  no fluxo de resultados online existente (`OnlineSearchResult`).

### Fase 5 — Tratamento premium
- Hero card no Início.
- Nav + mini player flutuantes.
- Player full-bleed: halo radial, slider com gradiente, botão central com glow.

## O que fica a cargo do builder

- Estratégia exata de persistência do filtro selecionado na Biblioteca
  (DataStore vs rememberSaveable) — escolha do builder.
- Fonte Cinzel: bundle no APK (`res/font/cinzel_*.ttf`) vs downloadable fonts —
  builder decide pelo tradeoff tamanho/offline (recomendo bundlar os pesos
  usados para funcionar offline).
- Animações de transição entre abas e do player — seguir Material 3 motion.
