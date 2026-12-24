package com.motointercom.app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), IntercomService.Escucha {

    companion object {
        private const val URL_RELEASES = "https://github.com/pruebasjuanpablogerena/motointercom/releases/latest"
    }

    private lateinit var txtEstado: TextView
    private lateinit var btnConductor: Button
    private lateinit var btnPasajero: Button
    private lateinit var btnSilenciar: Button
    private lateinit var btnAltavoz: Button
    private lateinit var btnDesconectar: Button
    private lateinit var switchCompartirMusica: Switch
    private lateinit var seekVolumen: SeekBar
    private lateinit var switchWalkie: Switch
    private lateinit var btnHablar: Button
    private lateinit var switchAudifonosBluetooth: Switch

    private lateinit var bluetoothAdapter: BluetoothAdapter

    private var servicio: IntercomService? = null
    private var servicioConectado = false
    private var altavozActivo = false

    // Antes los botones de micrófono y altavoz quedaban "apagados" sin conexión y
    // al tocarlos no pasaba nada. Ahora siempre responden: si no sirven en ese
    // momento, explican por qué con un aviso que se lee y desaparece solo.
    private var llamadaActiva = false
    private var modoWalkieActivo = false
    private val manejador = Handler(Looper.getMainLooper())
    private var pendienteDetenerBluetooth: Runnable? = null
    private var compartiendoMusica = false

    private val mediaProjectionManager by lazy {
        getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }

    private val conexionServicio = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val b = binder as IntercomService.IntercomBinder
            servicio = b.obtenerServicio()
            servicioConectado = true
            servicio?.registrarEscucha(this@MainActivity)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            servicio = null
            servicioConectado = false
        }
    }

    // Se dispara después de que Android muestra el cuadro de permiso para
    // capturar el audio que suena en este celular (música, GPS, etc.)
    private val pedirCapturaDeAudio = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        if (resultado.resultCode == RESULT_OK && resultado.data != null) {
            val projection = mediaProjectionManager.getMediaProjection(resultado.resultCode, resultado.data!!)
            servicio?.activarCompartirMusica(projection)
            compartiendoMusica = true
        } else {
            Toast.makeText(this, "No se concedió el permiso para compartir el audio", Toast.LENGTH_SHORT).show()
            switchCompartirMusica.isChecked = false
        }
    }

    // Los permisos se piden cuando se van a usar (no todos al abrir la app) y
    // siempre explicando para qué. Ver PedidorDePermisos.
    private val permisos = PedidorDePermisos(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        BotonRadioOff.instalar(this) // "📻 Radio OFF" mientras suena la radio

        mostrarUltimoErrorSiExiste()

        txtEstado = findViewById(R.id.txtEstado)
        btnConductor = findViewById(R.id.btnConductor)
        btnPasajero = findViewById(R.id.btnPasajero)
        btnSilenciar = findViewById(R.id.btnSilenciar)
        btnAltavoz = findViewById(R.id.btnAltavoz)
        actualizarAparienciaBotones() // se pueden tocar aunque no haya conexión (explican para qué sirven)
        btnDesconectar = findViewById(R.id.btnDesconectar)
        switchCompartirMusica = findViewById(R.id.switchCompartirMusica)
        seekVolumen = findViewById(R.id.seekVolumen)
        switchWalkie = findViewById(R.id.switchWalkie)
        btnHablar = findViewById(R.id.btnHablar)
        switchAudifonosBluetooth = findViewById(R.id.switchAudifonosBluetooth)

        // La versión se lee de la app misma (antes estaba escrita a mano y
        // siempre decía "1.2" aunque se instalara una versión más nueva).
        try {
            val version = packageManager.getPackageInfo(packageName, 0).versionName
            findViewById<TextView>(R.id.txtVersionApp).text = "Versión $version"
        } catch (e: Exception) {}

        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter

        bindService(Intent(this, IntercomService::class.java), conexionServicio, Context.BIND_AUTO_CREATE)

        btnConductor.setOnClickListener { modoConductor() }
        btnPasajero.setOnClickListener { modoPasajero() }
        btnSilenciar.setOnClickListener {
            if (!llamadaActiva) {
                avisar("🎙️ \"Silenciar micrófono\" sirve cuando estás conectado por Bluetooth con el otro casco. " +
                    "Primero toca \"Soy el conductor\" o \"Soy el pasajero\".")
                return@setOnClickListener
            }
            if (modoWalkieActivo) {
                avisar("En modo walkie-talkie el micrófono se abre solo mientras mantienes presionado \"Hablar\".")
                return@setOnClickListener
            }
            val silenciado = servicio?.alternarSilencio() ?: false
            btnSilenciar.text = if (silenciado) "Activar micrófono" else "Silenciar micrófono"
            btnSilenciar.setBackgroundResource(if (silenciado) R.drawable.bg_boton_apagado else R.drawable.bg_boton_encendido)
        }
        btnAltavoz.setOnClickListener {
            if (!llamadaActiva) {
                avisar("🔊 \"Altavoz\" sirve cuando estás conectado por Bluetooth: hace que la voz del otro " +
                    "salga por el parlante del celular en vez del auricular. Primero conéctate.")
                return@setOnClickListener
            }
            altavozActivo = !altavozActivo
            servicio?.activarAltavoz(altavozActivo)
            btnAltavoz.text = if (altavozActivo) "Altavoz: encendido" else "Altavoz: apagado"
            btnAltavoz.setBackgroundResource(if (altavozActivo) R.drawable.bg_boton_encendido else R.drawable.bg_boton_apagado)
        }

        switchAudifonosBluetooth.setOnCheckedChangeListener { _, activar ->
            servicio?.establecerUsoDeAudifonosBluetooth(activar)
        }

        findViewById<Button>(R.id.btnRadioOnline).setOnClickListener {
            // Abre la radio nueva (Radio Fm Plus).
            PuenteRadio.abrir(this)
        }

        findViewById<Button>(R.id.btnSalaInternet).setOnClickListener {
            startActivity(Intent(this, SalaInternetActivity::class.java))
        }

        findViewById<Button>(R.id.btnBuscarActualizaciones).setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(URL_RELEASES))
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "No se pudo abrir el navegador", Toast.LENGTH_SHORT).show()
            }
        }

        // Modo walkie-talkie: mientras está activo, el micrófono queda en silencio todo
        // el tiempo, y solo se abre mientras se mantiene presionado btnHablar (como Zello
        // o un radioteléfono). También enciende el altavoz automáticamente, como en un
        // walkie-talkie real.
        switchWalkie.setOnCheckedChangeListener { _, activar ->
            if (activar) {
                servicio?.establecerSilencio(true)
                modoWalkieActivo = true
                actualizarAparienciaBotones()
                btnHablar.isEnabled = true
                if (!altavozActivo) {
                    altavozActivo = true
                    servicio?.activarAltavoz(true)
                    btnAltavoz.text = "Altavoz: encendido"
                    btnAltavoz.setBackgroundResource(R.drawable.bg_boton_encendido)
                }
            } else {
                servicio?.establecerSilencio(false)
                modoWalkieActivo = false
                actualizarAparienciaBotones()
                btnHablar.isEnabled = false
                btnHablar.text = "🎙️ Mantén presionado para hablar"
                btnHablar.setBackgroundResource(R.drawable.bg_boton)
            }
        }

        btnHablar.setOnTouchListener { boton, evento ->
            when (evento.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    // Evita que la pantalla interprete un pequeño temblor de
                    // la mano como "deslizar" y te suelte el botón sin querer.
                    boton.parent?.requestDisallowInterceptTouchEvent(true)
                    pendienteDetenerBluetooth?.let { manejador.removeCallbacks(it) }
                    pendienteDetenerBluetooth = null
                    servicio?.establecerSilencio(false)
                    btnHablar.text = "🎙️ Hablando..."
                    btnHablar.setBackgroundResource(R.drawable.bg_boton_hablando)
                    iniciarPulso(btnHablar)
                    true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    boton.parent?.requestDisallowInterceptTouchEvent(false)
                    // Espera 1 segundo antes de silenciar de verdad, por si el
                    // toque se soltó sin querer (vibración de la moto, etc.).
                    btnHablar.text = "🎙️ Mantén presionado para hablar"
                    btnHablar.setBackgroundResource(R.drawable.bg_boton)
                    detenerPulso(boton)
                    val corte = Runnable {
                        pendienteDetenerBluetooth = null
                        servicio?.establecerSilencio(true)
                    }
                    pendienteDetenerBluetooth = corte
                    manejador.postDelayed(corte, 1000)
                    boton.performClick()
                    true
                }
                else -> false
            }
        }
        btnDesconectar.setOnClickListener {
            servicio?.detener()
            detenerCompartirMusicaSiEstaActiva()
            switchCompartirMusica.isChecked = false
            switchWalkie.isChecked = false
            altavozActivo = false
            btnAltavoz.text = "Altavoz: apagado"
            actualizarBotones(conectando = false)
            txtEstado.text = "Desconectado"
        }

        switchCompartirMusica.setOnCheckedChangeListener { _, activar ->
            if (activar) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    Toast.makeText(this, "Esta función necesita Android 10 o superior", Toast.LENGTH_LONG).show()
                    switchCompartirMusica.isChecked = false
                    return@setOnCheckedChangeListener
                }
                mostrarExplicacionCompartirMusica()
            } else {
                detenerCompartirMusicaSiEstaActiva()
            }
        }

        // Traduce la barra (0 a 100) a una ganancia de volumen de 1.0x a 3.0x.
        seekVolumen.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val ganancia = 1.0f + (progress / 100f) * 2.0f
                servicio?.establecerGanancia(ganancia)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    /**
     * Android exige mostrar una pantalla que dice "compartir pantalla" o "compartir una app"
     * para poder tomar el sonido de otra app (Spotify, YouTube, Waze, etc.), aunque en
     * realidad MotoIntercom solo usa ese permiso para el audio, nunca la imagen. Esta
     * explicación aparece antes para que quede claro qué elegir en esa pantalla del sistema.
     */
    private fun mostrarExplicacionCompartirMusica() {
        AlertDialog.Builder(this)
            .setTitle("Compartir música o GPS")
            .setMessage(
                "A continuación Android va a preguntar si quieres \"compartir pantalla\" o " +
                    "\"compartir una app\".\n\n" +
                    "1. Elige \"Compartir una app\".\n" +
                    "2. Selecciona la app que está sonando (Spotify, YouTube, Waze, etc.).\n\n" +
                    "Tranquilo: MotoIntercom solo toma el SONIDO de esa app para enviarlo al " +
                    "otro casco. Nada de lo que se ve en la pantalla se comparte ni se graba."
            )
            .setPositiveButton("Entendido") { _, _ ->
                pedirCapturaDeAudio.launch(mediaProjectionManager.createScreenCaptureIntent())
            }
            .setNegativeButton("Cancelar") { _, _ ->
                switchCompartirMusica.isChecked = false
            }
            .setCancelable(false)
            .show()
    }

    private fun detenerCompartirMusicaSiEstaActiva() {
        if (compartiendoMusica) {
            servicio?.desactivarCompartirMusica()
            compartiendoMusica = false
        }
    }

    private fun mostrarUltimoErrorSiExiste() {
        val prefs = getSharedPreferences("moto_intercom_diagnostico", Context.MODE_PRIVATE)
        val error = prefs.getString("ultimo_error", null)
        if (error != null) {
            prefs.edit().remove("ultimo_error").apply()
            AlertDialog.Builder(this)
                .setTitle("La app se cerró la última vez")
                .setMessage("Este fue el motivo exacto:\n\n$error")
                .setPositiveButton("Copiar y cerrar") { _, _ ->
                    val portapapeles = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    portapapeles.setPrimaryClip(android.content.ClipData.newPlainText("Error MotoIntercom", error))
                    Toast.makeText(this, "Copiado. Puedes pegarlo en el chat.", Toast.LENGTH_SHORT).show()
                }
                .show()
        }
    }

    /**
     * Antes de conectar por Bluetooth pide, uno por uno y explicando para qué:
     * Bluetooth, micrófono, notificaciones (una sola vez) y batería sin
     * restricciones (una sola vez). Sin Bluetooth o sin micrófono no se conecta.
     */
    private fun prepararPermisosDeLlamada(alListo: () -> Unit) {
        permisos.pedir(
            PedidorDePermisos.BLUETOOTH, "Permiso de Bluetooth", "el Bluetooth",
            "MotoIntercom usa el Bluetooth para conectarse directamente con el celular " +
                "del otro casco (conductor ↔ pasajero).\n\nNo se usa para nada más."
        ) { okBluetooth ->
            if (!okBluetooth) {
                Toast.makeText(this, "Sin el permiso de Bluetooth no se puede conectar con el otro celular.", Toast.LENGTH_LONG).show()
                return@pedir
            }
            permisos.pedir(
                PedidorDePermisos.MICROFONO, "Permiso de micrófono", "el micrófono",
                "Para que el otro celular te escuche cuando hablas.\n\n" +
                    "El micrófono solo se usa mientras estás conectado. La app no graba ni guarda nada."
            ) { okMicrofono ->
                if (!okMicrofono) {
                    Toast.makeText(this, "Sin el permiso de micrófono el otro no te podría escuchar.", Toast.LENGTH_LONG).show()
                    return@pedir
                }
                permisos.pedirUnaVez(
                    "notificaciones_preguntadas", PedidorDePermisos.NOTIFICACIONES,
                    "Notificaciones", "las notificaciones",
                    "Mientras estés conectado, MotoIntercom muestra una notificación fija. Así Android " +
                        "sabe que la llamada sigue activa y no la cierra.\n\nNo se usan para publicidad."
                ) {
                    permisos.pedirBateriaUnaVez { alListo() }
                }
            }
        }
    }

    private fun modoConductor() {
        prepararPermisosDeLlamada { iniciarConductor() }
    }

    @SuppressLint("MissingPermission")
    private fun iniciarConductor() {
        try {
            if (!bluetoothAdapter.isEnabled) {
                Toast.makeText(this, "Activa el Bluetooth primero", Toast.LENGTH_SHORT).show()
                return
            }
            servicio?.iniciarComoServidor(bluetoothAdapter)
            actualizarBotones(conectando = true)
        } catch (e: SecurityException) {
            Toast.makeText(this, "Falta el permiso de Bluetooth para continuar.", Toast.LENGTH_LONG).show()
        }
    }

    private fun modoPasajero() {
        prepararPermisosDeLlamada { iniciarPasajero() }
    }

    @SuppressLint("MissingPermission")
    private fun iniciarPasajero() {
        try {
        if (!bluetoothAdapter.isEnabled) {
            Toast.makeText(this, "Activa el Bluetooth primero", Toast.LENGTH_SHORT).show()
            return
        }
        val emparejados: Set<BluetoothDevice> = bluetoothAdapter.bondedDevices
        if (emparejados.isEmpty()) {
            Toast.makeText(this, "No hay dispositivos emparejados. Empareja los celulares desde Ajustes primero.", Toast.LENGTH_LONG).show()
            return
        }
        val nombres = emparejados.map { it.name ?: it.address }.toTypedArray()
        val lista = emparejados.toList()

        AlertDialog.Builder(this)
            .setTitle("Elige el celular del conductor")
            .setItems(nombres) { _, indice ->
                servicio?.conectarComoCliente(lista[indice])
                actualizarBotones(conectando = true)
            }
            .show()
        } catch (e: SecurityException) {
            Toast.makeText(this, "Falta el permiso de Bluetooth para continuar.", Toast.LENGTH_LONG).show()
        }
    }

    /** Los botones siempre se pueden tocar; cuando no sirven se ven más tenues. */
    private fun actualizarAparienciaBotones() {
        btnSilenciar.isEnabled = true
        btnAltavoz.isEnabled = true
        btnSilenciar.alpha = if (llamadaActiva && !modoWalkieActivo) 1f else 0.55f
        btnAltavoz.alpha = if (llamadaActiva) 1f else 0.55f
    }

    /** Aviso que se alcanza a leer y desaparece solo. */
    private fun avisar(texto: String) {
        Toast.makeText(this, texto, Toast.LENGTH_LONG).show()
    }

    private fun actualizarBotones(conectando: Boolean) {
        btnConductor.isEnabled = !conectando
        btnPasajero.isEnabled = !conectando
        llamadaActiva = conectando
        modoWalkieActivo = switchWalkie.isChecked
        actualizarAparienciaBotones()
        btnDesconectar.isEnabled = conectando
        switchCompartirMusica.isEnabled = conectando
        seekVolumen.isEnabled = conectando
        switchWalkie.isEnabled = conectando
        if (conectando) {
            // Al conectar, arranca con el micrófono activo (verde) y el altavoz
            // apagado (rojo), que es el estado real con el que inicia la llamada.
            btnSilenciar.text = "Silenciar micrófono"
            btnSilenciar.setBackgroundResource(R.drawable.bg_boton_encendido)
            btnAltavoz.text = "Altavoz: apagado"
            btnAltavoz.setBackgroundResource(R.drawable.bg_boton_apagado)
        } else {
            btnHablar.isEnabled = false
            btnHablar.text = "🎙️ Mantén presionado para hablar"
            btnHablar.setBackgroundResource(R.drawable.bg_boton)
            detenerPulso(btnHablar)
        }
    }

    /** Efecto visual de "pulso" mientras se mantiene presionado un botón de hablar,
     *  para que se note claramente que se está transmitiendo. */
    private fun iniciarPulso(vista: android.view.View) {
        detenerPulso(vista)
        val escalaX = PropertyValuesHolder.ofFloat(android.view.View.SCALE_X, 1f, 1.08f)
        val escalaY = PropertyValuesHolder.ofFloat(android.view.View.SCALE_Y, 1f, 1.08f)
        val animador = ObjectAnimator.ofPropertyValuesHolder(vista, escalaX, escalaY)
        animador.duration = 380
        animador.repeatMode = ObjectAnimator.REVERSE
        animador.repeatCount = ObjectAnimator.INFINITE
        animador.start()
        vista.tag = animador
    }

    private fun detenerPulso(vista: android.view.View) {
        (vista.tag as? ObjectAnimator)?.cancel()
        vista.tag = null
        vista.scaleX = 1f
        vista.scaleY = 1f
    }

    override fun onEstadoCambiado(mensaje: String) {
        runOnUiThread { txtEstado.text = mensaje }
    }

    override fun onError(mensaje: String) {
        runOnUiThread {
            txtEstado.text = mensaje
            actualizarBotones(conectando = false)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (servicioConectado) {
            servicio?.registrarEscucha(null)
            unbindService(conexionServicio)
        }
    }
}
