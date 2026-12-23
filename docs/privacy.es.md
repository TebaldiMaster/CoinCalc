🌐 [English](privacy.md) | [Português (Brasil)](privacy.pt-BR.md) | **Español** | [Deutsch](privacy.de.md) | [Français](privacy.fr.md) | [日本語](privacy.ja.md)

# Política de privacidad de CoinCalc

Se aplica a las apps CoinCalc 0.5.3. Actualizada el 23/12/2026.

CoinCalc no tiene cuentas, anuncios ni seguimiento de uso. Nunca necesita el número de tu tarjeta. No lo escribas en ninguna parte de la app.

## Qué se queda en tu dispositivo

- Preferencias, monedas seleccionadas y el último importe escrito.
- Las tarjetas elegidas en Pagar (país, red, emisor y producto) y los costes que hayas escrito.
- Las últimas cotizaciones y el catálogo de tarifas de tarjetas, con sus copias anteriores.
- Un registro de la sesión actual y, después de un fallo, un resumen del error. Los registros solo se conservan entre sesiones si activas esa opción. En ese caso se borran a los 7 días, salvo que desactives el borrado.

Para eliminar estos datos, borra los datos de la app o su carpeta de datos.

## Qué envía la app

Cada servicio de la lista recibe tu dirección IP, como en cualquier conexión a internet. La mayoría de las solicitudes incluye el nombre y la versión de la app.

- **Fuentes de cotizaciones y gráficos** (Yahoo Finance, AwesomeAPI, Frankfurter, Banco Central do Brasil, Bank of Canada, ExchangeRate-API, CoinGecko, Binance, Kraken): al actualizar cotizaciones o gráficos. Reciben las monedas y las fechas o el periodo.
- **Wise:** solo cuando la seleccionas. Recibe las monedas y un importe: 1.000, o el importe escrito en el caso descrito más abajo.
- **GitHub:** cuando la app busca actualizaciones o un catálogo de tarifas nuevo. Recibe el nombre del archivo solicitado. El catálogo está dividido por moneda, así que GitHub puede saber la moneda, pero no el emisor ni la tarjeta. Con la descarga del catálogo en **Solo monedas en uso**, los archivos solicitados muestran qué monedas usas.
- **Formspree:** solo cuando pulsas Enviar en un formulario de comentarios o de error. Recibe tu mensaje, tu correo si lo indicas, la versión de la app y el sistema. Los informes de error incluyen también la fuente, las monedas y el registro reciente.

## El importe enviado a Wise

Las tarifas de Wise dependen del importe. El importe que escribes solo se envía en **Cambio**, con Wise seleccionada y **Con impuesto** activado. **Pagar**, los gráficos y la actualización del catálogo nunca lo envían.

En **Configuración → Comportamiento de la app → Tipos de cambio** puedes pedir que la app pregunte antes o no enviarlo nunca. En ese caso, la app consulta 1.000 en Wise y calcula las tarifas en proporción.

## Registros en los informes de error

El registro contiene fuentes, monedas y mensajes de error. La app oculta la ruta de tu carpeta de usuario y el importe enviado a Wise, pero no elimina nada más. Al abrir una issue de GitHub desde la app, también se ocultan los correos.

## Tus opciones

- Actualizar cotizaciones y tarifas solo al hacer clic, o preguntar siempre.
- Desactivar la búsqueda de actualizaciones de la app.
- Usar la app sin conexión, con datos guardados o valores escritos por ti.

Cada servicio tiene su propia política de privacidad. Si tienes dudas, abre una issue en el [repositorio de CoinCalc](https://github.com/TebaldiMaster/CoinCalc/issues). Las issues son públicas, así que no incluyas datos personales.
