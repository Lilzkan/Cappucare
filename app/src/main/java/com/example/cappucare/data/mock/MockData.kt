package com.example.cappucare.data.mock

import com.example.cappucare.data.model.Categoria
import com.example.cappucare.data.model.Movimiento
import com.example.cappucare.data.model.Producto
import com.example.cappucare.data.model.TipoMovimiento

/**
 * Datos de demostración para desarrollo/offline.
 *
 * Solo se siembran en builds debug y cuando la base local está vacía
 * (ver [com.example.cappucare.data.local.AppDatabase]). Los SKU coinciden con
 * los insumos base que siembra el backend (CAP-201..CAP-205) para que la app
 * no muestre productos inexistentes al sincronizar.
 */
object MockData {
    val sampleProducts = listOf(
        Producto(
            id = "CAP-201",
            nombre = "Cinturón Masajeador Menstrual Térmico",
            descripcion = "Dispositivo inalámbrico de termoterapia y masaje vibratorio para alivio del dolor.",
            categoria = Categoria.PROTECCION,
            cantidadDisponible = 25,
            unidadMedida = "Unidad (Blanco/Rosa)",
            stockMinimo = 10,
            ubicacion = "Vitrina Cappucare M-1",
            estado = "Disponible"
        ),
        Producto(
            id = "CAP-202",
            nombre = "Cinturón Masajeador Lumbar",
            descripcion = "Faja de compresión y masaje térmico lumbar para recuperación articular y dolor de espalda.",
            categoria = Categoria.PROTECCION,
            cantidadDisponible = 18,
            unidadMedida = "Unidad",
            stockMinimo = 8,
            ubicacion = "Vitrina Cappucare M-2",
            estado = "Disponible"
        ),
        Producto(
            id = "CAP-203",
            nombre = "Banda Smart Articular",
            descripcion = "Banda inteligente de soporte y termoterapia para articulaciones de rodilla y codo.",
            categoria = Categoria.EQUIPAMIENTO,
            cantidadDisponible = 15,
            unidadMedida = "Unidad",
            stockMinimo = 5,
            ubicacion = "Vitrina Cappucare M-3",
            estado = "Disponible"
        ),
        Producto(
            id = "CAP-204",
            nombre = "Bolsa de Frío Instantáneo",
            descripcion = "Bolsa térmica de activación por presión para primeros auxilios y desinflamación.",
            categoria = Categoria.DESCARTABLES,
            cantidadDisponible = 150,
            unidadMedida = "Unidad",
            stockMinimo = 30,
            ubicacion = "Estante A-1",
            estado = "Disponible"
        ),
        Producto(
            id = "CAP-205",
            nombre = "Adhesivos para Heridas (Sutura Cutánea)",
            descripcion = "Tiras adhesivas estériles para cierre de heridas leves sin sutura quirúrgica.",
            categoria = Categoria.CURACION,
            cantidadDisponible = 80,
            unidadMedida = "Caja (10 un)",
            stockMinimo = 25,
            ubicacion = "Estante C-1",
            estado = "Disponible"
        )
    )

    val sampleMovements = listOf(
        Movimiento(
            id = 1,
            productoId = "CAP-201",
            productoNombre = "Cinturón Masajeador Menstrual Térmico",
            tipo = TipoMovimiento.SALIDA,
            cantidad = 3,
            motivo = "Venta Online Tienda Cappucare.com",
            fechaHora = System.currentTimeMillis() - 86400000L * 2,
            usuarioResponsable = "Paz Morales"
        ),
        Movimiento(
            id = 2,
            productoId = "CAP-202",
            productoNombre = "Cinturón Masajeador Lumbar",
            tipo = TipoMovimiento.INGRESO,
            cantidad = 6,
            motivo = "Recepción de Proveedor",
            fechaHora = System.currentTimeMillis() - 86400000L * 1,
            usuarioResponsable = "Juan Pérez"
        ),
        Movimiento(
            id = 3,
            productoId = "CAP-204",
            productoNombre = "Bolsa de Frío Instantáneo",
            tipo = TipoMovimiento.SALIDA,
            cantidad = 10,
            motivo = "Venta Directa Cliente Particular",
            fechaHora = System.currentTimeMillis() - 3600000L * 3,
            usuarioResponsable = "Paz Morales"
        )
    )
}
