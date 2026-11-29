package com.example.cappucare.data.remote

import android.content.Context
import com.example.cappucare.data.local.SesionManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ClienteRetrofit {
    private const val URL_BASE = "https://cappucare-backend-production.up.railway.app/api/"

    @Volatile
    private var sesionManager: SesionManager? = null

    fun inicializar(context: Context) {
        sesionManager = sesionManager ?: SesionManager(context.applicationContext)
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val requestBuilder = chain.request().newBuilder()
                val token = sesionManager?.obtenerTokenJwt()
                if (!token.isNullOrEmpty()) {
                    requestBuilder.addHeader("Authorization", "Bearer $token")
                }
                chain.proceed(requestBuilder.build())
            }
            .build()
    }

    val servicioApi: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
