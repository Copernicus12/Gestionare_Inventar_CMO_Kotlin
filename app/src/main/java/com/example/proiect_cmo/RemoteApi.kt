package com.example.proiect_cmo

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

data class ApiProduct(
    val id: Int,
    val title: String,
    val price: Double
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val token: String?
)

interface StockApiService {
    @GET("products")
    suspend fun getProducts(): List<ApiProduct>
}

interface AuthApiService {
    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse
}

object ApiClient {
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(logging)
        .build()

    private val stockRetrofit = Retrofit.Builder()
        .baseUrl("https://fakestoreapi.com/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val authRetrofit = Retrofit.Builder()
        .baseUrl("https://reqres.in/api/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val stockService: StockApiService = stockRetrofit.create(StockApiService::class.java)
    val authService: AuthApiService = authRetrofit.create(AuthApiService::class.java)
}
