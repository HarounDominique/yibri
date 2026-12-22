---
slug: yibri
spec: SPEC-yibri.md
status: approved
---

## Implementation Roadmap

- [ ] Phase 1 — Configuración reproducible del plugin y motor determinista con coincidencias de prefijo, frecuencia, límites y ranking (satisfies: SPEC-yibri.md#tech-stack y #comportamiento). RED/GREEN con pruebas unitarias del motor; ejecutar `./gradlew test`. El diseño esencial está definido en la especificación.
- [ ] Phase 2 — Integración de Java PSI, catálogo de patrones y extracción de fragmentos del proyecto con adaptación de variables y caché invalidable (satisfies: SPEC-yibri.md#comportamiento y #success-criteria). RED/GREEN con fixtures Java, verificar el prefijo, los tipos, la visibilidad y los cambios de proyecto; ejecutar `./gradlew test`.
- [ ] Phase 3 — Registro del proveedor de autocompletado en línea, cancelación, entrega del ZIP y comprobación en el IDE (satisfies: SPEC-yibri.md#objective y #success-criteria). RED/GREEN del proveedor y pruebas de flujo; ejecutar `./gradlew test buildPlugin verifyPluginStructure verifyPlugin`, probar el ZIP en una instancia aislada y registrar los resultados.

## Execution State

**Build Status**: NOT_STARTED
**Current Phase**: —
**Current Step**: —
**Step Attempts**: {2: 0, 3: 0, 4: 0}
**Last Block Rule**: none
**Can Resume**: YES

## Deviations

Ninguna.

## Evidencia

- La especificación única fue aprobada por el usuario el 2026-12-22.
- El equipo local tiene IntelliJ IDEA 2026.3.1 y su JBR 25. La compilación de desarrollo puede apuntar a esa instalación para reducir descargas.
