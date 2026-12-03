# Estado verificable de Android

Actualizado: 2026-12-02. Implementación parcial; **no es entrega comercial completa**.

## Entrega v1.0.4 Oficial — firma permanente verificada

[Descargar **RestaurantPro-Movil-v1.0.4-Oficial**](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/47002595956/artifacts/15670417177). Extraer `RestaurantPro-Movil-v1.0.4-Oficial.apk`; el JSON adjunto es metadato técnico, no respaldo.

- Paquete `com.restaurantpro.android`, versión `1.0.4`, código `10004`. Sin cambios funcionales respecto a v1.0.3: se añade política de firma permanente y nombre Oficial.
- Certificado proporcionado por el propietario, fijado y comprobado con `apksigner`: `9edcc06f1d002e3540893bfe8aa591407daca9a063f67a4328140a09df891d42`. La firma ya no está pendiente; los avisos siguientes son históricos.
- Release firmado **sin depuración**, `production=true`. No se publicó el instalador de pruebas junto a esta entrega.
- [CI aprobado](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/47002595956): build/lint, **33 JVM + 8 Python**, suite debug API 30 **30 aprobados, 0 fallos y 1 omitido intencional**; reemplazo de referencia reconstruida con misma clave de tests también aprobado. Las pruebas en dispositivo son de la variante debug, no instalación del release firmado en hardware.
- La primera instalación oficial no puede reemplazar APK históricas firmadas con otra clave. Desde esta clave permanente, conservarla para futuras actualizaciones con versión creciente y migraciones compatibles.
- [Guía y evidencia de firma oficial](FIRMA_OFICIAL.md). No desinstalar instalaciones con datos/pedidos sin respaldo/conciliación. No implica certificación comercial completa ni hardware físico.

## Histórico: v1.0.3

### v1.0.3 — inicio directo en tabletas compartidas

[Descargar **RestaurantPro-Movil-v1.0.3-Pruebas**](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46988609338/artifacts/15664655233); extraer `RestaurantPro-Movil-v1.0.3-Pruebas.apk`. Revisión `f07ebef`, código `10003`.

- Después de configurar, el acceso de mesero/cocina muestra usuario/PIN y elección de rol, sin repetir IP/token/búsqueda. La configuración permanece detrás de **Cambiar principal / conexión**.
- Distintos usuarios pueden autenticar en la misma tableta; el servidor sigue validando sus roles. Sin Recordar no se preselecciona al último usuario. Cambiar nombre borra el PIN de otro usuario; un error del mismo usuario no lo borra.
- Reconoce preferencias existentes, no persiste sesiones y conserva los pedidos pendientes y su identidad original. Un proceso nuevo o Salir exige autenticar; no se fuerza cierre de sesión al minimizar con un borrador.
- [CI completo aprobado](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46988609338): **33 JVM + 8 Python**, **30 instrumentados aprobados, 0 fallos y 1 omitido intencional**; reemplazo de referencia reconstruida con misma firma también aprobado.
- [Guía y evidencia v1.0.3](INICIO_DIRECTO_PERSONAL.md). El protocolo y la principal no cambian para esta mejora. No hace falta reinstalar la principal v1.0.2.
- **Firma de evaluación distinta de v1.0.2:** no puede reemplazar directamente aquel instalador. Firma permanente aún pendiente; no desinstalar con datos o pedidos pendientes para forzar instalación.

## Histórico: v1.0.2

### v1.0.2 — acceso y principal con pantalla apagada

[Descargar **RestaurantPro-Movil-v1.0.2-Pruebas**](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46979690322/artifacts/15658716822); extraer `RestaurantPro-Movil-v1.0.2-Pruebas.apk`. Revisión `d2e9457`, código `10002`.

- PIN conservado al reintentar; opción de recordar usuario/contraseña cifrados para los tres roles; búsqueda de principal automática en la pantalla de conexión.
- Servicio de primer plano con locks de CPU/Wi-Fi, sin mantener la pantalla encendida, liberación al detener y reinicio controlado tras recuperación del proceso por Android. Doze/OEM requieren revisar ajustes de batería; no reinicia tras apagado/forzar cierre.
- Lectura TCP con buffer y plazo de login de 30 segundos, sin rebajar PBKDF2 ni reenviar pedidos automáticamente. La causa exacta del timeout del usuario no se midió en hardware.
- [CI completo aprobado](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46979690322): **33 JVM + 8 Python**, **26 instrumentados aprobados, 0 fallos y 1 omitido intencional**; escenario de reemplazo separado también aprobado. Incluye prueba de pantalla apagada breve con TCP loopback y prueba de inicio de búsqueda automática con resultado controlado. Sin prueba física entre equipos/router ni reposo prolongado.
- **Firma distinta de la APK v1.0.1 enlazada anteriormente:** Android no permitirá reemplazar directamente aquel binario. La firma permanente sigue pendiente por falta de permiso de Secrets (403). No desinstalar una instalación con datos; conservarla hasta disponer de respaldo exportado/verificado y transición segura.
- [Guía y evidencia v1.0.2](ACCESO_Y_REPOSO.md); evidencia técnica en `evidencia/*v1.0.2*`.

## Histórico: v1.0.1

### v1.0.1 — nombre, créditos y conservación de datos

[Descargar **RestaurantPro-Movil-v1.0.1-Pruebas**](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46968527024/artifacts/15651854176); extraer `RestaurantPro-Movil-v1.0.1-Pruebas.apk`. Revisión `769f2c8`, código de versión `10001`, identificador `com.restaurantpro.android` sin cambios.

- Nombre visible **Restaurant Pro Móvil**, versión en créditos y diagnóstico del servidor.
- Créditos: **Creada por nathanael Pacheco**, **Contacto: 986 110 7921**.
- [CI completo aprobado](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46968527024): build/lint, **33 JVM**, **8 Python de distribución**, **20 instrumentados aprobados, 0 fallos y 1 omitido intencionalmente**. La prueba omitida en la suite general se invocó por separado tres veces para preparar/verificar/retirar la fixture de actualización; esas tres invocaciones también pasaron.
- **Reemplazo real v0.1.0 → v1.0.1 aprobado en emulador API 30**, sin desinstalar/limpiar entre versiones: ventas, clientes, catálogo, inventario, recetas, fotos, configuración, credenciales, DataStore y recibos conservados. Ambas APK se reconstruyeron con la misma clave de pruebas del job; **no certifica la firma de APK históricas descargadas**.
- **Firma permanente pendiente:** la integración no permite configurar Secrets (403). Esta entrega es de evaluación; no se garantiza actualización sobre la APK instalada por el usuario ni una cadena estable entre nuevas compilaciones de evaluación. No desinstalar con datos sin respaldo exportado y verificado.
- Evidencia: `evidencia/ci-v1.0.1.json`, `gradle-v1.0.1.txt`, `junit-build-v1.0.1.md`, `junit-emulador-v1.0.1.md`, `emulador-v1.0.1.txt`, `update-v1.0.1.json` y `distribution-v1.0.1-local.txt` en esa misma carpeta.

[Política de versiones, firma y transición segura](VERSIONES_Y_ACTUALIZACIONES.md). Windows no se modificó. No se certifica hardware físico ni equivalencia comercial completa.

## Entrega previa: corrección LAN

**APK histórica `a99c903` — conexión Wi-Fi corregida:** distingue Wi-Fi/Ethernet de datos móviles/VPN, usa la red LAN aunque no tenga Internet y añade **Buscar principal por Wi-Fi**. [Descargar debug actualizado](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46954631693/artifacts/15646751979). Build/lint, **33 tests JVM y 18 instrumentados en API 30 aprobados**. [Guía, causas y evidencia](RED_LOCAL_WIFI.md). No se ha probado en el router ni entre los equipos físicos del usuario.

## Histórico de compilaciones anteriores


**Nueva APK `bfcb8c5`:** botón de mostrar/ocultar en contraseñas, confirmación, PIN y tokens; icono del usuario incorporado. [Descargar debug actualizado](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46939311189/artifacts/15638297440). Build/lint, 22 tests JVM y 15 instrumentados en API 30 aprobados. [Detalles y evidencia](ACTUALIZACION_CLAVES_ICONO.md). Los resultados históricos siguientes documentan la línea base anterior.

## Evidencia disponible

| Verificación | Resultado observado | Evidencia / límite |
|---|---|---|
| Fuente Windows inmutable | 205 archivos verificados por hash | `docs/auditoria/source-lock.json`; no se modificó Windows |
| Caracterización de referencia local | 33 aprobadas y 5 xfail estrictos | `docs/auditoria/evidencia/`; los xfail son defectos originales reproducidos |
| Herramientas de inventario locales | 5 aprobadas | Misma carpeta de evidencia de auditoría |
| Auditoría remota, incluida suite original intacta | Job completo exitoso | [run 46929902340](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46929902340); resuelve en CI la falta local de bibliotecas Qt. No se infiere aquí un conteo sin leer su XML |
| Núcleo Kotlin local con JDK 17 | 15 verificaciones aprobadas | `evidencia/core-local.txt`, programa reproducible `tools/android/VerifyCore.kt` |
| Núcleo Gradle remoto | 15 tests aprobados | `evidencia/junit-build-bed76ed.md`; el primer run `84a80e8` completó núcleo pero falló después en app, ya corregida |
| Compilación Android, lint y ensamblado de tests instrumentados | **Build exitoso** en 4 min 57 s; repetido exitosamente en `eae4c43` | [run 46931659365](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46931659365), commit `11a5ec6`; evidencia `evidencia/gradle-11a5ec6-final.txt` |
| Tests JVM | **22 aprobados, 0 fallos/errores/omitidos** | XML de CI: `evidencia/junit-build-bed76ed.md`; 15 `CommerceTest` + 7 `SecurityTest` |
| Tests Android instrumentados | **12 aprobados, 0 fallos/errores/omitidos en API 30** | Run `46932427534`, `evidencia/junit-emulador-eae4c43.md` y `evidencia/ci-eae4c43-jobs.json`; Room, transacciones, corpus 19 acciones, socket loopback, backup y bienvenida |
| APK debug generado / instalación | **APK debug generado** e instalado por tests en emulador; sin instalación física verificada | [Artefacto debug](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46932427534/artifacts/15633779693) (ZIP de 17 801 920 bytes); no es versión comercial |
| APK existentes y equipos físicos | No ejecutado | Sin binarios/versiones identificados ni tabletas/impresoras físicas en esta sesión |

El esquema generado por KSP/Room contiene **22 tablas** y se conserva en `android/app/schemas/com.restaurantpro.data.PosDatabase/1.json`. Es la versión inicial, no una prueba de migraciones futuras.

## Descargar la compilación de prueba

En [el run v1.0.4](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/47002595956), sección **Artifacts**, descarga `RestaurantPro-Movil-v1.0.4-Oficial` y extrae `RestaurantPro-Movil-v1.0.4-Oficial.apk`. GitHub puede pedir iniciar sesión. Es release con firma permanente verificada, distinta de las evaluaciones históricas. Consulta la guía y no desinstales una app con datos/pendientes para forzarla.

Los enlaces siguientes documentan compilaciones históricas; no son el instalador recomendado actual.

El artefacto `RestaurantPro-Android-release` de ese run existe, pero **no se ha verificado firma comercial** y no se ofrece como instalador de producción. No se ha publicado una release ni creado un tag de distribución.

El sandbox no puede descargar el almacenamiento de artefactos de Actions (redirección Azure bloqueada). Por eso aquí se enlaza el artefacto real de GitHub y no se adjunta un archivo local ficticio. Sus metadatos se comprobaron mediante la API de GitHub.

## Alternativas aplicadas a las limitaciones

1. Qt no cargaba localmente `libGL.so.1`: CI instala dependencias nativas y ejecuta la suite original sin modificar sus fixtures.
2. SDK/Gradle Android no se pueden descargar directamente desde este sandbox: se usa runner remoto con SDK oficial y JDK 17.
3. La acción inicial `setup-android` falló: se reemplazó por localización absoluta de `sdkmanager` y fallback a herramientas oficiales. El siguiente run llegó efectivamente a KSP y a compilación Kotlin.
4. Los logs de Actions redirigen a almacenamiento no accesible desde el sandbox: se publica el diagnóstico Gradle como GitHub Check legible por API, además de artefactos de informes.
5. Se ejecutó el núcleo Kotlin de verdad con compilador 1.9.25 y JDK 17 local, sin confundirlo con una compilación de la app Android.

## Errores encontrados y corregidos

- Literales Kotlin sin espacios alrededor de `else` y paréntesis de formularios que enviaban la lambda al callback equivocado.
- Ramas `when` no exhaustivas dentro del constructor de listas Compose.
- Inferencia de mesa como objeto JSON por colisión entre `error()` del protocolo y `kotlin.error()`.
- Campo «recibido» inválido ya no se convierte silenciosamente en pago exacto: bloquea el botón y explica el error. Efectivo insuficiente también se señala antes de enviar; el repositorio conserva su validación transaccional.
- Se incluyó el módulo `core` que un patrón anterior de `.gitignore` omitía accidentalmente.

Estas correcciones no certifican por sí solas que todos los flujos funcionen.

## Pendientes que bloquean aceptación comercial

- Completar la matriz funcional: comandas manuales/extras y cobro/reconciliación de comandas existentes; borradores tras muerte del proceso; permisos granulares; alertas atendidas/pospuestas; reportes de rendimiento y exportaciones XLSX/PDF; mantenimiento/reset y ayuda offline.
- Revisar todas las reglas de equivalencia, especialmente precisión de recetas, identidad/permisos del modo legado, nombres de proveedores y snapshots completos del ticket.
- Validar migraciones entre futuras versiones y restauración en otra tableta, no solo en la misma instancia de prueba.
- Ejecutar pruebas de proceso muerto, cortes, fallo de almacenamiento, respuesta TCP perdida, catálogos grandes, concurrencia y conectividad multidispositivo real.
- Instalar/ejecutar las APK actuales contra Windows y Android, con registro de versión/hash, capturas de paquetes y resultados por acción.
- Ensayos físicos Bluetooth, USB OTG, Ethernet/Wi-Fi, 58/80 mm, logo, código de página, corte y cajón. «Bytes enviados» no significa «ticket impreso».
- Auditar seguridad, UX/accesibilidad, batería/Doze/OEM y ciclo de vida del foreground service en API 26–35.
- Ampliar la cobertura de compilación/lint/tests ya exitosos y validar instalación/actualización en hardware real. La publicación comercial requiere firma privada del propietario configurada por Secrets, nunca credenciales en chat.

## Operación de evaluación

[Guía de instalación y prueba en tableta](PRUEBA_EN_TABLETA.md).
