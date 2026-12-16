package com.example.ventasdistribucion

import android.os.Bundle
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ventasdistribucion.data.*
import com.example.ventasdistribucion.viewmodel.AppViewModel
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF40558A))) {
            Surface(Modifier.fillMaxSize()) { VentasApp() }
        } }
    }
}

@Composable
private fun VentasApp(vm: AppViewModel = viewModel()) {
    val user by vm.user.collectAsState()
    val message by vm.message.collectAsState()
    val apiStatus by vm.apiStatus.collectAsState()
    val authReady by vm.authReady.collectAsState()

    when {
        !authReady -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            CircularProgressIndicator()
        }
        user == null -> LoginScreen(vm, message)
        else -> MainMenu(vm, user!!, apiStatus, message)
    }
}

@Composable
private fun LoginScreen(vm: AppViewModel, message: String) {
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isLoading by vm.isLoading.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "VENTAS Y DISTRIBUCIÓN",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            if (isRegister) "Crea tu cuenta para continuar" else "Gestión comercial y logística · MVP académico",
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Correo electrónico") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        if (isRegister) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = confirmation,
                onValueChange = { confirmation = it },
                label = { Text("Confirmar contraseña") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
        }

        if (message.isNotBlank()) {
            Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(14.dp))

        if (isRegister) {
            Button(
                onClick = { vm.register(email, password, confirmation) },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("CREAR CUENTA")
            }
        } else {
            // Este botón se mantiene habilitado incluso cuando los campos están vacíos.
            // La validación se realiza al pulsarlo y el mensaje se muestra en pantalla.
            Button(
                onClick = { vm.login(email, password) },
                enabled = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("INGRESAR")
            }
        }

        if (!isRegister) {
            TextButton(onClick = { vm.sendPasswordReset(email) }, modifier = Modifier.fillMaxWidth()) {
                Text("¿Olvidaste tu contraseña? Recuperar acceso")
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            enabled = !isLoading,
            onClick = {
                scope.launch {
                    try {
                        val googleIdOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(context.getString(R.string.default_web_client_id))
                            .setAutoSelectEnabled(false)
                            .build()
                        val request = GetCredentialRequest.Builder()
                            .addCredentialOption(googleIdOption)
                            .build()
                        val result = credentialManager.getCredential(context, request)
                        val credential = result.credential
                        if (credential is CustomCredential &&
                            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                        ) {
                            val googleToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                            vm.loginWithGoogle(googleToken)
                        } else {
                            vm.showMessage("No se recibió una credencial válida de Google")
                        }
                    } catch (_: GetCredentialCancellationException) {
                        vm.showMessage("Se canceló la selección de la cuenta de Google.")
                    } catch (_: NoCredentialException) {
                        vm.showMessage("No hay cuentas de Google disponibles en este dispositivo. Agrega una cuenta Google en los ajustes del emulador o teléfono.")
                    } catch (error: Exception) {
                        vm.showMessage("No se pudo iniciar con Google. Comprueba la conexión, el proveedor Google y la huella SHA-1 de esta versión de la app. ${error.localizedMessage ?: "Inténtalo nuevamente"}")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.AccountCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Continuar con Google")
        }

        TextButton(
            onClick = {
                isRegister = !isRegister
                vm.clearMessage()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isRegister) "Ya tengo una cuenta · Iniciar sesión" else "¿No tienes cuenta? · Registrarse")
        }
        Text(
            "El acceso se valida mediante Firebase Authentication.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun MainMenu(vm: AppViewModel, user: AppUser, apiStatus: String, message: String) {
    var selected by remember { mutableStateOf("Inicio") }
    BackHandler(enabled = selected != "Inicio") { selected = "Inicio" }
    Scaffold(
        topBar = {
            TopAppBarCompat(
                title = "Ventas y Distribución",
                subtitle = "${user.fullName} · ${user.role}",
                onLogout = { vm.logout() }
            )
        },
        bottomBar = {
            NavigationBar {
                // El mockup del profesor solicita exactamente cinco destinos inferiores.
                val destinations = listOf("Inicio", "Pedidos", "Catálogo", "Ruta GPS", "Perfil")
                val icons = listOf(
                    Icons.Filled.Dashboard, Icons.Filled.ShoppingBag, Icons.Filled.Store,
                    Icons.Filled.Route, Icons.Filled.Person
                )
                destinations.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = selected == destination,
                        onClick = { selected = destination },
                        icon = { Icon(icons[index], contentDescription = destination) },
                        label = { Text(destination, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
        ) {
            if (message.isNotBlank()) {
                Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 6.dp))
            }
            AnimatedContent(targetState = selected, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "section-transition") { screen ->
                when (screen) {
                    "Inicio" -> HomeScreen(vm, user, apiStatus) { selected = it }
                    "Pedidos" -> OrdersScreen(vm, user)
                    "Catálogo" -> ProductsScreen(vm, user)
                    "Ruta GPS" -> DeliveriesScreen(vm, user)
                    "Perfil" -> ProfileScreen(vm, user) { vm.logout() }
                    "Clientes" -> ClientsScreen(vm, user)
                    "Ventas" -> SalesScreen(vm, user)
                    "Usuarios y roles" -> UsersScreen(vm, user)
                    "Indicadores" -> IndicatorsScreen(vm)
                    else -> HomeScreen(vm, user, apiStatus) { selected = it }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(vm: AppViewModel, user: AppUser, onLogout: () -> Unit) {
    var fullName by remember(user.fullName) { mutableStateOf(user.fullName) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Mi perfil", style = MaterialTheme.typography.headlineSmall)
        Text("Información de cuenta y permisos asignados")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                Text(user.fullName, style = MaterialTheme.typography.titleLarge)
                Text("Rol: ${user.role}")
                Text("Correo: ${user.username}")
                Text("Acceso según permisos del perfil")
            }
        }
        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nombre completo") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.updateProfile(fullName) }, modifier = Modifier.fillMaxWidth()) { Text("Guardar cambios del perfil") }
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Cerrar sesión")
        }
    }
}

@Composable
private fun TopAppBarCompat(title: String, subtitle: String, onLogout: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical=10.dp)) {
        Row(horizontalArrangement=Arrangement.SpaceBetween, modifier=Modifier.fillMaxWidth()) {
            Text(title, style=MaterialTheme.typography.titleLarge)
            TextButton(onClick=onLogout) { Text("Cerrar sesión") }
        }
        Text(subtitle, style=MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun HomeScreen(vm: AppViewModel, user: AppUser, apiStatus: String, open:(String)->Unit) {
    val clients by vm.clientCount.collectAsState()
    val pending by vm.pendingOrders.collectAsState()
    val delivered by vm.deliveredCount.collectAsState()
    val sales by vm.totalSales.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item { Text("Panel comercial y operacional", style=MaterialTheme.typography.headlineSmall) }
        item { Text("Indicadores clave de ventas y cumplimiento de entregas") }
        item { MetricCard("Ventas totales", "$" + String.format(Locale("es","CL"), "%,.0f", sales)) }
        item { MetricCard("Pendientes", pending.toString()) }
        item { MetricCard("Entregas realizadas", delivered.toString()) }
        item { MetricCard("Clientes registrados", clients.toString()) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("Estado de operación", style=MaterialTheme.typography.titleMedium)
                    Text("Pedidos pendientes: $pending")
                    Text("Entregas realizadas: $delivered")
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("Acciones rápidas", style=MaterialTheme.typography.titleMedium)
                    Button(onClick={open("Pedidos")}, modifier=Modifier.fillMaxWidth()) { Text("Gestionar pedidos") }
                    if (user.role in listOf("Administrador", "Vendedor")) {
                        OutlinedButton(onClick={open("Clientes")}, modifier=Modifier.fillMaxWidth()) { Text("Gestionar clientes") }
                        OutlinedButton(onClick={open("Ventas")}, modifier=Modifier.fillMaxWidth()) { Text("Registrar / consultar ventas") }
                    }
                    if (user.role == "Administrador") {
                        OutlinedButton(onClick={open("Usuarios y roles")}, modifier=Modifier.fillMaxWidth()) { Text("Gestionar usuarios y roles") }
                    }
                    OutlinedButton(onClick={open("Indicadores")}, modifier=Modifier.fillMaxWidth()) { Text("Ver indicadores detallados") }
                }
            }
        }
        item {
            OutlinedButton(onClick={vm.checkApi()}, modifier=Modifier.fillMaxWidth()) {
                Text("Comprobar conexión API")
            }
        }
        item { Text(apiStatus, style=MaterialTheme.typography.bodySmall) }
        item {
            val externalInfo by vm.externalInfo.collectAsState()
            OutlinedButton(onClick = { vm.loadExternalCountry() }, modifier = Modifier.fillMaxWidth()) { Text("Consultar API pública REST Countries") }
            Text(externalInfo, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable private fun MetricCard(label:String, value:String) {
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(label, style=MaterialTheme.typography.bodyMedium); Text(value, style=MaterialTheme.typography.headlineMedium) } }
}


@Composable
private fun ClientsScreen(vm: AppViewModel, user: AppUser) {
    val clients by vm.clients.collectAsState()

    var name by remember { mutableStateOf("") }
    var rut by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    var editingClient by remember { mutableStateOf<Client?>(null) }

    val canEdit = user.role in listOf("Administrador", "Vendedor")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 8.dp)
    ) {
        Text(
            "Clientes ficticios",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedButton(
            onClick = { vm.syncClientsFromBackend() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sincronizar clientes desde backend")
        }

        if (canEdit) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = rut,
                onValueChange = { rut = it },
                label = { Text("RUT ficticio") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Teléfono de prueba") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Correo de prueba") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Dirección referencial") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val current = editingClient

                    if (current == null) {
                        vm.saveClient(name, rut, phone, email, address)
                    } else {
                        vm.updateClient(
                            current,
                            name,
                            rut,
                            phone,
                            email,
                            address
                        )
                    }

                    name = ""
                    rut = ""
                    phone = ""
                    email = ""
                    address = ""
                    editingClient = null
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (editingClient == null) {
                        "Guardar cliente"
                    } else {
                        "Actualizar cliente"
                    }
                )
            }

            if (editingClient != null) {
                TextButton(
                    onClick = {
                        editingClient = null
                        name = ""
                        rut = ""
                        phone = ""
                        email = ""
                        address = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancelar edición")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f)
        ) {
            items(clients) { c ->
                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            c.name,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("RUT: ${c.rut} · ${c.phone}")
                        Text(c.email)
                        Text(c.address)

                        if (canEdit) {
                            TextButton(
                                onClick = {
                                    editingClient = c
                                    name = c.name
                                    rut = c.rut
                                    phone = c.phone
                                    email = c.email
                                    address = c.address
                                }
                            ) {
                                Text("Editar")
                            }
                        }

                        if (user.role == "Administrador") {
                            TextButton(
                                onClick = { vm.deleteClient(c) }
                            ) {
                                Text("Eliminar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductsScreen(vm: AppViewModel, user: AppUser) {
    val products by vm.products.collectAsState()
    var name by remember { mutableStateOf("") }; var sku by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }; var stock by remember { mutableStateOf("") }
    Column {
        Text("Catálogo de productos",style=MaterialTheme.typography.titleLarge)
        if (user.role=="Administrador") {
            OutlinedTextField(name,{name=it},label={Text("Producto")},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(sku,{sku=it},label={Text("SKU")},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(price,{price=it},label={Text("Precio")},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(stock,{stock=it},label={Text("Stock")},modifier=Modifier.fillMaxWidth())
            Button(onClick={vm.saveProduct(name,sku,price,stock);name="";sku="";price="";stock=""},modifier=Modifier.fillMaxWidth()) { Text("Guardar producto") }
        }
        LazyColumn { items(products) { p -> Card(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
            Column(Modifier.padding(12.dp)) { Text(p.name,style=MaterialTheme.typography.titleMedium); Text("SKU ${p.sku} · Stock ${p.stock}"); Text("Precio: $${p.price}") }
        } } }
    }
}

@Composable
private fun OrdersScreen(vm: AppViewModel, user: AppUser) {
    val orders by vm.orders.collectAsState()
    var client by remember { mutableStateOf("") }; var product by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }; var priority by remember { mutableStateOf("Normal") }
    Column {
        Text("Pedidos",style=MaterialTheme.typography.titleLarge)
        if (user.role in listOf("Administrador","Vendedor")) {
            OutlinedTextField(client,{client=it},label={Text("Cliente")},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(product,{product=it},label={Text("Producto")},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(quantity,{quantity=it},label={Text("Cantidad")},modifier=Modifier.fillMaxWidth())
            Row { FilterChip(priority=="Normal",{priority="Normal"},label={Text("Normal")}); Spacer(Modifier.width(8.dp)); FilterChip(priority=="Alta",{priority="Alta"},label={Text("Alta")}) }
            Button(onClick={vm.saveOrder(client,product,quantity,priority)},modifier=Modifier.fillMaxWidth()) { Text("Registrar pedido") }
        }
        LazyColumn { items(orders) { o -> Card(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Pedido #${o.id} · ${o.status}",style=MaterialTheme.typography.titleMedium)
                Text("${o.clientName} · ${o.productName} x${o.quantity}")
                Text("Fecha ${o.orderDate} · Prioridad ${o.priority}")
                if (user.role in listOf("Administrador","Supervisor","Distribuidor")) {
                    Row {
                        TextButton(onClick={vm.updateOrder(o,"Preparando")}) { Text("Preparando") }
                        TextButton(onClick={vm.updateOrder(o,"En ruta")}) { Text("En ruta") }
                        TextButton(onClick={vm.updateOrder(o,"Entregado")}) { Text("Entregado") }
                    }
                }
            }
        } } }
    }
}

@Composable
private fun SalesScreen(vm: AppViewModel, user: AppUser) {
    val sales by vm.sales.collectAsState()
    var client by remember { mutableStateOf("") }; var total by remember { mutableStateOf("") }
    Column {
        Text("Ventas",style=MaterialTheme.typography.titleLarge)
        if (user.role in listOf("Administrador","Vendedor")) {
            OutlinedTextField(client,{client=it},label={Text("Cliente")},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(total,{total=it},label={Text("Monto total")},modifier=Modifier.fillMaxWidth())
            Button(onClick={vm.saveSale(client,total);client="";total=""},modifier=Modifier.fillMaxWidth()) { Text("Registrar venta") }
        }
        LazyColumn { items(sales) { s -> Card(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
            Column(Modifier.padding(12.dp)) { Text("${s.clientName} · $${s.total}",style=MaterialTheme.typography.titleMedium); Text("${s.saleDate} · ${s.seller}") }
        } } }
    }
}

@Composable
private fun DeliveriesScreen(vm: AppViewModel, user: AppUser) {
    val deliveries by vm.deliveries.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NativeResourcesPanel()
        Text("Rutas y entregas",style=MaterialTheme.typography.titleLarge)
        Text("Ubicaciones referenciales simuladas; no se recopila ubicación personal.")
        deliveries.forEach { d -> Card(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Pedido #${d.orderId} · ${d.status}",style=MaterialTheme.typography.titleMedium)
                Text("Repartidor: ${d.driver} · Vehículo: ${d.vehicle}")
                Text("Sucursal: ${d.branch} · ${d.referenceLocation}")
                Text("Horario: ${d.schedule}")
                if (user.role in listOf("Administrador","Supervisor","Distribuidor")) {
                    Row {
                        TextButton(onClick={vm.updateDelivery(d,"En ruta")}) { Text("En ruta") }
                        TextButton(onClick={vm.updateDelivery(d,"Entregado")}) { Text("Entregado") }
                        TextButton(onClick={vm.updateDelivery(d,"Pendiente")}) { Text("Pendiente") }
                    }
                }
            }
        } }
    }
}



@Composable
private fun NativeResourcesPanel() {
    val context = LocalContext.current
    var coordinates by remember { mutableStateOf("Ubicación no consultada") }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var cameraMessage by remember { mutableStateOf("Permiso de cámara pendiente.") }
    var mapsUrl by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { photo = it }

    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraMessage = "Permiso concedido."
            cameraLauncher.launch(null)
        } else {
            cameraMessage = "Permiso de cámara denegado. Actívalo en Ajustes."
        }
    }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allowed =
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (allowed) {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val location = runCatching {
                manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            }.getOrNull()

            if (location != null) {
                coordinates = "Latitud: ${location.latitude} · Longitud: ${location.longitude}"
                mapsUrl = "https://www.google.com/maps/search/?api=1&query=${location.latitude},${location.longitude}"
            } else {
                coordinates = "Permiso concedido; activa ubicación y vuelve a consultar."
                mapsUrl = null
            }
        } else {
            coordinates = "Permiso de ubicación denegado"
            mapsUrl = null
        }
    }

    Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Recursos nativos del dispositivo", style = MaterialTheme.typography.titleMedium)

            OutlinedButton(
                onClick = {
                    val fine = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

                    val coarse = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

                    if (fine || coarse) {
                        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                        val location = runCatching {
                            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                ?: manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                        }.getOrNull()

                        if (location != null) {
                            coordinates = "Latitud: ${location.latitude} · Longitud: ${location.longitude}"
                            mapsUrl = "https://www.google.com/maps/search/?api=1&query=${location.latitude},${location.longitude}"
                        } else {
                            coordinates = "Sin ubicación reciente disponible"
                            mapsUrl = null
                        }
                    } else {
                        locationPermission.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.LocationOn, null)
                Text("Obtener ubicación GPS")
            }

            Text(coordinates, style = MaterialTheme.typography.bodySmall)

            if (mapsUrl != null) {
                OutlinedButton(
                    onClick = {
                        val intent = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(mapsUrl)
                        )
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Map, null)
                    Text("Ver ubicación en Google Maps")
                }
            }

            OutlinedButton(
                onClick = {
                    val cameraGranted = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED

                    if (cameraGranted) {
                        cameraLauncher.launch(null)
                    } else {
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.CameraAlt, null)
                Text("Abrir cámara y capturar evidencia")
            }

            Text(cameraMessage, style = MaterialTheme.typography.bodySmall)

            photo?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Fotografía capturada",
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                )
            }

            Text(
                "La cámara y la ubicación se solicitan al usuario en tiempo de ejecución.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun UsersScreen(vm: AppViewModel, user: AppUser) {
    val users by vm.users.collectAsState()
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Vendedor") }
    Column {
        Text("Usuarios y roles",style=MaterialTheme.typography.titleLarge)
        Text("Las cuentas se crean desde Registrarse o Continuar con Google. Aquí puedes asignar un perfil local a quienes ya iniciaron sesión en este dispositivo.")
        if (user.role=="Administrador") {
            OutlinedTextField(email,{email=it},label={Text("Correo de la cuenta registrada")},modifier=Modifier.fillMaxWidth(),singleLine=true)
            OutlinedTextField(name,{name=it},label={Text("Nombre")},modifier=Modifier.fillMaxWidth(),singleLine=true)
            Row {
                listOf("Supervisor","Vendedor","Distribuidor").forEach { r -> FilterChip(role==r,{role=r},label={Text(r)}) }
            }
            Button(onClick={vm.assignLocalRole(email,name,role);email="";name=""},modifier=Modifier.fillMaxWidth()) { Text("Asignar perfil") }
        }
        LazyColumn { items(users) { u -> Card(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
            Column(Modifier.padding(12.dp)) { Text(u.fullName,style=MaterialTheme.typography.titleMedium); Text("${u.username} · ${u.role} · ${if(u.active) "Activo" else "Inactivo"}") }
        } } }
    }
}

@Composable
private fun IndicatorsScreen(vm: AppViewModel) {
    val clients by vm.clientCount.collectAsState()
    val pending by vm.pendingOrders.collectAsState()
    val delivered by vm.deliveredCount.collectAsState()
    val sales by vm.totalSales.collectAsState()
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { Text("Indicadores comerciales y logísticos",style=MaterialTheme.typography.titleLarge) }
        item { MetricCard("Clientes",clients.toString()) }
        item { MetricCard("Pedidos pendientes",pending.toString()) }
        item { MetricCard("Entregas realizadas",delivered.toString()) }
        item { MetricCard("Ventas acumuladas","$"+String.format(Locale("es","CL"),"%,.0f",sales)) }
        item { Text("Indicadores calculados sobre registros ficticios guardados localmente.") }
    }
}
