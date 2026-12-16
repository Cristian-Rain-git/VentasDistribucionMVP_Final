package com.example.ventasdistribucion.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM app_users WHERE username LIKE '%@%' ORDER BY fullName")
    fun users(): Flow<List<AppUser>>
    @Query("SELECT * FROM app_users WHERE username = :email LIMIT 1")
    suspend fun findUserByEmail(email: String): AppUser?
    @Query("SELECT COUNT(*) FROM clients")
    suspend fun countClients(): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertUser(user: AppUser)
    @Update suspend fun updateUser(user: AppUser)

    @Query("SELECT * FROM clients ORDER BY name")
    fun clients(): Flow<List<Client>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertClient(client: Client)
    @Update suspend fun updateClient(client: Client)
    @Delete suspend fun deleteClient(client: Client)

    @Query("SELECT * FROM products ORDER BY name")
    fun products(): Flow<List<Product>>
    @Insert suspend fun insertProduct(product: Product)
    @Update suspend fun updateProduct(product: Product)
    @Delete suspend fun deleteProduct(product: Product)

    @Query("SELECT * FROM orders ORDER BY id DESC")
    fun orders(): Flow<List<CustomerOrder>>
    @Insert suspend fun insertOrder(order: CustomerOrder)
    @Update suspend fun updateOrder(order: CustomerOrder)

    @Query("SELECT * FROM sales ORDER BY id DESC")
    fun sales(): Flow<List<Sale>>
    @Insert suspend fun insertSale(sale: Sale)

    @Query("SELECT * FROM deliveries ORDER BY id DESC")
    fun deliveries(): Flow<List<Delivery>>
    @Insert suspend fun insertDelivery(delivery: Delivery)
    @Update suspend fun updateDelivery(delivery: Delivery)

    @Query("SELECT COUNT(*) FROM clients") fun clientCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM orders WHERE status != 'Entregado'") fun pendingOrders(): Flow<Int>
    @Query("SELECT COUNT(*) FROM deliveries WHERE status = 'Entregado'") fun deliveredCount(): Flow<Int>
    @Query("SELECT COALESCE(SUM(total), 0) FROM sales") fun totalSales(): Flow<Double>
}
