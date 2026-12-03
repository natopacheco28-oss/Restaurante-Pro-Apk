# Inventario mecánico de la referencia Windows

> Generado por `tools/audit_windows.py`. Una llamada detectada no demuestra cobertura.
> Este inventario no certifica revisión semántica de cada pantalla ni de cada rama.

Referencia: `c88ac12ed48dee2b1be521694e23f5bf637beacf`. 205 archivos originales verificados con SHA-256.

1554 funciones/métodos; 426 funciones de prueba detectadas; 19 tablas; 1513 líneas QML/JS seleccionadas.

## Servicios: operaciones reales

### `app/core/services/alerts_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `AlertsService.collect` | [L50](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/alerts_service.py#L50-L111) | Ver implementación y helpers | `tests/test_bridge.py`, `tests/test_warehouse.py` |
| `AlertsService.dismiss` | [L160](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/alerts_service.py#L160-L174) | Ver implementación y helpers | `tests/test_warehouse.py` |
| `AlertsService.snooze` | [L176](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/alerts_service.py#L176-L191) | Ver implementación y helpers | `tests/test_warehouse.py` |
| `AlertsService.clear_all` | [L193](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/alerts_service.py#L193-L195) | Ver implementación y helpers | No detectadas por esta heurística |
| `AlertsService.summary` | [L202](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/alerts_service.py#L202-L222) | Ver implementación y helpers | `tests/test_services.py`, `tests/test_warehouse.py` |

### `app/core/services/business_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `BusinessService.list_suppliers` | [L45](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L45-L64) | Ver implementación y helpers | `tests/test_business.py` |
| `BusinessService.get_supplier` | [L66](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L66-L67) | Ver implementación y helpers | `tests/test_business.py` |
| `BusinessService.add_supplier` | [L79](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L79-L90) | BusinessError(f'Ya existe un proveedor llamado «{name}».') | `tests/test_business.py` |
| `BusinessService.update_supplier` | [L92](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L92-L119) | BusinessError('El proveedor ya no existe.'); BusinessError(f'Ya existe un proveedor llamado «{name}».') | `tests/test_business.py` |
| `BusinessService.delete_supplier` | [L121](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L121-L131) | BusinessError('El proveedor ya no existe.') | `tests/test_business.py` |
| `BusinessService.supplier_names` | [L133](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L133-L136) | Ver implementación y helpers | `tests/test_business.py` |
| `BusinessService.add_expense` | [L167](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L167-L180) | BusinessError('El proveedor seleccionado ya no existe.') | `tests/test_business.py` |
| `BusinessService.update_expense` | [L182](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L182-L196) | BusinessError('El gasto ya no existe.') | `tests/test_business.py` |
| `BusinessService.delete_expense` | [L198](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L198-L202) | BusinessError('El gasto ya no existe.') | `tests/test_business.py` |
| `BusinessService.get_expense` | [L204](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L204-L208) | Ver implementación y helpers | `tests/test_business.py` |
| `BusinessService.list_expenses` | [L210](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L210-L231) | Ver implementación y helpers | `tests/test_business.py` |
| `BusinessService.expense_summary` | [L233](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py#L233-L250) | Ver implementación y helpers | `tests/test_business.py` |

### `app/core/services/catalog_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `CatalogService.list_categories` | [L29](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L29-L38) | Ver implementación y helpers | `tests/test_bridge.py`, `tests/test_services.py` |
| `CatalogService.get_category` | [L40](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L40-L41) | Ver implementación y helpers | No detectadas por esta heurística |
| `CatalogService.add_category` | [L43](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L43-L50) | Ver implementación y helpers | `tests/test_bridge.py`, `tests/test_business.py`, `tests/test_menu_sync.py`, `tests/test_services.py` |
| `CatalogService.update_category` | [L52](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L52-L59) | Ver implementación y helpers | `tests/test_services.py` |
| `CatalogService.delete_category` | [L61](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L61-L65) | Ver implementación y helpers | `tests/test_bridge.py`, `tests/test_services.py` |
| `CatalogService.list_products` | [L79](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L79-L104) | Ver implementación y helpers | No detectadas por esta heurística |
| `CatalogService.get_product` | [L106](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L106-L107) | Ver implementación y helpers | `tests/test_bridge.py`, `tests/test_services.py` |
| `CatalogService.add_product` | [L109](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L109-L128) | Ver implementación y helpers | `tests/test_apk_v11.py`, `tests/test_bridge.py`, `tests/test_business.py`, `tests/test_menu_sync.py`, `tests/test_services.py` |
| `CatalogService.update_product` | [L130](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L130-L167) | ValidationError('El producto no existe.') | `tests/test_menu_sync.py`, `tests/test_services.py` |
| `CatalogService.set_product_available` | [L169](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L169-L175) | Ver implementación y helpers | `tests/test_menu_sync.py` |
| `CatalogService.delete_product` | [L177](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L177-L180) | Ver implementación y helpers | `tests/test_services.py` |
| `CatalogService.get_recipe` | [L186](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L186-L198) | Ver implementación y helpers | `tests/test_services.py` |
| `CatalogService.set_recipe` | [L200](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py#L200-L221) | ValidationError('La cantidad de cada insumo debe ser mayor a 0.') | `tests/test_services.py` |

### `app/core/services/comanda_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `ComandaService.create_comanda` | [L41](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L41-L111) | ComandaError('La comanda no tiene productos.'); ComandaError('Cada producto de la comanda necesita nombre.') | `tests/test_apk_v11.py`, `tests/test_clientes_y_red.py`, `tests/test_comandas.py`, `tests/test_customers.py`, `tests/test_menu_sync.py`, `tests/test_waiters.py` |
| `ComandaService.list_comandas` | [L145](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L145-L171) | ComandaError(f'Estado inválido: {status}') | `tests/test_apk_v11.py`, `tests/test_cobro_comanda.py`, `tests/test_comandas.py`, `tests/test_menu_sync.py`, `tests/test_waiters.py` |
| `ComandaService.get_comanda` | [L173](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L173-L178) | ComandaError(f'No existe la comanda #{comanda_id}.') | `tests/test_apk_v11.py`, `tests/test_clientes_y_red.py`, `tests/test_comandas.py`, `tests/test_customers.py`, `tests/test_menu_sync.py`, `tests/test_waiters.py` |
| `ComandaService.counts_by_status` | [L180](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L180-L186) | Ver implementación y helpers | `tests/test_comandas.py` |
| `ComandaService.owned_count` | [L227](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L227-L232) | Ver implementación y helpers | No detectadas por esta heurística |
| `ComandaService.list_tables` | [L240](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L240-L245) | Ver implementación y helpers | No detectadas por esta heurística |
| `ComandaService.add_table` | [L247](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L247-L265) | ComandaError('El nombre de la mesa no puede quedar vacío.'); ComandaError(f'Ya existe una mesa llamada «{name}».') | No detectadas por esta heurística |
| `ComandaService.set_table` | [L267](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L267-L286) | ComandaError('La mesa no existe.') | No detectadas por esta heurística |
| `ComandaService.delete_table` | [L288](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L288-L291) | Ver implementación y helpers | No detectadas por esta heurística |
| `ComandaService.open_comandas_by_table` | [L293](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L293-L303) | Ver implementación y helpers | No detectadas por esta heurística |
| `ComandaService.set_status` | [L309](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py#L309-L338) | ComandaError(f'Estado inválido: {status}') | `tests/test_apk_v11.py`, `tests/test_comandas.py`, `tests/test_shopping.py`, `tests/test_waiters.py` |

### `app/core/services/customer_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `loyalty_point_value` | [L28](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L28-L36) | Ver implementación y helpers | `tests/test_recordar_y_puntos.py` |
| `validate_loyalty_rules` | [L39](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L39-L53) | ValueError('Los pesos de compra por punto deben ser mayores a 0.'); ValueError('El valor de 1 punto debe ser mayor a $0.'); ValueError('Escribe cuántos pesos de compra dan 1 punto (por ejemplo 100).'); ValueError('Escribe cuánto vale 1 punto en pesos (por ejemplo 1 o 0.50).') | `tests/test_recordar_y_puntos.py` |
| `CustomerService.enabled` | [L69](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L69-L73) | Ver implementación y helpers | No detectadas por esta heurística |
| `CustomerService.pesos_per_point` | [L76](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L76-L81) | Ver implementación y helpers | No detectadas por esta heurística |
| `CustomerService.point_value` | [L84](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L84-L86) | Ver implementación y helpers | No detectadas por esta heurística |
| `CustomerService.points_money` | [L88](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L88-L90) | Ver implementación y helpers | `tests/test_recordar_y_puntos.py` |
| `CustomerService.points_for_total` | [L92](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L92-L97) | Ver implementación y helpers | `tests/test_customers.py`, `tests/test_recordar_y_puntos.py` |
| `CustomerService.register` | [L103](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L103-L145) | CustomerError('El nombre del cliente necesita al menos 2 caracteres.'); CustomerError('El teléfono no es válido (mínimo 7 dígitos).') | `tests/test_clientes_y_red.py`, `tests/test_cobro_comanda.py`, `tests/test_customers.py`, `tests/test_factory_reset.py` |
| `CustomerService.list_customers` | [L151](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L151-L170) | Ver implementación y helpers | `tests/test_customers.py` |
| `CustomerService.get_customer` | [L172](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L172-L177) | CustomerError(f'No existe el cliente #{customer_id}.') | `tests/test_clientes_y_red.py`, `tests/test_customers.py`, `tests/test_factory_reset.py` |
| `CustomerService.points_history` | [L179](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L179-L188) | Ver implementación y helpers | `tests/test_customers.py`, `tests/test_factory_reset.py` |
| `CustomerService.set_active` | [L190](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L190-L196) | Ver implementación y helpers | `tests/test_customers.py`, `tests/test_waiters.py` |
| `CustomerService.update_customer` | [L202](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L202-L220) | CustomerError('El nombre del cliente necesita al menos 2 caracteres.'); CustomerError('El teléfono no es válido (mínimo 7 dígitos).') | `tests/test_factory_reset.py` |
| `CustomerService.delete_customer` | [L222](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L222-L247) | Ver implementación y helpers | `tests/test_clientes_y_red.py`, `tests/test_factory_reset.py` |
| `CustomerService.adjust_points` | [L249](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L249-L269) | Ver implementación y helpers | `tests/test_clientes_y_red.py`, `tests/test_factory_reset.py` |
| `CustomerService.award_for_sale` | [L275](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py#L275-L304) | Ver implementación y helpers | `tests/test_customers.py` |

### `app/core/services/inventory_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `allocate_fefo` | [L49](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L49-L89) | Ver implementación y helpers | No detectadas por esta heurística |
| `consume_for_sale` | [L92](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L92-L138) | ValidationError('El insumo de la receta no existe.') | `tests/test_warehouse.py` |
| `InventoryService.default_warning_days` | [L157](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L157-L161) | Ver implementación y helpers | No detectadas por esta heurística |
| `InventoryService.warning_days_for` | [L163](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L163-L166) | Ver implementación y helpers | No detectadas por esta heurística |
| `InventoryService.list_ingredients` | [L172](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L172-L199) | Ver implementación y helpers | `tests/test_comandas.py`, `tests/test_services.py`, `tests/test_warehouse.py` |
| `InventoryService.ingredient_types` | [L201](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L201-L210) | Ver implementación y helpers | `tests/test_comandas.py` |
| `InventoryService.get_ingredient` | [L212](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L212-L224) | Ver implementación y helpers | `tests/test_services.py`, `tests/test_shopping.py`, `tests/test_warehouse.py` |
| `InventoryService.add_ingredient` | [L226](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L226-L264) | Ver implementación y helpers | `tests/test_bridge.py`, `tests/test_comandas.py`, `tests/test_services.py`, `tests/test_shopping.py`, `tests/test_warehouse.py` |
| `InventoryService.update_ingredient` | [L266](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L266-L311) | ValidationError(f'Ya existe un insumo llamado «{name}».'); ValidationError('El insumo no existe.') | `tests/test_comandas.py`, `tests/test_warehouse.py` |
| `InventoryService.delete_ingredient` | [L313](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L313-L316) | Ver implementación y helpers | No detectadas por esta heurística |
| `InventoryService.register_movement` | [L322](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L322-L444) | ValidationError(f'Tipo de movimiento inválido: {mtype}'); ValidationError('El insumo no existe.'); ValidationError('La cantidad debe ser mayor a 0.'); ValidationError('La cantidad debe ser mayor a 0.'); ValidationError(f"Stock insuficiente: hay {stock:g} {ingredient['unit']} de «{ingredient['name']}»."); ValidationError('El stock objetivo no puede ser negativo.') | `tests/test_bridge.py`, `tests/test_services.py`, `tests/test_warehouse.py` |
| `InventoryService.list_lots` | [L460](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L460-L501) | Ver implementación y helpers | `tests/test_warehouse.py` |
| `InventoryService.expiring_lots` | [L503](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L503-L508) | Ver implementación y helpers | No detectadas por esta heurística |
| `InventoryService.list_movements` | [L571](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L571-L607) | Ver implementación y helpers | `tests/test_services.py`, `tests/test_shopping.py`, `tests/test_warehouse.py` |
| `InventoryService.kardex_rows` | [L609](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L609-L611) | Ver implementación y helpers | No detectadas por esta heurística |
| `InventoryService.low_stock_ingredients` | [L617](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L617-L625) | Ver implementación y helpers | `tests/test_services.py` |
| `InventoryService.stale_ingredients` | [L627](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L627-L668) | Ver implementación y helpers | `tests/test_warehouse.py` |
| `InventoryService.inventory_value` | [L676](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py#L676-L680) | Ver implementación y helpers | No detectadas por esta heurística |

### `app/core/services/maintenance_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `factory_reset` | [L56](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/maintenance_service.py#L56-L110) | Ver implementación y helpers | `tests/test_factory_reset.py` |
| `reset_operational_data` | [L113](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/maintenance_service.py#L113-L126) | Ver implementación y helpers | `tests/test_maintenance.py` |

### `app/core/services/sales_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `SalesService.current_session` | [L37](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L37-L42) | Ver implementación y helpers | `tests/test_services.py` |
| `SalesService.get_session` | [L44](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L44-L45) | Ver implementación y helpers | No detectadas por esta heurística |
| `SalesService.open_session` | [L47](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L47-L57) | ValidationError('Ya hay una caja abierta. Realice el corte primero.') | `tests/test_services.py` |
| `SalesService.session_totals` | [L59](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L59-L76) | Ver implementación y helpers | No detectadas por esta heurística |
| `SalesService.close_session` | [L78](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L78-L115) | ValidationError('La caja ya está cerrada.') | `tests/test_licensing.py`, `tests/test_services.py` |
| `SalesService.list_sessions` | [L117](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L117-L120) | Ver implementación y helpers | No detectadas por esta heurística |
| `SalesService.checkout` | [L126](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L126-L278) | ValidationError('El carrito está vacío.'); ValidationError('Tipo de pedido inválido.'); ValidationError('Método de pago inválido.'); ValidationError('No hay caja abierta. Abra la caja para vender.'); ValidationError('El descuento no puede ser mayor al subtotal.'); ValidationError('El pago en efectivo es menor que el total.') | `tests/test_bridge.py`, `tests/test_business.py`, `tests/test_cobro_comanda.py`, `tests/test_customers.py`, `tests/test_services.py` |
| `SalesService.get_sale` | [L295](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L295-L296) | Ver implementación y helpers | `tests/test_cobro_comanda.py` |
| `SalesService.get_sale_items` | [L298](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L298-L301) | Ver implementación y helpers | `tests/test_cobro_comanda.py` |
| `SalesService.list_sales` | [L303](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L303-L320) | Ver implementación y helpers | `tests/test_business.py` |
| `SalesService.recent_sales` | [L322](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py#L322-L325) | Ver implementación y helpers | No detectadas por esta heurística |

### `app/core/services/shopping_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `ShoppingService.suggested_items` | [L35](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L35-L69) | Ver implementación y helpers | `tests/test_shopping.py` |
| `ShoppingService.group_by_supplier` | [L72](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L72-L78) | Ver implementación y helpers | `tests/test_shopping.py` |
| `ShoppingService.total_cost` | [L81](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L81-L82) | Ver implementación y helpers | `tests/test_shopping.py` |
| `ShoppingService.create_list` | [L88](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L88-L97) | Ver implementación y helpers | `tests/test_shopping.py` |
| `ShoppingService.list_lists` | [L99](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L99-L108) | Ver implementación y helpers | No detectadas por esta heurística |
| `ShoppingService.get_list` | [L110](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L110-L124) | Ver implementación y helpers | `tests/test_shopping.py` |
| `ShoppingService.latest_list` | [L126](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L126-L130) | Ver implementación y helpers | `tests/test_shopping.py` |
| `ShoppingService.set_status` | [L132](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L132-L138) | ValidationError(f'Estado inválido: {status}') | `tests/test_apk_v11.py`, `tests/test_comandas.py`, `tests/test_shopping.py`, `tests/test_waiters.py` |
| `ShoppingService.delete_list` | [L140](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L140-L142) | Ver implementación y helpers | `tests/test_bridge.py` |
| `ShoppingService.add_item` | [L148](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L148-L172) | ValidationError('El renglón necesita un nombre.'); ValidationError('La cantidad debe ser mayor a 0.') | `tests/test_shopping.py` |
| `ShoppingService.update_item` | [L174](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L174-L199) | ValidationError('El renglón no existe.') | `tests/test_shopping.py` |
| `ShoppingService.remove_item` | [L201](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L201-L203) | Ver implementación y helpers | `tests/test_shopping.py` |
| `ShoppingService.toggle_checked` | [L205](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L205-L210) | Ver implementación y helpers | No detectadas por esta heurística |
| `ShoppingService.convert_to_entries` | [L216](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py#L216-L257) | ValidationError('El servicio de inventario no está disponible.'); ValidationError('La lista no existe.'); ValidationError('La lista ya fue marcada como comprada.') | `tests/test_shopping.py` |

### `app/core/services/stats_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `StatsService.summary` | [L20](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/stats_service.py#L20-L103) | Ver implementación y helpers | `tests/test_services.py`, `tests/test_warehouse.py` |
| `StatsService.sales_rows` | [L105](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/stats_service.py#L105-L116) | Ver implementación y helpers | No detectadas por esta heurística |
| `StatsService.warehouse_summary` | [L122](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/stats_service.py#L122-L237) | Ver implementación y helpers | No detectadas por esta heurística |

### `app/core/services/waiter_service.py`

| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |
|---|---|---|---|
| `norm_name` | [L30](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L30-L38) | Ver implementación y helpers | No detectadas por esta heurística |
| `WaiterService.list_waiters` | [L50](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L50-L69) | Ver implementación y helpers | `tests/test_waiters.py` |
| `WaiterService.get_waiter` | [L71](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L71-L79) | WaiterError(f'No existe el mesero #{waiter_id}.') | `tests/test_waiters.py` |
| `WaiterService.resolve_name` | [L81](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L81-L86) | Ver implementación y helpers | `tests/test_waiters.py` |
| `WaiterService.add_waiter` | [L90](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L90-L111) | WaiterError('El nombre del personal necesita al menos 2 caracteres.'); WaiterError('El rol debe ser «mesero» o «cocina».'); WaiterError(f'Ya existe un personal llamado «{name}».') | `tests/test_apk_v11.py`, `tests/test_menu_sync.py`, `tests/test_waiters.py` |
| `WaiterService.set_waiter` | [L113](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L113-L134) | WaiterError(f'No existe el personal #{waiter_id}.'); WaiterError('El nombre del personal necesita al menos 2 caracteres.'); WaiterError('El rol debe ser «mesero» o «cocina».'); WaiterError(f'Ya existe un personal llamado «{new_name}».') | `tests/test_apk_v11.py`, `tests/test_waiters.py` |
| `WaiterService.owned_comanda_count` | [L148](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L148-L152) | Ver implementación y helpers | No detectadas por esta heurística |
| `WaiterService.history_count` | [L154](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L154-L156) | Ver implementación y helpers | `tests/test_waiters.py` |
| `WaiterService.get_registered` | [L164](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L164-L175) | Ver implementación y helpers | No detectadas por esta heurística |
| `WaiterService.reset_user_data` | [L177](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L177-L207) | WaiterError('El usuario genérico del modo libre (user_id 0) no tiene datos que restablecer.'); WaiterError('Rol inválido (usa «mesero» o «cocina»).'); WaiterError('Usuario no registrado en la PC.'); WaiterError(f'El usuario #{user_id} no está registrado con el rol «{role}».'); WaiterError('user_id inválido.') | No detectadas por esta heurística |
| `WaiterService.delete_waiter` | [L209](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L209-L241) | WaiterError(f'No existe el personal #{waiter_id}.') | `tests/test_apk_v11.py`, `tests/test_menu_sync.py`, `tests/test_waiters.py` |
| `WaiterService.set_pin` | [L243](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L243-L252) | Ver implementación y helpers | `tests/test_waiters.py` |
| `WaiterService.verify` | [L256](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L256-L281) | Ver implementación y helpers | `tests/test_waiters.py` |
| `WaiterService.name_exists` | [L283](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py#L283-L291) | Ver implementación y helpers | No detectadas por esta heurística |

## Mapa completo por archivo Python

| Archivo | Funciones/métodos |
|---|---|
| [app/application.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/application.py) | 8 |
| [app/bridge/controllers.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/bridge/controllers.py) | 259 |
| [app/bridge/models.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/bridge/models.py) | 28 |
| [app/bridge/thumbnails.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/bridge/thumbnails.py) | 8 |
| [app/context.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/context.py) | 1 |
| [app/core/backup.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/backup.py) | 5 |
| [app/core/database.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/database.py) | 13 |
| [app/core/export.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/export.py) | 3 |
| [app/core/licensing.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/licensing.py) | 30 |
| [app/core/migrations.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/migrations.py) | 1 |
| [app/core/network/comanda_server.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/network/comanda_server.py) | 37 |
| [app/core/network/firewall.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/network/firewall.py) | 25 |
| [app/core/network/menu_sync.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/network/menu_sync.py) | 23 |
| [app/core/network/netinfo.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/network/netinfo.py) | 22 |
| [app/core/paths.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/paths.py) | 16 |
| [app/core/security.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/security.py) | 17 |
| [app/core/services/alerts_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/alerts_service.py) | 9 |
| [app/core/services/business_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/business_service.py) | 16 |
| [app/core/services/catalog_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/catalog_service.py) | 18 |
| [app/core/services/comanda_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/comanda_service.py) | 16 |
| [app/core/services/customer_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/customer_service.py) | 17 |
| [app/core/services/inventory_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/inventory_service.py) | 29 |
| [app/core/services/maintenance_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/maintenance_service.py) | 2 |
| [app/core/services/sales_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/sales_service.py) | 14 |
| [app/core/services/shopping_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/shopping_service.py) | 15 |
| [app/core/services/stats_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/stats_service.py) | 6 |
| [app/core/services/waiter_service.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/services/waiter_service.py) | 20 |
| [app/core/settings.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/core/settings.py) | 9 |
| [app/printing/escpos.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/printing/escpos.py) | 13 |
| [app/printing/printer.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/printing/printer.py) | 15 |
| [app/printing/ticket_builder.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/printing/ticket_builder.py) | 7 |
| [app/ui/common.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/common.py) | 21 |
| [app/ui/components/spinboxes.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/components/spinboxes.py) | 14 |
| [app/ui/dialogs/cash_dialogs.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/cash_dialogs.py) | 6 |
| [app/ui/dialogs/catalog_dialogs.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/catalog_dialogs.py) | 11 |
| [app/ui/dialogs/hidden_menu_dialog.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/hidden_menu_dialog.py) | 6 |
| [app/ui/dialogs/inventory_dialogs.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/inventory_dialogs.py) | 9 |
| [app/ui/dialogs/notifications_dialog.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/notifications_dialog.py) | 6 |
| [app/ui/dialogs/payment_dialog.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/payment_dialog.py) | 8 |
| [app/ui/dialogs/security_dialogs.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/security_dialogs.py) | 14 |
| [app/ui/dialogs/shopping_dialogs.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/shopping_dialogs.py) | 5 |
| [app/ui/dialogs/ticket_dialogs.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/dialogs/ticket_dialogs.py) | 7 |
| [app/ui/first_run.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/first_run.py) | 6 |
| [app/ui/main_window.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/main_window.py) | 19 |
| [app/ui/modules/catalog_module.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/modules/catalog_module.py) | 17 |
| [app/ui/modules/inventory_module.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/modules/inventory_module.py) | 45 |
| [app/ui/modules/pos_module.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/modules/pos_module.py) | 28 |
| [app/ui/modules/settings_module.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/modules/settings_module.py) | 27 |
| [app/ui/modules/stats_module.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/modules/stats_module.py) | 27 |
| [app/ui/splash.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/splash.py) | 6 |
| [app/ui/styles/theme.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/app/ui/styles/theme.py) | 3 |
| [main_qml.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/main_qml.py) | 5 |
| [scripts/capturas_ui.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/scripts/capturas_ui.py) | 1 |
| [scripts/comanda_client.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/scripts/comanda_client.py) | 2 |
| [scripts/prueba_firewall_windows.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/scripts/prueba_firewall_windows.py) | 7 |
| [scripts/prueba_instalador_windows.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/scripts/prueba_instalador_windows.py) | 7 |
| [scripts/prueba_red_windows.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/scripts/prueba_red_windows.py) | 7 |
| [scripts/smoke_qml.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/scripts/smoke_qml.py) | 1 |
| [scripts/smoke_test.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/scripts/smoke_test.py) | 1 |
| [tests/conftest.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/conftest.py) | 5 |
| [tests/test_apk_v11.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_apk_v11.py) | 40 |
| [tests/test_backup.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_backup.py) | 9 |
| [tests/test_bridge.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_bridge.py) | 26 |
| [tests/test_business.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_business.py) | 14 |
| [tests/test_clientes_y_red.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_clientes_y_red.py) | 7 |
| [tests/test_cobro_comanda.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_cobro_comanda.py) | 15 |
| [tests/test_comandas.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_comandas.py) | 20 |
| [tests/test_customers.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_customers.py) | 43 |
| [tests/test_database.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_database.py) | 4 |
| [tests/test_factory_reset.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_factory_reset.py) | 7 |
| [tests/test_firewall.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_firewall.py) | 47 |
| [tests/test_licensing.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_licensing.py) | 23 |
| [tests/test_licensing_controller.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_licensing_controller.py) | 5 |
| [tests/test_main_qml.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_main_qml.py) | 4 |
| [tests/test_maintenance.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_maintenance.py) | 4 |
| [tests/test_menu_sync.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_menu_sync.py) | 18 |
| [tests/test_recordar_y_puntos.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_recordar_y_puntos.py) | 34 |
| [tests/test_red_manual.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_red_manual.py) | 50 |
| [tests/test_security.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_security.py) | 6 |
| [tests/test_services.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_services.py) | 24 |
| [tests/test_settings.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_settings.py) | 3 |
| [tests/test_shopping.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_shopping.py) | 14 |
| [tests/test_ticket.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_ticket.py) | 7 |
| [tests/test_ui_fixes.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_ui_fixes.py) | 24 |
| [tests/test_ui_signals.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_ui_signals.py) | 5 |
| [tests/test_waiters.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_waiters.py) | 52 |
| [tests/test_warehouse.py](https://github.com/natopacheco28-oss/Restaurant-Pro/blob/c88ac12ed48dee2b1be521694e23f5bf637beacf/tests/test_warehouse.py) | 26 |

## Pantallas y enlaces QML/JS

Ver `qml-bindings.json` para líneas de handlers y llamadas. Se conservan en el inventario las pantallas legadas en Python; no se asume que todas estén accesibles en QML.
