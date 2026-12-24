package com.example.cappucare.ui.utils

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldNotBeNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class ValidadoresHelperTest {

    @Test
    @DisplayName("VALIDACIÓN PRODUCTO: Producto válido pasa todas las reglas")
    fun `producto valido pasa validacion`() {
        val resultado = ValidadoresHelper.validarProducto(
            id = "MED-001",
            nombre = "Paracetamol 500mg",
            cantidadText = "100",
            stockMinimoText = "20",
            ubicacion = "Estante B-2"
        )
        resultado.esValido.shouldBeTrue()
        resultado.errores.isEmpty().shouldBeTrue()
    }

    @Test
    @DisplayName("VALIDACIÓN PRODUCTO: SKU vacío, largo excesivo o caracteres inválidos falla")
    fun `sku de producto con errores falla`() {
        // SKU vacío
        val res1 = ValidadoresHelper.validarProducto("", "Paracetamol", "10", "5", "Ubicación")
        res1.esValido.shouldBeFalse()
        res1.errores["id"].shouldNotBeNull()

        // SKU con caracteres inválidos
        val res2 = ValidadoresHelper.validarProducto("MED 001!", "Paracetamol", "10", "5", "Ubicación")
        res2.esValido.shouldBeFalse()
        res2.errores["id"].shouldNotBeNull()
    }

    @Test
    @DisplayName("VALIDACIÓN PRODUCTO: Cantidad o stock negativo falla")
    fun `cantidad o stock negativo falla`() {
        val res = ValidadoresHelper.validarProducto("MED-002", "Ibuprofeno", "-5", "-2", "Bodega")
        res.esValido.shouldBeFalse()
        res.errores["cantidad"].shouldNotBeNull()
        res.errores["stockMinimo"].shouldNotBeNull()
    }

    @Test
    @DisplayName("VALIDACIÓN MOVIMIENTO: Ingreso válido pasa validación")
    fun `movimiento ingreso valido pasa`() {
        val resultado = ValidadoresHelper.validarMovimiento(
            cantidadText = "50",
            motivo = "Recepción Proveedor",
            usuarioResponsable = "Ana Gómez",
            stockDisponible = 10,
            esSalida = false
        )
        resultado.esValido.shouldBeTrue()
    }

    @Test
    @DisplayName("VALIDACIÓN MOVIMIENTO: Salida que excede stock disponible falla")
    fun `salida que excede stock falla`() {
        val resultado = ValidadoresHelper.validarMovimiento(
            cantidadText = "15",
            motivo = "Venta Particular",
            usuarioResponsable = "Carlos Ruiz",
            stockDisponible = 10,
            esSalida = true
        )
        resultado.esValido.shouldBeFalse()
        resultado.errores["cantidad"].shouldNotBeNull()
    }

    @Test
    @DisplayName("VALIDACIÓN REGLA DE NEGOCIO: Motivo de venta en INGRESO es rechazado")
    fun `motivo de venta en ingreso es rechazado`() {
        val resultado = ValidadoresHelper.validarMovimiento(
            cantidadText = "10",
            motivo = "Venta a Clínica",
            usuarioResponsable = "Tester",
            stockDisponible = 50,
            esSalida = false
        )
        resultado.esValido.shouldBeFalse()
        resultado.errores["motivo"].shouldNotBeNull()
    }

    @Test
    @DisplayName("VALIDACIÓN REGLA DE NEGOCIO: Motivo de recepción en SALIDA es rechazado")
    fun `motivo de recepcion en salida es rechazado`() {
        val resultado = ValidadoresHelper.validarMovimiento(
            cantidadText = "5",
            motivo = "Recepción Proveedor",
            usuarioResponsable = "Tester",
            stockDisponible = 50,
            esSalida = true
        )
        resultado.esValido.shouldBeFalse()
        resultado.errores["motivo"].shouldNotBeNull()
    }

    @Test
    @DisplayName("VALIDACIÓN LOGIN: Campos vacíos de usuario o contraseña fallan")
    fun `login con campos vacios falla`() {
        val res = ValidadoresHelper.validarLogin("", "")
        res.esValido.shouldBeFalse()
        res.errores["user"].shouldNotBeNull()
        res.errores["pass"].shouldNotBeNull()
    }
}
