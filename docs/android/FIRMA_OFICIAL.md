# Firma permanente y entrega Oficial

La primera versión preparada con esta política es **v1.0.4**, código **10004**, paquete `com.restaurantpro.android`.

## Certificado del propietario

El propietario proporcionó esta huella **pública** SHA-256 de su certificado:

```text
9E:DC:C0:6F:1D:00:2E:35:40:89:3B:FE:8A:A5:91:40:7D:AC:A9:A0:63:F6:7A:43:28:14:0A:09:DF:89:1D:42
```

Está fijada en `android/signing-certificate.sha256`. No es una clave privada ni sirve por sí sola para firmar. No cambiarla para aceptar otra clave sin evaluar la continuidad de actualizaciones.

La clave privada y sus contraseñas se suministran únicamente mediante los cuatro Secrets del repositorio, configurados por el propietario: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`. No se versionan en Git, no se publican en logs y el workflow elimina el keystore temporal al terminar.

## Nombre y controles

- Entrega al usuario: **`RestaurantPro-Movil-v1.0.4-Oficial.apk`**.
- Artefacto ZIP: **`RestaurantPro-Movil-v1.0.4-Oficial`**, con la APK y `delivery.json`.
- El nombre visible en Android continúa siendo **Restaurant Pro Móvil**, con versión y créditos existentes.
- Se compila la variante release sin depuración, firmada con la clave del propietario.
- `apksigner verify --print-certs` debe verificar el instalador y su huella debe coincidir con la fijada. También se comprueban paquete, versión y código.
- Con firma permanente configurada no se publica el instalador de evaluación `-Pruebas`. Las compilaciones debug siguen existiendo internamente para tests automatizados; no se las renombra como oficiales.
- Si no hay firma permanente, el workflow no puede producir ni publicar un instalador `-Oficial`. Una variante sin firma no se ofrece como instalador.

**Oficial** identifica la distribución designada por el propietario, no una certificación de Google Play ni de equivalencia comercial/hardware. Los pendientes funcionales de `ESTADO.md` permanecen vigentes.

## Actualizaciones

Desde esta primera instalación firmada con la clave permanente, las nuevas versiones deben mantener **la misma clave dentro del mismo keystore**, paquete y almacenamiento, aumentar `versionCode` y `versionName`, y aportar migraciones no destructivas si cambia el esquema de datos.

Las APK históricas de evaluación tenían certificados distintos. La firma permanente **no permite actualizar directamente esas instalaciones**. No desinstalar una principal con datos sin exportar y verificar un respaldo externo y su contraseña, ni un cliente con pedidos sin conciliar. El cambio de firma exige una transición inicial respaldada; no se borra información automáticamente para sortear la protección de Android.

Conservar copias seguras y cifradas del keystore y contraseñas bajo control del propietario. Cambiar contraseñas no exige cambiar la clave privada; generar otra clave sí rompe la continuidad de firma. No compartir esos archivos o valores por chat.

## Evidencia

[CI 47002595956](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/47002595956), código `6e58412`: **completo exitoso**.

- Compilación/lint: `BUILD SUCCESSFUL`, 2 min 59 s.
- **33 tests JVM y 8 Python de distribución aprobados**.
- Suite instrumentada API 30: **31 casos, 30 aprobados, 0 fallos/errores y 1 omitido intencional**. La fixture de reemplazo se ejecutó por separado: seed/verify/cleanup exitosos.
- APK release: firma verificada por `apksigner`, `production=true`, `debuggable=false`, certificado idéntico a la huella pública del propietario.
- Solo se publicó el instalador **Oficial**; el debug de tests no se publicó como entrega.
- SHA-256 del archivo APK: `bd53e371ca99b62b21ddabf381ddab2ef65dcd5d739daab1acc50ae2b5d80cbd`.
- [Descargar ZIP oficial](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/47002595956/artifacts/15670417177) (12 118 537 bytes): `RestaurantPro-Movil-v1.0.4-Oficial.apk` y `delivery.json`. GitHub puede requerir iniciar sesión.
- Logs, XML y JSON: `evidencia/*v1.0.4-oficial*`.

**Alcance de pruebas:** la suite instrumentada y el reemplazo utilizan reconstrucciones debug con la misma clave temporal del job; no instalan el binario release firmado con la clave permanente. La firma y metadatos del release sí se verificaron sobre la APK oficial compilada. No se atribuye a esta entrega una instalación física o actualización entre dos versiones oficiales todavía inexistentes.

La firma permanente ya está configurada y verificada; los avisos de firma pendiente en guías de v1.0.1–v1.0.3 describen su situación histórica. Mantener siempre la misma clave para la próxima entrega.
