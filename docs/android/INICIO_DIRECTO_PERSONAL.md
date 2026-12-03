# v1.0.3 — inicio directo en tabletas de meseros y cocina

Fecha: 2026-12-02. Versión `1.0.3`, código `10003`, identificador `com.restaurantpro.android` sin cambios.

## Flujo de uso

1. **Primera configuración:** elegir mesero/cocina, buscar la principal por Wi-Fi o indicar su IP/puerto, introducir token de red y autenticar un usuario registrado. La búsqueda automática sigue disponible en esta configuración.
2. **Después de configurarla:** una nueva ejecución de la app, cerrar sesión o volver al acceso después de perder la sesión presenta **Iniciar sesión**, no el formulario de conexión. IP, puerto y token quedan guardados.
3. Seleccionar **Mesero** o **Cocina**, escribir el usuario y PIN personal y pulsar **Iniciar sesión**. La identidad la valida la principal; la tableta no queda asignada al primer usuario.
4. Otra persona puede usar la misma tableta: pulsar **Salir** al entregar el equipo e ingresar sus propias credenciales. El rol debe coincidir con el registrado en Personal de la principal.
5. **Cambiar principal / conexión** abre expresamente la configuración de red cuando sea necesario. **Volver al inicio de sesión** descarta los cambios no guardados del formulario de red. Un timeout o PIN equivocado no obliga a configurar la red de nuevo.

Las tabletas ya configuradas en v1.0.2 se reconocen por su destino y usuario de un acceso anterior guardado; no necesitan un nuevo asistente ni un restablecimiento. No se basa esta detección en un secreto de sesión persistido: las sesiones continúan solo en memoria.

Una sesión aún activa al minimizar y volver a la app no se cierra arbitrariamente, para no destruir un borrador durante un cambio de aplicación. Para entregar una tableta a otra persona se debe usar **Salir**. Una ejecución nueva desde proceso cerrado sí requiere autenticar; no hay entrada automática.

## Identidad y seguridad

- Sin **Recordar usuario y contraseña**, el acceso simplificado empieza con usuario/PIN vacíos; no toma el último usuario como dueño del equipo.
- Se conserva la opción de recordar cifrada de v1.0.2, separada por rol y principal. Autocompletar no inicia sesión: sigue siendo necesaria la pulsación y validación en la principal.
- Cambiar el nombre escrito borra el PIN del formulario para no combinar un usuario nuevo con la clave recordada de otra persona. Un fallo o reintento con el mismo usuario no borra lo escrito.
- Elegir Cocina/Mesero no concede permisos; el servidor sigue verificando usuario, PIN y rol.
- El destino de una conexión nueva o modificada se guarda después de completar autenticación y carga inicial de datos. Un fallo conserva la conexión previa y el formulario actual.
- Las operaciones pendientes no se borran al cambiar de usuario o rol. El acceso muestra un aviso y la conciliación sigue exigiendo el usuario/destino originales; no se reasigna un pedido a quien reciba después la tableta.
- El arranque espera leer la configuración de dispositivo antes de elegir pantalla, evitando mostrar por un instante el modo principal por defecto.

## Datos y compatibilidad

La modificación es del cliente y su interfaz; el protocolo enviado no cambia. No se necesita reinstalar la principal v1.0.2 para este cambio de acceso. Sin cambios del esquema Room, de las rutas de archivos ni de las claves DataStore existentes. Se mantienen el servidor con protección de reposo, las mejoras de red, créditos, icono y mostrar/ocultar contraseñas. Windows no se modifica. No se añaden servicios externos ni dependencia de Internet para operar en LAN.

La firma permanente sigue pendiente. El reconocimiento de configuración previa presupone una actualización con firma compatible que conserve DataStore; una instalación nueva no puede recuperar por sí sola las preferencias privadas de una app desinstalada. Un aumento de versión o este cambio de interfaz no soluciona firmas distintas: no desinstalar una app con datos para forzar la instalación. Consultar [Versiones y actualizaciones](VERSIONES_Y_ACTUALIZACIONES.md).

## Validación

Pruebas añadidas:

- `RemoteSignInTest`: configuración persistida reconocida, ejecución nueva sin sesión, acceso simplificado sin IP/token/búsqueda, cambio entre los dos roles y apertura/cancelación explícita de configuración.
- `LoginFieldsTest.anotherUserDoesNotInheritRememberedPin`: cambio de usuario sin heredar PIN recordado.
- `PosIntegrationTest.sharedTabletAuthenticatesDifferentStaffAndRolesWithoutReconfiguringOrLosingPending`: dos meseros y cocina autentican en el mismo cliente TCP, conserva el destino y pendiente, rechaza conciliar con otra identidad y permite diferir el guardado de conexión.

[CI 46988609338](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46988609338), revisión `f07ebef`, **completo exitoso**:

- Build/lint en 6 min 20 s; **33 pruebas JVM y 8 Python de distribución aprobadas**.
- Suite API 30: **31 casos, 30 aprobados, 0 fallos/errores y 1 omitido intencional**. La fixture de actualización omitida en la suite general se ejecutó por separado (`seed`, `verify`, `cleanup`), con las tres invocaciones aprobadas.
- Las cuatro pruebas nuevas listadas arriba pasaron. Se repitieron también red local, PIN conservado, credenciales cifradas, servidor con pantalla apagada, respaldo, créditos y operaciones de negocio.
- Reemplazo de referencia reconstruida v0.1.0 a v1.0.3 con misma clave de pruebas y datos conservados aprobado; no prueba compatibilidad de firma con el binario distribuido anteriormente.
- Evidencia: `evidencia/ci-v1.0.3.json`, `gradle-v1.0.3.txt`, `junit-build-v1.0.3.md`, `junit-emulador-v1.0.3.md`, `emulador-v1.0.3.txt`, `update-v1.0.3.json` y `distribution-v1.0.3-local.txt`.

[Descargar evaluación v1.0.3](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46988609338/artifacts/15664655233): ZIP con `RestaurantPro-Movil-v1.0.3-Pruebas.apk` y `delivery.json`.

- SHA-256 APK: `9eb3aedfcb069b1d0cda4b541d536a673c1ccf0c132a39b521774ad35b5dd439`.
- Certificado de evaluación SHA-256: `645adacb45343ee6b95e824fba6b56dc64ab519cdda73e1fc87333b1efd563af`.
- La firma es distinta de la evaluación v1.0.2 enlazada anteriormente (`5893142b19da401e056cc8a998accc5abb569191ee771a6901aaefb179940305`): **no puede reemplazar directamente aquel binario**. No desinstalar clientes con pendientes sin conciliarlos ni una principal con datos sin respaldo verificado. Para este cambio de interfaz no hace falta reinstalar la principal.

No se presenta una prueba de emulador como validación con equipos físicos. El usuario informó que la versión anterior ya funcionaba en sus equipos; no se atribuye a la nueva versión una prueba física que no se ha realizado.
