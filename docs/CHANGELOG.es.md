🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | **Español** | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Español)

## [0.5.0] - 2026-12-16

### Añadido y Mejorado (Todas las Plataformas: Linux GTK 4, Flutter y Android Kotlin)
- **Plazos Largos (`15`, `20`, `30 años`) y Rango Personalizado:** Soporte ampliado en Yahoo Finance, Yahoo Cripto, Frankfurter (desde 1999), BCB PTAX, Bank of Canada y Binance manteniendo los gráficos con Wise y dejando deshabilitados y atenuados los períodos no soportados (Opción B).
- **Selectores de Fecha Nativos y Validación Estricta:** Campos con barras `/` dibujadas (`DD/MM/AAAA` / `MM/DD/AAAA`) más calendario desplegable en Escritorio; selector nativo del sistema en Android e iOS sin texto libre. Invertir `Fecha de inicio < Fecha de fin` muestra un aviso en rojo con borde fino adaptado al tema.
- **Cambio Manual/Automático de Fuente en Gráficos:** Nueva opción en **Configuración → General** (**Manual** por defecto) con sondeo de fuentes gratuitas y lista desplegable opaca solo con proveedores disponibles.
- **Formato Global de Fecha y Hora:** Toda la app adapta fechas y horas al idioma y a las nuevas opciones en **Apariencia** (**Formato de fecha**: `Automático`, `Europeo`, `Americano`; **Formato de hora**: `Automático`, `24h`, `12h AM/PM`).
- **Orden en Apariencia:** **Visualización de monedas** movida al **1.er lugar** en **Configuración → Apariencia** en todas las plataformas.

## [0.4.4.1] - 2026-12-15 (Android)

### Corregido y Mejorado (Solo Android Kotlin)
- **Menús Desplegables 100% Opacos en Toda la App:** Configurado `opaqueSurface` en `surfaceContainer*` para el tema Glass y `containerColor` explícito opaco (`tonalElevation = 0.dp`) en los 9 `DropdownMenu` de Android (selector de período del gráfico, selector de fuente superior y menús de Configuración), manteniendo translúcidas solo las tarjetas.
- **Botones Redondeados Estilo Zorin / Libadwaita en *Acerca de*:** Rediseñados los botones del pop-up **Acerca de** (*Sitio oficial*, *GitHub*, *Flathub* y *Otras plataformas*) como cajitas agrupadas, ligeras y redondeadas (`16.dp` exteriores / `6.dp` interiores) con tono contrastado respecto al fondo. *(Linux e iOS continúan en `0.4.4`; Windows y macOS en `0.4.3.2`.)*

## [0.4.4] - 2026-12-15

### Añadido y Corregido (Linux GTK 4, Android Kotlin e iOS)
- **Modo de Contraste Automático Adaptativo (Linux GTK 4 y Android):** Nueva opción **Mantener contraste automático** en **Apariencia** (activada por defecto) que adapta tarjetas, bordes y color del texto automáticamente cuando se personaliza el fondo o la fuente.
- **Changelog en Markdown, Licencia sin preselección y Menú Acerca de neutro (Linux GTK 4):** El historial ahora renderiza títulos, listas, **negrita**, `código` y enlaces en Markdown, la Licencia abre sin seleccionar texto automáticamente y **Otras plataformas** mantiene la misma paleta neutra que el resto de opciones en Acerca de.
- **Pop-up Acerca de sin cierres en Android y flecha ↑ en Contraer (Android e iOS):** Restaurado **Acerca de** como `AlertDialog` usando el PNG `R.drawable.ic_launcher_fg` y cambiada la flecha del botón **Contraer** hacia arriba (`↑`) en Android e iOS *(Windows y macOS se mantienen en `v0.4.3.2`)*.

## [0.4.3.2] - 2026-12-15

### Corregido y Mejorado (Todas las Plataformas)
- **Traducción más clara de Fuente de Cotización (PT-BR y ES en GTK 4, Flutter y Android):** Cambiado en español a **"Cambiar fuente de cotización automáticamente"** y en portugués a **"Trocar fonte de cotação automaticamente"** para evitar confusión con el color de fuente (francés sin cambios).
- **Colores dinámicos de texto/iconos y Configuración 100% opaca:** Corregido `LocalContentColor` en Android para que la flecha `⇄`, *"Con impuesto (Wise)"* e iconos respeten el color de tema/fuente (y `iconTheme`/`onSurface` en Flutter), con opacidad del **100%** en la pantalla de Configuración en Android.
- **Recálculo automático al pulsar Swap (`⇄`):** Corregidos `getPairRate()` e intercambio en Android y Flutter manteniendo fijo el valor superior y recalculando al instante la divisa inferior y comisiones Wise; en GTK 4 también actualiza el gráfico en Modo Avanzado.
- **Teclado calculadora retráctil (Android y Flutter):** Añadido botón inferior **Contraer** y toque en el fondo para cerrar el teclado.
- **Pantalla Acerca de dedicada en la app (Android y Flutter):** Sustituido el diálogo compacto por una página interna con flecha de retroceso (`←`).
- **Comprobador de actualizaciones con respaldo y aviso al día:** Añadido fallback directo por redirección web ante límites de API y aviso claro con la versión actual cuando ya está actualizada.

## [0.4.3.1] - 2026-12-15

### Añadido y Mejorado
- **Sitio Web y Menú Desplegable "Otras plataformas" en Acerca de (GTK 4, Flutter y Android Kotlin):** Añadido el enlace clicable al **Sitio web oficial** encima de GitHub y reemplazado `Mobile` por un menú retráctil que muestra dinámicamente solo las plataformas distintas a la actual (`Linux`, `Android`, `iOS`, `macOS`, `Windows`) con enlace al sitio web.
- **Espaciado y Redimensionamiento Dinámico en Acerca de (GTK 4):** Mayor margen inferior y expansión/contracción automática al abrir o cerrar **Otras plataformas**.

## [0.4.3] - 2026-12-15

### Añadido
- **Icono Unificado en Todas las Plataformas:** El icono de escritorio ([`assets/coincalc.svg`](../assets/coincalc.svg)) ahora está integrado en **Android Kotlin**, **Flutter** (iOS, macOS, Windows) y **Windows GTK 4**.
- **Paridad Completa & Tema Glassmorphism en Android Kotlin:** Nuevo tema **Glass** predeterminado (inspirado en Semifusa Android Player), pestañas en Configuración (**General**, **Apariencia**, **Ayuda**), **Modo Avanzado + gráfico interactivo `Canvas`**, 28 monedas fiduciarias, 13 criptomonedas, búsqueda, caché sin conexión y todas las fuentes.
- **Entrada Móvil & Bordes Visibles:** Nueva opción en **Apariencia** (Android/iOS) entre **Calculadora interna (predeterminado)** (oculta el teclado del sistema y se expande debajo del campo activo) y **Teclado numérico con símbolos**; botones de divisa con borde visible.
- **Etiqueta `Código — Nombre`, Fondo Personalizable & Flujo de Actualización:** Predeterminado **Código — Nombre**, selector de **Color de fondo**, pop-up inicial (**Actualizar / Más tarde / Cancelar**), invitación en Configuración con resumen de 1 frase, recuperación de fallos, guía de permisos APK en Android y tutorial iOS.

### Cambiado y Seguridad
- **Botón `+` Solo Fiduciario:** Nunca agrega criptomonedas automáticamente y sustituye monedas no calculables.
- **Endurecimiento OWASP & CI:** Logs privados `0o600`, validación estricta `#RRGGBB` en CSS, límites AST, HTTPS + límite de 2 MB, sanitización CRLF, R8/`allowBackup=false`/`usesCleartextTraffic=false` en Android, historial completo en Flutter y reintentos en uploads de GitHub Actions.

## [0.4.2] - 2026-12-14

### Corregido
- **Gráficos Históricos Cripto (CoinGecko, Binance, Kraken, Yahoo Crypto):** Corregidos pares Fiduciaria → Cripto (inversión automática), implementado OHLC en **Kraken**, soporte de pares no-USD en **Yahoo Crypto** y fallback automático de historial.
- **Consistencia de Períodos y Regresión Automática a Simple (`chart.py`, `window.py`, Flutter):** El menú de períodos mantiene de forma consistente las opciones activas/atenuadas de la fuente seleccionada; cambiar Cripto → Fiduciaria generando par duplicado (`USD/USD`) en modo Avanzado contrae automáticamente a modo Simple sin error.
- **Errores Diferenciados (`CC-HIST-002`), Ventana/Memoria, Wise y Períodos `1h`/`24h`:** Eliminado el bucle de layout en GTK 4 al volver de Avanzado a Simple con criptos; corregido el cambio automático indebido desde **Wise** con importes pequeños y restaurada la descripción de comisión/impuesto debajo del valor con **importe y porcentaje deducido**; añadido período **Hora (1h)**, corregido **Día (24h)** a 24 horas reales y añadida verificación visual Xvfb (`coincalc-verify` + checklist interno).

## [0.4.1] - 2026-12-14

### Añadido
- **Versión Nativa Android (Kotlin + Jetpack Compose / Material You) (`android_kotlin/`):** App Material 3 con colores dinámicos, píldora de fuentes agrupada, 2–4 divisas, escalas de subunidades, calculadora y reporte de errores.
- **Cambio Automático de Fuente (`auto_fallback_source`):** Activado por defecto en **General**; cambia automáticamente a una fuente compatible si una divisa no está disponible (con opción para desactivar).
- **Visor de Changelog y Menú Ayuda Unificado (`Configuración → Ayuda`):** Opción **Historial de cambios** en los 6 idiomas, **Acerca de** clicable con diálogo propio y todas las opciones agrupadas en Linux GTK 4, Flutter y Android Kotlin.
- **Preferencias de Actualización Separadas:** **Buscar actualizaciones automáticamente** separado de **Actualizar automáticamente** (deshabilitado si la búsqueda automática está desactivada).
- **Píldora Intuitiva de Fuentes:** Interruptor `[Fiduciaria | Cripto]` agrupado con el selector de fuente activo.

### Corregido
- **Cambio de Divisas (Fiduciaria ↔ Cripto):** Limpia escalas previas, sincroniza la fuente, recalcula de inmediato y muestra ventana de error (`CC-SRC-003` / `CC-NET-001`) si no se puede calcular.

## [0.4.0] - 2026-12-14

### Añadido
- **13 Criptomonedas y Stablecoins:** `BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC` + **Pearl (`PEARL`)**, con **CoinGecko**, **Binance**, **Kraken** y **Yahoo Finance (Crypto)** ejecutándose simultáneamente con fuentes fiduciarias.
- **Escalas de Subunidades:** `BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`.
- **Zoom y Escala Dinámica:** `Ctrl + Scroll`, `Ctrl+0`, porcentaje en **Apariencia**, escala automática al maximizar y resultado matemático ~4–5 pt mayor.

## [0.3.1] - 2026-12-14

### Añadido
- **Banco Central do Brasil (PTAX)** y **Bank of Canada**; enlace discreto en **Tebaldi** hacia GitHub y sección de enlaces (*próximamente*).

### Corregido
- **Wise "Con impuesto":** Mantiene siempre el 1.er bloque como referencia fija.

## [0.3.0] - 2026-12-14

### Añadido
- **Aplicación Multiplataforma en Flutter (`flutter_app/`):** Material 3 para **Android**, **iOS** y **Windows** con paridad de funciones (2–4 divisas, 6 fuentes, calculadora, gráficos `fl_chart`, 6 idiomas y reporte de errores).
- **Licencia MIT, Privacidad y Documentación:** Archivo `LICENSE` integrado en **Ayuda → Licencia** en todas las versiones, READMEs y Changelogs en 6 idiomas, y aviso explícito de privacidad.
- **GitHub Actions:** Workflows `build-windows.yml` y `build-flutter.yml` (Android APK, Windows, iOS).

## [0.2.0] - 2026-12-14

### Añadido
- **Reporte de Errores y Diagnóstico:** Códigos de error (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`), botón **Reportar error** con campo opcional para correo de respuesta y generación automática de `mailto:36236888+TebaldiMaster@users.noreply.github.com` con el registro de sesión.
- **Registro de Sesión y Persistente:** Registro temporal (`/tmp/coincalc-session.log`) con captura de fallos e interruptor **Guardar registros al salir** (`persist_logs`) en **Configuración → General** (desactivado por defecto).
- **Comentarios y Actualizaciones en Ayuda:** Sección **Enviar comentarios**, botón **Buscar actualizaciones** (`updater.py` listo para GitHub/APT/Flathub) e interruptor **Actualizar automáticamente** en **General**.
- **Traducciones y Pruebas:** Traducciones en los 6 idiomas y pruebas unitarias.

## [0.1.0] - 2026-12-14

### Añadido
- Interfaz nativa **GTK 4 + Libadwaita** con caché sin conexión, 2 a 4 divisas simultáneas (`+`, `×`, `⇄`), edición bidireccional y buscador de divisas.
- Fuentes: **Wise** (con opción **Con impuesto**), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central (PTAX)** y **Open ExchangeRate-API**.
- Calculadora integrada con teclado desplegable (`Ctrl+T`), Modo Simple/Avanzado (`Ctrl+M`) con gráficos **Cairo**, 2–10 decimales, temas/colores/fuentes personalizables, 6 idiomas y accesos directos `.desktop`.
