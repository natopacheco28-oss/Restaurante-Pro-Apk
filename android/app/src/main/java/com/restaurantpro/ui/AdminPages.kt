package com.restaurantpro.ui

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
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable fun CatalogAdminPage(type:String,vm:PosViewModel,data:Snapshot,form:(ActionForm)->Unit) {
    var search by rememberSaveable(type){mutableStateOf("")};var photoTarget by remember{mutableStateOf<Product?>(null)}
    val photo=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){ uri:Uri? -> val p=photoTarget;if(uri!=null&&p!=null)vm.perform{val name=vm.app.images.import(uri);vm.repo.saveProduct(vm.requireActor(),p.copy(image=name))} }
    fun confirmDelete(kind:String,id:Long,name:String){form(ActionForm("Eliminar $name",listOf(FormField("confirm","Escribe ELIMINAR")),"Se conservarán los registros contables. Esta acción no se puede deshacer."){v->require(v.v("confirm")=="ELIMINAR");vm.repo.delete(vm.requireActor(),kind,id)})}
    fun editProduct(p:Product?=null){form(ActionForm(if(p==null)"Nuevo producto" else "Editar producto",listOf(
        FormField("name","Nombre",p?.name?:""),FormField("price","Precio",Decimal.display(p?.price?:0)),
        FormField("category","Categoría",p?.categoryId?.toString()?:"",options=listOf("" to "Sin categoría")+data.categories.map{it.id.toString() to it.name}),
        FormField("available","Disponible",(p?.available?:true).toString(),options=yesNo))){v->vm.repo.saveProduct(vm.requireActor(),Product(p?.id?:0,v.v("name"),Decimal.money(v.v("price")),v.v("category").toLongOrNull(),p?.image?:"",v.v("available").toBoolean()))})}
    fun editCategory(c:Category?=null){form(ActionForm("Categoría",listOf(FormField("name","Nombre",c?.name?:""),FormField("sort","Orden",(c?.sort?:0).toString()))){v->vm.repo.saveCategory(vm.requireActor(),Category(c?.id?:0,v.v("name"),v.v("sort").toInt()))})}
    fun editCustomer(c:Customer?=null){form(ActionForm("Cliente",listOf(FormField("name","Nombre",c?.name?:""),FormField("phone","Teléfono",c?.phone?:""),FormField("notes","Notas",c?.notes?:""),FormField("active","Activo",(c?.active?:true).toString(),options=yesNo))){v->vm.repo.saveCustomer(vm.requireActor(),Customer(c?.id?:0,v.v("name"),v.v("phone"),v.v("notes"),active=v.v("active").toBoolean()))})}
    fun editStaff(s:Staff?=null){form(ActionForm("Personal",listOf(FormField("name","Nombre",s?.name?:""),FormField("role","Rol",s?.role?:"mesero",options=listOf("mesero" to "Mesero","cocina" to "Cocina")),FormField("pin","PIN nuevo (vacío conserva; - elimina)",secret=true),FormField("active","Activo",(s?.active?:true).toString(),options=yesNo))){v->
        val pin=v.v("pin").let{if(it=="-")"" else if(it.isBlank()&&s!=null)null else it}
        vm.repo.saveStaff(vm.requireActor(),Staff(s?.id?:0,v.v("name"),"",v.v("role"),s?.pinHash?:"",v.v("active").toBoolean()),pin)
    })}
    fun editSupplier(s:Supplier?=null){form(ActionForm("Proveedor",listOf(FormField("name","Nombre",s?.name?:""),FormField("contact","Contacto",s?.contact?:""),FormField("phone","Teléfono",s?.phone?:""),FormField("email","Correo",s?.email?:""),FormField("category","Categoría",s?.category?:""),FormField("notes","Notas",s?.notes?:""))){v->vm.repo.saveSupplier(vm.requireActor(),Supplier(s?.id?:0,v.v("name"),v.v("contact"),v.v("phone"),v.v("email"),v.v("category"),v.v("notes")))})}
    fun editExpense(e:Expense?=null){form(ActionForm("Gasto",listOf(FormField("concept","Concepto",e?.concept?:""),FormField("amount","Importe",Decimal.display(e?.amount?:0)),FormField("date","Fecha AAAA-MM-DD",e?.date?:LocalDate.now().toString()),FormField("category","Categoría",e?.category?:"Otros"),FormField("method","Método",e?.method?:"efectivo",options=PAYMENT_METHODS.map{it to it}),FormField("supplier","Proveedor",e?.supplierId?.toString()?:"",options=listOf("" to "Sin proveedor")+data.suppliers.map{it.id.toString() to it.name}),FormField("notes","Notas",e?.notes?:""))){v->vm.repo.saveExpense(vm.requireActor(),Expense(e?.id?:0,v.v("concept"),Decimal.money(v.v("amount")),v.v("category"),v.v("method"),v.v("date"),v.v("supplier").toLongOrNull(),v.v("notes")))})}
    fun create(){when(type){"productos"->editProduct();"categorias"->editCategory();"clientes"->editCustomer();"personal"->editStaff();"proveedores"->editSupplier();"gastos"->editExpense()}}
    val title=destinations.find{it.route==type}?.title?:type
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
        PageTitle(title,"Administración local · cambios guardados inmediatamente","Nuevo"){create()}
        OutlinedTextField(search,{search=it},label={Text("Buscar en $title")},modifier=Modifier.fillMaxWidth(),singleLine=true)
        LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
            when(type){
                "productos"->items(data.products.filter{it.name.contains(search,true)},key={it.id}){p->Panel{
                    RecordRow(p.name,"${data.categories.find{it.id==p.categoryId}?.name?:"Sin categoría"} · ${if(p.available)"Disponible" else "No disponible"}",money(p.price,data)){editProduct(p)}
                    Row(Modifier.horizontalScroll(rememberScrollState())){
                        TextButton(onClick={editProduct(p)}){Text("Editar")};TextButton(onClick={photoTarget=p;photo.launch("image/*")}){Text("Foto")}
                        TextButton(onClick={vm.perform(""){val recipe=vm.repo.dao.recipe(p.id);val initial=recipe.joinToString("\n"){"${it.ingredientId}=${Decimal.qty(it.quantity)}"}
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main){form(ActionForm("Receta de ${p.name}",listOf(FormField("recipe","Una línea: ID=cantidad",initial)),data.ingredients.joinToString("\n"){"${it.id}: ${it.name} (${it.unit})"}){v->
                                val rows=v.v("recipe").lines().filter{it.isNotBlank()}.map{line->val parts=line.split('=');require(parts.size==2){"Usa ID=cantidad por línea."};Recipe(p.id,parts[0].trim().toLong(),Decimal.quantity(parts[1]))};vm.repo.saveProduct(vm.requireActor(),p,rows)
                            })}
                        }}){Text("Receta")}
                        TextButton(onClick={confirmDelete("product",p.id,p.name)}){Text("Eliminar")}
                    }
                }}
                "categorias"->items(data.categories.filter{it.name.contains(search,true)}){c->Panel{RecordRow(c.name,"Orden ${c.sort}","${data.products.count{it.categoryId==c.id}} productos"){editCategory(c)};Row{TextButton(onClick={editCategory(c)}){Text("Editar")};TextButton(onClick={confirmDelete("category",c.id,c.name)}){Text("Eliminar")}}}}
                "clientes"->items(data.customers.filter{it.name.contains(search,true)||it.phone.contains(search)}){c->Panel{
                    RecordRow(c.name,"${c.phone} · ${c.notes}","${c.points} pts"){editCustomer(c)}
                    Text("Valor: ${money(c.points*(data.settings?.pointValue?:100),data)} · ${if(c.active)"Activo" else "Inactivo"}")
                    Row{TextButton(onClick={editCustomer(c)}){Text("Editar")};TextButton(onClick={form(ActionForm("Puntos de ${c.name}",listOf(FormField("delta","Ajuste de puntos (+/-)","0"),FormField("reason","Motivo")),data.points.filter{it.customerId==c.id}.asReversed().take(30).joinToString("\n"){"${it.createdAt}: ${it.delta} → ${it.balance} · ${it.concept}"}){v->vm.repo.adjustPoints(vm.requireActor(),c.id,v.v("delta").toLong(),v.v("reason"))})}){Text("Puntos / historial")};TextButton(onClick={confirmDelete("customer",c.id,c.name)}){Text("Eliminar")}}
                    val history=data.sales.filter{it.customerId==c.id};Text("${history.size} compras · ${money(history.sumOf{it.total},data)}",style=MaterialTheme.typography.bodySmall)
                }}
                "personal"->items(data.staff.filter{it.name.contains(search,true)}){s->Panel{RecordRow(s.name,"${s.role} · ${if(s.active)"Activo" else "Inactivo"}",if(s.pinHash.isBlank())"Sin PIN" else "PIN configurado"){editStaff(s)}
                    Row{TextButton(onClick={editStaff(s)}){Text("Editar")};TextButton(onClick={form(ActionForm("Restablecer datos de ${s.name}",listOf(FormField("confirm","Escribe RESTABLECER")),"Borra solo sus comandas propias; conserva cuenta, ventas y datos ajenos."){v->require(v.v("confirm")=="RESTABLECER");vm.repo.resetUserData(vm.requireActor(),s.id,s.role)})}){Text("Restablecer")};TextButton(onClick={confirmDelete("staff",s.id,s.name)}){Text("Eliminar")}}
                }}
                "proveedores"->items(data.suppliers.filter{it.name.contains(search,true)||it.contact.contains(search,true)}){s->Panel{RecordRow(s.name,"${s.contact} · ${s.phone}\n${s.email}"){editSupplier(s)};Row{TextButton(onClick={editSupplier(s)}){Text("Editar")};TextButton(onClick={confirmDelete("supplier",s.id,s.name)}){Text("Eliminar")}}}}
                "gastos"->items(data.expenses.filter{it.concept.contains(search,true)}.sortedByDescending{it.date}){e->Panel{RecordRow(e.concept,"${e.date} · ${e.category} · ${e.method}",money(e.amount,data)){editExpense(e)};Row{TextButton(onClick={editExpense(e)}){Text("Editar")};TextButton(onClick={confirmDelete("expense",e.id,e.concept)}){Text("Eliminar")}}}}
                else -> Unit
            }
        }
    }
}

@Composable fun InventoryPage(vm:PosViewModel,data:Snapshot,form:(ActionForm)->Unit) {
    var tab by rememberSaveable{mutableStateOf("Insumos")};var search by rememberSaveable{mutableStateOf("")}
    var movementType by rememberSaveable{mutableStateOf("")};var from by rememberSaveable{mutableStateOf("")};var to by rememberSaveable{mutableStateOf("")}
    val today=LocalDate.now()
    fun ingredient(ing:Ingredient?=null){form(ActionForm("Insumo",listOf(FormField("name","Nombre",ing?.name?:""),FormField("unit","Unidad",ing?.unit?:"pza"),FormField("minimum","Stock mínimo",Decimal.qty(ing?.minimum?:0)),FormField("ideal","Stock ideal",Decimal.qty(ing?.ideal?:0)),FormField("cost","Costo por unidad",Decimal.display(ing?.cost?:0)),FormField("supplier","Proveedor",ing?.supplier?:""),FormField("warning","Aviso caducidad días (0 global)",(ing?.warningDays?:0).toString()),FormField("kind","Tipo",ing?.kind?:""))){v->vm.repo.saveIngredient(vm.requireActor(),Ingredient(ing?.id?:0,v.v("name"),v.v("unit"),minimum=Decimal.quantity(v.v("minimum")),ideal=Decimal.quantity(v.v("ideal")),cost=Decimal.money(v.v("cost")),supplier=v.v("supplier"),warningDays=v.v("warning").toInt(),kind=v.v("kind")))})}
    fun movement(ing:Ingredient,lot:Lot?=null){form(ActionForm("Movimiento · ${ing.name}",listOf(FormField("type","Tipo",if(lot==null)"entrada" else "merma",options=(if(lot==null)listOf("entrada","salida","merma","ajuste")else listOf("merma","salida")).map{it to it}),FormField("qty","Cantidad (ajuste = stock objetivo)",if(lot==null)"1" else  Decimal.qty(lot.quantity)),FormField("cost","Costo unitario",Decimal.display(lot?.cost?:ing.cost)),FormField("expiration","Caducidad entrada AAAA-MM-DD (opcional)"),FormField("lot","Número de lote",lot?.number?:""),FormField("reason","Motivo")),"Se registra en kardex sin editar movimientos anteriores."){v->vm.repo.movement(vm.requireActor(),ing.id,v.v("type"),Decimal.quantity(v.v("qty")),v.v("reason"),Decimal.money(v.v("cost")),v.v("expiration").ifBlank{null},v.v("lot"),lot?.id)})}
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        PageTitle("Almacén","Existencias, trazabilidad y reposición","Nuevo insumo"){ingredient()}
        LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf("Insumos","Kardex","Por caducar","Sin movimiento","Compras")){t->FilterChip(tab==t,{tab=t},label={Text(t)})}}
        if(tab=="Compras")PurchasesPage(vm,data,form) else {
            OutlinedTextField(search,{search=it},label={Text("Buscar insumo, proveedor o motivo")},modifier=Modifier.fillMaxWidth())
            if(tab=="Kardex"){
                Choice("Movimiento",movementType,listOf("" to "Todos")+listOf("entrada","salida","merma","ajuste","venta").map{it to it}){movementType=it}
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(from,{from=it},label={Text("Desde AAAA-MM-DD")},modifier=Modifier.weight(1f));OutlinedTextField(to,{to=it},label={Text("Hasta AAAA-MM-DD")},modifier=Modifier.weight(1f))}
            }
            LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){
                when(tab){
                    "Insumos"->items(data.ingredients.filter{it.name.contains(search,true)||it.supplier.contains(search,true)}){ing->Panel{
                        RecordRow(ing.name,"${ing.kind} · ${ing.supplier}\nMínimo ${Decimal.qty(ing.minimum)} · Ideal ${Decimal.qty(ing.ideal)}", "${Decimal.qty(ing.stock)} ${ing.unit}")
                        Text(if(ing.stock<=0)"AGOTADO" else  if(ing.minimum>0&&ing.stock<=ing.minimum)"STOCK BAJO" else "NORMAL",color=if(ing.stock<=ing.minimum)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                        Row{OutlinedButton(onClick={movement(ing)}){Text("Movimiento")};TextButton(onClick={ingredient(ing)}){Text("Editar")}}
                    }}
                    "Kardex"->items(data.movements.filter{m->(movementType.isBlank()||m.type==movementType)&&(from.isBlank()||m.createdAt.take(10)>=from)&&(to.isBlank()||m.createdAt.take(10)<=to)&&(m.reason.contains(search,true)||data.ingredients.find{it.id==m.ingredientId}?.name?.contains(search,true)==true)}.asReversed()){m->RecordRow(data.ingredients.find{it.id==m.ingredientId}?.name?:"Insumo ${m.ingredientId}","${m.createdAt} · ${m.type} · ${m.reason}\n${m.user} · Lote ${data.lots.find{it.id==m.lotId}?.number?:"—"} · saldo ${Decimal.qty(m.stockAfter)}",Decimal.qty(m.quantity))}
                    "Por caducar"->items(data.lots.filter{it.quantity>0&&it.expiration!=null&&(data.ingredients.find{i->i.id==it.ingredientId}?.name?.contains(search,true)==true)}.sortedBy{it.expiration}){lot->val ing=data.ingredients.find{it.id==lot.ingredientId};val days=ChronoUnit.DAYS.between(today,LocalDate.parse(lot.expiration));Panel{
                        Text(ing?.name?:"Insumo",fontWeight=FontWeight.Bold);Text("Lote ${lot.number} · ${Decimal.qty(lot.quantity)} ${ing?.unit}")
                        Text("${lot.expiration} · ${if(days<0)"Vencido hace ${-days} días" else "Faltan $days días"}",color=if(days<0)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        if(ing!=null)OutlinedButton(onClick={movement(ing,lot)}){Text("Salida / merma de este lote")}
                    }}
                    "Sin movimiento"->items(data.ingredients.filter{ing->ing.stock>0&&ing.name.contains(search,true)&&run{
                        val moves=data.movements.filter{it.ingredientId==ing.id};val anchor=moves.filter{it.type in setOf("salida","merma","venta")}.maxOfOrNull{it.createdAt}?:moves.minOfOrNull{it.createdAt}
                        anchor!=null&&ChronoUnit.DAYS.between(LocalDate.parse(anchor.take(10)),today)>=(data.settings?.staleDays?:30)
                    }}){ing->RecordRow(ing.name,"${Decimal.qty(ing.stock)} ${ing.unit} · Revisa promoción, especial del día o merma",money(Decimal.line(ing.cost,ing.stock),data))}
                    else -> Unit
                }
            }
        }
    }
}

@Composable fun PurchasesPage(vm:PosViewModel,data:Snapshot,form:(ActionForm)->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        PageTitle("Compras","Recibir convierte partidas seleccionadas en entradas reales","Sugerir reposición"){vm.perform{vm.repo.suggestedPurchase(vm.requireActor())}}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)){
            items(data.purchases.asReversed()){p->Panel{
                Text("Compra #${p.id} · ${p.status}",fontWeight=FontWeight.Bold,fontSize=20.sp);Text(p.createdAt)
                data.purchaseItems.filter{it.purchaseId==p.id}.forEach{item->Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                    Checkbox(item.checked,{checked->vm.perform{vm.repo.savePurchaseItem(vm.requireActor(),item.copy(checked=checked))}},enabled=p.status=="pendiente")
                    Text("${item.name} · ${Decimal.qty(item.quantity)} · ${money(Decimal.line(item.cost,item.quantity),data)}\n${item.supplier}",Modifier.weight(1f))
                    if(p.status=="pendiente")TextButton(onClick={form(ActionForm("Editar compra",listOf(FormField("qty","Cantidad",Decimal.qty(item.quantity)),FormField("cost","Costo unitario",Decimal.display(item.cost)),FormField("supplier","Proveedor",item.supplier))){v->vm.repo.savePurchaseItem(vm.requireActor(),item.copy(quantity=Decimal.quantity(v.v("qty")),cost=Decimal.money(v.v("cost")),supplier=v.v("supplier")))})}){Text("Editar")}
                }}
                if(p.status=="pendiente")Button(onClick={form(ActionForm("Recibir compra #${p.id}",listOf(FormField("confirm","Escribe RECIBIR")),"Las partidas seleccionadas se registrarán en inventario. No se puede repetir esta recepción."){v->require(v.v("confirm")=="RECIBIR");vm.repo.receivePurchase(vm.requireActor(),p.id)})}){Text("Recibir seleccionados")}
            }}
        }
    }
}

@Composable fun CashPage(vm:PosViewModel,data:Snapshot,form:(ActionForm)->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        PageTitle("Caja e historial","Cada cobro tiene un recibo persistente contra duplicados")
        Panel(Modifier.fillMaxWidth()){
            val cash=data.cash
            Text(if(cash==null)"Caja cerrada" else "Caja #${cash.id} abierta",fontSize=22.sp,fontWeight=FontWeight.Bold)
            if(cash!=null){val sales=data.sales.filter{it.sessionId==cash.id};Text("Fondo ${money(cash.initialFund,data)}");PAYMENT_METHODS.forEach{m->Text("$m: ${money(sales.filter{it.method==m}.sumOf{it.total},data)}")};Text("Esperado efectivo: ${money(cash.initialFund+sales.filter{it.method=="efectivo"}.sumOf{it.total},data)}")}
            Button(onClick={if(cash==null)form(ActionForm("Abrir caja",listOf(FormField("fund","Fondo inicial","0"))){v->vm.repo.openCash(vm.requireActor(),Decimal.money(v.v("fund")))}) else form(ActionForm("Corte de caja",listOf(FormField("counted","Efectivo contado","0"),FormField("note","Nota de cierre")),"Los gastos administrativos no se restan automáticamente del efectivo esperado."){v->vm.repo.closeCash(vm.requireActor(),Decimal.money(v.v("counted")),v.v("note"))})}){Text(if(cash==null)"Abrir caja" else "Cerrar y calcular diferencia")}
        }
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(data.sales.asReversed(),key={it.id}){sale->RecordRow("Ticket #${sale.id}","${sale.createdAt} · ${sale.method} · ${sale.customerName}",money(sale.total,data)){vm.preview(sale)}}}
    }
}
