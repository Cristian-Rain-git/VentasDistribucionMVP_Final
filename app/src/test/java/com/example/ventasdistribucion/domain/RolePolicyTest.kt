package com.example.ventasdistribucion.domain

import org.junit.Assert.*
import org.junit.Test

class RolePolicyTest {
    @Test fun administratorHasAllPrivileges() {
        val policy = RolePolicyFactory.from("Administrador")
        assertTrue(policy.canManageUsers()); assertTrue(policy.canEditCatalog())
        assertTrue(policy.canRegisterSales()); assertTrue(policy.canUpdateDeliveries())
        assertTrue(policy.allowedModules().contains("Indicadores"))
    }
    @Test fun sellerCannotManageUsersOrDeliveries() {
        val policy = RolePolicyFactory.from("Vendedor")
        assertFalse(policy.canManageUsers()); assertFalse(policy.canUpdateDeliveries())
        assertTrue(policy.canRegisterSales())
    }
    @Test fun distributorOnlyManagesDeliveries() {
        val policy = RolePolicyFactory.from("Distribuidor")
        assertEquals(setOf("Rutas y entregas"), policy.allowedModules())
        assertTrue(policy.canUpdateDeliveries()); assertFalse(policy.canRegisterSales())
    }
    @Test fun supervisorHasOperationalPermissions() {
        val policy = RolePolicyFactory.from("Supervisor")
        assertTrue(policy.canEditCatalog()); assertTrue(policy.canUpdateDeliveries())
        assertFalse(policy.canManageUsers())
    }
}
