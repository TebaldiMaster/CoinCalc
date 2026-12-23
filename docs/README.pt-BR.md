<div align="center">

🌐 [English](../README.md) | **Português (Brasil)** | [Español](README.es.md) | [Deutsch](README.de.md) | [Français](README.fr.md) | [日本語](README.ja.md)

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Calculadora de moedas e gráficos de câmbio para Linux, Android, Windows, macOS e iOS.**

[![Versão](https://img.shields.io/badge/versão-0.5.3-blue.svg)](CHANGELOG.pt-BR.md)
[![Licença: MIT](https://img.shields.io/badge/Licença-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Propósito

O **CoinCalc** foi desenvolvido para se integrar ao visual nativo do Zorin OS / GNOME, oferecendo conversões de moedas rápidas e precisas com análise histórica de câmbio. Seja para comparar taxas comerciais em tempo real, simular o valor final com tarifas e IOF na **Wise**, ou acompanhar tendências históricas de até 30 anos, o CoinCalc é leve, funciona com cache offline e é altamente personalizável.

## Avisos (Warnings)

> Restrições não implementáveis impostas pelos sistemas operacionais, rastreadas em [`WARNINGS.md`](../WARNINGS.md):
- **Android (`.apk`):** Fora da Google Play, o Android restringe a substituição silenciosa do APK sem confirmação no instalador do sistema; na 1ª atualização, o CoinCalc guia a permissão *Instalar apps desconhecidos* e abre o instalador `.apk`.
- **iOS (`.ipa` Sideload):** O sandbox da Apple proíbe instalação programática de `.ipa` fora da App Store; ao detectar atualização, o CoinCalc exibe um tutorial passo a passo (`AltStore` / `SideStore` / `Sideloadly`, com re-assinatura a cada 7 dias em contas gratuitas) apontando para as GitHub Releases.
- **macOS (`.dmg`) e Windows Portátil (`.zip`):** Abre as GitHub Releases para download manual em vez de substituição silenciosa (`flatpak update` no Linux Flatpak). Na primeira abertura no macOS, libere o app em **Ajustes do Sistema → Privacidade e Segurança → Abrir Mesmo Assim**.

## Canais de distribuição

As versões estáveis são recomendadas para o uso diário. As experimentais levam a marca “Pre-release” no GitHub e podem conter erros. Cada plataforma tem seu próprio canal.

| Plataforma | Estável | Experimental |
| --- | --- | --- |
| Linux | [linux-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.4.4) | [linux-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) |
| Android | [android-v0.4.4.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.4.4.1) | [android-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) |
| Windows | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [windows-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1) |
| macOS | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [macos-v0.5.2.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/macos-v0.5.2.1) |
| iOS | [ios-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/ios-v0.4.4) | [v0.5.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.5.2) |

A tabela inclui pacotes históricos. Os pacotes para macOS e iOS são distribuídos como `.dmg` e `.ipa`, sem a assinatura paga de desenvolvedor da Apple. Consulte as instruções de instalação e os checksums SHA-256 nas páginas das releases.

O núcleo compartilhado em Rust expõe a ABI C versionada 1.2. O Linux usa GTK e Python, o Android usa Jetpack Compose e Kotlin, e Windows, macOS e iOS usam Flutter e Dart. A v0.5.3 acrescenta os modos Câmbio e Pagar, com um catálogo de tarifas de cartões. [Política de privacidade](privacy.pt-BR.md). [Branches de desenvolvimento e estrutura do repositório](../docs/repository-layout.md).

## Funcionalidades

- **Conversor Multi-Moedas (2 a 4 Colunas):** Compare 2 moedas por padrão ou adicione até 4 colunas simultâneas (`+`), remova colunas extras (`×`), edite em qualquer coluna de forma bidirecional, inverta moedas adjacentes (`⇄`) e recupere automaticamente as últimas moedas usadas.
- **Múltiplas Fontes Simultâneas (Fiduciária + Cripto):**
  - **Fiduciárias:** **Wise** (com opção **Com imposto** exibindo sigla local conforme o par — `IOF`, `VAT`, `IVA`, `GST`, dedução ao vivo nas duas moedas com quebra de linha dinâmica e ícone **`?`** explicativo), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada** e **Open ExchangeRate-API**.
  - **Criptomoedas e Stablecoins:** **CoinGecko**, **Binance**, **Kraken** e **Yahoo Finance (Crypto)** com 12 moedas consolidadas (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) + **Pearl (`PEARL`)**.
  - **Execução Simultânea e Troca Automática:** Ambas as fontes rodam juntas para misturar fiduciárias e criptos na mesma tela, com fallback automático configurável.
- **Switch de Escala (Subunidades):** Seletor de escala abaixo das criptos fracionadas (`BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`).
- **Calculadora Integrada e Barra de 3 Cópias:** Aceita expressões matemáticas (`150 + 45`, `200 * 1.15`, `500 / 2`, `%`) diretamente nos campos de valor, com ícone da calculadora dentro do campo focado no Desktop (modos **Manual** e **Automático**), botão **`Recolher ↑`** abaixo do teclado e ações de copiar **Resultado**, **Fórmula (`𝑓𝑥`)** e **Resumo + Fonte** (com toast no Mobile).
- **Modos Simples e Gráficos (`Ctrl+G`):**
  - **Modo Simples:** Foco total na conversão rápida. Ao voltar do Modo Gráficos, a janela retorna ao tamanho original.
  - **Modo Gráficos:** Gráfico histórico em **Cairo** (padrão **Ano**; menu com **1h**, **24h**, **Semana**, **15 dias**, **Mês**, **Trimestre**, **Semestre**, **Ano**, **Década**, **15a**, **20a**, **30a** [1996–2026 no BCB PTAX] e **Tempo customizado** com calendário no Desktop / seletores nativos no Mobile e validação estrita `Início < Término`; prazos não suportados ficam esmaecidos) com **cascata Manual/Automática + opção de sincronizar fonte dos gráficos**, **seletor de 10 cores dentro do card**, Mínima, Máxima, Variação (`%`) e tooltip interativo.
- **Pop-up Modal Ajuda (`?` / `Ctrl+H`):** Acesso rápido no cabeçalho abrindo janela modal com **Atalhos** retráteis e visualizadores formatados com links clicáveis.
- **Atualização Automática e Cache Offline:** Atualiza ao abrir, possui botão manual (`Ctrl+R`) e exibe a data/hora da última atualização com aviso visual quando offline.
- **Personalização, Zoom e Atualizações (`Ctrl+,` / `Ctrl+S`):**
  - **2 a 10 casas decimais**, **Trocar fonte automaticamente**, e opções separadas de **Verificar atualizações automaticamente** / **Atualizar automaticamente**.
  - **Zoom (`75%–150%`):** `Ctrl + Scroll`, `Ctrl+0` para resetar, porcentagem em Aparência e escala dinâmica ao redimensionar/maximizar a janela.
  - Tema **Sistema / Claro / Escuro** (e **Glassmorphism** padrão no Android) + paleta e seletor de **cor de destaque**, **cor da fonte**, **cor de fundo**, **Manter contraste automático (`WCAG >= 4.2:1`)**, **Formato de Data e Hora** por idioma (`Auto / EU / US`, `Auto / 24h / 12h`), rótulo padrão **`Sigla — Nome`**, entrada mobile (**calculadora interna vs teclado numérico com símbolos**) e fluxo completo de **atualização e recuperação de erros**.
  - **6 idiomas e Configurações Reorganizadas:** Português (Brasil), English, Español, Deutsch, Français, 日本語 — organizadas em **Geral** (*Comportamento do App*, *Fontes de cotação e gráficos*, *Atualizações e diagnóstico*) e **Aparência** (*Comportamento de Exibição*, *Cores e temas*), além de **Ajuda** unificada (**Sobre** com Site oficial e **Outras plataformas** dinâmico, **Atalhos**, **Enviar feedback**, **Verificar atualizações**, **Licença** e **Changelog** padronizado).
- **Diagnóstico e Feedback:** Catálogo alfanumérico estruturado ([`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md): `CC-CRASH-001`, `CC-NET-001`, `CC-HIST-002`, etc.), aviso pós-crash na próxima execução, retenção com **exclusão automática após 7 dias**, envio direto via **Formspree** (`https://formspree.io/f/xbgykaap`) e contingência para **GitHub Issues**.

## Tecnologias e Linguagens Utilizadas

- **Python 3** — Lógica principal, avaliador seguro de expressões (`ast`), provedores HTTPS/JSON, configurações, cache offline, atalhos de área de trabalho e logs privados (`0600`)
- **GTK 4 & Libadwaita + Pango (`PyGObject`)** — Interface nativa Linux, renderização Markdown/links, preferências e build GTK 4 para Windows (`PyInstaller`)
- **Cairo (`pycairo`)** — Renderização 2D dos gráficos históricos e tooltips interativos
- **Dart & Flutter (`flutter/`)** — Portes multiplataforma **Material You (Material 3)** para **Windows**, **iOS** e **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`)
- **Kotlin & Jetpack Compose (`platforms/android/`)** — App Android nativo com tema **Glassmorphism** / Material 3, gráficos em `Canvas`, atalhos de teclado físico, atualização guiada via `FileProvider` e hardening R8/ProGuard (`Gradle`)
- **HTML5, CSS3 & JavaScript Puro (`site/`)** — Site oficial multilíngue no GitHub Pages com suporte direto via **API Formspree**
- **CSS, SVG / PNG / ICO & Empacotamento** — Temas dinâmicos, ícone unificado em todas as plataformas, `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg` (`/Applications` symlink) e **GitHub Actions CI/CD**

## Compatibilidade e Requisitos do Sistema

| Plataforma | Sistema Operacional e Versão | Arquitetura | Formatos de Pacote, Código e Interface | Dependências e Segurança | Espaço em Disco e Uso Offline |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+, Ubuntu, Debian, Fedora, Arch (X11 / Wayland) | `x86_64` | `.deb`, `.flatpak`, `.tar.gz` portátil, fonte (`platforms/linux/coincalc/` — **GTK 4 + Libadwaita nativo**, gráficos Cairo, ícone unificado) | `.flatpak`: runtime GNOME Platform 50 incluso; `.deb`/fonte: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo` · Hardening OWASP (`0o600`, travas `#RRGGBB` / AST) | ~25 MB · Cache offline completo (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64 bits) | `x86_64` | Instalador (`-setup.exe`) e Portátil (`.zip`) (`flutter/`), ícone unificado | Nenhuma (motor Flutter embutido; instalação simples por usuário sem senha de admin; travas OWASP HTTPS) | ~30 MB · Cache offline |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | `.apk` assinado (`platforms/android/` — **Kotlin + Jetpack Compose Glassmorphism**, gráficos `Canvas`, ícone unificado) | Nenhuma (zero telemetria e sem Google Play Services; permissões mínimas: Internet + instalar pacote ao atualizar; R8, `allowBackup=false`) | ~10 MB · Cache offline local |
| **iOS** | iOS 15+ (iPhone e iPad) | 64 bits (`arm64`) | `.ipa` sem assinatura via **Sideload** (`flutter/` — **Flutter Material 3**, ícone unificado) | **AltStore**, **SideStore** ou **Sideloadly** (Apple ID gratuito, renovação a cada 7 dias; `ITSAppUsesNonExemptEncryption = false`) | ~20 MB · Cache offline local |
| **macOS** | macOS 12+ (Apple Silicon e Intel) | `arm64` (M1–M4) e `x86_64` | `.dmg` assinado ad-hoc (`flutter/` — **Flutter Material 3**, ícone unificado) | Nenhuma (motor Flutter embutido; liberar em Privacidade e Segurança na 1ª abertura) | ~45 MB · Cache offline local |

## Instalação em Todas as Plataformas

> Baixe os instaladores e pacotes prontos pelo [**Site Oficial**](https://tebaldimaster.github.io/CoinCalc/#downloads) ou nas [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases).

### 1. Linux (`.deb` / `.flatpak` / `.tar.gz` Portátil / Código-Fonte)

- **Ubuntu / Zorin OS / Debian (`.deb`):**
  Baixe `CoinCalc-linux-0.5.3-amd64.deb` nas Releases e instale:
  ```bash
  sudo apt install ./CoinCalc-linux-0.5.3-amd64.deb
  ```
- **Flatpak (Universal Linux):**
  Baixe `CoinCalc-linux-0.5.3-x86_64.flatpak` nas Releases e instale localmente *(a publicação oficial no **Flathub** como `com.tebaldi.CoinCalc` está planejada para a `v0.6`)*:
  ```bash
  flatpak install ./CoinCalc-linux-0.5.3-x86_64.flatpak
  ```
- **Arquivo Portátil (`.tar.gz`):**
  Baixe `CoinCalc-linux-0.5.3-x86_64.tar.gz`, extraia e execute:
  ```bash
  tar -xzf CoinCalc-linux-0.5.3-x86_64.tar.gz && python3 CoinCalc-linux/main.py
  ```
- **Executar pelo Código-Fonte:**
  1. **Instale as dependências do sistema:**
     - **Ubuntu / Zorin OS / Debian:**
       ```bash
       sudo apt update
       sudo apt install -y git python3 python3-gi python3-gi-cairo gir1.2-gtk-4.0 gir1.2-adw-1
       ```
     - **Fedora:**
       ```bash
       sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita
       ```
     - **Arch Linux:**
       ```bash
       sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita
       ```
  2. **Instale o Rust** pelo [rustup.rs](https://rustup.rs) e um compilador C (`gcc`). Eles compilam o núcleo compartilhado.
  3. **Clone o repositório, compile o núcleo e execute:**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc
     cargo build --release --locked --manifest-path core/Cargo.toml
     python3 main.py
     ```
  4. *(Opcional)* **Adicionar ao menu de aplicativos** *(o pacote `.deb` já cria automaticamente; na execução pela fonte, rode este comando para gravar caminhos absolutos sem depender de `$HOME`)*:
     ```bash
     cat << EOF > ~/.local/share/applications/com.tebaldi.CoinCalc.desktop
     [Desktop Entry]
     Type=Application
     Name=CoinCalc
     Exec=/usr/bin/python3 $HOME/.CoinCalc/main.py
     Icon=$HOME/.CoinCalc/assets/coincalc.svg
     Terminal=false
     Categories=Utility;Finance;Calculator;
     EOF
     ```

### 2. Windows (`-setup.exe` / `.zip` Portátil)

1. Baixe **`CoinCalc-Windows-0.5.3-x64-setup.exe`** ou o portátil **`CoinCalc-Windows-0.5.3-x64.zip`**.
2. Execute o instalador `.exe` (não pede senha de administrador). No `.zip` portátil, extraia e abra o executável `CoinCalc.exe` (`coincalc.exe`).
3. Caso o Windows Defender SmartScreen exiba o aviso *"O Windows protegeu o computador"*, clique em **Mais informações** → **Executar assim mesmo**.

### 3. Android (`.apk`)

1. Baixe **`CoinCalc-android-0.5.3.apk`** no celular pelas Releases ou Site Oficial e toque no arquivo para abrir.
2. Na 1ª instalação, toque em **Configurações** → permita **Instalar apps desconhecidos** para o navegador/gerenciador e confirme **Instalar**. Nas atualizações seguintes, o próprio app guia o fluxo.

### 4. iOS (`CoinCalc-iOS-0.5.3.ipa` Sideload)

1. Você precisa de um computador, um cabo, uma conta Apple (a gratuita serve) e iOS 15 ou mais novo. Baixe **`CoinCalc-iOS-0.5.3.ipa`** no computador.
2. Instale o Sideloadly no Windows ou no Mac. No Windows, instale também o iTunes e o iCloud do site da Apple, não os da Microsoft Store. Conecte o iPhone ou iPad, arraste **`CoinCalc-iOS-0.5.3.ipa`** para o Sideloadly, informe sua conta Apple e inicie.
3. No iOS 16 ou mais novo, vá em Ajustes → Privacidade e Segurança → Modo de Desenvolvedor, no fim da lista, ative e reinicie o aparelho.
4. Vá em Ajustes → Geral → VPN e Gerenciamento de Dispositivos, toque na sua conta Apple e em Confiar. Depois, abra o CoinCalc.
5. Com a conta gratuita, o app para de abrir após 7 dias, e o limite é de 3 apps instalados assim. Para renovar, repita o passo 2 com a mesma conta, sem apagar o app. O AltStore Classic e o SideStore são alternativas que renovam os apps em segundo plano.

Ajuda oficial: [Sideloadly](https://sideloadly.io/) · [AltStore Classic](https://faq.altstore.io/) · [SideStore](https://docs.sidestore.io/)

### 5. macOS (`CoinCalc-macOS-0.5.3.dmg`)

1. Requer macOS 12 ou mais novo. Baixe e abra **`CoinCalc-macOS-0.5.3.dmg`**, depois arraste o CoinCalc para a pasta Aplicativos.
2. Abra o CoinCalc. O macOS mostra um aviso, porque o app não tem o certificado pago da Apple. Feche o aviso sem mover o app para o Lixo.
3. Vá em Ajustes do Sistema → Privacidade e Segurança, role até Segurança e clique em Abrir Mesmo Assim. O botão fica disponível por cerca de uma hora. Confirme com a sua senha. Isso só é preciso na primeira abertura de cada versão.
4. Se o macOS disser que o app está danificado ou o botão não aparecer, baixe o arquivo de novo da página da release. Se continuar, execute no Terminal:
   ```bash
   xattr -dr com.apple.quarantine /Applications/coincalc.app
   ```

Ajuda oficial: [Apple](https://support.apple.com/102445)

## Atalhos de Teclado

| Atalho | Ação |
| :--- | :--- |
| `Ctrl+R` | Atualizar cotações |
| `Ctrl+G` | Alternar Simples / Gráficos |
| `Ctrl+H` | Abrir / fechar janela Ajuda (Atalhos) |
| `Ctrl + Scroll` / `Ctrl+0` | Aumentar / diminuir / resetar zoom (100%) |
| `Ctrl+,` ou `Ctrl+S` | Abrir Configurações |

## Feedback e Reporte de Erros

Sua opinião ajuda a evoluir o **CoinCalc**!
- **GitHub Issues (Recomendado):** [Abra uma *issue* no GitHub](https://github.com/TebaldiMaster/CoinCalc/issues/new) descrevendo sua sugestão ou passos para reproduzir ([ver issues](https://github.com/TebaldiMaster/CoinCalc/issues)).
- **Site Oficial:** Acesse a aba de feedback em [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) para enviar diretamente via **Formspree** (com pré-detecção de código de erro em bugs e contingência para GitHub Issues).
- **Pelo próprio app:** Acesse **Configurações → Ajuda → Enviar feedback** ou clique em **Enviar relatório** em qualquer aviso de erro/crash para remeter diagnósticos sanitizados via Formspree ou abrir uma GitHub Issue externa (consulte [`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md)).

## Privacidade

O **CoinCalc** não coleta nenhum tipo de telemetria automática, métricas de uso ou dados pessoais em segundo plano.
Os **únicos** dados enviados destinam-se exclusivamente a **feedbacks ou relatórios de erros/crashes** explícitos (`Formspree` POST ou **GitHub Issue** opcional) — nada é transmitido automaticamente. O e-mail de resposta e a mensagem de contexto são opcionais, endereços/tokens são mascarados dos logs antes do envio e logs locais são apagados automaticamente após **7 dias** por padrão.

## Missing Features (Paridade Multiplataforma)

> Rastreado em [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) (limitações não implementáveis de sistema operacional ficam em [`WARNINGS.md`](../WARNINGS.md)):

Nenhuma feature perdida.

## Funcionalidades Planejadas (Roadmap)

> Os itens abaixo são **atualizações planejadas** (ainda não implementadas):
- **v0.6:** Primeiro ampliar o limite para até **10 moedas simultâneas**; em seguida, **seletor de 3 modos no topo esquerdo do gráfico** alternando entre **Modo Multi-Fonte** (travado em 2 moedas fechando colunas extras, cores por linha no mesmo período ou tempos diferentes), **Modo Multi-Moeda** (libera 2 a 10 moedas usando a 1ª como referência, com cores personalizáveis e padrão automático distinto pela cor predominante da bandeira) e **Modo Pavios / Candlestick (OHLC)** (também travado em 2 moedas); **modo Gráficos automático em tela dividida 50% / 50%** para **iPad/Tablets** (moedas à esquerda e gráfico à direita, com botão de inversão e opção para desativar) e **dobráveis abertos (Android Fold e iPhone dobrável)** dividindo entre as duas metades; **estilos visuais do Windows** (**Windows 11**, **Windows 7 / Vista Frutiger Aero** e temas clássicos); e **envio oficial do pacote para o Flathub** (`com.tebaldi.CoinCalc`).
- **v0.7:** Switch centralizado **Modo Câmbio ↔ Modo Ultra Calculadora** abaixo da linha principal (com 3 caixas iniciais de moeda/cripto + valor intercaladas por operações matemáticas até o resultado final, e um sub-switch **"Digitar livre"** aceitando funções com siglas oficiais como `BTC(1) + USD(20)`), **junto com a adição de Tutoriais interativos dentro da área de Ajuda (`?`)** já existente no app (que hoje exibe Atalhos) guiando o usuário pelo conversor, gráficos, fontes, calculadora e personalização.
