package com.example.cappucare.data.mock

import com.example.cappucare.data.model.Categoria
import com.example.cappucare.data.model.Movimiento
import com.example.cappucare.data.model.Producto
import com.example.cappucare.data.model.TipoMovimiento

object MockData {
    val sampleProducts = listOf(
        // Productos Oficiales de Tienda Cappucare (www.cappucare.com)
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
            categoria = Categoria.PROTECCION,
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
        ),

        // Insumos Clínicos de Respaldo
        Producto(
            id = "MED-101",
            nombre = "Mascarilla Quirúrgica N95",
            descripcion = "Mascarilla de alta filtración para uso clínico y protección personal.",
            categoria = Categoria.PROTECCION,
            cantidadDisponible = 45,
            unidadMedida = "Caja (50 un)",
            stockMinimo = 50,
            ubicacion = "Estante A-1 (Bodega Central)",
            estado = "Disponible"
        ),
        Producto(
            id = "MED-102",
            nombre = "Alcohol Gel 70% 500ml",
            descripcion = "Antiséptico de manos con dispensador para atención médica.",
            categoria = Categoria.DESCARTABLES,
            cantidadDisponible = 120,
            unidadMedida = "Frasco 500ml",
            stockMinimo = 30,
            ubicacion = "Estante B-2",
            estado = "Disponible"
        ),
        Producto(
            id = "MED-103",
            nombre = "Gasa Esterilizada 10x10cm",
            descripcion = "Gasa quirúrgica estéril para curaciones leves y profundas.",
            categoria = Categoria.CURACION,
            cantidadDisponible = 12,
            unidadMedida = "Caja (100 un)",
            stockMinimo = 25,
            ubicacion = "Estante C-1",
            estado = "Disponible"
        ),
        Producto(
            id = "MED-104",
            nombre = "Termómetro Infrarrojo Digital",
            descripcion = "Termómetro de frente sin contacto con pantalla LCD.",
            categoria = Categoria.EQUIPAMIENTO,
            cantidadDisponible = 8,
            unidadMedida = "Unidad",
            stockMinimo = 5,
            ubicacion = "Vitrina M-1",
            estado = "Disponible"
        ),
        Producto(
            id = "MED-105",
            nombre = "Jeringa Desechable 5ml con Aguja",
            descripcion = "Jeringas de tres partes estériles para administración de insumos.",
            categoria = Categoria.DESCARTABLES,
            cantidadDisponible = 300,
            unidadMedida = "Caja (100 un)",
            stockMinimo = 40,
            ubicacion = "Estante D-3",
            estado = "Disponible"
        ),
        Producto(
            id = "MED-106",
            nombre = "Suero Fisiológico 0.9% 500ml",
            descripcion = "Solución salina estéril para lavado de heridas y perfusión.",
            categoria = Categoria.MEDICAMENTOS,
            cantidadDisponible = 5,
            unidadMedida = "Unidad",
            stockMinimo = 20,
            ubicacion = "Bodega Fría E-2",
            estado = "Disponible"
        ),
        Producto(
            id = "MED-107",
            nombre = "Guantes de Nitrilo Talla M",
            descripcion = "Guantes de examen sin polvo, libres de látex para uso clínico.",
            categoria = Categoria.PROTECCION,
            cantidadDisponible = 180,
            unidadMedida = "Caja (100 un)",
            stockMinimo = 50,
            ubicacion = "Estante A-2 (Bodega Central)",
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
            usuarioResponsable = "Vendedor - Paz Morales"
        ),
        Movimiento(
            id = 2,
            productoId = "MED-102",
            productoNombre = "Alcohol Gel 70% 500ml",
            tipo = TipoMovimiento.INGRESO,
            cantidad = 50,
            motivo = "Recepción de Proveedor Laboratorio MedCare",
            fechaHora = System.currentTimeMillis() - 86400000L * 1,
            usuarioResponsable = "Encargado Bodega - Juan Pérez"
        ),
        Movimiento(
            id = 3,
            productoId = "CAP-204",
            productoNombre = "Bolsa de Frío Instantáneo",
            tipo = TipoMovimiento.SALIDA,
            cantidad = 10,
            motivo = "Venta Directa Cliente Particular",
            fechaHora = System.currentTimeMillis() - 3600000L * 3,
            usuarioResponsable = "Vendedor - Paz Morales"
        )
    )
}
