🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | **Español** | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Español)

Todos los cambios relevantes de **CoinCalc** se documentarán en este archivo.

El formato se basa en [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
y este proyecto sigue [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.5.1] - 2026-12-16

### Corregido y Añadido (Todas las Plataformas: Linux GTK 4, Flutter y Android Kotlin)
- **Corrección Real del Período de 30 Años (`30y`):** Segmentación de las consultas históricas de **BCB PTAX** en ventanas de hasta `10` años usando `$select=cotacaoVenda,dataHoraCotacao` para mantener cada respuesta por debajo de `2 MB` y entregar los **30 años reales (1996–2026)**; eliminado `30y` no soportado de **Yahoo Finance** y **Yahoo Cripto** (cuya serie comienza en nov/2003), atenuando y deshabilitando `30 años` correctamente bajo la Opción B.
- **Nuevos Períodos (`15d`, `3m`, `6m`) y Valor Inicial `Año`:** Añadidos **15 días**, **Trimestre (`3m`)** y **Semestre (`6m`)** en todos los proveedores compatibles y en los 6 idiomas (`1h → 24h → Semana → 15 días → Mes → Trimestre → Semestre → Año → Década → 15a → 20a → 30a → Personalizado`), cambiando el período predeterminado inicial de `Semana` a **`Año` (`year`)**.
- **Icono Unificado de Gráficos (`Ctrl+G`) y Ayuda Retráctil (`?` / `Ctrl+H`):** Sustituido el botón de texto *"Simple / Avanzado"* por el **icono de gráfico** con tooltip *"Mostrar gráficos"* (`Ctrl+G` en Escritorio; modo *"Avanzado"* renombrado a **Gráficos** en los 6 idiomas); añadido el botón **`?` Ayuda** entre Gráficos y Configuración (`"Ayuda"` al pasar el cursor, `Ctrl+H` en Escritorio) que despliega un panel retráctil de **Atajos** justo debajo. *(Tutoriales interactivos previstos para `v0.8.0`.)*
- **Comportamiento Unificado de la Calculadora e Icono Interno en Campo:** Unificada la opción **Comportamiento de la calculadora** en **Configuración → General → Comportamiento de la app** en Escritorio y Móvil; en Escritorio (GTK 4 y Flutter Desktop), eliminado el botón de calculadora superior y mostrado el icono de calculadora **dentro** del campo enfocado (`Manual` abre al pulsar el icono interno o `Ctrl+T`; `Automático` abre al enfocar y contrae al pulsar fuera), junto con un botón inferior **`Contraer ↑`**.
- **Configuración Reorganizada y Etiquetas Claras:** Dividida **General** en **Comportamiento de la app**, **Fuentes de cotización y gráficos** y **Actualizaciones y diagnóstico**; dividida **Apariencia** en **Comportamiento de visualización** (*Idioma → Formato de fecha → Formato de hora → Modo de visualización predeterminado → Visualización de monedas → Decimales → Zoom %*) y **Colores y temas** (corrigiendo las etiquetas duplicadas *"Color personalizado"* a **Color de énfasis personalizado** y **Color de fuente personalizado**).
- **Estándar Linux de Changelog en los 6 Idiomas:** Definido el archivo en inglés (`CHANGELOG.md`) como referencia estructural 1:1 (`coincalc-linux-changelog-standard`), eliminada la barra web `🌐 [...]` y los enlaces Markdown sin procesar en Linux GTK 4 (y Flutter), alineados los 5 Changelogs traducidos al inglés 1:1 y localizado el visor de Changelog en Android Kotlin para los 6 idiomas.

## [0.5.0] - 2026-12-16

### Añadido y Mejorado (Todas las Plataformas: Linux GTK 4, Flutter y Android Kotlin)
- **Plazos Largos (`15y`, `20y`, `30y`) y Rango Personalizado:** Añadidos **15 años**, **20 años**, **30 años** y **Rango personalizado** en Yahoo Finance, Yahoo Cripto, Frankfurter (desde 1999), BCB PTAX (`$top=15000`), Bank of Canada y Binance manteniendo los gráficos con Wise y dejando deshabilitados y atenuados los períodos no soportados (Opción B).
- **Selectores de Fecha Nativos y Validación Estricta:** En Escritorio (Linux, Windows, macOS), campos enmascarados con barras `/` dibujadas (`DD/MM/AAAA` / `MM/DD/AAAA`) sincronizados con un calendario desplegable; en Móvil (Android, iOS), diálogos nativos del sistema. Invertir `Fecha de inicio < Fecha de fin` muestra un aviso rojo en línea con borde fino adaptado al tema.
- **Cambio Manual/Automático de Fuente en Gráficos y Lista Inteligente:** Añadida la opción **Cambio automático de fuente en gráficos** en **Configuración → General** (**Manual** por defecto), limitando `auto_fallback_source` a la conversión de cotizaciones. Si no hay historial en modo Manual, sondea fuentes gratuitas y muestra una lista opaca solo con proveedores disponibles (conservando Wise en la conversión).
- **Formato Global de Fecha y Hora:** Marcas de tiempo, eje X/tooltips, selectores y registros se adaptan dinámicamente al idioma y a **Apariencia** (**Formato de fecha**: `Automático`, `Europeo DD/MM/AAAA`, `Americano MM/DD/AAAA`; **Formato de hora**: `Automático`, `24 horas`, `12 horas AM/PM`).
- **Orden en Apariencia:** **Visualización de monedas** movida al **1.er lugar** en **Configuración → Apariencia** en GTK 4, Flutter y Android Kotlin.

## [0.4.4.1] - 2026-12-15 (Android)

### Corregido y Mejorado (Solo Android Kotlin)
- **Menús Desplegables 100% Opacos en Toda la App:** Configurado `opaqueSurface` en `surfaceContainer*` para el tema Glass y `containerColor` explícito opaco (`tonalElevation = 0.dp`) en los 9 `DropdownMenu` de Android (selector de período del gráfico, selector de fuente superior y todos los desplegables de Configuración), manteniendo translúcidas solo las tarjetas.
- **Botones Redondeados Estilo Zorin / Libadwaita en *Acerca de*:** Rediseñados los enlaces del diálogo **Acerca de** (*Sitio web oficial*, *GitHub*, *Flathub* y *Otras plataformas* expandible) como cajitas agrupadas, ligeras y redondeadas (`16.dp` exteriores / `6.dp` interiores, espacio `3.dp`) con superficie contrastada (`#242A38` en oscuro / `#E7ECF5` en claro). *(Linux e iOS continúan en `0.4.4`; Windows y macOS permanecen en `0.4.3.2`.)*

## [0.4.4] - 2026-12-15

### Añadido y Corregido (Linux GTK 4, Android Kotlin e iOS)
- **Modo de Contraste Automático Adaptativo (Linux GTK 4 y Android):** Añadida la opción **Mantener contraste automático** en **Apariencia** (activada por defecto). Al personalizar el fondo claro u oscuro, tarjetas, bordes, textos atenuados y contraste (`WCAG >= 4.2:1`) se adaptan automáticamente para mantener la legibilidad.
- **Changelog en Markdown, Licencia sin preselección y Menú Acerca de neutro (Linux GTK 4):** El historial renderiza títulos, negrita/cursiva, código en línea, listas con viñetas y enlaces mediante Pango; se reemplazó la vista de Licencia autoseleccionada por un `Gtk.TextView` desplazable sin selección previa y se desactivó el tintado azul en la fila **Otras plataformas**.
- **Pop-up Acerca de sin cierres en Android y flecha ↑ en Contraer (Android e iOS):** Restaurado el diálogo `AlertDialog` de **Acerca de** en Android usando el PNG rasterizado `R.drawable.ic_launcher_fg`; la flecha del botón **Contraer** ahora apunta hacia arriba (`↑`) en Android e iOS *(lanzamientos aislados `v0.4.4`; Windows y macOS continúan en `v0.4.3.2`)*.

## [0.4.3.2] - 2026-12-15

### Corregido y Mejorado (Todas las Plataformas)
- **Etiquetas Más Claras de Cambio de Fuente (PT-BR y ES en GTK 4, Flutter y Android):** Actualizado en portugués a **"Trocar fonte de cotação automaticamente"** y en español a **"Cambiar fuente de cotización automáticamente"** para evitar confusiones con el color de fuente (francés sin cambios).
- **Colores Dinámicos de Texto/Iconos y Configuración Opaca en Android:** Propagado `LocalContentColor` en el `Scaffold` raíz de Android para que `⇄`, *"Con impuesto (Wise)"* y los iconos superiores sigan el color del tema/fuente; actualizado `buildTheme` en Flutter; paneles de Configuración **100% opacos** en Android.
- **Recálculo al Intercambiar (`⇄`) y Sincronización del Gráfico:** Corregidos `getPairRate()` y el swap en Android y Flutter manteniendo fija la cantidad superior, intercambiando escalas y recalculando de inmediato los campos inferiores y tarifas Wise; en GTK 4 también actualiza el gráfico.
- **Teclado Móvil Retráctil y Cierre al Tocar Fuera (Android y Flutter):** Añadido botón inferior **Contraer** en la calculadora y cierre al tocar el fondo fuera de los campos.
- **Pantalla Dedicada Acerca de con Navegación Atrás (Android y Flutter):** Reemplazado el diálogo compacto por una página integrada en la app con flecha atrás (`←`) junto a Sitio web, GitHub, Flathub y Otras plataformas.
- **Verificador de Actualizaciones Resiliente y Aviso Actualizado:** Añadido respaldo por redirección web de GitHub frente a límites de API y notificación clara con el número de versión actual cuando ya está actualizada.

## [0.4.3.1] - 2026-12-15

### Añadido y Mejorado
- **Sitio Web Oficial y Menú Dinámico «Otras plataformas» en Acerca de (GTK 4, Flutter y Android Kotlin):**
  - Añadido enlace clicable al **Sitio web oficial** (`https://tebaldimaster.github.io/CoinCalc/`) justo encima de GitHub.
  - Sustituido `Móvil` por el menú retráctil **Otras plataformas**, que muestra dinámicamente solo los demás sistemas distintos a la compilación actual (`Linux`, `Android`, `iOS`, `macOS`, `Windows`) apuntando a la página de descargas.
- **Espaciado y Redimensionamiento Dinámico en GTK 4:** Mayor margen inferior y ajuste automático de altura al abrir/cerrar **Otras plataformas**.

## [0.4.3] - 2026-12-15

### Añadido
- **Icono Unificado en Todas las Plataformas:** Renderizado [`assets/coincalc.svg`](../assets/coincalc.svg) en activos `.png`, `.ico` y `mipmap-*` adaptativos para **Android Kotlin**, **Flutter** (iOS, macOS, Windows) y **Windows GTK 4** (`.exe` / Inno Setup).
- **Paridad en Android Kotlin e Interfaz Glassmorphism:**
  - Nuevo tema **Glass** predeterminado inspirado en Semifusa Android Player con orbes de luz, tarjetas translúcidas y pestañas (**General**, **Apariencia**, **Ayuda**).
  - Implementado **Modo Avanzado + gráficos históricos `Canvas` interactivos** (tooltip táctil, `Mín`/`Máx`/`Var %`), 28 fiduciarias + 13 criptos con búsqueda, intercambio, copias, tasas unitarias, caché sin conexión, registros y fuentes (`Yahoo`, `AwesomeAPI`, `BCB`, `BoC`, `Kraken`).
- **Entrada Móvil y Bordes Visibles en Botones de Divisa (Android y Flutter Móvil):**
  - Nueva opción móvil en **Apariencia** entre **Calculadora interna (predeterminado)** y **Teclado numérico con símbolos**.
  - En **Calculadora interna**, el teclado del sistema se oculta y la calculadora se expande debajo del campo activo; botones de divisa con borde nítido.
- **Formato `Código — Nombre` y Color de Fondo Personalizable (Todas las Plataformas):**
  - Predeterminado **Código — Nombre** (`USD — Dólar estadounidense`), configurable en **Apariencia**, junto con **Color de fondo** (`Automático / Personalizado`).
- **Pop-up Inicial, Recuperación de Fallos y Guía Móvil:**
  - Pop-up de actualización al inicio (**Actualizar ahora / Recordarme más tarde / Cancelar**), invitación en Configuración con resumen de 1 frase + **Ver cambios**, recuperación ante fallos (**Reportar error / Intentar de nuevo**), guía de permisos APK en Android y tutorial Sideload para iOS.

### Cambiado y Seguridad
- **Adición `+` Solo Fiduciaria:** El botón `+` nunca añade criptos automáticamente y sustituye divisas no calculables por una compatible.
- **Endurecimiento OWASP:** Registros privados `0o600` (eliminado `/tmp`), validación estricta `#RRGGBB`, límites AST y de exponente, HTTPS estrito + tope de 2 MB, sanitización CRLF en `reply_email`, ofuscación R8, `allowBackup="false"`, `usesCleartextTraffic="false"` y `network_security_config.xml`.
- **Paridad de Gráficos Flutter y CI:** Añadido historial `bcb`/`boc`/`kraken`/`yahoo_crypto` en Flutter, creado `MISSING_FEATURES.md` y reintentos en subidas de GitHub Actions.

## [0.4.2] - 2026-12-14

### Corregido
- **Gráficos Históricos Cripto (Las 4 Fuentes):**
  - Corregido historial en **CoinGecko** y **Binance** para pares **Fiduciaria → Cripto** por inversión automática.
  - Implementado historial OHLC en **Kraken** (`Día`, `Semana`, `Mes`, `Año`).
  - Corregido **Yahoo Finance (Crypto)** para pares no-USD combinando `{CRYPTO}-USD` con `USD{FIAT}=X`.
  - Activado fallback automático de historial cuando `auto_fallback_source` está activo.
- **Errores Diferenciados (`CC-HIST-002` vs Cotización):** Los fallos en gráficos abren `CC-HIST-002` aclarando que la conversión sigue activa.
- **Estabilidad de Ventana y Memoria GTK 4 (`window.py`, `chart.py`, `currency_column.py`):**
  - Eliminado el bucle de diseño al pasar de Modo Avanzado a Simple con criptomonedas.
  - La ventana expande y contrae limpiamente tanto para la calculadora (`Ctrl+T`) como para el gráfico (`Ctrl+M`).
- **Consistencia de Períodos y Regresión Automática a Simple:** Deshabilitado coherente por fuente en menús y contracción automática sin error cuando un cambio Cripto → Fiduciaria genera par idéntico (`USD → USD`).
- **Corrección Wise en Importes Pequeños y Comisiones:** Reintento con `1000.0` bajo el mínimo de API y línea dedicada debajo del valor con **importe y porcentaje deducido**.
- **Especificación Core Features, Verificación Xvfb y Períodos `1h`/`24h`:** Añadidos `Hora (1h)`, `Día (24h reales)` y verificación visual automatizada (`coincalc-verify`).

## [0.4.1] - 2026-12-14

### Añadido
- **Versión Nativa Android Kotlin (`android_kotlin/`):** App Material You con 2–4 divisas, escalas cripto, evaluador matemático, reporte `mailto:` y workflow `.github/workflows/build-android-kotlin.yml`.
- **Visor de Changelog y Menú Ayuda Unificado (`Configuración → Ayuda`):** Opción **Changelog** en los 6 idiomas, **Acerca de** clicable y todas las opciones agrupadas en Linux GTK 4, Flutter y Android Kotlin.
- **Preferencias de Actualización y Fuente Automática Separadas:** Separado *Buscar automáticamente* de *Actualizar automáticamente*, y activado `auto_fallback_source` por defecto en **General**.
- **Píldora Agrupada `[Fiduciaria | Cripto] + Selector`** en la barra superior.

### Corregido
- **Cambio de Divisas:** Limpia escalas previas, sincroniza la vista y muestra ventana `CC-SRC-003` / `CC-NET-001` ante fallos.

## [0.4.0] - 2026-12-14

### Añadido
- **Criptomonedas y Stablecoins (Linux GTK 4 y Flutter):** 12 criptos consolidadas + **Pearl (`PEARL`)**, fuentes cripto simultáneas (**CoinGecko**, **Binance**, **Kraken**, **Yahoo Finance Crypto**), selector de subunidades (`sat`, `Gwei`, `lamport`, `litoshi`).
- **Zoom y Escala Dinámica:** `Ctrl + Scroll` (`75%–150%`), `Ctrl+0` y escala automática al maximizar ventana.

## [0.3.1] - 2026-12-14

### Añadido
- **Bancos Centrales:** Renombrado a **Banco Central do Brasil (PTAX)** y añadido **Bank of Canada** (`boc`).
- **Enlaces en Acerca de:** Enlace discreto a GitHub de **Tebaldi** y espacios de enlaces para GitHub, Flathub y Móvil.

### Corregido
- **Wise «Con impuesto»:** Mantiene fijo el 1.er bloque al alternar la casilla.

## [0.3.0] - 2026-12-14

### Añadido
- **App Multiplataforma Flutter (`flutter_app/`):** Material 3 para Android, iOS y Windows con paridad funcional completa.
- **Licencia MIT, Privacidad y Documentación:** `LICENSE`, READMEs/Changelogs en 6 idiomas, aviso de privacidad y workflows `build-windows.yml` / `build-flutter.yml`.
- **Registros Multiplataforma** mediante `tempfile.gettempdir()`.

## [0.2.0] - 2026-12-14

### Añadido
- **Reporte de Errores y Diagnóstico:** Códigos `CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004` y envío `mailto:` con log de sesión.
- **Registros Temporales y Persistentes (`persist_logs`), Feedback, Actualizador (`updater.py`), Traducciones (6 idiomas) y Pruebas Unitarias.**

## [0.1.0] - 2026-12-14

### Añadido
- **Interfaz Nativa Zorin OS / GNOME (GTK 4 + Libadwaita):** 2–4 columnas con búsqueda, caché sin conexión, 6 fuentes fiduciarias (Wise con impuesto), calculadora inline + teclado retráctil (`Ctrl+T`), Modo Simple/Avançado con gráfico **Cairo**, personalización, 6 idiomas y lanzadores `.desktop`.
