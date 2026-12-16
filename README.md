# VentasDistribucionMVP — DSY1105

Aplicación Android académica de ventas y distribución. Esta versión conserva el proyecto recibido y agrega módulos de dominio testeables, recuperación de contraseña, edición de perfil, acceso nativo a cámara/ubicación, consumo de API pública y tres servicios backend independientes.

## Stack
- Android: Kotlin 2.x, Jetpack Compose, MVVM, StateFlow, Room/SQLite.
- Autenticación: Firebase Authentication (correo/contraseña, Google y recuperación por correo).
- API móvil: Retrofit + Gson.
- API pública: REST Countries (`https://restcountries.com/v3.1/name/chile`).
- Backend: FastAPI + SQLite, servicios Identity (8001), Catalog (8002), Orders/Sales (8003).
- Pruebas: JUnit 4 para reglas de roles y validadores de dominio.

## Navegación
La barra inferior mantiene exactamente cinco destinos: Inicio, Pedidos, Catálogo, Ruta GPS y Perfil. Clientes, Ventas, Usuarios y roles e Indicadores se abren desde Inicio según permisos.

## Roles
- Administrador: gestión completa y administración de usuarios.
- Supervisor: operación, catálogo, pedidos, rutas e indicadores.
- Vendedor: clientes, ventas, catálogo y pedidos.
- Distribuidor: rutas y actualización de entregas.

**Importante para la defensa:** el rol del cliente móvil/Room es demostrativo. Para producción, la autorización debe verificarse en el servidor con token Firebase validado y claims/roles administrados por backend; no confiar en el rol enviado por el teléfono.

## Estructura
- `app/`: aplicación Android.
- `app/src/main/.../data`: entidades Room, DAO y Retrofit.
- `app/src/main/.../domain`: políticas de rol y validadores POO.
- `app/src/main/.../viewmodel`: estado y lógica de presentación.
- `app/src/test/...`: pruebas unitarias.
- `microservices/identity`: usuarios y roles (puerto 8001).
- `microservices/catalog`: productos (puerto 8002).
- `microservices/orders`: pedidos y ventas (puerto 8003).
- `mock-api/`: API SQLite de integración y prueba (puerto 8000).

## Ejecutar Android
1. Abrir la carpeta raíz `VentasDistribucionMVP` en Android Studio.
2. Usar JDK 17 y permitir la sincronización de Gradle.
3. Confirmar que `app/google-services.json` corresponde al proyecto Firebase propio y al package `com.example.ventasdistribucion`.
4. En Firebase Console habilitar Email/Password y Google Authentication; configurar SHA-1/SHA-256 del certificado usado.
5. Ejecutar en emulador o dispositivo. La opción Google requiere la configuración de cliente web de Firebase.

El login, registro y recuperación usan Firebase. No se almacenan contraseñas en Room. Para registrar cuentas de prueba, usar la pantalla Registrarse.

## Ejecutar backend de microservicios
Requiere Docker y Docker Compose:
```bash
cd microservices
docker compose up --build
```
- Identity Swagger: `http://localhost:8001/docs`
- Catalog Swagger: `http://localhost:8002/docs`
- Orders/Sales Swagger: `http://localhost:8003/docs`

Cada servicio crea su propia base SQLite persistente en su carpeta montada. Endpoints principales:
- Identity: `GET/POST /users`, `PUT/DELETE /users/{email}`, `GET /health`.
- Catalog: `GET/POST /products`, `PUT/DELETE /products/{id}`, `GET /health`.
- Orders/Sales: `GET/POST/PUT/DELETE /orders`, `GET/POST /sales`, `GET /health`.

También existe `mock-api/` para la integración Retrofit inicial de clientes, productos, pedidos y entregas. Para iniciarla:
```bash
cd mock-api
python -m venv .venv
# Windows: .venv\\Scripts\\activate
# macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```
En emulador Android, `10.0.2.2` apunta al host del computador. En teléfono físico, cambiar `API_BASE_URL` en `data/ApiService.kt` a la IP LAN del computador y permitir el tráfico HTTP solo en entorno de desarrollo. Para producción usar HTTPS.

## Recursos nativos
- Ubicación: solicita ACCESS_FINE_LOCATION/ACCESS_COARSE_LOCATION en tiempo de ejecución y muestra última ubicación conocida del GPS/red. La disponibilidad depende del permiso y de que el dispositivo tenga una ubicación reciente.
- Cámara: abre la cámara del sistema mediante `TakePicturePreview` y muestra la fotografía capturada en la pantalla Ruta GPS.

## API externa
La pantalla Inicio consulta REST Countries con Retrofit y muestra nombre, capital, región y población de Chile. Esta información externa se mantiene separada de Room y de los microservicios propios.

## Pruebas
Ejecutar:
```bash
./gradlew testDebugUnitTest
```
Las pruebas actuales cubren políticas de los cuatro roles y validadores de campos. **La cobertura global ≥80% aún debe medirse y ampliarse** con pruebas de ViewModel/Repository y casos de integración; no se declara alcanzada sin reporte de cobertura.

## APK firmado
El APK debug se puede generar para pruebas con:
```bash
./gradlew assembleDebug
```
Para distribución, generar un keystore propio (Android Studio > Build > Generate Signed Bundle / APK) y configurar la firma release. No se incluye una clave privada JKS en el repositorio ni en este ZIP por seguridad. No compartir el JKS ni sus contraseñas en GitHub.

## GitHub y Trello
El repositorio debe contener el código y un historial real de commits. No se inventan commits ni participación: importar esta carpeta a tu repositorio, realizar commits descriptivos reales y crear en Trello tarjetas por backend, autenticación, UI, recursos nativos, pruebas y firma. Completar nombres del equipo y evidencias antes de entregar en AVA.

## Limitaciones que requieren configuración/prueba del entorno
- Firebase: depende del proyecto Firebase del estudiante, de los proveedores habilitados y de las huellas SHA.
- APK release firmado: requiere un JKS creado por el estudiante.
- Backend: requiere Docker/Python en el computador y configurar la IP para el dispositivo real.
- Pruebas: existe una suite inicial, pero el umbral global del 80% no está certificado.
- La cámara y GPS deben probarse en dispositivo/emulador con hardware/permisos compatibles.
