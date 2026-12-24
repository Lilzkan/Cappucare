package com.example.cappucare.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.cappucare.data.local.AppDatabase
import com.example.cappucare.data.local.MovimientoDao
import com.example.cappucare.data.local.ProductoDao
import com.example.cappucare.data.model.Movimiento
import com.example.cappucare.data.model.Producto
import com.example.cappucare.data.model.TipoMovimiento
import com.example.cappucare.data.remote.ApiService
import com.example.cappucare.data.remote.ClienteClimaRetrofit
import com.example.cappucare.data.remote.ClienteRetrofit
import com.example.cappucare.data.remote.LoginRequest
import com.example.cappucare.data.remote.LoginResponse
import com.example.cappucare.ui.utils.ClimaHelper
import com.example.cappucare.ui.utils.FeatureFlags
import com.example.cappucare.ui.utils.InfoClimaDia
import com.example.cappucare.ui.utils.NotificacionHelper
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class CredencialesRechazadasException(val codigoHttp: Int) :
    Exception("Credenciales rechazadas por el servidor (HTTP $codigoHttp)")

class ErrorServidorException(val codigoHttp: Int) :
    Exception("El servidor respondió HTTP $codigoHttp")

class SesionExpiradaException : Exception("La sesión ha expirado")

class CappucareRepository(
    private val productoDao: ProductoDao,
    private val movimientoDao: MovimientoDao,
    private val db: AppDatabase? = null,
    private val api: ApiService = ClienteRetrofit.servicioApi
) {
    constructor(db: AppDatabase) : this(db.productoDao(), db.movimientoDao(), db)

    private companion object {
        val mutexRed = Mutex()
    }

    val todosLosProductos: Flow<List<Producto>> = productoDao.obtenerTodosLosProductos()
    val productosStockBajo: Flow<List<Producto>> = productoDao.obtenerProductosStockBajo()
    val todosLosMovimientos: Flow<List<Movimiento>> = movimientoDao.obtenerTodosLosMovimientos()

    suspend fun obtenerProductoPorId(id: String): Producto? = withContext(Dispatchers.IO) {
        productoDao.obtenerProductoPorId(id)
    }

    fun obtenerMovimientosPorProducto(productoId: String): Flow<List<Movimiento>> {
        return movimientoDao.obtenerMovimientosPorProducto(productoId)
    }

    suspend fun insertarOActualizarProducto(producto: Producto) = withContext(Dispatchers.IO) {
        productoDao.insertarProducto(producto)
    }

    suspend fun eliminarProducto(producto: Producto) = withContext(Dispatchers.IO) {
        productoDao.eliminarProducto(producto)
    }

    suspend fun registrarMovimiento(movimiento: Movimiento): Result<Unit> = withContext(Dispatchers.IO) {
        val producto = productoDao.obtenerProductoPorId(movimiento.productoId)
            ?: return@withContext Result.failure(Exception("El insumo no fue encontrado en el inventario."))

        val esSalida = movimiento.tipo == TipoMovimiento.SALIDA

        // Un UUID estable por movimiento permite que el backend descarte
        // reenvíos duplicados sin volver a tocar el stock.
        val movimientoConUuid = movimiento.copy(
            clienteUuid = movimiento.clienteUuid ?: UUID.randomUUID().toString()
        )

        // Ya quedó guardado (p. ej., se pulsó de nuevo tras rotar la pantalla).
        if (movimientoDao.contarPorUuid(movimientoConUuid.clienteUuid!!) > 0) {
            return@withContext Result.success(Unit)
        }

        if (esSalida) {
            mutexRed.withLock {
                if (producto.cantidadDisponible < movimiento.cantidad) {
                    return@withContext Result.failure(Exception("La cantidad solicitada excede el stock disponible (${producto.cantidadDisponible})."))
                }

                try {
                    val response = api.enviarMovimientoRemote(movimientoConUuid)
                    if (response.isSuccessful) {
                        // 200 = el servidor ya tenía este UUID: la descarga trae el stock real.
                        enTransaccion {
                            if (response.code() != 200) {
                                productoDao.ajustarStock(producto.id, -movimiento.cantidad)
                            }
                            movimientoDao.insertarMovimiento(movimientoConUuid.copy(sincronizado = true))
                        }
                        Result.success(Unit)
                    } else if (response.code() == 401 || response.code() == 403) {
                        Result.failure(SesionExpiradaException())
                    } else {
                        Result.failure(Exception("El servidor rechazó la venta: El stock fue actualizado o consumido por otro dispositivo."))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    Result.failure(Exception("No se pudo confirmar la venta. Revisa tu conexión y vuelve a pulsar Confirmar sin cambiar los datos ni salir de esta pantalla."))
                }
            }
        } else {
            // Primero se guarda como pendiente, junto con el stock: si la app se
            // cierra durante el envío, el ingreso no se pierde.
            val idLocal = enTransaccion {
                productoDao.ajustarStock(producto.id, movimiento.cantidad)
                movimientoDao.insertarMovimiento(movimientoConUuid.copy(sincronizado = false))
            }
            try {
                sincronizarMovimientosPendientes()
            } catch (_: SesionExpiradaException) {
                // Queda pendiente; el ciclo de sincronización cerrará la sesión.
            }
            if (movimientoDao.estaRechazado(idLocal)) {
                Result.failure(Exception("El servidor rechazó el ingreso. Revisa los datos."))
            } else {
                Result.success(Unit)
            }
        }
    }

    private suspend fun <T> enTransaccion(bloque: suspend () -> T): T =
        if (db != null) db.withTransaction { bloque() } else bloque()

    suspend fun sincronizarMovimientosPendientes(): Int = withContext(Dispatchers.IO) {
        mutexRed.withLock {
            val pendientes = movimientoDao.obtenerMovimientosNoSincronizados()
            var exitosos = 0
            for (mov in pendientes) {
                try {
                    val resp = api.enviarMovimientoRemote(mov)
                    when {
                        resp.isSuccessful -> {
                            movimientoDao.marcarComoSincronizado(mov.id)
                            exitosos++
                        }
                        // Token expirado o sin permisos: hay que volver a autenticarse.
                        resp.code() == 401 || resp.code() == 403 ->
                            throw SesionExpiradaException()
                        // 400 = validación o stock insuficiente: reintentar no sirve.
                        resp.code() == 400 -> enTransaccion {
                            movimientoDao.marcarComoRechazado(mov.id)
                            val delta = if (mov.tipo == TipoMovimiento.INGRESO) mov.cantidad else -mov.cantidad
                            productoDao.ajustarStock(mov.productoId, -delta)
                        }
                        // 404, 409 o 5xx: se conserva pendiente para reintentar.
                        // El reenvío es seguro porque el movimiento ya lleva su clienteUuid.
                        else -> Unit
                    }
                } catch (e: SesionExpiradaException) {
                    throw e
                } catch (e: CancellationException) {
                    throw e
                } catch (_: IOException) {
                    // Sin red: no tiene sentido intentar el resto en este ciclo.
                    break
                } catch (_: Exception) {
                    // Error no relacionado con la red: se reintenta en el próximo ciclo.
                }
            }
            exitosos
        }
    }

    suspend fun descargarProductosDeApi(): Result<Int> = withContext(Dispatchers.IO) {
        // Mismo candado que la sincronización, para que no se crucen.
        mutexRed.withLock {
            try {
                val remotos = api.obtenerProductosRemote()
                if (db != null) {
                    db.withTransaction {
                        productoDao.insertarProductos(remotos)
                        // Solo se reaplican deltas a productos que esta descarga sobrescribió.
                        // A los demás se les volvería a sumar en cada ciclo.
                        val idsRemotos = remotos.map { it.id }.toSet()
                        val deltas = movimientoDao.obtenerDeltasPendientes()
                            .filter { it.productoId in idsRemotos }
                        for (d in deltas) {
                            productoDao.ajustarStock(d.productoId, d.delta)
                        }
                    }
                } else {
                    productoDao.insertarProductos(remotos)
                }
                Result.success(remotos.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 401 || e.code() == 403) {
                    Result.failure(SesionExpiradaException())
                } else {
                    Result.failure(e)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun verificarYNotificarStockBajo(context: Context) = withContext(Dispatchers.IO) {
        val criticos = productoDao.obtenerProductosStockBajoDirecto()
        NotificacionHelper.enviarNotificacionResumenStockBajo(context, criticos)
    }

    suspend fun marcarStockBajoComoVisto(context: Context) = withContext(Dispatchers.IO) {
        NotificacionHelper.marcarComoVisto(context, productoDao.obtenerProductosStockBajoDirecto())
    }

    suspend fun obtenerCantidadPendientes(): Int = withContext(Dispatchers.IO) {
        movimientoDao.obtenerMovimientosNoSincronizados().size
    }

    suspend fun loginRemote(username: String, pass: String): Result<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val resp = api.loginRemote(LoginRequest(username, pass))
            val body = resp.body()
            when {
                resp.isSuccessful && body != null -> Result.success(body)
                resp.code() == 401 || resp.code() == 403 ->
                    Result.failure<LoginResponse>(CredencialesRechazadasException(resp.code()))
                else -> Result.failure<LoginResponse>(ErrorServidorException(resp.code()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerClimaYFecha(): InfoClimaDia = withContext(Dispatchers.IO) {
        val (nombreDia, numeroDia, mesAno) = ClimaHelper.obtenerFechaActualFormateada()
        val (nombreMes, ano) = mesAno
        val momento = ClimaHelper.obtenerMomentoDelDia()

        try {
            val resp = ClienteClimaRetrofit.servicioClimaApi.obtenerClima()
            val (descripcion, icono) = ClimaHelper.traducirCodigoClimaWmo(resp.climaActual.codigoClima, resp.climaActual.esDia)
            InfoClimaDia(
                nombreDia = nombreDia,
                numeroDia = numeroDia,
                nombreMes = nombreMes,
                ano = ano,
                temperatura = "${resp.climaActual.temperatura} °C",
                descripcionClima = descripcion,
                iconoClima = icono,
                momentoDia = momento
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            InfoClimaDia(
                nombreDia = nombreDia,
                numeroDia = numeroDia,
                nombreMes = nombreMes,
                ano = ano,
                temperatura = "-- °C",
                descripcionClima = "Sin conexión",
                iconoClima = "🌤️",
                momentoDia = momento
            )
        }
    }
}