# Android autónomo — arquitectura y límites de la implementación

Fecha: 2026-12-02. Documento de implementación, no certificación comercial.

## Estructura

- `android/core`: lógica Kotlin/JVM pura para importes enteros, cantidades en milésimas, descuentos, IVA, propina, asignación FEFO y framing UTF-8/LF acotado.
- `android/app/data`: Room, 22 entidades, DAO y SQLite propia `restaurant-pro.db`, WAL, claves foráneas. Versión inicial 1; no reutiliza SQLite Windows ni tiene una migración de datos Windows.
- `domain`: repositorio con transacciones Room, exclusión de mantenimiento, permisos, PBKDF2 y recibos de idempotencia. No es una separación Clean completa por casos de uso: UI y protocolo todavía acceden a DAO para lecturas.
- `ui`: Compose Material 3, Navigation, ViewModel y StateFlow. Azul/blanco/gris, variante oscura y composiciones adaptables por ancho. La existencia de una pantalla no equivale a aceptación UX.
- `network`: servidor local TCP, servicio foreground, sesiones, contrato compatible explícito y cliente remoto de la misma APK. Una conexión por petición JSON terminada en LF. Principal no requiere PC ni cloud.
- `printing`: generación ESC/POS y transportes TCP, Bluetooth SPP y USB bulk. Pendiente matriz física por fabricante/modelo.
- `backup`: snapshot lógico consistente de SQLite, configuración y medios; manifiesto SHA-256, exportación AES-GCM y restauración transaccional. WorkManager genera copias locales, que no sustituyen exportación fuera del dispositivo.

## Datos y reglas

Dinero `Long` en centavos, cantidad `Long` en milésimas y redondeo HALF_EVEN. Android no reproduce la precisión de cuatro decimales de recetas Windows; necesita decisión y pruebas de migración antes de equivalencia total.

El cobro requiere caja abierta y autorización administrativa. La transacción contiene venta, partidas, consumo FEFO, puntos, comanda cuando corresponde y recibo de operación. Reintentar el mismo identificador con otros datos se rechaza. Una venta sin existencias se bloquea por defecto; permitir negativos es una configuración explícita.

Las modificaciones usan `maintenanceGate` y `Room.withTransaction`. La restauración también usa esa exclusión. Hay índices únicos y claves foráneas; el esquema generado debe revisarse en CI. No existe `fallbackToDestructiveMigration`. Las migraciones futuras no se consideran resueltas por tener versión 1: requieren nuevas `Migration` y pruebas con datos históricos.

## Modos de una sola APK

- Principal: configuración del restaurante, administración, POS, SQLite y servidor TCP local opcional.
- Mesero: credenciales y dirección de la principal, catálogo remoto, envío con pendiente persistido antes de transmitir y confirmación únicamente tras ACK positivo.
- Cocina: pedidos remotos y cambio de estado con revisión esperada.

El cliente integrado exige las sesiones ampliadas Android. **Todavía no se garantiza que este cliente nuevo pueda iniciar sesión en Windows.** La compatibilidad perseguida con las APK mesero/cocina existentes es otra dirección: que esas APK puedan conectar al servidor Android, usando las 19 acciones originales. Falta probar sus binarios/versiones concretos; el corpus de referencia no sustituye esa validación.

## Seguridad operativa

Administrador inicial definido por el usuario; claves PBKDF2-HMAC-SHA256 con sal aleatoria y 200 000 iteraciones. Las sesiones remotas son de duración limitada y se invalidan al desactivar un usuario. Los PIN antiguos sin sesión son un modo compatible opcional, desactivado por defecto, con token compartido. TCP legado no ofrece TLS: usar solo red local aislada y confiable. No publicar el puerto 5510 en Internet.

Los respaldos automáticos internos no están cifrados por la aplicación; la exportación protegida sí. Los permisos administrativos son de rol, no existe aún un editor granular de permisos equivalente a todos los requisitos comerciales.

## Construcción reproducible

JDK 17, Android SDK 35, Gradle wrapper 8.9, AGP 8.7.3, Kotlin 1.9.25. Desde `android`:

```sh
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
./gradlew :app:connectedDebugAndroidTest
```

El segundo comando exige dispositivo o emulador. CI usa un emulador API 30; no representa dos tabletas físicas ni certifica impresoras. La versión release sin los cuatro secrets de firma es no firmada y no es un instalador comercial. Las publicaciones por tags `android-v*` necesitan build y pruebas instrumentadas exitosos y los secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.

El SDK se localiza por ruta absoluta o se instala desde las herramientas oficiales en el runner. El sandbox de edición no tiene acceso a los repositorios Android; por eso se compila Android en GitHub Actions, no se inventa un resultado local. Los últimos 58 KB del log se publican en un check diagnóstico para poder leer fallos desde la API de GitHub.
