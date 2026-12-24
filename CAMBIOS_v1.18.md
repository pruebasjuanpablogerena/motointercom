# MotoIntercom 1.18: la radio en Android Auto

La radio aparece en **Android Auto** como una app de música, igual que Spotify.

En la pantalla del carro:
- **⭐ Mis favoritas**: las emisoras que marcaste con la estrella.
- **🗺️ Departamentos**: todas las emisoras por región, con el escudo de cada departamento.
- **Reproduciendo**: carátula (la de la canción si la emisora la informa, o si no el logo de la emisora), nombre de la emisora y canción.
- **Controles**: play, pausa, siguiente/anterior favorita (también desde los botones del volante).
- **Por voz**: "Ok Google, pon La Mega" busca y pone la emisora (primero entre tus favoritas).

Lo que no se puede (regla de Google): las visualizaciones y animaciones no se muestran en Android Auto; el carro usa su pantalla estándar para todas las apps de música. Siguen funcionando en el celular y en la tablet Android del carro.

## Cómo activarla en Android Auto (una sola vez por celular)
Android Auto solo muestra apps instaladas desde la Play Store. Para que muestre MotoIntercom:
1. En el celular abre **Ajustes de Android Auto**.
2. Baja hasta **Versión** y tócala **10 veces** (sale un aviso de modo desarrollador).
3. Menú **⋮** (arriba a la derecha) → **Configuración de desarrollador** → activa **Fuentes desconocidas**.
4. Conecta el carro. MotoIntercom aparece en las apps de música (en algunos carros hay que agregarla en "Personalizar menú").

Archivos que cambiaron respecto a la 1.17:
- `app/src/main/java/co/radio/RadioAndroidAuto.java` (nuevo; es de MotoIntercom, no de Radio Fm Plus: si se vuelve a copiar la carpeta co/radio, hay que conservarlo)
- `app/src/main/res/xml/automotive_app_desc.xml` (nuevo)
- `app/src/main/AndroidManifest.xml`
- `app/build.gradle` (versión 1.17 → 1.18)
