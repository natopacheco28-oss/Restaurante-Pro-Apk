# Matriz de equivalencia Windows → Android

Referencia fija: `c88ac12ed48dee2b1be521694e23f5bf637beacf`.
Rutas `core/`, `bridge/`, `qml/`, `printing/` relativas a `app/` de esa referencia.
El inventario complementario `INVENTARIO_GENERADO.md` enlaza operaciones con líneas
exactas; `symbols.json` incluye funciones privadas, llamadas y validaciones.

**Todos los módulos Android están pendientes**, no parcialmente implementados.
Una adaptación en esta tabla es un requisito, no código entregado.

Pruebas: **C:** nombre en `tests/audit/test_reference.py`, ejecutado sobre Windows;
**O:** archivo de pruebas original, inventariado pero suite completa bloqueada;
**A:** ID de aceptación futura Android, NO implementada/ejecutada.

| Funcionalidad Windows / requisito | Implementación original | Adaptación Android requerida | Estado Android | Prueba correspondiente |
|---|---|---|---|---|
| Base local, FK, WAL, transacciones | `core/database.py` | Room privada; transacciones compartidas por casos de uso | Pendiente | C: `test_schema_migrations_repeatable`; A: DB-01 corte durante escritura |
| Migraciones incrementales 1–10 | `core/migrations.py` | Esquema Room propio, exportado; migraciones sin destrucción | Pendiente | O: `test_database.py`; A: DB-02 cada versión con datos |
| Bienvenida/configuración desde cero | `ui/first_run.py`, arranque `application.py` | Wizard persistente, admin, moneda/impuesto, productos, mesas, impresora, modo/red | Pendiente | A: SETUP-01 instalación limpia y muerte de proceso en cada paso |
| Navegación y pantalla Inicio | `qml/components/navigation.js`, `DashboardPage.qml`, `bridge/controllers.py` | Shell adaptativo Compose con permisos; dashboard real local | Pendiente | A: UI-01 teléfono/tableta, rotación, proceso restaurado |
| Grilla, fotos, categorías, búsqueda | `PosPage.qml`, `PosController`, `CatalogService.list_products` | Catálogo Flow, caché de imágenes internas, grilla adaptable | Pendiente | O: `test_bridge.py`; A: POS-01 catálogo y búsqueda |
| Carrito, cantidades y notas | `PosController.add_to_cart/change_quantity/set_note/remove_row/clear_cart` | Estado ViewModel; borrador durable según sesión; edición táctil | Pendiente | O: `test_bridge.py`; A: POS-02 restaurar carrito sin duplicar |
| Comanda manual y extras de texto/precio | `PosController.add_comanda`, `ManualComandaDialog.qml` | Partida manual autorizada y auditable; no inventar catálogo de modificadores legado | Pendiente | O: `test_cobro_comanda.py`; A: POS-03 extras/notas |
| Descuento importe / porcentaje | `PosController.checkout`, `SalesService.checkout` | Caso de uso monetario único, límites y redondeo explícitos | Pendiente | C: `test_checkout_calculation_and_cash_cut`; A: MONEY-01 vectores decimales |
| Impuestos y propinas | `SalesService.checkout`, `ticket.*` | Instantánea de tasa/regla al vender; cálculo idéntico documentado | Pendiente | C: `test_checkout_calculation_and_cash_cut`; A: MONEY-02 límites |
| Mesa / llevar / domicilio | `ORDER_TYPES`, `ChargeDialog.qml`, `ComandaDialog.qml` | Flujo de pedido con cliente/mesa/mesero y permisos | Pendiente | C: contratos de comandas; A: POS-04 tres tipos |
| Efectivo, tarjeta, transferencia y cambio | `PAYMENT_METHODS`, `SalesService.checkout` | Registro local real; terminal bancaria no implícita | Pendiente | C: `test_checkout_calculation_and_cash_cut`; A: PAY-01 pago insuficiente |
| Venta, receta, lotes y kardex atómicos | `SalesService.checkout`, `consume_for_sale` | Una `withTransaction`; folio y recibo idempotente bajo la misma transacción | Pendiente | C: `test_sale_inventory_rollback`; A: SALE-01 fallos en cada escritura |
| Cobro + llegada a cocina sin repetir F2 | `PosController.checkout_with_comanda`, `kitchen_sent` | Outbox durable ligada a venta/partidas; error recuperable visible | Pendiente | O: `test_cobro_comanda.py`; A: SALE-02 pérdida de respuesta/reinicio |
| Apertura y corte de caja | `SalesService.open_session/close_session/session_totals` | Restricción de única caja abierta y cierre serializado | Pendiente | C: `test_checkout_calculation_and_cash_cut`; A: CASH-01 cierres simultáneos |
| Historial, consulta y reimpresión | `SalesService.get_sale/get_sale_items/recent_sales`, `PosController.reprint` | Ticket inmutable desde snapshot, estado de impresión separado | Pendiente | O: `test_ticket.py`; A: PRINT-01 reimpresión no recobra |
| Categorías CRUD y orden | `CatalogService.*category` | DAO/caso de uso, unicidad y borrar→productos sin categoría | Pendiente | C: corpus `categories`; O: `test_services.py`; A: CAT-01 |
| Productos CRUD/precio/disponibilidad | `CatalogService.*product` | Validaciones dominio y DB; refresco inmediato Flow | Pendiente | C: `test_sync_unchanged_and_image_bounds`; A: CAT-02 |
| Fotos propias, límites y miniaturas | `menu_sync.store_product_image/fitted_jpeg/MenuSync` | SAF para importar, copia interna, decode acotado, JPEG limitado | Pendiente | C: `test_sync_unchanged_and_image_bounds`; A: IMG-01 formatos/bombas |
| Recetas y reemplazo atómico | `CatalogService.get_recipe/set_recipe` | PK producto/insumo, cantidades escala fija, transacción | Pendiente | C: `test_sale_inventory_rollback`; A: REC-01 duplicado/FK |
| Clientes alta/edición/baja/activo/búsqueda | `CustomerService` | Repositorio local, teléfono normalizado, desliga sin borrar ventas | Pendiente | C: `test_customer_points_positive_flow`; O: `test_customers.py`; A: CUST-01 |
| Autoregistro con y sin puntos | `CustomerService.register`, `SalesService`, servidor | Alta coherente con operación; identidad de cliente explícita | Pendiente | C: corpus `customers`; O: `test_recordar_y_puntos.py`; A: CUST-02 |
| Historial, puntos y valor monetario | `CustomerService.points_history/points_for_total/points_money` | Saldo + libro, reglas/snapshots, visitas e historial | Pendiente | C: `test_customer_points_positive_flow`; A: LOYALTY-01 |
| Ajustes manuales de puntos | `CustomerService.adjust_points`, `CustomersController` | Transacción saldo/libro con autorización y motivo | Pendiente | O: `test_customers.py`; A: LOYALTY-02 concurrencia |
| Venta + puntos realmente atómicos | `SalesService.checkout`, discrepancia AUD-02 | Corregir frontera transaccional sin copiar defecto | Pendiente | C: `test_required_loyalty_failure_rolls_back_sale` **xfail**; A: LOYALTY-03 |
| Insumos, unidades/tipos, mínimo/ideal/costo | `InventoryService.*ingredient`, `ingredient_types`, `UNITS` | Vista Insumos con búsqueda/filtro/estado y edición autorizada | Pendiente | C: `test_inventory_fefo_and_purchase`; A: INV-01 |
| Entradas/salidas/merma/desperdicio/ajuste | `InventoryService.register_movement`, `MOVEMENT_TYPES` | Movimiento inmutable, motivo/usuario; ajuste objetivo | Pendiente | O: `test_warehouse.py`; A: INV-02 todos los tipos |
| Kardex filtrable y exportable | `list_movements/kardex_rows`, `InventoryController` | Vista Kardex paginada, exportación completa, no limitar silenciosamente a 10.000 | Pendiente | O: `test_warehouse.py`; A: INV-03 conciliación |
| Lotes, caducidad, FEFO y lote forzado | `allocate_fefo`, `list_lots`, `expiring_lots` | Vista Por caducar; asignación serializada, reloj/zona explícitos | Pendiente | C: `test_inventory_fefo_and_purchase`; A: INV-04 empate/sin fecha/vencido |
| Consumo por receta y stock negativo legado | `consume_for_sale` | Política visible y documentada; no cambiar silenciosamente | Pendiente | C: `test_sale_inventory_rollback`; A: INV-05 falta de stock |
| Sin movimiento y valor inmovilizado | `stale_ingredients`, `StatsService.warehouse_summary` | Vista Sin movimiento y definición consistente con indicadores | Pendiente | O: `test_warehouse.py`; A: INV-06 con/sin salidas antiguas |
| Compras sugeridas por proveedor | `ShoppingService.suggested_items/group_by_supplier/total_cost` | Quinta vista Compras y módulo administrativo, cantidades editables | Pendiente | C: `test_inventory_fefo_and_purchase`; A: BUY-01 ideal/mínimo/sin mínimo |
| Listas CRUD, casillas y estados | `ShoppingService.create_list/add_item/update_item/set_status` | Cabecera/partidas transaccionales; definir checked al convertir | Pendiente | O: `test_shopping.py`; A: BUY-02 sin compras parciales accidentales |
| Conversión compra→entradas | `ShoppingService.convert_to_entries` | Verificación de estado dentro de transacción, lotes y resultado durable | Pendiente | C: `test_inventory_fefo_and_purchase`; A: BUY-03 dos dispositivos |
| Proveedores CRUD, contacto y renombrado | `BusinessService.*supplier` | Mantener historial y referencias al cambiar nombre | Pendiente | C: `test_supplier_rename_expenses_and_alerts`; A: SUP-01 |
| Gastos CRUD, filtros y resumen | `BusinessService.*expense` | Módulo Gastos con permisos; no omitir por no figurar en README viejo | Pendiente | C: `test_supplier_rename_expenses_and_alerts`; O: `test_business.py`; A: EXP-01 |
| Ventas día/semana/mes/hora y rangos | `StatsService.summary/sales_rows`, `StatsController` | Consultas locales, gráficas Compose, filtro inclusivo | Pendiente | O: `test_services.py`; A: STATS-01 conciliación contable |
| Top productos, métodos, ticket promedio | `StatsService.summary` | Totales desde snapshots, no precios actuales | Pendiente | O: `test_services.py`; A: STATS-02 |
| Valor, stock bajo, caducidades y mermas | `StatsService.warehouse_summary` | Indicadores y gráficas de almacén con unidades/costos claros | Pendiente | O: `test_warehouse.py`; A: STATS-03 |
| Dashboard, reportes y rendimiento personal | `BusinessController`, `WaitersController._performance`, QML correspondientes | Portar agregados del puente, no solo servicios | Pendiente | O: `test_business.py`; A: REPORT-01 **revisión semántica aún abierta** |
| Exportación CSV/Excel/PDF/ticket compras | `core/export.py`, `StatsController.export`, `Business.export_report`, `print_shopping_list` | SAF, CSV BOM, XLSX y PDF local, colas de impresión | Pendiente | O: `test_shopping.py`; A: EXPORT-01 archivos legibles sin Internet |
| Alertas, contador y navegación a insumo | `AlertsService`, `AlertsController`, QML | Centro de notificaciones y destino por ID, permiso notificación | Pendiente | C: `test_supplier_rename_expenses_and_alerts`; A: ALERT-01 |
| Atendida/pospuesta y revisión periódica | `AlertsService.dismiss/snooze`, QTimer | Persistencia Room; WorkManager solo mantenimiento diferible | Pendiente | O: `test_warehouse.py`; A: ALERT-02 reinicio/condición/tiempo |
| Login negocio y recordar sesión | `licensing.py`, `LicensingController` | Cuenta admin creada localmente; bloqueo, sesión/Keystore; no HWID Windows | Pendiente | O: `test_licensing.py`, `test_recordar_y_puntos.py`; A: AUTH-01 |
| Clave maestra, edición y retrasos | `SecurityManager`, `SecurityController`, `requireUnlock` | Autorización en casos de uso, no solo ocultar botones | Pendiente | O: `test_security.py`; A: AUTH-02 rutas locales y remotas |
| Personal CRUD, rol, PIN y activo | `WaiterService`, `WaitersController` | Misma identidad visible legado; roles administrativos adicionales internos | Pendiente | C: `test_revocation_status_ownership_and_id_stability`; A: STAFF-01 |
| Propiedad/reset/baja sin borrar ventas ajenas | `WaiterService.reset_user_data/delete_waiter`, `created_by_*` | Mantener semántica v9, IDs no reutilizables y auditoría | Pendiente | C: `test_revocation_status_ownership_and_id_stability`; A: STAFF-02 |
| Mesas CRUD, asientos y tablero | `ComandaService.*table`, `ComandaController._build_board` | Mesas locales/compartidas; estado derivado de comandas abiertas | Pendiente | C: corpus `tables/add_table/set_table`; A: TABLE-01 |
| Cocina: lista, estados y tiempos | `ComandaService`, `KitchenPage.qml`, `ComandaController` | Tarjetas grandes, tiempos, actualización por revisión/conflicto | Pendiente | C: corpus `comandas/set_status`; A: KITCHEN-01 |
| Configuración negocio/fiscal/redes/moneda/tickets | `core/settings.py`, `SettingsController`, `SettingsPage.qml` | DataStore para preferencias; snapshot fiscal/ticket en DB | Pendiente | O: `test_settings.py`; A: CFG-01 persistencia/exportación |
| Tema claro/oscuro solicitado | `ThemeController` fuerza claro (discrepancia) | Dos temas M3 reales, contraste y preferencia persistente | Pendiente | A: UI-02 contraste, fuente ampliada y ambos temas |
| Servidor local y puerto 5510/fallback | `ComandaServer.start/_bind/candidate_ports` | Servicio Android adecuado, notificación, parar/cambiar modo, recuperación controlada | Pendiente | O: `test_red_manual.py`; A: LAN-01 Doze/OEM/cambio red |
| IP/puerto manuales y estado conexión | `netinfo.py`, `PhoneConnectionPanel.qml` | ConnectivityManager, IP Wi-Fi/Ethernet; no netsh/WinAPI | Pendiente | O: `test_red_manual.py`; A: LAN-02 Wi-Fi sin Internet |
| 19 acciones TCP y sus formatos | `comanda_server.py`, `menu_sync.py` | Adaptador legacy exacto sobre servicios Room; ver CONTRATO_TCP | Pendiente | C: `test_legacy_action_contract` ×19; A: PROTO-01 corpus en Android |
| TCP UTF-8, newline y una petición/conexión | `ComandaServer._serve_client` | Parser incremental acotado, errores consistentes, 10 s | Pendiente | C: `test_tcp_utf8_one_request_per_connection`, `test_tcp_invalid_json`; A: PROTO-02 |
| Token opcional y revocación | `handle`, `_session_revoked`, `_user_status` | Conservar contrato sin presentarlo como autenticación segura | Pendiente | C: `test_network_token_before_actions`, `test_invalid_user_status_not_deletion`; A: PROTO-03 |
| Fotos/menu/sync/images límites | `MenuSync`, `_fit_menu` | JPEG ≤512, Base64≤56000, respuestas≤65536 **bytes** incluido newline | Pendiente | C: `test_sync_unchanged_and_image_bounds`; A: PROTO-04 límites UTF-8 |
| Cocina snapshot e incremental | `handle(comandas)`, `_fit_comandas` | Snapshot no truncado; incremental 80; nunca reemplazar lista por error | Pendiente | C: `test_snapshot_above_incremental_limit`; A: PROTO-05 borrados/cambios |
| Mesero/cocina con APK existentes | No se incluyen APK en la referencia | Prueba cruzada de clientes reales contra Windows y Android | Pendiente | A: COMPAT-01…04 **bloqueado por binarios y dispositivos** |
| Una APK con modos principal/mesero/cocina | Windows solo servidor; clientes externos | Modo principal usa Room local; clientes autoridad remota; permisos derivan usuario | Pendiente | A: MODE-01 cambio modo sin mezclar restaurantes |
| Reconexión, cola segura y conflictos | Sin outbox/idempotencia en legado | Extensión negociada, estado pendiente/confirmado/desconocido, revisión esperada | Pendiente | C: idempotencia/concurrencia **xfail**; A: SYNC-01 pérdida ACK y reinicio |
| Historial general y permisos granulares | No existe libro general/ACL completa | Entidades nuevas de auditoría/RBAC, accesos locales y red | Pendiente | C: identidad **xfail**; A: AUDIT-01 no secretos, acciones protegidas |
| Ticket ESC/POS 58/80 mm, logo/corte/cajón | `ticket_builder.py`, `escpos.py` | Snapshot ticket, codificación por hardware y preview idéntico | Pendiente | C: `test_escpos_bytes_no_physical_print`; O: `test_ticket.py`; A: PRINT-02 |
| Bluetooth / USB OTG / Ethernet-Wi-Fi | Solo spooler Windows/QPrinter en original | Transportes Android propios, permisos, selección, timeout y prueba | Pendiente | A: PRINT-03…05 impresoras reales; **no probado** |
| Respaldo manual/automático/retención | `BackupManager`, configuración cierre | Snapshot seguro, SAF/exportación, worker, retención y errores de espacio | Pendiente | C: WAL **xfail**; O: `test_backup.py`; A: BACKUP-01 |
| Restauración/importación y portabilidad completa | `BackupManager.restore`, settings/fotos fuera de DB | Paquete versionado, hash, integridad/FK, staging, rollback y cierre de sesiones | Pendiente | O: `test_backup.py`; A: BACKUP-02 otra tableta + archivo corrupto |
| Reinicio operativo / fábrica | `maintenance_service`, `SecurityController` | Confirmación privilegiada, respaldo previo, no reutilizar IDs | Pendiente | O: `test_maintenance.py`, `test_factory_reset.py`; A: RESET-01 |
| Ayuda, diagnóstico y errores | `HelpPage.qml`, `Bridge`, logs | Ayuda offline, errores comprensibles, diagnóstico sin tokens/PIN | Pendiente | A: HELP-01 sin red y sin exponer secretos |
| CI y distribución | `.github/workflows/build.yml` solo Windows | Workflow separado Android: tests, debug/release, firma Secrets, tags y artifacts | Pendiente | A: BUILD-01 APK instalado; sin archivo ficticio ni release no firmado presentado como firmado |

## Condición para marcar una fila como terminada

Código integrado + pruebas locales/instrumentadas pertinentes + evidencia reproducible
+ prueba de interfaz y permisos + comportamiento de fallo/recuperación + documentación.
Las filas de hardware requieren evidencia física; las de APK existentes, cliente/versiones
identificados. Pasar una prueba Python de Windows nunca completa una fila Android.
