package com.restaurantpro.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.restaurantpro.core.Decimal
import com.restaurantpro.data.*
import com.restaurantpro.domain.*
import com.restaurantpro.network.LocalNetwork
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable fun ReportsPage(vm:PosViewModel,data:Snapshot){
    var from by rememberSaveable{mutableStateOf(LocalDate.now().minusDays(6).toString())};var to by rememberSaveable{mutableStateOf(LocalDate.now().toString())}
    var export by remember{mutableStateOf("")}
    val download=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri:Uri?->if(uri!=null)vm.perform("Exportación CSV guardada"){vm.requireActor().requireAdmin();vm.app.contentResolver.openOutputStream(uri)?.use{it.write(byteArrayOf(0xEF.toByte(),0xBB.toByte(),0xBF.toByte()));it.write(export.toByteArray())}?:error("No se pudo abrir el archivo.")}}
    val valid=runCatching{!LocalDate.parse(to).isBefore(LocalDate.parse(from))}.getOrDefault(false)
    val sales=if(valid)data.sales.filter{it.createdAt.take(10) in from..to}else emptyList()
    val expenses=if(valid)data.expenses.filter{it.date in from..to}else emptyList()
    val total=sales.sumOf{it.total};val waste=data.movements.filter{it.type=="merma"&&it.createdAt.take(10) in from..to}.sumOf{Decimal.line(it.unitCost,-it.quantity)}
    fun csv(value:Any?)="\"${value.toString().replace("\"","\"\"")}\""
    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
        PageTitle("Reportes y estadísticas","Ventas, pagos, productos, gastos e inventario")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(from,{from=it},label={Text("Desde AAAA-MM-DD")},modifier=Modifier.weight(1f));OutlinedTextField(to,{to=it},label={Text("Hasta AAAA-MM-DD")},modifier=Modifier.weight(1f))}
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            listOf("Hoy" to 0L,"Semana" to 6L,"Mes (30 días)" to 29L).forEach{(label,days)->OutlinedButton(onClick={from=LocalDate.now().minusDays(days).toString();to=LocalDate.now().toString()}){Text(label)}}
        }
        if(!valid)Text("Rango de fechas inválido",color=MaterialTheme.colorScheme.error)
        Metric("Ventas del periodo",money(total,data),Modifier.fillMaxWidth())
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){Metric("Tickets",sales.size.toString(),Modifier.weight(1f));Metric("Ticket promedio",money(if(sales.isEmpty())0 else total/sales.size,data),Modifier.weight(1f))}
        Panel(Modifier.fillMaxWidth()){
            Text("Por día",fontWeight=FontWeight.Bold,fontSize=20.sp)
            val days=sales.groupBy{it.createdAt.take(10)}.mapValues{it.value.sumOf{it.total}}.toSortedMap();val max=days.values.maxOrNull()?.coerceAtLeast(1)?:1
            days.forEach{(day,value)->Text("$day · ${money(value,data)}");LinearProgressIndicator(progress={value.toFloat()/max},modifier=Modifier.fillMaxWidth())}
            if(days.isEmpty())Text("No hay ventas en el rango.")
        }
        Panel(Modifier.fillMaxWidth()){
            Text("Métodos de pago",fontWeight=FontWeight.Bold,fontSize=20.sp);PAYMENT_METHODS.forEach{m->RecordRow(m,"${sales.count{it.method==m}} tickets",money(sales.filter{it.method==m}.sumOf{it.total},data))}
            Text("Gastos ${money(expenses.sumOf{it.amount},data)} · Merma ${money(waste,data)}")
            Text("Resultado simplificado ${money(total-expenses.sumOf{it.amount}-waste,data)}",fontWeight=FontWeight.Bold)
            Text("No sustituye contabilidad fiscal ni calcula costo completo de ventas.",style=MaterialTheme.typography.bodySmall)
        }
        Panel(Modifier.fillMaxWidth()){
            Text("Ventas por hora",fontWeight=FontWeight.Bold);sales.groupBy{it.createdAt.substring(11,13)}.toSortedMap().forEach{(hour,rows)->Text("$hour:00 · ${money(rows.sumOf{it.total},data)} · ${rows.size} tickets")}
        }
        var top by remember(sales){mutableStateOf<List<Pair<String,Long>>>(emptyList())}
        LaunchedEffect(sales){top=withContext(Dispatchers.IO){sales.flatMap{vm.repo.dao.saleItems(it.id)}.groupBy{it.name}.map{(name,items)->name to items.sumOf{it.quantity}}.sortedByDescending{it.second}.take(10)}}
        Panel(Modifier.fillMaxWidth()){
            Text("Productos más vendidos",fontWeight=FontWeight.Bold);top.forEach{(name,quantity)->RecordRow(name,"Unidades",Decimal.qty(quantity))}
        }
        Panel(Modifier.fillMaxWidth()){
            Text("Almacén",fontWeight=FontWeight.Bold,fontSize=20.sp)
            Text("Valor ${money(data.ingredients.sumOf{Decimal.line(it.cost,it.stock)},data)}")
            Text("Stock bajo/agotado ${data.ingredients.count{it.stock<=0||it.minimum>0&&it.stock<=it.minimum}} insumos")
            Text("Lotes vencidos ${data.lots.count{it.quantity>0&&it.expiration!=null&&it.expiration<LocalDate.now().toString()}}")
            Text("Merma del periodo ${money(waste,data)}")
        }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedButton(enabled=valid,onClick={export="folio,fecha,tipo,metodo,cliente,subtotal,descuento,impuesto,propina,total\n"+sales.joinToString("\n"){s->listOf(s.id,s.createdAt,s.orderType,s.method,s.customerName,Decimal.display(s.subtotal),Decimal.display(s.discount),Decimal.display(s.tax),Decimal.display(s.tip),Decimal.display(s.total)).joinToString(","){csv(it)}};download.launch("ventas-$from-$to.csv")}){Text("Exportar ventas CSV")}
            OutlinedButton(onClick={export="fecha,insumo,tipo,cantidad,saldo,costo,motivo,usuario\n"+data.movements.joinToString("\n"){m->listOf(m.createdAt,data.ingredients.find{it.id==m.ingredientId}?.name?:m.ingredientId,m.type,Decimal.qty(m.quantity),Decimal.qty(m.stockAfter),Decimal.display(m.unitCost),m.reason,m.user).joinToString(","){csv(it)}};download.launch("kardex.csv")}){Text("Exportar kardex CSV")}
            OutlinedButton(enabled=valid,onClick={export="fecha,concepto,categoria,metodo,importe\n"+expenses.joinToString("\n"){e->listOf(e.date,e.concept,e.category,e.method,Decimal.display(e.amount)).joinToString(","){csv(it)}};download.launch("gastos-$from.csv")}){Text("Exportar gastos CSV")}
        }
    }
}

@Composable fun NetworkPage(vm:PosViewModel,data:Snapshot,permissions:()->Unit,form:(ActionForm)->Unit){
    val status by vm.app.server.status.collectAsState();val settings=data.settings?:return
    var addresses by remember{mutableStateOf(LocalNetwork(vm.app).addresses())}
    LaunchedEffect(Unit) { while(true) { addresses=withContext(Dispatchers.IO){LocalNetwork(vm.app).addresses()};delay(3000) } }
    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
        PageTitle("Red local","Esta tableta es la autoridad de los datos")
        Panel(Modifier.fillMaxWidth()){
            Text(if(status.running)"SERVIDOR ACTIVO" else "SERVIDOR DETENIDO",color=if(status.running)MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,fontWeight=FontWeight.Bold)
            Text(addresses.joinToString("\n"){"${it.label}: ${it.ip} /${it.prefix}"}.ifBlank{"Sin dirección Wi-Fi/Ethernet. Conecta la principal a la red del negocio."},fontSize=24.sp,fontWeight=FontWeight.Bold)
            Text("Puerto ${if(status.running)status.port else settings.port}",fontSize=24.sp)
            Text(status.message)
            val sleepProtection by com.restaurantpro.network.PosServerService.sleepProtection.collectAsState()
            Text(if (sleepProtection) "Protección de reposo activa (CPU y Wi-Fi; pantalla libre)" else "Protección de reposo inactiva")
            val power = vm.app.getSystemService(android.os.PowerManager::class.java)
            Text(if (power.isIgnoringBatteryOptimizations(vm.app.packageName)) "Android: sin optimización de batería" else "Android: optimización de batería activa. Para turnos con pantalla apagada, selecciona Sin restricciones en los ajustes de la app.")
            Text("Meseros/cocina buscan esta principal automáticamente. También puedes escribir esta IP y puerto. Puedes apagar o bloquear la pantalla: el servicio mantiene CPU y Wi-Fi activos sin iluminarla. No apagues la tableta ni fuerces el cierre. Revisa las restricciones de batería del fabricante y usa corriente durante turnos largos.")
            Row(Modifier.horizontalScroll(rememberScrollState())){Button(onClick={permissions();vm.startServer()},enabled=!status.running){Text("Activar")};TextButton(onClick={vm.stopServer()},enabled=status.running){Text("Detener")};TextButton(onClick={addresses=LocalNetwork(vm.app).addresses()}){Text("Actualizar IP")}}
        }
        OutlinedButton(onClick={form(ActionForm("Configuración TCP",listOf(FormField("port","Puerto",settings.port.toString()),FormField("token","Token de red (mínimo 8)",settings.networkToken,secret=true),FormField("legacy","Permitir APK antiguas",settings.legacyEnabled.toString(),options=yesNo)),"Las APK antiguas no prueban identidad ni cifran tráfico. Usa una red privada exclusiva. Guardar detiene el servidor; actívalo de nuevo."){v->
            require(v.v("token").length>=8);vm.app.server.stop();vm.stopServer();vm.repo.saveSettings(vm.requireActor(),settings.copy(port=v.v("port").toInt(),networkToken=v.v("token"),legacyEnabled=v.v("legacy").toBoolean()))
        })}){Text("Puerto, token y compatibilidad")}
        Text("El canal TCP actual no usa TLS. El modo nuevo añade sesiones e idempotencia, pero no cifra el transporte. No lo expongas a Internet ni a la red de invitados.",color=MaterialTheme.colorScheme.error)
        Text("Restablecer datos desde una APK antigua solicita developer_pin: en Android se verifica la clave del administrador de este negocio; no se incrusta una clave universal.")
        OutlinedButton(onClick={vm.app.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}){Text("Revisar restricciones de batería en Android")}
        Row{TextButton(onClick={vm.mode("mesero")}){Text("Usar como mesero")};TextButton(onClick={vm.mode("cocina")}){Text("Usar como cocina")}}
    }
}

@Composable fun PrinterPage(vm:PosViewModel,data:Snapshot,permissions:()->Unit,form:(ActionForm)->Unit){
    val s=data.settings?:return;var refresh by remember{mutableStateOf(0)}
    val bluetooth=remember(refresh){vm.app.printer.bluetoothDevices()};val usb=remember(refresh){vm.app.printer.usbDevices()}
    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
        PageTitle("Impresión térmica","ESC/POS propio · 58 mm / 80 mm")
        Panel(Modifier.fillMaxWidth()){
            Text("${s.printerType.uppercase()} · ${if(s.paperWidth==32)"58" else "80"} mm",fontSize=24.sp,fontWeight=FontWeight.Bold)
            Text(if(s.printerType=="tcp")"${s.printerHost}:${s.printerPort}" else  s.printerAddress)
            Button(onClick={form(ActionForm("Configurar impresora",listOf(FormField("type","Conexión",s.printerType,options=listOf("tcp" to "Ethernet / Wi-Fi","bluetooth" to "Bluetooth emparejado","usb" to "USB OTG")),FormField("width","Papel",s.paperWidth.toString(),options=listOf("32" to "58 mm · 32 caracteres","48" to "80 mm · 48 caracteres")),FormField("host","IP (red)",s.printerHost),FormField("port","Puerto (red)",s.printerPort.toString()),FormField("address","Dirección Bluetooth / USB",s.printerAddress,options=if(bluetooth.isNotEmpty()||usb.isNotEmpty())listOf("" to "Seleccionar dispositivo")+bluetooth.map{it.second to "Bluetooth · ${it.first}"}+usb.map{it.second to "USB · ${it.first}"}else emptyList()),FormField("cut","Corte de papel",s.autoCut.toString(),options=yesNo),FormField("drawer","Apertura de cajón",s.openDrawer.toString(),options=yesNo))){v->
                val port=v.v("port").toInt();require(port in 1..65535)
                vm.repo.saveSettings(vm.requireActor(),s.copy(printerType=v.v("type"),paperWidth=v.v("width").toInt(),printerHost=v.v("host"),printerPort=port,printerAddress=v.v("address"),autoCut=v.v("cut").toBoolean(),openDrawer=v.v("drawer").toBoolean()))
            })}){Text("Seleccionar y configurar")}
            Row(Modifier.horizontalScroll(rememberScrollState())){TextButton(onClick=permissions){Text("Permisos Bluetooth")};TextButton(onClick={refresh++}){Text("Actualizar dispositivos")};TextButton(onClick={vm.perform("Autoriza USB en el diálogo de Android y vuelve a imprimir."){vm.app.printer.requestUsb(s.printerAddress)}}){Text("Autorizar USB")}}
            Text("Bluetooth: ${bluetooth.joinToString{it.first}.ifBlank{"sin dispositivos emparejados o sin permiso"}}")
            Text("USB: ${usb.joinToString{it.first}.ifBlank{"sin impresora detectada"}}")
            OutlinedButton(onClick={vm.ticket.value="${s.name}\n"+"=".repeat(s.paperWidth)+"\nPRUEBA DE IMPRESIÓN\nSin venta ni cobro\nAcentos: á é í ó ú ñ\nPapel ${if(s.paperWidth==32)58 else 80} mm\n${s.footer}"}){Text("Vista previa y prueba")}
        }
        Text("Corte y cajón dependen del hardware. Enviar bytes no confirma que haya papel o impresión física. No se reintenta automáticamente un trabajo incierto.")
    }
}

@Composable fun SettingsPage(vm:PosViewModel,data:Snapshot,form:(ActionForm)->Unit){
    val s=data.settings?:return
    val logo=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri:Uri?->if(uri!=null)vm.perform{val image=vm.app.images.import(uri);vm.repo.saveSettings(vm.requireActor(),s.copy(logo=image))}}
    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
        PageTitle("Configuración","Preferencias del negocio, fidelidad y seguridad")
        Panel(Modifier.fillMaxWidth()){
            Text(s.name,fontSize=25.sp,fontWeight=FontWeight.Bold);Text("${s.address}\n${s.phone}\nRFC: ${s.taxId}\n${s.social}")
            Button(onClick={form(ActionForm("Datos del negocio",listOf(FormField("name","Nombre",s.name),FormField("currency","Símbolo de moneda",s.currency),FormField("tax","Impuesto %",Decimal.display(s.taxBasisPoints.toLong())),FormField("address","Dirección",s.address),FormField("phone","Teléfono",s.phone),FormField("taxid","Datos fiscales / RFC",s.taxId),FormField("social","Redes sociales",s.social),FormField("footer","Pie del ticket",s.footer))){v->vm.repo.saveSettings(vm.requireActor(),s.copy(name=v.v("name"),currency=v.v("currency"),taxBasisPoints=Decimal.money(v.v("tax")).toInt(),address=v.v("address"),phone=v.v("phone"),taxId=v.v("taxid"),social=v.v("social"),footer=v.v("footer")))})}){Text("Editar negocio y tickets")}
            OutlinedButton(onClick={logo.launch("image/*")}){Text("Importar logotipo")}
        }
        Panel(Modifier.fillMaxWidth()){
            Text("Fidelidad",fontWeight=FontWeight.Bold);Text("${if(s.loyaltyEnabled)"Activada" else "Desactivada"} · ${money(s.centsPerPoint,data)} de compra por punto · 1 punto vale ${money(s.pointValue,data)}")
            OutlinedButton(onClick={form(ActionForm("Reglas de puntos",listOf(FormField("enabled","Activar puntos",s.loyaltyEnabled.toString(),options=yesNo),FormField("rate","Importe de compra por punto",Decimal.display(s.centsPerPoint)),FormField("value","Valor monetario de 1 punto",Decimal.display(s.pointValue)))){v->vm.repo.saveSettings(vm.requireActor(),s.copy(loyaltyEnabled=v.v("enabled").toBoolean(),centsPerPoint=Decimal.money(v.v("rate")),pointValue=Decimal.money(v.v("value"))))})}){Text("Configurar fidelidad")}
        }
        Panel(Modifier.fillMaxWidth()){
            Text("Inventario",fontWeight=FontWeight.Bold)
            OutlinedButton(onClick={form(ActionForm("Reglas de almacén",listOf(FormField("negative","Permitir consumo por venta con stock negativo",s.allowNegativeStock.toString(),options=yesNo),FormField("expiry","Aviso de caducidad (días)",s.expiryWarningDays.toString()),FormField("stale","Sin movimiento (días)",s.staleDays.toString())),"Por defecto se bloquea una venta sin existencias. Activa stock negativo solo si aceptas esa política del sistema Windows."){v->require(v.v("expiry").toInt()>=0&&v.v("stale").toInt()>0);vm.repo.saveSettings(vm.requireActor(),s.copy(allowNegativeStock=v.v("negative").toBoolean(),expiryWarningDays=v.v("expiry").toInt(),staleDays=v.v("stale").toInt()))})}){Text("Stock y caducidades")}
            OutlinedButton(onClick={form(ActionForm("Cambiar clave de administración",listOf(FormField("old","Clave actual",secret=true),FormField("new","Nueva clave",secret=true),FormField("confirm","Confirmar clave",secret=true))){v->require(v.v("new")==v.v("confirm"));vm.repo.changePassword(vm.requireActor(),v.v("old"),v.v("new"));vm.app.protocol.revokeSessions()})}){Text("Cambiar clave")}
        }
    }
}

@Composable fun BackupPage(vm:PosViewModel,data:Snapshot,form:(ActionForm)->Unit){
    var bytes by remember{mutableStateOf<ByteArray?>(null)};var revision by remember{mutableStateOf(0)}
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri:Uri?->val output=bytes;bytes=null;if(uri!=null&&output!=null)vm.perform("Respaldo cifrado exportado"){vm.app.contentResolver.openOutputStream(uri)?.use{it.write(output)}?:error("No se pudo escribir el archivo.")}}
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri:Uri?->if(uri!=null)form(ActionForm("Restaurar respaldo",listOf(FormField("password","Clave del respaldo",secret=true),FormField("confirm","Escribe RESTAURAR")),"Reemplaza los datos locales. Se crea copia previa; el servidor se detiene y todas las sesiones se cierran."){v->
        require(v.v("confirm")=="RESTAURAR")
        val input=vm.app.contentResolver.openInputStream(uri)?:error("No se pudo abrir el respaldo.")
        val output=java.io.ByteArrayOutputStream();input.use{val buf=ByteArray(8192);while(true){val n=it.read(buf);if(n<0)break;require(output.size()+n<=68*1024*1024){"Respaldo demasiado grande."};output.write(buf,0,n)}}
        vm.app.server.stop();vm.stopServer();vm.app.backup.restore(vm.requireActor(),output.toByteArray(),v.v("password"));vm.app.protocol.revokeSessions();vm.logout()
    })}
    val backups=remember(revision){vm.app.backup.directory.listFiles()?.filter{it.extension=="rprozip"}?.sortedByDescending{it.lastModified()}.orEmpty()}
    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
        PageTitle("Respaldos y portabilidad","Base, ajustes y fotos · integridad y cifrado de exportación")
        Panel(Modifier.fillMaxWidth()){
            Text("Respaldo automático diario",fontWeight=FontWeight.Bold,fontSize=21.sp)
            Text("WorkManager programa una copia interna; Android decide la hora real. Se conservan las últimas 10. Si desinstalas sin exportar perderás los datos y copias internas.")
            Button(onClick={vm.perform("Copia interna creada"){vm.app.backup.automatic();revision++}}){Text("Crear copia interna ahora")}
            OutlinedButton(onClick={form(ActionForm("Exportar respaldo cifrado",listOf(FormField("password","Clave del archivo (mínimo 8)",secret=true),FormField("confirm","Confirmar clave",secret=true)),"Necesitarás esta clave al restaurar en otra tableta. No se almacena en la aplicación."){v->require(v.v("password")==v.v("confirm"));bytes=vm.app.backup.export(vm.requireActor(),v.v("password"));withContext(Dispatchers.Main){exporter.launch("RestaurantPro-${LocalDate.now()}.rpro")}})}){Text("Exportar a un archivo")}
            OutlinedButton(onClick={importer.launch("application/octet-stream")}){Text("Importar y restaurar archivo")}
        }
        Text("Copias internas disponibles",fontWeight=FontWeight.Bold,fontSize=20.sp)
        if(backups.isEmpty())Text("Todavía no hay copias. Crea una o espera al mantenimiento programado.")
        backups.forEach{file->RecordRow(file.name,"${file.length()/1024} KiB · almacenamiento privado"){form(ActionForm("Restaurar copia interna",listOf(FormField("confirm","Escribe RESTAURAR")),file.name){v->require(v.v("confirm")=="RESTAURAR");vm.app.server.stop();vm.stopServer();vm.app.backup.restoreAutomatic(vm.requireActor(),file.name);vm.app.protocol.revokeSessions();vm.logout()})}}
    }
}
