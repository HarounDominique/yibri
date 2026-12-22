---
slug: yibri
spec: SPEC-yibri.md
status: approved
---

## Implementation Roadmap

- [x] Phase 1 — Configuración reproducible del plugin y motor determinista con coincidencias de prefijo, frecuencia, límites y ranking (satisfies: SPEC-yibri.md#tech-stack y #comportamiento). RED/GREEN con pruebas unitarias del motor; ejecutar `./gradlew test`. El diseño esencial está definido en la especificación.
- [x] Phase 2 — Integración de Java PSI, catálogo de patrones y extracción de fragmentos del proyecto con adaptación de variables y caché invalidable (satisfies: SPEC-yibri.md#comportamiento y #success-criteria). RED/GREEN con fixtures Java, verificar el prefijo, los tipos, la visibilidad y los cambios de proyecto; ejecutar `./gradlew test`.
- [ ] Phase 3 — Registro del proveedor de autocompletado en línea, cancelación, entrega del ZIP y comprobación en el IDE (satisfies: SPEC-yibri.md#objective y #success-criteria). RED/GREEN del proveedor y pruebas de flujo; ejecutar `./gradlew test buildPlugin verifyPluginStructure verifyPlugin`, probar el ZIP en una instancia aislada y registrar los resultados.

## Execution State

**Build Status**: NOT_STARTED
**Current Phase**: 2
**Current Step**: 6/6
**Step Attempts**: {2: 1, 3: 1, 4: 1}
**Last Block Rule**: none
**Can Resume**: YES

## Deviations

La versión mínima de compatibilidad se fija en 2026.3.1 (build 263.8311.190), correspondiente al SDK local verificado.

## Evidencia

- La especificación única fue aprobada por el usuario el 2026-12-22.
- El equipo local tiene IntelliJ IDEA 2026.3.1 y su JBR 25. La compilación de desarrollo puede apuntar a esa instalación para reducir descargas.

- Fase 1: RED por ausencia del motor; GREEN de las seis pruebas, incluida la corrección del límite tras aplicar indentación. Revisión independiente sin bloqueantes. Gradle wrapper 9.8.2, Kotlin 2.4.21 y plugin Gradle 2.20.1.
- Fase 2: RED por ausencia del servicio Java; pruebas de integración con fixtures Java, adaptación de variables, actualizaciones del proyecto, exclusión de saltos y declaraciones incompatibles. Tras revisión y correcciones, 15 pruebas aprobadas en total. La caché se invalida con cambios de contenido, raíces y estructura VFS.
