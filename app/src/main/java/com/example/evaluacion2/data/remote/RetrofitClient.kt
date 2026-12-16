package com.example.evaluacion2.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    // 10.0.2.2 es la dirección IP que el emulador de Android usa para referirse al localhost de tu PC
    // Si pruebas la app en un teléfono físico por Wi-Fi, cambia esta dirección por la IP local de tu PC (ej. http://192.168.1.X:8080/)
    const val BASE_URL: String = "http://10.0.2.2:8080/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val oportunidadApiService: OportunidadApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OportunidadApiService::class.java)
    }

    // MICROSERVICIO PROPIO 2: usuarios, roles y autenticación (api-usuarios, puerto 8081)
    const val USUARIOS_URL: String = "http://10.0.2.2:8081/"

    val usuarioApiService: UsuarioApiService by lazy {
        Retrofit.Builder()
            .baseUrl(USUARIOS_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UsuarioApiService::class.java)
    }

    // API EXTERNA: feriados de Chile (servicio de terceros, por HTTPS)
    const val FERIADOS_URL: String = "https://api.boostr.cl/"

    val feriadoApiService: FeriadoApiService by lazy {
        Retrofit.Builder()
            .baseUrl(FERIADOS_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FeriadoApiService::class.java)
    }
}
