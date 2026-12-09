package com.example.cappucare.ui.utils

import android.content.Context
import androidx.work.*
import com.example.cappucare.data.local.AppDatabase
import com.example.cappucare.data.local.SesionManager
import com.example.cappucare.data.remote.ClienteRetrofit
import com.example.cappucare.data.repository.CappucareRepository
import com.example.cappucare.data.repository.CredencialesRechazadasException
import com.example.cappucare.data.repository.SesionExpiradaException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

class SincronizacionFondoWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        ClienteRetrofit.inicializar(applicationContext)

        // Sin sesión no hay nada que sincronizar (y evitamos reintentos infinitos con 401).
        if (SesionManager(applicationContext).obtenerTokenJwt().isNullOrEmpty()) {
            return Result.success()
        }

        return try {
            val db = AppDatabase.getDatabase(applicationContext)
            val repository = CappucareRepository(db)

            repository.sincronizarMovimientosPendientes()
            val descarga = repository.descargarProductosDeApi()

            if (descarga.isFailure) {
                val err = descarga.exceptionOrNull()
                if (err is CredencialesRechazadasException || err is SesionExpiradaException) {
                    Result.failure()
                } else {
                    Result.retry()
                }
            } else {
                repository.verificarYNotificarStockBajo(applicationContext)
                Result.success()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SesionExpiradaException) {
            Result.failure()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "cappucare_background_sync_work"
        private const val WORK_NAME_ONETIME = "cappucare_onetime_sync_work"

        fun programarSincronizacionFondo(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = PeriodicWorkRequestBuilder<SincronizacionFondoWorker>(
                repeatInterval = 15,
                repeatIntervalTimeUnit = TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
        }

        fun programarSincronizacionInmediataFondo(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val oneTimeRequest = OneTimeWorkRequestBuilder<SincronizacionFondoWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME_ONETIME,
                ExistingWorkPolicy.REPLACE,
                oneTimeRequest
            )
        }
    }
}
