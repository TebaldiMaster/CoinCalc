🌐 [English](../CHANGELOG.md) | **Português (Brasil)** | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Português - Brasil)

Todas as alterações relevantes do **CoinCalc** serão documentadas neste arquivo.

O formato segue o padrão [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
e este projeto adere ao [Versionamento Semântico (SemVer)](https://semver.org/spec/v2.0.0.html).

## Avisos (Warnings)

> Restrições não implementáveis impostas pelos sistemas operacionais, rastreadas em `WARNINGS.md`:
- **Android (`.apk`):** Fora da Google Play, o Android restringe a substituição silenciosa de APKs sem confirmação no instalador do sistema; na 1ª atualização, o CoinCalc guia a permissão *Instalar apps desconhecidos* e abre o instalador `.apk` diretamente.
- **iOS (`.ipa` Sideload):** O sandbox da Apple proíbe instalação programática de `.ipa` fora da App Store; ao detectar atualização, o CoinCalc exibe um tutorial passo a passo (`AltStore` / `SideStore` / `Sideloadly`, com re-assinatura a cada 7 dias em contas gratuitas) apontando para as GitHub Releases.
- **macOS (`.dmg`) e Windows Portátil (`.zip`):** Abre as GitHub Releases para download em vez de atualização silenciosa (`flatpak update` no Linux Flatpak). Na primeira abertura no macOS, libere o app em **Ajustes do Sistema → Privacidade e Segurança → Abrir Mesmo Assim**.

## [0.5.3] - Não lançada

### Novidades

- **Modos Câmbio e Pagar:** Pagar estima uma compra no exterior com o cartão escolhido em cada moeda. O total tem um **?** que lista a cotação, o acréscimo do emissor, os impostos, os benefícios, as fontes, as datas e o que estiver faltando.
- **Data da compra:** em Pagar, informe quando a compra foi feita. O app usa a cotação, a tarifa e os impostos registrados para aquele dia, mostra a data da cotação e, sem histórico, pede a sua cotação. A data volta para hoje quando você fecha o app.
- **Catálogo de tarifas de cartões:** cobre 62 mercados e 38 moedas, vem dentro do app e funciona sem internet. Quando a tarifa é desconhecida, o app mostra um subtotal e aceita os seus valores.
- **Preferências de atualização:** escolha quando atualizar as cotações e as tarifas, para todos os cartões, para uma moeda ou para um cartão. É possível revisar, cancelar e restaurar uma cópia anterior do catálogo.
- **Download do catálogo:** escolha entre baixar só o que mudou (padrão), só as moedas em uso ou o catálogo completo.
- **Privacidade da Wise:** o valor digitado só é enviado à Wise em Câmbio com **Com imposto** marcado. Você pode pedir uma pergunta antes do envio ou nunca enviar.
- **Política de privacidade** no app, abaixo da licença, em seis idiomas.

### Melhorias e correções

- A Wise não é mais usada como fonte alternativa automática.
- As taxas da Wise mostram só os impostos que a Wise diz cobrar, e incluem o imposto que a cotação dela omite em AED, INR, MXN e PHP.
- Quando uma fonte falha, o app diz qual foi e por quê, e oferece tentar de novo, usar o último dado válido ou continuar offline.
- **Ajuda** em três blocos: navegação, atualizações e diagnóstico (antes em Geral) e informações do app. O **?** da tela principal também abre **Sobre**.
- Quando uma caixinha volta de cripto para fiduciária e USD já está em uso, o app sorteia outra moeda livre em vez de repetir USD.
- **Linux, Windows, iOS e macOS:** uma segunda caixinha passada para cripto recebe outra criptomoeda em vez de repetir BTC.
- O botão **fx** copia a fórmula com o resultado e a sigla da moeda, como `10+5 USD = 15 USD`. Em Geral, em Comportamento do App, dá para escolher a sigla nos dois lados, em cada termo ou só a fórmula.
- **Android, iOS e macOS:** **Atualizar automaticamente** fica esmaecido até o app estar nas lojas oficiais. A verificação de atualizações continua funcionando, manual e ao abrir.
- **Ajuda de Pagar e da Wise:** cada custo agora mostra o valor sobre o qual incide, e a ajuda soma as parcelas até o total. Os impostos mostram a fonte, o início da vigência e a data da conferência. Quando o CoinCalc soma um imposto à tarifa da Wise, a tarifa e o imposto aparecem separados.
- **Pagar:** a linha abaixo do valor agora mostra só as partes do total, cada uma com uma sigla, como **COT**, **ACR** e **IOF**. O significado delas, a cotação, a fonte, a data e os avisos ficam no **?** da moeda.
- **Valores pequenos em cripto:** quando o valor fica abaixo das casas decimais escolhidas, a unidade muda para a menor, como **sat** no Bitcoin. Ela volta para a sua unidade quando o valor couber. É possível desligar isso no comportamento do app, nas configurações.
- **Android, Windows, iOS e macOS:** as dez moedas fiduciárias que só o Linux tinha agora estão disponíveis: CZK, HUF, ILS, AED, SAR, TWD, THB, IDR, MYR e PHP. Todos os apps têm as mesmas 38.
- **Nomes das moedas** agora aparecem em espanhol, alemão, francês e japonês, e a busca os encontra.
- **Windows e macOS:** as teclas da calculadora mantêm a altura em janelas largas, e o teclado inteiro cabe na tela.
- **Windows, macOS e iOS:** as moedas têm bandeiras no Windows, e os cartões de moeda seguem o visual do Linux e do Android.
- **Windows:** a área da carteira (fonte de cotação e tipo de transação) agora segue o visual do Linux e do Android.
- **Linux (Flatpak):** o atalho na área de trabalho agora é criado de verdade. Para isso, o pacote pode acessar a pasta da área de trabalho.
- **Android:** os valores não ficam mais em branco ao adicionar ou remover uma moeda.
- **Android e iOS:** ao abrir o gráfico, a tela agora desce até ele, com o celular em pé ou deitado.
- **Windows:** o app agora traz as bibliotecas do Visual C++ e os certificados raiz de que precisa. Em um Windows recém-instalado, ele não abria ou abria sem atualizar as tarifas dos cartões.
- **Windows:** a barra de fontes e as caixinhas de moeda não ficam mais cortadas em janelas de largura média.
- **Linux:** o app reconhece um atalho do CoinCalc na área de trabalho com qualquer grafia, como **COIN calc** ou **coin_calc**, e oculta o botão de criar atalho.
- O cálculo de todas as plataformas é feito no núcleo Rust compartilhado (ABI C 1.2).

## [0.5.2.1] - 2026-12-18

### Reestruturação técnica

- O núcleo compartilhado em Rust expõe a ABI C versionada 1.1. O Linux usa GTK e Python, o Android usa Jetpack Compose e Kotlin, e Windows, macOS e iOS usam Flutter e Dart. Os controles Câmbio e Pagar estão previstos para a v0.5.3.
- O atualizador verifica sistema operacional, canal e pacote compatível. Por padrão, procura versões estáveis. As notas da release abrem um formulário de feedback com plataforma, versão, revisão e commit do pacote preenchidos.
- A distribuição oficial da v0.5.2.1 para macOS e iOS está pendente. Para a v0.5.2.1, consulte as instruções de instalação e os checksums SHA-256 nas páginas das releases. [Linux](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) · [Android](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) · [Windows](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1).

## [0.5.2] - 2026-12-16

### Features Implementadas
- **Todas as Plataformas:**
  - **Imposto Local Dinâmico na Wise e Dedução Dupla ao Vivo:** Substituída a sigla fixa por siglas locais conforme o par de moedas (`IOF`, `GST / TCS`, `BSMV`, `Taxa Wise`), exibindo na mesma linha o desconto `-moeda original / -moeda destino (-%)` atualizado automaticamente ao digitar ou inverter (`⇄`), com quebra de linha dinâmica e ícone **`?`** explicativo.
  - **3 Botões de Cópia por Card (Resultado, Fórmula `𝑓𝑥`, Resumo + Fonte):** Adicionado o botão estilizado **`𝑓𝑥` Copiar fórmula** ao lado de **Copiar resultado** (avalia expressões antes de copiar) e **Copiar resumo + fonte**, com toasts/snackbars discretos no Mobile (*Resultado copiado com sucesso*, *Fórmula copiada com sucesso*, *Resumo + fonte copiado com sucesso*).
  - **Seletor de 10 Cores do Gráfico Dentro do Card:** Adicionado menu opaco **Personalizar cor** dentro do card da 2ª moeda (visível apenas no modo Gráficos) com 10 cores fixas (7 cores de destaque + cinza grafite, cinza claro e branco), desacoplado da cor de realce da interface e sem permitir cores repetidas.
  - **Sincronização Separada de Fonte e Cascata nos Gráficos:** Alterada **Troca automática de fonte nos gráficos** de flip switch para dropdown **Manual / Automático**, adicionada opção **Sincronizar fonte dos gráficos com cotações** com pergunta interativa na 1ª troca pelo seletor inferior **Fonte do gráfico**, desbloqueio da união de períodos no modo Automático com cascata inteligente e recuperação direta sem erro precoce.
  - **Pop-up Modal de Ajuda `?` e Bloqueio Visual de Moedas Repetidas:** Transformado o botão **`?`** em janela pop-up modal com seção retrátil **Atalhos**, e esmaecidas moedas já abertas em outras colunas para impedir seleção duplicada.
  - **Exclusão de Logs após 7 Dias e Envio Direto Formspree:** Adicionado switch dependente **Apagar logs após 7 dias** (ativado por padrão e esmaecido se salvar logs estiver desligado) e migrados todos os fluxos de erro, crash e feedback para Formspree (`https://formspree.io/f/xbgykaap`), eliminando `mailto:`.
- **Desktop:**
  - **Linux (GTK 4):** Adicionado aviso inicial perguntando se deseja criar **atalho na área de trabalho**, botão dinâmico no cabeçalho e opção em Aparência para ocultá-lo (`desktop_shortcut.py`).
  - **Windows (GTK 4 e Flutter):** Adicionada detecção em tempo real de `.lnk` na Área de Trabalho e botão dinâmico de criação quando ausente, mantendo a opção marcada no instalador `.exe`.
  - **macOS (Flutter):** Adicionada detecção/criação de atalho em `~/Desktop/CoinCalc.app` junto ao empacotamento `.dmg` com link para `/Applications`.
- **Mobile:**
  - **Todo Mobile:** Adicionado **layout lado a lado (2 colunas por par)** em modo paisagem, rolagem suave automática até o gráfico ao ativar o modo Gráficos e botão compacto **`Fontes`** no topo quando a largura em retrato for estreita.
  - **Android (Kotlin):** Fechadas todas as pendências de paridade com **seletor livre RGB/HSV** e contraste WCAG automático, **atalhos físicos de teclado** (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+0`, `Ctrl+S`/`Ctrl+,`, `Ctrl++`/`Ctrl+-`) e **prompt de relatório pós-crash** na próxima abertura (`CC-CRASH-001`).
  - **iOS (Flutter):** Adicionado **seletor livre RGB/HSV** com contraste automático e captura global de crashes (`FlutterError.onError` / `PlatformDispatcher.onError`).

### Melhorias e Experiência de Uso (UX)
- **Todas as Plataformas:**
  - **Padronização de Atualização e Changelog:** Pop-up inicial de **Atualização disponível** agora traz prévia formatada com **links clicáveis** (sem `Warnings`), botão retrátil **Ver tudo** e barra adaptativa **Cancelar | Lembrar mais tarde | Atualizar agora**; **Ver mudanças** exibe apenas versões perdidas, enquanto **Changelog** exibe todo o histórico com `Warnings` no topo e Config./Atualizar mostra até 4 tópicos curtos; ajustado texto *"fonte de cotação"* em PT-BR e ES.
  - **Correção da Cascata no Modo Automático:** Liberados os períodos suportados pela união dos provedores quando a troca automática do gráfico está ativa.

### Correções de Bugs
- **Todas as Plataformas:**
  - Corrigida falha em que a taxa da Wise desaparecia ou deixava de recalcular após inverter moedas com `⇄`.
  - Desvinculada a cor das linhas do gráfico da cor de destaque geral da interface.
  - Corrigida sobreposição dos ícones `?` e Gráficos em telas estreitas no Mobile.

### Segurança e Privacidade
- **Todas as Plataformas:**
  - **Catálogo Unificado de Erros (`CC-*`):** Implementados códigos legíveis (`CC-CRASH-001`, `CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`, `CC-CALC-004`, `CC-VAL-005`, `CC-UPD-006`, `CC-IO-007`, `CC-CLIP-008`, `CC-ERR-000`), mascaramento automático de e-mails/tokens nos logs, campo colapsável de contexto opcional, suporte anônimo e prompt de contingência para **GitHub Issues** em caso de falha do Formspree (onde **Cancelar** fecha ambas as janelas).

### Documentação e CI/CD
- **Todas as Plataformas, Site e CI:**
  - Criados `WARNINGS.md` e `ERRORS_GUIDE.md`, zerado `MISSING_FEATURES.md`, migrado o formulário de feedback do site (`site/`) para Formspree com pré-detecção automática de código de erro em bugs + modal GitHub Issues, e adicionado link simbólico `/Applications` no `.dmg` do workflow macOS.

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
    - **Diagnóstico e Reporte de Erros:** Códigos estruturados (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`), botão **Reportar erro** com campo opcional de e-mail para resposta e rascunho automático por e-mail contendo sistema, fontes/moedas e logs da sessão.
    - **Logs Temporários e Persistentes:** Logger de sessão (`/tmp/coincalc-session.log` + ring buffer em memória) com captura de crash (`sys.excepthook` e `threading.excepthook`) e opção **Salvar logs após encerrar** (`persist_logs`) em `data/coincalc.log`.
    - **Feedback, Atualizador (`updater.py`), Traduções e Testes:** Formulário **Enviar feedback** (`mailto:`), **Verificar atualizações** (GitHub Releases, `.deb` e Flathub `/.flatpak-info`), opção **Atualizar automaticamente**, tradução completa nos 6 idiomas e testes unitários.

## [0.1.0] - 2026-12-14

### Features Implementadas
- **Desktop:**
  - **Linux (GTK 4 + Libadwaita):**
    - **Interface Nativa Zorin OS / GNOME:** Janela Adwaita com busca ao iniciar, atualização manual (`Ctrl+R`), cache offline JSON com indicador e data/hora, 2–4 colunas com busca, bandeiras, troca adjacente (`⇄`), taxa unitária e cópia de valor/resumo em 1 clique.
    - **Provedores de Câmbio:** **Wise** (com simulação de tarifa + IOF), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)** e **Open ExchangeRate-API**.
    - **Calculadora, Gráficos e Configurações:** Avaliador matemático seguro (`+`, `-`, `*`, `/`, `()`, `%`) + teclado retrátil (`Ctrl+T`); **Modo Simples** e **Modo Avançado** (`Ctrl+M`, gráficos Cairo Dia/Semana/Mês/Ano/Década com Mín/Máx/Var % e tooltips); **Configurações** (`Ctrl+,` / `Ctrl+S`: 2–10 casas, 6 idiomas, temas Sistema/Claro/Escuro, cor de destaque/fonte, Sobre e Atalhos); ícone vetorial (`coincalc.svg`) e atalhos `.desktop`.
