# Guía de prueba de la APK Android

**La descarga actual es v1.0.4 Oficial, release firmado por el propietario y sin depuración.** No supone certificación de periféricos ni producto comercial completo: validar y respaldar antes de usar datos reales. [Firma y transición segura](FIRMA_OFICIAL.md).

## 1. Descargar e instalar

1. Abre el run de GitHub enlazado en [ESTADO.md](ESTADO.md).
2. En **Artifacts**, descarga `RestaurantPro-Movil-v1.0.4-Oficial` y extrae `RestaurantPro-Movil-v1.0.4-Oficial.apk`.
3. Copia la APK a una tableta/teléfono Android 8.0 o superior (API 26+).
4. Autoriza temporalmente instalar desde la aplicación de archivos que utilices e instala. También puedes usar `adb install -r RestaurantPro-Movil-v1.0.4-Oficial.apk` desde un equipo de desarrollo.
5. Revoca después el permiso de instalar aplicaciones desconocidas. No desinstales una instalación con datos que necesites conservar sin exportar antes su respaldo.

La APK sin firma no se publica como instalador. Mantener una misma firma es necesario para actualizar conservando los datos. La APK `-Pruebas` utiliza firma de evaluación y no debe utilizarse para distribución comercial. **No desinstales si Android rechaza la actualización por firma diferente.** Consulta la [política de versiones y transición segura](VERSIONES_Y_ACTUALIZACIONES.md).

Comprueba **Créditos y versión** en el acceso, asistente o barra superior: v1.0.4, «Creada por nathanael Pacheco» y «Contacto: 986 110 7921».

## 2. Configurar la principal sin Windows

- Inicia la aplicación y sigue la bienvenida. Define negocio, moneda, impuesto y administrador con su propia clave.
- Registra categorías, productos y precios. No se cargan datos ficticios como sustituto de operaciones.
- Si usas inventario: crea insumos, registra entradas con motivo/lote/caducidad y asigna recetas a los productos. Por defecto una venta sin existencias se rechaza.
- En **Caja e historial**, abre la caja con el fondo inicial.
- En **Punto de venta**, añade productos, edita cantidades/notas y cobra. Comprueba ticket, historial, existencias, kardex y puntos si habilitaste fidelidad y seleccionaste un cliente.
- Prueba pago insuficiente y texto inválido en «recibido»: no deben registrar una venta. Si una venta queda pendiente, usa la conciliación visible antes de repetirla con otro identificador.
- Activa modo avión después de terminar la descarga/instalación para verificar el funcionamiento local de la principal. La comunicación LAN, naturalmente, necesita Wi-Fi o Ethernet activos, aunque no haya Internet.

## 3. Red de meseros y cocina

- Conecta los equipos a una red local confiable sin aislamiento entre clientes. No abras puertos del router hacia Internet.
- En la principal, crea usuarios mesero y cocina con sus PIN en **Personal**.
- En **Red local**, guarda un token compartido de al menos ocho caracteres y activa el servidor. Comprueba el estado y el puerto real: empieza en 5510 y puede usar un puerto alternativo si está ocupado.
- Utiliza la misma versión corregida en principal y clientes, respetando la advertencia de firma y respaldo. En el otro equipo elige **mesero** o **cocina** y espera la **búsqueda automática**. El botón **Buscar principal por Wi-Fi** queda como reintento. Selecciona la principal e introduce token y credenciales. Si no aparece, introduce manualmente la IPv4 Wi-Fi/Ethernet y el puerto mostrados en Red local de la principal. No uses `localhost`, datos móviles ni la IP del router. Consulta [diagnóstico Wi-Fi y aislamiento del router](RED_LOCAL_WIFI.md).
- El mesero envía una comanda; debe mostrarse confirmada solo después de la respuesta de la principal. Corta Wi-Fi durante el envío y comprueba el estado pendiente y la recuperación, sin crear un pedido nuevo para forzar confirmación.
- En cocina, cambia el estado y verifica su propagación. No se ha realizado aún esta prueba en dos equipos físicos; el test de socket loopback no la sustituye.

Las APK antiguas requieren activar explícitamente **modo compatible**. Ese modo hereda debilidades de autenticación del contrato original; el token compartido no proporciona cifrado de transporte. Registrar binario/hash y versión de cada cliente y probar todas sus acciones contra ambos servidores antes de certificar compatibilidad.

### Inicio directo de sesión (v1.0.3)

Después de completar la primera conexión, cerrar sesión y abrir desde un proceso nuevo: deben aparecer solo **Iniciar sesión**, los selectores **Mesero/Cocina**, usuario y PIN. No deben mostrarse IP, token ni búsqueda salvo al pulsar **Cambiar principal / conexión**. Probar otro mesero y otro usuario de cocina en la misma tableta. La principal debe seguir validando sus roles y PIN reales. No es entrada automática ni una asignación fija del equipo al primer usuario.

Usar **Salir** antes de entregar una sesión abierta a otra persona. Sin Recordar los campos deben empezar vacíos; al cambiar el nombre se borra el PIN anterior, no la conexión. Un PIN incorrecto no debe regresar a la configuración. **Volver al inicio de sesión** cancela edición de red sin cambiar lo guardado.

Consultar [Inicio directo y pruebas](INICIO_DIRECTO_PERSONAL.md).

### Acceso y pantalla apagada (desde v1.0.2)

- El PIN no se borra al pulsar Conectar ni ante un fallo; corrígelo si hace falta y reintenta.
- **Recordar usuario y contraseña** es opcional para los tres roles. Se guarda cifrado después de autenticar; desmarcar elimina la copia persistente. No compartir un equipo que recuerde la clave del administrador.
- En Red local de la principal confirma **Protección de reposo activa**. Permite notificaciones y revisa batería **Sin restricciones** en Android/fabricante. Puedes bloquear/apagar la pantalla, no es necesario mantenerla iluminada. Forzar cierre, detener el servicio o apagar el equipo sí interrumpe la red.
- Prueba durante varios minutos y durante un turno con los equipos físicos. Solo se validó pantalla apagada breve en emulador, no la suspensión prolongada de tu modelo.
- La APK v1.0.3 de evaluación tiene firma distinta de la v1.0.2 entregada: **no se puede instalar directamente encima de ese binario**. No desinstalar con datos para forzarla.
- [Cambios, pruebas, configuración y límites](ACCESO_Y_REPOSO.md).

## 4. Respaldo y recuperación

- En **Respaldos**, crea una copia interna y exporta un archivo cifrado con clave de al menos ocho caracteres.
- Copia el archivo fuera de la tableta y conserva su clave en lugar seguro; no se almacena en la aplicación.
- En un equipo de evaluación, restaura el archivo. Verifica productos/fotos, ajustes, ventas, puntos, lotes y kardex. La restauración reemplaza los datos de destino, detiene el servidor y cierra las sesiones.
- Verifica que una clave incorrecta no altere los datos existentes.
- Las copias internas se pierden al desinstalar; WorkManager no garantiza una hora exacta de ejecución. No confundir respaldo interno con recuperación ante pérdida del dispositivo.

## 5. Impresoras

En **Impresora**, selecciona transporte y ancho (58/80 mm), concede los permisos que correspondan y realiza una prueba física. En Bluetooth se utilizan equipos previamente vinculados; USB requiere host OTG y autorización del dispositivo; red utiliza el host y puerto de la impresora.

Registrar fabricante/modelo, firmware, ancho, codificación de acentos, logo, corte y cajón. Un mensaje «datos enviados» no demuestra que haya papel impreso. **Ninguna impresora física ha sido validada en esta sesión.**

## Reportar un fallo

Adjunta revisión de APK, versión de Android, pasos, resultado esperado/observado y si ocurrió antes o después de recibir confirmación. No adjuntes PIN, token, clave del administrador ni respaldos de clientes reales sin anonimizar y autorizar. Consulta la lista de brechas en [ESTADO.md](ESTADO.md): sigue siendo una implementación parcial.
