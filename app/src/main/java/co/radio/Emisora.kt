package co.radio
data class Emisora(val departamento: String, val nombre: String, val info: String, val streaming: String, val web: String, val pideToken: Boolean = false, val enlace: String = streaming, val repuesto: String = "")
