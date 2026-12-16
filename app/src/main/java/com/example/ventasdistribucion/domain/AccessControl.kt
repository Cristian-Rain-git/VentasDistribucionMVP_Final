package com.example.ventasdistribucion.domain

object AccessControl {
    fun modulesFor(role: String): List<String> = RolePolicyFactory.from(role).allowedModules().toList()
    fun canManageUsers(role: String) = RolePolicyFactory.from(role).canManageUsers()
    fun canEditCatalog(role: String) = RolePolicyFactory.from(role).canEditCatalog()
    fun canRegisterSales(role: String) = RolePolicyFactory.from(role).canRegisterSales()
    fun canUpdateDeliveries(role: String) = RolePolicyFactory.from(role).canUpdateDeliveries()
}
