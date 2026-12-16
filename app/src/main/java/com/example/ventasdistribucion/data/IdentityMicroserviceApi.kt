package com.example.ventasdistribucion.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class IdentityUserDto(
    val email: String,
    val full_name: String,
    val role: String = "Vendedor",
    val active: Boolean = true
)

interface IdentityMicroserviceApi {

    @GET("health")
    suspend fun health(): ApiMessage

    @GET("users")
    suspend fun getUsers(): List<IdentityUserDto>

    @POST("users")
    suspend fun createUser(
        @Body user: IdentityUserDto
    ): IdentityUserDto

    @PUT("users/{email}")
    suspend fun updateUser(
        @Path("email") email: String,
        @Body user: IdentityUserDto
    ): IdentityUserDto

    @DELETE("users/{email}")
    suspend fun deleteUser(
        @Path("email") email: String
    ): ApiMessage
}