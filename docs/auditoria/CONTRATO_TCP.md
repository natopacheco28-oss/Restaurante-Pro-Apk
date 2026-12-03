# Contrato observado TCP: línea base de compatibilidad

**No es un protocolo nuevo ni una implementación Android.** Describe la referencia
Windows `c88ac12`. Las diferencias entre documentación e implementación se señalan.
Ver corpus ejecutable en `tests/audit/protocol-corpus.json` (19 acciones).

## Transporte y errores

- TCP IPv4, servidor en `0.0.0.0`, puerto preferido 5510, configurable 1024–65535.
  Alternativas observadas: preferido y luego 5510–5515 sin repetir; puerto usado
  visible y no guardado como cambio permanente. Sin mDNS/broadcast.
- Petición: objeto JSON UTF-8 + `\n`; **una por conexión**. Respuesta: objeto
  JSON UTF-8 + `\n`, seguido de cierre. No enviar varios mensajes esperando varios ACK.
- Timeout del servidor: 10 segundos por socket; objetivo documentado APK: 10 s.
- Límite documentado: petición y respuesta ≤65536 bytes, con newline en respuesta.
  Medir bytes UTF-8, no caracteres Kotlin ni longitud de cadena JSON.
- Todas las respuestas normales llevan `ok`; errores llevan `message`. Token
  configurado: se recorta y compara antes de la acción; incorrecto/ausente →
  `{"ok":false,"message":"PIN incorrecto."}` incluso en ping/login/user_status.
- El dispatcher puede lanzar excepciones de servicio: el transporte las convierte
  en error. No imitar la exposición de detalles internos de SQLite al usuario.
- Acciones exentas de revocación general: ping, login, waiters, register_device,
  user_status y reset_user_data. **Exentas no significa que omitan el token de red**.
- Con `user_id>0` eliminado o inactivo, las demás acciones devuelven
  `ok:false, session_revoked:true`. La comprobación actual no valida sesión
  criptográfica ni coincidencia de rol; no constituye un sistema RBAC seguro.

### Deficiencias de framing que no deben portarse

`_serve_client` acumula datos hasta newline sin límite incremental; después mide.
EOF sin newline puede usar `line` sin inicializar. Decodifica UTF-8 con reemplazo,
no estricto, y no comprueba que el JSON sea un objeto antes de `.get`.
Cada cliente crea un hilo sin límite global. El guard de respuesta final solo
registra advertencia si una acción no compactada supera 64 KiB.
Android debe preservar solicitudes/respuestas válidas, no estos defectos.

## Catálogo de acciones

Campos con `?` opcionales. `message` puede acompañar respuestas exitosas.
Las respuestas del corpus se comparan por subconjunto para no fijar fechas,
versiones de aplicación, huellas de archivos o campos aditivos.

| Acción | Entrada observada | Salida observada y semántica |
|---|---|---|
| `ping` | `role?`, `token?` | `ok, app:"Restaurante Pro", version, role, protocol:2, menu_version` |
| `register_device` | `role` mesero/cocina, `waiter?`, `pin?` | `ok, message, waiter?`; registra IP en memoria, valida mesero nombrado cuando aplica |
| `waiters` | `role?` | `waiters:[{id,name,role,needs_pin}]`; solo activos; rol desconocido se trata como sin filtro |
| `login` | `role?` (default mesero), `user` o `waiter`, `pin?` | `user:{id,name,role}, protocol, menu_version`; sin personal activo puede `free_mode:true, id:0` |
| `menu` | — | `products:[{id,name,price,category,category_id,image_available,image_id}], categories, menu_version,count`; solo disponibles |
| `categories` | — | `categories:[{id,name,sort}]`; orden sort/nombre |
| `product_image` | `product_id` | `product_id,image_base64` o error `Imagen no disponible.` |
| `new_comanda` | `items:[{product_id?,name,qty?,note?}], waiter_id?` o `waiter/pin`, `user_id?,role?,table?,note?,customer_id?` o `customer:{name,phone?}` | `id,folio,message,customer?`; cliente devuelve id/nombre/puntos; **no** registra venta ni descuenta inventario |
| `comandas` | `status?,since_id?,exclude_delivered?` | `comandas,menu_version`; snapshot activo añade `full:true,count`; compactación puede añadir `compact:true` |
| `set_status` | `id,status,role?,user_id?,user?` | `folio,status,message`; actor cocina informativo, no propietario |
| `tables` | — | `tables` activas: filas con id/nombre/asientos/activo/fecha |
| `add_table` | `name,seats?` | `table,message`; default 4, nombre obligatorio y único |
| `set_table` | `id,name?,seats?,active?` | `table,message`; asientos mínimo 1; no borrar por estado inactivo |
| `customers` | `search?` | `customers:[{id,name,phone,points}]`; puede `truncated:true` por tamaño; límite consulta original 300 |
| `user_status` | `user_id,role` | `user_id,role,registered,active`; datos inválidos → error **sin** registered; id0 válido solo sin personal activo |
| `reset_user_data` | `user_id>0,role,developer_pin` | `deleted:true,user_id,role,deleted_count,message`; conserva cuenta; repetir da count0; responde tras commit |
| `sync` | `menu_version?` | Igual huella → `changed:false,menu_version`; distinta → `changed:true` + menú completo |
| `image` | `product_id,size?` | `product_id,image_id,mime:"image/jpeg",size,data`; tamaño solicitado acotado 64…512 (default256) |
| `images` | `product_ids` (primeros30), `size?` | `images,missing,deferred,max_batch:30`; identificadores inválidos se ignoran |

Los roles de red son exactamente mesero/cocina; no renombrarlos waiter/kitchen.
Estados válidos: `pendiente`, `en_preparacion`, `lista`, `entregada`, `cancelada`.
La implementación permite cambiar entre cualquiera de esos estados; no hay grafo
ni revisión esperada. Endurecerlo silenciosamente rompería algunos usos antiguos:
la futura extensión debe negociar control de conflictos y documentar el legado.

## Menú y fotos

- `menu_version`: SHA-1 truncado a 16 hex del contenido JSON ordenado del menú/categorías.
  `image_id` original incluye ruta absoluta, tamaño y mtime_ns. Es señal de invalidación
  del servidor, no identificador global portable entre Windows y Android.
- Mantener huellas estables mientras no cambie contenido; cambiar al editar, ocultar,
  quitar categoría o modificar foto. Un cliente debe invalidar al cambiar de servidor.
- JPEG de lado mayor ≤512 px, Base64 estándar sin prefijo ni saltos ≤56000 caracteres.
  Reduce calidad 82,72,62,52,42, luego tamaño 512→448→384→320→256→224→192→160→128→96→64.
- Límite de origen 40 MiB/60 MP, formato válido; imágenes almacenadas propias.
  Caché por huella; generación de menú en segundo plano, foto individual bajo demanda.
- V2 `images`: presupuesto de 65536−2048 bytes aproximado; excedentes en deferred.
  No cambiar la semántica de missing por deferred en el cliente.

## Snapshots y tamaños

- `since_id<=0 && exclude_delivered` activa snapshot de todos los pendientes,
  en preparación y listos; las eliminaciones se reflejan reemplazando lista.
- La constante real `SNAPSHOT_LIMIT=5000` introduce un tope, aunque la documentación
  diga todas. No tratar 5000 como prueba de ausencia de truncamiento en casos extremos.
- Incremental `id>since_id`, máximo80; sin excluir entregados y sin since, también80.
  Un incremental por ID **no detecta cambios de estado** de IDs anteriores. Usar snapshot.
- Si no cabe, quitar campos en orden: items_text, device, customer_phone,
  customer_points, kitchen_user, kitchen_id, created_by_role, created_by_id,
  customer_id, updated_at. Preservar id, folio, waiter, waiter_id, table_name, note,
  items, status, status_label, created_at, customer_name.
- Si todavía no cabe, devolver error. **Nunca truncar una foto exitosa**: cocina
  interpretaría como borradas las comandas que faltan.
- Menú: quitar categorías y luego image_id/category_id; conservar productos.
  Medir después de añadir `compact`, no antes. Customers sí permite truncamiento marcado.
- Las acciones de mesas/categorías/personal también deben tener una respuesta final
  acotada en Android; no asumir que el código Python ya lo garantiza.

## Autoría, restablecimiento y baja

Prioridad de autor: user_id activo con rol coincidente si se declara; luego mesero
identificado; luego usuario recordado por IP si no nombra a otro mesero; si no, sin
creador. Esta heurística no es autenticación. Separar dueño (`created_by_id/role`),
mesero asignado (`waiter_id`) y quien atiende cocina (`kitchen_id`).

`reset_user_data`: token → validar id/rol → bloqueo → PIN de desarrollador → usuario
registrado de ese rol → transacción de borrado propio → respuesta. Cinco PIN fallidos
por IP bloquean 60 s; no guardar ni registrar PIN en logs. La credencial de fábrica
está incrustada en el ecosistema legado y es extraíble: no considerarla secreto fuerte.

Baja de personal: borrar solo comandas creadas por ese ID, limpiar referencias
ajenas, conservar texto y ventas, eliminar usuario, no reutilizar ID. Restauración
puede retroceder IDs: requiere cierre de sesiones y nuevo login en clientes.

## Límites de las garantías y evolución (NO implementada)

1. **Compatibilidad legado:** se mantendrá el transporte/formato de estas 19 acciones,
   con modo explícito y aviso de red privada exclusiva/token. No exigir a clientes
   existentes campos que nunca enviaron. No afirmar cifrado ni identidad fuerte.
2. **Clientes nuevos:** diseñar en fase 2 una capacidad/versionado negociados para
   sesiones auténticas, canal cifrado local emparejado, `operation_id` persistente y
   revisión esperada. No anunciar ahora `protocol:3` ni una negociación inexistente.
3. **Idempotencia:** extensión propuesta, no campo reconocido hoy: ID único por operación
   + ámbito de restaurante/dispositivo; persistir hash de petición y resultado en la
   misma transacción que efectos; mismo ID con datos distintos → conflicto explícito.
4. **Tras timeout legado:** estado desconocido, no éxito ni reintento ciego. Consultar
   y conciliar manualmente. Un hash de contenido/ventana de tiempo no prueba duplicado.
5. **APK reales:** el corpus verifica al servidor de referencia con peticiones escritas
   por nosotros. No acredita comportamiento de parsing, timeout, caché, reconexión ni
   permisos de las APK binarias; eso permanece bloqueado hasta disponer de ellas.
