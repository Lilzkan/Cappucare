package com.example.cappucare.ui.viewmodel

import com.example.cappucare.data.model.Categoria
import com.example.cappucare.ui.utils.ClimaHelper
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class CappucareViewModelTest {

    @Test
    @DisplayName("CASO POSITIVO: Formatos de fecha y clima helper producen traducciones correctas")
    fun `clima helper traduce codigos WMO correctamente`() {
        val (descSoleado, iconoSoleado) = ClimaHelper.traducirCodigoClimaWmo(0, 1)
        descSoleado shouldBe "Día Soleado"
        iconoSoleado shouldBe "☀️"

        val (nombreDia, numeroDia, mesAno) = ClimaHelper.obtenerFechaActualFormateada()
        nombreDia.shouldNotBeNull()
        numeroDia.shouldNotBeNull()
        mesAno.first.shouldNotBeNull()

        println("[TEST CON EXITO] El Helper de Clima tradujo el codigo WMO 0 a 'Día Soleado' ☀️ y formatea la fecha correctamente.")
    }

    @Test
    @DisplayName("CASO CONTROL DE BORDES: Código meteorológico WMO no mapeado usa fallback seguro")
    fun `clima helper maneja codigos WMO desconocidos con fallback`() {
        val (descDesconocido, iconoDesconocido) = ClimaHelper.traducirCodigoClimaWmo(9999, 1)
        descDesconocido shouldBe "Día Templado"
        iconoDesconocido shouldBe "🌡️"

        println("[CASO DE ERROR DETECTADO CORRECTAMENTE] Ante un codigo WMO inexistente (9999), el sistema aplico el fallback seguro.")
    }

    @Test
    @DisplayName("CASO POSITIVO: Categorías médicas mantienen nombres legibles")
    fun `categorias mantienen display names correctos`() {
        Categoria.PROTECCION.displayName shouldBe "Protección Personal"
        Categoria.DESCARTABLES.displayName shouldBe "Descartables"

        println("[TEST CON EXITO] Los nombres visibles de las categorias medicas corresponden a la interfaz en espanol.")
    }

    @Test
    @DisplayName("CASO NEGATIVO: Motivo de venta o salida en tipo INGRESO debe ser rechazado")
    fun `validar movimiento rechaza motivo de venta en ingreso`() {
        val resultadoValido = com.example.cappucare.ui.utils.ValidadoresHelper.validarMovimiento(
            cantidadText = "5",
            motivo = "Recepción Proveedor",
            usuarioResponsable = "Juan Pérez",
            stockDisponible = 10,
            esSalida = false
        )
        resultadoValido.esValido shouldBe true

        val resultadoInvalido = com.example.cappucare.ui.utils.ValidadoresHelper.validarMovimiento(
            cantidadText = "5",
            motivo = "Venta Particular",
            usuarioResponsable = "Juan Pérez",
            stockDisponible = 10,
            esSalida = false
        )
        resultadoInvalido.esValido shouldBe false
        resultadoInvalido.errores["motivo"].shouldNotBeNull()

        println("[TEST CON EXITO] El validador rechazo correctamente la combinacion contradictoria de INGRESO con motivo Venta Particular.")
    }
}
