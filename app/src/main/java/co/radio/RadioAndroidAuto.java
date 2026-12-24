package co.radio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaDescription;
import android.media.MediaMetadata;
import android.media.browse.MediaBrowser;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.media.MediaBrowserService;
import android.widget.Toast;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Android Auto: hace que la radio aparezca en la pantalla del carro como una
 * app de música (igual que Spotify).
 *
 * En el carro se ve:
 *  - "⭐ Mis favoritas" y "🗺️ Departamentos" para escoger emisora.
 *  - Búsqueda por voz ("Ok Google, pon La Mega").
 *  - La pantalla de "Reproduciendo" con la carátula (logo de la emisora o de
 *    la canción), el nombre y la canción que suena, y los botones.
 *
 * Android Auto no deja que una app de música dibuje su propia pantalla (por
 * seguridad al manejar), así que las visualizaciones siguen siendo solo del
 * celular y de la tablet del carro.
 *
 * Este archivo es de MotoIntercom: es NUEVO y no cambia ningún archivo de
 * Radio Fm Plus. Usa la misma sesión de los botones del casco (Botones.java) y
 * le agrega lo que Android Auto necesita. Si se vuelve a copiar la carpeta
 * co/radio desde Radio Fm Plus, hay que conservar este archivo.
 */
public class RadioAndroidAuto extends MediaBrowserService {

    private static final String RAIZ = "raiz";
    private static final String FAVORITAS = "favoritas";
    private static final String DEPARTAMENTOS = "departamentos";
    private static final String PREFIJO_DEPARTAMENTO = "dep:";
    private static final String PREFIJO_EMISORA = "e:";

    // Pistas para que Android Auto muestre las categorías en cuadrícula y las emisoras en lista.
    private static final String ESTILO_SOPORTADO = "android.media.browse.CONTENT_STYLE_SUPPORTED";
    private static final String ESTILO_CARPETAS = "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT";
    private static final String ESTILO_EMISORAS = "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT";
    private static final int ESTILO_LISTA = 1;
    private static final int ESTILO_CUADRICULA = 2;

    private final Handler principal = new Handler(Looper.getMainLooper());

    // Se agrega después del de Botones: completa lo que Botones pone en la sesión.
    private final kotlin.jvm.functions.Function0<kotlin.Unit> alCambiarLaRadio =
            new kotlin.jvm.functions.Function0<kotlin.Unit>() {
                public kotlin.Unit invoke() {
                    completarSesion();
                    return kotlin.Unit.INSTANCE;
                }
            };

    private String logoPuestoDe = null;
    private Bitmap logoPuesto = null;

    @Override
    public void onCreate() {
        super.onCreate();
        Botones.iniciar(this); // crea la sesión de la radio si todavía no existe
        Botones.sesion.setCallback(new Controles());
        setSessionToken(Botones.sesion.getSessionToken());
        ReproductorRadio.INSTANCE.observar(alCambiarLaRadio);
        completarSesion();
    }

    @Override
    public void onDestroy() {
        ReproductorRadio.INSTANCE.dejarDeObservar(alCambiarLaRadio);
        super.onDestroy();
    }

    // ---------- Qué puede hacer Android Auto con la radio ----------

    /** Los mismos controles de Botones, más escoger emisora y buscar. */
    private class Controles extends MediaSession.Callback {
        @Override public boolean onMediaButtonEvent(android.content.Intent i) {
            Botones.tecla((android.view.KeyEvent) i.getParcelableExtra(android.content.Intent.EXTRA_KEY_EVENT));
            return true;
        }
        @Override public void onPlay() { Botones.sonar(); }
        @Override public void onPause() { ReproductorRadio.INSTANCE.pausar(); }
        @Override public void onStop() { ReproductorRadio.INSTANCE.detener(); }
        @Override public void onSkipToNext() { Botones.saltar(1); }
        @Override public void onSkipToPrevious() { Botones.saltar(-1); }

        @Override public void onPlayFromMediaId(String id, Bundle extras) {
            if (id == null || !id.startsWith(PREFIJO_EMISORA)) return;
            String enlace = id.substring(PREFIJO_EMISORA.length());
            for (String[] s : Botones.lista()) {
                if (s[3].equals(enlace)) { Botones.poner(s); return; }
            }
        }

        @Override public void onPlayFromSearch(String consulta, Bundle extras) {
            if (consulta == null || consulta.trim().isEmpty()) { Botones.sonar(); return; }
            List<String[]> halladas = buscar(consulta);
            if (halladas.isEmpty()) {
                Toast.makeText(RadioAndroidAuto.this, "No encontré la emisora \"" + consulta + "\"", Toast.LENGTH_SHORT).show();
                return;
            }
            Botones.poner(halladas.get(0));
        }
    }

    /**
     * Botones.java publica el estado sin "escoger emisora" ni "buscar", y sin
     * carátula cuando la canción no trae una. Aquí se completa, justo después.
     */
    private void completarSesion() {
        if (Botones.sesion == null) return;
        Emisora e = ReproductorRadio.INSTANCE.getEmisoraActual();
        boolean suena = e != null && !ReproductorRadio.INSTANCE.getPausada();
        Botones.sesion.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                        | PlaybackState.ACTION_STOP | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                        | PlaybackState.ACTION_PLAY_FROM_MEDIA_ID | PlaybackState.ACTION_PLAY_FROM_SEARCH)
                .setState(suena ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, 0, 1)
                .build());
        if (e == null) return;

        // Si la canción no trae carátula, se usa el logo de la emisora.
        Bitmap caratula = Cancion.caratula;
        if (caratula == null) {
            if (!e.getStreaming().equals(logoPuestoDe)) {
                logoPuestoDe = e.getStreaming();
                logoPuesto = imagen(Logos.incluido(this, e.getStreaming()), 320);
                if (logoPuesto == null) logoPuesto = imagen(Logos.escudo(this, e.getDepartamento()), 320);
            }
            caratula = logoPuesto;
        }
        String titulo = Cancion.hay() ? Cancion.titulo : e.getNombre();
        String subtitulo = Cancion.hay()
                ? (Cancion.artista.length() > 0 ? Cancion.artista + " · " : "") + e.getNombre()
                : e.getInfo();
        MediaMetadata.Builder datos = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, titulo)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitulo)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, titulo)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, subtitulo);
        if (caratula != null) {
            datos.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, caratula);
            datos.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, caratula);
        }
        Botones.sesion.setMetadata(datos.build());
    }

    // ---------- Las listas que se ven en el carro ----------

    @Override
    public BrowserRoot onGetRoot(String paquete, int uid, Bundle pistas) {
        Bundle estilo = new Bundle();
        estilo.putBoolean(ESTILO_SOPORTADO, true);
        estilo.putInt(ESTILO_CARPETAS, ESTILO_CUADRICULA);
        estilo.putInt(ESTILO_EMISORAS, ESTILO_LISTA);
        return new BrowserRoot(RAIZ, estilo);
    }

    @Override
    public void onLoadChildren(final String padre, final Result<List<MediaBrowser.MediaItem>> resultado) {
        resultado.detach(); // se arma en otro hilo: leer 2.500 emisoras y sus logos toma un momento
        new Thread() {
            public void run() {
                final List<MediaBrowser.MediaItem> lista = armar(padre);
                principal.post(new Runnable() { public void run() { resultado.sendResult(lista); } });
            }
        }.start();
    }

    private List<MediaBrowser.MediaItem> armar(String padre) {
        List<MediaBrowser.MediaItem> lista = new ArrayList<MediaBrowser.MediaItem>();
        try {
            if (RAIZ.equals(padre)) {
                lista.add(carpeta(FAVORITAS, "⭐ Mis favoritas", "Las que marcaste con la estrella", null));
                lista.add(carpeta(DEPARTAMENTOS, "🗺️ Departamentos", "Todas las emisoras por región", null));
            } else if (FAVORITAS.equals(padre)) {
                Set<String> fav = getSharedPreferences("p", 0).getStringSet("fav", new HashSet<String>());
                List<String[]> favoritas = new ArrayList<String[]>();
                for (String[] s : Botones.lista()) if (fav.contains(s[3])) favoritas.add(s);
                ordenarPorNombre(favoritas);
                for (String[] s : favoritas) lista.add(emisora(s));
            } else if (DEPARTAMENTOS.equals(padre)) {
                Set<String> deps = new LinkedHashSet<String>();
                List<String> ordenados = new ArrayList<String>();
                for (String[] s : Botones.lista()) if (deps.add(s[0])) ordenados.add(s[0]);
                Collections.sort(ordenados, new Comparator<String>() {
                    public int compare(String a, String b) { return Main.norm(a).compareTo(Main.norm(b)); }
                });
                for (String d : ordenados) {
                    lista.add(carpeta(PREFIJO_DEPARTAMENTO + d, d, null, imagen(Logos.escudo(this, d), 160)));
                }
            } else if (padre.startsWith(PREFIJO_DEPARTAMENTO)) {
                String dep = padre.substring(PREFIJO_DEPARTAMENTO.length());
                List<String[]> deEse = new ArrayList<String[]>();
                for (String[] s : Botones.lista()) if (s[0].equals(dep)) deEse.add(s);
                ordenarPorNombre(deEse);
                for (String[] s : deEse) lista.add(emisora(s));
            }
        } catch (Exception e) {
            // Si algo falla, el carro muestra la lista vacía en vez de cerrar la app.
        }
        return lista;
    }

    private MediaBrowser.MediaItem carpeta(String id, String titulo, String subtitulo, Bitmap icono) {
        MediaDescription.Builder d = new MediaDescription.Builder().setMediaId(id).setTitle(titulo);
        if (subtitulo != null) d.setSubtitle(subtitulo);
        if (icono != null) d.setIconBitmap(icono);
        return new MediaBrowser.MediaItem(d.build(), MediaBrowser.MediaItem.FLAG_BROWSABLE);
    }

    private MediaBrowser.MediaItem emisora(String[] s) {
        MediaDescription.Builder d = new MediaDescription.Builder()
                .setMediaId(PREFIJO_EMISORA + s[3])
                .setTitle(s[1])
                .setSubtitle(s[2]);
        Bitmap logo = imagen(Logos.incluido(this, s[3]), 128);
        if (logo != null) d.setIconBitmap(logo);
        return new MediaBrowser.MediaItem(d.build(), MediaBrowser.MediaItem.FLAG_PLAYABLE);
    }

    /** Emisoras cuyo nombre o ciudad contienen lo buscado; las favoritas primero. */
    private List<String[]> buscar(String consulta) {
        String q = Main.norm(consulta == null ? "" : consulta).trim();
        Set<String> fav = getSharedPreferences("p", 0).getStringSet("fav", new HashSet<String>());
        List<String[]> primero = new ArrayList<String[]>();
        List<String[]> despues = new ArrayList<String[]>();
        if (q.isEmpty()) return primero;
        for (String[] s : Botones.lista()) {
            if (Main.norm(s[1]).contains(q) || Main.norm(s[2]).contains(q)) {
                (fav.contains(s[3]) ? primero : despues).add(s);
            }
        }
        primero.addAll(despues);
        return primero;
    }

    private static void ordenarPorNombre(List<String[]> l) {
        Collections.sort(l, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) { return Main.norm(a[1]).compareTo(Main.norm(b[1])); }
        });
    }

    /** Abre un logo o escudo guardado dentro de la app ("asset:..."), ya achicado. */
    private Bitmap imagen(String ruta, int tamano) {
        if (ruta == null || !ruta.startsWith("asset:")) return null;
        Context c = this;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = c.getAssets().open(ruta.substring(6));
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            o.inSampleSize = Math.max(1, Math.max(o.outWidth, o.outHeight) / tamano);
            o.inJustDecodeBounds = false;
            in = c.getAssets().open(ruta.substring(6));
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            in.close();
            return b;
        } catch (Exception e) {
            return null;
        }
    }
}
