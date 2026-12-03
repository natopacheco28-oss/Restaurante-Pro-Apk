package com.restaurantpro.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import com.restaurantpro.core.Decimal
import com.restaurantpro.data.*
import com.restaurantpro.domain.*
import com.restaurantpro.network.DeviceConfig
import java.util.UUID

data class Destination(val route: String, val title: String, val icon: ImageVector)
val destinations = listOf(
    Destination("inicio","Inicio",Icons.Outlined.Dashboard), Destination("pos","Punto de venta",Icons.Outlined.PointOfSale),
    Destination("pedidos","Cocina y pedidos",Icons.Outlined.Restaurant), Destination("mesas","Mesas",Icons.Outlined.TableRestaurant),
    Destination("productos","Productos",Icons.Outlined.Fastfood), Destination("categorias","Categorías",Icons.Outlined.Category),
    Destination("inventario","Almacén",Icons.Outlined.Inventory2), Destination("clientes","Clientes",Icons.Outlined.People),
    Destination("proveedores","Proveedores",Icons.Outlined.LocalShipping), Destination("compras","Compras",Icons.Outlined.ShoppingBag),
    Destination("gastos","Gastos",Icons.Outlined.AccountBalanceWallet), Destination("personal","Personal",Icons.Outlined.Badge),
    Destination("reportes","Reportes",Icons.Outlined.BarChart), Destination("caja","Caja e historial",Icons.Outlined.ReceiptLong),
    Destination("red","Red local",Icons.Outlined.Wifi), Destination("impresora","Impresora",Icons.Outlined.Print),
    Destination("respaldos","Respaldos",Icons.Outlined.Backup), Destination("ajustes","Configuración",Icons.Outlined.Settings),
    Destination("auditoria","Historial de acciones",Icons.Outlined.History))

@Composable fun RestaurantRoot(vm: PosViewModel) {
    val data by vm.snapshot.collectAsStateWithLifecycle()
    val device by vm.device.collectAsStateWithLifecycle()
    val actor by vm.actor.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val deviceLoaded by vm.deviceLoaded.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val ticket by vm.ticket.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var form by remember { mutableStateOf<ActionForm?>(null) }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    val requestPermissions = {
        val requested = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 33) requested += Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= 31) requested += Manifest.permission.BLUETOOTH_CONNECT
        if (requested.isNotEmpty()) permissions.launch(requested.toTypedArray())
    }
    ProTheme(device.dark) {
        LaunchedEffect(notice) { if (notice.isNotBlank()) { snackbar.showSnackbar(notice); vm.notice.value = "" } }
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { outer ->
            Box(Modifier.fillMaxSize().padding(outer)) {
                when {
                    !loaded || !deviceLoaded -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    device.mode != "principal" && actor == null -> RemoteLogin(vm, device)
                    device.mode == "principal" && data.settings == null -> SetupWizard(vm)
                    actor == null -> LocalLogin(vm, data.settings?.name ?: "Restaurant Pro")
                    else -> {
                        val nav = rememberNavController()
                        val entry by nav.currentBackStackEntryAsState()
                        val current = entry?.destination?.route ?: "inicio"
                        val admin = actor?.role == "admin"
                        val available = if (admin) destinations else destinations.filter { it.route in if (device.mode == "cocina") setOf("pedidos","mesas") else setOf("pos","pedidos","mesas") }
                        LaunchedEffect(actor?.role, device.mode) { nav.navigate(if (admin) "inicio" else if (device.mode == "cocina") "pedidos" else "pos") { popUpTo(nav.graph.startDestinationId) { inclusive = false }; launchSingleTop = true } }
                        fun navigate(route: String) { nav.navigate(route) { launchSingleTop = true; popUpTo(nav.graph.startDestinationId) { saveState = true }; restoreState = true } }
                        BoxWithConstraints(Modifier.fillMaxSize()) {
                            val wide = maxWidth >= 1000.dp
                            Row(Modifier.fillMaxSize()) {
                                if (wide) Column(Modifier.width(220.dp).fillMaxHeight().background(Navy).padding(14.dp).verticalScroll(rememberScrollState())) {
                                    Text("RESTAURANT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                    Text("PRO  /  TABLET POS", color = Color(0xFFAEC8EF), fontSize = 11.sp, modifier = Modifier.padding(bottom = 24.dp))
                                    available.forEach { d ->
                                        Surface(onClick = { navigate(d.route) }, color = if (current == d.route) Corporate else Color.Transparent, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Icon(d.icon,null,tint = Color.White, modifier = Modifier.size(20.dp)); Text(d.title,color = Color.White,fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f).fillMaxHeight()) {
                                    var menu by remember { mutableStateOf(false) }
                                    Surface(shadowElevation = 1.dp) {
                                        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (!wide) Box { IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.Menu,"Abrir módulos") }
                                                DropdownMenu(menu,{ menu = false }) { available.forEach { d -> DropdownMenuItem(text = { Text(d.title) }, onClick = { navigate(d.route); menu = false }) } } }
                                            Column(Modifier.weight(1f)) { Text(data.settings?.name ?: "Restaurant Pro",fontWeight = FontWeight.Bold)
                                                Text(if (admin) "PREMIUM TABLET POS · Principal autónoma" else "${device.mode.uppercase()} · ${device.host}",fontSize = 11.sp,color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                            AboutButton(compact = true)
                                            IconButton(onClick = { vm.theme(!device.dark) }) { Icon(if (device.dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,"Cambiar tema") }
                                            TextButton(onClick = { vm.logout() }) { Text("Salir") }
                                        }
                                    }
                                    if (device.mode != "principal") { val connection by vm.connection.collectAsStateWithLifecycle()
                                        Text(connection,Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(8.dp),fontSize = 12.sp) }
                                    if (device.pending.isNotBlank()) Panel(Modifier.padding(12.dp).fillMaxWidth()) {
                                        Text("Operación pendiente de confirmar",fontWeight = FontWeight.Bold,color = MaterialTheme.colorScheme.error)
                                        Text("No la repitas como una operación nueva. El mismo identificador permite recuperar la confirmación.")
                                        Row { Button(onClick = { vm.resolvePending() }) { Text("Confirmar / reintentar") }
                                            if (admin) TextButton(onClick = { vm.cancelUncommittedCheckout() }) { Text("Cancelar si no se registró") } }
                                    }
                                    NavHost(nav, startDestination = "inicio", modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        destinations.forEach { dest -> composable(dest.route) {
                                            Box(Modifier.fillMaxSize().padding(if (wide) 22.dp else 12.dp)) {
                                                if (!admin && dest.route !in available.map { it.route }) EmptyMessage("Módulo reservado a administración.")
                                                else when(dest.route) {
                                                    "inicio" -> Dashboard(vm,data) { navigate(it) }
                                                    "pos" -> PosPage(vm,data) { form = it }
                                                    "pedidos" -> KitchenPage(vm,data)
                                                    "mesas" -> TablesPage(vm,data) { form = it }
                                                    "productos", "categorias", "clientes", "proveedores", "gastos", "personal" -> CatalogAdminPage(dest.route,vm,data) { form = it }
                                                    "inventario" -> InventoryPage(vm,data) { form = it }
                                                    "compras" -> PurchasesPage(vm,data) { form = it }
                                                    "reportes" -> ReportsPage(vm,data)
                                                    "caja" -> CashPage(vm,data) { form = it }
                                                    "red" -> NetworkPage(vm,data,requestPermissions) { form = it }
                                                    "impresora" -> PrinterPage(vm,data,requestPermissions) { form = it }
                                                    "respaldos" -> BackupPage(vm,data) { form = it }
                                                    "ajustes" -> SettingsPage(vm,data) { form = it }
                                                    "auditoria" -> Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        PageTitle("Historial de acciones","Últimas 500 acciones · sin PIN ni tokens")
                                                        data.audit.forEach { RecordRow(it.action,"${it.createdAt} · ${it.actor}\n${it.detail}") }
                                                    }
                                                }
                                            }
                                        } }
                                    }
                                    if (!wide) NavigationBar {
                                        available.take(4).forEach { d -> NavigationBarItem(selected = current == d.route, onClick = { navigate(d.route) }, icon = { Icon(d.icon,d.title) }, label = { Text(d.title.substringBefore(" "),fontSize = 10.sp) }) }
                                    }
                                }
                            }
                        }
                    }
                }
                if (busy) LinearProgressIndicator(Modifier.align(Alignment.TopCenter).fillMaxWidth())
            }
        }
        FormHost(form,vm) { form = null }
        if (ticket.isNotBlank()) AlertDialog(onDismissRequest = { vm.ticket.value = "" }, title = { Text("Vista previa de ticket") },
            text = { Text(ticket,Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()),fontFamily = FontFamily.Monospace,fontSize = 12.sp) },
            confirmButton = { Button(onClick = { vm.printTicket() },enabled = !busy) { Text("Imprimir") } },
            dismissButton = { TextButton(onClick = { vm.ticket.value = "" }) { Text("Cerrar") } })
    }
}

@Composable fun LocalLogin(vm: PosViewModel, business: String) {
    val busy by vm.busy.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Navy), contentAlignment = Alignment.Center) {
        Panel(Modifier.widthIn(max = 460.dp).padding(20.dp).verticalScroll(rememberScrollState())) {
            Text("RESTAURANT PRO",fontWeight = FontWeight.Bold,fontSize = 25.sp,color = MaterialTheme.colorScheme.primary)
            Text(business,style = MaterialTheme.typography.titleLarge)
            LoginFields("principal", initialUser = "admin", busy = busy,
                load = {vm.app.credentials.read("principal")}, forget = {vm.app.credentials.forget("principal")},
                error = {vm.notice.value = it}, submit = {user, password, remember -> vm.login(user, password, remember)})
            Text("Sin computadora · Sin nube · Tus datos en esta tableta",style = MaterialTheme.typography.bodySmall)
            AboutButton()
            Row { TextButton(onClick = { vm.mode("mesero") }) { Text("Modo mesero") }; TextButton(onClick = { vm.mode("cocina") }) { Text("Modo cocina") } }
        }
    }
}
/** Once configured, network settings are an explicit maintenance action, not a login step. */
@Composable fun RemoteLogin(vm: PosViewModel, device: DeviceConfig) {
    var editConnection by remember { mutableStateOf(false) }
    if (device.hasRemoteConnection && !editConnection) {
        RemoteSignIn(vm, device, changeConnection = {editConnection = true})
    } else {
        RemoteConnectionSetup(vm, device, backToLogin = if (device.hasRemoteConnection) ({editConnection = false}) else null)
    }
}

@Composable fun RemoteSignIn(vm: PosViewModel, device: DeviceConfig, changeConnection: () -> Unit) {
    var role by rememberSaveable(device.mode) { mutableStateOf(device.mode) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageTitle("Iniciar sesión", "La conexión con la principal ya está guardada. Cada persona puede entrar con su propio usuario.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(selected = role == "mesero", enabled = !busy, onClick = {role = "mesero"}, label = {Text("Mesero")})
            FilterChip(selected = role == "cocina", enabled = !busy, onClick = {role = "cocina"}, label = {Text("Cocina")})
        }
        val selectedRole = role
        LoginFields(selectedRole, device.host, device.port, initialUser = "", busy = busy,
            load = {vm.app.credentials.read(selectedRole, device.host, device.port)},
            forget = {vm.app.credentials.forget(selectedRole, device.host, device.port)},
            error = {vm.notice.value = it},
            submit = {user, pin, remember -> vm.remoteLogin(device.copy(mode = selectedRole, user = user), pin, remember)},
            submitLabel = "Iniciar sesión")
        if (device.pending.isNotBlank()) Text("Hay un pedido pendiente de confirmar. Inicia sesión con el usuario que lo envió para conciliarlo; no lo envíes como uno nuevo.", color = MaterialTheme.colorScheme.error)
        TextButton(enabled = !busy, onClick = changeConnection) {Text("Cambiar principal / conexión")}
        AboutButton()
    }
}

@Composable fun RemoteConnectionSetup(vm: PosViewModel, device: DeviceConfig, backToLogin: (() -> Unit)? = null) {
    var host by rememberSaveable(device.host) { mutableStateOf(device.host) }; var port by rememberSaveable(device.port) { mutableStateOf(device.port.toString()) }
    var token by remember(device.token) { mutableStateOf(device.token) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(device.mode, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) { vm.discoverPrincipals(); kotlinx.coroutines.delay(20000) }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageTitle("Conectar ${device.mode}","La tableta principal debe estar encendida en la misma red local.")
        val searching by vm.discovering.collectAsStateWithLifecycle()
        val found by vm.discoveredPrincipals.collectAsStateWithLifecycle()
        val discoveryMessage by vm.discoveryMessage.collectAsStateWithLifecycle()
        OutlinedButton(onClick={vm.discoverPrincipals()},enabled=!searching) { Text(if(searching) "Buscando…" else "Buscar principal por Wi-Fi") }
        if(discoveryMessage.isNotBlank()) Text(discoveryMessage)
        LaunchedEffect(found) {
            // Auto-select only a unique principal and only if no endpoint was selected.
            if (found.size == 1 && host.isBlank()) { host = found.single().host; port = found.single().port.toString() }
        }
        found.forEach { principal ->
            OutlinedButton(enabled=!busy,onClick={host=principal.host;port=principal.port.toString()},modifier=Modifier.fillMaxWidth()) {
                Text("${principal.name} · ${principal.host}:${principal.port}")
            }
        }
        Text("Usa la IP Wi-Fi mostrada en Red local de la principal, no la IP de datos móviles ni la del router. No se necesita Internet.")
        OutlinedTextField(host,{host=it},enabled=!busy,label={Text("IP de la tableta principal")},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(port,{port=it},enabled=!busy,label={Text("Puerto")},modifier=Modifier.fillMaxWidth())
        PasswordField(token,{token=it},"Token de red",modifier=Modifier.fillMaxWidth())
        val selectedHost = host.trim()
        val selectedPort = port.toIntOrNull() ?: 5510
        LoginFields(device.mode, selectedHost, selectedPort, device.user, busy,
            load = {vm.app.credentials.read(device.mode, selectedHost, selectedPort)},
            forget = {vm.app.credentials.forget(device.mode, selectedHost, selectedPort)},
            error = {vm.notice.value = it},
            submit = {user, pin, remember -> vm.remoteLogin(device.copy(host=host.trim(),port=port.toIntOrNull()?:5510,token=token,user=user),pin,remember)})
        Text("Búsqueda automática mientras esta pantalla está abierta. Si hay varias principales, selecciona la de tu negocio. Si el router bloquea multicast, puedes introducir la IP manualmente.")
        Text("Red local sin TLS: utiliza Wi-Fi exclusivo del negocio, no la red de clientes.",color=MaterialTheme.colorScheme.error)
        if (backToLogin != null) TextButton(enabled = !busy, onClick = backToLogin) {Text("Volver al inicio de sesión")}
        AboutButton()
        TextButton(onClick={vm.mode("principal")}) { Text("Usar como tableta principal") }
        TextButton(onClick={vm.mode(if(device.mode=="mesero") "cocina" else "mesero")}) { Text("Cambiar a ${if(device.mode=="mesero") "cocina" else "mesero"}") }
    }
}

@Composable fun SetupWizard(vm: PosViewModel) {
    var step by rememberSaveable { mutableStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }; var currency by rememberSaveable { mutableStateOf("$") }
    var tax by rememberSaveable { mutableStateOf("16") }; var admin by rememberSaveable { mutableStateOf("admin") }
    var password by remember { mutableStateOf("") }; var confirm by remember { mutableStateOf("") }
    var product by rememberSaveable { mutableStateOf("") }; var price by rememberSaveable { mutableStateOf("0") }
    var tables by rememberSaveable { mutableStateOf("8") }; var printer by rememberSaveable { mutableStateOf("") }
    var token by remember { mutableStateOf("") }; var enable by rememberSaveable { mutableStateOf(false) }
    val titles = listOf("Bienvenido a Restaurant Pro","Tu restaurante","Moneda e impuestos","Administrador local","Primer producto","Tus mesas","Impresión térmica","Modo de funcionamiento","Red local y confirmación")
    Box(Modifier.fillMaxSize().background(Navy),contentAlignment=Alignment.Center) {
        Panel(Modifier.widthIn(max=640.dp).padding(20.dp).verticalScroll(rememberScrollState())) {
            Text("RESTAURANT PRO / PREMIUM TABLET POS",fontSize=12.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            LinearProgressIndicator(progress = { (step+1)/9f },modifier=Modifier.fillMaxWidth())
            Text("${step+1} de 9",style=MaterialTheme.typography.labelMedium)
            Text(titles[step],fontSize=26.sp,fontWeight=FontWeight.Bold)
            when(step) {
                0 -> { Text("Configura tu negocio desde cero. Las ventas y el inventario vivirán en esta tableta: no se necesita Windows, una computadora ni Internet.")
                    Row { TextButton(onClick={vm.mode("mesero")}) { Text("Soy mesero") }; TextButton(onClick={vm.mode("cocina")}) { Text("Soy cocina") } } }
                1 -> OutlinedTextField(name,{name=it},label={Text("Nombre del restaurante")},modifier=Modifier.fillMaxWidth())
                2 -> { OutlinedTextField(currency,{currency=it},label={Text("Símbolo de moneda")}); OutlinedTextField(tax,{tax=it},label={Text("Impuesto % (0 a 100)")}); Text("Se aplica sobre subtotal menos descuento. Puedes cambiarlo en Configuración.") }
                3 -> { OutlinedTextField(admin,{admin=it},label={Text("Nombre de administrador")}); PasswordField(password,{password=it},"Clave, mínimo 4 caracteres"); PasswordField(confirm,{confirm=it},"Confirmar clave"); Text("No hay una contraseña de fábrica. Consérvala en un lugar seguro.") }
                4 -> { OutlinedTextField(product,{product=it},label={Text("Primer producto (opcional)")}); OutlinedTextField(price,{price=it},label={Text("Precio")}); Text("Puedes registrar el catálogo y sus recetas en Productos.") }
                5 -> OutlinedTextField(tables,{tables=it},label={Text("Número de mesas (0 a 200)")})
                6 -> { OutlinedTextField(printer,{printer=it},label={Text("IP impresora de red (opcional)")}); Text("Bluetooth, USB OTG, 58/80 mm y prueba se configuran en Impresora. No necesitas instalar una impresora para vender.") }
                7 -> Text("Esta tableta será PRINCIPAL: caja, administración y base local. Puedes instalar la misma APK en otros dispositivos y elegir Mesero o Cocina desde el acceso.")
                8 -> { Text("$name · $currency · impuesto $tax% · $tables mesas")
                    PasswordField(token,{token=it},"Token de red (mínimo 8 si activas servidor)")
                    Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(enable,{enable=it}); Text("Activar servidor al terminar") }
                    Text("La principal debe permanecer encendida. Usa Wi-Fi exclusivo del negocio. Puedes activar compatibilidad para APK antiguas desde Red.") }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                TextButton(onClick={step--},enabled=step>0) { Text("Atrás") }
                Button(onClick={
                    if(step<8) step++ else vm.perform("Restaurante creado. Abre caja para comenzar.") {
                        require(password==confirm) { "Las claves no coinciden." }
                        require(!enable || token.length>=8) { "El token necesita al menos 8 caracteres." }
                        val taxValue = (tax.replace(',','.').toBigDecimal()*100.toBigDecimal()).intValueExact()
                        val productPrice = Decimal.money(price); require(productPrice>=0)
                        vm.repo.configure(name,currency,taxValue,admin,password,tables.toInt())
                        val user=vm.repo.login(admin,password); vm.actor.value=user
                        if(product.isNotBlank()) vm.repo.saveProduct(user,Product(name=product.trim(),price=productPrice))
                        val settings=requireNotNull(vm.repo.dao.settings())
                        vm.repo.saveSettings(user,settings.copy(networkToken=token,printerHost=printer.trim()))
                        if(enable) androidx.core.content.ContextCompat.startForegroundService(vm.app,android.content.Intent(vm.app,com.restaurantpro.network.PosServerService::class.java))
                    }
                }) { Text(if(step<8) "Continuar" else "Crear mi restaurante") }
            }
            AboutButton()
        }
    }
}
