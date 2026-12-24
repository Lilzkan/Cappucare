package com.example.cappucare.data.local

import androidx.room.*
import com.example.cappucare.data.model.Movimiento
import kotlinx.coroutines.flow.Flow

data class DeltaPendiente(
    val productoId: String,
    val delta: Int
)

@Dao
interface MovimientoDao {
    @Query("SELECT * FROM movimientos ORDER BY fechaHora DESC")
    fun obtenerTodosLosMovimientos(): Flow<List<Movimiento>>

    @Query("SELECT * FROM movimientos WHERE productoId = :productoId ORDER BY fechaHora DESC")
    fun obtenerMovimientosPorProducto(productoId: String): Flow<List<Movimiento>>

    @Query("SELECT COUNT(*) FROM movimientos")
    suspend fun contarMovimientos(): Int

    @Query("SELECT * FROM movimientos WHERE sincronizado = 0 AND rechazado = 0 ORDER BY id")
    suspend fun obtenerMovimientosNoSincronizados(): List<Movimiento>

    @Query("SELECT productoId, SUM(CASE WHEN tipo = 'INGRESO' THEN cantidad ELSE -cantidad END) AS delta FROM movimientos WHERE sincronizado = 0 AND rechazado = 0 GROUP BY productoId")
    suspend fun obtenerDeltasPendientes(): List<DeltaPendiente>

    @Query("UPDATE movimientos SET sincronizado = 1 WHERE id = :id")
    suspend fun marcarComoSincronizado(id: Long)

    @Query("UPDATE movimientos SET rechazado = 1 WHERE id = :id")
    suspend fun marcarComoRechazado(id: Long)

    @Query("SELECT rechazado FROM movimientos WHERE id = :id")
    suspend fun estaRechazado(id: Long): Boolean

    @Query("SELECT COUNT(*) FROM movimientos WHERE clienteUuid = :uuid AND rechazado = 0")
    suspend fun contarPorUuid(uuid: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMovimiento(movimiento: Movimiento): Long
}