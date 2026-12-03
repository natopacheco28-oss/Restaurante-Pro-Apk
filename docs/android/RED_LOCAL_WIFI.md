# Corrección de conexión entre principal, meseros y cocina por Wi-Fi

Fecha: 2026-12-02. Revisión de aplicación: `a99c903`.

## Problemas identificados en el código anterior

1. La principal listaba todas las IPv4 de `ConnectivityManager.allNetworks`, sin distinguir Wi-Fi/Ethernet de telefonía o VPN. Una IP de datos móviles podía confundirse con la dirección de la tableta en el establecimiento.
2. El cliente aplicaba `InetAddress.isSiteLocalAddress` como si eso demostrara pertenencia a la LAN. Ese método reconoce rangos privados tradicionales, no la topología real. Por ejemplo, rechaza direcciones `100.64.0.0/10` y direcciones no RFC1918 aunque estén en el mismo enlace Wi-Fi.
3. El socket utilizaba la red predeterminada de Android. Con Wi-Fi sin Internet, Android puede preferir datos móviles y una IP local válida no resulta alcanzable por esa ruta.
4. La IP y el puerto se introducían únicamente a mano; no había búsqueda de principales.

Estos son fallos comprobados por inspección y regresiones automatizadas; no se conoce la IP concreta utilizada por el usuario ni se ha inspeccionado su router.

## Qué cambia

- `LocalNetwork` selecciona redes Wi-Fi/Ethernet reales, excluye telefonía y VPN, y no exige que tengan Internet ni validación de conectividad externa.
- La principal muestra esas direcciones con tipo de enlace y prefijo, actualizadas cada tres segundos. Hay fallback explícito para interfaces locales de hotspot/Ethernet en fabricantes que no las exponen mediante ConnectivityManager.
- `LanIpv4` analiza cuatro octetos decimales estrictos, sin DNS. Permite una IP del enlace detectado aunque no sea RFC1918 y contempla rangos privados, enlace local y CGNAT en redes internas enrutadas.
- No se desactiva toda la validación: se rechazan loopback, direcciones especiales, multicast/broadcast, sintaxis inválida y direcciones públicas ajenas al enlace. No se acepta la ruta predeterminada como prueba de pertenencia a la LAN.
- Cada conexión usa el `SocketFactory` de la red Wi-Fi/Ethernet seleccionada, no la red celular predeterminada. Para interfaces hotspot sin objeto `Network`, se enlaza explícitamente la dirección de origen local.
- El servicio de la principal anuncia `_restaurantpro._tcp.` mediante Android NSD/DNS-SD, con el **puerto realmente abierto**, incluido fallback 5511–5515. No publica token, PIN ni contraseñas.
- En meseros/cocina aparece **Buscar principal por Wi-Fi**. La búsqueda dura diez segundos y devuelve nombre, IPv4 y puerto seleccionables. Se mantiene el acceso manual si el router bloquea mDNS/multicast.
- Descubrir o seleccionar un anuncio no autentica la principal ni confirma pedidos. El usuario todavía debe introducir token, cuenta y PIN, y recibir una respuesta válida del servidor. La cola pendiente y los recibos de idempotencia conservan su comportamiento.
- Los errores de conexión indican IP/puerto y recomendaciones sobre servidor, red de invitados y aislamiento entre clientes. No se incluyen secretos en los errores.

## Cómo usar la APK corregida

1. Exporta un respaldo antes de actualizar una instalación cuyos datos necesites conservar. No desinstales sin respaldo si Android rechaza una actualización por firma diferente; las compilaciones debug no son una distribución con firma comercial estable.
2. Instala la revisión corregida en la **principal y los equipos mesero/cocina**. Una APK descargada antes de esta revisión no incorpora estos cambios.
3. Conecta todos al Wi-Fi del establecimiento. No hace falta salida a Internet. Durante el diagnóstico desactiva VPN o permite explícitamente el acceso a LAN en ella.
4. En la principal, entra en **Red local**, guarda el token y pulsa **Activar**. Debe aparecer **SERVIDOR ACTIVO**, una dirección Wi-Fi/Ethernet y el puerto real.
5. En cada cliente, elige su modo y pulsa **Buscar principal por Wi-Fi**. Selecciona tu principal, introduce el mismo token y las credenciales creadas en Personal, y pulsa **Conectar e iniciar sesión**.
6. Si no aparece, escribe solo los cuatro números de la IP de la principal, sin `http://`, y el puerto mostrado. No introduzcas la IP del router, la IP pública obtenida en una web ni la dirección del propio mesero.
7. Prueba primero catálogo/mesas y después una sola comanda de evaluación. Confirma que aparece en la principal/cocina y verifica cambios de estado. Si hay un pedido pendiente, concílialo/reinténtalo con el mismo identificador; no crees otro para forzar una confirmación.

## Si el router impide comunicar los equipos

Que dos equipos muestren el mismo nombre de Wi-Fi no garantiza que el router permita tráfico entre ellos. Desactiva **AP/client isolation**, aislamiento de invitados o restricciones equivalentes, o utiliza una LAN interna permitida por el administrador. La búsqueda DNS-SD usa mDNS (UDP 5353); el pedido usa el puerto TCP indicado en la principal (por defecto 5510). Si solo se bloquea mDNS, la entrada manual puede funcionar. Si se bloquea TCP entre clientes, la aplicación no puede saltarse esa política.

No habilites redirección de puertos hacia Internet. TCP sigue sin TLS: utilizar exclusivamente una red del negocio confiable, no la red de clientes. Reservar por DHCP la IP de la principal ayuda al acceso manual tras reiniciar el router; la búsqueda puede resolver una dirección nueva.

## Validación y límites

- Añadidas 11 pruebas JVM de política IPv4: RFC1918, CGNAT, IP no privada realmente on-link, selección de interfaz, direcciones inválidas/especiales, subred/broadcast y ausencia de LAN. Una ruta `/0` no habilita Internet arbitrario.
- Añadidas pruebas instrumentadas para conectar un socket mediante la interfaz LAN detectada en el emulador, login/catálogo a través del conector y metadatos del anuncio (puerto y ausencia de credenciales).
- El test de login usa transporte loopback controlado; no es una prueba de radio Wi-Fi ni de descubrimiento multicast entre dos dispositivos.
- No se ha ejecutado una prueba con dos tabletas físicas en el Wi-Fi del usuario. El descubrimiento real y las políticas específicas de su router requieren esa comprobación. No se promete atravesar aislamiento de clientes, VPN de bloqueo o VLAN sin rutas autorizadas.
- [Run 46954631693](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46954631693) **exitoso**: compilación debug/release, lint, **33 tests JVM y 18 instrumentados en API 30**, sin fallos, errores ni omitidos.
- Evidencia: `evidencia/junit-build-a99c903.md`, `evidencia/junit-emulador-a99c903.md` y `evidencia/ci-a99c903-jobs.json`.
- [Descargar APK debug corregida](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46954631693/artifacts/15646751979) (ZIP de 18 352 007 bytes). Extraer el ZIP e instalar `app-debug.apk`. No es una release comercial firmada.
