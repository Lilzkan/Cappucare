package com.example.cappucare.config
/** Estado mínimo que el Worker necesita consultar (no tiene acceso al ViewModel). */
object EstadoApp {
    @Volatile
    var enPrimerPlano: Boolean = false
}
