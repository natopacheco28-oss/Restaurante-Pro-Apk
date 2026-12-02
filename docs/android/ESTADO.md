# Estado verificable de Android

Actualizado: 2026-12-02. Implementación parcial; **no es entrega comercial completa**.

**Última APK `a99c903` — conexión Wi-Fi corregida:** distingue Wi-Fi/Ethernet de datos móviles/VPN, usa la red LAN aunque no tenga Internet y añade **Buscar principal por Wi-Fi**. [Descargar debug actualizado](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46954631693/artifacts/15646751979). Build/lint, **33 tests JVM y 18 instrumentados en API 30 aprobados**. [Guía, causas y evidencia](RED_LOCAL_WIFI.md). No se ha probado en el router ni entre los equipos físicos del usuario.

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

En [este run](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46932427534), sección **Artifacts**, descarga `RestaurantPro-Android-debug`, extrae `app-debug.apk` e instálalo **solo en un equipo de prueba sin datos reales**. La compilación y el job de emulador finalizaron con éxito. El artefacto fue generado de `eae4c43` (mismo código de aplicación que `11a5ec6`, con diagnóstico CI ampliado). GitHub puede pedir iniciar sesión para descargar artefactos.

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
