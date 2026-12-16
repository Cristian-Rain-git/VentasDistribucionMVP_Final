
package com.example.ventasdistribucion.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

// Backend principal
const val API_BASE_URL = "http://10.0.2.2:8001/"

data class ApiMessage(
    val message: String = "ok"
)

// API pública countries.dev
// Respuesta JSON directa de /alpha/CL
data class CountryDto(
    val name: String = "",
    val capital: String = "",
    val region: String = "",
    val population: Long = 0
)

// Clientes
data class ApiClient(
    val id: Long = 0,
    val name: String,
    val rut: String,
    val phone: String = "",
    val email: String = "",
    val address: String = ""
)

interface ApiService {

    @GET("health")
    suspend fun health(): ApiMessage

    @GET("clients")
    suspend fun getClients(): List<ApiClient>

    @POST("clients")
    suspend fun createClient(
        @Body client: ApiClient
    ): ApiClient

    @GET("orders")
    suspend fun getOrders(): List<Map<String, Any>>

    @GET("deliveries")
    suspend fun getDeliveries(): List<Map<String, Any>>

    @PUT("clients/{id}")
    suspend fun updateClient(
        @Path("id") id: Long,
        @Body client: ApiClient
    ): ApiClient

    @DELETE("clients/{id}")
    suspend fun deleteClient(
        @Path("id") id: Long
    ): ApiMessage
}

object ApiClientFactory {

    val service: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}

// API pública de países
interface CountriesApi {

    @Headers("Accept: application/json")
    @GET("alpha/CL")
    suspend fun getChile(): CountryDto
}

object CountriesApiFactory {

    val service: CountriesApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://countries.dev/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CountriesApi::class.java)
    }
}

// Productos, pedidos y ventas
data class ProductRequest(
    val name: String,
    val sku: String,
    val price: Double,
    val stock: Int
)

data class OrderRequest(
    val client: String,
    val product: String,
    val quantity: Int,
    val status: String = "Pendiente",
    val priority: String = "Normal"
)

data class SaleRequest(
    val client: String,
    val total: Double,
    val seller: String
)

// Microservicio de catálogo
interface CatalogMicroserviceApi {

    @GET("health")
    suspend fun health(): ApiMessage

    @GET("products")
    suspend fun products(): List<Map<String, Any>>

    @POST("products")
    suspend fun createProduct(
        @Body product: ProductRequest
    ): Map<String, Any>

    @PUT("products/{id}")
    suspend fun updateProduct(
        @Path("id") id: Long,
        @Body product: ProductRequest
    ): Map<String, Any>

    @DELETE("products/{id}")
    suspend fun deleteProduct(
        @Path("id") id: Long
    ): ApiMessage
}

// Microservicio de pedidos y ventas
interface OrdersMicroserviceApi {

    @GET("health")
    suspend fun health(): ApiMessage

    @GET("orders")
    suspend fun orders(): List<Map<String, Any>>

    @POST("orders")
    suspend fun createOrder(
        @Body order: OrderRequest
    ): Map<String, Any>

    @PUT("orders/{id}")
    suspend fun updateOrder(
        @Path("id") id: Long,
        @Body order: OrderRequest
    ): Map<String, Any>

    @DELETE("orders/{id}")
    suspend fun deleteOrder(
        @Path("id") id: Long
    ): ApiMessage

    @GET("sales")
    suspend fun sales(): List<Map<String, Any>>

    @POST("sales")
    suspend fun createSale(
        @Body sale: SaleRequest
    ): Map<String, Any>
}

// Configuración de microservicios

object MicroserviceFactory {

    private fun <T> create(
        url: String,
        type: Class<T>
    ): T {
        return Retrofit.Builder()
            .baseUrl(url)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(type)
    }

    val identity: IdentityMicroserviceApi by lazy {
        create(
            "http://10.0.2.2:8001/",
            IdentityMicroserviceApi::class.java
        )
    }

    val catalog: CatalogMicroserviceApi by lazy {
        create(
            "http://10.0.2.2:8002/",
            CatalogMicroserviceApi::class.java
        )
    }

    val orders: OrdersMicroserviceApi by lazy {
        create(
            "http://10.0.2.2:8003/",
            OrdersMicroserviceApi::class.java
        )
    }
}
