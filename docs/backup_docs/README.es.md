<div align="center">

🌐 [English](../README.md) | [Português (Brasil)](README.pt-BR.md) | **Español** | [Deutsch](README.de.md) | [Français](README.fr.md) | [日本語](README.ja.md)

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Calculadora de divisas y gráficos de tipo de cambio nativa en GTK 4 & Libadwaita para Linux.**

[![Versión](https://img.shields.io/badge/versión-0.5.1-blue.svg)](CHANGELOG.es.md)
[![Licencia: MIT](https://img.shields.io/badge/Licencia-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Propósito

**CoinCalc** ofrece una experiencia nativa para Zorin OS y GNOME, permitiendo conversiones rápidas y precisas junto con gráficos históricos de divisas. Permite comparar tasas comerciales en tiempo real, simular el monto final en **Wise** (incluyendo tarifas e impuestos) y analizar tendencias históricas de hasta 30 años.

## Características

- **Conversor Multidivisa (2 a 4 Columnas):** Compara 2 divisas por defecto o añade hasta 4 (`+`), elimina columnas (`×`), edita bidireccionalmente en cualquiera de ellas, intercambia divisas adyacentes (`⇄`) y guarda las últimas usadas.
- **Múltiples Fuentes Simultáneas:** **Wise** (con impuesto), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada**, **Open ExchangeRate-API** + **CoinGecko**, **Binance**, **Kraken** y **Yahoo Finance (Crypto)** para 12 criptos/stablecoins + **Pearl (`PEARL`)**, con escalas (`sat`, `Gwei`, `lamport`, `litoshi`) y cambio automático de fuente.
- **Zoom y Escala Dinámica:** `Ctrl + Scroll`, `Ctrl+0`, porcentaje en Apariencia y escala automática de ventana.
- **Multiplataforma:** Linux GTK 4, **Flutter** (`flutter_app/`) y **Android Nativo Kotlin / Jetpack Compose** (`android_kotlin/`).
- **Calculadora Integrada:** Admite expresiones (`150 + 45`, `200 * 1.15`, `%`), icono de calculadora dentro del campo enfocado en Escritorio (modos **Manual** / **Automático**) y botón **`Contraer ↑`** (`Ctrl+T`).
- **Modo Simple y Gráficos (`Ctrl+G`) y Ayuda (`?` / `Ctrl+H`):** Restaura el tamaño original en Simple; en Gráficos muestra curvas **Cairo** (**1h**, **24h**, **Semana**, **15 días**, **Mes**, **Trimestre**, **Semestre**, **Año** [predeterminado], **Década**, **15a**, **20a**, **30a** [1996–2026 en BCB PTAX], **Personalizado** con calendario en Escritorio / selectores nativos en Móvil y validación `Inicio < Fin`) con **cambio Manual/Automático de fuente + lista inteligente disponible**, Mín, Máx, Variación (`%`) y tooltip interactivo.
- **Caché Sin Conexión y Personalización (`Ctrl+,` / `Ctrl+S`):** 2 a 10 decimales, tema **Glass** (Android)/Sistema/Claro/Oscuro, color de énfasis, fuente y fondo, **Mantener contraste automático (`WCAG >= 4.2:1`)**, **Formato de Fecha y Hora** (`Auto / EU / US`, `Auto / 24h / 12h`), etiquetas **`Código — Nombre`**, entrada móvil (**calculadora interna vs teclado numérico**) con borde visible, pestañas reorganizadas en **General** y **Apariencia**, **Acerca de** con Sitio oficial y **Otras plataformas**, **Changelog** unificado en 6 idiomas y flujo guiado de actualización.
- **Diagnóstico y Comentarios:** Códigos de error (`CC-NET-001`), registro de sesión opcional y envío directo por correo.

## Tecnologías Utilizadas

- **Python 3, GTK 4 & Libadwaita (`PyGObject`), Cairo (`pycairo`), CSS & SVG:** Edición nativa Linux y Windows GTK 4 (`PyInstaller`).
- **Dart & Flutter (`flutter_app/`):** Compilaciones **Material You (Material 3)** para **Windows**, **iOS** y **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`).
- **Kotlin & Jetpack Compose (`android_kotlin/`):** App Android nativa con tema **Glassmorphism**, gráficos en `Canvas`, `FileProvider` y R8/ProGuard (`Gradle`).
- **HTML5, CSS3 & JavaScript (`site/`):** Sitio oficial en GitHub Pages.
- **Empaquetado y CI/CD:** `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg`, SVG/PNG/ICO y **GitHub Actions**.

## Instalación en Linux

### Opción 1: Paquetes / Binarios Listos
- **Ubuntu / Zorin OS / Debian (`.deb`):** `sudo apt install ./coincalc_0.2.0_all.deb`
- **Flatpak:** `flatpak install flathub com.tebaldi.CoinCalc`

### Opción 2: Desde el Código Fuente
1. **Instalar dependencias:**
   - Ubuntu/Debian/Zorin: `sudo apt install -y git python3 python3-gi python3-cairo gir1.2-gtk-4.0 gir1.2-adw-1`
   - Fedora: `sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita`
   - Arch: `sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita`
2. **Clonar y ejecutar:**
   ```bash
   git clone https://github.com/TU_USUARIO/CoinCalc.git ~/.CoinCalc
   cd ~/.CoinCalc && python3 main.py
   ```

## Atajos de Teclado

| Atajo | Acción |
| :--- | :--- |
| `Ctrl+R` | Actualizar tasas |
| `Ctrl+G` | Alternar Simple / Gráficos |
| `Ctrl+H` | Mostrar / ocultar Ayuda (Atajos) |
| `Ctrl+T` | Mostrar / ocultar teclado |
| `Ctrl + Scroll` / `Ctrl+0` | Zoom (+ / - / 100%) |
| `Ctrl+,` / `Ctrl+S` | Abrir Configuración |

## Comentarios y Reportes

¡Tu opinión es bienvenida! [Abre un *issue* en GitHub](https://github.com/TebaldiMaster/CoinCalc/issues/new) ([ver issues](https://github.com/TebaldiMaster/CoinCalc/issues)), usa la pestaña de comentarios en [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/), o dentro de la app ve a **Configuración → Ayuda → Enviar comentarios** / **Reportar error**.

## Privacidad

**CoinCalc** no recopila telemetría automática ni datos personales en segundo plano.
Los **únicos** datos que se recopilan son exclusivamente para **reportes de errores/fallos y comentarios**, y **aun así es completamente opcional**: nada se envía automáticamente. Solo se abre un borrador de correo (`mailto:`) cuando haces clic en **Reportar error** o **Enviar comentarios** (y el correo de respuesta también es opcional).

## Missing Features (Paridad entre Plataformas)

> Seguimiento en [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) — limitaciones actuales fuera de Desktop Linux (GTK 4):
- **Android Nativo (`android_kotlin/`):**
  - La actualización silenciosa sin confirmación del instalador del sistema está restringida por Android fuera de Google Play (CoinCalc guía el permiso de orígenes desconocidos y abre el instalador `.apk`).
  - Selector libre de color RGBA (`ColorWheel`): usa paletas predefinidas de alto contraste.
  - Atajos físicos (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+Scroll`): sustituidos por controles táctiles y control deslizante de zoom.
- **Flutter (`flutter_app/` — iOS, macOS, Windows):**
  - **iOS:** El sandbox de Apple impide instalar `.ipa` dentro de la app; CoinCalc muestra un tutorial guiado (`SideStore`/`AltStore`/`Sideloadly`).
  - **macOS / Windows portátil:** Abre GitHub Releases para descargar `.dmg` o `.exe`/`.zip`.
  - Selector libre de color RGBA y gestos GTK exclusivos de escritorio.
- **Linux Nativo (`coincalc/` — GTK 4):** Ninguna función faltante (`flatpak update` directo en Flatpak).

## Funciones Planificadas (Roadmap)

> Los siguientes elementos son **actualizaciones planificadas** (aún no implementadas):
- **v0.6:** Primero ampliar el límite hasta **10 monedas simultáneas**; después, **selector de 3 modos arriba a la izquierda del gráfico** para alternar entre **modo multi-fuente** (bloqueado en 2 monedas cerrando columnas extra, colores seleccionables en mismo o distinto rango temporal), **modo multi-moneda** (habilita 2 a 10 monedas tomando la 1.ª como referencia, colores personalizables según el color predominante de cada bandera) y **modo Mechas / Candlestick (OHLC)** (también bloqueado en 2 monedas); **vista dividida automática 50% / 50%** con gráficos al usar **iPad/Tablets** (monedas a la izquierda y gráfico a la derecha, intercambiable y desactivable) o **plegables abiertos (Android Fold y iPhone plegable)**; más **estilos visuales de Windows** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**).
- **v0.7:** Interruptor centrado **Cambio ↔ Ultra Calculadora** debajo de la barra principal (con 3 cajas iniciales de moneda/cripto + valor conectadas por operadores matemáticos y sub-interruptor **"Escritura libre"** para ecuaciones como `BTC(1) + USD(20)`), junto con **Tutoriales interactivos** dentro del panel **`?` Ayuda** guiando por conversor, gráficos, fuentes, calculadora y personalización.
