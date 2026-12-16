package com.example.ventasdistribucion.domain

/** Modelo OO: una política común con implementaciones especializadas por rol. */
sealed class RolePolicy(val roleName: String) {
    abstract fun allowedModules(): Set<String>
    open fun canManageUsers() = false
    open fun canEditCatalog() = false
    open fun canRegisterSales() = false
    open fun canUpdateDeliveries() = false
}
class AdminPolicy : RolePolicy("Administrador") {
    override fun allowedModules() = setOf("Usuarios y roles", "Clientes", "Productos", "Ventas", "Pedidos", "Rutas y entregas", "Indicadores")
    override fun canManageUsers() = true
    override fun canEditCatalog() = true
    override fun canRegisterSales() = true
    override fun canUpdateDeliveries() = true
}
class SupervisorPolicy : RolePolicy("Supervisor") {
    override fun allowedModules() = setOf("Clientes", "Productos", "Ventas", "Pedidos", "Rutas y entregas", "Indicadores")
    override fun canEditCatalog() = true
    override fun canRegisterSales() = true
    override fun canUpdateDeliveries() = true
}
class SellerPolicy : RolePolicy("Vendedor") {
    override fun allowedModules() = setOf("Clientes", "Productos", "Ventas", "Pedidos")
    override fun canRegisterSales() = true
}
class DistributorPolicy : RolePolicy("Distribuidor") {
    override fun allowedModules() = setOf("Rutas y entregas")
    override fun canUpdateDeliveries() = true
}
object RolePolicyFactory {
    fun from(role: String): RolePolicy = when (role) {
        "Administrador" -> AdminPolicy()
        "Supervisor" -> SupervisorPolicy()
        "Vendedor" -> SellerPolicy()
        "Distribuidor" -> DistributorPolicy()
        else -> SellerPolicy()
    }
}
object InputValidators {
    fun validEmail(value: String) = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(value.trim())
    fun validPrice(value: String) = value.toDoubleOrNull()?.let { it >= 0.0 } ?: false
    fun validQuantity(value: String) = value.toIntOrNull()?.let { it > 0 } ?: false
    fun validRequired(vararg values: String) = values.all { it.isNotBlank() }
}
