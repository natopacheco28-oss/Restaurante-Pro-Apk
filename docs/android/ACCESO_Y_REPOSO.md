# v1.0.2 — acceso, credenciales y principal con pantalla apagada

Fecha: 2026-12-02. La versión de evaluación pasa a `1.0.2` / `10002`, conservando `com.restaurantpro.android`, Room v1 y rutas de datos.

## Cambios de acceso

- Pulsar **Conectar e iniciar sesión** ya no borra el PIN. Un error tampoco lo borra. Se conserva únicamente en memoria mientras permanezca ese formulario y destino; cambiar de modo/dirección/puerto carga un formulario independiente.
- Se bloquea la doble pulsación y la edición durante el intento. Un fallo al cargar menú/mesas/comandas no presenta falsamente una sesión conectada.
- **Recordar usuario y contraseña**, desactivado inicialmente, existe para principal, mesero y cocina. Autocompleta el formulario; no envía pedidos ni inicia sesión automáticamente.
- Solo se guardan credenciales después de autenticar. Se cifran mediante AES-GCM y una clave no exportable de Android Keystore; no se guardan en texto plano en DataStore ni se incorporan al respaldo del restaurante. Android Auto Backup sigue desactivado.
- Cada rol y destino IP/puerto remoto tiene su propia entrada. Cambiar de principal no reutiliza automáticamente el PIN de otra. Desmarcar **Recordar** elimina la entrada persistida, sin borrar lo escrito en el formulario actual.
- Recordar permite a cualquier persona con acceso al dispositivo usar esas credenciales. Utilizar bloqueo de pantalla y no activar la opción en equipos compartidos sin control. Cerrar sesión no elimina una entrada recordada; desmarcarla sí.
- Una restauración del restaurante no transporta estas credenciales a otra tableta. Si cambia la contraseña/PIN en Personal, corregir el formulario y volver a autenticar para actualizar el valor guardado.

## Tiempo de espera

La conexión TCP conserva su límite de 5 segundos; la lectura ordinaria conserva 10 segundos y el framing UTF-8/LF de 64 KiB. Únicamente la respuesta de **login** admite 30 segundos, porque la verificación PBKDF2 de 200 000 iteraciones puede tardar en equipos modestos. No se redujo el coste de seguridad de las contraseñas.

Cliente y servidor ahora leen mediante un buffer de entrada: no se realiza una lectura de socket subyacente por cada byte del JSON. El mensaje de login distingue una conexión aceptada que no completó la autenticación a tiempo, identifica destino y conserva el PIN. No se reenvían automáticamente ventas ni comandas al vencer un plazo.

**No se ha determinado mediante medición en la tableta del usuario la causa exacta de su timeout.** Estos cambios corrigen la pérdida del PIN, evitan límites demasiado cortos en login y refuerzan el servicio en reposo. Un router con aislamiento, puerto equivocado, suspensión de Wi-Fi o política OEM todavía requiere diagnóstico físico. Descubrir por multicast no demuestra que el TCP esté accesible.

## Búsqueda automática

Al abrir la pantalla de conexión de mesero/cocina se inicia DNS-SD sin pulsar un botón. Repite la búsqueda cada 20 segundos mientras la pantalla está en primer plano; cada búsqueda dura hasta 10 segundos. El botón manual permanece como reintento.

Si no hay un destino y aparece una sola principal, se rellena IP/puerto. Si existen varias, el usuario debe elegir: no se envían credenciales a una principal arbitraria ni se modifica un destino ya seleccionado. Si el router bloquea multicast, sigue disponible escribir la IP/puerto de Red local. Sin Internet y sin sondear indiscriminadamente toda la subred.

## Pantalla apagada de la principal

El servicio usa:

- notificación persistente de primer plano, tipo `connectedDevice`;
- `PARTIAL_WAKE_LOCK` para CPU y un Wi-Fi lock, exclusivamente mientras presta servicio;
- ninguna bandera `KEEP_SCREEN_ON`: se permite bloqueo/apagado normal de la pantalla;
- reinicio `START_STICKY` tras recuperación del proceso por Android, si no se pidió detenerlo. El reinicio pierde las sesiones en memoria y exige volver a entrar en los clientes; los datos y recibos idempotentes siguen en Room;
- liberación de locks, anuncio y sockets al detener, cambiar de modo o destruir el servicio.

No arranca por sí solo tras reiniciar el dispositivo. **Detener**, forzar cierre desde Android, apagar la tableta o quitar Wi-Fi detiene el servicio: ningún wake lock evita eso. Se debe activar de nuevo desde Red local. No se promete disponibilidad absoluta frente a restricciones del fabricante.

### Configuración recomendada en la principal

1. Activar el servidor desde **Red local** y confirmar **SERVIDOR ACTIVO** y **Protección de reposo activa**.
2. Permitir notificaciones del servicio.
3. Abrir **Revisar restricciones de batería en Android**; excluir Restaurant Pro Móvil de optimización si el dispositivo lo permite. En ajustes de la app/batería del fabricante seleccionar **Sin restricciones**, permitir actividad en segundo plano y desactivar suspensión automática de Wi-Fi para esta app si existe esa opción.
4. Mantener Wi-Fi del negocio y usar corriente durante turnos largos. CPU/Wi-Fi activos consumen batería aunque la pantalla esté apagada.
5. Probar con los equipos reales: entrar como mesero, apagar la pantalla de la principal, esperar varios minutos, enviar comanda y verificarla en cocina; repetir durante un turno y con el ahorro de energía configurado como se utilizará.

## Validación y alcance

Las nuevas pruebas incluyen cifrado/recuperación/olvido y aislamiento por rol/destino, formulario que conserva PIN tras reintento, credenciales recordadas del administrador, login TCP demorado más de 10 segundos y rechazo de PIN erróneo sin conservar sesión anterior. Una prueba específica en emulador activa el servicio real, apaga la pantalla mediante Android, verifica `isInteractive=false`, realiza tres `ping` TCP por loopback al puerto del servicio y comprueba que Detener libera la protección.

[CI 46979690322](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46979690322), revisión `d2e9457`, **completo exitoso**:

- Compilación/lint en 6 min 34 s; **33 pruebas JVM** y **8 Python de distribución** aprobadas.
- Emulador API 30: **27 casos, 26 aprobados, 0 fallos/errores y 1 omitido intencional**. La fixture de actualización se ejecutó por separado en tres invocaciones JUnit `seed`, `verify`, `cleanup`, todas exitosas; no se cuenta ese omitido como aprobado en la suite general.
- `AutomaticDiscoveryTest`: la entrada a la pantalla inicia búsqueda sin pulsación y un resultado controlado rellena IP/puerto; **no certifica multicast de un router físico**.
- `LoginFieldsTest` (2): conserva PIN al repetir y recuerda/olvida acceso local.
- `CredentialVaultTest`: cifrado, lectura tras recreación, olvido y aislamiento de los tres roles y destinos.
- `PosIntegrationTest.slowLoginBeyondLegacyTimeoutStillAuthenticatesAndWrongPinClearsSession`: respuesta TCP demorada 11 segundos admitida y PIN incorrecto sin sesión residual.
- `ServerSleepTest.foregroundServerAnswersWithDisplayOffAndReleasesLocksOnStop`: servicio activo con pantalla apagada, `ping` por loopback, liberación al detener. Duración del caso: unos 8 segundos; **no es reposo de turno completo ni Doze prolongado**.
- Reemplazo sin limpiar datos de referencia reconstruida v0.1.0 a v1.0.2 aprobado con misma clave de pruebas del job. No es actualización sobre el binario distribuido anteriormente.
- Evidencia conservada en `evidencia/ci-v1.0.2.json`, `gradle-v1.0.2.txt`, `junit-build-v1.0.2.md`, `junit-emulador-v1.0.2.md`, `emulador-v1.0.2.txt`, `update-v1.0.2.json` y `distribution-v1.0.2-local.txt`.

[Descargar artefacto de evaluación](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46979690322/artifacts/15658716822): `RestaurantPro-Movil-v1.0.2-Pruebas.apk` y `delivery.json`.

- SHA-256 APK: `d02d67c59abf29f07b828e8ab99edd3e7159e2fcc72ab738656ee1f04429b0e8`.
- Certificado de evaluación SHA-256: `5893142b19da401e056cc8a998accc5abb569191ee771a6901aaefb179940305`.

 Una prueba breve con pantalla apagada en emulador no equivale a Doze prolongado, dos equipos físicos, multicast de un router real ni restricciones de todos los fabricantes.

## Instalación conservando datos

Se mantiene la limitación de firma documentada en [Versiones y actualizaciones](VERSIONES_Y_ACTUALIZACIONES.md): sin la clave exacta de la instalación anterior no se garantiza instalar encima. No desinstalar una app con datos sin exportar y verificar primero un respaldo externo con su contraseña. Esta versión no borra datos para eludir una incompatibilidad de firma.

**Incompatibilidad confirmada con el artefacto v1.0.1 anterior** (run 46968527024, certificado `450d652ceea44353dbda0eab3a8b3347a1c113d735afed5b5c91e06dced8ff14`): el certificado de v1.0.2 es distinto. Android no permite reemplazar directamente esa instalación. No se debe presentar este archivo como actualización directa de aquel binario. Sigue pendiente configurar la firma permanente en Secrets, acción bloqueada para esta integración (403). Conservar la app existente con sus datos hasta contar con una transición respaldada y verificada; no desinstalar para forzar el instalador.
