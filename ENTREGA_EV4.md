# Lista de verificación EV4 — DSY1105

| Requisito de pauta | Implementación en esta versión | Estado / evidencia pendiente |
|---|---|---|
| Tema contextualizado | Gestión de ventas y distribución | Incluido en README y pantallas |
| POO, clases, herencia y polimorfismo | `RolePolicy` abstracta sellada y cuatro políticas concretas | Código + `RolePolicyTest` |
| Modularidad / MVVM | paquetes data, domain, viewmodel; UI Compose | Implementado; se recomienda terminar de extraer repositorios |
| Persistencia local | Room/SQLite, DAO y datos semilla | Implementado |
| Cuatro roles | Administrador, Supervisor, Vendedor, Distribuidor | Implementado como roles de demostración; autorización productiva exige backend confiable |
| Login / registro | Firebase correo y Google | Requiere Firebase propio habilitado |
| Recuperación de contraseña | Firebase `sendPasswordResetEmail` | Requiere proveedor Email/Password |
| Edición de perfil | Actualiza displayName de Firebase y Room | Requiere Firebase configurado |
| Recursos nativos (2) | Ubicación y cámara del dispositivo | Probar permisos y hardware en dispositivo |
| API externa pública | REST Countries por Retrofit | Requiere internet |
| Backend propio y microservicios | Identity, Catalog, Orders/Sales; FastAPI + SQLite; Docker Compose | Ejecutar y demostrar en red local |
| CRUD desde UI y servicios | CRUD backend para usuarios/productos/pedidos; app crea/sincroniza clientes, productos, pedidos y ventas | Verificar IDs/sincronización y añadir autenticación/autorización servidor antes de producción |
| Formularios / validación | Validaciones en ViewModel y validadores de dominio | Revisar mensajes/íconos visuales campo a campo |
| Animaciones | `AnimatedContent` con fade entre secciones | Implementado |
| Pruebas unitarias | JUnit: políticas de roles y validadores | Suite inicial; **no se certifica aún el 80% global** |
| APK firmado | Configuración release condicional por `keystore.properties.example` | Generar JKS personal y compilar release firmado |
| GitHub / Trello | README y estructura preparada | Crear commits reales, tablero y evidencias personales; no se simulan |
| Entrega AVA | No automatizable desde el proyecto | Subir ZIP y completar formulario individual en AVA |

## Comandos de comprobación
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

Para la defensa: mostrar inicio de sesión, crear cliente/producto/pedido/venta, persistencia al reiniciar, permisos GPS/cámara, consulta REST Countries, Swagger de cada microservicio, pruebas JUnit y configuración de firma.
