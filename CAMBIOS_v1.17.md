# MotoIntercom 1.17: Radio Online ahora es Radio Fm Plus

Al tocar **"📻 Radio Online"** en el menú, o **"📻 Escuchar radio"** dentro de la sala, ahora se abre la **radio nueva (Radio Fm Plus v28)**, con todo lo que tiene:
- **2.504 emisoras** (antes 1.948), con logos y escudos de cada departamento.
- Búsqueda, lista o cuadrícula, ecualizador, efectos y visualizaciones.
- Botones del casco/volante/audífonos (play, pausa, siguiente).
- Sigue sonando fuera de su pantalla, con su propia notificación.

Cómo quedó unido con MotoIntercom:
- El código de la radio está en su **propia carpeta** (`app/src/main/java/co/radio`), copiado tal cual de Radio Fm Plus (solo se le agregó una línea para que encuentre sus iconos). Así, cuando haya una versión nueva de Radio Fm Plus, se puede volver a copiar esa carpeta.
- Las **favoritas ★** que tenías en la radio anterior se pasan solas a la radio nueva la primera vez que la abres.
- El botón flotante **"📻 Radio OFF"** apaga la radio nueva.
- En la **sala por internet**: la radio sigue sonando y **baja el volumen** mientras suena un audio de la sala (la sala ya no le quita el sonido a la radio).
- La radio anterior se dejó en el código (no se borró nada), pero los botones ya abren la nueva.

Para tener en cuenta:
- El APK pesa unos **40 MB más** por los logos de las emisoras.
- La opción "Compartir esta radio con el pasajero" por Bluetooth era de la radio anterior; la radio nueva todavía no la tiene.

Archivos que cambiaron respecto a la 1.16:
- `app/src/main/java/co/radio/` (carpeta nueva: código de Radio Fm Plus)
- `app/src/main/java/com/motointercom/app/PuenteRadio.kt` (nuevo)
- `app/src/main/java/com/motointercom/app/MainActivity.kt`, `SalaInternetActivity.kt`, `SalaInternetService.kt`, `BotonRadioOff.kt`
- `app/src/main/assets/emisoras.json`, `assets/logos/` (nuevo), `assets/escudos/` (nuevo)
- `app/src/main/res/drawable/ic*.xml` (nuevos), `res/drawable-anydpi-v26/` (nuevo), `res/values/radio_fm_plus_estilos.xml` (nuevo)
- `app/src/main/AndroidManifest.xml`
- `app/build.gradle` (versión 1.16 → 1.17)
