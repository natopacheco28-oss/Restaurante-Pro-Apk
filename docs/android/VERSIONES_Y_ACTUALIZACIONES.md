# Nombre, versión, créditos y actualizaciones conservando datos

Fecha: 2026-12-02. Primera versión con esta política: **v1.0.1**, `versionCode=10001`.

## Distribución actual v1.0.4 Oficial

**Firma permanente del propietario configurada y verificada.** [Descarga, huella fijada, controles y evidencia](FIRMA_OFICIAL.md). El instalador es `RestaurantPro-Movil-v1.0.4-Oficial.apk`, código 10004. Los avisos de firma pendiente/403 de este documento describen el estado histórico de las evaluaciones; la compilación ahora consume correctamente los Secrets suministrados por el propietario. No cambia la incompatibilidad de firma con binarios históricos ya instalados.

## Evaluación previa v1.0.3

La evaluación anterior es **v1.0.3 / 10003**. [Inicio directo en tabletas de meseros y cocina](INICIO_DIRECTO_PERSONAL.md) documenta descarga, pruebas e incompatibilidad de la firma temporal con v1.0.2. La mejora del cliente no requiere reinstalar la principal v1.0.2.

## Evaluación previa v1.0.2

La evaluación anterior es **v1.0.2 / 10002**. [Acceso, recordar credenciales, búsqueda automática y reposo](ACCESO_Y_REPOSO.md) documenta su descarga, validación y límites. La firma de su APK es distinta de la v1.0.1 distribuida: no se puede instalar directamente encima de aquel binario. Esta incompatibilidad no se corrige renombrando el archivo. La política siguiente se introdujo en v1.0.1 y conserva su evidencia histórica.

## Nombre y créditos

- Nombre visible: **Restaurant Pro Móvil**.
- Una sola fuente de versión: `android/version.properties`.
- APK de distribución: **`RestaurantPro-Movil-v1.0.1.apk`**, únicamente con firma permanente verificada.
- APK de evaluación: **`RestaurantPro-Movil-v1.0.1-Pruebas.apk`**. No se entrega con el nombre `app-debug.apk`, aunque internamente Gradle siga utilizando nombres técnicos para compilar y probar.
- La variante sin firma se compila para comprobaciones, pero **no se publica como instalador**.
- El botón **Créditos y versión** está disponible en el acceso, el asistente y la barra superior (icono de información). Muestra:
  - `Versión v1.0.1`;
  - **Creada por nathanael Pacheco**;
  - **Contacto: 986 110 7921**.

Cada APK entregada al usuario después de esta versión debe subir `versionName` y `versionCode` antes de distribuirse. Por ejemplo, `1.0.2` / `10002`. Repetir una compilación durante pruebas no constituye una nueva versión distribuida. Los tags de publicación deben coincidir: `android-v1.0.1`.

## Qué exige Android para reemplazar una instalación

1. **Mismo identificador:** permanece `com.restaurantpro.android`. No se crea una app diferente para cada versión.
2. **Misma clave de firma:** no basta con utilizar el mismo nombre de archivo, alias o nombre de certificado. La clave privada debe ser la misma.
3. **Número de versión creciente:** `10001` es mayor que el `1` de las APK anteriores. Android puede rechazar una actualización o bajada de versión, sin borrar los datos existentes.
4. **Datos y esquema compatibles:** la base sigue en `restaurant-pro.db`, las preferencias siguen en DataStore `device`, y las fotos conservan sus rutas internas. El esquema Room no cambió por añadir créditos y versión: sigue siendo v1. No hay `fallbackToDestructiveMigration` ni borrado de datos en el arranque.

Instalar una actualización válida encima de la anterior conserva el directorio privado de la aplicación. No es necesario desinstalar. Las futuras modificaciones de tablas deberán añadir migraciones Room no destructivas y sus pruebas: aumentar la versión de la APK no reemplaza una migración de base de datos.

**Sigue siendo recomendable exportar un respaldo antes de actualizar.** La aplicación no puede garantizar conservación frente a averías del dispositivo, falta de almacenamiento, pérdida de la clave o una desinstalación voluntaria.

## Límite de las APK de evaluación anteriores

Las APK históricas se firmaron como compilaciones de evaluación en runners temporales. No se conservó una clave de distribución permanente de esas primeras APK. Por ello **no puede garantizarse que una nueva APK tenga el certificado de la que ya está instalada**.

No se puede arreglar esa incompatibilidad renombrando la APK ni generando otra clave con el mismo alias. Android la rechaza por seguridad. No se implementa ningún intento de eludir esa protección ni un borrado automático para forzar instalación.

Si se conserva la clave privada exacta de una instalación anterior, se puede reutilizar como firma permanente. Si no se conserva, la transición inicial puede requerir **exportar un respaldo desde la app antigua, comprobar que el archivo se guardó fuera de la app y conservar su clave**, y después una instalación de la distribución estable con restauración. **No indicar desinstalar antes de tener ese respaldo verificado.** Las actualizaciones posteriores de esa distribución estable deben conservar su firma y no necesitan repetir esta transición.

La APK `-Pruebas` sigue siendo para evaluación: su clave temporal no constituye una cadena permanente de actualizaciones. No confundir la prueba automatizada descrita abajo con compatibilidad de firma del binario instalado en el teléfono del usuario.

## Firma permanente: configuración única del propietario

La integración de esta sesión devuelve **HTTP 403 `Resource not accessible by integration`** al intentar acceder a la configuración de Secrets del repositorio. Se puede modificar y compilar el código, pero **no se ha podido provisionar una clave permanente en Secrets**. Nunca compartir contraseñas, archivos de firma privados ni tokens por el chat.

El propietario debe usar una clave existente válida o generar una **una sola vez**, en un equipo seguro con JDK:

```sh
keytool -genkeypair -keystore RestaurantPro-Produccion.jks \
  -storetype JKS -alias restaurantpro -keyalg RSA -keysize 3072 -validity 36500
```

`keytool` solicita las contraseñas de manera interactiva. Guardar el keystore y sus contraseñas en copias cifradas independientes bajo control del propietario. **No versionar el keystore en Git ni publicarlo como artefacto de Actions.** No generar una clave nueva en cada compilación.

En el repositorio, **Settings → Secrets and variables → Actions → Repository secrets**, configurar:

- `ANDROID_KEYSTORE_BASE64`: contenido del keystore convertido a Base64;
- `ANDROID_KEYSTORE_PASSWORD`: contraseña del almacén;
- `ANDROID_KEY_ALIAS`: alias utilizado (por ejemplo `restaurantpro`);
- `ANDROID_KEY_PASSWORD`: contraseña de esa clave.

Para obtener el certificado público:

```sh
keytool -list -v -keystore RestaurantPro-Produccion.jks -alias restaurantpro
```

Copiar **solo los 64 dígitos hexadecimales del SHA-256 público**, con o sin separadores `:`, en `android/signing-certificate.sha256`, conservando los comentarios si se desea. Ese archivo **no contiene la clave privada**. La huella se fija una vez; no actualizarla silenciosamente para aceptar una clave distinta.

El workflow:

- consume los Secrets y elimina el archivo de keystore temporal al finalizar;
- genera la variante de distribución sin habilitar depuración;
- verifica firma con `apksigner`, identificador, versión, `versionCode` y coincidencia con la huella fijada;
- no publica una variante sin firma como APK instalable;
- rechaza una firma de distribución distinta de la huella fijada;
- exige firma y tests exitosos antes de publicar un tag de release.

Hasta completar esta configuración no se debe presentar la APK de evaluación como una distribución con actualizaciones garantizadas.

## Prueba real de reemplazo sin desinstalar

El workflow de emulador incorpora un escenario JUnit invocado por separado antes de la suite general:

1. Reconstruye el código histórico `a99c903` (v0.1.0, código 1) y el código actual, ambos con **la misma clave de pruebas de ese job**.
2. Verifica mismo identificador/certificado y aumento de versión.
3. Instala la referencia en un emulador vacío y crea negocio, catálogo, cliente, receta, lote, inventario, caja, venta, comanda, foto, recibo idempotente y preferencias.
4. Ejecuta **`adb install -r -t`** de la nueva APK, sin desinstalar, sin permitir downgrade y **sin limpiar datos entre instalaciones**.
5. Comprueba que siguen los datos, credenciales, foto y preferencias. Registra el resultado JSON.
6. Solo después de registrar la prueba se retira la fixture de evaluación para poder ejecutar el test de bienvenida sobre una base sin configurar.

La clase de esa prueba existe **solo en la APK de tests**, nunca en el instalador de la aplicación. Se niega a preparar la fixture si encuentra un restaurante ya configurado. No es una herramienta de mantenimiento ni debe ejecutarse sobre un equipo con datos reales.

Esta prueba verifica conservación de datos entre esos códigos en emulador. **No recupera el certificado histórico de las APK ya descargadas**, no representa hardware físico y no sustituye pruebas de migraciones de esquemas futuros.

## Reproducción y evidencia

```sh
python -m unittest discover -s tests/distribution -v
cd android
./gradlew :app:stageNamedApks
python ../tools/android/apk_distribution.py
```

Los archivos nombrados y `delivery.json` quedan en `android/app/build/distributions/`. El manifiesto de entrega incluye hashes SHA-256 de APK/certificado y distingue evaluación de producción, sin secretos.

Los tests locales de distribución verifican rechazo de cambio de paquete, de certificado y de versión no creciente, además del bloqueo de una huella de producción sin configurar. Resultados observados en [run 46968527024](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46968527024), revisión `769f2c8`:

- Compilación/lint exitosos; 33 JVM y 8 Python de distribución aprobados.
- Suite general API 30: 21 casos, **20 aprobados, 0 fallos/errores y 1 omitido**. El omitido es la fixture de actualización, que requiere argumentos y se ejecuta por separado.
- Tres invocaciones explícitas JUnit aprobadas: `seed`, `verify`, `cleanup`. Reemplazo **v0.1.0/code1 → v1.0.1/code10001** con `adb install -r -t`, misma firma de pruebas y datos conservados.
- Evidencia JSON: [`evidencia/update-v1.0.1.json`](evidencia/update-v1.0.1.json); XML y logs en `evidencia/*v1.0.1*`.
- [Artefacto de evaluación](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46968527024/artifacts/15651854176): `RestaurantPro-Movil-v1.0.1-Pruebas.apk` y `delivery.json`.
- SHA-256 APK: `690e3aacbd1d3d3f966898015a3ded35704a70ad9b9c0ba194ebf445d62a21cf`.
- SHA-256 certificado de esa APK: `450d652ceea44353dbda0eab3a8b3347a1c113d735afed5b5c91e06dced8ff14` (**evaluación**, no clave permanente).

La variante sin firma aparece en el manifiesto de compilación para diagnóstico pero no está incluida en el artefacto de instalación. La prueba de emulador reconstruye la app en su job; no utiliza ni recupera las claves históricas. No se efectuó prueba física en la tableta del usuario.
