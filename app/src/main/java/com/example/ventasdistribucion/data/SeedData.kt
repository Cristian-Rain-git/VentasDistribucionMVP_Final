package com.example.ventasdistribucion.data

/**
 * Carga datos comerciales ficticios una sola vez.
 * Las cuentas ya no se crean localmente: el acceso lo administra Firebase Authentication.
 */
suspend fun seedDatabase(dao: AppDao) {
    if (dao.countClients() == 0) {
        dao.insertClient(Client(name="Comercial Los Robles", rut="76.123.456-7", phone="+56 9 1111 2222", email="contacto@demo.cl", address="Av. Principal 100, Santiago"))
        dao.insertClient(Client(name="Almacén Central", rut="77.234.567-8", phone="+56 9 2222 3333", email="central@demo.cl", address="Calle Norte 250, Santiago"))
        dao.insertProduct(Product(name="Caja de alimentos", sku="PRD-001", price=15990.0, stock=35))
        dao.insertProduct(Product(name="Bebida 1.5L", sku="PRD-002", price=1990.0, stock=120))
        dao.insertOrder(CustomerOrder(clientName="Comercial Los Robles", productName="Caja de alimentos", quantity=4, orderDate="2026-11-18", priority="Alta", status="Preparando"))
        dao.insertOrder(CustomerOrder(clientName="Almacén Central", productName="Bebida 1.5L", quantity=12, orderDate="2026-11-18", priority="Normal", status="Pendiente"))
        dao.insertSale(Sale(clientName="Comercial Los Robles", total=63960.0, saleDate="2026-11-18", seller="Vendedor Demo"))
        dao.insertDelivery(Delivery(orderId=1, driver="Repartidor Demo", vehicle="Furgón DEMO-01", branch="Sucursal Centro", referenceLocation="Coordenada simulada -33.45, -70.66", schedule="18/11/2026 16:00", status="En ruta"))
    }
}
