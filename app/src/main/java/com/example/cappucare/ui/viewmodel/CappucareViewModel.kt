package com.example.cappucare.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cappucare.data.local.AppDatabase
import com.example.cappucare.data.local.SesionManager
import com.example.cappucare.data.model.*
import com.example.cappucare.data.remote.ClienteRetrofit
import com.example.cappucare.data.repository.CappucareRepository
import com.example.cappucare.data.repository.CredencialesRechazadasException
import com.example.cappucare.data.repository.SesionExpiradaException
import com.example.cappucare.ui.utils.FeatureFlags
import com.example.cappucare.ui.utils.InfoClimaDia
import com.example.cappucare.ui.utils.SincronizacionFondoWorker
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

private const val INTERVALO_SYNC_MS = 3_000L
private const val INTERVALO_SYNC_MAX_MS = 30_000L
private const val INTERVALO_CLIMA_MS = 15 * 60 * 1_000L

class CappucareViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CappucareRepository
    val sesionManager: SesionManager = SesionManager(application)

    val usuarioActual = MutableStateFlow<Usuario?>(sesionManager.obtenerUsuarioActual())
    val esAdmin: StateFlow<Boolean> = usuarioActual.map { it?.rol == RolUsuario.ADMIN }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = sesionManager.obtenerUsuarioActual()?.rol == RolUsuario.ADMIN
    )

    val enPrimerPlano = MutableStateFlow(true)
    val mensajeSesion = MutableStateFlow<String?>(null)
    val errorSincronizacion = MutableStateFlow<String?>(null)

    val todosLosProductos: StateFlow<List<Producto>>
    val productosStockBajo: StateFlow<List<Producto>>
    val todosLosMovimientos: StateFlow<List<Movimiento>>

    val consultaBusqueda = MutableStateFlow("")
    val categoriaSeleccionada = MutableStateFlow<Categoria?>(null)

    val productosFiltrados: StateFlow<List<Producto>>

    val cantidadPendientes = MutableStateFlow(0)
    val estadoSincronizacion = MutableStateFlow("Sincronizando...")

    private var primerFalloTimestamp: Long = 0L
    private var primeraSincronizacionCompletada: Boolean = false

    val infoClimaDia = MutableStateFlow<InfoClimaDia?>(null)

    init {
        val database = AppDatabase.getDatabase(application)
        repository = CappucareRepository(database)

        todosLosProductos = repository.todosLosProductos.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        productosStockBajo = repository.productosStockBajo.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        todosLosMovimientos = repository.todosLosMovimientos.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        productosFiltrados = combine(todosLosProductos, consultaBusqueda, categoriaSeleccionada) { list, query, category ->
            list.filter { product ->
                val matchesQuery = query.isEmpty() ||
                        product.nombre.contains(query, ignoreCase = true) ||
                        product.id.contains(query, ignoreCase = true) ||
                        product.ubicacion.contains(query, ignoreCase = true)
                val matchesCategory = category == null || product.categoria == category
                matchesQuery && matchesCategory
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        ClienteRetrofit.inicializar(application)
        actualizarCantidadPendientes()
        iniciarAutoRefrescoEnVivo()
    }

    private fun iniciarAutoRefrescoEnVivo() {
        viewModelScope.launch {
            usuarioActual.collectLatest { usuario ->
                if (usuario == null) {
                    estadoSincronizacion.value = "Sesión cerrada"
                    primerFalloTimestamp = 0L
                    primeraSincronizacionCompletada = false
                    return@collectLatest
                }

                if (!FeatureFlags.ENABLE_REALTIME_POLLING) return@collectLatest

                estadoSincronizacion.value = "Sincronizando..."
                primeraSincronizacionCompletada = false
                primerFalloTimestamp = 0L

                var espera = INTERVALO_SYNC_MS
                while (true) {
                    if (!enPrimerPlano.value) {
                        delay(INTERVALO_SYNC_MS)
                        continue
                    }

                    val esPrimerIntento = !primeraSincronizacionCompletada
                    val exito = try {
                        sincronizarConBackend(silencioso = !esPrimerIntento)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        errorSincronizacion.value = e.localizedMessage ?: "Error de sincronización"
                        val ahora = System.currentTimeMillis()
                        if (primerFalloTimestamp == 0L) {
                            primerFalloTimestamp = ahora
                        }
                        val tiempoFallandoMs = ahora - primerFalloTimestamp
                        if (tiempoFallandoMs >= 9_500L) {
                            estadoSincronizacion.value = "SIN CONEXIÓN, SALIDAS DE PRODUCTO NO DISPONIBLES"
                        } else if (tiempoFallandoMs >= 4_500L) {
                            estadoSincronizacion.value = "Sincronizando..."
                        }
                        false
                    }

                    espera = if (exito) INTERVALO_SYNC_MS else (espera * 2).coerceAtMost(INTERVALO_SYNC_MAX_MS)
                    delay(espera)
                }
            }
        }

        viewModelScope.launch {
            usuarioActual.collectLatest { usuario ->
                if (usuario == null) return@collectLatest
                while (true) {
                    if (enPrimerPlano.value) {
                        infoClimaDia.value = repository.obtenerClimaYFecha()
                    }
                    delay(INTERVALO_CLIMA_MS)
                }
            }
        }
    }

    fun iniciarSesion(
        username: String,
        pass: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val resultado = repository.loginRemote(username, pass)

            if (resultado.isSuccess) {
                val resp = resultado.getOrThrow()
                val rol = try {
                    RolUsuario.valueOf(resp.rol.uppercase())
                } catch (_: IllegalArgumentException) {
                    RolUsuario.TRABAJADOR
                }
                val usuario = Usuario(
                    username = resp.username,
                    nombreCompleto = resp.nombreCompleto ?: resp.username,
                    rol = rol,
                    token = resp.token
                )
                sesionManager.guardarSesion(usuario)
                usuarioActual.value = usuario
                mensajeSesion.value = null
                onSuccess()
                return@launch
            }

            when (resultado.exceptionOrNull()) {
                is CredencialesRechazadasException ->
                    onError("Credenciales incorrectas. Revisa tu usuario y contraseña.")

                is IOException -> {
                    val fallback = sesionManager.validarLoginOffline(username, pass)
                    if (fallback != null) {
                        sesionManager.guardarSesion(fallback)
                        usuarioActual.value = fallback
                        mensajeSesion.value = null
                        onSuccess()
                    } else {
                        onError("No hay conexión con el servidor. Verifica tu internet e inténtalo de nuevo.")
                    }
                }

                else -> onError("El servidor no pudo procesar el inicio de sesión. Inténtalo más tarde.")
            }
        }
    }

    fun cerrarSesion(onLogout: () -> Unit) {
        sesionManager.cerrarSesion()
        usuarioActual.value = null
        mensajeSesion.value = null
        onLogout()
    }

    fun cerrarSesionPorExpiracion() {
        sesionManager.cerrarSesion()
        usuarioActual.value = null
        mensajeSesion.value = "Tu sesión ha expirado. Por favor, vuelve a iniciar sesión."
    }

    fun cargarClimaActual() {
        viewModelScope.launch {
            infoClimaDia.value = repository.obtenerClimaYFecha()
        }
    }

    suspend fun obtenerProductoPorId(id: String): Producto? {
        return repository.obtenerProductoPorId(id)
    }

    fun obtenerMovimientosPorProducto(productoId: String): Flow<List<Movimiento>> {
        return repository.obtenerMovimientosPorProducto(productoId)
    }

    fun guardarProducto(
        id: String,
        nombre: String,
        descripcion: String,
        categoria: Categoria,
        cantidadDisponible: Int,
        unidadMedida: String,
        stockMinimo: Int,
        ubicacion: String,
        estado: String = "Disponible",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (!esAdmin.value) return@launch
            val producto = Producto(
                id = id.trim(),
                nombre = nombre.trim(),
                descripcion = descripcion.trim(),
                categoria = categoria,
                cantidadDisponible = cantidadDisponible,
                unidadMedida = unidadMedida.trim(),
                stockMinimo = stockMinimo,
                ubicacion = ubicacion.trim(),
                estado = estado
            )
            repository.insertarOActualizarProducto(producto)
            onSuccess()
        }
    }

    private val registrandoMovimiento = AtomicBoolean(false)

    fun registrarMovimiento(
        productoId: String,
        productoNombre: String,
        tipo: TipoMovimiento,
        cantidad: Int,
        motivo: String,
        clienteUuid: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val responsable = usuarioActual.value?.nombreCompleto ?: usuarioActual.value?.username
        if (responsable.isNullOrBlank()) {
            onError("No hay una sesión activa. Inicia sesión nuevamente.")
            return
        }

        if (!registrandoMovimiento.compareAndSet(false, true)) {
            onError("Ya hay un registro en curso. Espera un momento.")
            return
        }

        viewModelScope.launch {
            try {
                val movimiento = Movimiento(
                    productoId = productoId,
                    productoNombre = productoNombre,
                    tipo = tipo,
                    cantidad = cantidad,
                    motivo = motivo.trim(),
                    fechaHora = System.currentTimeMillis(),
                    usuarioResponsable = responsable.trim(),
                    clienteUuid = clienteUuid
                )

                val resultado = repository.registrarMovimiento(movimiento)
                actualizarCantidadPendientes()
                resultado.onSuccess {
                    if (FeatureFlags.ENABLE_BACKGROUND_SYNC) {
                        SincronizacionFondoWorker.programarSincronizacionInmediataFondo(getApplication())
                    }
                    onSuccess()
                }.onFailure { err ->
                    if (err is SesionExpiradaException) {
                        cerrarSesionPorExpiracion()
                        onError("Tu sesión expiró. Inicia sesión nuevamente.")
                    } else {
                        onError(err.message ?: "No fue posible realizar la operación.")
                    }
                }
            } finally {
                registrandoMovimiento.set(false)
            }
        }
    }

    fun actualizarCantidadPendientes() {
        viewModelScope.launch {
            cantidadPendientes.value = repository.obtenerCantidadPendientes()
        }
    }

    private suspend fun sincronizarConBackend(silencioso: Boolean = false): Boolean {
        if (!primeraSincronizacionCompletada || !silencioso) {
            if (estadoSincronizacion.value != "Sincronizando...") {
                estadoSincronizacion.value = "Sincronizando..."
            }
        }

        try {
            repository.sincronizarMovimientosPendientes()
        } catch (e: SesionExpiradaException) {
            cerrarSesionPorExpiracion()
            return false
        } catch (_: Exception) {
            // Ignorar excepción en intento de sincronización offline silencioso
        }

        val descarga = repository.descargarProductosDeApi()
        if (descarga.exceptionOrNull() is SesionExpiradaException) {
            cerrarSesionPorExpiracion()
            return false
        }
        val exito = descarga.isSuccess

        val ahora = System.currentTimeMillis()

        if (exito) {
            primerFalloTimestamp = 0L
            primeraSincronizacionCompletada = true
            estadoSincronizacion.value = "Sincronizado exitoso"
        } else {
            if (primerFalloTimestamp == 0L) {
                primerFalloTimestamp = ahora
            }
            val tiempoFallandoMs = ahora - primerFalloTimestamp

            when {
                tiempoFallandoMs >= 9_500L -> {
                    estadoSincronizacion.value = "SIN CONEXIÓN, SALIDAS DE PRODUCTO NO DISPONIBLES"
                }
                tiempoFallandoMs >= 4_500L -> {
                    estadoSincronizacion.value = "Sincronizando..."
                }
            }
        }

        repository.marcarStockBajoComoVisto(getApplication())
        cantidadPendientes.value = repository.obtenerCantidadPendientes()
        return exito
    }

    fun eliminarProducto(producto: Producto, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (!esAdmin.value) return@launch
            repository.eliminarProducto(producto)
            onSuccess()
        }
    }
}
