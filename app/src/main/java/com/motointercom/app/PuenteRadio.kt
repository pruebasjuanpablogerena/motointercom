package com.motointercom.app

import android.content.Context
import android.content.Intent

/**
 * Une MotoIntercom con la radio nueva (Radio Fm Plus, carpeta co/radio).
 *
 * - abrir(): abre la pantalla de la radio. Lo usan "Radio Online" del menú
 *   y "Escuchar radio" de la sala.
 * - La primera vez pasa a la radio nueva las favoritas que se habían marcado
 *   con la ★ en la radio anterior, para que no se pierdan.
 * - El resto de MotoIntercom (botón "Radio OFF", la sala) pregunta por la radio
 *   a través de aquí, para no confundirla con la radio anterior.
 */
object PuenteRadio {

    private const val PREFS_RADIO_ANTERIOR = "moto_intercom_radio"
    private const val PREFS_RADIO_NUEVA = "p" // las que usa Radio Fm Plus
    private const val YA_PASADAS = "favoritas_pasadas_a_radio_nueva"

    fun abrir(contexto: Context) {
        pasarFavoritasUnaVez(contexto)
        contexto.startActivity(Intent(contexto, co.radio.Main::class.java))
    }

    fun estaSonando(): Boolean = co.radio.ReproductorRadio.estaSonando()

    fun nombreSonando(): String? = co.radio.ReproductorRadio.emisoraActual?.nombre

    fun apagar() = co.radio.ReproductorRadio.detener()

    fun observar(alCambiar: () -> Unit) = co.radio.ReproductorRadio.observar(alCambiar)

    fun dejarDeObservar(alCambiar: () -> Unit) = co.radio.ReproductorRadio.dejarDeObservar(alCambiar)

    /** La radio anterior guardaba cada favorita como "nombre|link"; la nueva, solo el link. */
    private fun pasarFavoritasUnaVez(contexto: Context) {
        val anterior = contexto.getSharedPreferences(PREFS_RADIO_ANTERIOR, Context.MODE_PRIVATE)
        if (anterior.getBoolean(YA_PASADAS, false)) return
        val links = (anterior.getStringSet("favoritas", emptySet()) ?: emptySet()).mapNotNull { clave ->
            val i = clave.indexOf("|http")
            if (i >= 0) clave.substring(i + 1) else null
        }
        if (links.isNotEmpty()) {
            val nueva = contexto.getSharedPreferences(PREFS_RADIO_NUEVA, Context.MODE_PRIVATE)
            val actuales = nueva.getStringSet("fav", emptySet()) ?: emptySet()
            nueva.edit().putStringSet("fav", HashSet(actuales + links)).apply()
        }
        anterior.edit().putBoolean(YA_PASADAS, true).apply()
    }
}
