# CoinCalc — Missing Features Tracker (Non-Desktop Parity)

> Este arquivo acompanha lacunas reais entre as plataformas não-desktop (**Android Kotlin** e **Flutter iOS/macOS/Windows**) e a referência **Desktop Linux (GTK 4 + Libadwaita)** em [`CORE_FEATURES.md`](private_docs/CORE_FEATURES.md).
> Conforme itens são implementados, eles são removidos desta lista automaticamente.

## Android Nativo (`android_kotlin/`)
- **Atualização automática silenciosa sem diálogo do sistema:** Por segurança do Android, apps distribuídos por `.apk` fora da Google Play exigem permissão de fontes desconhecidas (guiada pelo CoinCalc na 1ª tentativa) e confirmação final do instalador padrão do Android ao abrir o `.apk`.
- **Seletor livre de cor RGBA (`ColorWheel`):** As cores personalizadas de destaque, fonte e fundo usam paletas curadas de alta legibilidade; um seletor RGB livre ainda está pendente frente ao Desktop GTK 4.
- **Atalhos de teclado físicos (`Ctrl+R`, `Ctrl+M`, `Ctrl+T`, `Ctrl+0`, `Ctrl+Scroll`):** Dispositivos móveis utilizam os botões da barra superior e o slider de zoom nas Configurações.

## Flutter (`flutter_app/` — iOS, macOS, Windows)
- **Auto-atualização silenciosa no iOS / macOS / Windows portátil:**
  - **iOS:** O sandbox do iOS impede que aplicativos de terceiros baixem e instalem arquivos `.ipa` diretamente sem um instalador externo (`SideStore`, `AltStore`, `Sideloadly` ou App Store); o CoinCalc exibe um pop-up tutorial guiado com link direto para a Release.
  - **macOS / Windows portátil:** O botão de atualização abre a página da Release para baixar o `.dmg` ou `.exe`/`.zip` mais recente.
- **Seletor livre de cor RGBA (`ColorWheel`):** Usa paletas predefinidas de alto contraste para cor de destaque e cor de fundo (sem seletor livre contínuo ainda).
- **Atalhos `Ctrl+Scroll` / `Gtk.Revealer` desktop-específicos:** Atalhos básicos (`Ctrl+R`, `Ctrl+M`, `Ctrl+T`, `Ctrl+0`) funcionam em desktop Flutter; gestos mobile usam UI tátil.

## Linux Nativo (`coincalc/` — GTK 4)
- Nenhuma funcionalidade pendente no escopo atual (`0.4.3`). Instalações via `.deb` ou tarball portátil abrem a GitHub Release na atualização; instalações **Flatpak** disparam `flatpak update` diretamente.
