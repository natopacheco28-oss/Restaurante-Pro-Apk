# Restaurant Pro Android

Aplicación Kotlin/Compose en [`android/`](android), con datos SQLite propios y modos principal, mesero y cocina. El objetivo es operar un restaurante desde una tableta, sin PC, EXE ni servicios cloud para las operaciones locales.

> **En desarrollo y validación. No se ha certificado como producto comercial completo.**
> Hay implementación de POS, administración, inventario, red local, respaldos e impresión; tener código no demuestra equivalencia funcional ni compatibilidad con equipos reales. El estado verificable está en [Estado y pruebas](docs/android/ESTADO.md).

## APK oficial firmada

[Descargar **Restaurant Pro Móvil v1.0.4 Oficial**](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/47002595956/artifacts/15670417177). Firma permanente del propietario verificada y variante sin depuración. [Firma, pruebas y transición desde APK anteriores](docs/android/FIRMA_OFICIAL.md). No se puede reemplazar directamente una APK histórica con certificado diferente; conservar datos/pendientes hasta completar una transición respaldada.

## Código y documentación

- [Arquitectura, construcción y límites Android](docs/android/ARQUITECTURA.md).
- [Estado verificable, pruebas y pendientes](docs/android/ESTADO.md).
- [Guía de instalación y evaluación en tableta](docs/android/PRUEBA_EN_TABLETA.md).
- [Actualización: botón de mostrar claves e icono del usuario](docs/android/ACTUALIZACION_CLAVES_ICONO.md).
- [Corrección Wi-Fi, IP de la principal y búsqueda automática](docs/android/RED_LOCAL_WIFI.md).
- [Inicio directo de sesión en tabletas compartidas de meseros y cocina](docs/android/INICIO_DIRECTO_PERSONAL.md).
- [Acceso, recordar credenciales, búsqueda automática y principal con pantalla apagada](docs/android/ACCESO_Y_REPOSO.md).
- [Versiones, nombres de APK, créditos y actualización sin perder datos](docs/android/VERSIONES_Y_ACTUALIZACIONES.md).
- [Matriz Windows → Android](docs/auditoria/MATRIZ_EQUIVALENCIA.md).
- [Auditoría de la referencia Windows](docs/auditoria/AUDITORIA.md).
- [Contrato de las 19 acciones TCP](docs/auditoria/CONTRATO_TCP.md).
- [Pruebas de caracterización de Windows](docs/auditoria/PRUEBAS.md).
- [Inventario completo de referencia](docs/auditoria/INVENTARIO_GENERADO.md).

La referencia funcional es [Restaurant-Pro Windows](https://github.com/natopacheco28-oss/Restaurant-Pro), fijada al commit `c88ac12ed48dee2b1be521694e23f5bf637beacf`. No se ha modificado ese repositorio, su ejecutable ni sus bases de datos. Android no lo necesita en ejecución.

## Compilar Android

Con JDK 17 y Android SDK 35:

```sh
cd android
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest
# Con un emulador o dispositivo conectado:
./gradlew :app:connectedDebugAndroidTest
```

El debug se genera en `android/app/build/outputs/apk/debug/`. El release es **no firmado** si no se configuran los secrets descritos en la arquitectura. El workflow [Android - tests y APK](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/workflows/android.yml) publica artefactos únicamente cuando existen; un workflow fallido no equivale a una APK.

**Compilación de prueba disponible:** [descargar artefacto debug](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46954631693/artifacts/15646751979). Ese run pasó build y emulador API 30. Extrae el ZIP y usa `app-debug.apk` solo para evaluación, no producción.

## Alcance implementado, pendiente de aceptación

- Configuración inicial local, administrador, tema claro/oscuro y navegación adaptable.
- POS, caja, catálogo/fotos/recetas, clientes/puntos, proveedores/gastos, personal y mesas.
- Almacén: insumos, kardex, caducidades, sin movimiento y compras/recepción FEFO.
- Venta con inventario, puntos y recibo idempotente dentro de una transacción Room.
- Servidor TCP local con servicio foreground, sesiones y modo compatible explícito para clientes antiguos.
- Respaldos internos y exportación/restauración cifrada con configuración y medios.
- Reportes locales/CSV, preview de ticket y transportes ESC/POS Bluetooth/USB/TCP.

**Todavía hay brechas importantes:** compatibilidad con APK reales, pruebas multidispositivo e impresoras, migraciones futuras, ACL granular, flujos completos de comandas/manuales y cobro, alertas, exportaciones XLSX/PDF, restauración de borradores y otros puntos de la matriz. No se presentan como terminados.

## Reproducir auditoría de Windows

```sh
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements-audit.txt
.venv/bin/python tools/fetch_windows_source.py
.venv/bin/python tools/audit_windows.py
.venv/bin/python -m pytest tests/audit tests/tooling -q -rxX
```

La descarga de referencia permanece ignorada en `.audit-source/windows`; verifica 205 archivos por SHA-256 y trabaja con SQLite temporal, no con datos de un restaurante. La limitación local de Qt se resolvió para CI instalando sus bibliotecas nativas: el run [46929902340](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46929902340), que incluye la suite original intacta, terminó con éxito.

No se afirmarán pruebas físicas basándose en emuladores ni se llamará «terminado» a un conjunto de pantallas o a una compilación aislada.
