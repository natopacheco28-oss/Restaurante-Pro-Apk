# Restaurant Pro Android — auditoría de migración

> **Actualización 2026-12-02:** este documento conserva la evidencia de la auditoría inicial.
> Ya existe implementación Android parcial y compilación debug exitosa; no es aún aceptación comercial.
> La suite original Windows completó con éxito en CI run `46929902340`.
> Consulta [estado actual de Android](../android/ESTADO.md) y [arquitectura](../android/ARQUITECTURA.md)
> para distinguir código escrito, compilación, emulador y pruebas físicas.

**Fecha:** 2026-12-02 · **Estado:** fase 1 en curso; no autorizada para producción.

## 1. Alcance y procedencia

Destino inicial: `natopacheco28-oss/Restaurante-Pro-Apk`, con un README y sin aplicación,
Gradle, AndroidManifest, pruebas ni workflows. No existe aquí un módulo Android previo
que se pueda declarar terminado. La rama de trabajo se conserva.

Referencia Windows: [Restaurant-Pro, commit c88ac12ed48dee2b1be521694e23f5bf637beacf](https://github.com/natopacheco28-oss/Restaurant-Pro/tree/c88ac12ed48dee2b1be521694e23f5bf637beacf).
La referencia se descargó sin cambiar de rama ni escribir en el repositorio Windows.
`source-lock.json` fija los SHA-256 de sus **205 archivos**. La copia de consulta
está ignorada en `.audit-source/windows`; no se distribuye dentro de Android.

### Qué se examinó y con qué profundidad

- Lectura de `README.md`, `database.py`, migraciones 1–10, los **12 servicios**,
  `comanda_server.py`, `menu_sync.py`, seguridad, configuración, respaldo,
  exportaciones, construcción del ticket y ESC/POS.
- Revisión focalizada de `bridge/controllers.py`: descuento porcentual, cobro,
  comanda posterior, `kitchen_sent`, edición de almacén, modelos, tema y registro.
- Navegación real QML, ventana principal y reportes; inventario estático de handlers
  del resto de QML/JS. **No equivale a revisar manualmente todas las ramas de cada pantalla.**
- Inventario AST de todos los Python, incluidas UI legada y pruebas; inventario
  de archivos de workflows, instalador y scripts en el manifiesto.
- Lectura de `PROTOCOLO_APK.md`, `CONEXION_MANUAL.md`, `SEGURIDAD_APK.md` y workflow Windows.
- Ejecución de migraciones reales sobre SQLite temporal y caracterización de servicios
  reales, sin reimplementar su lógica en el arnés.

El inventario contiene **1.554 funciones/métodos**, **426 funciones de prueba detectadas**
y **19 tablas de negocio**. No son métricas de cobertura ni 426 pruebas aprobadas.
`INVENTARIO_GENERADO.md`, `symbols.json`, `qml-bindings.json` y `schema-v10.json`
conservan el detalle verificable. El inventario de pruebas candidatas usa nombres
coincidentes de llamadas: puede tener falsos positivos y omisiones.

## 2. Conclusiones que cambian la migración

1. No basta portar una APK cliente: el ensamblado Android debe crear todos los
   servicios con una Room local y conectar el servidor a **esos mismos casos de uso**.
2. El esquema no termina en v2 como sugiere una sección del README; llega a **v10**.
   Deben conservarse proveedores, gastos, roles, autoría de comandas y puntos.
3. La navegación actual tiene Inicio, POS, Pedidos, Mesas, Productos, Categorías,
   Inventario, Clientes, Proveedores, Compras, Gastos, Empleados, Reportes,
   Estadísticas, Configuración, Respaldos y Ayuda. No reducirla a POS + cocina.
4. La documentación de tema claro/oscuro está desactualizada: `ThemeController`
   fuerza claro, `isDark` devuelve false. Android debe añadir ambos temas reales,
   no copiar el controlador sin efecto.
5. El protocolo tiene las **19 acciones** pedidas. Es TCP manual, JSON de una línea,
   protocolo anunciado 2, sin mDNS/broadcast. Cocina se sincroniza por **polling**,
   no mediante eventos push ni WebSockets.
6. El protocolo legado **no puede garantizar exactamente una creación** tras perder
   la respuesta: no lleva un identificador de operación reconocido por el servidor.
   No deduplicar por contenido (dos pedidos iguales pueden ser legítimos).
7. No hay tablas independientes de pagos, ajustes, imágenes, permisos ni auditoría
   general. Pagos están en `sales`; ajustes en JSON; imágenes en archivos; seguridad
   en archivos y `waiters`; notificaciones se calculan con supresiones en SQLite.
   La especificación Android amplía esos conceptos; no son entidades ya migradas.
8. La licencia Windows depende de HWID y de credenciales de fábrica incrustadas.
   No copiar ese flujo para obligar a Android a depender de una PC ni presentarlo
   como protección fuerte. Definir licencia comercial Android offline por separado.

## 3. Modelo de datos observado

Esquema completo, columnas, SQL, índices y relaciones en `schema-v10.json`, obtenido
**ejecutando** las migraciones, no mediante una expresión regular sobre el README.

| Tabla | Propósito / relaciones importantes |
|---|---|
| `categories` | Nombre único NOCASE; orden; borrar deja `products.category_id` NULL |
| `products` | Precio REAL ≥ 0; disponibilidad; imagen como ruta; nombre único NOCASE |
| `ingredients` | Stock, unidad, costo, mínimo, ideal, proveedor textual, aviso y tipo |
| `recipes` | PK compuesta producto/insumo; cantidad > 0; CASCADE de ambos padres |
| `cash_sessions` | Fondo, apertura/cierre, esperado, contado, diferencia, responsables |
| `sales` | Folio único; método/pago/cambio; importes; caja SET NULL; cliente; puntos instantáneos |
| `sale_items` | Instantánea nombre/precio/cantidad/nota; venta CASCADE; producto SET NULL |
| `movements` | Cantidad con signo, stock posterior, lote, venta, motivo, costo, usuario |
| `lots` | Cantidad restante, caducidad opcional, número, costo y proveedor; FK insumo |
| `shopping_lists` | Encabezado, nota, estado pendiente/comprada |
| `shopping_list_items` | Lista CASCADE; insumo SET NULL; cantidad, estimado, proveedor, checked |
| `alert_dismissals` | Clave única de alerta, condición, atendida/pospuesta hasta |
| `comandas` | Folio único; items JSON; estado con CHECK; cliente/mesero/cocina; creador id/rol |
| `dining_tables` | Nombre único NOCASE, asientos, activa; comanda guarda nombre textual |
| `customers` | Nombre, teléfono normalizado, notas, activo, puntos y ganado total |
| `customer_points` | Historial de deltas, saldo, concepto, cliente CASCADE, venta SET NULL |
| `waiters` | IDs AUTOINCREMENT, nombre, rol, activo y PIN salado; nunca reutilizar IDs |
| `suppliers` | Catálogo independiente, contacto, teléfono, email, categoría y activo |
| `expenses` | Concepto, fecha, categoría, importe > 0, método, proveedor SET NULL |

- v1: catálogo, recetas, caja, ventas, partidas y movimientos.
- v2: lotes, columnas kardex/insumos, compras y supresiones.
- v3: tipo de insumo y comandas; v4: mesas; v5: clientes/puntos.
- v6: personal y mesero; v7: rol; v8: actor de cocina; v9: autor de creación.
- v10: proveedores, siembra desde proveedor textual y gastos.

`Database.connect`: `foreign_keys=ON`, WAL, `synchronous=NORMAL`, RLock sobre una
conexión. `transaction`: `BEGIN IMMEDIATE`/COMMIT/ROLLBACK. Las migraciones incluyen
su BEGIN/COMMIT dentro de `executescript` y aumentan `user_version` por versión.
La versión Room futura tendrá **su propia numeración**, sin fingir compatibilidad
binaria con una base Windows ni usar `fallbackToDestructiveMigration`.

## 4. Reglas de negocio leídas en implementación

### Catálogo

Nombres recortados obligatorios y únicos sin distinguir caso; precio no negativo,
redondeado a dos decimales. Receta opcional con cantidades positivas a cuatro
decimales; insumos duplicados de una receta se ignoran; sustitución transaccional.
Borrar producto conserva la instantánea en ventas. Disponibilidad filtra el menú.
Los límites de NaN/infinito requieren reforzarse en Android.

### Caja, carrito y cocina

Caja abierta obligatoria; no abrir otra desde el flujo normal; fondo ≥ 0. Cierre
actual exige contado > 0 (no permite un conteo cero). Esperado = fondo + total de
ventas en efectivo; no descuenta automáticamente los gastos del módulo administrativo.

Subtotal = redondeo de suma(precio × cantidad); descuento por importe; porcentaje
se convierte en el puente, no en `SalesService`. Descuento ≤ subtotal; impuesto
sobre subtotal menos descuento; total = base + impuesto + propina. Efectivo
insuficiente se rechaza. `paid=None` equivale al total. Venta + partidas + consumo
por receta se guardan dentro de una transacción. Los puntos **no**, pese al comentario.

`checkout_with_comanda` cobra primero y crea la comanda después; si cocina falla,
la venta sigue cobrada y responde `comanda_error`. `kitchen_sent` evita reenviar
las partidas enviadas antes mediante F2, pero vive en el carrito en memoria.
No hay relación FK venta–comanda; el folio pagado se anota en texto.

### Inventario: cinco vistas obligatorias

- Insumos: stock solo mediante movimientos; alta con stock positivo crea entrada/lote.
- Kardex: entrada, salida, merma, venta y ajuste. Merma/desperdicio comparten tipo.
  No hay API de edición de movimientos, pero **borrar insumo borra su kardex por CASCADE**.
- Lotes: FEFO por caducidad ascendente; sin caducidad al final, luego ID. Entrada
  rechaza caducidad anterior a hoy. Salida/merma manual rechaza stock negativo;
  **consumo por venta sí permite negativo** y faltante sin lote.
- Ajuste: cantidad es el stock objetivo, no delta. Si baja consume FEFO, si sube
  crea lote; registra un movimiento de ajuste. Cantidades a tres decimales.
- Caducidad: aviso propio > 0 o global 7 días. El cálculo actual usa `julianday('now')`
  con truncamiento; verificar límites de medianoche y zona horaria en la adaptación.
- Sin movimiento: con stock > 0, última salida/merma/venta fuera de ventana, o
  primera entrada antigua si nunca salió; valor = stock × costo; 30 días por defecto.
- Compras sugeridas: si agotado o bajo mínimo, objetivo = ideal o mínimo × 2 o 1;
  cantidad = máximo(objetivo − stock, 0), con mínimo sugerido 1. Estimado cantidad × costo.
  Conversión transaccional a entradas y estado comprada; omite filas sin insumo/cantidad.
  **No filtra por `checked` en la conversión**, pese a existir la casilla de UI.

### Clientes, personal y administración

Teléfono: solo dígitos, mínimo 7 si existe. Nombre de cliente mínimo 2 caracteres.
Registro reutiliza primero teléfono y luego nombre NOCASE y reactiva; no significa
que dos personas con igual nombre siempre sean la misma. Puntos = piso(total / compra
por punto) cuando se activa fidelidad; valor monetario independiente y configurable.
Ajuste manual no permite saldo negativo. Borrar cliente desliga ventas y comandas,
no borra contabilidad; sí elimina su historial de puntos.

Personal: nombre ≥ 2, comparación normalizada sin acentos/caso, PIN opcional 4–6
dígitos; roles mesero/cocina. Restablecer solo borra comandas `created_by_id` propias.
Eliminar además limpia referencias mesero/cocina ajenas, conserva textos y ventas.
Cambiar estado no otorga propiedad a cocina. Las pre-v9 sin creador se conservan.

Proveedores: nombre ≥ 2, email opcional validado, nombre único; renombrar actualiza
proveedor textual de insumos. Gastos: concepto ≥ 2, monto > 0, fecha ISO real, método
válido, proveedor existente. Estadísticas agregan ventas y almacén por rangos inclusivos;
reportes y dashboard adicionales se arman también en el puente, no solo `StatsService`.

### Notificaciones, respaldo y mantenimiento

Alertas de agotado/bajo, vencido/próximo y estancado. Atendida suprime condición igual;
cambia condición → reaparece; posponer 60 min por defecto. Orden de gravedad explícito.
Timer Qt en escritorio; mantenimiento periódico Android no debe prometer puntualidad exacta.

Respaldo original: `copy2` del `.db`, retención 10 y copia previa a restaurar; validación
limitada a lectura de `schema_version`. No incluye imágenes, ajustes ni secretos en el
mismo paquete y no usa la API SQLite backup. No portarlo literalmente.
Reinicio operativo/fábrica son destructivos y distintos; requieren flujos confirmados
y respaldos. Fábrica no reinicia `sqlite_sequence`; conserva licencia Windows.

Ticket: 32/48 caracteres, realineado, nombre/teléfono, folio, fecha, pedido, mesero,
cliente, partidas/notas, subtotal/descuento/impuesto/propina/total/pago/cambio, puntos
y pie. El encabezado real no imprime todos los datos fiscales/eslogan del ejemplo README.
ESC/POS usa CP437, raster, alimentación, corte y cajón opcionales; Windows RAW/QPrinter
no son transportes disponibles para Android. Validar acentos y tabla de códigos por modelo.

## 5. Defectos y bloqueos

| ID | Severidad | Evidencia | Tratamiento Android requerido (todavía pendiente) |
|---|---|---|---|
| AUD-01 | Crítica operativa | `ComandaServer.handle(new_comanda)` ignora operation_id; xfail reproducido | Extensión negociada con idempotencia durable; sin reintento automático inseguro en legado |
| AUD-02 | Crítica contable | `SalesService.checkout` sale del `with transaction` antes de award_for_sale; xfail | Una transacción para venta, receta, lotes, kardex, puntos y recibo de operación |
| AUD-03 | Crítica datos | `BackupManager.backup_now` copia `.db` sin WAL; xfail sobre base abierta | Snapshot consistente y archivo con manifiesto/hash, imágenes/ajustes; restaurar en staging |
| AUD-04 | Alta seguridad | ID/rol declarados no prueban login; `set_status` sin ACL; xfail | Adaptador legado aislado y advertido; sesiones auténticas en extensión negociada |
| AUD-05 | Alta concurrencia | `create_comanda` consulta MAX(id) después del COMMIT; xfail con barrera | Capturar rowid del INSERT dentro de la misma transacción |
| AUD-06 | Alta transporte | `_serve_client` acumula hasta newline antes de comprobar tamaño; `line` sin inicializar al EOF | Límite durante lectura, timeout, validación objeto/UTF-8, trabajadores limitados |
| AUD-07 | Alta operación | `_fit_menu` agrega compact después de medir; categorías/mesas/personal sin límite global | Medir UTF-8 final incluido newline en TODAS las respuestas; no truncar snapshots |
| AUD-08 | Alta recuperación | Comanda pagada posterior al cobro sin vínculo durable; fallo solo avisado | Venta + outbox de cocina transaccionales; entrega idempotente, estado visible |
| AUD-09 | Alta inventario | Stock leído antes de transacción en movimiento; compras comprueban estado fuera | Leer/validar/escribir bajo transacción; probar concurrencia y revisión esperada |
| ENV-01 | Bloquea suite original | Falta `libGL.so.1` en este sandbox; 5 errores de colección | Ejecutar en entorno Qt completo; conservar log, no declarar Windows validado |
| ENV-02 | Bloquea build local Android | No hay Java/Gradle/SDK/emulador; hosts Google/Maven/Gradle fuera de allowlist | Preparar CI Android en fase 10 y verificarlo; no fabricar APK/artifacts |
| COMP-01 | Bloquea certificación APK | No hay fuentes/binaries APK mesero/cocina en la referencia auditada | Conseguir versiones concretas y ejecutar matriz cruzada real en fase 7/9 |

Los AUD-01…05 están expresados como `xfail(strict=True)` en **caracterización Windows**.
Un xfail NO es aprobación de un requisito: prueba que la garantía deseada no existe
en esa referencia. Android no debe heredar esos xfail ni permitirlos en su gate de venta.
AUD-06…09 son hallazgos de inspección, todavía sin reproducción automatizada aquí.
No se ha arreglado ni modificado la versión Windows: cualquier corrección allí sería
un trabajo separado, expresamente autorizado y con sus propias pruebas.

## 6. Resultados ejecutados y límites

Ver [PRUEBAS.md](PRUEBAS.md) y `evidencia/`.

- Verificación SHA-256 de los 205 archivos: correcta.
- Migraciones 1→10 y repetición sobre SQLite temporal: correctas; integridad `ok`,
  `foreign_key_check` vacío; no prueba aún todas las rutas de actualización con datos históricos.
- Caracterización propia: **33 aprobadas, 5 xfail estrictos**.
- Suite original: **bloqueada en colección**, salida 2; no se ejecutaron sus tests.
- TCP: pruebas reales **IPv4 loopback Linux** para framing/ping/JSON inválido;
  no Wi-Fi, Android ni APK reales. El corpus de 19 acciones usa el dispatcher real,
  no transporta las 19 por una APK.
- Impresión: solo bytes ESC/POS; no envío ni salida física.
- Android: no compilado, instalado, emulado ni probado; sin interfaz implementada.

## 7. Puerta de salida de fase 1

La auditoría entrega una línea base ejecutable, **no está cerrada como exhaustiva**.
Antes de autorizar implementación:

- [x] Fijar fuente y preservar Windows; inventario de archivos/símbolos/esquema.
- [x] Leer implementación de cada servicio, contrato TCP y diferencias con README.
- [x] Matriz inicial de equivalencia y pruebas de caracterización de riesgos críticos.
- [ ] Completar revisión semántica de cada pantalla/controlador, especialmente
      dashboard/reportes/exportaciones y UI legada frente a rutas activas.
- [ ] Ejecutar suite original completa en entorno con dependencias nativas Qt.
- [ ] Completar casos límite y pruebas de reproducción AUD-06…09.
- [ ] Cerrar decisiones de compatibilidad/seguridad y política de stock negativo,
      casillas de compras y borrado de kardex sin perder propósito comercial.
- [ ] Obtener e identificar las APK existentes para una certificación reproducible.

Fases 2–11 **pendientes**. No se creó una carcasa con botones ficticios ni módulos
vacíos para aparentar cumplimiento. La próxima fase debe tomar esta evidencia como
contrato y mantener en la matriz el estado real, sin convertir planes en funciones terminadas.
