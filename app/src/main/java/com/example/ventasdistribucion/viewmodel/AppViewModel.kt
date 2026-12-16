
package com.example.ventasdistribucion.viewmodel

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ventasdistribucion.data.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.get(application).dao()
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private val _user = MutableStateFlow<AppUser?>(null)
    val user = _user.asStateFlow()

    private val _authReady = MutableStateFlow(false)
    val authReady = _authReady.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _message = MutableStateFlow("")
    val message = _message.asStateFlow()

    private val _apiStatus = MutableStateFlow("API sin comprobar")
    val apiStatus = _apiStatus.asStateFlow()

    private val _externalInfo = MutableStateFlow("API externa aún no consultada")
    val externalInfo = _externalInfo.asStateFlow()

    val clients = dao.clients().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val products = dao.products().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val orders = dao.orders().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val sales = dao.sales().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val deliveries = dao.deliveries().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val users = dao.users().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val clientCount = dao.clientCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )

    val pendingOrders = dao.pendingOrders().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )

    val deliveredCount = dao.deliveredCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )

    val totalSales = dao.totalSales().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0
    )

    init {
        viewModelScope.launch {
            try {
                try {
                    seedDatabase(dao)
                } catch (_: Exception) {
                    // La app puede continuar aunque falle la carga inicial.
                }

                val firebaseUser: FirebaseUser? = auth.currentUser
                if (firebaseUser != null) {
                    try {
                        val loadedProfile: AppUser = profileFor(firebaseUser)
                        _user.value = loadedProfile
                    } catch (error: Exception) {
                        _message.value = error.localizedMessage
                            ?: "No se pudo cargar el perfil"
                    }
                }
            } finally {
                _authReady.value = true
            }
        }
    }

    fun login(email: String, password: String) = viewModelScope.launch {
        val cleanEmail = email.trim().lowercase()

        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _message.value = "Ingresa un correo electrónico válido"
            return@launch
        }

        if (password.isBlank()) {
            _message.value = "Ingresa tu contraseña"
            return@launch
        }

        runAuthOperation {
            val result = auth.signInWithEmailAndPassword(
                cleanEmail, password
            ).await()

            _user.value = profileFor(
                result.user ?: error("No se pudo recuperar la cuenta")
            )

            _message.value = ""
        }
    }

    fun register(
        email: String,
        password: String,
        confirmation: String
    ) = viewModelScope.launch {

        val cleanEmail = email.trim().lowercase()

        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _message.value = "Ingresa un correo electrónico válido"
            return@launch
        }

        if (password.length < 6) {
            _message.value = "La contraseña debe tener al menos 6 caracteres"
            return@launch
        }

        if (password != confirmation) {
            _message.value = "Las contraseñas no coinciden"
            return@launch
        }

        runAuthOperation {
            val result = auth.createUserWithEmailAndPassword(
                cleanEmail, password
            ).await()

            val firebaseUser = result.user
                ?: error("No se pudo crear la cuenta")

            _user.value = profileFor(firebaseUser)
            _message.value = "Cuenta creada correctamente"
        }
    }

    /** El ID token proviene de Credential Manager y se intercambia por una credencial Firebase. */
    fun loginWithGoogle(idToken: String) = viewModelScope.launch {
        if (idToken.isBlank()) {
            _message.value = "Google no entregó un token válido"
            return@launch
        }

        runAuthOperation {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()

            _user.value = profileFor(
                result.user
                    ?: error("No se pudo recuperar la cuenta de Google")
            )

            _message.value = ""
        }
    }

    private suspend fun runAuthOperation(block: suspend () -> Unit) {
        if (_isLoading.value) return

        _isLoading.value = true
        _message.value = ""

        try {
            block()
        } catch (error: Exception) {
            _message.value = when {
                error.message?.contains(
                    "email address is already in use", true
                ) == true -> "Este correo ya está registrado"

                error.message?.contains(
                    "no user record", true
                ) == true -> "No existe una cuenta con ese correo"

                error.message?.contains(
                    "password is invalid", true
                ) == true -> "La contraseña es incorrecta"

                error.message?.contains(
                    "badly formatted", true
                ) == true -> "El correo no tiene un formato válido"

                error.message?.contains(
                    "network", true
                ) == true -> "No hay conexión. Revisa internet e inténtalo nuevamente"

                else -> error.localizedMessage
                    ?: "No se pudo completar la autenticación"
            }
        } finally {
            _isLoading.value = false
        }
    }

    private suspend fun profileFor(firebaseUser: FirebaseUser): AppUser {
        val email = firebaseUser.email?.trim()?.lowercase()
            ?: throw IllegalStateException(
                "La cuenta no tiene un correo asociado"
            )

        val previous = dao.findUserByEmail(email)

        // Para la demostración académica, admin@demo.cl es la cuenta administradora.
        // En una aplicación productiva, los roles se deben asignar desde un backend confiable.
        val role = when (email) {
            ADMIN_EMAIL -> "Administrador"
            else -> previous?.role ?: "Vendedor"
        }

        val displayName = when {
            email == ADMIN_EMAIL -> "Administrador Demo"

            !firebaseUser.displayName.isNullOrBlank() ->
                firebaseUser.displayName!!.trim()

            !previous?.fullName.isNullOrBlank() ->
                previous!!.fullName

            else -> email.substringBefore("@")
                .replace('.', ' ')
                .replace('_', ' ')
        }

        val profile = AppUser(
            username = email,
            password = "",
            fullName = displayName,
            role = role,
            active = true
        )

        dao.insertUser(profile)
        return profile
    }

    fun sendPasswordReset(email: String) = viewModelScope.launch {
        val clean = email.trim().lowercase()

        if (!Patterns.EMAIL_ADDRESS.matcher(clean).matches()) {
            _message.value =
                "Ingresa un correo válido para recuperar la contraseña"
            return@launch
        }

        runAuthOperation {
            auth.sendPasswordResetEmail(clean).await()
            _message.value =
                "Enviamos un enlace de recuperación a $clean"
        }
    }

    fun updateProfile(fullName: String) = viewModelScope.launch {
        val clean = fullName.trim()

        if (clean.length < 3) {
            _message.value = "El nombre debe tener al menos 3 caracteres"
            return@launch
        }

        runAuthOperation {
            val current = auth.currentUser
                ?: error("No hay una sesión activa")

            val request =
                com.google.firebase.auth.UserProfileChangeRequest.Builder()
                    .setDisplayName(clean)
                    .build()

            current.updateProfile(request).await()

            val old = _user.value ?: error("No se encontró el perfil")
            val updated = old.copy(fullName = clean)

            dao.insertUser(updated)
            _user.value = updated

            _message.value = "Perfil actualizado correctamente"
        }
    }

    // Consulta la API pública countries.dev usando el código ISO de Chile.
    // Valida el nombre antes de informar que la conexión fue exitosa.
    fun loadExternalCountry() = viewModelScope.launch {
        _externalInfo.value = "Consultando API pública de países..."

        try {
            val country = CountriesApiFactory.service.getChile()

            if (!country.name.equals("Chile", ignoreCase = true)) {
                throw IllegalStateException(
                    "La API respondió con un país inesperado: ${country.name}"
                )
            }

            _externalInfo.value =
                "${country.name} · ${country.capital} · " +
                        "${country.region} · Población: ${country.population}"

        } catch (e: Exception) {
            _externalInfo.value =
                "API externa no disponible: ${e.localizedMessage ?: "sin conexión"}"
        }
    }

    fun logout() {
        auth.signOut()
        _user.value = null
        _message.value = "Sesión cerrada"
    }

    fun showMessage(message: String) {
        _message.value = message
    }

    fun clearMessage() {
        _message.value = ""
    }

    /** Asigna un perfil local a una cuenta que ya inició sesión al menos una vez en este dispositivo. */
    fun assignLocalRole(
        email: String,
        fullName: String,
        role: String
    ) = viewModelScope.launch {

        val cleanEmail = email.trim().lowercase()

        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()
            || fullName.isBlank()
        ) {
            _message.value =
                "Ingresa un correo válido y el nombre de la persona"
            return@launch
        }

        val existing = dao.findUserByEmail(cleanEmail)

        if (existing == null) {
            _message.value =
                "La persona debe registrarse e iniciar sesión primero en este dispositivo"
            return@launch
        }

        if (cleanEmail == ADMIN_EMAIL) {
            _message.value =
                "La cuenta administradora no puede cambiar de rol"
            return@launch
        }

        dao.insertUser(
            existing.copy(
                fullName = fullName.trim(),
                role = role
            )
        )

        _message.value = "Perfil actualizado para $cleanEmail"
    }

    fun saveClient(
        name: String,
        rut: String,
        phone: String,
        email: String,
        address: String
    ) = viewModelScope.launch {

        if (name.isBlank() || rut.isBlank()) {
            _message.value = "Nombre y RUT son obligatorios"
            return@launch
        }

        val client = Client(
            name = name.trim(),
            rut = rut.trim(),
            phone = phone.trim(),
            email = email.trim(),
            address = address.trim()
        )

        try {
            // Primero se registra en el backend y se conserva el ID remoto.
            ApiClientFactory.service.createClient(
                ApiClient(
                    name = client.name,
                    rut = client.rut,
                    phone = client.phone,
                    email = client.email,
                    address = client.address
                )
            )

            dao.insertClient(client)
            _message.value = "Cliente guardado localmente y enviado al backend"

        } catch (e: Exception) {
            // Si el backend no está disponible, se conserva el registro local.
            dao.insertClient(client)
            _message.value =
                "Cliente guardado localmente; backend no disponible (pendiente de sincronizar)"
        }
    }

    fun syncClientsFromBackend() = viewModelScope.launch {
        try {
            ApiClientFactory.service.getClients().forEach { remote ->
                dao.insertClient(
                    Client(
                        id = remote.id,
                        name = remote.name,
                        rut = remote.rut,
                        phone = remote.phone,
                        email = remote.email,
                        address = remote.address
                    )
                )
            }

            _message.value =
                "Clientes recibidos desde backend y guardados en Room"

        } catch (e: Exception) {
            _message.value =
                "No se pudo sincronizar clientes: ${e.localizedMessage ?: "servicio no disponible"}"
        }
    }

    fun updateClient(
        original: Client,
        name: String,
        rut: String,
        phone: String,
        email: String,
        address: String
    ) = viewModelScope.launch {

        if (name.isBlank() || rut.isBlank()) {
            _message.value = "Nombre y RUT son obligatorios"
            return@launch
        }

        try {
            // Se busca el ID real del backend por el RUT original.
            val remoteClient = ApiClientFactory.service.getClients()
                .firstOrNull { it.rut == original.rut }
                ?: error("No se encontró el cliente en el backend")

            ApiClientFactory.service.updateClient(
                remoteClient.id,
                ApiClient(
                    id = remoteClient.id,
                    name = name.trim(),
                    rut = rut.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    address = address.trim()
                )
            )

            // Solo se actualiza Room después de confirmar el PUT.
            dao.updateClient(
                original.copy(
                    name = name.trim(),
                    rut = rut.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    address = address.trim()
                )
            )

            _message.value = "Cliente actualizado en Room y backend"

        } catch (e: Exception) {
            _message.value =
                "No se pudo actualizar el cliente: ${e.localizedMessage ?: "error de conexión"}"
        }
    }

    fun deleteClient(client: Client) = viewModelScope.launch {
        try {
            // No se asume que el ID de Room sea igual al ID remoto.
            val remoteClient = ApiClientFactory.service.getClients()
                .firstOrNull { it.rut == client.rut }

            if (remoteClient != null) {
                ApiClientFactory.service.deleteClient(remoteClient.id)
            }

            dao.deleteClient(client)
            _message.value = "Cliente eliminado de Room y backend"

        } catch (e: Exception) {
            _message.value =
                "No se pudo eliminar del backend: ${e.localizedMessage ?: "error de conexión"}. El cliente se mantiene en Room."
        }
    }

    fun saveProduct(
        name: String,
        sku: String,
        price: String,
        stock: String
    ) = viewModelScope.launch {

        val p = price.toDoubleOrNull()
        val s = stock.toIntOrNull()

        if (name.isBlank() || sku.isBlank()
            || p == null || s == null || p < 0 || s < 0
        ) {
            _message.value = "Revisa nombre, SKU, precio y stock"
            return@launch
        }

        dao.insertProduct(
            Product(
                name = name,
                sku = sku,
                price = p,
                stock = s
            )
        )

        try {
            MicroserviceFactory.catalog.createProduct(
                ProductRequest(name, sku, p, s)
            )

            _message.value =
                "Producto guardado localmente y en microservicio de catálogo"

        } catch (_: Exception) {
            _message.value =
                "Producto guardado localmente; microservicio de catálogo no disponible"
        }
    }

    fun saveOrder(
        client: String,
        product: String,
        quantity: String,
        priority: String
    ) = viewModelScope.launch {

        val q = quantity.toIntOrNull()

        if (client.isBlank() || product.isBlank() || q == null || q <= 0) {
            _message.value = "Completa los datos del pedido"
            return@launch
        }

        dao.insertOrder(
            CustomerOrder(
                clientName = client,
                productName = product,
                quantity = q,
                orderDate = java.time.LocalDate.now().toString(),
                priority = priority,
                status = "Pendiente"
            )
        )

        try {
            MicroserviceFactory.orders.createOrder(
                OrderRequest(client, product, q, "Pendiente", priority)
            )

            _message.value =
                "Pedido guardado localmente y en microservicio de pedidos"

        } catch (_: Exception) {
            _message.value =
                "Pedido guardado localmente; microservicio de pedidos no disponible"
        }
    }

    fun updateOrder(
        order: CustomerOrder,
        status: String
    ) = viewModelScope.launch {

        dao.updateOrder(order.copy(status = status))

        runCatching {
            MicroserviceFactory.orders.updateOrder(
                order.id,
                OrderRequest(
                    order.clientName,
                    order.productName,
                    order.quantity,
                    status,
                    order.priority
                )
            )
        }

        _message.value =
            "Estado actualizado localmente; se intentó sincronizar con el backend"
    }

    fun saveSale(
        client: String,
        total: String
    ) = viewModelScope.launch {

        val amount = total.toDoubleOrNull()

        if (client.isBlank() || amount == null || amount <= 0) {
            _message.value = "Ingresa cliente y monto válido"
            return@launch
        }

        val seller = _user.value?.fullName ?: "Demo"

        dao.insertSale(
            Sale(
                clientName = client,
                total = amount,
                saleDate = java.time.LocalDate.now().toString(),
                seller = seller
            )
        )

        try {
            MicroserviceFactory.orders.createSale(
                SaleRequest(client, amount, seller)
            )

            _message.value =
                "Venta registrada localmente y en backend"

        } catch (_: Exception) {
            _message.value =
                "Venta registrada localmente; backend no disponible"
        }
    }

    fun updateDelivery(
        delivery: Delivery,
        status: String
    ) = viewModelScope.launch {
        dao.updateDelivery(delivery.copy(status = status))
        _message.value = "Estado de entrega actualizado"
    }


    fun checkApi() = viewModelScope.launch {
        val cm = getApplication<Application>()
            .getSystemService(ConnectivityManager::class.java)

        val network = cm.activeNetwork

        val online = network != null &&
                cm.getNetworkCapabilities(network)
                    ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        if (!online) {
            _apiStatus.value =
                "Sin conexión: la app continúa con datos locales"
            return@launch
        }

        try {
            val identity = MicroserviceFactory.identity.health()
            val catalog = MicroserviceFactory.catalog.health()
            val orders = MicroserviceFactory.orders.health()

            _apiStatus.value =
                "Identity: ${identity.message} · " +
                        "Catálogo: ${catalog.message} · " +
                        "Pedidos/Ventas: ${orders.message}"

        } catch (e: Exception) {
            _apiStatus.value =
                "Uno o más microservicios no responden. Revisa Docker y los puertos 8001–8003. Modo local disponible."
        }
    }


    companion object {
        const val ADMIN_EMAIL = "admin@demo.cl"
    }
}
