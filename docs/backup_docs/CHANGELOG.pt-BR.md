🌐 [English](../CHANGELOG.md) | **Português (Brasil)** | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Português - Brasil)

Todas as alterações relevantes do **CoinCalc** serão documentadas neste arquivo.

O formato segue o padrão [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
e este projeto adere ao [Versionamento Semântico (SemVer)](https://semver.org/spec/v2.0.0.html).

## [0.5.1] - 2026-12-16

### Corrigido & Adicionado (Todas as Plataformas: Linux GTK 4, Flutter e Android Kotlin)
- **Correção Real do Período de 30 Anos (`30y`):** Fatiamento das consultas históricas da **BCB PTAX** em janelas de até `10` anos com `$select=cotacaoVenda,dataHoraCotacao` mantendo cada resposta abaixo de `2 MB` e entregando os **30 anos reais (1996–2026)**; removido `30y` sem suporte de **Yahoo Finance** e **Yahoo Cripto** (cujos dados iniciam apenas em nov/2003), deixando `30 anos` corretamente esmaecido e desabilitado no Yahoo/Wise (Opção B).
- **Novos Prazos (`15d`, `3m`, `6m`) e Padrão Inicial `Ano`:** Adicionados **15 dias**, **Trimestre (`3m`)** e **Semestre (`6m`)** em todas as fontes compatíveis e 6 idiomas (`1h → 24h → Semana → 15 dias → Mês → Trimestre → Semestre → Ano → Década → 15a → 20a → 30a → Customizado`), alterando o padrão da primeira execução de `Semana` para **`Ano` (`year`)**.
- **Ícone Unificado de Gráficos (`Ctrl+G`) e Ajuda Retrátil (`?` / `Ctrl+H`):** Substituído o botão de texto *"Simples / Avançado"* no cabeçalho pelo **ícone de gráfico** com tooltip *"Exibir gráficos"* (`Ctrl+G` no Desktop; modo *"Avançado"* renomeado para **Gráficos** nos 6 idiomas); adicionado botão **`?` Ajuda** entre Gráficos e Configurações (`"Ajuda"` no hover, `Ctrl+H` no Desktop) abrindo painel retrátil com **Atalhos** logo abaixo. *(Tutoriais interativos na Ajuda previstos para a `v0.8.0`.)*
- **Comportamento da Calculadora Unificado e Ícone no Campo (Desktop):** Unificada a opção **Comportamento da calculadora** em **Configurações → Geral → Comportamento do App** no Desktop e Mobile; no Desktop (GTK 4 e Flutter Desktop), removido o botão da calculadora do cabeçalho superior, exibindo o ícone da calculadora **dentro do campo focado** (`Manual` por padrão abre ao clicar no ícone interno ou `Ctrl+T`; `Automático` abre ao focar e retrai ao clicar fora) e adicionado o botão **`Recolher ↑`** abaixo da calculadora.
- **Reorganização de Geral & Aparência e Rótulos Claros:** Dividida a aba **Geral** em **Comportamento do App**, **Fontes de cotação e gráficos** (*Fuentes de cotización y gráficos* em ES / *Sources and Charts* em EN) e **Atualizações e diagnóstico**; dividida a aba **Aparência** em **Comportamento de Exibição** (*Idioma → Formato de Data → Formato de Hora → Modo de Exibição Padrão → Exibição de Moedas → Casas Decimais → Zoom da Interface %*) e **Cores e temas** (corrigindo os rótulos duplicados *"Cor personalizada"* para **Cor de destaque personalizada** e **Cor da fonte personalizada**).
- **Padrão de Exibição do Changelog no Linux nos 6 Idiomas:** Definido o arquivo em inglês (`CHANGELOG.md`) como referência estrutural 1:1 (`coincalc-linux-changelog-standard`), removida a barra web `🌐 [...]` e links relativos crus no visualizador Linux GTK 4 (e Flutter), alinhados todos os 5 Changelogs traduzidos ao padrão do inglês e localizado o Changelog no aplicativo Android Kotlin nos 6 idiomas.

## [0.5.0] - 2026-12-16

### Adicionado & Melhorado (Todas as Plataformas: Linux GTK 4, Flutter e Android Kotlin)
- **Períodos Longos (`15 anos`, `20 anos`, `30 anos`) e Tempo Customizado:** Adicionados os prazos de longo alcance e intervalo personalizado no Yahoo Finance, Yahoo Cripto, Frankfurter (desde 1999), BCB PTAX (`$top=15000`), Bank of Canada e Binance, mantendo gráficos na Wise e exibindo períodos indisponíveis esmaecidos e desabilitados no menu (Opção B).
- **Seletores de Data por Plataforma & Validação Estrita:** No Desktop (Linux, Windows, macOS), campos digitáveis com barras `/` desenhadas na tela (`DD/MM/AAAA` / `MM/DD/AAAA`) sincronizados a um calendário embutido em popover; no Mobile (Android, iOS), seletores nativos de data do sistema sem digitação manual. Inverter `Data Início < Data Término` exibe aviso vermelho com borda fina adaptado ao tema.
- **Troca Manual/Automática de Fonte nos Gráficos & Dropdown Inteligente:** Adicionada em **Configurações → Geral** a opção **Troca automática de fonte nos gráficos** (**Manual** por padrão), restringindo a troca automática anterior às cotações numéricas. Sem histórico disponível no modo Manual, o gráfico sonda fontes gratuitas e exibe dropdown opaco apenas com fontes que têm gráfico disponível (preservando a Wise na conversão).
- **Formatação Global de Data e Hora:** Última atualização, eixo X, tooltips do gráfico, seletores e logs agora seguem automaticamente o idioma selecionado e as novas opções em **Aparência** (**Formato de data**: `Automático`, `Europeu`, `Americano`; **Formato de hora**: `Automático`, `24h`, `12h AM/PM`).
- **Ordem em Aparência:** **Exibição das moedas** movida para a **1ª opção** em **Configurações → Aparência** em todas as plataformas.

## [0.4.4.1] - 2026-12-15 (Android)

### Corrigido & Melhorado (Apenas Android Kotlin)
- **Menus Dropdown 100% Opacos em Todo o App:** Definido `opaqueSurface` em `surfaceContainer*` no tema Glass e `containerColor` explícito 100% opaco (`tonalElevation = 0.dp`) em todos os 9 menus `DropdownMenu` do Android (seletor de período do gráfico, seletor de fonte no topo e menus das Configurações), mantendo apenas os cartões translúcidos.
- **Botões do *Sobre* Arredondados Estilo Zorin / Libadwaita:** Repaginados os botões do pop-up **Sobre** (*Site oficial*, *GitHub*, *Flathub* e *Outras plataformas*) em caixinhas agrupadas, mais leves e arredondadas (`16.dp` nas pontas / `6.dp` internas, espaçamento `3.dp`), com fundo contrastado (`#242A38` no escuro / `#E7ECF5` no claro). *(Linux e iOS seguem na `0.4.4`; Windows e macOS na `0.4.3.2`.)*

## [0.4.4] - 2026-12-15

### Adicionado & Corrigido (Linux GTK 4, Android Kotlin e iOS)
- **Modo de Contraste Automático Adaptativo (Linux GTK 4 e Android):** Adicionada a opção **Manter contraste automático** em **Aparência** (ativada por padrão). Ao escolher cores de fundo ou fonte personalizadas, cartões, bordas, campos e textos se ajustam automaticamente para manter leitura clara.
- **Changelog em Markdown, Licença sem pré-seleção e Menu Sobre neutro (Linux GTK 4):** O histórico de versões agora renderiza títulos, listas com marcadores, **negrito**, `código` e links via Pango, a Licença abre sem texto pré-selecionado e o item retrátil **Outras plataformas** mantém a mesma paleta neutra dos demais itens no Sobre.
- **Pop-up Sobre sem crash no Android e seta ↑ de Recolher (Android e iOS):** Restaurado o **Sobre** no Android em formato pop-up (`AlertDialog`) usando o PNG rasterizado `R.drawable.ic_launcher_fg` (corrigindo o fechamento inesperado); alterada a seta do botão **Recolher** para apontar para cima (`↑`) no Android e no iOS *(Windows e macOS seguem estáveis na `v0.4.3.2`)*.

## [0.4.3.2] - 2026-12-15

### Corrigido & Melhorado (Todas as Plataformas)
- **Tradução clara de Fonte de Cotação (PT-BR e ES em GTK 4, Flutter e Android):** Alterado em português para **"Trocar fonte de cotação automaticamente"** e em espanhol para **"Cambiar fuente de cotización automáticamente"** para não confundir com *"Cor da fonte"* (francês mantido).
- **Cores dinâmicas de texto/ícones e Configurações 100% opaca (Android e Flutter):** Corrigida a propagação de `LocalContentColor` no Android para que a setinha `⇄`, *"Com imposto (Wise)"* e ícones sigam sempre a cor do tema/fonte (e `iconTheme`/`onSurface` no Flutter), com opacidade de **100%** nas Configurações do Android.
- **Recálculo ao clicar no Swap (`⇄`):** Corrigidos `getPairRate()` e a troca de moedas no Android e Flutter mantendo o valor superior fixo, trocando escalas e recalculando o campo inferior + tarifa Wise na hora; no GTK 4 Desktop também atualiza o gráfico no Modo Avançado.
- **Recolher teclado calculadora (Android e Flutter):** Adicionado botão **Recolher** abaixo da calculadora interna e toque no fundo fora dos cards para fechar.
- **Tela Sobre dedicada no aplicativo (Android e Flutter):** Substituído o pop-up compacto por uma página interna dedicada com seta de voltar (`←`).
- **Verificador de atualizações resiliente & aviso de última versão:** Adicionado fallback direto de redirecionamento do GitHub contra erro `403` da API e notificação clara exibindo a versão atual quando já estiver atualizado.

## [0.4.3.1] - 2026-12-15

### Adicionado & Melhorado
- **Links no Sobre & Menu Retrátil Dinâmico "Outras plataformas" (GTK 4, Flutter e Android Kotlin):**
  - Adicionado o link clicável do **Site oficial** (`https://tebaldimaster.github.io/CoinCalc/`) logo acima do GitHub, mantendo **Flathub** como está.
  - Substituído o item genérico `Mobile` por um menu retrátil **Outras plataformas** que exibe dinamicamente apenas os sistemas diferentes do atual (`Linux`, `Android`, `iOS`, `macOS`, `Windows`), cada um levando diretamente ao site oficial.
- **Espaçamento e Redimensionamento Dinâmico no Sobre (Desktop GTK 4):** Adicionada margem inferior maior para evitar que os itens encostem no rodapé da janela, com expansão e retração automática ao abrir/fechar o menu retrátil.

## [0.4.3] - 2026-12-15

### Adicionado
- **Ícone Unificado em Todas as Plataformas:** O ícone oficial do Desktop ([`assets/coincalc.svg`](../assets/coincalc.svg)) agora equipa **Android Kotlin**, **Flutter** (iOS, macOS, Windows) e **Windows GTK 4** (`.exe` / instalador).
- **Paridade Completa & Tema Glassmorphism no Android Kotlin:**
  - Novo tema padrão **Glass** (inspirado no Semifusa Android Player) com orbes suaves e cartões translúcidos, além de Configurações divididas em abas (**Geral**, **Aparência**, **Ajuda**).
  - Implementados **Modo Avançado + gráfico histórico interativo em `Canvas`** (tooltip ao toque, `Mín`/`Máx`/`Var %`), todas as 28 fiduciárias e 13 criptos com busca, cópia de valor/resumo, taxa unitária, cache offline, logs e fontes `Yahoo`, `AwesomeAPI`, `BCB`, `BoC` e `Kraken`.
- **Entrada Mobile & Borda nos Botões de Moeda (Android & iOS/Flutter):**
  - Nova opção exclusiva para portáteis em **Aparência**: **Calculadora interna (padrão)** (bloqueia o teclado do sistema e retrai/expande dinamicamente abaixo do campo focado) vs **Teclado numérico com símbolos**.
  - Botões seletores de moeda agora exibem borda nítida em temas escuros e Glass.
- **Formato `Sigla — Nome` & Cor de Fundo Personalizável (Todas as Plataformas):**
  - Padrão alterado para **Sigla — Nome** (`USD — Dólar Americano`), configurável em **Aparência** (*Apenas sigla*, *Sigla e nome*, *Apenas nome*), junto à **Cor de fundo** (`Automática / Personalizada`).
- **Fluxo Completo de Atualização & Guia Mobile:**
  - Pop-up inicial de atualização (**Atualizar agora**, **Lembrar mais tarde**, **Cancelar**), convite com `versão atual → nova` e **resumo de 1 frase + Ver mudanças** nas Configurações, alerta de falha na atualização automática (**Reportar erro / Tentar novamente**), guia de permissão APK no Android e tutorial de atualização no iOS.

### Alterado & Segurança
- **Botão `+` Apenas Fiduciário:** Nunca adiciona criptos automaticamente e substitui fiduciárias não calculáveis na fonte ativa.
- **Endurecimento OWASP:** Logs privados `0o600` (removido `/tmp/`), validação estrita `#RRGGBB` no CSS, limites de AST/profundidade/expoente na calculadora, HTTPS estrito com checagem de redirect e teto de 2 MB, sanitização de CR/LF no feedback, e Android com `allowBackup="false"`, `usesCleartextTraffic="false"`, `network_security_config.xml` e R8.
- **Paridade de Gráficos no Flutter & CI:** Adicionados históricos `bcb`/`boc`/`kraken`/`yahoo_crypto` + tooltips/estatísticas no Flutter, criado `MISSING_FEATURES.md` e adicionadas retentativas nos uploads de Release do GitHub Actions.

## [0.4.2] - 2026-12-14

### Corrigido
- **Gráficos Históricos de Criptomoedas (todas as 4 fontes cripto):**
  - Corrigido histórico na **CoinGecko** e **Binance** para pares **Fiduciária → Cripto** (`USD -> BTC`, `BRL -> PEARL`, etc.) por inversão automática.
  - Implementado histórico OHLC da **Kraken** (`Dia`, `Semana`, `Mês`, `Ano`).
  - Corrigido **Yahoo Finance (Crypto)** para pares fora do dólar (`BTC -> BRL`, `USD -> BTC`) combinando `{CRYPTO}-USD` com `USD{FIAT}=X`.
  - Aplicado fallback automático de fonte também no histórico quando `auto_fallback_source` está ativo (ex.: `PEARL -> BRL` usa CoinGecko).
- **Diferenciação de Erro do Gráfico vs. Cotação (`CC-HIST-002`):**
  - Falhas ao carregar o gráfico agora exibem erro específico `CC-HIST-002`, deixando claro que apenas o **histórico do gráfico** falhou e que os valores atuais das moedas continuam ativos.
- **Correção de Travamento de RAM e Redimensionamento da Janela (`window.py`, `chart.py`, `currency_column.py`):**
  - Eliminado o loop de oscilação de layout no GTK 4 entre `ScrolledWindow`, `Revealer` e `DrawingArea` ao retrair do Modo Avançado para o Simples com criptomoedas (política horizontal `NEVER`, `rate_label` com reticências, recolhimento imediato e altura base ajustada às escalas cripto).
  - A janela agora expande e retrai corretamente tanto ao abrir/fechar o **Teclado da Calculadora** (`Ctrl+T`) quanto ao alternar entre **Modo Avançado** e **Simples** (`Ctrl+M`).
- **Consistência dos Períodos do Gráfico e Regressão Automática para Simples (`chart.py`, `window.py`, Flutter `home_screen.dart`):**
  - A disponibilidade e o escurecimento dos períodos no menu do gráfico agora refletem de forma consistente a fonte ativa (atualizados imediatamente ao trocar fonte/moeda e ao abrir o popover, sem oscilar com fallbacks transitórios).
  - Ao sair de Cripto para Fiduciária no Modo Avançado gerando par idêntico (ex.: `USD` e `USD`), o app retrai automaticamente para o Modo Simples sem exibir erro `CC-HIST-002`.
- **Correção da Fonte Wise (Valores Pequenos e Descrição do Imposto Deduzido) (`providers.py`, `currency_column.py`, `window.py`, Flutter, Android Kotlin):**
  - Corrigido o bug em que a Wise trocava automaticamente para outra fonte quando o valor digitado era menor que o mínimo da API (ex.: `1.0` ou frações `sat`): agora `fetch_wise_rates` tenta automaticamente com `1000.0` por moeda antes de acionar fallback.
  - Restaurada e aprimorada a descrição abaixo do valor convertido na Wise quando **"Com imposto"** está ativo, agora em linha dedicada exibindo o **valor deduzido e a porcentagem** (`Tarifa/IOF aprox.: -simbolo valor (-pct%)`).
  - Corrigida precedência de operador lógico em `fetch_combined_rates` para pares mistos Fiduciária + Cripto.
- **Documento de Core Features e Skill Visual (`coincalc-verify`):**
  - Criados checklist interno de Core Features, captura headless via Xvfb ([`tests/capture_screenshots.py`](tests/capture_screenshots.py)) e a skill `coincalc-verify` para validar funcionalidades e capturas visuais a cada alteração.
- **Gráfico de Dia (24h reais), Nova Categoria Hora (1h) e Estabilidade em Criptos:**
  - Adicionado período **Hora (1h)** (`hour`) e corrigido o período **Dia (24h)** (`day`) para exibir sempre as **últimas 24 horas** (usando `range=2d` e ancorando o corte de `1h`/`24h` ao último ponto disponível do mercado para não falhar com `CC-HIST-002` em pausas de câmbio).
  - Alinhamento por timestamp para pares cripto-cripto, sanitização de valores no Cairo e validação de resposta em Binance/Kraken/CoinGecko.

## [0.4.1] - 2026-12-14

### Adicionado
- **Versão Nativa Android em Kotlin + Jetpack Compose / Material You (`android_kotlin/`):**
  - Aplicativo Android Material 3 com cores dinâmicas, pílula agrupada `[Fiduciária | Cripto] + Fonte`, 2–4 moedas, seletor de escala, avaliador matemático e reporte de erro por `mailto:`.
  - Adicionado `.github/workflows/build-android-kotlin.yml` para gerar o APK no GitHub Actions.
- **Visualizador de Changelog e Menu *Ajuda* Unificado (`Configurações → Ajuda`):**
  - Adicionada a opção **Histórico de versões (Changelog)** dentro de **Ajuda** em todas as versões e nos 6 idiomas (`pt_BR`, `en`, `es`, `de`, `fr`, `ja`).
  - **Sobre** passou a ser clicável (abrindo diálogo próprio com ícone, versão, desenvolvedor e links) e todas as opções de **Ajuda** (**Sobre**, **Atalhos**, **Enviar feedback**, **Verificar atualizações**, **Licença**, **Changelog**) foram agrupadas em uma lista única no Linux GTK 4, Flutter e Android Kotlin.
- **Preferências de Atualização Separadas (`Configurações → Geral`):**
  - Separado **Verificar atualizações automaticamente** (`auto_check_updates`) de **Atualizar automaticamente** (`auto_update`); a opção **Atualizar automaticamente** fica desabilitada/esmaecida enquanto a verificação automática estiver desmarcada.
- **Troca Automática de Fonte (`Configurações → Geral`):**
  - Ativada por padrão (`auto_fallback_source`): alterna automaticamente para uma fonte fiduciária ou cripto compatível quando a atual não suportar alguma moeda (ex.: mudar para CoinGecko ao selecionar `PEARL`), com opção em **Configurações → Geral** para desativar e manter seleção manual.
- **Visual Intuitivo do Switch de Fontes (`window.py` e `home_screen.dart`):**
  - Agrupado o switch `[Fiduciária | Cripto]` junto com o seletor da fonte ativa dentro de uma pílula única.

### Corrigido
- **Troca de Moedas (Fiduciária ↔ Cripto) e Janela de Erro:**
  - Ao trocar de moeda, limpa escalas antigas, sincroniza a visualização da fonte, recalcula imediatamente e exibe uma janela de erro (`CC-SRC-003` / `CC-NET-001`) sempre que não for possível calcular a cotação.

## [0.4.0] - 2026-12-14

### Adicionado
- **Criptomoedas e Stablecoins (Linux GTK 4 e Flutter):**
  - Adicionadas 12 criptomoedas/stablecoins consolidadas (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) + **Pearl (`PEARL`)**.
  - Adicionado switch **Fiduciária | Cripto** dentro de cada coluna (filtrando a busca) e switch compacto nas fontes da barra superior — mantendo **ambas as fontes executando simultaneamente** para comparar fiduciárias e criptos juntas.
  - Novas fontes cripto: **CoinGecko**, **Binance**, **Kraken** e **Yahoo Finance (Crypto)** com suporte a gráficos.
- **Switch de Escala (Subunidades):**
  - Seletor de escala abaixo das criptos fracionadas (`BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`).
- **Zoom, Escala Dinâmica e Resultado da Calculadora:**
  - Zoom por `Ctrl + Scroll` (escalas fixas: `75%`, `90%`, `100%`, `115%`, `130%`, `150%`), `Ctrl+0` para resetar e ajuste por porcentagem em **Configurações → Aparência** (atalho adicionado em **Ajuda → Atalhos**).
  - Escala dinâmica de fontes e caixas ao redimensionar/maximizar a janela, e resultado da expressão matemática ~4–5 pt maior.

## [0.3.1] - 2026-12-14

### Adicionado
- **Bancos Centrais Públicos (Linux GTK 4 e Flutter):**
  - Renomeado para **Banco Central do Brasil (PTAX)** para maior clareza.
  - Adicionado **Bank of Canada** (`boc`) via API pública Valet (cotações diárias e histórico de semana, mês, ano e década).
- **Sobre e Links (`Configurações → Ajuda` em todas as versões):**
  - O nome **Tebaldi** agora é um hiperlink discreto para `https://github.com/TebaldiMaster`.
  - Adicionados os campos visíveis para **GitHub**, **Flathub** e **Mobile (APK / iOS)** com status *em breve*.

### Corrigido
- **Checkbox "Com imposto" da Wise (`window.py` e `home_screen.dart`):**
  - Desativar e reativar **Com imposto** agora mantém sempre o 1º bloco como referência fixa, recalculando apenas do 2º bloco em diante.

## [0.3.0] - 2026-12-14

### Adicionado
- **Versão Multiplataforma em Flutter (`flutter_app/`):**
  - Interface Material 3 para **Android**, **iOS** e **Windows** com layout responsivo (colunas lado a lado no desktop/tablet e empilhadas no celular).
  - Paridade de recursos: 2–4 moedas, edição bidirecional, 6 fontes de cotação (incluindo Wise com imposto), calculadora de expressões, teclado, gráficos `fl_chart`, 6 idiomas, cache offline, reporte de erros e logs.
- **Licença, Privacidade e Documentação Multilíngue:**
  - Adicionada licença **MIT** (`LICENSE`) e opção **Licença** na aba **Ajuda** em todas as versões (Linux GTK 4 e Flutter), lendo diretamente do arquivo de licença.
  - Criados `README.md` e `CHANGELOG` traduzidos nos 6 idiomas em `docs/`, com aviso explícito de **Privacidade** (sem telemetria automática; envio de erros opcional).
- **Workflows de Build no GitHub Actions:**
  - Adicionados `.github/workflows/build-windows.yml` (GTK 4 + PyInstaller) e `.github/workflows/build-flutter.yml` (Android APK, Windows ZIP e iOS).
- **Log Multiplataforma:** `coincalc/logger.py` atualizado para usar `tempfile.gettempdir()`.

## [0.2.0] - 2026-12-14

### Adicionado
- **Reporte de Erros e Diagnóstico:**
  - Códigos de erro estruturados (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`) exibidos na barra de status quando uma operação falha.
  - Botão **Reportar erro** e diálogo com código do erro, resumo técnico e campo opcional para **e-mail de resposta**.
  - Geração automática de e-mail (`mailto:36236888+TebaldiMaster@users.noreply.github.com`) incluindo dados do sistema, fonte/moedas ativas, e-mail opcional de resposta e logs recentes da sessão.
- **Logs Temporários e Persistentes:**
  - Logger de sessão (`/tmp/coincalc-session.log` + buffer em memória) com captura de falhas via `sys.excepthook` e `threading.excepthook`.
  - Nova opção **Salvar logs após encerrar** (`persist_logs`) em **Configurações → Geral** (desativada por padrão) para manter o histórico em `data/coincalc.log`.
- **Feedback e Atualizações em Configurações → Ajuda:**
  - Formulário expansível **Enviar feedback** com envio direto via `mailto:`.
  - Botão **Verificar atualizações** e módulo `updater.py` preparados para GitHub Releases, APT (`.deb`) e Flathub (detecção via `/.flatpak-info`).
  - Opção **Atualizar automaticamente** (`auto_update`) em **Configurações → Geral**.
- **Traduções e Testes:**
  - Tradução completa dos novos recursos nos 6 idiomas (`pt_BR`, `en`, `es`, `de`, `fr`, `ja`) e testes unitários cobrindo `mailto:`, logs e atualizador.

## [0.1.0] - 2026-12-14

### Adicionado
- **Interface Nativa Zorin OS / GNOME (GTK 4 + Libadwaita):**
  - Atualização automática ao abrir, botão manual (`Ctrl+R`) e cache offline em JSON com data/hora e aviso visual.
  - Conversor de 2 a 4 moedas simultâneas com adição animada (`+`), remoção (`×`), edição bidirecional, troca adjacente (`⇄`) e memória das últimas moedas usadas.
  - Seletor pesquisável por código/nome/país com bandeiras, taxa unitária (`1 A = X B`) e cópia em 1 clique (valor ou resumo).
- **Fontes de Cotação:** **Wise** (com checkbox **Com imposto**), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central (PTAX)** e **Open ExchangeRate-API**.
- **Calculadora e Teclado:** Avaliador de expressões matemáticas (`+`, `-`, `*`, `/`, `()`, `%`) + teclado expansível (`Ctrl+T`).
- **Modos Simples e Avançado (`Ctrl+M`):** Redimensionamento automático ao voltar para o Simples; gráfico Cairo no Avançado (Dia, Semana, Mês, Ano, Década; períodos não suportados desativados por fonte) com Mínima, Máxima, Variação (`%`) e tooltip.
- **Configurações (`Ctrl+,` / `Ctrl+S`):** 2 a 10 casas decimais, 6 idiomas, tema Sistema/Claro/Escuro, cor de destaque e cor da fonte personalizáveis, aba **Ajuda** com **Sobre** e **Atalhos**.
- **Integração no Desktop:** Ícone vetorial (`coincalc.svg`) e atalhos `.desktop` no menu do Zorin e na Área de Trabalho.
