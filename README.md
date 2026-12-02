# Restaurant Pro Android

**Objetivo: RESTAURANT PRO — PREMIUM TABLET POS**, nativo e independiente de Windows,
con datos propios, operación offline y tableta principal como servidor local.

> **Estado actual: auditoría técnica (fase 1 en curso). No hay todavía aplicación
> Android, APK instalable ni producto comercial entregado.** No es una APK cliente
> de Windows ni se presenta un prototipo como versión terminada.

La fuente funcional es [Restaurant-Pro Windows](https://github.com/natopacheco28-oss/Restaurant-Pro),
fijada para esta auditoría al commit `c88ac12ed48dee2b1be521694e23f5bf637beacf`.
No se ha modificado ese repositorio ni su ejecutable. Su código no será una
dependencia de ejecución de Android; solo una referencia verificable de migración.

## Entrega de auditoría

- [Informe, reglas reales, hallazgos y puerta de salida](docs/auditoria/AUDITORIA.md).
- [Matriz de equivalencia funcional y pruebas](docs/auditoria/MATRIZ_EQUIVALENCIA.md).
- [Contrato de las 19 acciones TCP existentes](docs/auditoria/CONTRATO_TCP.md).
- [Pruebas ejecutadas, reproducción y límites](docs/auditoria/PRUEBAS.md).
- [Inventario de operaciones con enlaces al código original](docs/auditoria/INVENTARIO_GENERADO.md).
- [Esquema v10: columnas, índices y claves foráneas](docs/auditoria/schema-v10.json).

Resultados: **33 pruebas positivas de caracterización + 5 de herramientas aprobadas**;
**5 fallos esperados estrictos** reproducen defectos críticos de la referencia.
La suite original completa quedó **bloqueada por falta de `libGL.so.1`** durante
su recolección. No se han ejecutado pruebas Android ni pruebas en hardware.

## Reproducir la línea base

Python 3.11:

```bash
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements-audit.txt
.venv/bin/python tools/fetch_windows_source.py
.venv/bin/python tools/audit_windows.py
.venv/bin/python -m pytest tests/audit tests/tooling -q -rxX
```

La descarga se guarda en `.audit-source/windows` (ignorada por Git), verifica los
205 archivos por SHA-256 y nunca utiliza una base de datos de un restaurante.
El inventario ejecuta las migraciones originales sobre una SQLite temporal.
`auditoria.yml` configura la repetición en CI; **no es aún un build Android**.

## Orden de trabajo y criterio de entrega

1. **Auditoría — en curso:** completar revisión semántica de UI/controladores,
   suite original y decisiones de compatibilidad/seguridad. Ver pendientes del informe.
2. Inventario validado y arquitectura Android — pendiente.
3. Diseño visual completo y adaptativo — pendiente.
4. Reglas de negocio, Room y migraciones — pendiente.
5. Aplicación principal Kotlin/Compose — pendiente.
6. Servidor local Android — pendiente.
7. Compatibilidad con APK existentes — pendiente, requiere sus versiones concretas.
8. Impresión/periféricos Android — pendiente.
9. Pruebas funcionales/emuladores/multidispositivo — pendiente.
10. GitHub Actions Android, firma y APK — pendiente.
11. Documentación operativa y entrega comercial — pendiente.

La implementación futura vivirá en `/android`, con Kotlin, Compose Material 3,
MVVM, StateFlow, Room, DataStore y servicios locales. No dependerá del EXE, una
PC, la base Windows, Firebase ni servidores externos para operar. En modo
principal, la tableta deberá permanecer encendida para atender a meseros/cocina.

No se dará una fase por terminada por tener carpetas, pantallas decorativas o
un workflow sin ejecutar. Venta, inventario, puntos, respaldo, permisos y
confirmación de operaciones necesitan pruebas; los periféricos y las APK
existentes necesitan además validación real identificada y documentada.
