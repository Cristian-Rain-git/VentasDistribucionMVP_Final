package com.example.ventasdistribucion.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_users")
data class AppUser(
    @PrimaryKey val username: String,
    val password: String,
    val fullName: String,
    val role: String,
    val active: Boolean = true
)

@Entity(tableName = "clients")
data class Client(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rut: String,
    val phone: String,
    val email: String,
    val address: String
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sku: String,
    val price: Double,
    val stock: Int
)

@Entity(tableName = "orders")
data class CustomerOrder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientName: String,
    val productName: String,
    val quantity: Int,
    val orderDate: String,
    val priority: String,
    val status: String
)

@Entity(tableName = "sales")
data class Sale(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientName: String,
    val total: Double,
    val saleDate: String,
    val seller: String
)

@Entity(tableName = "deliveries")
data class Delivery(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val driver: String,
    val vehicle: String,
    val branch: String,
    val referenceLocation: String,
    val schedule: String,
    val status: String
)
