# Mostrar/ocultar claves e icono de la aplicación

Fecha: 2026-12-02. Código de aplicación: `bfcb8c5`.

## Cambios

- Nuevo componente Compose `PasswordField` con icono de ojo para mostrar/ocultar el texto sin modificar el valor introducido.
- Se aplica al acceso de administrador, configuración inicial (clave y confirmación), acceso de mesero/cocina (PIN y token) y todos los formularios con `FormField.secret`: personal, red, cambio de clave y exportación/restauración de respaldos.
- Cada campo mantiene su visibilidad de forma independiente. Al salir del campo de la composición y volver a abrirlo se inicia oculto. La visibilidad no se persiste con `rememberSaveable` ni DataStore.
- El botón tiene descripción accesible «Mostrar contraseña: [campo]» / «Ocultar contraseña: [campo]». Se conserva el teclado de tipo contraseña incluso con el texto visible.
- Icono del lanzador tomado de la imagen proporcionada por el usuario, sin regenerarla con IA ni reemplazar su diseño: `android/branding/restaurant-pro-movil.png`.
- Recursos en cinco densidades, variante redonda y adaptativa para Android 8+. El icono adaptativo centra el arte dentro de su zona segura sobre fondo azul oscuro.

El botón del ojo no cambia las reglas de validación: «Clave» y «Confirmar clave» deben coincidir, mientras que el token de red es independiente.

## Regenerar iconos

Con Pillow instalado:

```sh
python tools/android/generate_launcher_icons.py
```

El script utiliza la imagen original conservada dentro del repositorio. No toma archivos temporales ni necesita Internet para generar los recursos.

## Validación

- XML del manifiesto y recursos analizados correctamente.
- Tamaños de icono clásico/redondo comprobados: 48, 72, 96, 144 y 192 píxeles.
- Añadidos tres tests Compose (`PasswordFieldTest`): alternancia sin modificar la clave, independencia de confirmación/token y ocultación al volver a abrir el campo.
- [Run 46939311189](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46939311189) **exitoso**: compilación debug/release, lint, **22 tests JVM y 15 tests instrumentados en emulador API 30**, sin fallos, errores ni omitidos. Incluye los tres tests nuevos de mostrar/ocultar.
- Evidencia XML: `evidencia/junit-build-bfcb8c5.md` y `evidencia/junit-emulador-bfcb8c5.md`. Son pruebas de emulador, no de un teléfono físico.
- [Descargar el artefacto debug actualizado](https://github.com/natopacheco28-oss/Restaurante-Pro-Apk/actions/runs/46939311189/artifacts/15638297440): extraer el ZIP e instalar `app-debug.apk`.

Para ver estos cambios hay que instalar la APK generada de esta revisión o una posterior. La APK descargada antes de este cambio no se actualiza sola. Exporta un respaldo antes de actualizar una instalación con datos que necesites conservar; no desinstales para actualizar sin respaldarlos.
