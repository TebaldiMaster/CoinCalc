🌐 [English](../CHANGELOG.md) | **Português (Brasil)** | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Português - Brasil)

Todas as alterações relevantes do **CoinCalc** serão documentadas neste arquivo.

O formato segue o padrão [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
e este projeto adere ao [Versionamento Semântico (SemVer)](https://semver.org/spec/v2.0.0.html).

## [0.5.1] - 2026-12-16

### Features Implementadas
- **Todas as Plataformas:**
  - **Novos Prazos no Gráfico (`15d`, `3m`, `6m`):** Adicionados **15 dias**, **Trimestre (`3m`)** e **Semestre (`6m`)** em todos os provedores compatíveis e nos 6 idiomas (`1h → 24h → Semana → 15 dias → Mês → Trimestre → Semestre → Ano → Década → 15a → 20a → 30a → Customizado`).
  - **Ícone Unificado de Gráficos e Painel Retrátil `?` Ajuda:** Substituído o botão de texto *"Simples / Avançado"* pelo **ícone de gráfico** do Android com tooltip *"Exibir gráficos"* (renomeando *"Avançado"* para **Gráficos** nos 6 idiomas) e adicionado botão **`?` Ajuda** entre Gráficos e Configurações abrindo um painel retrátil de **Atalhos** logo abaixo. *(Tutoriais interativos mantidos no roadmap.)*
- **Desktop:**
  - **Linux (GTK 4) e Windows / macOS (Flutter Desktop):**
    - Adicionados atalhos de teclado desktop `Ctrl+G` (alternar Gráficos) e `Ctrl+H` (alternar `?` Ajuda).
    - Removido o botão da calculadora do cabeçalho superior e posicionado o ícone **dentro** do campo focado (`Manual` por padrão abre ao clicar no ícone interno ou `Ctrl+T`; `Automático` abre ao focar e retrai ao clicar fora), com botão **`Recolher ↑`** abaixo do teclado.

### Melhorias e Experiência de Uso (UX)
- **Todas as Plataformas:**
  - **Padrão Inicial `Ano` e Comportamento Unificado da Calculadora:** Alterado o prazo padrão na primeira execução de `Semana` para **`Ano` (`year`)** e unificada a opção **Comportamento da calculadora** em **Configurações → Geral → Comportamento do App** no Desktop e Mobile.
  - **Reorganização de Geral & Aparência e Rótulos Claros:** Dividida a aba **Geral** em **Comportamento do App**, **Fontes de cotação e gráficos** (*Fuentes de cotización y gráficos* em ES / *Sources and Charts* em EN) e **Atualizações e diagnóstico**; dividida a aba **Aparência** em **Comportamento de Exibição** (*Idioma → Formato de Data → Formato de Hora → Modo de Exibição Padrão → Exibição de Moedas → Casas Decimais → Zoom da Interface %*) e **Cores e temas** (separando os rótulos duplicados *"Cor personalizada"* em **Cor de destaque personalizada** e **Cor da fonte personalizada**).
  - **Padronização de Changelogs nos 6 Idiomas:** Alinhados todos os 5 Changelogs traduzidos (`pt_BR`, `es`, `de`, `fr`, `ja`) 1:1 à estrutura do inglês (`coincalc-linux-changelog-standard`) e localizado o visualizador de Changelog do Android Kotlin nos 6 idiomas.
- **Desktop:**
  - **Linux (GTK 4) e Windows / macOS (Flutter):** Removida a barra web de idiomas (`🌐 [...]`) e a sintaxe crua de links relativos Markdown dentro do visualizador offline no app.

### Correções de Bugs
- **Todas as Plataformas:**
  - **Precisão do Limite de 30 Anos no Yahoo (`30y`):** Removido `30y` sem suporte do **Yahoo Finance** e **Yahoo Cripto** (cujos dados iniciam apenas em nov/2003), mantendo `30 anos` esmaecido e desabilitado no Yahoo/Wise (Opção B).

### Performance
- **Todas as Plataformas:**
  - **Fatiamento Real de 30 Anos na BCB PTAX (`30y`):** Consultas históricas da **BCB PTAX** divididas em janelas de até `10` anos com `$select=cotacaoVenda,dataHoraCotacao`, mantendo cada resposta abaixo de `2 MB` e entregando os **30 anos reais (1996–2026)**.

## [0.5.0] - 2026-12-16

### Features Implementadas
- **Todas as Plataformas:**
  - **Períodos Longos (`15a`, `20a`, `30a`) e Tempo Customizado:** Adicionados **15 anos**, **20 anos**, **30 anos** e **Tempo customizado** no Yahoo Finance, Yahoo Cripto, Frankfurter (desde 1999), BCB PTAX (`$top=15000`), Bank of Canada e Binance, preservando gráficos na Wise e mantendo prazos indisponíveis esmaecidos e desabilitados no menu (Opção B).
  - **Troca Manual/Automática de Fonte nos Gráficos e Dropdown Inteligente:** Adicionada em **Configurações → Geral** a opção **Troca automática de fonte nos gráficos** (**Manual** padrão); sem histórico no modo Manual, o gráfico sonda fontes gratuitas e mostra um dropdown opaco apenas com fontes disponíveis (preservando configurações de cotação e imposto da Wise).
  - **Formatação Global de Data e Hora por Idioma:** Horários de status, eixo X/tooltips do gráfico, seletores de data e logs adaptam-se dinamicamente ao idioma ativo e às novas opções em **Aparência** (**Formato de Data**: `Auto`, `Europeu DD/MM/AAAA`, `Americano MM/DD/AAAA`; **Formato de Hora**: `Auto`, `24 horas`, `12 horas AM/PM`).
- **Desktop:**
  - **Linux (GTK 4), Windows e macOS (Flutter):** Campos digitáveis com barras `/` desenhadas (`DD/MM/AAAA` / `MM/DD/AAAA`) sincronizados com popover de calendário embutido.
- **Mobile:**
  - **Android (Kotlin) e iOS (Flutter):** Seletores nativos de data do sistema para escolha de intervalo personalizado.

### Melhorias e Experiência de Uso (UX)
- **Todas as Plataformas:**
  - **Validação Estrita de Datas e Ordem na Aparência:** Inverter `Data Início < Data Término` exibe aviso vermelho em linha com borda fina adaptado ao tema; restringido `auto_fallback_source` apenas à conversão numérica; movida **Exibição das moedas** para **1ª opção** em **Configurações → Aparência** no GTK 4, Flutter e Android Kotlin.

## [0.4.4.1] - 2026-12-15 (Android)

### Melhorias e Experiência de Uso (UX)
- **Mobile:**
  - **Android (Kotlin):** Redesenho dos botões do pop-up **Sobre** (`Site oficial`, `GitHub`, `Flathub` e retrátil `Outras plataformas`) em caixas arredondadas unidas estilo Libadwaita/Zorin (`16.dp` externo / `6.dp` interno, espaçamento `3.dp`) com superfície contrastada (`#242A38` escuro / `#E7ECF5` claro). *(Linux e iOS permanecem na `0.4.4`; Windows e macOS na `0.4.3.2`.)*

### Correções de Bugs
- **Mobile:**
  - **Android (Kotlin):** Aplicado `opaqueSurface` em todos os tokens `surfaceContainer*` do tema Glass e `containerColor` opaco (`tonalElevation = 0.dp`) em todos os 9 menus `DropdownMenu` do Android (período do gráfico, fonte no topo e menus de Configurações), mantendo os cards com transparência Glass.

## [0.4.4] - 2026-12-15 (Linux, Android e iOS)

### Features Implementadas
- **Desktop:**
  - **Linux (GTK 4):** Adicionada a opção **Manter contraste automático** em **Aparência** (ativada por padrão), adaptando automaticamente cards, bordas de campos/botões, textos secundários e contraste de leitura (`WCAG >= 4.2:1`) em fundos claros ou escuros personalizados.
- **Mobile:**
  - **Android (Kotlin):** Adicionada a opção **Manter contraste automático** em **Aparência** (ativada por padrão) garantindo contraste `WCAG >= 4.2:1` em fundos Glass ou personalizados.

### Melhorias e Experiência de Uso (UX)
- **Desktop:**
  - **Linux (GTK 4):** Changelog renderizado com títulos, negrito/itálico, código inline, listas e links via Pango, visualizador da Licença em `Gtk.TextView` sem seleção prévia automática e remoção do fundo azul de realce ao clicar em **Outras plataformas** no Sobre.
- **Mobile:**
  - **Android (Kotlin) e iOS (Flutter):** Seta do botão **Recolher** abaixo da calculadora ajustada para apontar para cima (`↑`). *(Releases isoladas `v0.4.4` para Linux, Android e iOS; Windows e macOS seguem na `0.4.3.2`.)*

### Correções de Bugs
- **Mobile:**
  - **Android (Kotlin):** Restaurado o pop-up modal **Sobre** (`AlertDialog` igual à Licença e Changelog) utilizando PNG raster `R.drawable.ic_launcher_fg`, eliminando o crash do Compose com ícone adaptativo XML.

## [0.4.3.2] - 2026-12-15

### Features Implementadas
- **Todas as Plataformas:**
  - **Notificação de Versão Atualizada:** Exibida confirmação explícita informando o número da versão atual quando o aplicativo já está atualizado.
- **Mobile:**
  - **Android (Kotlin) e iOS (Flutter):** Adicionado botão inferior **Recolher** na calculadora interna, recolhimento automático ao tocar fora dos campos e página interna **Sobre** com seta voltar (`←`) na barra superior junto dos links de Site, GitHub, Flathub e Outras plataformas retrátil.

### Melhorias e Experiência de Uso (UX)
- **Todas as Plataformas:**
  - **Tradução Clara de Fonte de Cotação (PT-BR e ES):** Ajustado `auto_fallback` para **"Trocar fonte de cotação automaticamente"** (Português) e **"Cambiar fuente de cotización automáticamente"** (Espanhol), evitando confusão com cor da fonte (Francês mantido).
  - **Resiliência na Verificação de Atualizações:** Fallback direto por redirecionamento web das GitHub Releases contra erros falsos por limite da API.
- **Desktop:**
  - **Windows e macOS (Flutter):** Atualizado `buildTheme` para que cores de fonte personalizadas tinjam também ícones e rótulos secundários.
- **Mobile:**
  - **Android (Kotlin):** Propagado `LocalContentColor` no `Scaffold` e superfícies translúcidas para que a seta (`⇄`), *"Com imposto (Wise)"* e ícones sigam a cor do tema/fonte, além de painéis de Configurações **100% opacos**.
  - **iOS (Flutter):** Ícones e rótulos secundários tingidos pela cor de fonte personalizada via `buildTheme`.

### Correções de Bugs
- **Desktop:**
  - **Linux (GTK 4):** Swap (`⇄`) agora atualiza automaticamente o gráfico no Modo Avançado.
  - **Windows e macOS (Flutter):** Corrigido `getPairRate()` e swap (`⇄`) para preservar o valor superior, trocar escalas, recalcular campos inferiores na hora e atualizar tarifas da Wise.
- **Mobile:**
  - **Android (Kotlin) e iOS (Flutter):** Corrigido `getPairRate()` e swap (`⇄`) para manter o valor superior fixo, trocar escalas, recalcular imediatamente e atualizar tarifas da Wise.

## [0.4.3.1] - 2026-12-15

### Features Implementadas
- **Todas as Plataformas:**
  - **Site Oficial e Menu Dinâmico «Outras plataformas» no Sobre:** Adicionado link clicável para o **Site oficial** (`https://tebaldimaster.github.io/CoinCalc/`) acima do GitHub e substituído o item `Mobile` por menu retrátil **Outras plataformas** exibindo apenas os sistemas distintos da build atual com link direto para a página de downloads.

### Melhorias e Experiência de Uso (UX)
- **Desktop:**
  - **Linux (GTK 4):** Adicionada margem inferior extra e redimensionamento dinâmico automático da janela Sobre ao expandir/recolher **Outras plataformas**.

## [0.4.3] - 2026-12-15

### Features Implementadas
- **Todas as Plataformas:**
  - **Ícone Unificado, Formato `Sigla — Nome` e Fundo Personalizável:** Renderizado [`assets/coincalc.svg`](../assets/coincalc.svg) para `.png`, `.ico` e `mipmap-*` adaptativos em **Linux**, **Windows**, **macOS**, **Android** e **iOS**; exibição padrão alterada para **`Sigla — Nome`** configurável em **Aparência** (*Apenas sigla*, *Sigla e nome*, *Apenas nome*), junto de **Cor de fundo** (`Auto / Personalizada`).
  - **Pop-up Inicial de Atualização e Recuperação de Erros:** Alerta ao abrir (**Atualizar agora**, **Lembrar mais tarde**, **Cancelar**), banner nas Configurações (**atual → nova**, resumo e **Ver mudanças**) e recuperação caso falhe (**Reportar erro**, **Tentar novamente**).
- **Desktop:**
  - **Windows e macOS (Flutter):** Adicionado histórico completo (`bcb`, `boc`, `kraken`, `yahoo_crypto`) e tooltips interativos nos gráficos Flutter.
- **Mobile:**
  - **Android (Kotlin):**
    - Novo tema escuro **Glass** padrão inspirado no Semifusa Android Player com orbes luminosos, cards translúcidos e Configurações em abas (**Geral**, **Aparência**, **Ajuda**).
    - Implementado **Modo Avançado + gráficos históricos em `Canvas`** (tooltip ao arrastar, `Mín`/`Máx`/`Var %`, prazos não suportados desabilitados), 28 fiduciárias + 13 criptos com busca, troca (`⇄`), cópias, taxa unitária, cache offline, logs e fontes (`Yahoo`, `AwesomeAPI`, `BCB`, `BoC`, `Kraken`).
    - Opção mobile em **Aparência** (**Calculadora interna** bloqueando teclado do sistema abaixo do campo focado vs. **Teclado numérico com símbolos**), bordas visíveis nos botões de moeda e atualização guiada por permissões de fontes desconhecidas + instalador `.apk`.
  - **iOS (Flutter):** Opção mobile em **Aparência** (**Calculadora interna** vs. **Teclado numérico com símbolos**), bordas visíveis nos seletores de moeda, gráficos históricos (`bcb`/`boc`/`kraken`/`yahoo_crypto`) com tooltip interativo e pop-up tutorial guiado de sideload.

### Melhorias e Experiência de Uso (UX)
- **Todas as Plataformas:**
  - **Botão `+` Apenas Fiduciário:** Adicionar nova moeda pelo `+` nunca insere criptomoeda automaticamente e substitui moedas fiduciárias não calculáveis por uma compatível.

### Segurança e Privacidade
- **Todas as Plataformas:**
  - **Hardening OWASP:** Logs privados `0o600` (removido `/tmp`), validação estrita `#RRGGBB`, limites de recursão/expoente na AST, HTTPS estrito com guarda de redirecionamento e teto de `2 MB`, e sanitização CRLF em `reply_email`.
- **Mobile:**
  - **Android (Kotlin):** Ofuscação R8, `allowBackup="false"`, `usesCleartextTraffic="false"` e `network_security_config.xml`.

### Documentação e CI/CD
- **Todas as Plataformas, Site e CI:** Criado rastreador `MISSING_FEATURES.md` e reforçado o upload de binários nas Releases do GitHub Actions com retentativas.

## [0.4.2] - 2026-12-14

### Features Implementadas
- **Desktop:**
  - **Linux (GTK 4) e Windows / macOS (Flutter):** Implementado histórico OHLC da **Kraken** (`day`, `week`, `month`, `year`) e período **`Hora (1h)`** nos gráficos.
  - **Linux (GTK 4):** Adicionados especificação interna de Core Features, captura visual automatizada via Xvfb ([`tests/capture_screenshots.py`](../tests/capture_screenshots.py)) e skill `coincalc-verify`.

### Correções de Bugs
- **Todas as Plataformas:**
  - **Correção da Wise para Valores Pequenos e Exibição do Imposto:** Retentativa por moeda com `1000.0` em `fetch_wise_rates` abaixo do mínimo da API sem acionar `auto_fallback_source` indevidamente; linha dedicada de dedução **"Com imposto"** exibindo **valor deduzido e porcentagem** (`-simbolo valor (-pct%)`); correção de precedência lógica em `fetch_combined_rates` ao validar fiduciária + cripto.
- **Desktop:**
  - **Linux (GTK 4) e Windows / macOS (Flutter):**
    - Corrigido histórico da **CoinGecko** e **Binance** para pares **Fiduciária → Cripto** por inversão automática, **Yahoo Finance (Crypto)** em pares sem USD via ponte `{CRYPTO}-USD` + `USD{FIAT}=X`, e fallback de gráficos quando `auto_fallback_source` está ligado (ex.: `PEARL -> BRL`).
    - **`Dia (24h)`** com `range=2d` e cortes de `1h`/`24h` ancorados no último dado disponível para evitar `CC-HIST-002` fora do pregão forex; alinhamento cripto-cripto, sanitização Cairo contra `NaN`/`<=0` e proteção de tipos em Binance/Kraken/CoinGecko.
    - Falhas de histórico abrem diálogo próprio `CC-HIST-002` mantendo cotações vivas; disponibilidade dos prazos sincronizada ao abrir menu e trocar fontes sem oscilações; troca Cripto → Fiduciária gerando par igual (`USD → USD`) volta para Modo Simples sem `CC-HIST-002`.
  - **Linux (GTK 4):** Eliminado loop infinito de layout/RAM no GTK 4 (`ScrolledWindow`/`Revealer`/`DrawingArea` com `NEVER`, elipse no rótulo unitário, recolhimento imediato e altura proporcional ao zoom) e garantido expandir/retrair suave tanto na Calculadora (`Ctrl+T`) quanto no Modo Avançado (`Ctrl+M`).

## [0.4.1] - 2026-12-14

### Features Implementadas
- **Todas as Plataformas:**
  - **Changelog no App e Menu Ajuda Unificado (`Configurações → Ajuda`):** Adicionado **Changelog** nos 6 idiomas, **Sobre** clicável e todos os itens de Ajuda agrupados em lista única (**Sobre**, **Atalhos**, **Enviar feedback**, **Verificar atualizações**, **Licença**, **Changelog**).
  - **Preferências Separadas de Atualização e Troca Automática de Fonte (`Configurações → Geral`):** Separado *Verificar atualizações automaticamente* de *Atualizar automaticamente* (desabilitado até ativar a verificação) e ativada por padrão a opção `auto_fallback_source` para alternar fontes compatíveis (ex.: CoinGecko para `PEARL`).
- **Desktop:**
  - **Linux (GTK 4) e Windows / macOS (Flutter):** Agrupamento do switch `[Fiduciária | Cripto]` junto do dropdown de fonte dentro de uma pílula única arredondada (`window.py` e `home_screen.dart`).
- **Mobile:**
  - **Android (Kotlin):** Lançamento inicial do porte nativo **Android Kotlin + Jetpack Compose / Material You** com cores dinâmicas do sistema, pílula `[Fiduciária | Cripto] + Fonte`, 2–4 moedas, escalas, avaliador matemático e envio `mailto:`.

### Correções de Bugs
- **Todas as Plataformas:** Troca de moedas sincroniza automaticamente a aba da fonte (`Fiduciária` / `Cripto`), limpa escalas antigas, recalcula na hora e abre `CC-SRC-003` / `CC-NET-001` se não houver cotação.

### Documentação e CI/CD
- **Mobile, Site e CI:** Criado workflow `.github/workflows/build-android-kotlin.yml` para geração automática do APK.

## [0.4.0] - 2026-12-14

### Features Implementadas
- **Desktop:**
  - **Linux (GTK 4) e Windows (Flutter):**
    - **Criptomoedas e Stablecoins:** Adicionadas 12 criptomoedas e stablecoins consolidadas (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) + **Pearl (`PEARL`)**, fontes simultâneas (**CoinGecko**, **Binance**, **Kraken**, **Yahoo Finance Crypto**), switch **Fiduciária | Cripto** por coluna e seletor de subunidades (`sat`, `Gwei`, `lamport`, `litoshi`).
    - **Zoom e Escala Dinâmica:** `Ctrl + Scroll` (`75%`, `90%`, `100%`, `115%`, `130%`, `150%`), `Ctrl+0`, controle percentual em **Aparência**, entrada em **Atalhos**, escala automática ao maximizar/redimensionar e fonte maior (+4–5 pt) na prévia da expressão matemática.

## [0.3.1] - 2026-12-14

### Features Implementadas
- **Desktop:**
  - **Linux (GTK 4) e Windows (Flutter):** Renomeado para **Banco Central do Brasil (PTAX)**, adicionado **Bank of Canada** (`boc`) via Valet API (`Semana`, `Mês`, `Ano`, `Década`), transformado **Tebaldi** em link clicável para `https://github.com/TebaldiMaster` e incluídos espaços de links no **Sobre** (GitHub, Flathub e Mobile).

### Correções de Bugs
- **Desktop:**
  - **Linux (GTK 4) e Windows (Flutter):** Alternar **Com imposto** na Wise mantém a 1ª moeda fixa e recalcula apenas os campos 2 a N.

## [0.3.0] - 2026-12-14

### Features Implementadas
- **Todas as Plataformas:** Adicionada licença MIT ([LICENSE](../LICENSE)), visualizador da **Licença** em **Configurações → Ajuda** e aviso explícito de **Privacidade** (zero telemetria automática; reporte manual opcional).
- **Desktop (Windows) e Mobile (Android e iOS):** Lançado aplicativo multiplataforma **Flutter** (`flutter_app/`, Material 3) com paridade completa: 2–4 moedas responsivas, edição bidirecional, 6 fontes (incluindo Wise com imposto), calculadora, gráficos `fl_chart`, 6 idiomas, cache offline, reporte `mailto:` e sistema de logs.

### Melhorias e Experiência de Uso (UX)
- **Desktop:**
  - **Linux (GTK 4) e Windows:** Atualizado `coincalc/logger.py` para usar `tempfile.gettempdir()` multiplataforma.

### Documentação e CI/CD
- **Todas as Plataformas, Site e CI:** Criados READMEs multilíngues (`docs/README.*.md`), Changelogs multilíngues (`docs/CHANGELOG.*.md`) e workflows `.github/workflows/build-windows.yml` e `.github/workflows/build-flutter.yml`.

## [0.2.0] - 2026-12-14

### Features Implementadas
- **Desktop:**
  - **Linux (GTK 4):**
    - **Diagnóstico e Reporte de Erros:** Códigos estruturados (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`), botão **Reportar erro** com campo opcional de e-mail para resposta e rascunho automático `mailto:36236888+TebaldiMaster@users.noreply.github.com` contendo sistema, fontes/moedas e logs da sessão.
    - **Logs Temporários e Persistentes:** Logger de sessão (`/tmp/coincalc-session.log` + ring buffer em memória) com captura de crash (`sys.excepthook` e `threading.excepthook`) e opção **Salvar logs após encerrar** (`persist_logs`) em `data/coincalc.log`.
    - **Feedback, Atualizador (`updater.py`), Traduções e Testes:** Formulário **Enviar feedback** (`mailto:`), **Verificar atualizações** (GitHub Releases, `.deb` e Flathub `/.flatpak-info`), opção **Atualizar automaticamente**, tradução completa nos 6 idiomas e testes unitários.

## [0.1.0] - 2026-12-14

### Features Implementadas
- **Desktop:**
  - **Linux (GTK 4 + Libadwaita):**
    - **Interface Nativa Zorin OS / GNOME:** Janela Adwaita com busca ao iniciar, atualização manual (`Ctrl+R`), cache offline JSON com indicador e data/hora, 2–4 colunas com busca, bandeiras, troca adjacente (`⇄`), taxa unitária e cópia de valor/resumo em 1 clique.
    - **Provedores de Câmbio:** **Wise** (com simulação de tarifa + IOF), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)** e **Open ExchangeRate-API**.
    - **Calculadora, Gráficos e Configurações:** Avaliador matemático seguro (`+`, `-`, `*`, `/`, `()`, `%`) + teclado retrátil (`Ctrl+T`); **Modo Simples** e **Modo Avançado** (`Ctrl+M`, gráficos Cairo Dia/Semana/Mês/Ano/Década com Mín/Máx/Var % e tooltips); **Configurações** (`Ctrl+,` / `Ctrl+S`: 2–10 casas, 6 idiomas, temas Sistema/Claro/Escuro, cor de destaque/fonte, Sobre e Atalhos); ícone vetorial (`coincalc.svg`) e atalhos `.desktop`.
