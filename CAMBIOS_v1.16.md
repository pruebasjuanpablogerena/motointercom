# MotoIntercom 1.16: funciona en horizontal (tablet del carro)

Una sola APK para el celular y para la tablet/radio del carro.

- **Sin bloqueo en vertical:** la pantalla principal, la sala por internet y Radio Online se acomodan a la pantalla. En la tablet del carro se ven en horizontal; en el celular siguen en vertical (mientras no esté activada la rotación automática).
- **No se corta nada al girar:** la pantalla principal y la sala ya no se reinician al girar la pantalla (no se corta la llamada Bluetooth ni la grabación); solo se reacomoda el contenido. Ambas se pueden desplazar hacia abajo, así que en 1024 x 600 no se cortan botones.
- **Radio Online en horizontal tiene su propio diseño:** búsqueda, departamento y lista a la izquierda; lo que está sonando y sus botones a la derecha. El diseño vertical del celular no cambió. La radio sigue sonando al girar.

Lo que ya cumplía la app (no se cambió):
- Instala desde Android 8.0 (API 26).
- APK única y universal: no trae código nativo, sirve en procesadores de 32 bits (armeabi-v7a) y de 64 bits.
- No usa Play Integrity.

Archivos que cambiaron respecto a la 1.15:
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/layout-land/activity_radio.xml` (nuevo, en una carpeta nueva `layout-land`)
- `app/build.gradle` (versión 1.15 → 1.16)
