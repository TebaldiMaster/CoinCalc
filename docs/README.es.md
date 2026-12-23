<div align="center">

🌐 [English](../README.md) | [Português (Brasil)](README.pt-BR.md) | **Español** | [Deutsch](README.de.md) | [Français](README.fr.md) | [日本語](README.ja.md)

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Calculadora de divisas y gráficos de tipos de cambio para Linux, Android, Windows, macOS e iOS.**

[![Versión](https://img.shields.io/badge/versión-0.5.3-blue.svg)](CHANGELOG.es.md)
[![Licencia: MIT](https://img.shields.io/badge/Licencia-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Propósito

**CoinCalc** ofrece una experiencia nativa para Zorin OS y GNOME, permitiendo conversiones rápidas y precisas junto con gráficos históricos de divisas. Permite comparar tasas comerciales en tiempo real, simular el monto final en **Wise** (incluyendo tarifas e impuestos) y analizar tendencias históricas de hasta 30 años.

## Advertencias (Warnings)

> Restricciones no implementables impuestas por el sistema operativo, documentadas en [`WARNINGS.md`](../WARNINGS.md):
- **Android (`.apk`):** Fuera de Google Play, Android restringe la sustitución silenciosa del APK sin confirmar en el instalador del sistema; CoinCalc guía el permiso de orígenes desconocidos y lanza el instalador `.apk`.
- **iOS (`.ipa` Sideload):** El sandbox de Apple prohíbe instalar `.ipa` programáticamente fuera de App Store; CoinCalc muestra un tutorial guiado (`AltStore` / `SideStore` / `Sideloadly`, con renovación cada 7 días).
- **macOS (`.dmg`) y Windows Portátil (`.zip`):** Abre GitHub Releases para descargar manualmente en lugar de reemplazo silencioso (`flatpak update` en Linux Flatpak). En la primera apertura en macOS, permite la app en **Ajustes del Sistema → Privacidad y seguridad → Abrir igualmente**.

## Canales de distribución

Las versiones estables se recomiendan para el uso diario. Las experimentales aparecen como «Pre-release» en GitHub y pueden contener errores. Cada plataforma tiene su propio canal.

| Plataforma | Estable | Experimental |
| --- | --- | --- |
| Linux | [linux-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.4.4) | [linux-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) |
| Android | [android-v0.4.4.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.4.4.1) | [android-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) |
| Windows | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [windows-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1) |
| macOS | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [macos-v0.5.2.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/macos-v0.5.2.1) |
| iOS | [ios-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/ios-v0.4.4) | [v0.5.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.5.2) |

La tabla incluye paquetes históricos. Los paquetes para macOS e iOS se distribuyen como `.dmg` e `.ipa`, sin la firma de desarrollador de pago de Apple. Consulta las instrucciones de instalación y las sumas SHA-256 en las páginas de cada versión.

El núcleo compartido en Rust expone la ABI C 1.2 versionada. Linux usa GTK y Python, Android usa Jetpack Compose y Kotlin, y Windows, macOS e iOS usan Flutter y Dart. La v0.5.3 añade los modos Cambio y Pagar, con un catálogo de tarifas de tarjetas. [Política de privacidad](privacy.es.md). [Ramas de desarrollo y estructura del repositorio](../docs/repository-layout.md).

## Características

- **Conversor Multidivisa (2 a 4 Columnas):** Compara 2 divisas por defecto o añade hasta 4 (`+`), elimina columnas (`×`), edita bidireccionalmente en cualquiera de ellas, intercambia divisas adyacentes (`⇄`) y guarda las últimas usadas.
- **Múltiples Fuentes Simultáneas:** **Wise** (con impuesto), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada**, **Open ExchangeRate-API** + **CoinGecko**, **Binance**, **Kraken** y **Yahoo Finance (Crypto)** para 12 criptos/stablecoins + **Pearl (`PEARL`)**, con escalas (`sat`, `Gwei`, `lamport`, `litoshi`) y cambio automático de fuente.
- **Zoom y Escala Dinámica:** `Ctrl + Scroll`, `Ctrl+0`, porcentaje en Apariencia y escala automática de ventana.
- **Calculadora Integrada y 3 Botones de Copia:** Admite expresiones (`150 + 45`, `200 * 1.15`, `%`), icono interno en Escritorio (**Manual** / **Automático**), botón **`Contraer ↑`** y copia de **Resultado**, **Fórmula (`𝑓𝑥`)** o **Resumen + Fuente** (con avisos toast en Móvil).
- **Modo Simple y Gráficos (`Ctrl+G`) y Ayuda Modal (`?` / `Ctrl+H`):** Restaura el tamaño original en Simple; en Gráficos muestra curvas **Cairo** (**1h**–**30a** [1996–2026 en BCB PTAX], **Personalizado**) con **cascada Manual/Automática**, **sincronización separada de fuente**, **10 colores dentro de la tarjeta**, Mín, Máx, Variación (`%`) y tooltip interactivo.
- **Caché Sin Conexión y Personalización (`Ctrl+,` / `Ctrl+S`):** 2 a 10 decimales, tema **Glass** (Android)/Sistema/Claro/Oscuro, **selector libre RGB/HSV** en todas las apps, **Mantener contraste automático (`WCAG >= 4.2:1`)**, **Formato de Fecha y Hora**, etiquetas **`Código — Nombre`**, pestañas **General** y **Apariencia**, **Acceso directo de escritorio**, **Changelog** unificado y flujo guiado de actualización.
- **Diagnóstico y Comentarios:** Catálogo de errores [`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md) (`CC-*`), reporte post-crash al reiniciar, limpieza de logs a los 7 días y envío directo por **Formspree** + **GitHub Issues**.

## Tecnologías Utilizadas

- **Python 3, GTK 4 & Libadwaita + Pango (`PyGObject`), Cairo (`pycairo`), CSS & SVG:** Edición nativa Linux, atajos de escritorio y Windows GTK 4 (`PyInstaller`).
- **Dart & Flutter (`flutter/`):** Compilaciones **Material You (Material 3)** para **Windows**, **iOS** y **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`).
- **Kotlin & Jetpack Compose (`platforms/android/`):** App Android nativa con tema **Glassmorphism**, gráficos en `Canvas`, atajos de teclado físico, `FileProvider` y R8/ProGuard (`Gradle`).
- **HTML5, CSS3 & JavaScript (`site/`):** Sitio oficial en GitHub Pages con formulario directo **Formspree REST API**.
- **Empaquetado y CI/CD:** `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg` (symlink `/Applications`), SVG/PNG/ICO y **GitHub Actions**.

## Compatibilidad y Requisitos del Sistema

| Plataforma | Sistema Operativo y Versión | Arquitectura | Formatos de Paquete, Código e Interfaz | Dependencias y Seguridad | Espacio en Disco y Modo Offline |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+, Ubuntu, Debian, Fedora, Arch (X11 / Wayland) | `x86_64` | `.deb`, `.flatpak`, `.tar.gz` portátil, fuente (`platforms/linux/coincalc/` — **GTK 4 + Libadwaita nativo**, gráficos Cairo, icono unificado) | `.flatpak`: runtime GNOME Platform 50 incluido; `.deb`/fuente: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo` · Endurecimiento OWASP (`0o600`, AST/`#RRGGBB`) | ~25 MB · Caché sin conexión completa (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64 bits) | `x86_64` | Instalador (`-setup.exe`) y Portátil (`.zip`) (`flutter/`), icono unificado | Ninguna (motor Flutter integrado; instalación simple sin admin; protección HTTPS OWASP) | ~30 MB · Caché sin conexión |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | `.apk` firmado (`platforms/android/` — **Kotlin + Jetpack Compose Glassmorphism**, gráficos `Canvas`, icono unificado) | Ninguna (cero telemetría y sin Google Play Services; permisos mínimos: Internet + instalar APK; R8, `allowBackup=false`) | ~10 MB · Caché sin conexión local |
| **iOS** | iOS 15+ (iPhone y iPad) | 64 bits (`arm64`) | `.ipa` sin firma por **Sideload** (`flutter/` — **Flutter Material 3**, icono unificado) | **AltStore**, **SideStore** o **Sideloadly** (Apple ID gratuito, renovación cada 7 días; `ITSAppUsesNonExemptEncryption = false`) | ~20 MB · Caché sin conexión local |
| **macOS** | macOS 12+ (Apple Silicon e Intel) | `arm64` (M1–M4) y `x86_64` | `.dmg` firmado ad-hoc (`flutter/` — **Flutter Material 3**, icono unificado) | Ninguna (motor Flutter incluido; permitir en Privacidad y seguridad en la 1.ª apertura) | ~45 MB · Caché sin conexión local |

## Instalación en Todas las Plataformas

> Descarga instaladores y paquetes desde el [**Sitio Web Oficial**](https://tebaldimaster.github.io/CoinCalc/#downloads) o [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases).

### 1. Linux (`.deb` / `.flatpak` / `.tar.gz` / Código Fuente)
- **Ubuntu / Zorin OS / Debian (`.deb`):** `sudo apt install ./CoinCalc-linux-0.5.3-amd64.deb`
- **Flatpak:** descarga `CoinCalc-linux-0.5.3-x86_64.flatpak` y ejecuta `flatpak install ./CoinCalc-linux-0.5.3-x86_64.flatpak` *(publicación oficial en **Flathub** prevista para `v0.6`)*.
- **Portátil (`.tar.gz`):** `tar -xzf CoinCalc-linux-0.5.3-x86_64.tar.gz && python3 CoinCalc-linux/main.py`
- **Desde el Código Fuente:**
  1. **Instalar dependencias:**
     - Ubuntu/Debian/Zorin: `sudo apt install -y git python3 python3-gi python3-gi-cairo gir1.2-gtk-4.0 gir1.2-adw-1`
     - Fedora: `sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita`
     - Arch: `sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita`
  2. **Instalar Rust** desde [rustup.rs](https://rustup.rs) y un compilador de C (`gcc`). Compilan el núcleo compartido.
  3. **Clonar, compilar el núcleo y ejecutar:**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc
     cargo build --release --locked --manifest-path core/Cargo.toml
     python3 main.py
     ```

### 2. Windows (`-setup.exe` / `.zip` Portátil)
1. Descarga **`CoinCalc-Windows-0.5.3-x64-setup.exe`** o el portátil **`CoinCalc-Windows-0.5.3-x64.zip`**.
2. Ejecuta el instalador (sin privilegios de administrador) o extrae el `.zip` y abre `CoinCalc.exe`. Si SmartScreen avisa, pulsa **Más información** → **Ejecutar de todas formas**.

### 3. Android (`.apk`)
1. Descarga **`CoinCalc-android-0.5.3.apk`** en el teléfono y tócalo para instalar.
2. En la 1.ª instalación, concede **Instalar aplicaciones desconocidas** cuando Android lo solicite.

### 4. iOS (`.ipa` Sideload)
1. Necesitas un ordenador, un cable, una cuenta de Apple (la gratuita sirve) y iOS 15 o posterior. Descarga **`CoinCalc-iOS-0.5.3.ipa`** en el ordenador.
2. Instala Sideloadly en Windows o Mac. En Windows, instala también iTunes e iCloud desde el sitio de Apple, no desde Microsoft Store. Conecta el iPhone o iPad, arrastra **`CoinCalc-iOS-0.5.3.ipa`** a Sideloadly, introduce tu cuenta de Apple e inicia.
3. En iOS 16 o posterior, ve a Ajustes → Privacidad y seguridad → Modo de desarrollador, al final de la lista, actívalo y reinicia el dispositivo.
4. Ve a Ajustes → General → VPN y gestión de dispositivos, toca tu cuenta de Apple y luego Confiar. Después, abre CoinCalc.
5. Con una cuenta gratuita, la app deja de abrirse a los 7 días y el límite es de 3 apps instaladas así. Para renovarla, repite el paso 2 con la misma cuenta, sin borrar la app. AltStore Classic y SideStore son alternativas que renuevan las apps en segundo plano.

Ayuda oficial: [Sideloadly](https://sideloadly.io/) · [AltStore Classic](https://faq.altstore.io/) · [SideStore](https://docs.sidestore.io/)

### 5. macOS (`.dmg`)
1. Requiere macOS 12 o posterior. Descarga y abre **`CoinCalc-macOS-0.5.3.dmg`**, y arrastra CoinCalc a la carpeta Aplicaciones.
2. Abre CoinCalc. macOS muestra un aviso porque la app no tiene el certificado de pago de Apple. Cierra el aviso sin mover la app a la papelera.
3. Ve a Ajustes del Sistema → Privacidad y seguridad, baja hasta Seguridad y haz clic en Abrir igualmente. El botón está disponible durante aproximadamente una hora. Confirma con tu contraseña. Solo hace falta la primera vez que abres cada versión.
4. Si macOS dice que la app está dañada o el botón no aparece, vuelve a descargar el archivo desde la página de la versión. Si continúa, ejecuta en Terminal:
   ```bash
   xattr -dr com.apple.quarantine /Applications/coincalc.app
   ```

Ayuda oficial: [Apple](https://support.apple.com/102445)

## Atajos de Teclado

| Atajo | Acción |
| :--- | :--- |
| `Ctrl+R` | Actualizar tasas |
| `Ctrl+G` | Alternar Simple / Gráficos |
| `Ctrl+H` | Abrir / cerrar Ayuda modal (Atajos) |
| `Ctrl + Scroll` / `Ctrl+0` | Zoom (+ / - / 100%) |
| `Ctrl+,` / `Ctrl+S` | Abrir Configuración |

## Comentarios y Reportes

¡Tu opinión es bienvenida! [Abre un *issue* en GitHub](https://github.com/TebaldiMaster/CoinCalc/issues/new) ([ver issues](https://github.com/TebaldiMaster/CoinCalc/issues)), envía tu mensaje directo vía **Formspree** en [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/), o dentro de la app ve a **Configuración → Ayuda → Enviar comentarios** / **Enviar reporte** (`ERRORS_GUIDE.md`).

## Privacidad

**CoinCalc** no recopila telemetría automática ni datos personales en segundo plano.
Los **únicos** datos enviados corresponden exclusivamente a **reportes de errores/crashes y comentarios** (`Formspree` POST o **GitHub Issue** opcional) cuando tú lo solicitas — nada se envía sin permiso. Tanto el correo de respuesta como el contexto son opcionales y los logs locales caducan automáticamente a los **7 días** por defecto.

## Missing Features (Paridad entre Plataformas)

> Seguimiento en [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) (las restricciones no implementables del sistema se listan en [`WARNINGS.md`](../WARNINGS.md)):

Ninguna función faltante.

## Funciones Planificadas (Roadmap)

> Los siguientes elementos son **actualizaciones planificadas** (aún no implementadas):
- **v0.6:** Primero ampliar el límite hasta **10 monedas simultáneas**; después, **selector de 3 modos arriba a la izquierda del gráfico** para alternar entre **modo multi-fuente** (bloqueado en 2 monedas cerrando columnas extra, colores seleccionables en mismo o distinto rango temporal), **modo multi-moneda** (habilita 2 a 10 monedas tomando la 1.ª como referencia, colores personalizables según el color predominante de cada bandera) y **modo Mechas / Candlestick (OHLC)** (también bloqueado en 2 monedas); **vista dividida automática 50% / 50%** con gráficos al usar **iPad/Tablets** (monedas a la izquierda y gráfico a la derecha, intercambiable y desactivable) o **plegables abiertos (Android Fold y iPhone plegable)**; **estilos visuales de Windows** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**); y **envío oficial del paquete a Flathub** (`com.tebaldi.CoinCalc`).
- **v0.7:** Interruptor centrado **Cambio ↔ Ultra Calculadora** debajo de la barra principal (con 3 cajas iniciales de moneda/cripto + valor conectadas por operadores matemáticos y sub-interruptor **"Escritura libre"** para ecuaciones como `BTC(1) + USD(20)`), junto con **Tutoriales interactivos añadidos dentro del área existente de Ayuda (`?`)** (donde hoy están los Atajos) guiando por conversor, gráficos, fuentes, calculadora y personalización.
