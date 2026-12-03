package com.restaurantpro.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.restaurantpro.core.*
import com.restaurantpro.data.*
import com.restaurantpro.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID

fun money(value: Long, data: Snapshot) = (data.settings?.currency ?: "$") + Decimal.display(value)

@Composable fun Dashboard(vm: PosViewModel, data: Snapshot, navigate: (String)->Unit) {
    val today = LocalDate.now().toString()
    val sales = data.sales.filter { it.createdAt.startsWith(today) }
    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        PageTitle("Todo listo para un gran servicio","${LocalDate.now()} · Tu restaurante, bajo control")
        BoxWithConstraints {
            if(maxWidth>600.dp) Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Metric("Ventas de hoy",money(sales.sumOf{it.total},data),Modifier.weight(1f)); Metric("Tickets",sales.size.toString(),Modifier.weight(1f)); Metric("En cocina",data.comandas.count{it.status in STATUSES.take(3)}.toString(),Modifier.weight(1f))
            } else Column(verticalArrangement=Arrangement.spacedBy(10.dp)) { Metric("Ventas de hoy",money(sales.sumOf{it.total},data),Modifier.fillMaxWidth()); Metric("Tickets",sales.size.toString(),Modifier.fillMaxWidth()) }
        }
        Panel(Modifier.fillMaxWidth()) {
            Text(if(data.cash==null) "Caja cerrada" else "Caja abierta · #${data.cash.id}",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
            Text(if(data.cash==null) "Registra el fondo inicial antes de vender." else "Fondo inicial ${money(data.cash.initialFund,data)} · ${data.cash.openedAt}")
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) { Button(onClick={navigate(if(data.cash==null) "caja" else "pos")}) { Text(if(data.cash==null) "Abrir caja" else "Ir a vender") }; OutlinedButton(onClick={navigate("pedidos")}) { Text("Ver cocina") } }
        }
        Text("Atención de almacén",fontWeight=FontWeight.Bold,fontSize=20.sp)
        val low=data.ingredients.filter{it.stock<=0 || it.minimum>0&&it.stock<=it.minimum}
        if(low.isEmpty()) EmptyMessage("Sin alertas de stock bajo.") else low.take(8).forEach { RecordRow(it.name,"Mínimo ${Decimal.qty(it.minimum)} ${it.unit}","${Decimal.qty(it.stock)} ${it.unit}") { navigate("inventario") } }
        PageTitle("Últimas ventas","Los importes provienen de operaciones confirmadas")
        data.sales.asReversed().take(8).forEach { sale -> RecordRow("Ticket #${sale.id}","${sale.createdAt} · ${sale.method}",money(sale.total,data)) { vm.preview(sale) } }
    }
}

@Composable fun PosPage(vm: PosViewModel, data: Snapshot, form: (ActionForm)->Unit) {
    val device by vm.device.collectAsState(); val remoteProducts by vm.remoteProducts.collectAsState()
    val cart by vm.cart.collectAsState(); val busy by vm.busy.collectAsState()
    var search by rememberSaveable { mutableStateOf("") }; var category by rememberSaveable { mutableStateOf(0L) }
    var checkout by remember { mutableStateOf(false) }
    val local=device.mode=="principal"
    val products=(if(local) data.products.filter{it.available} else remoteProducts).filter { it.name.contains(search,true) && (category==0L||it.categoryId==category) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide=maxWidth>=720.dp
        @Composable fun Catalog(modifier: Modifier) {
            Column(modifier,verticalArrangement=Arrangement.spacedBy(12.dp)) {
                PageTitle("Punto de venta","${products.size} productos · ${if(local) "Datos locales" else "Menú de la principal"}")
                OutlinedTextField(search,{search=it},label={Text("Buscar producto")},singleLine=true,modifier=Modifier.fillMaxWidth())
                if(local) LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(category==0L,{category=0},label={Text("Todo el menú")}) }
                    items(data.categories.sortedBy{it.sort}) { c -> FilterChip(category==c.id,{category=c.id},label={Text(c.name)}) }
                }
                if(products.isEmpty()) EmptyMessage(if(local) "Registra productos en el módulo Productos para comenzar." else "No hay productos disponibles o falta conexión.")
                LazyVerticalGrid(columns=GridCells.Adaptive(if(wide) 145.dp else 125.dp),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),modifier=Modifier.weight(1f)) {
                    items(products,key={it.id}) { p ->
                        Card(onClick={if(!busy)vm.add(p)},colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
                            val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,p.image) {
                                value=withContext(Dispatchers.IO) { vm.app.images.thumbnail(p.image,256)?.let { BitmapFactory.decodeByteArray(it,0,it.size)?.asImageBitmap() } }
                            }
                            Box(Modifier.fillMaxWidth().height(115.dp).background(MaterialTheme.colorScheme.secondaryContainer),contentAlignment=Alignment.Center) {
                                if(image!=null) Image(image!!,p.name,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                                else Icon(Icons.Outlined.Restaurant,null,Modifier.size(40.dp),tint=MaterialTheme.colorScheme.primary)
                            }
                            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                Text(p.name,fontWeight=FontWeight.SemiBold,minLines=2,maxLines=2)
                                Text(money(p.price,data),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary,fontSize=19.sp)
                            }
                        }
                    }
                }
            }
        }
        @Composable fun Cart(modifier: Modifier) {
            Panel(modifier) {
                Text("Pedido actual",fontWeight=FontWeight.Bold,fontSize=21.sp)
                if(cart.isEmpty()) Text("Selecciona productos del menú.",color=MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(cart) { index,line ->
                        Column(Modifier.fillMaxWidth().padding(vertical=8.dp)) {
                            Row { Text(line.name,Modifier.weight(1f),fontWeight=FontWeight.SemiBold); Text(money(Decimal.line(line.price,line.quantity),data)) }
                            if(line.note.isNotBlank()) Text(line.note,style=MaterialTheme.typography.bodySmall)
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                OutlinedButton(onClick={vm.updateLine(index,line.quantity-1000)},contentPadding=PaddingValues(8.dp)) { Text("−") }
                                Text(Decimal.qty(line.quantity),Modifier.padding(horizontal=10.dp))
                                OutlinedButton(onClick={vm.updateLine(index,line.quantity+1000)},contentPadding=PaddingValues(8.dp)) { Text("+") }
                                TextButton(onClick={ form(ActionForm("Editar partida",listOf(FormField("quantity","Cantidad",Decimal.qty(line.quantity)),FormField("note","Nota / modificación",line.note))) { values ->
                                    val quantity=Decimal.quantity(values.v("quantity")); require(quantity>0)
                                    vm.updateLine(index,quantity,values.v("note"))
                                }) }) { Text("Nota") }
                            }
                            HorizontalDivider()
                        }
                    }
                }
                val total=runCatching{CheckoutMath.calculate(cart.map{PricedLine(it.price,it.quantity)},taxBasisPoints=if(local)data.settings?.taxBasisPoints?:0 else 0)}.getOrNull()
                Text(if(local) "TOTAL ESTIMADO" else "SUBTOTAL DE PRODUCTOS",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(money(total?.total?:0,data),fontSize=32.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                Button(onClick={ if(local) checkout=true else form(ActionForm("Enviar comanda",listOf(FormField("table","Mesa",options=listOf("" to "Sin mesa")+vm.remoteTables.value.map{it.name to it.name}),FormField("note","Observaciones")),"Solo se mostrará confirmada cuando la principal responda.") { v ->
                    val payload=JSONObject().put("action","new_comanda").put("operation_id",UUID.randomUUID().toString()).put("items",vm.repo.cartJson(vm.cart.value)).put("table",v.v("table")).put("note",v.v("note")).put("waiter_id",vm.remote.userId)
                    vm.remote.sendOrder(vm.app.deviceStore.read(),payload); vm.cart.value=emptyList(); vm.refreshRemote()
                }) },enabled=cart.isNotEmpty()&&!busy&&device.pending.isBlank(),modifier=Modifier.fillMaxWidth().height(58.dp)) { Text(if(local) "Cobrar pedido" else "Enviar a cocina",fontSize=18.sp) }
            }
        }
        if(wide) Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(18.dp)) { Catalog(Modifier.weight(1f).fillMaxHeight()); Cart(Modifier.width(330.dp).fillMaxHeight()) }
        else Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)) { Catalog(Modifier.fillMaxWidth().weight(1f)); Cart(Modifier.fillMaxWidth().height(330.dp)) }
    }
    if(checkout) CheckoutDialog(vm,data,{checkout=false})
}

@Composable fun CheckoutDialog(vm: PosViewModel,data: Snapshot,close:()->Unit) {
    val lines by vm.cart.collectAsState(); var method by remember{mutableStateOf("efectivo")}; var order by remember{mutableStateOf("mesa")}
    var discount by remember{mutableStateOf("0")}; var percent by remember{mutableStateOf(false)}; var tip by remember{mutableStateOf("0")}; var paid by remember{mutableStateOf("")}
    var customer by remember{mutableStateOf("")}; var table by remember{mutableStateOf("")}; var waiter by remember{mutableStateOf("")}; var note by remember{mutableStateOf("")}; var kitchen by remember{mutableStateOf(true)}
    val op=remember{UUID.randomUUID().toString()}
    val totals=runCatching{CheckoutMath.calculate(lines.map{PricedLine(it.price,it.quantity)},Decimal.money(discount),percent,data.settings?.taxBasisPoints?:0,Decimal.money(tip))}
    val received=if(paid.isBlank()) null else runCatching{Decimal.money(paid)}.getOrNull()
    val paymentError=when {
        paid.isNotBlank() && received==null -> "Escribe un importe recibido válido."
        received!=null && received<0 -> "El importe recibido no puede ser negativo."
        method=="efectivo" && received!=null && totals.isSuccess && received<totals.getOrThrow().total -> "El efectivo recibido no cubre el total."
        else -> null
    }
    AlertDialog(onDismissRequest=close,title={Text("Cobrar pedido")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Choice("Pedido",order,listOf("mesa" to "Mesa","llevar" to "Para llevar","domicilio" to "A domicilio")){order=it}
            Choice("Método de pago",method,PAYMENT_METHODS.map{it to it.replaceFirstChar(Char::uppercase)}){method=it}
            Choice("Cliente",customer,listOf("" to "Público general")+data.customers.filter{it.active}.map{it.id.toString() to it.name}){customer=it}
            if(order=="mesa") Choice("Mesa",table,listOf("" to "Sin asignar")+data.tables.filter{it.active}.map{it.name to it.name}){table=it}
            Choice("Mesero",waiter,listOf("" to "Caja")+data.staff.filter{it.active&&it.role=="mesero"}.map{it.name to it.name}){waiter=it}
            OutlinedTextField(discount,{discount=it},label={Text(if(percent) "Descuento %" else "Descuento por importe")})
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(percent,{percent=it});Text("Descuento porcentual")}
            OutlinedTextField(tip,{tip=it},label={Text("Propina por importe")})
            OutlinedTextField(paid,{paid=it},label={Text("Recibido (vacío = pago exacto)")})
            OutlinedTextField(note,{note=it},label={Text("Observaciones")})
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(kitchen,{kitchen=it});Text("Enviar a cocina al cobrar")}
            totals.getOrNull()?.let{ t -> Text("Subtotal ${money(t.subtotal,data)}\nImpuesto ${money(t.tax,data)}\nTOTAL ${money(t.total,data)}",fontWeight=FontWeight.Bold,fontSize=20.sp)
                if(received!=null&&method=="efectivo") Text("Cambio ${money((received-t.total).coerceAtLeast(0),data)}")
            } ?: Text(totals.exceptionOrNull()?.message?:"Importes inválidos",color=MaterialTheme.colorScheme.error)
        }
            if(paymentError!=null) Text(paymentError,color=MaterialTheme.colorScheme.error)
    },confirmButton={Button(enabled=totals.isSuccess&&paymentError==null,onClick={
        vm.checkout(CheckoutRequest(op,lines,order,method,Decimal.money(discount),percent,Decimal.money(tip),received,customer.toLongOrNull(),waiter,table,note,kitchen));close()
    }){Text("Confirmar cobro")}},dismissButton={TextButton(onClick=close){Text("Volver")}})
}

@Composable fun KitchenPage(vm: PosViewModel,data: Snapshot) {
    val config by vm.device.collectAsState(); val remote by vm.remoteOrders.collectAsState()
    var filter by rememberSaveable{mutableStateOf("activas")}; var clock by remember{mutableStateOf(LocalDateTime.now())}
    LaunchedEffect(Unit){while(true){delay(30000);clock=LocalDateTime.now()}}
    val orders=if(config.mode=="principal") data.comandas else (0 until remote.length()).map { remote.getJSONObject(it).let{r-> Comanda(id=r.getLong("id"),waiter=r.optString("waiter"),tableName=r.optString("table_name"),note=r.optString("note"),items=r.getJSONArray("items").toString(),status=r.getString("status"),createdAt=r.getString("created_at"),revision=r.optLong("revision",1))} }
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
        PageTitle("Cocina y pedidos","Estados compartidos · cambios con control de revisión")
        LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) { items(listOf("activas")+STATUSES) { s -> FilterChip(filter==s,{filter=s},label={Text(if(s=="activas") "Activas" else STATUS_LABELS[STATUSES.indexOf(s)])}) } }
        val visible=orders.filter{if(filter=="activas")it.status in STATUSES.take(3) else it.status==filter}.sortedBy{it.id}
        if(visible.isEmpty()) EmptyMessage("Sin comandas en este estado.")
        LazyVerticalGrid(GridCells.Adaptive(280.dp),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            items(visible,key={it.id}) { order -> Panel {
                val age=runCatching{ChronoUnit.MINUTES.between(LocalDateTime.parse(order.createdAt.replace(' ','T')),clock).coerceAtLeast(0)}.getOrDefault(0)
                Text("#${order.id} · ${order.tableName.ifBlank{"Sin mesa"}}",fontWeight=FontWeight.Bold,fontSize=21.sp)
                Text("${order.waiter} · $age min",color=if(age>20)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(STATUS_LABELS[STATUSES.indexOf(order.status).coerceAtLeast(0)],color=MaterialTheme.colorScheme.primary)
                val list=org.json.JSONArray(order.items)
                for(i in 0 until list.length()){val item=list.getJSONObject(i);Text("${item.opt("qty")} × ${item.optString("name")}",fontWeight=FontWeight.SemiBold);if(item.optString("note").isNotBlank())Text(item.optString("note"))}
                if(order.note.isNotBlank())Text(order.note,style=MaterialTheme.typography.bodySmall)
                val next=when(order.status){"pendiente"->"en_preparacion";"en_preparacion"->"lista";"lista"->"entregada";else->null}
                if(next!=null)Button(onClick={if(config.mode=="principal")vm.perform{vm.repo.setStatus(vm.requireActor(),order.id,next,order.revision)}else vm.remoteStatus(order.id,next,order.revision)},modifier=Modifier.fillMaxWidth()){Text(STATUS_LABELS[STATUSES.indexOf(next)])}
            } }
        }
    }
}

@Composable fun TablesPage(vm:PosViewModel,data:Snapshot,form:(ActionForm)->Unit) {
    val device by vm.device.collectAsState();val remote by vm.remoteTables.collectAsState();val local=device.mode=="principal"
    val tables=if(local)data.tables else remote
    fun edit(table:DiningTable?=null){form(ActionForm(if(table==null)"Nueva mesa" else "Editar mesa",listOf(FormField("name","Nombre",table?.name?:""),FormField("seats","Asientos",(table?.seats?:4).toString()),FormField("active","Activa",(table?.active?:true).toString(),options=yesNo))){v->
        if(local)vm.repo.saveTable(vm.requireActor(),DiningTable(table?.id?:0,v.v("name"),v.v("seats").toInt(),v.v("active").toBoolean()))
        else{val r=JSONObject().put("action",if(table==null)"add_table" else "set_table").put("name",v.v("name")).put("seats",v.v("seats").toInt()).put("active",v.v("active").toBoolean());if(table!=null)r.put("id",table.id);vm.remote.request(vm.app.deviceStore.read(),r);vm.refreshRemote()}
    })}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
        PageTitle("Mesas","Asientos y actividad del restaurante",if(device.mode!="cocina")"Nueva mesa" else null){edit()}
        LazyVerticalGrid(GridCells.Adaptive(190.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            items(tables,key={it.id}){t->Panel{
                val count=data.comandas.count{it.tableName==t.name&&it.status in STATUSES.take(3)}
                Text(t.name,fontWeight=FontWeight.Bold,fontSize=22.sp);Text("${t.seats} asientos · ${if(t.active)"Activa" else "Inactiva"}")
                if(local)Text(if(count==0)"Sin pedidos activos" else "$count pedidos activos",color=if(count>0)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
                if(device.mode!="cocina")OutlinedButton(onClick={edit(t)}){Text("Editar")}
            }}
        }
    }
}
