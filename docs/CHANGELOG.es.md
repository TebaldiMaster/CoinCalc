🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | **Español** | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Español)

Todos los cambios relevantes de **CoinCalc** se documentarán en este archivo.

El formato se basa en [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
y este proyecto sigue [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Advertencias (Warnings)

> Restricciones no implementables impuestas por el sistema operativo, documentadas en `WARNINGS.md`:
- **Android (`.apk`):** Fuera de Google Play, Android restringe la sustitución silenciosa del APK sin confirmar en el instalador del sistema; en la 1.ª actualización, CoinCalc guía el permiso de orígenes desconocidos y lanza el instalador `.apk`.
- **iOS (`.ipa` Sideload):** El sandbox de Apple prohíbe instalar `.ipa` programáticamente fuera de App Store; CoinCalc muestra un tutorial paso a paso (`AltStore` / `SideStore` / `Sideloadly`, con renovación cada 7 días para cuentas gratuitas) enlazando a GitHub Releases.
- **macOS (`.dmg`) y Windows Portátil (`.zip`):** Abre GitHub Releases para descargar en lugar de reemplazo silencioso (`flatpak update` en Linux Flatpak). En la primera apertura en macOS, permite la app en **Ajustes del Sistema → Privacidad y seguridad → Abrir igualmente**.

## [0.5.3] - Sin publicar

### Novedades

- **Modos Cambio y Pagar:** Pagar estima una compra en el extranjero con la tarjeta elegida en cada moneda. El total tiene un **?** que detalla la cotización, el recargo del emisor, los impuestos, los beneficios, las fuentes, las fechas y lo que falte.
- **Fecha de la compra:** en Pagar, indica cuándo se hizo la compra. La app usa la cotización, la tarifa y los impuestos registrados para ese día, muestra la fecha de la cotización y, si no hay historial, te pide la cotización. La fecha vuelve a hoy cuando cierras la app.
- **Catálogo de tarifas de tarjetas:** cubre 62 mercados y 38 monedas, viene dentro de la app y funciona sin conexión. Si no se conoce una tarifa, la app muestra un subtotal y acepta tus propios valores.
- **Preferencias de actualización:** elige cuándo actualizar las cotizaciones y las tarifas, para todas las tarjetas, una moneda o una sola tarjeta. Puedes revisar, cancelar y restaurar una copia anterior del catálogo.
- **Descarga del catálogo:** elige entre descargar solo lo que cambió (predeterminado), solo las monedas en uso o el catálogo completo.
- **Privacidad de Wise:** el importe que escribes solo se envía a Wise en Cambio con **Con impuesto** activado. Puedes pedir que la app pregunte antes o no enviarlo nunca.
- **Política de privacidad** en la app, debajo de la licencia, en seis idiomas.

### Mejoras y correcciones

- Wise ya no se usa como fuente alternativa automática.
- Las tarifas de Wise muestran solo los impuestos que Wise dice cobrar e incluyen el impuesto que su cotización omite en AED, INR, MXN y PHP.
- Cuando falla una fuente, la app indica cuál y por qué, y ofrece reintentar, usar el último dato válido o seguir sin conexión.
- **Ayuda** en tres bloques: navegación, actualizaciones y diagnóstico (antes en General) e información de la app. El **?** de la pantalla principal también abre **Acerca de**.
- Cuando una columna vuelve de cripto a fiduciaria y USD ya está en uso, la app elige al azar otra moneda libre en lugar de repetir USD.
- **Linux, Windows, iOS y macOS:** una segunda columna cambiada a cripto recibe otra criptomoneda en lugar de repetir BTC.
- El botón **fx** copia la fórmula con el resultado y el código de la moneda, como `10+5 USD = 15 USD`. En General, en el comportamiento de la app, puedes elegir el código en ambos lados, en cada término o solo la fórmula.
- **Android, iOS y macOS:** **Actualizar automáticamente** queda atenuado hasta que la app esté en las tiendas oficiales. La búsqueda de actualizaciones sigue funcionando, manual y al abrir.
- **Ayuda de Pagar y de Wise:** cada coste muestra ahora el importe sobre el que se aplica, y la ayuda suma las partes hasta el total. Los impuestos muestran la fuente, el inicio de la vigencia y la fecha de verificación. Cuando CoinCalc suma un impuesto a la tarifa de Wise, la tarifa y el impuesto aparecen por separado.
- **Pagar:** la línea debajo del importe ahora solo muestra las partes del total, cada una con una sigla, como **COT**, **REC** e **IOF**. Su significado, la cotización, la fuente, la fecha y los avisos están en el **?** de la moneda.
- **Importes pequeños en cripto:** cuando el importe queda por debajo de los decimales elegidos, la unidad cambia a la más pequeña, como **sat** en Bitcoin. Vuelve a su unidad cuando el importe cabe. Se puede desactivar en el comportamiento de la app, en los ajustes.
- **Android, Windows, iOS y macOS:** las diez monedas fiduciarias que solo tenía Linux ya están disponibles: CZK, HUF, ILS, AED, SAR, TWD, THB, IDR, MYR y PHP. Todas las apps tienen las mismas 38.
- **Nombres de las monedas:** ahora aparecen en español, alemán, francés y japonés, y la búsqueda los encuentra.
- **Windows y macOS:** las teclas de la calculadora mantienen su altura en ventanas anchas, y el teclado completo cabe en la pantalla.
- **Windows, macOS e iOS:** las monedas tienen banderas en Windows, y las tarjetas de moneda se ven como en Linux y Android.
- **Windows:** el área de la cartera (fuente de cotización y tipo de transacción) ahora se ve como en Linux y Android.
- **Linux (Flatpak):** el acceso directo del escritorio ahora se crea de verdad. Para ello, el paquete puede acceder a la carpeta del escritorio.
- **Android:** los importes ya no quedan en blanco al añadir o quitar una moneda.
- **Android e iOS:** al abrir el gráfico, la pantalla ahora baja hasta él, en vertical y en horizontal.
- **Windows:** la app ahora incluye las bibliotecas de Visual C++ y los certificados raíz que necesita. En un Windows recién instalado, no se abría o se abría sin actualizar las tarifas de las tarjetas.
- **Windows:** la barra de fuentes y las casillas de moneda ya no se cortan en ventanas de ancho medio.
- **Linux:** la app reconoce un acceso directo de CoinCalc en el escritorio con cualquier grafía, como **COIN calc** o **coin_calc**, y oculta el botón para crearlo.
- El cálculo de todas las plataformas se hace en el núcleo compartido en Rust (ABI C 1.2).

## [0.5.2.1] - 2026-12-18

### Migración técnica

- El núcleo compartido en Rust expone la ABI C 1.1 versionada. Linux usa GTK y Python, Android usa Jetpack Compose y Kotlin, y Windows, macOS e iOS usan Flutter y Dart. Los controles de cambio y pago están previstos para la v0.5.3.
- La comprobación de actualizaciones filtra por sistema operativo, canal y paquete compatible. De forma predeterminada, busca versiones estables. Las notas de la versión abren un formulario con la plataforma, la versión, la revisión y el commit del paquete.
- La distribución oficial de la v0.5.2.1 para macOS e iOS está pendiente. Para la v0.5.2.1, consulta las instrucciones de instalación y las sumas SHA-256 en las páginas de cada versión. [Linux](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) · [Android](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) · [Windows](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1).

## [0.5.2] - 2026-12-16

### Funciones Implementadas
- **Todas las Plataformas:**
  - **Impuesto Local Dinámico de Wise y Deducción Doble en Vivo:** Reemplazadas las siglas fijas por el tributo local del par (`IOF`, `GST / TCS`, `BSMV`, `Tarifa/impuesto Wise`), mostrando deducción dual en vivo al escribir o intercambiar (`⇄`), salto de línea automático y botón **`?`** explicativo.
  - **3 Botones de Copia por Tarjeta (Resultado, Fórmula `𝑓𝑥`, Resumen + Fuente):** Añadido botón **`𝑓𝑥` Copiar fórmula** junto a **Copiar resultado** y **Copiar resumen + fuente**, con notificaciones toast/snackbar en Móvil.
  - **Selector de 10 Colores del Gráfico Dentro de la Tarjeta:** Menú opaco **Personalizar color** dentro de la 2.ª tarjeta (visible solo en modo Gráficos) con 10 colores exclusivos sin duplicados, independiente del color de énfasis global.
  - **Sincronización de Fuente del Gráfico y Cascada Automática:** Convertido el ajuste **Cambio automático de fuente en gráficos** a menú **Manual / Automático**, añadida la opción **Sincronizar fuente de gráficos con cotizaciones** con diálogo al primer cambio, desbloqueo de unión de períodos en modo Automático y selector **Fuente del gráfico** inferior.
  - **Ventana Modal de Ayuda `?` y Atenuación de Divisas Repetidas:** El botón **`?`** abre ahora una ventana modal con sección plegable de **Atajos**; las divisas ya presentes se atenúan y bloquean para evitar duplicados.
  - **Borrado de Logs a los 7 Días y Envío Directo Formspree:** Interruptor dependiente **Eliminar logs tras 7 días** y envío directo por Formspree (`https://formspree.io/f/xbgykaap`) en todos los reportes y comentarios, eliminando `mailto:`.
- **Escritorio:**
  - **Linux (GTK 4):** Diálogo inicial para **acceso directo en el escritorio**, botón dinámico en barra y ajuste para ocultarlo (`desktop_shortcut.py`).
  - **Windows (GTK 4 y Flutter):** Detección en tiempo real y creación de `.lnk` en Escritorio cuando falta, manteniendo la opción en el instalador `.exe`.
  - **macOS (Flutter):** Detección y creación de enlace en `~/Desktop/CoinCalc.app` junto con `/Applications` en el `.dmg`.
- **Móvil:**
  - **Todo Móvil:** **Diseño en pares (2 columnas)** en orientación horizontal, desplazamiento automático suave hacia el gráfico al activarlo y botón compacto **`Fuentes`** cuando falta ancho en vertical.
  - **Android (Kotlin):** Cerradas todas las brechas de paridad: **selector libre RGB/HSV** con contraste automático WCAG, **atajos físicos de teclado** (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+0`, `Ctrl+S`/`Ctrl+,`, `Ctrl++`/`Ctrl+-`) y **aviso post-crash** en la siguiente ejecución (`CC-CRASH-001`).
  - **iOS (Flutter):** **Selector libre RGB/HSV** con contraste automático y captura global de cierres inesperados.

### Mejoras y Experiencia de Uso (UX)
- **Todas las Plataformas:**
  - Vista previa formateada con **enlaces clicables**, **Ver todo** plegable y botones adaptativos en el aviso de actualización (sin `Warnings`); **Ver cambios** restringido a versiones nuevas; hasta 4 viñetas breves en Ajustes; aclarado el texto *"fuente de cotización"* en Español y Portugués.
  - Desbloqueada la selección de períodos soportados por la categoría cuando el respaldo automático de gráficos está activado.

### Correcciones de Errores
- **Todas las Plataformas:**
  - Corregido el cálculo y visibilidad inmediata del desglose Wise tras intercambiar divisas (`⇄`).
  - Separado el color del gráfico respecto al color de énfasis general de la interfaz.
  - Corregida la superposición en barra superior estrecha en Móvil.

### Seguridad y Privacidad
- **Todas las Plataformas:**
  - Catálogo unificado **`CC-*`** (`CC-CRASH-001`, `CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`, `CC-CALC-004`, `CC-VAL-005`, `CC-UPD-006`, `CC-IO-007`, `CC-CLIP-008`, `CC-ERR-000`), saneamiento de logs, soporte anónimo y aviso secundario hacia **GitHub Issues** si falla Formspree.

### Documentación y CI/CD
- **Todas las Plataformas, Web y CI:**
  - Creados `WARNINGS.md` y `ERRORS_GUIDE.md`, completado `MISSING_FEATURES.md` sin pendientes, migrado el formulario web (`site/`) a Formspree con detección automática de error en bugs y añadido enlace `/Applications` en `.dmg` para macOS.

## [0.5.1] - 2026-12-16

### Funciones Implementadas
- **Todas las Plataformas:**
  - **Nuevos Períodos en Gráficos (`15d`, `3m`, `6m`):** Añadidos **15 días**, **Trimestre (`3m`)** y **Semestre (`6m`)** en todos los proveedores compatibles y en los 6 idiomas (`1h → 24h → Semana → 15 días → Mes → Trimestre → Semestre → Año → Década → 15a → 20a → 30a → Personalizado`).
  - **Icono Unificado de Gráficos y Panel Retráctil `?` Ayuda:** Sustituido el botón de texto *"Simple / Avanzado"* por el **icono de gráfico** de Android con tooltip *"Mostrar gráficos"* (renombrando el modo *"Avanzado"* a **Gráficos** en los 6 idiomas) y añadido el botón **`?` Ayuda** entre Gráficos y Configuración para desplegar el panel retráctil de **Atajos** justo debajo. *(Tutoriales interactivos en la hoja de ruta.)*
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows / macOS (Flutter Desktop):**
    - Añadidos atajos `Ctrl+G` (Gráficos) y `Ctrl+H` (`?` Ayuda).
    - Eliminado el botón de calculadora de la barra superior y mostrado el icono de calculadora **dentro** del campo de importe enfocado (`Manual` predeterminado abre con el icono interno o `Ctrl+T`; `Automático` abre al enfocar y se contrae al pulsar fuera), además de añadir el botón inferior **`Contraer ↑`** bajo el teclado.

### Mejoras y Experiencia de Uso (UX)
- **Todas las Plataformas:**
  - **Período Predeterminado `Año` y Comportamiento Unificado de la Calculadora:** Cambiado el plazo predeterminado del primer inicio de `Semana` a **`Año` (`year`)** y unificada la opción **Comportamiento de la calculadora** bajo **Configuración → General → Comportamiento de la app** en Escritorio y Móvil.
  - **Configuración Reorganizada y Etiquetas Claras:** Dividida **General** en **Comportamiento de la app**, **Fuentes de cotización y gráficos** y **Actualizaciones y diagnóstico**; dividida **Apariencia** en **Comportamiento de visualización** (*Idioma → Formato de fecha → Formato de hora → Modo de visualización predeterminado → Visualización de monedas → Decimales → Zoom %*) y **Colores y temas** (resolviendo las etiquetas duplicadas *"Color personalizado"* como **Color de énfasis personalizado** y **Color de fuente personalizado**).
  - **Estandarización de Changelogs en 6 Idiomas:** Alineados los 5 Changelogs traducidos (`pt_BR`, `es`, `de`, `fr`, `ja`) 1:1 con la plantilla estructural en inglés (`coincalc-linux-changelog-standard`) y localizado el visor de Changelog en Android Kotlin para los 6 idiomas.
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows / macOS (Flutter):** Eliminada la barra web de idiomas (`🌐 [...]`) y los enlaces relativos Markdown sin procesar dentro del visor sin conexión.

### Corrección de Errores (Bugs)
- **Todas las Plataformas:**
  - **Precisión del Límite de 30 Años en Yahoo (`30y`):** Eliminado `30y` no soportado de **Yahoo Finance** y **Yahoo Cripto** (cuya serie `=X` comienza en nov/2003), atenuando y deshabilitando `30 años` correctamente bajo la Opción B.

### Rendimiento
- **Todas las Plataformas:**
  - **Segmentación Real de 30 Años en BCB PTAX (`30y`):** Segmentadas las consultas históricas de **BCB PTAX** en ventanas de hasta `10` años con `$select=cotacaoVenda,dataHoraCotacao` para mantener cada respuesta por debajo de `2 MB` y mostrar los **30 años reales (1996–2026)**.

## [0.5.0] - 2026-12-16

### Funciones Implementadas
- **Todas las Plataformas:**
  - **Plazos Largos (`15y`, `20y`, `30y`) y Rango Personalizado:** Añadidos **15 años**, **20 años**, **30 años** y **Rango personalizado** en Yahoo Finance, Yahoo Cripto, Frankfurter (desde 1999), BCB PTAX (`$top=15000`), Bank of Canada y Binance manteniendo los gráficos con Wise y dejando atenuados y deshabilitados los períodos no soportados (Opción B).
  - **Cambio Manual/Automático de Fuente en Gráficos y Menú Inteligente:** Añadida en **Configuración → General** la opción **Cambio automático de fuente en gráficos** (**Manual** predeterminado); sin historial en modo Manual, CoinCalc sondea fuentes gratuitas y muestra una lista opaca solo con proveedores compatibles (conservando las tasas y tarifas Wise).
  - **Formato Global de Fecha y Hora Adaptado al Idioma:** Marcas de tiempo de estado, eje X/tooltips del gráfico, selectores de fecha y registros se adaptan dinámicamente al idioma activo y a los nuevos selectores en **Apariencia** (**Formato de fecha**: `Automático`, `Europeo DD/MM/AAAA`, `Americano MM/DD/AAAA`; **Formato de hora**: `Automático`, `24 horas`, `12 horas AM/PM`).
- **Escritorio (Desktop):**
  - **Linux (GTK 4), Windows y macOS (Flutter):** Campos enmascarados con barras `/` dibujadas (`DD/MM/AAAA` / `MM/DD/AAAA`) sincronizados con un calendario desplegable integrado.
- **Móvil (Mobile):**
  - **Android (Kotlin) e iOS (Flutter):** Diálogos nativos de selector de fechas del sistema para elegir el rango personalizado.

### Mejoras y Experiencia de Uso (UX)
- **Todas las Plataformas:**
  - **Validación Estricta de Fechas y Orden en Apariencia:** Invertir `Fecha de inicio < Fecha de fin` muestra un aviso rojo en línea con borde fino adaptado al tema; limitado `auto_fallback_source` únicamente a la conversión numérica; movida **Visualización de monedas** a la **1.ª opción** en **Configuración → Apariencia** en GTK 4, Flutter y Android Kotlin.

## [0.4.4.1] - 2026-12-15 (Android)

### Mejoras y Experiencia de Uso (UX)
- **Móvil (Mobile):**
  - **Android (Kotlin):** Rediseñados los botones emergentes de **Acerca de** (`Sitio web oficial`, `GitHub`, `Flathub` y `Otras plataformas` desplegable) como cajas redondeadas agrupadas estilo Libadwaita/Zorin (`16.dp` externo / `6.dp` interno, espaciado `3.dp`) con tinte contrastado (`#242A38` oscuro / `#E7ECF5` claro). *(Linux e iOS siguen en `0.4.4`; Windows y macOS en `0.4.3.2`.)*

### Corrección de Errores (Bugs)
- **Móvil (Mobile):**
  - **Android (Kotlin):** Aplicado `opaqueSurface` en `surfaceContainer*` del esquema Glass y `containerColor` opaco explícito (`tonalElevation = 0.dp`) en los 9 `DropdownMenu` de Android (selector de período, selector de fuente superior y todos los menús de Configuración), eliminando transparencias en listas mientras las tarjetas conservan el efecto cristal.

## [0.4.4] - 2026-12-15 (Linux, Android e iOS)

### Funciones Implementadas
- **Escritorio (Desktop):**
  - **Linux (GTK 4):** Añadida la opción **Mantener contraste automático** en **Apariencia** (activada por defecto), adaptando tarjetas, bordes de entradas/botones, texto atenuado y contraste (`WCAG >= 4.2:1`) con fondos claros u oscuros personalizados.
- **Móvil (Mobile):**
  - **Android (Kotlin):** Añadida la opción **Mantener contraste automático** en **Apariencia** (activada por defecto) manteniendo relación `WCAG >= 4.2:1` en fondos Glass/personalizados.

### Mejoras y Experiencia de Uso (UX)
- **Escritorio (Desktop):**
  - **Linux (GTK 4):** Renderizado limpio del Changelog en Markdown (títulos, negrita/cursiva, código inline, viñetas y enlaces) mediante Pango, visor de Licencia en `Gtk.TextView` desplazable sin preselección de texto y eliminación del tinte azul de selección en **Otras plataformas** dentro de Acerca de.
- **Móvil (Mobile):**
  - **Android (Kotlin) e iOS (Flutter):** Actualizado el icono del botón **Contraer** debajo de la calculadora para apuntar hacia arriba (`↑`). *(Lanzamientos aislados `v0.4.4` para Linux, Android e iOS; Windows y macOS permanecen en `0.4.3.2`.)*

### Corrección de Errores (Bugs)
- **Móvil (Mobile):**
  - **Android (Kotlin):** Restaurado el diálogo modal **Acerca de** (`AlertDialog` igual a Licencia y Changelog) utilizando PNG raster `R.drawable.ic_launcher_fg`, evitando el fallo con iconos adaptativos XML en Compose.

## [0.4.3.2] - 2026-12-15

### Funciones Implementadas
- **Todas las Plataformas:**
  - **Aviso de Versión Actualizada:** Notificación explícita mostrando el número de versión activo cuando la app ya está al día.
- **Móvil (Mobile):**
  - **Android (Kotlin) e iOS (Flutter):** Añadido botón inferior **Contraer** en el teclado de calculadora, cierre al tocar el fondo fuera de los campos y página interna **Acerca de** con botón atrás (`←`), Sitio web, GitHub, Flathub y menú desplegable Otras plataformas.

### Mejoras y Experiencia de Uso (UX)
- **Todas las Plataformas:**
  - **Etiquetas Claras de Cambio Automático de Fuente (PT-BR y ES):** Actualizado `auto_fallback` a **"Trocar fonte de cotação automaticamente"** (Portugués) y **"Cambiar fuente de cotización automáticamente"** (Español), evitando confusión con el color de fuente (Francés sin cambios).
  - **Resiliencia del Buscador de Actualizaciones:** Fallback por redirección web directa a GitHub Releases evitando errores falsos por límite de API.
- **Escritorio (Desktop):**
  - **Windows y macOS (Flutter):** Actualizado `buildTheme` para que los colores de fuente personalizados tiñan también iconos y etiquetas secundarias.
- **Móvil (Mobile):**
  - **Android (Kotlin):** Propagado `LocalContentColor` en el `Scaffold` raíz y superficies translúcidas para que la flecha (`⇄`), *"Con impuesto (Wise)"* e iconos respeten el color de tema/fuente, y paneles de Configuración **100 % opacos**.
  - **iOS (Flutter):** Color de fuente personalizado aplicado a iconos y etiquetas secundarias.

### Corrección de Errores (Bugs)
- **Escritorio (Desktop):**
  - **Linux (GTK 4):** El intercambio (`⇄`) ahora actualiza también el gráfico en Modo Avanzado.
  - **Windows y macOS (Flutter):** Corregidos `getPairRate()` e intercambio (`⇄`) manteniendo fijo el valor superior, intercambiando escalas, recalculando de inmediato y refrescando tarifas Wise.
- **Móvil (Mobile):**
  - **Android (Kotlin) e iOS (Flutter):** Corregidos `getPairRate()` e intercambio (`⇄`) manteniendo fijo el importe superior, intercambiando escalas, recalculando campos inferiores y refrescando comisiones Wise.

## [0.4.3.1] - 2026-12-15

### Funciones Implementadas
- **Todas las Plataformas:**
  - **Sitio Web Oficial y Menú Dinámico «Otras plataformas» en Acerca de:** Añadido enlace clicable al **Sitio web oficial** (`https://tebaldimaster.github.io/CoinCalc/`) encima de GitHub y sustituido el elemento genérico `Móvil` por el menú retráctil **Otras plataformas** filtrando la plataforma actual con enlace directo a descargas.

### Mejoras y Experiencia de Uso (UX)
- **Escritorio (Desktop):**
  - **Linux (GTK 4):** Mayor margen inferior y redimensionamiento automático de altura al expandir o contraer **Otras plataformas** en Acerca de.

## [0.4.3] - 2026-12-15

### Funciones Implementadas
- **Todas las Plataformas:**
  - **Icono Unificado, Formato `Código — Nombre` y Color de Fondo Personalizable:** Renderizado [`assets/coincalc.svg`](../assets/coincalc.svg) en `.png`, `.ico` y `mipmap-*` adaptativos en **Linux**, **Windows**, **macOS**, **Android** e **iOS**; formato predeterminado **`Código — Nombre`** configurable en **Apariencia** (*Solo código*, *Código y nombre*, *Solo nombre*) y **Color de fondo** (`Automático / Personalizado`).
  - **Pop-up Inicial de Actualización y Recuperación de Fallos:** Alerta al iniciar (**Actualizar ahora**, **Recordarme más tarde**, **Cancelar**), invitación en Configuración (**actual → nueva**, resumen y **Ver cambios**) y recuperación ante errores (**Reportar error**, **Intentar de nuevo**).
- **Escritorio (Desktop):**
  - **Windows y macOS (Flutter):** Historial `bcb`/`boc`/`kraken`/`yahoo_crypto` y tooltips interactivos en los gráficos Flutter.
- **Móvil (Mobile):**
  - **Android (Kotlin):** Tema oscuro **Glass** predeterminado (inspirado en Semifusa Android Player con orbes y pestañas **General**, **Apariencia**, **Ayuda**), **Modo Avanzado + gráficos `Canvas`**, 28 fiduciarias + 13 criptos con búsqueda, copias, tasas unitarias, caché sin conexión, registros, proveedores completos (`Yahoo`, `AwesomeAPI`, `BCB`, `BoC`, `Kraken`), opción **Calculadora interna vs. Teclado numérico**, bordes nítidos en selectores de divisa y flujo guiado de permisos APK.
  - **iOS (Flutter):** Opción móvil **Calculadora interna vs. Teclado numérico**, bordes visibles en selectores de divisa, gráficos `bcb`/`boc`/`kraken`/`yahoo_crypto` con tooltips y guía tutorial para actualización por sideload.

### Mejoras y Experiencia de Uso (UX)
- **Todas las Plataformas:**
  - **Adición `+` Solo Fiduciaria:** El botón `+` nunca añade criptomonedas automáticamente y sustituye monedas no calculables por una fiduciaria compatible.

### Seguridad y Privacidad
- **Todas las Plataformas:**
  - **Endurecimiento OWASP:** Registros privados `0o600` (eliminado `/tmp`), validación estricta `#RRGGBB`, límites AST y de exponentes, HTTPS estricto con tope de `2 MB` y sanitización CRLF en `reply_email`.
- **Móvil (Mobile):**
  - **Android (Kotlin):** Ofuscación R8, `allowBackup="false"`, `usesCleartextTraffic="false"` y `network_security_config.xml`.

### Documentación y CI/CD
- **Todas las Plataformas, Web y CI:** Creado rastreador `MISSING_FEATURES.md` y reintentos en subidas de artefactos en GitHub Actions.

## [0.4.2] - 2026-12-14

### Funciones Implementadas
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows / macOS (Flutter):** Historial OHLC en **Kraken** (`Día`, `Semana`, `Mes`, `Año`) y período **`Hora (1h)`**.
  - **Linux (GTK 4):** Lista de verificación interna Core Features, captura automatizada Xvfb ([`tests/capture_screenshots.py`](../tests/capture_screenshots.py)) y skill `coincalc-verify`.

### Corrección de Errores (Bugs)
- **Todas las Plataformas:**
  - **Wise en Importes Pequeños y Comisiones:** Reintento por divisa con `1000.0` bajo el mínimo de API evitando activar `auto_fallback_source`; línea dedicada **"Con impuesto"** mostrando **importe y porcentaje deducido** (`-simbolo valor (-pct%)`); corrección de precedencia en `fetch_combined_rates` para pares mixtos Fiduciaria + Cripto.
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows / macOS (Flutter):**
    - Corregido historial en **CoinGecko** y **Binance** para pares **Fiduciaria → Cripto** por inversión automática, **Yahoo Finance (Crypto)** para pares no-USD combinando `{CRYPTO}-USD` con `USD{FIAT}=X`, y fallback automático de gráficos cuando `auto_fallback_source` está activo (p. ej. `PEARL -> BRL`).
    - **`Día (24h)`** mediante `range=2d` y cortes `1h`/`24h` anclados al último dato bursátil evitando `CC-HIST-002`; alineación cripto-cripto, sanitización Cairo y validaciones de respuesta en Binance/Kraken/CoinGecko.
    - Los fallos de gráfico abren `CC-HIST-002` aclarando que la conversión sigue activa; coherencia inmediata en el menú de períodos sin oscilación; cambio Cripto → Fiduciaria creando `USD → USD` contrae a Modo Simple sin `CC-HIST-002`.
  - **Linux (GTK 4):** Eliminado el bucle de diseño y consumo de RAM en GTK 4 (`ScrolledWindow`/`Revealer`/`DrawingArea` con `NEVER`, elipse en tasa unitaria, contracción inmediata y altura escalada) con expansión/contracción limpia para Calculadora (`Ctrl+T`) y Modo Avanzado (`Ctrl+M`).

## [0.4.1] - 2026-12-14

### Funciones Implementadas
- **Todas las Plataformas:**
  - **Visor de Changelog y Menú Ayuda Unificado (`Configuración → Ayuda`):** Añadido **Changelog** en 6 idiomas, **Acerca de** clicable y opciones agrupadas (**Acerca de**, **Atajos**, **Enviar feedback**, **Buscar actualizaciones**, **Licencia**, **Changelog**).
  - **Preferencias de Actualización y Fuente Automática Separadas:** Separado *Buscar actualizaciones automáticamente* de *Actualizar automáticamente* y activado `auto_fallback_source` por defecto en **General**.
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows / macOS (Flutter):** Píldora agrupada `[Fiduciaria | Cripto] + Selector` en barra superior.
- **Móvil (Mobile):**
  - **Android (Kotlin):** Puerto nativo inicial en Kotlin + Jetpack Compose / Material You con colores dinámicos, píldora `[Fiduciaria | Cripto]`, 2–4 monedas, subunidades, evaluador matemático y reporte `mailto:`.

### Corrección de Errores (Bugs)
- **Todas las Plataformas:** Cambio de divisas sincroniza la vista, limpia escalas obsoletas, recalcula al instante y abre `CC-SRC-003` / `CC-NET-001` ante fallos.

### Documentación y CI/CD
- **Móvil, Web y CI:** Añadido `.github/workflows/build-android-kotlin.yml` para compilaciones APK automatizadas.

## [0.4.0] - 2026-12-14

### Funciones Implementadas
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows (Flutter):**
    - **Criptomonedas y Stablecoins:** 12 criptos consolidadas (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) + **Pearl (`PEARL`)**, fuentes cripto simultáneas (**CoinGecko**, **Binance**, **Kraken**, **Yahoo Finance Crypto**), switch **Fiduciaria | Cripto** por columna y selector de subunidades (`sat`, `Gwei`, `lamport`, `litoshi`).
    - **Zoom y Escala Dinámica:** `Ctrl + Scroll` (`75%–150%`), `Ctrl+0`, ajuste porcentual en **Apariencia**, entrada en **Atajos**, escala dinámica al maximizar/redimensionar y vista previa de expresión matemática +4–5 pt mayor.

## [0.3.1] - 2026-12-14

### Funciones Implementadas
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows (Flutter):** Renombrado a **Banco Central do Brasil (PTAX)**, añadido **Bank of Canada** (`boc`) mediante API Valet (`Semana`, `Mes`, `Año`, `Década`), convertido **Tebaldi** en enlace clicable en Acerca de y espacios de enlaces para GitHub, Flathub y Móvil.

### Corrección de Errores (Bugs)
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows (Flutter):** Alternar **Con impuesto** en Wise conserva fijo el 1.er bloque y recalcula únicamente los bloques 2 a N.

## [0.3.0] - 2026-12-14

### Funciones Implementadas
- **Todas las Plataformas:** Licencia MIT ([LICENSE](../LICENSE)), visor de **Licencia** en **Ayuda** y aviso explícito de **Privacidad** (sin telemetría en segundo plano; reportes opcionales).
- **Escritorio (Windows) y Móvil (Android e iOS):** App multiplataforma **Flutter** (`flutter_app/`, Material 3) con paridad completa: 2–4 divisas, edición bidireccional, 6 proveedores (Wise con impuesto), evaluador matemático, teclado, gráficos `fl_chart`, 6 idiomas, caché sin conexión, reporte `mailto:` y registros.

### Mejoras y Experiencia de Uso (UX)
- **Escritorio (Desktop):**
  - **Linux (GTK 4) y Windows:** Actualizado `coincalc/logger.py` para usar `tempfile.gettempdir()` multiplataforma.

### Documentación y CI/CD
- **Todas las Plataformas, Web y CI:** READMEs y Changelogs en 6 idiomas (`docs/README.*.md`, `docs/CHANGELOG.*.md`) y workflows `.github/workflows/build-windows.yml` y `.github/workflows/build-flutter.yml`.

## [0.2.0] - 2026-12-14

### Funciones Implementadas
- **Escritorio (Desktop):**
  - **Linux (GTK 4):**
    - **Diagnóstico y Reporte de Errores:** Códigos (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`), diálogo **Reportar error** con correo opcional para respuesta y borrador de correo con datos del sistema, divisas y registro de sesión.
    - **Registros Temporales y Persistentes:** Logger (`/tmp/coincalc-session.log` + buffer circular) con captura de fallos `sys.excepthook` y `threading.excepthook` + opción **Guardar registros al salir** (`persist_logs`) en `data/coincalc.log`.
    - **Feedback, Actualizador (`updater.py`), Traducciones y Pruebas:** Formulario **Enviar feedback**, **Buscar actualizaciones** (GitHub Releases, `.deb`, Flathub), **Actualizar automáticamente**, traducciones completas en 6 idiomas y pruebas unitarias.

## [0.1.0] - 2026-12-14

### Funciones Implementadas
- **Escritorio (Desktop):**
  - **Linux (GTK 4 + Libadwaita):**
    - **Interfaz Nativa Zorin OS / GNOME:** Ventana Adwaita con consulta al iniciar, actualización manual (`Ctrl+R`), caché JSON sin conexión, 2–4 columnas con búsqueda, banderas, intercambio (`⇄`), tasa unitaria y copia de valor/resumen en 1 clic.
    - **Fuentes de Cambio:** **Wise** (con simulación de tarifa + IOF), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)** y **Open ExchangeRate-API**.
    - **Calculadora, Gráficos y Configuración:** Evaluador matemático seguro (`+`, `-`, `*`, `/`, `()`, `%`) + teclado retráctil (`Ctrl+T`); **Modo Simple** y **Modo Avanzado** (`Ctrl+M`, gráficos **Cairo** con estadísticas Mín/Máx/Var % y tooltips); **Configuración** (`Ctrl+,` / `Ctrl+S`: 2–10 decimales, 6 idiomas, temas, selector de colores, Acerca de y Atajos); icono vector (`coincalc.svg`) y lanzadores `.desktop`.
