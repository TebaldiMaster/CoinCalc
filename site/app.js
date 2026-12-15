(() => {
  'use strict';

  const REPO = 'TebaldiMaster/CoinCalc';
  const RELEASE_DOWNLOAD_PREFIX = `https://github.com/${REPO}/releases/download/`;

  // Assemble contact recipient dynamically to avoid plain-text email scraping in HTML.
  function getFeedbackAddress() {
    const userCodes = [109, 97, 116, 101, 117, 115, 116, 101, 98, 97, 108, 100, 105];
    const domCodes = [104, 111, 116, 109, 97, 105, 108, 46, 99, 111, 109];
    return `${String.fromCharCode(...userCodes)}@${String.fromCharCode(...domCodes)}`;
  }

  const I18N = {
    pt_BR: {
      nav_features: 'Recursos',
      nav_downloads: 'Downloads',
      nav_screenshots: 'Screenshots',
      nav_feedback: 'Feedback',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Zero Telemetria · Cache Offline',
      hero_title: 'Conversor de Moedas, Criptomoedas e Calculadora Multiplataforma',
      hero_sub: 'Compare até 4 moedas simultaneamente com fontes fiduciárias e cripto ao mesmo tempo, Wise com IOF/tarifa detalhada, expressões matemáticas e gráficos históricos.',
      hero_cta_os: 'Baixar para seu sistema',
      hero_cta_repo: 'Ver no GitHub',
      hero_cta_releases: 'Todas as Releases',
      features_title: 'Principais Recursos',
      features_sub: 'Projetado para rapidez, precisão financeira e total privacidade em Desktop e Mobile.',
      f1_title: '2 a 4 Moedas + Cripto Mistas',
      f1_desc: 'Fontes fiduciárias (Wise, Yahoo, BCB PTAX, Bank of Canada, Frankfurter, AwesomeAPI, ExchangeRate-API) e cripto (CoinGecko, Binance, Kraken, Yahoo Crypto) rodando juntas com troca automática opcional.',
      f2_title: 'Wise com Tarifa & IOF Detalhados',
      f2_desc: 'Alterne entre cotação comercial e simulador "Com imposto" exibindo o valor exato deduzido e a porcentagem abaixo do resultado, mantendo a 1ª moeda fixa.',
      f3_title: 'Calculadora Integrada + Subunidades',
      f3_desc: 'Digite expressões como 150 + 45 ou (200 * 1.15) direto nos campos, abra o teclado retrátil (Ctrl+T) e converta frações em sat, Gwei, lamport e litoshi.',
      f4_title: 'Gráficos Históricos & Cache Offline',
      f4_desc: 'Períodos de 1h, 24h, Semana, Mês, Ano e Década com mínima, máxima, variação % e tooltip interativo. Cache local funciona mesmo sem internet.',
      dl_title: 'Downloads & Releases',
      dl_sub: 'Pacotes oficiais gerados via GitHub Actions para todas as plataformas.',
      dl_release_btn: 'Release mais recente',
      dl_linux_desc: 'Interface nativa Zorin OS / GNOME com atalhos de teclado e alto desempenho.',
      dl_win_desc: 'Escolha entre instalador (.exe) ou portátil (.zip) com visual inspirado no Layout Zorin OS (GTK 4) ou Layout Material You (Flutter).',
      dl_android_desc: 'Aplicativo nativo em Jetpack Compose com tema Glassmorphism padrão, gráficos Canvas e APK assinado.',
      dl_apple_desc: 'Pacotes gratuitos compilados para iPhone/iPad (sideload) e Mac.',
      dl_macos_btn: 'Baixar macOS (.dmg)',
      dl_ios_btn: 'Baixar iOS Sideload (.ipa)',
      compat_title: 'Compatibilidade & Requisitos por Sistema',
      compat_sub: 'Clique em qualquer sistema para expandir requisitos mínimos, arquitetura e dependências.',
      compat_details_btn: 'Ver requisitos ▾',
      compat_linux_short: 'Zorin 18+ · Ubuntu · Fedora · Arch',
      compat_linux_1: 'Arquitetura: x86_64 / arm64 (X11 ou Wayland com DRI/Cairo)',
      compat_linux_2: 'Flatpak: Runtime org.gnome.Platform 47 (dependências incluídas automaticamente)',
      compat_linux_3: 'Pacote .deb / fonte: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject e pycairo',
      compat_linux_4: 'Espaço: ~25 MB · Funciona offline via cache JSON local',
      compat_win_short: 'Windows 10 / 11 (64 bits)',
      compat_win_1: 'Arquitetura: x86_64 (64 bits) · Windows 10 ou 11',
      compat_win_2: 'Sem dependências externas: GTK 4 / Cairo ou motor Flutter já vão embutidos no .exe e .zip',
      compat_win_3: 'Instalação simples por usuário (não exige privilégios de administrador)',
      compat_win_4: 'Edições: Layout Zorin OS (GTK 4) e Layout Material You (Flutter)',
      compat_android_short: 'Android 7.0+ (API 24–35)',
      compat_android_1: 'Sistema mínimo: Android 7.0 Nougat (API 24) até Android 15 (API 35)',
      compat_android_2: 'Dependências: Nenhuma (APK assinado e compilado nativamente em Kotlin + Jetpack Compose)',
      compat_android_3: 'Permissões mínimas: Internet (cotações) e Instalar pacotes (apenas ao atualizar pelo app)',
      compat_android_4: 'Zero telemetria e sem exigência de Google Play Services',
      compat_apple_short: 'iPhone/iPad (Sideload) · Mac arm64/x64',
      compat_apple_1: 'iOS (iPhone/iPad): Arquitetura 64 bits (iOS 12+) · Requer AltStore, SideStore ou Sideloadly',
      compat_apple_2: 'Criptografia iOS: Nenhuma proprietária (ITSAppUsesNonExemptEncryption = false)',
      compat_apple_3: 'macOS: Apple Silicon (M1–M4) e Intel Mac via .dmg (assinado ad-hoc)',
      compat_apple_4: 'Dependências externas: Nenhuma (motor Flutter e bibliotecas incluídos no pacote)',
      install_toggle_title: 'Instruções completas de instalação (Linux, Windows, Android, iOS e macOS)',
      inst_linux_p: 'No Debian, Ubuntu ou Zorin OS, dê duplo clique no .deb ou instale pelo terminal:',
      inst_linux_flatpak: 'Para instalar o pacote universal Flatpak:',
      inst_linux_tar: 'Ou execute direto pelo arquivo portátil (.tar.gz):',
      inst_win_p: '1. Baixe o instalador (-setup.exe) e execute o arquivo. A instalação é automática e não pede senha de administrador.',
      inst_win_smartscreen: '2. Caso o Windows Defender SmartScreen exiba uma trava de segurança ("O Windows protegeu o computador"), clique em "Mais informações" → "Executar assim mesmo". Na versão portátil (.zip), basta extrair e abrir CoinCalc.exe.',
      inst_android_p: '1. Baixe CoinCalc-android-kotlin.apk no celular e toque no arquivo para abrir.',
      inst_android_perm: '2. Se o Android exibir o bloqueio de segurança na 1ª vez, toque em Configurações → Permitir fontes desconhecidas para o navegador/gerenciador e confirme em Instalar. Nas próximas versões, o próprio CoinCalc guia a atualização.',
      inst_ios_p: '1. Baixe o pacote CoinCalc-iOS-unsigned.ipa e abra com AltStore, SideStore ou Sideloadly (usando seu Apple ID gratuito).',
      inst_ios_trust: '2. Se o iOS exibir aviso de desenvolvedor não confiável ao abrir, acesse Ajustes → Geral → VPN e Gerenciamento de Dispositivos → Confiar. Contas gratuitas exigem renovação a cada 7 dias.',
      inst_macos_p: '1. Baixe e abra CoinCalc-macOS.dmg, depois arraste o CoinCalc para a pasta Aplicativos.',
      inst_macos_gate: '2. Se o Gatekeeper bloquear a 1ª abertura, clique com o Botão Direito → Abrir (ou execute no Terminal):',
      shots_title: 'Interface em Ação',
      shots_sub: 'Capturas reais do CoinCalc em GTK 4 + Libadwaita.',
      shot_1: 'Modo Simples · Wise com IOF/tarifa detalhada',
      shot_2: 'Modo Simples · Criptomoedas e escalas (BTC / mBTC / sat)',
      shot_3: 'Calculadora integrada e teclado retrátil (Ctrl+T)',
      shot_4: 'Modo Avançado · Gráficos históricos interativos (Ctrl+M)',
      fb_title: 'Feedback & Suporte',
      fb_sub: 'Escolha enviar uma mensagem por e-mail diretamente pelo formulário abaixo ou abrir uma issue pública no GitHub.',
      fb_email_tab: 'Enviar Feedback por E-mail (direto na página)',
      fb_type_lbl: 'Tipo',
      fb_opt_feedback: 'Sugestão / Feedback',
      fb_opt_bug: 'Reportar Erro (Bug)',
      fb_opt_feature: 'Nova Funcionalidade',
      fb_reply_lbl: 'Seu e-mail para resposta (opcional)',
      fb_subj_lbl: 'Assunto',
      fb_msg_lbl: 'Mensagem',
      fb_send_btn: 'Enviar via Cliente de E-mail',
      fb_gh_title: 'GitHub Issues',
      fb_gh_desc: 'Prefere acompanhar publicamente ou anexar capturas de tela? Abra uma issue direto no repositório oficial do CoinCalc.',
      fb_gh_new: 'Abrir nova Issue',
      fb_gh_list: 'Ver Issues abertas',
      fb_err_required: 'Preencha o assunto e a mensagem antes de enviar.',
      fb_opened: 'Abrindo seu aplicativo de e-mail com a mensagem pronta...',
      detected_prefix: 'Sistema detectado:',
      footer_license: 'Licença MIT · Desenvolvido por',
      footer_assist: 'com auxílio de Antigravity (Gemini 4 Hydrogen)',
    },
    en: {
      nav_features: 'Features',
      nav_downloads: 'Downloads',
      nav_screenshots: 'Screenshots',
      nav_feedback: 'Feedback',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Zero Telemetry · Offline Cache',
      hero_title: 'Multi-Platform Currency, Crypto Converter & Financial Calculator',
      hero_sub: 'Compare up to 4 currencies simultaneously with fiat and crypto providers running together, Wise fee/tax breakdown, math expressions, and historical charts.',
      hero_cta_os: 'Download for your OS',
      hero_cta_repo: 'View on GitHub',
      hero_cta_releases: 'All Releases',
      features_title: 'Core Features',
      features_sub: 'Built for speed, financial accuracy, and full privacy on Desktop and Mobile.',
      f1_title: '2 to 4 Mixed Fiat + Crypto Columns',
      f1_desc: 'Fiat sources (Wise, Yahoo, BCB PTAX, Bank of Canada, Frankfurter, AwesomeAPI, ExchangeRate-API) and crypto sources (CoinGecko, Binance, Kraken, Yahoo Crypto) run simultaneously.',
      f2_title: 'Wise Fee & Tax Breakdown',
      f2_desc: 'Switch between mid-market and "With tax" simulation showing the exact deducted amount and percentage below converted values while keeping column 1 anchored.',
      f3_title: 'Inline Calculator & Sub-Units',
      f3_desc: 'Evaluate expressions like 150 + 45 or (200 * 1.15) inline, toggle the calculator keypad (Ctrl+T), and switch between sat, Gwei, lamport, and litoshi.',
      f4_title: 'Interactive Charts & Offline Cache',
      f4_desc: '1h, 24h, Week, Month, Year, and Decade timeframes with min/max/variation % stats and hover tooltips. Local JSON cache works offline.',
      dl_title: 'Downloads & Releases',
      dl_sub: 'Official builds published via GitHub Actions for all platforms.',
      dl_release_btn: 'Latest Release',
      dl_linux_desc: 'Native Zorin OS / GNOME GTK 4 + Libadwaita app with keyboard shortcuts.',
      dl_win_desc: 'Choose between the installer (.exe) or portable package (.zip) styled with Zorin OS Layout (GTK 4) or Material You Layout (Flutter).',
      dl_android_desc: 'Native Jetpack Compose app featuring a default Glassmorphism theme, Canvas charts, and signed APK.',
      dl_apple_desc: 'Free packages built for iPhone/iPad (sideload) and Mac.',
      dl_macos_btn: 'Download macOS (.dmg)',
      dl_ios_btn: 'Download iOS Sideload (.ipa)',
      compat_title: 'Platform Compatibility & Requirements',
      compat_sub: 'Click any platform to expand minimum OS versions, architecture, and dependencies.',
      compat_details_btn: 'Requirements ▾',
      compat_linux_short: 'Zorin 18+ · Ubuntu · Fedora · Arch',
      compat_linux_1: 'Architecture: x86_64 / arm64 (X11 or Wayland with DRI/Cairo)',
      compat_linux_2: 'Flatpak: org.gnome.Platform 47 runtime (all dependencies bundled automatically)',
      compat_linux_3: '.deb / source: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, and pycairo',
      compat_linux_4: 'Disk space: ~25 MB · Works offline using local JSON cache',
      compat_win_short: 'Windows 10 / 11 (64-bit)',
      compat_win_1: 'Architecture: x86_64 (64-bit) · Windows 10 or Windows 11',
      compat_win_2: 'Zero external dependencies: GTK 4 / Cairo or Flutter engine bundled inside .exe and .zip',
      compat_win_3: 'Per-user installation (no administrator password required)',
      compat_win_4: 'Editions: Zorin OS Layout (GTK 4) and Material You Layout (Flutter)',
      compat_android_short: 'Android 7.0+ (API 24–35)',
      compat_android_1: 'Minimum OS: Android 7.0 Nougat (API 24) through Android 15 (API 35)',
      compat_android_2: 'Dependencies: None (signed APK compiled natively with Kotlin + Jetpack Compose)',
      compat_android_3: 'Minimal permissions: Internet (live rates) and Install Packages (only when updating in-app)',
      compat_android_4: 'Zero telemetry and no Google Play Services required',
      compat_apple_short: 'iPhone/iPad (Sideload) · Mac arm64/x64',
      compat_apple_1: 'iOS (iPhone/iPad): 64-bit iOS 12+ · Requires AltStore, SideStore, or Sideloadly',
      compat_apple_2: 'iOS Cryptography: Non-exempt encryption disabled (ITSAppUsesNonExemptEncryption = false)',
      compat_apple_3: 'macOS: Apple Silicon (M1–M4) & Intel Mac via ad-hoc signed .dmg',
      compat_apple_4: 'External dependencies: None (Flutter engine and libraries bundled inside)',
      install_toggle_title: 'Complete installation instructions (Linux, Windows, Android, iOS & macOS)',
      inst_linux_p: 'On Debian, Ubuntu, or Zorin OS, double-click the .deb package or install via terminal:',
      inst_linux_flatpak: 'To install the universal Flatpak bundle:',
      inst_linux_tar: 'Or run directly from the portable archive (.tar.gz):',
      inst_win_p: '1. Download the installer (-setup.exe) and open it. Installation runs automatically with no admin prompt.',
      inst_win_smartscreen: '2. If Windows Defender SmartScreen displays a security warning ("Windows protected your PC"), click "More info" → "Run anyway". For the portable .zip, extract and launch CoinCalc.exe.',
      inst_android_p: '1. Download CoinCalc-android-kotlin.apk on your phone and tap the file to open.',
      inst_android_perm: '2. On first install, if Android shows a security block, tap Settings → Allow from this source (for your browser/file manager) and confirm Install. Future updates can be guided inside CoinCalc.',
      inst_ios_p: '1. Download CoinCalc-iOS-unsigned.ipa and open it with AltStore, SideStore, or Sideloadly using your free Apple ID.',
      inst_ios_trust: '2. If iOS shows an Untrusted Developer prompt, open Settings → General → VPN & Device Management → Trust. Free Apple accounts require re-signing every 7 days.',
      inst_macos_p: '1. Download and open CoinCalc-macOS.dmg, then drag CoinCalc into Applications.',
      inst_macos_gate: '2. If Gatekeeper blocks first launch, Right-click → Open (or run in Terminal):',
      shots_title: 'Interface in Action',
      shots_sub: 'Real screenshots of CoinCalc running on GTK 4 + Libadwaita.',
      shot_1: 'Simple Mode · Wise with fee & tax deduction details',
      shot_2: 'Simple Mode · Cryptocurrencies and sub-unit scales',
      shot_3: 'Built-in math calculator and collapsible keypad (Ctrl+T)',
      shot_4: 'Advanced Mode · Interactive historical charts (Ctrl+M)',
      fb_title: 'Feedback & Support',
      fb_sub: 'Send an email message directly from the form below or open a public issue on GitHub.',
      fb_email_tab: 'Send Feedback by Email (directly on page)',
      fb_type_lbl: 'Type',
      fb_opt_feedback: 'Suggestion / Feedback',
      fb_opt_bug: 'Report Bug',
      fb_opt_feature: 'Feature Request',
      fb_reply_lbl: 'Your reply email (optional)',
      fb_subj_lbl: 'Subject',
      fb_msg_lbl: 'Message',
      fb_send_btn: 'Send via Email Client',
      fb_gh_title: 'GitHub Issues',
      fb_gh_desc: 'Prefer public tracking or attaching screenshots? Open an issue directly on the official CoinCalc repository.',
      fb_gh_new: 'Open new Issue',
      fb_gh_list: 'View open Issues',
      fb_err_required: 'Please fill in both subject and message before sending.',
      fb_opened: 'Opening your email app with the prepared message...',
      detected_prefix: 'Detected OS:',
      footer_license: 'MIT License · Developed by',
      footer_assist: 'with Antigravity (Gemini 4 Hydrogen)',
    },
    es: {
      nav_features: 'Funciones',
      nav_downloads: 'Descargas',
      nav_screenshots: 'Capturas',
      nav_feedback: 'Comentarios',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Cero Telemetría · Caché Offline',
      hero_title: 'Conversor de Divisas, Cripto y Calculadora Multiplataforma',
      hero_sub: 'Compara hasta 4 divisas con fuentes fiduciarias y cripto simultáneas, desglose de impuestos en Wise, expresiones matemáticas y gráficos históricos.',
      hero_cta_os: 'Descargar para tu sistema',
      hero_cta_repo: 'Ver en GitHub',
      hero_cta_releases: 'Todas las Releases',
      features_title: 'Funciones Principales',
      features_sub: 'Diseñado para ofrecer rapidez, precisión y privacidad total.',
      dl_title: 'Descargas y Releases',
      dl_sub: 'Paquetes oficiales compilados mediante GitHub Actions.',
      dl_release_btn: 'Última Release',
      install_toggle_title: 'Instrucciones completas de instalación (Linux, Windows, Android, iOS y macOS)',
      shots_title: 'Interfaz en Acción',
      shots_sub: 'Capturas reales de CoinCalc en GTK 4 + Libadwaita.',
      fb_title: 'Comentarios y Soporte',
      fb_sub: 'Envía un correo directamente desde el formulario o abre un issue en GitHub.',
      fb_email_tab: 'Enviar comentarios por correo (en esta página)',
      fb_type_lbl: 'Tipo',
      fb_reply_lbl: 'Tu correo para respuesta (opcional)',
      fb_subj_lbl: 'Asunto',
      fb_msg_lbl: 'Mensaje',
      fb_send_btn: 'Enviar por Correo',
      fb_gh_title: 'GitHub Issues',
      fb_gh_new: 'Abrir nuevo Issue',
      fb_gh_list: 'Ver Issues abiertos',
      fb_err_required: 'Completa el asunto y el mensaje antes de enviar.',
      fb_opened: 'Abriendo tu cliente de correo con el mensaje preparado...',
      detected_prefix: 'Sistema detectado:',
      footer_license: 'Licencia MIT · Desarrollado por',
    },
    de: {
      nav_features: 'Funktionen',
      nav_downloads: 'Downloads',
      nav_screenshots: 'Screenshots',
      nav_feedback: 'Feedback',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Keine Telemetrie · Offline-Cache',
      hero_title: 'Plattformübergreifender Währungs-, Krypto-Umrechner & Rechner',
      hero_sub: 'Vergleichen Sie bis zu 4 Währungen gleichzeitig mit Fiat- & Krypto-Quellen, Wise-Gebührenübersicht, Mathe-Ausdrücken und Verlaufsdiagrammen.',
      hero_cta_os: 'Für Ihr System laden',
      hero_cta_repo: 'Auf GitHub ansehen',
      hero_cta_releases: 'Alle Releases',
      features_title: 'Hauptfunktionen',
      dl_title: 'Downloads & Releases',
      dl_release_btn: 'Neuestes Release',
      install_toggle_title: 'Vollständige Installationsanleitung (Linux, Windows, Android, iOS & macOS)',
      shots_title: 'Oberfläche in Aktion',
      fb_title: 'Feedback & Support',
      fb_email_tab: 'Feedback per E-Mail senden (direkt hier)',
      fb_send_btn: 'Im E-Mail-Programm öffnen',
      fb_gh_new: 'Neues Issue öffnen',
      fb_gh_list: 'Offene Issues ansehen',
      fb_err_required: 'Bitte Betreff und Nachricht ausfüllen.',
      fb_opened: 'E-Mail-Programm wird mit der vorbereiteten Nachricht geöffnet...',
      detected_prefix: 'Erkanntes System:',
      footer_license: 'MIT-Lizenz · Entwickelt von',
    },
    fr: {
      nav_features: 'Fonctionnalités',
      nav_downloads: 'Téléchargements',
      nav_screenshots: 'Captures',
      nav_feedback: 'Avis',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Zéro Télémétrie · Cache Hors Ligne',
      hero_title: 'Convertisseur de Devises, Crypto et Calculatrice Multiplateforme',
      hero_sub: 'Comparez jusqu’à 4 devises simultanément avec sources fiat et crypto, détail des frais Wise, expressions mathématiques et graphiques historiques.',
      hero_cta_os: 'Télécharger pour votre système',
      hero_cta_repo: 'Voir sur GitHub',
      hero_cta_releases: 'Toutes les Releases',
      features_title: 'Fonctionnalités Principales',
      dl_title: 'Téléchargements & Releases',
      dl_release_btn: 'Dernière Release',
      install_toggle_title: 'Instructions complètes d’installation (Linux, Windows, Android, iOS et macOS)',
      shots_title: 'Interface en Action',
      fb_title: 'Avis & Support',
      fb_email_tab: 'Envoyer un avis par e-mail (sur cette page)',
      fb_send_btn: 'Envoyer par E-mail',
      fb_gh_new: 'Ouvrir une Issue',
      fb_gh_list: 'Voir les Issues',
      fb_err_required: 'Veuillez renseigner l’objet et le message.',
      fb_opened: 'Ouverture de votre client e-mail avec le message prêt...',
      detected_prefix: 'Système détecté :',
      footer_license: 'Licence MIT · Développé par',
    },
    ja: {
      nav_features: '機能',
      nav_downloads: 'ダウンロード',
      nav_screenshots: 'スクリーンショット',
      nav_feedback: 'フィードバック',
      nav_github: 'GitHub',
      hero_badge: 'MIT オープンソース · テレメトリーなし · オフライン対応',
      hero_title: 'マルチプラットフォーム対応 通貨・暗号資産コンバーター＆電卓',
      hero_sub: '最大4通貨の同時比較、法定通貨・暗号資産の同時取得、Wise 手数料表示、数式入力、履歴チャートに対応。',
      hero_cta_os: 'お使いの OS 向けにダウンロード',
      hero_cta_repo: 'GitHub で見る',
      hero_cta_releases: 'すべてのリリース',
      features_title: '主な機能',
      dl_title: 'ダウンロード＆リリース',
      dl_release_btn: '最新リリース',
      install_toggle_title: 'インストール手順（Linux・Windows・Android・iOS・macOS）',
      shots_title: '画面イメージ',
      fb_title: 'フィードバック＆サポート',
      fb_email_tab: 'このページからメールで送信',
      fb_send_btn: 'メールアプリで送信',
      fb_gh_new: '新しい Issue を作成',
      fb_gh_list: 'Issue 一覧を見る',
      fb_err_required: '件名とメッセージを入力してください。',
      fb_opened: 'メール作成画面を開いています...',
      detected_prefix: '検出された OS:',
      footer_license: 'MIT ライセンス · 開発:',
    },
  };

  let currentLang = 'pt_BR';

  function t(key) {
    return (I18N[currentLang] && I18N[currentLang][key]) || I18N.en[key] || I18N.pt_BR[key] || '';
  }

  function applyLanguage(lang) {
    currentLang = I18N[lang] ? lang : 'en';
    document.documentElement.lang = currentLang.replace('_', '-');
    document.querySelectorAll('[data-i18n]').forEach((el) => {
      const key = el.getAttribute('data-i18n');
      const val = t(key);
      if (val) el.textContent = val;
    });
    updateDetectedOsHint();
  }

  function detectOs() {
    const ua = navigator.userAgent || '';
    if (/Android/i.test(ua)) return { id: 'android', label: 'Android (.apk)', asset: 'CoinCalc-android-kotlin.apk' };
    if (/iPhone|iPad|iPod/i.test(ua)) return { id: 'apple', label: 'iOS (.ipa)', asset: 'CoinCalc-iOS-unsigned.ipa' };
    if (/Macintosh|Mac OS X/i.test(ua)) return { id: 'apple', label: 'macOS (.dmg)', asset: 'CoinCalc-macOS.dmg' };
    if (/Windows/i.test(ua)) return { id: 'windows', label: 'Windows (.exe)', asset: 'CoinCalc-windows-x86_64-setup.exe' };
    return { id: 'linux', label: 'Linux (.deb / .flatpak)', asset: 'CoinCalc-linux-all.deb' };
  }

  function updateDetectedOsHint() {
    const os = detectOs();
    const hint = document.getElementById('detected-os-hint');
    if (hint) {
      hint.textContent = `${t('detected_prefix')} ${os.label}`;
    }
    document.querySelectorAll('.dl-card').forEach((card) => {
      card.classList.toggle('highlighted', card.getAttribute('data-os') === os.id);
    });
    const smartCta = document.getElementById('smart-os-cta');
    if (smartCta) {
      const matched = document.querySelector(`[data-asset="${os.asset}"]`);
      if (matched && matched.getAttribute('href')) {
        smartCta.setAttribute('href', matched.getAttribute('href'));
        smartCta.setAttribute('target', '_blank');
        smartCta.setAttribute('rel', 'noopener noreferrer');
      }
    }
  }

  async function hydrateLatestRelease() {
    try {
      const resp = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: 'application/vnd.github+json' },
      });
      if (!resp.ok) return;
      const data = await resp.json();
      const tag = typeof data.tag_name === 'string' ? data.tag_name.trim() : '';
      if (tag && /^v?[0-9]+\.[0-9]+\.[0-9]+/.test(tag)) {
        const navVer = document.getElementById('nav-version');
        if (navVer) navVer.textContent = tag;
      }
      if (typeof data.html_url === 'string' && data.html_url.startsWith(`https://github.com/${REPO}/releases/`)) {
        const tagLink = document.getElementById('release-tag-link');
        if (tagLink) tagLink.setAttribute('href', data.html_url);
      }
      const assets = Array.isArray(data.assets) ? data.assets : [];
      const urlByName = new Map();
      for (const a of assets) {
        if (
          a &&
          typeof a.name === 'string' &&
          typeof a.browser_download_url === 'string' &&
          a.browser_download_url.startsWith(RELEASE_DOWNLOAD_PREFIX)
        ) {
          urlByName.set(a.name, a.browser_download_url);
        }
      }
      document.querySelectorAll('[data-asset]').forEach((el) => {
        const assetName = el.getAttribute('data-asset');
        const safeUrl = assetName ? urlByName.get(assetName) : null;
        if (safeUrl) {
          el.setAttribute('href', safeUrl);
        }
      });
      updateDetectedOsHint();
    } catch (_) {
      // Keep static fallback URLs to /releases/latest/download/
    }
  }

  function setupThemeToggle() {
    const btn = document.getElementById('theme-toggle');
    if (!btn) return;
    btn.addEventListener('click', () => {
      const cur = document.documentElement.getAttribute('data-theme') === 'light' ? 'light' : 'dark';
      document.documentElement.setAttribute('data-theme', cur === 'light' ? 'dark' : 'light');
    });
  }

  function setupFeedbackForm() {
    const form = document.getElementById('feedback-form');
    const status = document.getElementById('fb-status');
    if (!form) return;
    form.addEventListener('submit', (ev) => {
      ev.preventDefault();
      const typeVal = (document.getElementById('fb-type')?.value || 'Feedback').replace(/[\r\n]/g, ' ').trim();
      const replyVal = (document.getElementById('fb-reply')?.value || '').replace(/[\r\n]/g, '').trim();
      const subjVal = (document.getElementById('fb-subject')?.value || '').replace(/[\r\n]/g, ' ').trim();
      const msgVal = (document.getElementById('fb-message')?.value || '').trim();

      if (!subjVal || !msgVal) {
        if (status) status.textContent = t('fb_err_required');
        return;
      }
      const ver = document.getElementById('nav-version')?.textContent || 'v0.4.2';
      const subject = `[CoinCalc ${ver}] [${typeVal}] ${subjVal}`;
      const replyLine = replyVal ? `Reply-To: ${replyVal}\n` : '';
      const body = `${msgVal}\n\n---\n${replyLine}Source: CoinCalc Website (${navigator.platform || 'Web'})`;
      const target = getFeedbackAddress();
      const mailtoUri = `mailto:${target}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
      if (status) status.textContent = t('fb_opened');
      window.location.href = mailtoUri;
    });
  }

  document.addEventListener('DOMContentLoaded', () => {
    const langSel = document.getElementById('lang-select');
    const navLang = (navigator.language || 'pt-BR').toLowerCase();
    const initialLang = navLang.startsWith('pt')
      ? 'pt_BR'
      : navLang.startsWith('es')
        ? 'es'
        : navLang.startsWith('de')
          ? 'de'
          : navLang.startsWith('fr')
            ? 'fr'
            : navLang.startsWith('ja')
              ? 'ja'
              : 'en';
    if (langSel) {
      langSel.value = initialLang;
      langSel.addEventListener('change', () => applyLanguage(langSel.value));
    }
    applyLanguage(initialLang);
    setupThemeToggle();
    setupFeedbackForm();
    hydrateLatestRelease();
  });
})();
