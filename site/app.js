(() => {
  'use strict';

  const REPO = 'TebaldiMaster/CoinCalc';
  const RELEASE_DOWNLOAD_PREFIX = `https://github.com/${REPO}/releases/download/`;
  const FORMSPREE_ENDPOINT = 'https://formspree.io/f/xbgykaap';
  const GITHUB_ISSUES_NEW_URL = `https://github.com/${REPO}/issues/new`;
  const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  function detectProbableErrorCode(subject, message) {
    const hay = `${subject} ${message}`.toLowerCase();
    if (/(crash|fechou|travou|segfault|exception|traceback|exited|killed|panic)/.test(hay)) {
      return {
        code: 'CC-CRASH-001',
        name: 'App Crash / Terminated',
        desc: 'Encerramento inesperado ou exceção não tratada na sessão anterior.',
      };
    }
    if (/(hist[oó]rico|chart|gr[aá]fico|graph|timeline|period|15y|20y|30y|custom date)/.test(hay)) {
      return {
        code: 'CC-HIST-002',
        name: 'Chart History Unavailable',
        desc: 'Falha ou indisponibilidade ao carregar série histórica de gráfico.',
      };
    }
    if (/(atualiza[cç][aã]o|update|apk|dmg|ipa|exe|upgrade|release|installer)/.test(hay)) {
      return {
        code: 'CC-UPD-006',
        name: 'Update Check / Package Error',
        desc: 'Erro ao verificar, baixar ou iniciar instalação de nova versão.',
      };
    }
    if (/(wise|frankfurter|coingecko|binance|kraken|yahoo|bcb|awesome|fonte|provider|source|cotação|taxa|rate)/.test(hay)) {
      return {
        code: 'CC-SRC-003',
        name: 'Quote Provider Unavailable',
        desc: 'Provedor de cotação retornou erro ou não cobriu a moeda solicitada.',
      };
    }
    if (/(offline|internet|rede|network|timeout|connection|conex[aã]o|dns|ssl|tls|http)/.test(hay)) {
      return {
        code: 'CC-NET-001',
        name: 'Network / Connection Error',
        desc: 'Falha de comunicação ou tempo limite esgotado na requisição externa.',
      };
    }
    if (/(f[oó]rmula|express[aã]o|calcular|eval|divid|math|calculadora|teclado)/.test(hay)) {
      return {
        code: 'CC-CALC-004',
        name: 'Math Evaluation Error',
        desc: 'Expressão matemática inválida ou divisão impossível.',
      };
    }
    if (/(data|date|dd\/mm|mm\/dd|inv[aá]lid|formspree|campo|field)/.test(hay)) {
      return {
        code: 'CC-VAL-005',
        name: 'Input Validation Error',
        desc: 'Entrada, data ou formato informado fora das regras esperadas.',
      };
    }
    return {
      code: 'CC-ERR-000',
      name: 'General Reported Issue',
      desc: 'Relato técnico geral enviado pelo formulário web.',
    };
  }

  const I18N = {
    pt_BR: {
      exp_only: "Apenas experimental",
      exp_warning: "Esta versão pode conter erros.",
      exp_untested: "O desenvolvedor ainda não testou esta versão pessoalmente.",
      exp_report: "Relatar um problema",
      nav_features: 'Recursos',
      nav_downloads: 'Downloads',
      nav_screenshots: 'Demonstrações',
      nav_feedback: 'Feedback',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Zero Telemetria · Cache Offline',
      hero_title: 'Conversor de Moedas, Criptomoedas e Calculadora Multiplataforma',
      hero_sub: 'Compare até 4 moedas simultaneamente com fontes fiduciárias e cripto ao mesmo tempo, Wise com IOF/tarifa detalhada, expressões matemáticas e gráficos históricos.',
      hero_cta_os: 'Baixar versão estável',
      hero_cta_exp: 'Baixar experimental',
      hero_cta_repo: 'Ver no GitHub',
      hero_cta_releases: 'Todas as Releases',
      features_title: 'Principais Recursos',
      features_sub: 'Projetado para rapidez, precisão financeira e total privacidade em Desktop e Mobile.',
      f1_title: '2 a 4 Moedas + Cripto Mistas',
      f1_desc: 'Fontes fiduciárias (Wise, Yahoo, BCB PTAX, Bank of Canada, Frankfurter, AwesomeAPI, ExchangeRate-API) e cripto (CoinGecko, Binance, Kraken, Yahoo Crypto) rodando juntas com troca automática opcional.',
      f2_title: 'Wise com Tarifa & IOF Detalhados',
      f2_desc: 'Alterne entre cotação comercial e simulador "Com imposto" exibindo o valor exato deduzido e a porcentagem abaixo do resultado, mantendo a 1ª moeda fixa.',
      f3_title: 'Calculadora Integrada + Subunidades',
      f3_desc: 'Digite expressões como 150 + 45 ou (200 * 1.15) direto nos campos, abra o teclado retrátil ao focar o valor e converta frações em sat, Gwei, lamport e litoshi.',
      f4_title: 'Gráficos Históricos & Cache Offline',
      f4_desc: 'Períodos de 1h, 24h, Semana, Mês, Ano e Década com mínima, máxima, variação % e tooltip interativo. Cache local funciona mesmo sem internet.',
      dl_title: 'Downloads & Releases',
      dl_sub: 'Para o dia a dia, escolha a versão estável. A experimental traz novidades em teste e pode apresentar falhas.',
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
      compat_win_5: 'Espaço requerido: ~30 MB (Flutter) a ~65 MB (GTK 4) em disco',
      compat_android_short: 'Android 7.0+ (API 24–35)',
      compat_android_1: 'Sistema mínimo: Android 7.0 Nougat (API 24) até Android 15 (API 35)',
      compat_android_2: 'Dependências: Nenhuma (APK assinado e compilado nativamente em Kotlin + Jetpack Compose)',
      compat_android_3: 'Permissões mínimas: Internet (cotações) e Instalar pacotes (apenas ao atualizar pelo app)',
      compat_android_4: 'Zero telemetria e sem exigência de Google Play Services',
      compat_android_5: 'Espaço requerido: ~10 MB de armazenamento livre',
      compat_apple_short: 'iPhone/iPad (Sideload) · Mac arm64/x64',
      compat_apple_1: 'iOS (iPhone/iPad): iOS 15 ou mais novo, 64 bits · Instalação pelo Sideloadly, AltStore Classic ou SideStore',
      compat_apple_2: 'Criptografia iOS: Nenhuma proprietária (ITSAppUsesNonExemptEncryption = false)',
      compat_apple_3: 'macOS: macOS 12 ou mais novo, Apple Silicon ou Intel, via .dmg (sem certificado pago da Apple)',
      compat_apple_4: 'Dependências externas: Nenhuma (motor Flutter e bibliotecas incluídos no pacote)',
      compat_apple_5: 'Espaço requerido: ~20 MB (iOS) / ~45 MB (macOS) livres',
      install_toggle_title: 'Instruções completas de instalação (Linux, Windows, Android, iOS e macOS)',
      inst_linux_p: 'No Debian, Ubuntu ou Zorin OS, dê duplo clique no .deb ou instale pelo terminal:',
      inst_linux_flatpak: 'Para instalar o pacote universal Flatpak:',
      inst_linux_tar: 'Ou execute direto pelo arquivo portátil (.tar.gz):',
      inst_win_p: '1. Baixe o instalador (-setup.exe) e execute o arquivo. A instalação é automática e não pede senha de administrador.',
      inst_win_smartscreen: '2. Caso o Windows Defender SmartScreen exiba uma trava de segurança ("O Windows protegeu o computador"), clique em "Mais informações" → "Executar assim mesmo". Na versão portátil (.zip), basta extrair e abrir CoinCalc.exe.',
      inst_android_p: '1. Baixe CoinCalc-android-kotlin.apk no celular e toque no arquivo para abrir.',
      inst_android_perm: '2. Se o Android exibir o bloqueio de segurança na 1ª vez, toque em Configurações → Permitir fontes desconhecidas para o navegador/gerenciador e confirme em Instalar. Nas próximas versões, o próprio CoinCalc guia a atualização.',
      inst_ios_p: '1. Você precisa de um computador, um cabo, uma conta Apple (a gratuita serve) e iOS 15 ou mais novo. Baixe CoinCalc-iOS-unsigned.ipa no computador.',
      inst_ios_load: '2. Instale o Sideloadly no Windows ou no Mac. No Windows, instale também o iTunes e o iCloud do site da Apple, não os da Microsoft Store. Conecte o iPhone ou iPad, arraste CoinCalc-iOS-unsigned.ipa para o Sideloadly, informe sua conta Apple e inicie.',
      inst_ios_dev: '3. No iOS 16 ou mais novo, vá em Ajustes → Privacidade e Segurança → Modo de Desenvolvedor, no fim da lista, ative e reinicie o aparelho.',
      inst_ios_trust: '4. Vá em Ajustes → Geral → VPN e Gerenciamento de Dispositivos, toque na sua conta Apple e em Confiar. Depois, abra o CoinCalc.',
      inst_ios_renew: '5. Com a conta gratuita, o app para de abrir após 7 dias, e o limite é de 3 apps instalados assim. Para renovar, repita o passo 2 com a mesma conta, sem apagar o app. O AltStore Classic e o SideStore são alternativas que renovam os apps em segundo plano.',
      inst_macos_p: '1. Requer macOS 12 ou mais novo. Baixe e abra CoinCalc-macOS.dmg, depois arraste o CoinCalc para a pasta Aplicativos.',
      inst_macos_warn: '2. Abra o CoinCalc. O macOS mostra um aviso, porque o app não tem o certificado pago da Apple. Feche o aviso sem mover o app para o Lixo.',
      inst_macos_gate: '3. Vá em Ajustes do Sistema → Privacidade e Segurança, role até Segurança e clique em Abrir Mesmo Assim. O botão fica disponível por cerca de uma hora. Confirme com a sua senha. Isso só é preciso na primeira abertura de cada versão.',
      inst_macos_term: '4. Se o macOS disser que o app está danificado ou o botão não aparecer, baixe o arquivo de novo por esta página. Se continuar, execute no Terminal:',
      inst_apple_help: 'Ajuda oficial:',
      shots_title: 'Demonstrações',
      shots_sub: 'Escolha a plataforma e toque em uma imagem para ampliar. Capturas reais do CoinCalc v0.5.3.',
      shot_hero: 'CoinCalc no Linux com dólar, real e gráfico anual',
      shot_exchange: 'Converta moedas no modo Câmbio',
      shot_pay: 'Veja o custo no cartão no modo Pagar',
      shot_quotes: 'Escolha a fonte da cotação',
      shot_history: 'Troque a fonte do gráfico',
      shot_three: 'Compare três moedas',
      shot_four: 'Veja quatro moedas de uma vez',
      shot_tax: 'Confira as deduções da Wise',
      shot_calc: 'Calcule sem sair da conversão',
      shot_light: 'Veja o tema claro',
      shot_color: 'Personalize as cores do gráfico',
      shot_glass: 'Converta no tema Glass',
      shot_previous: 'Imagem anterior',
      shot_next: 'Próxima imagem',
      shot_close: 'Fechar imagem',
      fb_title: 'Feedback & Suporte',
      fb_sub: 'Escolha enviar uma mensagem por e-mail diretamente pelo formulário abaixo ou abrir uma issue pública no GitHub.',
      fb_email_tab: 'Enviar Feedback por E-mail (direto na página)',
      fb_type_lbl: 'Tipo (obrigatório)',
      fb_opt_feedback: 'Sugestão / Feedback',
      fb_opt_bug: 'Reportar Erro (Bug)',
      fb_opt_feature: 'Nova Funcionalidade',
      fb_reply_lbl: 'Seu e-mail para resposta (opcional)',
      fb_subj_lbl: 'Assunto (obrigatório)',
      fb_msg_lbl: 'Mensagem (obrigatório)',
      fb_send_btn: 'Enviar Feedback',
      fb_gh_title: 'GitHub Issues',
      fb_gh_desc: 'Prefere acompanhar publicamente ou anexar capturas de tela? Abra uma issue direto no repositório oficial do CoinCalc.',
      fb_gh_new: 'Abrir nova Issue',
      fb_gh_list: 'Ver Issues abertas',
      fb_err_required: 'Preencha o assunto e a mensagem antes de enviar.',
      fb_sending: 'Enviando feedback...',
      fb_sent: 'Feedback enviado com sucesso!',
      fb_fail_title: 'Este e-mail não pôde ser enviado',
      fb_fail_body: 'Este e-mail não pôde ser enviado. Deseja enviar uma issue no GitHub?',
      fb_fail_yes: 'Sim',
      fb_fail_cancel: 'Cancelar',
      detected_prefix: 'Sistema detectado:',
      footer_license: 'Licença MIT · Desenvolvido por',
      footer_assist: 'com auxílio de Antigravity (Gemini 4 Hydrogen)',
      nav_theme_title: 'Alternar tema',
      dl_linux_tar_btn: '.tar.gz (Portátil)',
      dl_win_gtk_exe: 'Instalador (.exe) · Layout Zorin OS (GTK 4)',
      dl_win_gtk_zip: 'Portátil (.zip) · Layout Zorin OS (GTK 4)',
      dl_win_flu_exe: 'Instalador (.exe) · Layout Material You (Flutter)',
      dl_win_flu_zip: 'Portátil (.zip) · Layout Material You (Flutter)',
      dl_android_btn: 'Baixar APK Assinado (.apk)',
      fb_reply_ph: 'voce@exemplo.com',
      fb_subj_ph: 'Resumo da sua mensagem',
      fb_msg_ph: 'Escreva aqui sua sugestão, dúvida ou detalhes do erro...',
      ch_stable: 'Estável (Recomendada)',
      ch_experimental: 'Experimental',
      dl_android_stable_btn: 'Baixar APK Estável (.apk)',
      dl_android_exp_btn: 'Experimental (.apk)',
    },
    en: {
      exp_only: "Experimental only",
      exp_warning: "This build may contain bugs.",
      exp_untested: "The developer has not personally tested this build yet.",
      exp_report: "Report a problem",
      nav_features: 'Features',
      nav_downloads: 'Downloads',
      nav_screenshots: 'Demos',
      nav_feedback: 'Feedback',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Zero Telemetry · Offline Cache',
      hero_title: 'Multi-Platform Currency, Crypto Converter & Financial Calculator',
      hero_sub: 'Compare up to 4 currencies simultaneously with fiat and crypto providers running together, Wise fee/tax breakdown, math expressions, and historical charts.',
      hero_cta_os: 'Download stable',
      hero_cta_exp: 'Download experimental',
      hero_cta_repo: 'View on GitHub',
      hero_cta_releases: 'All Releases',
      features_title: 'Core Features',
      features_sub: 'Built for speed, financial accuracy, and full privacy on Desktop and Mobile.',
      f1_title: '2 to 4 Mixed Fiat + Crypto Columns',
      f1_desc: 'Fiat sources (Wise, Yahoo, BCB PTAX, Bank of Canada, Frankfurter, AwesomeAPI, ExchangeRate-API) and crypto sources (CoinGecko, Binance, Kraken, Yahoo Crypto) run simultaneously.',
      f2_title: 'Wise Fee & Tax Breakdown',
      f2_desc: 'Switch between mid-market and "With tax" simulation showing the exact deducted amount and percentage below converted values while keeping column 1 anchored.',
      f3_title: 'Inline Calculator & Sub-Units',
      f3_desc: 'Evaluate expressions like 150 + 45 or (200 * 1.15) inline, expand the calculator keypad on focus, and switch between sat, Gwei, lamport, and litoshi.',
      f4_title: 'Interactive Charts & Offline Cache',
      f4_desc: '1h, 24h, Week, Month, Year, and Decade timeframes with min/max/variation % stats and hover tooltips. Local JSON cache works offline.',
      dl_title: 'Downloads & Releases',
      dl_sub: 'Choose the stable version for everyday use. The experimental version includes new features under testing and may have bugs.',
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
      compat_win_5: 'Disk space: ~30 MB (Flutter) to ~65 MB (GTK 4) free space',
      compat_android_short: 'Android 7.0+ (API 24–35)',
      compat_android_1: 'Minimum OS: Android 7.0 Nougat (API 24) through Android 15 (API 35)',
      compat_android_2: 'Dependencies: None (signed APK compiled natively with Kotlin + Jetpack Compose)',
      compat_android_3: 'Minimal permissions: Internet (live rates) and Install Packages (only when updating in-app)',
      compat_android_4: 'Zero telemetry and no Google Play Services required',
      compat_android_5: 'Storage space: ~10 MB free space',
      compat_apple_short: 'iPhone/iPad (Sideload) · Mac arm64/x64',
      compat_apple_1: 'iOS (iPhone/iPad): iOS 15 or later, 64-bit · Installed with Sideloadly, AltStore Classic, or SideStore',
      compat_apple_2: 'iOS Cryptography: Non-exempt encryption disabled (ITSAppUsesNonExemptEncryption = false)',
      compat_apple_3: 'macOS: macOS 12 or later, Apple Silicon or Intel, via .dmg (no paid Apple certificate)',
      compat_apple_4: 'External dependencies: None (Flutter engine and libraries bundled inside)',
      compat_apple_5: 'Storage space: ~20 MB (iOS) / ~45 MB (macOS) free space',
      install_toggle_title: 'Complete installation instructions (Linux, Windows, Android, iOS & macOS)',
      inst_linux_p: 'On Debian, Ubuntu, or Zorin OS, double-click the .deb package or install via terminal:',
      inst_linux_flatpak: 'To install the universal Flatpak bundle:',
      inst_linux_tar: 'Or run directly from the portable archive (.tar.gz):',
      inst_win_p: '1. Download the installer (-setup.exe) and open it. Installation runs automatically with no admin prompt.',
      inst_win_smartscreen: '2. If Windows Defender SmartScreen displays a security warning ("Windows protected your PC"), click "More info" → "Run anyway". For the portable .zip, extract and launch CoinCalc.exe.',
      inst_android_p: '1. Download CoinCalc-android-kotlin.apk on your phone and tap the file to open.',
      inst_android_perm: '2. On first install, if Android shows a security block, tap Settings → Allow from this source (for your browser/file manager) and confirm Install. Future updates can be guided inside CoinCalc.',
      inst_ios_p: '1. You need a computer, a cable, an Apple Account (a free one works), and iOS 15 or later. Download CoinCalc-iOS-unsigned.ipa on the computer.',
      inst_ios_load: '2. Install Sideloadly on Windows or Mac. On Windows, also install iTunes and iCloud from Apple’s website, not from the Microsoft Store. Connect the iPhone or iPad, drag CoinCalc-iOS-unsigned.ipa into Sideloadly, enter your Apple Account, and start.',
      inst_ios_dev: '3. On iOS 16 or later, go to Settings → Privacy & Security → Developer Mode, at the bottom of the list, turn it on, and restart the device.',
      inst_ios_trust: '4. Go to Settings → General → VPN & Device Management, tap your Apple Account, then Trust. Now open CoinCalc.',
      inst_ios_renew: '5. With a free account, the app stops opening after 7 days, and you can have up to 3 apps installed this way. To renew, repeat step 2 with the same account, without deleting the app. AltStore Classic and SideStore are alternatives that renew apps in the background.',
      inst_macos_p: '1. Requires macOS 12 or later. Download and open CoinCalc-macOS.dmg, then drag CoinCalc into Applications.',
      inst_macos_warn: '2. Open CoinCalc. macOS shows a warning because the app does not have the paid Apple certificate. Close the warning without moving the app to the Trash.',
      inst_macos_gate: '3. Go to System Settings → Privacy & Security, scroll to Security, and click Open Anyway. The button is available for about an hour. Confirm with your password. This is only needed the first time you open each version.',
      inst_macos_term: '4. If macOS says the app is damaged or the button does not appear, download the file again from this page. If it still happens, run in Terminal:',
      inst_apple_help: 'Official help:',
      shots_title: 'Demos',
      shots_sub: 'Choose a platform and select an image to enlarge it. Actual screenshots from CoinCalc v0.5.3.',
      shot_hero: 'CoinCalc on Linux with USD, BRL and a one-year chart',
      shot_exchange: 'Convert currencies in Exchange mode',
      shot_pay: 'See the cost on your card in Pay mode',
      shot_quotes: 'Choose an exchange rate provider',
      shot_history: 'Switch chart data providers',
      shot_three: 'Compare three currencies',
      shot_four: 'See four currencies at once',
      shot_tax: 'Check Wise deductions',
      shot_calc: 'Calculate while converting',
      shot_light: 'Try the light theme',
      shot_color: 'Customize chart colors',
      shot_glass: 'Convert with the Glass theme',
      shot_previous: 'Previous image',
      shot_next: 'Next image',
      shot_close: 'Close image',
      fb_title: 'Feedback & Support',
      fb_sub: 'Send an email message directly from the form below or open a public issue on GitHub.',
      fb_email_tab: 'Send Feedback by Email (directly on page)',
      fb_type_lbl: 'Type (required)',
      fb_opt_feedback: 'Suggestion / Feedback',
      fb_opt_bug: 'Report Bug',
      fb_opt_feature: 'Feature Request',
      fb_reply_lbl: 'Your reply email (optional)',
      fb_subj_lbl: 'Subject (required)',
      fb_msg_lbl: 'Message (required)',
      fb_send_btn: 'Send Feedback',
      fb_gh_title: 'GitHub Issues',
      fb_gh_desc: 'Prefer public tracking or attaching screenshots? Open an issue directly on the official CoinCalc repository.',
      fb_gh_new: 'Open new Issue',
      fb_gh_list: 'View open Issues',
      fb_err_required: 'Please fill in both subject and message before sending.',
      fb_sending: 'Sending feedback...',
      fb_sent: 'Feedback sent successfully!',
      fb_fail_title: 'Email could not be sent',
      fb_fail_body: 'This email could not be sent. Would you like to submit a GitHub issue instead?',
      fb_fail_yes: 'Yes',
      fb_fail_cancel: 'Cancel',
      detected_prefix: 'Detected OS:',
      footer_license: 'MIT License · Developed by',
      footer_assist: 'with Antigravity (Gemini 4 Hydrogen)',
      nav_theme_title: 'Toggle theme',
      dl_linux_tar_btn: '.tar.gz (Portable)',
      dl_win_gtk_exe: 'Installer (.exe) · Zorin OS Layout (GTK 4)',
      dl_win_gtk_zip: 'Portable (.zip) · Zorin OS Layout (GTK 4)',
      dl_win_flu_exe: 'Installer (.exe) · Material You Layout (Flutter)',
      dl_win_flu_zip: 'Portable (.zip) · Material You Layout (Flutter)',
      dl_android_btn: 'Download Signed APK (.apk)',
      fb_reply_ph: 'you@example.com',
      fb_subj_ph: 'Summary of your message',
      fb_msg_ph: 'Write your suggestion, question, or bug details here...',
      ch_stable: 'Stable (Recommended)',
      ch_experimental: 'Experimental',
      dl_android_stable_btn: 'Download Stable APK (.apk)',
      dl_android_exp_btn: 'Experimental (.apk)',
    },
    es: {
      exp_only: "Solo experimental",
      exp_warning: "Esta versión puede contener errores.",
      exp_untested: "El desarrollador aún no ha probado personalmente esta versión.",
      exp_report: "Informar de un problema",
      nav_features: 'Funciones',
      nav_downloads: 'Descargas',
      nav_screenshots: 'Demostraciones',
      nav_feedback: 'Comentarios',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Cero Telemetría · Caché Offline',
      hero_title: 'Conversor de Divisas, Cripto y Calculadora Multiplataforma',
      hero_sub: 'Compara hasta 4 divisas con fuentes fiduciarias y cripto simultáneas, desglose de impuestos en Wise, expresiones matemáticas y gráficos históricos.',
      hero_cta_os: 'Descargar versión estable',
      hero_cta_exp: 'Descargar experimental',
      hero_cta_repo: 'Ver en GitHub',
      hero_cta_releases: 'Todas las Releases',
      features_title: 'Funciones Principales',
      features_sub: 'Diseñado para ofrecer rapidez, precisión financiera y privacidad total en Escritorio y Móvil.',
      f1_title: '2 a 4 Divisas + Cripto Mixtas',
      f1_desc: 'Fuentes fiduciarias (Wise, Yahoo, BCB PTAX, Bank of Canada, Frankfurter, AwesomeAPI, ExchangeRate-API) y cripto (CoinGecko, Binance, Kraken, Yahoo Crypto) funcionando juntas con cambio automático.',
      f2_title: 'Desglose de Tarifa e Impuestos en Wise',
      f2_desc: 'Alterna entre tasa comercial y simulación "Con impuesto" mostrando el monto exacto deducido y el porcentaje debajo del resultado manteniendo fija la 1.ª divisa.',
      f3_title: 'Calculadora Integrada y Subunidades',
      f3_desc: 'Evalúa expresiones como 150 + 45 o (200 * 1.15) en el campo, abre el teclado retráctil al enfocar el valor y convierte sat, Gwei, lamport y litoshi.',
      f4_title: 'Gráficos Históricos y Caché Offline',
      f4_desc: 'Períodos de 1h, 24h, Semana, Mes, Año y Década con mínima, máxima, variación % y tooltip interactivo. La caché JSON funciona sin conexión.',
      dl_title: 'Descargas y Releases',
      dl_sub: 'Elige la versión estable para el uso diario. La experimental incluye novedades en pruebas y puede tener errores.',
      dl_release_btn: 'Última Release',
      dl_linux_desc: 'Interfaz nativa Zorin OS / GNOME GTK 4 + Libadwaita con atajos de teclado.',
      dl_win_desc: 'Elige entre instalador (.exe) o portátil (.zip) con Layout Zorin OS (GTK 4) o Layout Material You (Flutter).',
      dl_android_desc: 'App nativa en Jetpack Compose con tema predeterminado Glassmorphism, gráficos Canvas y APK firmado.',
      dl_apple_desc: 'Paquetes gratuitos compilados para iPhone/iPad (sideload) y Mac.',
      dl_macos_btn: 'Descargar macOS (.dmg)',
      dl_ios_btn: 'Descargar iOS Sideload (.ipa)',
      compat_title: 'Compatibilidad y Requisitos por Sistema',
      compat_sub: 'Haz clic en cualquier plataforma para ver requisitos mínimos, arquitectura y dependencias.',
      compat_details_btn: 'Ver requisitos ▾',
      compat_linux_short: 'Zorin 18+ · Ubuntu · Fedora · Arch',
      compat_linux_1: 'Arquitectura: x86_64 / arm64 (X11 o Wayland con DRI/Cairo)',
      compat_linux_2: 'Flatpak: Runtime org.gnome.Platform 47 (dependencias incluidas automáticamente)',
      compat_linux_3: '.deb / código fuente: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject y pycairo',
      compat_linux_4: 'Espacio en disco: ~25 MB · Funciona sin conexión con caché JSON local',
      compat_win_short: 'Windows 10 / 11 (64 bits)',
      compat_win_1: 'Arquitectura: x86_64 (64 bits) · Windows 10 u 11',
      compat_win_2: 'Sin dependencias externas: GTK 4 / Cairo o motor Flutter integrados en .exe y .zip',
      compat_win_3: 'Instalación por usuario (no requiere permisos de administrador)',
      compat_win_4: 'Ediciones: Layout Zorin OS (GTK 4) y Layout Material You (Flutter)',
      compat_win_5: 'Espacio requerido: ~30 MB (Flutter) a ~65 MB (GTK 4) en disco',
      compat_android_short: 'Android 7.0+ (API 24–35)',
      compat_android_1: 'Sistema mínimo: Android 7.0 Nougat (API 24) hasta Android 15 (API 35)',
      compat_android_2: 'Dependencias: Ninguna (APK firmado compilado de forma nativa en Kotlin + Jetpack Compose)',
      compat_android_3: 'Permisos mínimos: Internet (cotizaciones) e Instalar paquetes (solo al actualizar desde la app)',
      compat_android_4: 'Cero telemetría y sin necesidad de Google Play Services',
      compat_android_5: 'Espacio requerido: ~10 MB de almacenamiento libre',
      compat_apple_short: 'iPhone/iPad (Sideload) · Mac arm64/x64',
      compat_apple_1: 'iOS (iPhone/iPad): iOS 15 o posterior, 64 bits · Instalación con Sideloadly, AltStore Classic o SideStore',
      compat_apple_2: 'Cifrado iOS: Sin cifrado propietario (ITSAppUsesNonExemptEncryption = false)',
      compat_apple_3: 'macOS: macOS 12 o posterior, Apple Silicon o Intel, mediante .dmg (sin certificado de pago de Apple)',
      compat_apple_4: 'Dependencias externas: Ninguna (motor Flutter y bibliotecas incluidos)',
      compat_apple_5: 'Espacio requerido: ~20 MB (iOS) / ~45 MB (macOS) libres',
      install_toggle_title: 'Instrucciones completas de instalación (Linux, Windows, Android, iOS y macOS)',
      inst_linux_p: 'En Debian, Ubuntu o Zorin OS, haz doble clic en el paquete .deb o instálalo en terminal:',
      inst_linux_flatpak: 'Para instalar el paquete universal Flatpak:',
      inst_linux_tar: 'O ejecútalo directamente desde el paquete portátil (.tar.gz):',
      inst_win_p: '1. Descarga el instalador (-setup.exe) y ábrelo. La instalación es automática y no pide permisos de administrador.',
      inst_win_smartscreen: '2. Si Windows Defender SmartScreen muestra una alerta ("Windows protegió su PC"), haz clic en "Más información" → "Ejecutar de todas formas". Para el .zip portátil, extrae y abre CoinCalc.exe.',
      inst_android_p: '1. Descarga CoinCalc-android-kotlin.apk en tu teléfono y toca el archivo para abrirlo.',
      inst_android_perm: '2. La primera vez, si Android bloquea la instalación, toca Ajustes → Permitir desde esta fuente y confirma Instalar. Las próximas versiones se guiarán desde CoinCalc.',
      inst_ios_p: '1. Necesitas un ordenador, un cable, una cuenta de Apple (la gratuita sirve) y iOS 15 o posterior. Descarga CoinCalc-iOS-unsigned.ipa en el ordenador.',
      inst_ios_load: '2. Instala Sideloadly en Windows o Mac. En Windows, instala también iTunes e iCloud desde el sitio de Apple, no desde Microsoft Store. Conecta el iPhone o iPad, arrastra CoinCalc-iOS-unsigned.ipa a Sideloadly, introduce tu cuenta de Apple e inicia.',
      inst_ios_dev: '3. En iOS 16 o posterior, ve a Ajustes → Privacidad y seguridad → Modo de desarrollador, al final de la lista, actívalo y reinicia el dispositivo.',
      inst_ios_trust: '4. Ve a Ajustes → General → VPN y gestión de dispositivos, toca tu cuenta de Apple y luego Confiar. Después, abre CoinCalc.',
      inst_ios_renew: '5. Con una cuenta gratuita, la app deja de abrirse a los 7 días y el límite es de 3 apps instaladas así. Para renovarla, repite el paso 2 con la misma cuenta, sin borrar la app. AltStore Classic y SideStore son alternativas que renuevan las apps en segundo plano.',
      inst_macos_p: '1. Requiere macOS 12 o posterior. Descarga y abre CoinCalc-macOS.dmg, y arrastra CoinCalc a la carpeta Aplicaciones.',
      inst_macos_warn: '2. Abre CoinCalc. macOS muestra un aviso porque la app no tiene el certificado de pago de Apple. Cierra el aviso sin mover la app a la papelera.',
      inst_macos_gate: '3. Ve a Ajustes del Sistema → Privacidad y seguridad, baja hasta Seguridad y haz clic en Abrir igualmente. El botón está disponible durante aproximadamente una hora. Confirma con tu contraseña. Solo hace falta la primera vez que abres cada versión.',
      inst_macos_term: '4. Si macOS dice que la app está dañada o el botón no aparece, vuelve a descargar el archivo desde esta página. Si continúa, ejecuta en Terminal:',
      inst_apple_help: 'Ayuda oficial:',
      shots_title: 'Demostraciones',
      shots_sub: 'Elige una plataforma y toca una imagen para ampliarla. Capturas reales de CoinCalc v0.5.3.',
      shot_hero: 'CoinCalc en Linux con dólares, reales y un gráfico anual',
      shot_exchange: 'Convierte monedas en el modo Cambio',
      shot_pay: 'Consulta el coste con tarjeta en el modo Pagar',
      shot_quotes: 'Elige la fuente del tipo de cambio',
      shot_history: 'Cambia la fuente del gráfico',
      shot_three: 'Compara tres monedas',
      shot_four: 'Consulta cuatro monedas a la vez',
      shot_tax: 'Consulta las deducciones de Wise',
      shot_calc: 'Calcula sin salir de la conversión',
      shot_light: 'Prueba el tema claro',
      shot_color: 'Personaliza los colores del gráfico',
      shot_glass: 'Convierte con el tema Glass',
      shot_previous: 'Imagen anterior',
      shot_next: 'Imagen siguiente',
      shot_close: 'Cerrar imagen',
      fb_title: 'Comentarios y Soporte',
      fb_sub: 'Envía un correo directamente desde el formulario o abre un issue público en GitHub.',
      fb_email_tab: 'Enviar comentarios por correo (en esta página)',
      fb_type_lbl: 'Tipo (obligatorio)',
      fb_opt_feedback: 'Sugerencia / Comentario',
      fb_opt_bug: 'Reportar Error (Bug)',
      fb_opt_feature: 'Nueva Función',
      fb_reply_lbl: 'Tu correo para respuesta (opcional)',
      fb_subj_lbl: 'Asunto (obligatorio)',
      fb_msg_lbl: 'Mensaje (obligatorio)',
      fb_send_btn: 'Enviar Comentario',
      fb_gh_title: 'GitHub Issues',
      fb_gh_desc: '¿Prefieres seguimiento público o adjuntar capturas? Abre un issue directamente en el repositorio oficial de CoinCalc.',
      fb_gh_new: 'Abrir nuevo Issue',
      fb_gh_list: 'Ver Issues abiertos',
      fb_err_required: 'Completa el asunto y el mensaje antes de enviar.',
      fb_sending: 'Enviando comentario...',
      fb_sent: '¡Comentario enviado con éxito!',
      fb_fail_title: 'No se pudo enviar el correo',
      fb_fail_body: 'Este correo no pudo enviarse. ¿Deseas abrir un issue en GitHub?',
      fb_fail_yes: 'Sí',
      fb_fail_cancel: 'Cancelar',
      detected_prefix: 'Sistema detectado:',
      footer_license: 'Licencia MIT · Desarrollado por',
      footer_assist: 'con ayuda de Antigravity (Gemini 4 Hydrogen)',
      nav_theme_title: 'Cambiar tema',
      dl_linux_tar_btn: '.tar.gz (Portátil)',
      dl_win_gtk_exe: 'Instalador (.exe) · Layout Zorin OS (GTK 4)',
      dl_win_gtk_zip: 'Portátil (.zip) · Layout Zorin OS (GTK 4)',
      dl_win_flu_exe: 'Instalador (.exe) · Layout Material You (Flutter)',
      dl_win_flu_zip: 'Portátil (.zip) · Layout Material You (Flutter)',
      dl_android_btn: 'Descargar APK Firmado (.apk)',
      fb_reply_ph: 'tu@ejemplo.com',
      fb_subj_ph: 'Resumen de tu mensaje',
      fb_msg_ph: 'Escribe aquí tu sugerencia, duda o detalles del error...',
      ch_stable: 'Estable (Recomendada)',
      ch_experimental: 'Experimental',
      dl_android_stable_btn: 'Descargar APK Estable (.apk)',
      dl_android_exp_btn: 'Experimental (.apk)',
    },
    de: {
      exp_only: "Nur experimentell",
      exp_warning: "Diese Version kann Fehler enthalten.",
      exp_untested: "Der Entwickler hat diese Version noch nicht persönlich getestet.",
      exp_report: "Problem melden",
      nav_features: 'Funktionen',
      nav_downloads: 'Downloads',
      nav_screenshots: 'Demos',
      nav_feedback: 'Feedback',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Keine Telemetrie · Offline-Cache',
      hero_title: 'Plattformübergreifender Währungs-, Krypto-Umrechner & Rechner',
      hero_sub: 'Vergleichen Sie bis zu 4 Währungen gleichzeitig mit Fiat- & Krypto-Quellen, Wise-Gebührenübersicht, Mathe-Ausdrücken und Verlaufsdiagrammen.',
      hero_cta_os: 'Stabile Version laden',
      hero_cta_exp: 'Testversion laden',
      hero_cta_repo: 'Auf GitHub ansehen',
      hero_cta_releases: 'Alle Releases',
      features_title: 'Hauptfunktionen',
      features_sub: 'Entwickelt für Schnelligkeit, Genauigkeit und volle Privatsphäre auf Desktop & Mobil.',
      f1_title: '2 bis 4 gemischte Fiat- & Krypto-Spalten',
      f1_desc: 'Fiat-Quellen (Wise, Yahoo, BCB PTAX, Bank of Canada, Frankfurter, AwesomeAPI, ExchangeRate-API) und Krypto-Quellen (CoinGecko, Binance, Kraken, Yahoo Crypto) laufen parallel.',
      f2_title: 'Wise-Gebühren & Steuern im Detail',
      f2_desc: 'Wechseln Sie zwischen Mittelkurs und „Mit Steuer“, inklusive abgezogenem Betrag und Prozentwert unterhalb des Resultats bei verankerter 1. Spalte.',
      f3_title: 'Integrierter Rechner & Untereinheiten',
      f3_desc: 'Berechnen Sie Ausdrücke wie 150 + 45 oder (200 * 1.15) direkt im Feld, klappen Sie das Tastenfeld beim Fokussieren aus und nutzen Sie sat, Gwei, lamport und litoshi.',
      f4_title: 'Interaktive Diagramme & Offline-Cache',
      f4_desc: 'Zeiträume 1h, 24h, Woche, Monat, Jahr und Jahrzehnt mit Min/Max/Änderung % und Tooltip. Lokaler JSON-Cache funktioniert auch offline.',
      dl_title: 'Downloads & Releases',
      dl_sub: 'Die stabile Version ist für den Alltag empfohlen. Die experimentelle Version enthält neue Funktionen im Test und kann Fehler aufweisen.',
      dl_release_btn: 'Neuestes Release',
      dl_linux_desc: 'Natives Zorin OS / GNOME GTK 4 + Libadwaita Design mit Tastenkürzeln.',
      dl_win_desc: 'Wählen Sie Installer (.exe) oder portables Paket (.zip) mit Zorin OS Layout (GTK 4) oder Material You Layout (Flutter).',
      dl_android_desc: 'Native Jetpack Compose App mit Standard-Glassmorphism-Design, Canvas-Diagrammen und signierter APK.',
      dl_apple_desc: 'Kostenlose Pakete für iPhone/iPad (Sideload) und Apple Silicon / Intel Mac.',
      dl_macos_btn: 'macOS laden (.dmg)',
      dl_ios_btn: 'iOS Sideload laden (.ipa)',
      compat_title: 'Kompatibilität & Systemanforderungen',
      compat_sub: 'Klicken Sie auf ein System, um Mindestanforderungen, Architektur und Abhängigkeiten anzuzeigen.',
      compat_details_btn: 'Anforderungen ▾',
      compat_linux_short: 'Zorin 18+ · Ubuntu · Fedora · Arch',
      compat_linux_1: 'Architektur: x86_64 / arm64 (X11 oder Wayland mit DRI/Cairo)',
      compat_linux_2: 'Flatpak: Runtime org.gnome.Platform 47 (alle Abhängigkeiten enthalten)',
      compat_linux_3: '.deb / Quellcode: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject & pycairo',
      compat_linux_4: 'Speicher: ~25 MB · Offline-fähig dank lokalem JSON-Cache',
      compat_win_short: 'Windows 10 / 11 (64-Bit)',
      compat_win_1: 'Architektur: x86_64 (64-Bit) · Windows 10 oder Windows 11',
      compat_win_2: 'Keine externen Abhängigkeiten: GTK 4 / Cairo bzw. Flutter bereits in .exe & .zip gebündelt',
      compat_win_3: 'Installation pro Benutzer (kein Administratorpasswort nötig)',
      compat_win_4: 'Editionen: Zorin OS Layout (GTK 4) und Material You Layout (Flutter)',
      compat_win_5: 'Speicherbedarf: ~30 MB (Flutter) bis ~65 MB (GTK 4) frei',
      compat_android_short: 'Android 7.0+ (API 24–35)',
      compat_android_1: 'Mindestsystem: Android 7.0 Nougat (API 24) bis Android 15 (API 35)',
      compat_android_2: 'Abhängigkeiten: Keine (signierte APK nativ in Kotlin + Jetpack Compose kompiliert)',
      compat_android_3: 'Minimale Rechte: Internet (Kurse) & Pakete installieren (nur beim In-App-Update)',
      compat_android_4: 'Keine Telemetrie und keine Google Play Services erforderlich',
      compat_android_5: 'Speicherbedarf: ~10 MB freier Speicherplatz',
      compat_apple_short: 'iPhone/iPad (Sideload) · Mac arm64/x64',
      compat_apple_1: 'iOS (iPhone/iPad): iOS 15 oder neuer, 64-Bit · Installation mit Sideloadly, AltStore Classic oder SideStore',
      compat_apple_2: 'iOS-Verschlüsselung: Keine proprietäre Verschlüsselung (ITSAppUsesNonExemptEncryption = false)',
      compat_apple_3: 'macOS: macOS 12 oder neuer, Apple Silicon oder Intel, per .dmg (ohne kostenpflichtiges Apple-Zertifikat)',
      compat_apple_4: 'Externe Abhängigkeiten: Keine (Flutter-Engine bereits enthalten)',
      compat_apple_5: 'Speicherbedarf: ~20 MB (iOS) / ~45 MB (macOS) frei',
      install_toggle_title: 'Vollständige Installationsanleitung (Linux, Windows, Android, iOS & macOS)',
      inst_linux_p: 'Unter Debian, Ubuntu oder Zorin OS das .deb-Paket per Doppelklick oder Terminal installieren:',
      inst_linux_flatpak: 'Universelles Flatpak-Paket installieren:',
      inst_linux_tar: 'Oder direkt aus dem portablen Archiv (.tar.gz) starten:',
      inst_win_p: '1. Laden Sie den Installer (-setup.exe) herunter und starten Sie ihn. Die Installation läuft automatisch ohne Admin-Rechte.',
      inst_win_smartscreen: '2. Falls Windows Defender SmartScreen warnt („Der Computer wurde durch Windows geschützt“), klicken Sie auf „Weitere Informationen“ → „Trotzdem ausführen“. Für .zip einfach entpacken und CoinCalc.exe öffnen.',
      inst_android_p: '1. Laden Sie CoinCalc-android-kotlin.apk auf das Smartphone und tippen Sie auf die Datei.',
      inst_android_perm: '2. Erlauben Sie beim ersten Mal unter Einstellungen → Aus dieser Quelle zulassen die Installation und tippen Sie auf Installieren. Künftige Updates führt CoinCalc direkt durch.',
      inst_ios_p: '1. Sie benötigen einen Computer, ein Kabel, einen Apple Account (ein kostenloser genügt) und iOS 15 oder neuer. Laden Sie CoinCalc-iOS-unsigned.ipa auf den Computer.',
      inst_ios_load: '2. Installieren Sie Sideloadly unter Windows oder auf dem Mac. Unter Windows installieren Sie auch iTunes und iCloud von der Apple-Website, nicht aus dem Microsoft Store. Schließen Sie das iPhone oder iPad an, ziehen Sie CoinCalc-iOS-unsigned.ipa in Sideloadly, geben Sie Ihren Apple Account ein und starten Sie.',
      inst_ios_dev: '3. Unter iOS 16 oder neuer öffnen Sie Einstellungen → Datenschutz & Sicherheit → Entwicklermodus am Ende der Liste, aktivieren ihn und starten das Gerät neu.',
      inst_ios_trust: '4. Öffnen Sie Einstellungen → Allgemein → VPN und Geräteverwaltung, tippen Sie auf Ihren Apple Account und dann auf Vertrauen. Öffnen Sie danach CoinCalc.',
      inst_ios_renew: '5. Mit einem kostenlosen Account lässt sich die App nach 7 Tagen nicht mehr öffnen, und höchstens 3 Apps können so installiert sein. Zum Erneuern wiederholen Sie Schritt 2 mit demselben Account, ohne die App zu löschen. AltStore Classic und SideStore sind Alternativen, die Apps im Hintergrund erneuern.',
      inst_macos_p: '1. Erfordert macOS 12 oder neuer. Laden und öffnen Sie CoinCalc-macOS.dmg und ziehen Sie CoinCalc in „Programme“.',
      inst_macos_warn: '2. Öffnen Sie CoinCalc. macOS zeigt eine Warnung, weil die App kein kostenpflichtiges Apple-Zertifikat hat. Schließen Sie die Warnung, ohne die App in den Papierkorb zu legen.',
      inst_macos_gate: '3. Öffnen Sie Systemeinstellungen → Datenschutz & Sicherheit, scrollen Sie zu „Sicherheit“ und klicken Sie auf „Dennoch öffnen“. Die Taste ist etwa eine Stunde lang verfügbar. Bestätigen Sie mit Ihrem Passwort. Das ist nur beim ersten Öffnen jeder Version nötig.',
      inst_macos_term: '4. Meldet macOS, dass die App beschädigt ist, oder erscheint die Taste nicht, laden Sie die Datei erneut von dieser Seite. Hilft das nicht, führen Sie im Terminal aus:',
      inst_apple_help: 'Offizielle Hilfe:',
      shots_title: 'Demos',
      shots_sub: 'Plattform auswählen und zum Vergrößern auf ein Bild klicken. Originalaufnahmen von CoinCalc v0.5.3.',
      shot_hero: 'CoinCalc unter Linux mit US-Dollar, Real und Jahreschart',
      shot_exchange: 'Währungen im Modus „Wechseln“ umrechnen',
      shot_pay: 'Kartenkosten im Modus „Zahlen“ ansehen',
      shot_quotes: 'Kursquelle auswählen',
      shot_history: 'Datenquelle des Diagramms wechseln',
      shot_three: 'Drei Währungen vergleichen',
      shot_four: 'Vier Währungen auf einen Blick',
      shot_tax: 'Abzüge bei Wise prüfen',
      shot_calc: 'Beim Umrechnen direkt rechnen',
      shot_light: 'Helles Design ansehen',
      shot_color: 'Diagrammfarben anpassen',
      shot_glass: 'Umrechnen im Glass-Design',
      shot_previous: 'Vorheriges Bild',
      shot_next: 'Nächstes Bild',
      shot_close: 'Bild schließen',
      fb_title: 'Feedback & Support',
      fb_sub: 'Senden Sie eine E-Mail direkt über das Formular oder eröffnen Sie ein öffentliches Issue auf GitHub.',
      fb_email_tab: 'Feedback per E-Mail senden (direkt hier)',
      fb_type_lbl: 'Typ (erforderlich)',
      fb_opt_feedback: 'Vorschlag / Feedback',
      fb_opt_bug: 'Fehler melden (Bug)',
      fb_opt_feature: 'Funktionswunsch',
      fb_reply_lbl: 'Ihre Antwort-E-Mail (optional)',
      fb_subj_lbl: 'Betreff (erforderlich)',
      fb_msg_lbl: 'Nachricht (erforderlich)',
      fb_send_btn: 'Feedback senden',
      fb_gh_title: 'GitHub Issues',
      fb_gh_desc: 'Möchten Sie Probleme öffentlich verfolgen oder Screenshots anhängen? Öffnen Sie ein Issue im offiziellen Repository.',
      fb_gh_new: 'Neues Issue öffnen',
      fb_gh_list: 'Offene Issues ansehen',
      fb_err_required: 'Bitte Betreff und Nachricht ausfüllen.',
      fb_sending: 'Feedback wird gesendet...',
      fb_sent: 'Feedback erfolgreich gesendet!',
      fb_fail_title: 'E-Mail konnte nicht gesendet werden',
      fb_fail_body: 'Diese E-Mail konnte nicht gesendet werden. Möchten Sie stattdessen ein GitHub-Issue erstellen?',
      fb_fail_yes: 'Ja',
      fb_fail_cancel: 'Abbrechen',
      detected_prefix: 'Erkanntes System:',
      footer_license: 'MIT-Lizenz · Entwickelt von',
      footer_assist: 'mit Antigravity (Gemini 4 Hydrogen)',
      nav_theme_title: 'Design wechseln',
      dl_linux_tar_btn: '.tar.gz (Portabel)',
      dl_win_gtk_exe: 'Installer (.exe) · Zorin OS Layout (GTK 4)',
      dl_win_gtk_zip: 'Portabel (.zip) · Zorin OS Layout (GTK 4)',
      dl_win_flu_exe: 'Installer (.exe) · Material You Layout (Flutter)',
      dl_win_flu_zip: 'Portabel (.zip) · Material You Layout (Flutter)',
      dl_android_btn: 'Signierte APK laden (.apk)',
      fb_reply_ph: 'du@beispiel.de',
      fb_subj_ph: 'Kurze Zusammenfassung Ihrer Nachricht',
      fb_msg_ph: 'Schreiben Sie hier Ihren Vorschlag, Ihre Frage oder Fehlerdetails...',
      ch_stable: 'Stabil (Empfohlen)',
      ch_experimental: 'Experimentell',
      dl_android_stable_btn: 'Stabile APK laden (.apk)',
      dl_android_exp_btn: 'Experimentell (.apk)',
    },
    fr: {
      exp_only: "Version expérimentale uniquement",
      exp_warning: "Cette version peut contenir des erreurs.",
      exp_untested: "Le développeur n’a pas encore testé cette version personnellement.",
      exp_report: "Signaler un problème",
      nav_features: 'Fonctionnalités',
      nav_downloads: 'Téléchargements',
      nav_screenshots: 'Démonstrations',
      nav_feedback: 'Avis',
      nav_github: 'GitHub',
      hero_badge: 'MIT Open Source · Zéro Télémétrie · Cache Hors Ligne',
      hero_title: 'Convertisseur de Devises, Crypto et Calculatrice Multiplateforme',
      hero_sub: 'Comparez jusqu’à 4 devises simultanément avec sources fiat et crypto, détail des frais Wise, expressions mathématiques et graphiques historiques.',
      hero_cta_os: 'Télécharger la version stable',
      hero_cta_exp: 'Version expérimentale',
      hero_cta_repo: 'Voir sur GitHub',
      hero_cta_releases: 'Toutes les Releases',
      features_title: 'Fonctionnalités Principales',
      features_sub: 'Conçu pour la rapidité, la précision financière et la confidentialité sur Bureau et Mobile.',
      f1_title: '2 à 4 Colonnes Fiat + Crypto Mixtes',
      f1_desc: 'Les sources fiduciaires (Wise, Yahoo, BCB PTAX, Bank of Canada, Frankfurter, AwesomeAPI, ExchangeRate-API) et crypto (CoinGecko, Binance, Kraken, Yahoo Crypto) tournent simultanément.',
      f2_title: 'Détail des Frais et Taxes Wise',
      f2_desc: 'Basculez entre taux du marché et simulation « Avec taxe » affichant le montant exact déduit et le pourcentage sous la valeur convertie.',
      f3_title: 'Calculatrice Intégrée & Sous-Unités',
      f3_desc: 'Évaluez des expressions comme 150 + 45 ou (200 * 1.15) directement, affichez le pavé au focus et convertissez en sat, Gwei, lamport et litoshi.',
      f4_title: 'Graphiques Interactifs & Cache Hors Ligne',
      f4_desc: 'Périodes 1h, 24h, Semaine, Mois, Année et Décennie avec min/max/variation % et infobulles. Cache JSON local utilisable hors ligne.',
      dl_title: 'Téléchargements & Releases',
      dl_sub: 'Choisissez la version stable pour un usage quotidien. La version expérimentale propose des nouveautés en cours de test et peut contenir des erreurs.',
      dl_release_btn: 'Dernière Release',
      dl_linux_desc: 'Interface native Zorin OS / GNOME GTK 4 + Libadwaita avec raccourcis clavier.',
      dl_win_desc: 'Choisissez l’installateur (.exe) ou la version portable (.zip) en Layout Zorin OS (GTK 4) ou Layout Material You (Flutter).',
      dl_android_desc: 'App native Jetpack Compose avec thème par défaut Glassmorphism, graphiques Canvas et APK signé.',
      dl_apple_desc: 'Paquets gratuits compilés pour iPhone/iPad (sideload) et Apple Silicon / Intel Mac.',
      dl_macos_btn: 'Télécharger macOS (.dmg)',
      dl_ios_btn: 'Télécharger iOS Sideload (.ipa)',
      compat_title: 'Compatibilité & Prérequis par Système',
      compat_sub: 'Cliquez sur une plateforme pour afficher les prérequis système, l’architecture et les dépendances.',
      compat_details_btn: 'Voir prérequis ▾',
      compat_linux_short: 'Zorin 18+ · Ubuntu · Fedora · Arch',
      compat_linux_1: 'Architecture : x86_64 / arm64 (X11 ou Wayland avec DRI/Cairo)',
      compat_linux_2: 'Flatpak : Runtime org.gnome.Platform 47 (dépendances incluses automatiquement)',
      compat_linux_3: '.deb / sources : Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject et pycairo',
      compat_linux_4: 'Espace disque : ~25 Mo · Fonctionne hors ligne via cache JSON local',
      compat_win_short: 'Windows 10 / 11 (64 bits)',
      compat_win_1: 'Architecture : x86_64 (64 bits) · Windows 10 ou Windows 11',
      compat_win_2: 'Aucune dépendance externe : GTK 4 / Cairo ou moteur Flutter inclus dans .exe et .zip',
      compat_win_3: 'Installation utilisateur simple (sans droits administrateur requis)',
      compat_win_4: 'Éditions : Layout Zorin OS (GTK 4) et Layout Material You (Flutter)',
      compat_win_5: 'Espace requis : ~30 Mo (Flutter) à ~65 Mo (GTK 4) sur disque',
      compat_android_short: 'Android 7.0+ (API 24–35)',
      compat_android_1: 'Système minimal : Android 7.0 Nougat (API 24) à Android 15 (API 35)',
      compat_android_2: 'Dépendances : Aucune (APK signé compilé nativement en Kotlin + Jetpack Compose)',
      compat_android_3: 'Permissions minimales : Internet (taux) et Installer des paquets (uniquement lors d’une mise à jour)',
      compat_android_4: 'Zéro télémétrie et sans Google Play Services requis',
      compat_android_5: 'Espace requis : ~10 Mo d’espace libre',
      compat_apple_short: 'iPhone/iPad (Sideload) · Mac arm64/x64',
      compat_apple_1: 'iOS (iPhone/iPad) : iOS 15 ou version ultérieure, 64 bits · Installation avec Sideloadly, AltStore Classic ou SideStore',
      compat_apple_2: 'Chiffrement iOS : Aucun chiffrement propriétaire (ITSAppUsesNonExemptEncryption = false)',
      compat_apple_3: 'macOS : macOS 12 ou version ultérieure, Apple Silicon ou Intel, via .dmg (sans certificat Apple payant)',
      compat_apple_4: 'Dépendances externes : Aucune (moteur Flutter et bibliothèques inclus)',
      compat_apple_5: 'Espace requis : ~20 Mo (iOS) / ~45 Mo (macOS) libres',
      install_toggle_title: 'Instructions complètes d’installation (Linux, Windows, Android, iOS et macOS)',
      inst_linux_p: 'Sous Debian, Ubuntu ou Zorin OS, double-cliquez sur le .deb ou installez-le via terminal :',
      inst_linux_flatpak: 'Pour installer le paquet universel Flatpak :',
      inst_linux_tar: 'Ou lancez directement depuis l’archive portable (.tar.gz) :',
      inst_win_p: '1. Téléchargez l’installateur (-setup.exe) et exécutez-le. L’installation est automatique sans mot de passe administrateur.',
      inst_win_smartscreen: '2. Si Windows Defender SmartScreen affiche un avertissement, cliquez sur « Informations complémentaires » → « Exécuter quand même ». Pour le .zip portable, extrayez puis ouvrez CoinCalc.exe.',
      inst_android_p: '1. Téléchargez CoinCalc-android-kotlin.apk sur votre téléphone puis touchez le fichier.',
      inst_android_perm: '2. La première fois, autorisez l’installation depuis cette source dans Paramètres puis validez Installer. CoinCalc guidera les futures mises à jour.',
      inst_ios_p: '1. Il vous faut un ordinateur, un câble, un compte Apple (un compte gratuit suffit) et iOS 15 ou version ultérieure. Téléchargez CoinCalc-iOS-unsigned.ipa sur l’ordinateur.',
      inst_ios_load: '2. Installez Sideloadly sur Windows ou Mac. Sous Windows, installez aussi iTunes et iCloud depuis le site d’Apple, et non depuis le Microsoft Store. Connectez l’iPhone ou l’iPad, faites glisser CoinCalc-iOS-unsigned.ipa dans Sideloadly, saisissez votre compte Apple et lancez l’installation.',
      inst_ios_dev: '3. Sous iOS 16 ou version ultérieure, ouvrez Réglages → Confidentialité et sécurité → Mode développeur, en bas de la liste, activez-le et redémarrez l’appareil.',
      inst_ios_trust: '4. Ouvrez Réglages → Général → VPN et gestion de l’appareil, touchez votre compte Apple, puis Faire confiance. Ouvrez ensuite CoinCalc.',
      inst_ios_renew: '5. Avec un compte gratuit, l’app ne s’ouvre plus après 7 jours et la limite est de 3 apps installées ainsi. Pour renouveler, répétez l’étape 2 avec le même compte, sans supprimer l’app. AltStore Classic et SideStore sont des alternatives qui renouvellent les apps en arrière-plan.',
      inst_macos_p: '1. Nécessite macOS 12 ou version ultérieure. Téléchargez et ouvrez CoinCalc-macOS.dmg, puis glissez CoinCalc dans Applications.',
      inst_macos_warn: '2. Ouvrez CoinCalc. macOS affiche un avertissement, car l’app n’a pas le certificat Apple payant. Fermez l’avertissement sans placer l’app dans la corbeille.',
      inst_macos_gate: '3. Ouvrez Réglages Système → Confidentialité et sécurité, faites défiler jusqu’à Sécurité et cliquez sur Ouvrir quand même. Le bouton reste disponible environ une heure. Confirmez avec votre mot de passe. Cela n’est nécessaire qu’à la première ouverture de chaque version.',
      inst_macos_term: '4. Si macOS indique que l’app est endommagée ou si le bouton n’apparaît pas, téléchargez de nouveau le fichier depuis cette page. Si le problème persiste, exécutez dans le Terminal :',
      inst_apple_help: 'Aide officielle :',
      shots_title: 'Démonstrations',
      shots_sub: 'Choisissez une plateforme et touchez une image pour l’agrandir. Captures réelles de CoinCalc v0.5.3.',
      shot_hero: 'CoinCalc sous Linux avec dollar, réal et graphique annuel',
      shot_exchange: 'Convertir des devises en mode Change',
      shot_pay: 'Voir le coût par carte en mode Payer',
      shot_quotes: 'Choisir la source du taux de change',
      shot_history: 'Changer la source du graphique',
      shot_three: 'Comparer trois devises',
      shot_four: 'Afficher quatre devises à la fois',
      shot_tax: 'Consulter les déductions de Wise',
      shot_calc: 'Calculer pendant la conversion',
      shot_light: 'Découvrir le thème clair',
      shot_color: 'Personnaliser les couleurs du graphique',
      shot_glass: 'Convertir avec le thème Glass',
      shot_previous: 'Image précédente',
      shot_next: 'Image suivante',
      shot_close: 'Fermer l’image',
      fb_title: 'Avis & Support',
      fb_sub: 'Envoyez un e-mail directement depuis le formulaire ci-dessous ou ouvrez une issue publique sur GitHub.',
      fb_email_tab: 'Envoyer un avis par e-mail (sur cette page)',
      fb_type_lbl: 'Type (obligatoire)',
      fb_opt_feedback: 'Suggestion / Avis',
      fb_opt_bug: 'Signaler un Bug',
      fb_opt_feature: 'Nouvelle Fonctionnalité',
      fb_reply_lbl: 'Votre e-mail de réponse (optionnel)',
      fb_subj_lbl: 'Objet (obligatoire)',
      fb_msg_lbl: 'Message (obligatoire)',
      fb_send_btn: 'Envoyer l’avis',
      fb_gh_title: 'GitHub Issues',
      fb_gh_desc: 'Vous préférez un suivi public ou joindre des captures ? Ouvrez une issue sur le dépôt officiel CoinCalc.',
      fb_gh_new: 'Ouvrir une Issue',
      fb_gh_list: 'Voir les Issues',
      fb_err_required: 'Veuillez renseigner l’objet et le message.',
      fb_sending: 'Envoi en cours...',
      fb_sent: 'Avis envoyé avec succès !',
      fb_fail_title: 'Échec de l’envoi de l’e-mail',
      fb_fail_body: 'Cet e-mail n’a pas pu être envoyé. Voulez-vous ouvrir une issue sur GitHub ?',
      fb_fail_yes: 'Oui',
      fb_fail_cancel: 'Annuler',
      detected_prefix: 'Système détecté :',
      footer_license: 'Licence MIT · Développé par',
      footer_assist: 'avec Antigravity (Gemini 4 Hydrogen)',
      nav_theme_title: 'Changer de thème',
      dl_linux_tar_btn: '.tar.gz (Portable)',
      dl_win_gtk_exe: 'Installateur (.exe) · Layout Zorin OS (GTK 4)',
      dl_win_gtk_zip: 'Portable (.zip) · Layout Zorin OS (GTK 4)',
      dl_win_flu_exe: 'Installateur (.exe) · Layout Material You (Flutter)',
      dl_win_flu_zip: 'Portable (.zip) · Layout Material You (Flutter)',
      dl_android_btn: 'Télécharger APK Signé (.apk)',
      fb_reply_ph: 'vous@exemple.com',
      fb_subj_ph: 'Résumé de votre message',
      fb_msg_ph: 'Écrivez ici votre suggestion, question ou détails du bogue...',
      ch_stable: 'Stable (Recommandée)',
      ch_experimental: 'Expérimentale',
      dl_android_stable_btn: 'Télécharger APK Stable (.apk)',
      dl_android_exp_btn: 'Expérimentale (.apk)',
    },
    ja: {
      exp_only: "実験版のみ",
      exp_warning: "不具合が含まれる可能性があります。",
      exp_untested: "開発者本人による動作確認はまだ済んでいません。",
      exp_report: "問題を報告",
      nav_features: '機能',
      nav_downloads: 'ダウンロード',
      nav_screenshots: 'デモ',
      nav_feedback: 'フィードバック',
      nav_github: 'GitHub',
      hero_badge: 'MIT オープンソース · テレメトリーなし · オフライン対応',
      hero_title: 'マルチプラットフォーム対応 通貨・暗号資産コンバーター＆電卓',
      hero_sub: '最大4通貨の同時比較、法定通貨・暗号資産の同時取得、Wise 手数料表示、数式入力、履歴チャートに対応。',
      hero_cta_os: '安定版をダウンロード',
      hero_cta_exp: '実験版をダウンロード',
      hero_cta_repo: 'GitHub で見る',
      hero_cta_releases: 'すべてのリリース',
      features_title: '主な機能',
      features_sub: 'デスクトップとモバイルの両方で高速・高精度・完全プライバシーを実現。',
      f1_title: '最大4通貨の法定・暗号資産同時比較',
      f1_desc: '法定通貨ソース（Wise・Yahoo・BCB PTAX・Bank of Canada・Frankfurter・AwesomeAPI・ExchangeRate-API）と暗号資産ソース（CoinGecko・Binance・Kraken・Yahoo Crypto）を同時実行します。',
      f2_title: 'Wise 手数料・概算税の詳細表示',
      f2_desc: '通常レートと「税込み」シミュレーションを切り替え、換算額の下に控除額と割合（%）を明示します。',
      f3_title: '内蔵数式電卓＆単位スケール切替',
      f3_desc: '150 + 45 や (200 * 1.15) などの数式入力、フォーカス時の折りたたみ式キーパッド、sat・Gwei・lamport・litoshi への切替に対応。',
      f4_title: '対話式チャート＆オフラインキャッシュ',
      f4_desc: '1時間・24時間・週間・月間・年間・10年グラフ（最小/最大/変動率・ツールチップ付き）。オフライン時もローカルキャッシュで動作。',
      dl_title: 'ダウンロード＆リリース',
      dl_sub: '普段使いには安定版がおすすめです。実験版ではテスト中の新機能を試せますが、不具合が生じることがあります。',
      dl_release_btn: '最新リリース',
      dl_linux_desc: 'Zorin OS / GNOME ネイティブの GTK 4 + Libadwaita UI とショートカット対応。',
      dl_win_desc: 'Zorin OS 風レイアウト（GTK 4）または Material You 風レイアウト（Flutter）のインストーラ（.exe）/ ポータブル版（.zip）。',
      dl_android_desc: '標準 Glassmorphism テーマ、Canvas グラフ搭載の Kotlin + Jetpack Compose ネイティブ版（署名済み APK）。',
      dl_apple_desc: 'iPhone/iPad（Sideload）および Apple Silicon / Intel Mac 向けの無料パッケージ。',
      dl_macos_btn: 'macOS をダウンロード (.dmg)',
      dl_ios_btn: 'iOS Sideload をダウンロード (.ipa)',
      compat_title: '対応環境・システム要件',
      compat_sub: '各プラットフォームをクリックすると最小要件・アーキテクチャ・依存関係を確認できます。',
      compat_details_btn: '要件を表示 ▾',
      compat_linux_short: 'Zorin 18+ · Ubuntu · Fedora · Arch',
      compat_linux_1: 'アーキテクチャ: x86_64 / arm64（X11 または Wayland + DRI/Cairo）',
      compat_linux_2: 'Flatpak: org.gnome.Platform 47 ランタイム（依存関係は自動同梱）',
      compat_linux_3: '.deb / ソース実行: Python 3.10+、GTK 4、Libadwaita 1.5+、PyGObject、pycairo',
      compat_linux_4: '必要容量: 約 25 MB · ローカル JSON キャッシュでオフライン対応',
      compat_win_short: 'Windows 10 / 11 (64ビット)',
      compat_win_1: 'アーキテクチャ: x86_64 (64ビット) · Windows 10 または Windows 11',
      compat_win_2: '外部依存なし: GTK 4 / Cairo または Flutter エンジンを .exe と .zip に同梱',
      compat_win_3: 'ユーザー権限のみで簡単インストール可能（管理者パスワード不要）',
      compat_win_4: 'エディション: Zorin OS Layout (GTK 4) / Material You Layout (Flutter)',
      compat_win_5: '必要容量: 約 30 MB (Flutter) 〜 約 65 MB (GTK 4) の空き容量',
      compat_android_short: 'Android 7.0+ (API 24–35)',
      compat_android_1: '対応 OS: Android 7.0 Nougat (API 24) 〜 Android 15 (API 35)',
      compat_android_2: '外部依存なし: Kotlin + Jetpack Compose でネイティブビルドされた署名済み APK',
      compat_android_3: '最小限の権限: インターネット（レート取得）およびパッケージインストール（アプリ内更新時のみ）',
      compat_android_4: 'テレメトリーなし・Google Play 開発者サービス不要',
      compat_android_5: '必要容量: 約 10 MB の空きストレージ',
      compat_apple_short: 'iPhone/iPad (Sideload) · Mac arm64/x64',
      compat_apple_1: 'iOS (iPhone/iPad): iOS 15 以降、64 ビット · Sideloadly、AltStore Classic、SideStore のいずれかでインストール',
      compat_apple_2: 'iOS 暗号化申告: 独自の非免除暗号を使用しない（ITSAppUsesNonExemptEncryption = false）',
      compat_apple_3: 'macOS: macOS 12 以降、Apple シリコンまたは Intel、.dmg 形式（有料の Apple 証明書なし）',
      compat_apple_4: '外部依存なし: Flutter エンジンおよび必要ライブラリを同梱',
      compat_apple_5: '必要容量: 約 20 MB (iOS) / 約 45 MB (macOS) の空き容量',
      install_toggle_title: 'インストール手順（Linux・Windows・Android・iOS・macOS）',
      inst_linux_p: 'Debian・Ubuntu・Zorin OS では .deb をダブルクリックするか端末から実行します:',
      inst_linux_flatpak: 'ユニバーサル Flatpak パッケージのインストール:',
      inst_linux_tar: 'ポータブルアーカイブ（.tar.gz）からの直接起動:',
      inst_win_p: '1. インストーラ（-setup.exe）をダウンロードして実行します（管理者権限不要・自動インストール）。',
      inst_win_smartscreen: '2. Windows Defender SmartScreen の警告が出た場合は「詳細情報」→「実行」をクリックします。.zip 版は展開して CoinCalc.exe を開くだけです。',
      inst_android_p: '1. 端末で CoinCalc-android-kotlin.apk をダウンロードしてタップします。',
      inst_android_perm: '2. 初回のみ「この提供元を許可」を有効にして「インストール」を押してください。次回以降はアプリ内から更新できます。',
      inst_ios_p: '1. パソコン、ケーブル、Apple アカウント（無料で可）、iOS 15 以降が必要です。パソコンに CoinCalc-iOS-unsigned.ipa をダウンロードします。',
      inst_ios_load: '2. Windows または Mac に Sideloadly をインストールします。Windows では、Microsoft Store 版ではなく Apple のサイトから iTunes と iCloud もインストールします。iPhone または iPad を接続し、CoinCalc-iOS-unsigned.ipa を Sideloadly にドラッグして Apple アカウントを入力し、開始します。',
      inst_ios_dev: '3. iOS 16 以降では、「設定 → プライバシーとセキュリティ」の一番下にある「デベロッパモード」をオンにし、デバイスを再起動します。',
      inst_ios_trust: '4. 「設定 → 一般 → VPNとデバイス管理」で自分の Apple アカウントをタップし、「信頼」を選びます。その後、CoinCalc を開きます。',
      inst_ios_renew: '5. 無料アカウントでは、7 日後にアプリが開けなくなります。この方法で入れられるアプリは 3 個までです。更新するには、アプリを削除せずに同じアカウントで手順 2 を繰り返します。AltStore Classic と SideStore は、バックグラウンドでアプリを更新できる代替手段です。',
      inst_macos_p: '1. macOS 12 以降が必要です。CoinCalc-macOS.dmg をダウンロードして開き、CoinCalc を「アプリケーション」フォルダへドラッグします。',
      inst_macos_warn: '2. CoinCalc を開きます。有料の Apple 証明書がないため、macOS が警告を表示します。アプリをゴミ箱に入れずに警告を閉じます。',
      inst_macos_gate: '3. 「システム設定 → プライバシーとセキュリティ」の「セキュリティ」までスクロールし、「このまま開く」をクリックします。ボタンは約 1 時間表示されます。パスワードを入力して確認します。この操作は、各バージョンを初めて開くときだけ必要です。',
      inst_macos_term: '4. アプリが壊れていると表示される場合やボタンが表示されない場合は、このページからファイルをもう一度ダウンロードします。それでも解決しない場合は、ターミナルで次を実行します。',
      inst_apple_help: '公式ヘルプ：',
      shots_title: 'デモ',
      shots_sub: 'プラットフォームを選び、画像をタップすると拡大できます。CoinCalc v0.5.3 の実際の画面です。',
      shot_hero: 'Linux 版 CoinCalc の米ドル・ブラジルレアル換算と年間チャート',
      shot_exchange: '「両替」モードで通貨を換算',
      shot_pay: '「支払い」モードでカード利用時の費用を確認',
      shot_quotes: '為替レートの取得元を選択',
      shot_history: 'チャートのデータ提供元を変更',
      shot_three: '3 通貨を比較',
      shot_four: '4 通貨を一度に表示',
      shot_tax: 'Wise の控除額を確認',
      shot_calc: '換算中に電卓を使用',
      shot_light: 'ライトテーマで表示',
      shot_color: 'チャートの色を変更',
      shot_glass: 'Glass テーマで換算',
      shot_previous: '前の画像',
      shot_next: '次の画像',
      shot_close: '画像を閉じる',
      fb_title: 'フィードバック＆サポート',
      fb_sub: '下のフォームからメール送信するか、GitHub で公開 Issue を作成できます。',
      fb_email_tab: 'このページからメールで送信',
      fb_type_lbl: '種類（必須）',
      fb_opt_feedback: 'ご提案 / フィードバック',
      fb_opt_bug: '不具合を報告 (Bug)',
      fb_opt_feature: '新機能のリクエスト',
      fb_reply_lbl: '返信先メールアドレス（任意）',
      fb_subj_lbl: '件名（必須）',
      fb_msg_lbl: 'メッセージ（必須）',
      fb_send_btn: 'フィードバックを送信',
      fb_gh_title: 'GitHub Issues',
      fb_gh_desc: '公開でのトラッキングや画像添付を希望する場合は、公式リポジトリで Issue を作成してください。',
      fb_gh_new: '新しい Issue を作成',
      fb_gh_list: 'Issue 一覧を見る',
      fb_err_required: '件名とメッセージを入力してください。',
      fb_sending: '送信中...',
      fb_sent: 'フィードバックが送信されました！',
      fb_fail_title: 'メール送信に失敗しました',
      fb_fail_body: 'このメールを送信できませんでした。代わりに GitHub で Issue を作成しますか？',
      fb_fail_yes: 'はい',
      fb_fail_cancel: 'キャンセル',
      detected_prefix: '検出された OS:',
      footer_license: 'MIT ライセンス · 開発:',
      footer_assist: 'Antigravity (Gemini 4 Hydrogen) の支援で構築',
      nav_theme_title: 'テーマ切替',
      dl_linux_tar_btn: '.tar.gz (ポータブル)',
      dl_win_gtk_exe: 'インストーラ (.exe) · Zorin OS Layout (GTK 4)',
      dl_win_gtk_zip: 'ポータブル (.zip) · Zorin OS Layout (GTK 4)',
      dl_win_flu_exe: 'インストーラ (.exe) · Material You Layout (Flutter)',
      dl_win_flu_zip: 'ポータブル (.zip) · Material You Layout (Flutter)',
      dl_android_btn: '署名済み APK をダウンロード (.apk)',
      fb_reply_ph: 'あなた@例.jp',
      fb_subj_ph: 'メッセージの件名',
      fb_msg_ph: 'ご提案・ご質問・不具合の詳細をご記入ください...',
      ch_stable: '安定版（推奨）',
      ch_experimental: '実験版 (Experimental)',
      dl_android_stable_btn: '安定版 APK をダウンロード',
      dl_android_exp_btn: '実験版 (.apk)',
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
    document.querySelectorAll('[data-i18n-alt]').forEach((el) => {
      el.alt = t(el.dataset.i18nAlt);
    });
    // Each language has its own screenshots, in a folder with the same file names.
    const folder = `assets/screenshots/${currentLang.slice(0, 2)}/`;
    document.querySelectorAll('.demo-link').forEach((link) => {
      const image = link.querySelector('img');
      link.href = image.src = link.getAttribute('href').replace(/^assets\/screenshots\/\w+\//, folder);
    });
    document.querySelectorAll('[data-i18n-placeholder]').forEach((el) => {
      const key = el.getAttribute('data-i18n-placeholder');
      const val = t(key);
      if (val) el.setAttribute('placeholder', val);
    });
    document.querySelectorAll('[data-i18n-title]').forEach((el) => {
      const key = el.getAttribute('data-i18n-title');
      const val = t(key);
      if (val) {
        el.setAttribute('title', val);
        el.setAttribute('aria-label', val);
      }
    });
    updateDetectedOsHint();
  }

  function detectOs() {
    const ua = navigator.userAgent || '';
    const platform = navigator.userAgentData?.platform || navigator.platform || '';
    const system = `${platform} ${ua}`;
    if (/Android/i.test(system)) return { id: 'android', label: 'Android (.apk)', asset: 'CoinCalc-android-kotlin.apk' };
    // iPadOS can request the desktop site and identify itself as a Mac.
    if (/iPhone|iPad|iPod/i.test(system) || (/Mac/i.test(platform) && navigator.maxTouchPoints > 1)) {
      return { id: 'apple', label: 'iOS (.ipa)', asset: 'CoinCalc-iOS-unsigned.ipa' };
    }
    if (/Macintosh|Mac OS X|MacIntel|macOS/i.test(system)) return { id: 'apple', label: 'macOS (.dmg)', asset: 'CoinCalc-macOS.dmg' };
    if (/Windows|Win32|Win64/i.test(system)) return { id: 'windows', label: 'Windows (.exe)', asset: 'CoinCalc-windows-x86_64-setup.exe' };
    if (/Linux/i.test(system)) return { id: 'linux', label: 'Linux (.deb / .flatpak)', asset: 'CoinCalc-linux-all.deb' };
    return null;
  }

  function prioritizePlatform(os) {
    if (!os) return;
    // Move the existing elements so keyboard navigation follows the visual order.
    document.querySelectorAll('.downloads-grid, .compat-grid').forEach((grid) => {
      const card = grid.querySelector(`[data-os="${os.id}"]`);
      if (card && card !== grid.firstElementChild) grid.prepend(card);
    });
    document.querySelector(`.dl-card[data-os="${os.id}"]`)?.classList.add('highlighted');
  }

  const downloadReleaseOrder = new WeakMap();

  function renderChannelNotices() {
    for (const card of document.querySelectorAll('.dl-card')) {
      card.querySelectorAll('.channel-notice').forEach(node => node.remove());
      const links = [...card.querySelectorAll('a[data-asset][href]:not([hidden])')];
      for (const group of card.querySelectorAll('.dl-subcard')) {
        group.hidden = !links.some(link => group.contains(link));
      }
      const platforms = card.dataset.os === 'apple' ? ['iOS', 'macOS'] : [card.dataset.os];
      for (const platform of platforms) {
        const packages = links.filter(link => card.dataset.os !== 'apple' ||
          link.dataset.asset.endsWith(platform === 'iOS' ? '.ipa' : '.dmg'));
        const preview = packages.find(link => link.dataset.channel === 'experimental');
        if (!preview) continue;
        const only = !packages.some(link => link.dataset.channel === 'stable');
        const notice = document.createElement('div');
        notice.className = 'channel-notice';
        notice.classList.toggle('preview-only', only);
        const heading = document.createElement('strong');
        const prefix = card.dataset.os === 'apple' ? platform + ' · ' : '';
        heading.textContent = prefix + t(only ? 'exp_only' : 'ch_experimental');
        notice.append(heading, ' ', t('exp_warning'));
        if (['windows', 'apple'].includes(card.dataset.os)) notice.append(' ', t('exp_untested'));
        const report = document.createElement('a');
        const tags = new Set(packages.filter(link => link.dataset.channel === 'experimental')
          .map(link => link.href.split('/download/')[1].split('/')[0]));
        const title = '[' + platform + ' · ' + [...tags].join(' / ') + '] ';
        report.href = 'https://github.com/' + REPO + '/issues/new?' + new URLSearchParams({ title });
        report.textContent = t('exp_report');
        report.target = '_blank';
        report.rel = 'noopener noreferrer';
        notice.append(' ', report);
        const buttons = preview.closest('.dl-buttons');
        if (card.dataset.os === 'android') preview.before(notice);
        else buttons.before(notice);
      }
    }
  }

  function updateDetectedOsHint() {
    renderChannelNotices();
    const os = detectOs();
    if (!os) return;
    const hint = document.getElementById('detected-os-hint');
    if (hint) hint.textContent = `${t('detected_prefix')} ${os.label}`;
    for (const [channel, id] of [['stable', 'smart-os-cta'], ['experimental', 'smart-os-exp-cta']]) {
      const button = document.getElementById(id);
      if (!button) continue;
      const windowsFlutter = 'CoinCalc-flutter-windows-setup.exe';
      const candidates = os.id !== 'windows' ? [os.asset]
        : channel === 'experimental' ? [windowsFlutter, os.asset] : [os.asset, windowsFlutter];
      let matched;
      for (const asset of candidates) {
        const link = document.querySelector(`[data-asset="${asset}"][data-channel="${channel}"]`);
        if (!link?.getAttribute('href') || link.hidden) continue;
        const order = downloadReleaseOrder.get(link) ?? Infinity;
        if (!matched || order < (downloadReleaseOrder.get(matched) ?? Infinity)) matched = link;
      }
      button.hidden = !matched;
      if (!matched) {
        button.href = '#downloads';
        button.removeAttribute('target');
        button.removeAttribute('rel');
        continue;
      }
      button.href = matched.href;
      button.target = '_blank';
      button.rel = 'noopener noreferrer';
    }
  }

  function setupDemos(os) {
    const picker = document.querySelector('.demo-switch');
    const buttons = picker.querySelectorAll('button');
    function selectPlatform(selected) {
      buttons.forEach((button) => {
        const active = selected === button;
        button.setAttribute('aria-pressed', String(active));
        document.getElementById(button.getAttribute('aria-controls')).hidden = !active;
      });
    }
    buttons.forEach((button) => button.addEventListener('click', () => selectPlatform(button)));
    selectPlatform(picker.querySelector(`[data-platform="${os?.id}"]`) || buttons[0]);
    picker.hidden = false;

    // Keep the original full-resolution links usable without dialog support.
    const viewer = document.getElementById('demo-viewer');
    if (!viewer.showModal) return;
    const image = viewer.querySelector('img');
    const title = document.getElementById('demo-title');
    const previous = document.getElementById('demo-previous');
    const next = document.getElementById('demo-next');
    let slides;
    let index;
    function showSlide(number) {
      if (!slides[number]) return;
      index = number;
      const slide = slides[index];
      image.src = slide.href;
      image.alt = slide.querySelector('img').alt;
      title.textContent = image.alt;
      previous.hidden = next.hidden = slides.length < 2;
      previous.disabled = next.disabled = false;
      // A disabled button loses the focus, and the arrow keys would stop working.
      if (index === 0 && document.activeElement === previous) next.focus();
      if (index === slides.length - 1 && document.activeElement === next) previous.focus();
      previous.disabled = index === 0;
      next.disabled = index === slides.length - 1;
    }
    document.querySelectorAll('.demo-link').forEach((link) => {
      link.addEventListener('click', (event) => {
        if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        const group = link.closest('.shots-grid');
        slides = group ? Array.from(group.querySelectorAll('.demo-link')) : [link];
        showSlide(slides.indexOf(link));
        viewer.showModal();
      });
    });
    previous.addEventListener('click', () => showSlide(index - 1));
    next.addEventListener('click', () => showSlide(index + 1));
    viewer.addEventListener('keydown', (event) => {
      if (event.key === 'ArrowLeft') showSlide(index - 1);
      if (event.key === 'ArrowRight') showSlide(index + 1);
    });
    viewer.addEventListener('click', (event) => {
      if (event.target === viewer) viewer.close();
    });
    viewer.addEventListener('close', () => image.removeAttribute('src'));
  }

  function formatApproxSize(bytes) {
    if (typeof bytes !== 'number' || !Number.isFinite(bytes) || bytes <= 0) {
      return '';
    }
    if (bytes < 1048576) {
      return `~${Math.round(bytes / 1024)} KB`;
    }
    return `~${(bytes / 1048576).toFixed(1)} MB`;
  }

  async function hydrateLatestRelease() {
    try {
      const resp = await fetch(`https://api.github.com/repos/${REPO}/releases?per_page=30`, {
        headers: { Accept: 'application/vnd.github+json' },
      });
      if (!resp.ok) return;
      const list = await resp.json();
      if (!Array.isArray(list) || list.length === 0) return;

      // Follow full pages so an older stable release can still be found.
      let page = 1;
      let response = resp;
      while (response.headers.get('link')?.includes('rel="next"')) {
        const next = await fetch(`https://api.github.com/repos/${REPO}/releases?per_page=30&page=${++page}`);
        if (!next.ok) return;
        const entries = await next.json();
        if (!Array.isArray(entries)) return;
        list.push(...entries);
        response = next;
      }

      const tagPattern = /^(?:(linux|android|windows|macos|ios)-)?v([0-9]+\.[0-9]+(?:\.[0-9]+){0,2})(?:-r([1-9][0-9]*))?$/;
      const aliases = {
        'CoinCalc-linux-all.deb': /^CoinCalc-linux-[\d.]+-amd64\.deb$/,
        'CoinCalc-linux-x86_64.flatpak': /^CoinCalc-linux-[\d.]+-x86_64\.flatpak$/,
        'CoinCalc-linux-x86_64.tar.gz': /^CoinCalc-linux-[\d.]+-x86_64\.tar\.gz$/,
        'CoinCalc-android-kotlin.apk': /^CoinCalc-android-[\d.]+\.apk$/,
        'CoinCalc-flutter-windows-setup.exe': /^CoinCalc-Windows-[\d.]+-x64-setup\.exe$/,
        'CoinCalc-flutter-windows.zip': /^CoinCalc-Windows-[\d.]+-x64\.zip$/,
        'CoinCalc-macOS.dmg': /^CoinCalc-macOS-[\d.]+\.dmg$/i,
        'CoinCalc-iOS-unsigned.ipa': /^CoinCalc-iOS-[\d.]+\.ipa$/i,
      };
      const releases = [];
      for (const entry of list) {
        const match = tagPattern.exec(entry?.tag_name);
        if (!match || entry.draft !== false || typeof entry.prerelease !== 'boolean') continue;
        const [, platform, version, revision = '0'] = match;
        const parts = version.split('.').map(Number);
        releases.push({ entry, platform, rank: [parts[0], parts[1], parts[2] ?? 0, parts[3] ?? 0, Number(revision)],
          version: 'v' + version + (revision === '0' ? '' : '-r' + revision),
          channel: entry.prerelease ? 'experimental' : 'stable' });
      }
      releases.sort((a, b) => {
        for (let i = 0; i < a.rank.length; i++) {
          if (a.rank[i] !== b.rank[i]) return b.rank[i] - a.rank[i];
        }
        return Number(Boolean(b.platform)) - Number(Boolean(a.platform));
      });

      if (!releases.length) return;
      const labels = new Map();
      for (const link of document.querySelectorAll('a[data-asset][data-channel]')) {
        const name = link.dataset.asset;
        const channel = link.dataset.channel;
        const card = link.closest('[data-os]').dataset.os;
        const platform = card === 'apple' ? (name.endsWith('.ipa') ? 'ios' : 'macos') : card;
        let matched = false;
        for (const [order, release] of releases.entries()) {
          if (release.channel !== channel || (release.platform && release.platform !== platform)) continue;
          const { entry } = release;
          const asset = (Array.isArray(entry.assets) ? entry.assets : []).find((asset) =>
            typeof asset?.name === 'string' &&
            (asset.name === name || (release.platform === platform && aliases[name]?.test(asset.name))) &&
            asset.browser_download_url === RELEASE_DOWNLOAD_PREFIX + entry.tag_name + '/' + asset.name &&
            formatApproxSize(asset.size));
          if (!asset) continue;
          matched = true;
          link.href = asset.browser_download_url;
          downloadReleaseOrder.set(link, order);
          link.title = release.version;
          const size = link.querySelector('[data-size-asset]');
          if (size) size.textContent = formatApproxSize(asset.size);
          const key = card + '-' + channel;
          if (!labels.has(key)) labels.set(key, new Set());
          const label = platform === 'ios' ? 'iOS ' : platform === 'macos' ? 'macOS ' : '';
          labels.get(key).add(label + release.version);
          if (card === 'android') {
            link.querySelector('[data-download-version]').textContent = ' · ' + release.version;
          }
          break;
        }
        if (!matched) {
          link.removeAttribute('href');
          link.hidden = true;
          const key = card + '-' + channel;
          if (!labels.has(key)) labels.set(key, new Set());
        }
      }
      for (const [key, versions] of labels) {
        const badge = document.querySelector('[data-ver-tag="' + key + '"]');
        if (badge) badge.textContent = [...versions].join(' · ');
      }
      const topStable = releases.find((r) => r.channel === 'stable' && !r.platform);
      if (topStable) {
        const navVer = document.getElementById('nav-version');
        if (navVer) navVer.textContent = topStable.version + ' Stable';
        const tagLink = document.getElementById('release-tag-link');
        const url = 'https://github.com/' + REPO + '/releases/tag/' + topStable.entry.tag_name;
        if (tagLink) tagLink.href = url;
      }
      updateDetectedOsHint();
    } catch (_) {
      // Keep static fallback URLs to /releases/download/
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
    const submitBtn = document.getElementById('fb-submit-btn');
    const modal = document.getElementById('fb-fail-modal');
    const cancelBtn = document.getElementById('fb-fail-cancel');
    const confirmBtn = document.getElementById('fb-fail-confirm');
    if (!form) return;

    let pendingIssueUrl = GITHUB_ISSUES_NEW_URL;

    if (cancelBtn && modal) {
      cancelBtn.addEventListener('click', () => {
        modal.hidden = true;
      });
    }
    if (confirmBtn && modal) {
      confirmBtn.addEventListener('click', () => {
        modal.hidden = true;
        window.open(pendingIssueUrl, '_blank', 'noopener,noreferrer');
      });
    }

    form.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const typeEl = document.getElementById('fb-type');
      const replyEl = document.getElementById('fb-reply');
      const subjEl = document.getElementById('fb-subject');
      const msgEl = document.getElementById('fb-message');

      const typeVal = (typeEl?.value || 'Feedback').replace(/[\r\n]/g, ' ').trim();
      const typeLabel = (typeEl?.selectedOptions?.[0]?.textContent || typeVal).replace(/[\r\n]/g, ' ').trim();
      const replyVal = (replyEl?.value || '').replace(/[\r\n]/g, '').trim();
      const subjVal = (subjEl?.value || '').replace(/[\r\n]/g, ' ').trim();
      const msgVal = (msgEl?.value || '').trim();

      if (!subjVal || !msgVal) {
        if (status) status.textContent = t('fb_err_required');
        return;
      }

      const ver = document.getElementById('nav-version')?.textContent || 'v0.5.2';
      const subject = `${typeLabel}: ${subjVal}`;
      const matchedErr = typeVal === 'Bug' ? detectProbableErrorCode(subjVal, msgVal) : null;
      const errBlock = matchedErr
        ? `Erro provável detectado: ${matchedErr.code} — ${matchedErr.name} (${matchedErr.desc})\n\n`
        : '';
      const contactLine = replyVal || 'Anônimo';
      const structuredMsg = [
        errBlock + msgVal,
        '',
        '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━',
        `Categoria: ${typeLabel}`,
        `E-mail para resposta: ${contactLine}`,
        `Plataforma: Web (${navigator.platform || 'Browser'}) • CoinCalc ${ver}`,
      ].join('\n');

      const labelMap = {
        Bug: 'report bug',
        Feature: 'suggest new features',
        Feedback: 'feedback',
      };
      const ghParams = new URLSearchParams({
        title: subject.slice(0, 120),
        body: msgVal.slice(0, 1800) + `\n\n---\nPlatform: Web (${ver})`,
        labels: labelMap[typeVal] || 'feedback',
      });
      pendingIssueUrl = `${GITHUB_ISSUES_NEW_URL}?${ghParams.toString()}`;

      const payload = {
        type: typeVal,
        subject: subject.slice(0, 140),
        _subject: `[CoinCalc ${ver}] ${subject}`.slice(0, 140),
        message: structuredMsg,
      };
      if (EMAIL_RE.test(replyVal)) {
        payload.email = replyVal;
      }

      if (status) status.textContent = t('fb_sending');
      if (submitBtn) submitBtn.disabled = true;
      try {
        const resp = await fetch(FORMSPREE_ENDPOINT, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Accept: 'application/json',
          },
          body: JSON.stringify(payload),
        });
        if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
        if (status) status.textContent = t('fb_sent');
        if (subjEl) subjEl.value = '';
        if (msgEl) msgEl.value = '';
      } catch (_) {
        if (status) status.textContent = '';
        if (modal) modal.hidden = false;
      } finally {
        if (submitBtn) submitBtn.disabled = false;
      }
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
    const os = detectOs();
    prioritizePlatform(os);
    applyLanguage(initialLang);
    setupDemos(os);
    setupThemeToggle();
    setupFeedbackForm();
    hydrateLatestRelease();
  });
})();
