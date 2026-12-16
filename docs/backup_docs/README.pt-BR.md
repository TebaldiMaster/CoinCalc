<div align="center">

🌐 [English](../README.md) | **Português (Brasil)** | [Español](README.es.md) | [Deutsch](README.de.md) | [Français](README.fr.md) | [日本語](README.ja.md)

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Calculadora de moedas e gráficos de câmbio nativa em GTK 4 & Libadwaita para Linux.**

[![Versão](https://img.shields.io/badge/versão-0.5.1-blue.svg)](CHANGELOG.pt-BR.md)
[![Licença: MIT](https://img.shields.io/badge/Licença-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Propósito

O **CoinCalc** foi desenvolvido para se integrar ao visual nativo do Zorin OS / GNOME, oferecendo conversões de moedas rápidas e precisas com análise histórica de câmbio. Seja para comparar taxas comerciais em tempo real, simular o valor final com tarifas e IOF na **Wise**, ou acompanhar tendências históricas de até 30 anos, o CoinCalc é leve, funciona com cache offline e é altamente personalizável.

## Funcionalidades

- **Conversor Multi-Moedas (2 a 4 Colunas):** Compare 2 moedas por padrão ou adicione até 4 colunas simultâneas (`+`), remova colunas extras (`×`), edite em qualquer coluna de forma bidirecional, inverta moedas adjacentes (`⇄`) e recupere automaticamente as últimas moedas usadas.
- **Múltiplas Fontes Simultâneas (Fiduciária + Cripto):**
  - **Fiduciárias:** **Wise** (com opção **Com imposto** para simular tarifa + IOF aproximado), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada** e **Open ExchangeRate-API**.
  - **Criptomoedas e Stablecoins:** **CoinGecko**, **Binance**, **Kraken** e **Yahoo Finance (Crypto)** com 12 moedas consolidadas (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) + **Pearl (`PEARL`)**.
  - **Execução Simultânea e Troca Automática:** Ambas as fontes rodam juntas para misturar fiduciárias e criptos na mesma tela, com fallback automático configurável.
- **Switch de Escala (Subunidades):** Seletor de escala abaixo das criptos fracionadas (`BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`).
- **Calculadora Integrada:** Aceita expressões matemáticas (`150 + 45`, `200 * 1.15`, `500 / 2`, `%`) diretamente nos campos de valor, com ícone da calculadora dentro do campo focado no Desktop (modos **Manual** e **Automático** em Configurações) e botão **`Recolher ↑`** abaixo do teclado (`Ctrl+T`).
- **Modos Simples e Gráficos (`Ctrl+G`):**
  - **Modo Simples:** Foco total na conversão rápida. Ao voltar do Modo Gráficos, a janela retorna ao tamanho original.
  - **Modo Gráficos:** Gráfico histórico em **Cairo** (padrão **Ano**; menu com **1h**, **24h**, **Semana**, **15 dias**, **Mês**, **Trimestre**, **Semestre**, **Ano**, **Década**, **15a**, **20a**, **30a** [1996–2026 no BCB PTAX] e **Tempo customizado** com calendário no Desktop / seletores nativos no Mobile e validação estrita `Início < Término`; prazos não suportados ficam esmaecidos) com **troca Manual/Automática de fonte + dropdown inteligente de fontes disponíveis**, Mínima, Máxima, Variação (`%`) e tooltip interativo.
- **Botão Retrátil Ajuda (`?` / `Ctrl+H`):** Acesso rápido aos **Atalhos** no topo entre Gráficos e Configurações.
- **Atualização Automática e Cache Offline:** Atualiza ao abrir, possui botão manual (`Ctrl+R`) e exibe a data/hora da última atualização com aviso visual quando offline.
- **Personalização, Zoom e Atualizações (`Ctrl+,` / `Ctrl+S`):**
  - **2 a 10 casas decimais**, **Trocar fonte automaticamente**, e opções separadas de **Verificar atualizações automaticamente** / **Atualizar automaticamente**.
  - **Zoom (`75%–150%`):** `Ctrl + Scroll`, `Ctrl+0` para resetar, porcentagem em Aparência e escala dinâmica ao redimensionar/maximizar a janela.
  - Tema **Sistema / Claro / Escuro** (e **Glassmorphism** padrão no Android) + paleta e seletor de **cor de destaque**, **cor da fonte**, **cor de fundo**, **Manter contraste automático (`WCAG >= 4.2:1`)**, **Formato de Data e Hora** por idioma (`Auto / EU / US`, `Auto / 24h / 12h`), rótulo padrão **`Sigla — Nome`**, entrada mobile (**calculadora interna vs teclado numérico com símbolos**) e fluxo completo de **atualização e recuperação de erros**.
  - **6 idiomas e Configurações Reorganizadas:** Português (Brasil), English, Español, Deutsch, Français, 日本語 — organizadas em **Geral** (*Comportamento do App*, *Fontes de cotação e gráficos*, *Atualizações e diagnóstico*) e **Aparência** (*Comportamento de Exibição*, *Cores e temas*), além de **Ajuda** unificada (**Sobre** com Site oficial e **Outras plataformas** dinâmico, **Atalhos**, **Enviar feedback**, **Verificar atualizações**, **Licença** e **Changelog** padronizado).
- **Portes Multiplataforma:** **Linux nativo (GTK 4 + Libadwaita)**, **Flutter (`flutter_app/`)** para Windows/iOS/macOS e **Android nativo (`android_kotlin/`)** em Kotlin + Jetpack Compose (ícone unificado, tema Glassmorphism, gráficos interativos em `Canvas` e hardening OWASP).
- **Diagnóstico e Feedback:** Códigos de erro estruturados (`CC-NET-001`, etc.), log de sessão opcional entre execuções e envio de relatório/feedback por e-mail em 1 clique.

## Tecnologias e Linguagens Utilizadas

- **Python 3** — Lógica principal, avaliador seguro de expressões (`ast`), provedores HTTPS/JSON, configurações, cache offline e logs privados (`0600`)
- **GTK 4 & Libadwaita (PyGObject)** — Interface nativa Linux e build GTK 4 para Windows (`PyInstaller`)
- **Cairo (`pycairo`)** — Renderização 2D dos gráficos históricos e tooltips interativos
- **Dart & Flutter (`flutter_app/`)** — Portes multiplataforma **Material You (Material 3)** para **Windows**, **iOS** e **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`)
- **Kotlin & Jetpack Compose (`android_kotlin/`)** — App Android nativo com tema **Glassmorphism** / Material 3, gráficos em `Canvas`, atualização guiada via `FileProvider` e hardening R8/ProGuard (`Gradle`)
- **HTML5, CSS3 & JavaScript Puro (`site/`)** — Site oficial multilíngue no GitHub Pages
- **CSS, SVG / PNG / ICO & Empacotamento** — Temas dinâmicos, ícone unificado em todas as plataformas, `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg` e **GitHub Actions CI/CD**

## Instalação no Linux

### Opção 1: Pacotes / Binários Prontos (Recomendado)

Quando disponíveis no **GitHub Releases**, **APT** ou **Flathub**:

- **Ubuntu / Zorin OS / Debian (`.deb`):**
  ```bash
  sudo apt install ./coincalc_0.2.0_all.deb
  ```
- **Flatpak (Todas as distros Linux):**
  ```bash
  flatpak install flathub com.tebaldi.CoinCalc
  ```

### Opção 2: Instalar e Executar pelo Código-Fonte

1. **Instale as dependências do sistema:**
   - **Ubuntu / Zorin OS / Debian:**
     ```bash
     sudo apt update
     sudo apt install -y git python3 python3-gi python3-cairo gir1.2-gtk-4.0 gir1.2-adw-1
     ```
   - **Fedora:**
     ```bash
     sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita
     ```
   - **Arch Linux:**
     ```bash
     sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita
     ```

2. **Clone o repositório e execute:**
   ```bash
   git clone https://github.com/SEU_USUARIO/CoinCalc.git ~/.CoinCalc
   cd ~/.CoinCalc
   python3 main.py
   ```

3. *(Opcional)* **Adicionar ao menu de aplicativos:**
   Crie `~/.local/share/applications/com.tebaldi.CoinCalc.desktop` apontando `Exec=/usr/bin/python3 /home/SEU_USUARIO/.CoinCalc/main.py` e `Icon=/home/SEU_USUARIO/.CoinCalc/assets/coincalc.svg`.

## Atalhos de Teclado

| Atalho | Ação |
| :--- | :--- |
| `Ctrl+R` | Atualizar cotações |
| `Ctrl+G` | Alternar Simples / Gráficos |
| `Ctrl+H` | Abrir / fechar Ajuda (Atalhos) |
| `Ctrl+T` | Expandir / ocultar teclado da calculadora |
| `Ctrl + Scroll` / `Ctrl+0` | Aumentar / diminuir / resetar zoom (100%) |
| `Ctrl+,` ou `Ctrl+S` | Abrir Configurações |

## Feedback e Reporte de Erros

Sua opinião ajuda a evoluir o **CoinCalc**!
- **GitHub Issues (Recomendado):** [Abra uma *issue* no GitHub](https://github.com/TebaldiMaster/CoinCalc/issues/new) descrevendo sua sugestão ou passos para reproduzir ([ver issues](https://github.com/TebaldiMaster/CoinCalc/issues)).
- **Site Oficial:** Acesse a aba de feedback em [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) para enviar mensagem por e-mail ou abrir uma *issue* no GitHub.
- **Pelo próprio app:** Acesse **Configurações → Ajuda → Enviar feedback** ou clique em **Reportar erro** na barra de status para enviar o código do erro e o log da sessão.

## Privacidade

O **CoinCalc** não coleta nenhum tipo de telemetria automática, métricas de uso ou dados pessoais em segundo plano.
Os **únicos** dados reunidos são exclusivamente para **reporte de erros/travamentos e feedback**, e **ainda assim isso é totalmente opcional** — nada é enviado automaticamente. Um rascunho de e-mail (`mailto:`) só é aberto se você clicar explicitamente em **Reportar erro** ou **Enviar feedback**, sendo o campo de e-mail para resposta também opcional.

## Missing Features (Paridade Multiplataforma)

> Rastreado em [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) — diferenças atuais fora do Desktop Linux (GTK 4):
- **Android Nativo (`android_kotlin/`):**
  - Atualização automática silenciosa sem o toque final do instalador padrão do Android é restringida pelo sistema fora da Google Play (o CoinCalc guia a permissão de fontes desconhecidas na 1ª tentativa e abre o instalador do `.apk`).
  - Seletor livre de cor RGBA (`ColorWheel`): cores de destaque, fonte e fundo utilizam paletas predefinidas de alto contraste.
  - Atalhos de teclado físicos (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+Scroll`): substituídos pelos botões da barra superior e slider de zoom.
- **Flutter (`flutter_app/` — iOS, macOS, Windows):**
  - **iOS:** O sandbox da Apple impede instalação programática de `.ipa` fora da App Store; o CoinCalc exibe um pop-up tutorial (`SideStore`/`AltStore`/`Sideloadly`) apontando para a Release.
  - **macOS / Windows portátil:** Abre a GitHub Release para baixar o `.dmg` ou `.exe`/`.zip` em vez de auto-atualização silenciosa (`flatpak update`).
  - Seletor livre de cor RGBA: utiliza paletas predefinidas.
  - Gestos exclusivos do desktop (`Ctrl+Scroll` / `Gtk.Revealer`): atalhos padrão (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+, / Ctrl+S`) funcionam em Flutter desktop.
- **Linux Nativo (`coincalc/` — GTK 4):** Nenhuma feature perdida (Flatpak dispara `flatpak update` diretamente; `.deb`/tarball abrem a Release).

## Funcionalidades Planejadas (Roadmap)

> Os itens abaixo são **atualizações planejadas** (ainda não implementadas):
- **v0.6:** Primeiro ampliar o limite para até **10 moedas simultâneas**; em seguida, **seletor de 3 modos no topo esquerdo do gráfico** alternando entre **Modo Multi-Fonte** (travado em 2 moedas fechando colunas extras, cores por linha no mesmo período ou tempos diferentes), **Modo Multi-Moeda** (libera 2 a 10 moedas usando a 1ª como referência, com cores personalizáveis e padrão automático distinto pela cor predominante da bandeira) e **Modo Pavios / Candlestick (OHLC)** (também travado em 2 moedas); **modo Gráficos automático em tela dividida 50% / 50%** para **iPad/Tablets** (moedas à esquerda e gráfico à direita, com botão de inversão e opção para desativar) e **dobráveis abertos (Android Fold e iPhone dobrável)** dividindo entre as duas metades; além de **estilos visuais do Windows** (**Windows 11**, **Windows 7 / Vista Frutiger Aero** e temas clássicos).
- **v0.7:** Switch centralizado **Modo Câmbio ↔ Modo Ultra Calculadora** abaixo da linha principal (com 3 caixas iniciais de moeda/cripto + valor intercaladas por operações matemáticas até o resultado final, e um sub-switch **"Digitar livre"** aceitando funções com siglas oficiais como `BTC(1) + USD(20)`), **junto com Tutoriais interativos** dentro do menu **`?` Ajuda** guiando o usuário pelo conversor, gráficos, fontes, calculadora e personalização.
