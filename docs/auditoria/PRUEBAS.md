# Evidencia y reproducción

> **Actualización 2026-12-02:** este documento conserva la evidencia de la auditoría inicial.
> Ya existe implementación Android parcial y compilación debug exitosa; no es aún aceptación comercial.
> La suite original Windows completó con éxito en CI run `46929902340`.
> Consulta [estado actual de Android](../android/ESTADO.md) y [arquitectura](../android/ARQUITECTURA.md)
> para distinguir código escrito, compilación, emulador y pruebas físicas.

Fecha de ejecución: **2026-12-02**. Referencia Windows fija en `source-lock.json`.
Entorno: Linux x86_64, Python 3.11, SQLite de Python; dependencias exactas en
`evidencia/python-dependencies.txt` y `requirements-audit.txt`.

## Resultado real

| Ejecución | Resultado | Evidencia |
|---|---|---|
| Fuente | 205 archivos verificados SHA-256 | `source-lock.json`; test tooling |
| Inventario | 1.554 símbolos; 426 funciones de prueba detectadas | `symbols.json`, `INVENTARIO_GENERADO.md` |
| Migraciones temporales | Esquema v10, 19 tablas, integridad ok y FK sin errores | `schema-v10.json`; caracterización |
| Caracterización sobre servicios Windows reales | **33 passed, 5 xfailed** | `evidencia/characterization.txt` y `.xml` |
| Validación de manifiesto, corpus, inventario y esquema | **5 passed** | `evidencia/tooling.txt` y `.xml` |
| Suite original completa, sin cambios | **Bloqueada**, exit 2: 5 errores de importación durante recolección (`libGL.so.1`) | `evidencia/windows-pytest.txt` y `.xml` |
| Workflow de auditoría nuevo | Configurado, **no ejecutado en GitHub en esta entrega** | `.github/workflows/auditoria.yml` |
| Gradle/JDK/Android SDK/emulador | No disponibles aquí; no se ejecutaron | No hay informe de Android |

Los 5 xfail son estrictos y solo admiten `AssertionError`: si aparece una excepción
imprevista de infraestructura, la prueba falla en lugar de esconderla como defecto
conocido. Si el defecto desaparece inesperadamente, XPASS también falla. Son pruebas
de **garantías requeridas que Windows no cumple**, no requisitos comerciales aprobados.

### Qué cubren las 33 pruebas positivas

- Diecinueve acciones del dispatcher original, cada una con base temporal aislada,
  personal con PIN/roles, producto con foto, cliente, mesa y comanda reales.
- TCP IPv4 loopback real: JSON UTF-8/newline, cierre tras primera petición y error
  de JSON malformado. Puerto efímero exclusivo para el arnés; no certifica 5510 Android.
- Token previo a las acciones, foto JPEG/Base64/tamaño y cambio de versión de menú.
- Snapshot de 85 comandas frente a incremental limitado a 80; error en snapshot enorme.
- Propiedad/restablecimiento idempotente/baja de usuario, revocación, IDs no reutilizados.
- Entrada inválida de user_status sin falso mensaje de usuario eliminado.
- Cálculos de venta/descuento/impuesto/propina/cambio/corte.
- Rollback real de venta/consumo cuando falla una partida posterior por FK.
- FEFO con dos caducidades, sugerencia de compra y conversión no repetible secuencial.
- Renombrado proveedor, gasto y cambio de condición de alerta atendida.
- Migraciones repetibles, integridad/FK, puntos de compra y baja de cliente sin borrar venta.
- Generación de bytes ESC/POS de prueba, corte y cajón **sin impresora**.

El arnés utiliza Database, migraciones, SignalBus QtCore, servicios, MenuSync y
ComandaServer **originales**. No usa una base falsa ni mocks de operaciones de negocio.
Se utiliza QCoreApplication en lugar de ejecutar una UI Qt. Dos pruebas de defectos
inyectan explícitamente un fallo de puntos o una barrera de concurrencia para hacer
reproducible el riesgo; no sustituyen los demás efectos ni las transacciones reales.

### Cinco defectos reproducidos

1. Repetir new_comanda con el mismo operation_id crea otra comanda.
2. Fallar el registro de puntos deja la venta ya cobrada.
3. Copiar `.db` abierto en WAL pierde datos confirmados del WAL.
4. Sin login, un ID/rol declarado basta para modificar un estado de comanda.
5. Dos creaciones intercaladas pueden devolver el mismo MAX(id), aunque existen dos filas.

## Reproducir desde un checkout limpio

Las herramientas usan Python 3.11. La descarga solo consulta GitHub, y verifica
**todos** los archivos antes de escribir la copia de referencia. Un destino parcial
se rechaza; no se sobreescribe ni repara a ciegas. Apartar ese directorio de caché
parcial antes de reintentar; nunca tocar `.git` ni bases reales.

```bash
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements-audit.txt
.venv/bin/python tools/fetch_windows_source.py
.venv/bin/python tools/audit_windows.py
.venv/bin/python -m pytest tests/audit -q -rxX --junitxml=characterization.xml
.venv/bin/python -m pytest tests/tooling -q --junitxml=tooling.xml
```

`fetch_windows_source.py` y `audit_windows.py` solo necesitan biblioteca estándar;
pytest y la caracterización necesitan las dependencias indicadas. La extracción
rechaza enlaces, rutas fuera del destino, archivos no inventariados, duplicados,
hashes incorrectos y tamaños excesivos. La referencia no contiene código Android.

Para la **suite original**, instalar además las librerías nativas Qt en un entorno
Linux que permita esos paquetes. La referencia ya lo hace en su workflow mediante
`libegl1 libgl1 libxkbcommon0 libfontconfig1 libdbus-1-3`. `QT_QPA_PLATFORM=offscreen`
no sustituye esas bibliotecas. No modificar fixtures originales para convertir un
bloqueo en un supuesto éxito.

```bash
ROOT="$PWD"
cd .audit-source/windows
QT_QPA_PLATFORM=offscreen "$ROOT/.venv/bin/python" -m pytest -q \
  --junitxml="$ROOT/windows-results.xml"
```

El workflow `auditoria.yml` prepara esas bibliotecas y ejecuta inventario,
caracterización, herramientas y suite original intacta. No tiene `continue-on-error`,
no firma nada, no publica releases y no se presenta como workflow Android completo.
Aún se debe observar una ejecución real de GitHub antes de afirmar que funciona allí.

## Matriz de certificación pendiente (no sustituible por pruebas Python)

| Área | Evidencia necesaria antes de venta |
|---|---|
| Instalación / asistente | APK en instalación limpia, todos los pasos, admin y recuperación por cierre |
| Room / migraciones | Pruebas instrumentadas cada versión con datos y corrupción controlada |
| Caja / fidelidad / FEFO | Casos monetarios de borde, fallos inyectados, concurrencia, corte y conciliación |
| Principal autónoma | Operar sin PC, sin Internet y sin cuenta externa; reinicio y pérdida de energía |
| Servidor Android | Servicio/puerto/IP/notificación, Doze, restricciones/OEM, arranque/parada/error de bind |
| Multitableta Wi-Fi | Principal + mesero + cocina en red sin Internet; desconexión, ACK perdido y reconexión |
| Compatibilidad cruzada | APK mesero/cocina identificadas por versión/hash → servidor Windows y Android |
| Impresión | Modelos reales 58/80 mm, Bluetooth, USB OTG y red; acentos/logo/corte/cajón |
| Respaldos | Crear con ventas concurrentes, restaurar en otra tableta, verificar imágenes/ajustes/historial |
| Seguridad | ACL en servicios locales/red, sesiones revocadas, límites, logs sin PIN/token/datos sensibles |
| UX | Teléfono/tableta, claro/oscuro, accesibilidad, rotación, acciones y errores recuperables |
| Distribución | JDK/SDK/Gradle fijados, tests, debug/release firmada por Secrets, artifact y tag verificados |

No se dispone de dispositivos, impresoras ni APK clientes existentes en esta entrega.
No se ha probado físicamente Windows, Wi-Fi, Bluetooth, USB ni ninguna tableta.
