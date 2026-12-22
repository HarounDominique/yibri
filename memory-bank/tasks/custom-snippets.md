---
slug: custom-snippets
spec: SPEC-yibri.md
status: approved
---

## Implementation Roadmap

- [x] Phase 1 — Persistencia local y pantalla de ajustes de snippets (satisfies: SPEC-yibri.md#snippets-personalizados-030). Pruebas RED/GREEN de activadores, persistencia, configuración y cambios.
- [x] Phase 2 — Vista previa, sustitución del activador con Tab, cancelación y ZIP 0.3.0 (satisfies: SPEC-yibri.md#verificación-de-snippets-personalizados). Pruebas funcionales del editor y verificación binaria.

## Execution State

**Build Status**: DONE
**Current Phase**: 2
**Current Step**: 6/6
**Step Attempts**: {2: 1, 3: 1, 4: 1}
**Last Block Rule**: none
**Can Resume**: YES

## Deviations

Ninguna.

## Evidencia

- Decisiones funcionales confirmadas por el usuario en el formulario de requisitos (activadores personalizados, pantalla de ajustes, bloque completo en gris con Tab).
- La rama de partida contiene el catálogo 0.2.0, commit b8bf1bb.
- Fase 1: RED por ausencia del servicio; GREEN de 32 pruebas incluyendo persistencia XML multilínea y ajustes Apply, Reset y Cancel. Revisión independiente sin bloqueantes. Configuración de snippets local sin sincronización. Se amplió la espera de los fixtures inline existentes para ejecuciones con el IDE frío.
- Fase 2: RED del proveedor sin expansión personalizada; GREEN de las pruebas nativas de escritura del activador, bloque completo de más de seis líneas, Tab, Esc, deshacer agrupado, miembros de clase, activador de un carácter y exclusión de comentarios, text blocks, texto plano y líneas con código posterior. Revisión independiente sin bloqueantes.
- Corrección de integración: el motor nativo todavía observa el rango insertado durante su evento after-insert. La eliminación segura del activador se realiza en el siguiente evento de interfaz, usando marcadores de rango, validación de ambos textos y el mismo grupo de deshacer.
- `./gradlew --offline -PidePath="$HOME/Applications/IntelliJ IDEA.app" test buildPlugin verifyPluginStructure verifyPlugin` con JBR 25: código de salida 0, 40 pruebas superadas, ajustes indexados como «Yibri Snippets», ZIP válido y Plugin Verifier 1.411 «Compatible» con IU-263.8311.190.
- ZIP exacto `build/distributions/yibri-0.3.0.zip`, SHA-256 `dbd4bc313b5d88966a6e49e741d12d3a687d4ac8904d1eac03df13a07355e9d3`. Instalación aislada mediante extracción en `plugins_runIde` y arranque: «Loaded custom plugins: Yibri (com.yibri.java.predictive, 0.3.0)» con `com.intellij.modules.ultimate` deshabilitado y «No available licenses found». Instancia cerrada después de comprobar la carga.
- SDK de prueba IntelliJ IDEA 2026.3.1 macOS. No se repitió la prueba en otra versión de la rama 263 ni en otros sistemas operativos.
