package co.radio

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * El sonido de la emisora para las visualizaciones, tomado del propio reproductor.
 * No usa el micrófono ni pide permisos: solo mira una copia de lo que la app está por reproducir.
 */
@UnstableApi
object Sonido : TeeAudioProcessor.AudioBufferSink {
    private const val N = 1024
    private const val CABEN = 1 shl 18 // unos 5 segundos
    private val cinta = ShortArray(CABEN)
    @Volatile private var escrito = 0L
    @Volatile private var ritmo = 44100
    @Volatile private var canales = 2
    @Volatile private var sirve = false
    // Lo que el celular guarda antes de sonar: sin restarlo, el dibujo iría adelantado a la música.
    @Volatile private var espera = 0
    /** Solo se copia el sonido mientras hay una visualización abierta. */
    @Volatile @JvmField var mirando = false

    private var lectura = -1.0
    private var reloj = 0L
    private var pico = .1f
    private val re = FloatArray(N)
    private val im = FloatArray(N)
    @JvmField val onda = ByteArray(N) { -128 }
    @JvmField val tonos = ByteArray(N)

    /** Piezas del reproductor con la copia del sonido conectada. */
    fun fabrica(contexto: Context): DefaultRenderersFactory = object : DefaultRenderersFactory(contexto) {
        override fun buildAudioSink(c: Context, decimales: Boolean, parametros: Boolean): AudioSink {
            val normal = DefaultAudioTrackBufferSizeProvider.Builder().build()
            return DefaultAudioSink.Builder(c)
                .setEnableFloatOutput(decimales)
                .setEnableAudioTrackPlaybackParams(parametros)
                .setAudioProcessors(arrayOf(TeeAudioProcessor(this@Sonido)))
                .setAudioTrackBufferSizeProvider { minimo, tipo, modo, cuadro, hz, bits, velocidad ->
                    val bytes = normal.getBufferSizeInBytes(minimo, tipo, modo, cuadro, hz, bits, velocidad)
                    espera = if (cuadro > 0) bytes / cuadro else 0
                    bytes
                }
                .build()
        }
    }

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        ritmo = sampleRateHz
        canales = max(1, channelCount)
        sirve = encoding == C.ENCODING_PCM_16BIT
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (!mirando || !sirve) return
        val b = buffer.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer()
        val ch = canales
        var w = escrito
        while (b.remaining() >= ch) {
            var suma = 0
            for (i in 0 until ch) suma += b.get()
            cinta[(w and (CABEN - 1).toLong()).toInt()] = (suma / ch).toShort()
            w++
        }
        escrito = w
    }

    /** Pantallas que lo están usando: la tarjeta que suena y la visualización pueden coincidir. */
    private var usos = 0

    @JvmStatic fun empezar() {
        if (usos++ > 0) return
        cinta.fill(0)
        lectura = -1.0
        mirando = true
    }

    @JvmStatic fun terminar() {
        if (usos > 0) usos--
        mirando = usos > 0
    }

    /** Deja en [onda] y [tonos] lo que está sonando en este momento. Se llama al dibujar. */
    @JvmStatic fun leer(suena: Boolean) = leer(suena, SystemClock.elapsedRealtime())

    @JvmStatic fun leer(suena: Boolean, ahora: Long) {
        val meta = escrito - espera - N.toDouble()
        // Avanza con el reloj y se corrige de a poco, porque el sonido llega a saltos.
        lectura = if (lectura < 0) meta else lectura + (ahora - reloj) / 1000.0 * ritmo
        reloj = ahora
        if (abs(lectura - meta) > ritmo * .3) lectura = meta else lectura += (meta - lectura) * .05
        val desde = lectura.toLong()
        val hay = suena && desde >= 0 && desde + N <= escrito
        var mayor = 0f
        for (i in 0 until N) {
            re[i] = if (hay) cinta[((desde + i) and (CABEN - 1).toLong()).toInt()] / 32768f else 0f
            mayor = max(mayor, abs(re[i]))
        }
        // Las emisoras suenan unas más duro que otras: se iguala la fuerza del dibujo.
        pico = max(mayor, pico * .985f)
        val fuerza = 1f / max(pico, .05f)
        for (i in 0 until N) {
            val v = re[i] * fuerza
            onda[i] = (128 + v * 120).toInt().toByte()
            re[i] = v * (.5f - .5f * cos(2 * PI * i / N).toFloat())
            im[i] = 0f
        }
        transformar()
        val escala = 4f * 110 / N
        tonos[0] = 0; tonos[1] = 0
        for (k in 1 until N / 2) {
            tonos[2 * k] = (re[k] * escala).toInt().coerceIn(-127, 127).toByte()
            tonos[2 * k + 1] = (im[k] * escala).toInt().coerceIn(-127, 127).toByte()
        }
    }

    /** Transformada rápida de Fourier: separa el sonido en graves, medios y agudos. */
    private fun transformar() {
        var j = 0
        for (i in 1 until N) {
            var bit = N shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) { val t = re[i]; re[i] = re[j]; re[j] = t }
        }
        var largo = 2
        while (largo <= N) {
            val medio = largo / 2
            for (k in 0 until medio) {
                val g = -2 * PI * k / largo
                val c = cos(g).toFloat()
                val s = sin(g).toFloat()
                var i = k
                while (i < N) {
                    val q = i + medio
                    val x = re[q] * c - im[q] * s
                    val y = re[q] * s + im[q] * c
                    re[q] = re[i] - x; im[q] = im[i] - y
                    re[i] += x; im[i] += y
                    i += largo
                }
            }
            largo *= 2
        }
    }
}
