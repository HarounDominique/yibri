# Spec — Yibri, autocompletado predictivo de Java

status: approved

## Objective

Crear un plugin de IntelliJ IDEA que, mientras se escribe código Java, proponga la continuación de una línea o de un fragmento mediante patrones deterministas. El usuario verá la sugerencia integrada en el editor, en gris, y podrá aceptarla con Tab. El MVP se entregará como un ZIP instalable localmente y funcionará con la edición gratuita del IDE.

### Supuestos y decisiones

1. Las fuentes se limitan a un pequeño catálogo de patrones Java y a los archivos Java del proyecto abierto. El catálogo permite ofrecer sugerencias desde un proyecto recién creado.
2. El motor funciona localmente, mediante reglas, coincidencias de prefijo y frecuencia. Se excluyen los modelos de IA, aprendizaje automático y servicios externos.
3. Java es el único lenguaje de código que se autocompleta. La implementación del plugin utilizará Kotlin para integrar las API con corrutinas de IntelliJ.
4. El nombre provisional es Yibri. El objetivo inicial es IntelliJ IDEA 2026.3, en modo gratuito. La máquina dispone de 2026.3.1 y la versión estable publicada es 2026.3.2.
5. El MVP se dedica al autocompletado en el editor. Su desactivación estará disponible mediante el gestor nativo de plugins.

### Comportamiento

- Al escribir un prefijo Java, se propone una continuación sintácticamente coherente con lo que ya está escrito. El catálogo cubre las palabras clave de sentencia de Java (`for`, `while`, `do`, `if`, `else`, `switch`, `try`, `catch`, `finally`, `throw`, `return`, `break`, `continue`) y `System.out.println`; cada una se expande en sus bloques más habituales, ordenados por frecuencia de uso y filtrados por el contexto (versión 0.2.0).
- También se recuperarán líneas, sentencias y pequeños bloques de código existentes en los archivos Java del proyecto. Las coincidencias más relevantes se ordenarán por prefijo, contexto, proximidad y frecuencia, con desempate determinista.
- Java PSI proporcionará información sobre el contexto sintáctico, las variables visibles, sus tipos y las referencias. Un fragmento podrá adaptar nombres de variables cuando exista una correspondencia compatible e inequívoca. Las referencias incompatibles o ambiguas harán que se descarte el candidato.
- Las sugerencias tendrán una o varias líneas, conservarán la indentación local y tendrán una longitud máxima inicial de seis líneas y 400 caracteres. Se mostrará únicamente la continuación del texto que ya escribió el usuario, respetando cualquier texto que exista después del cursor.
- Al aceptar con Tab se insertará la sugerencia mediante la acción de IntelliJ. Esc la descartará. Escribir otro carácter reevaluará la sugerencia. La autocompletación nativa del IDE seguirá disponible.
- Si faltan coincidencias fiables, el editor continuará sin sugerencia. El plugin se limita a posiciones de código en archivos Java editables y evita comentarios y literales de texto como contextos de inicio.
- La consulta se realizará sobre los índices o cachés locales del proyecto, con trabajo pesado fuera del hilo de interfaz, cancelación de peticiones obsoletas y actualización al cambiar los archivos. Se excluyen dependencias, bibliotecas y directorios de compilación.

### Ejemplo de adaptación

Código existente en un método del proyecto:

```java
if (user == null) {
    return;
}
```

En otro método `void`, si hay una variable compatible llamada `selectedUser` y se escribe `if (`, Yibri puede sugerir:

```java
if (selectedUser == null) {
    return;
}
```

Si hay varias sustituciones igualmente válidas, se descarta esa adaptación.

## Snippets personalizados (0.3.0)

Alcance confirmado por el usuario el 2026-12-22: activadores personalizados, una pantalla de ajustes dentro de IntelliJ y vista previa del bloque completo, aceptada con Tab.

- En Settings → Tools → Yibri Snippets se pueden crear, editar y eliminar parejas de activador y código Java multilínea. Los activadores son identificadores Java de una palabra, únicos y sensibles a mayúsculas. Se guardan en la configuración local del IDE y están disponibles en todos los proyectos Java.
- Cuando el usuario escribe exactamente el activador como único contenido de una línea de código, aparece el bloque asociado en gris. Tab reemplaza el activador por el bloque; Esc conserva el texto que estaba escrito. El código de la plantilla se trata como texto explícito del usuario y conserva su indentación relativa. Funciona en declaraciones y bloques de código Java, sin sugerencias dentro de comentarios ni cadenas.
- Los snippets personalizados pueden ocupar más de seis líneas y tienen prioridad en caso de coincidencia exacta. La predicción existente continúa en las demás posiciones, incluyendo el catálogo de Java de la versión 0.2.0.
- Los cambios se guardan mediante Apply/OK y se conservan tras reiniciar IntelliJ. Cancel descarta la edición pendiente. No se sincronizan con servicios remotos.
- Se reutilizan las API nativas de configuración persistente e inline completion de IntelliJ. El manejador de inserción comprueba el activador y el texto aceptado antes de reemplazarlo.

### Verificación de snippets personalizados

- [x] Crear, editar y eliminar un snippet mediante los ajustes, guardar y recuperar el estado tras recargarlo; validar activadores vacíos o duplicados.
- [x] Escribir `ejercicio1` y ver el código completo en gris. Tab sustituye el activador por el bloque, incluido uno de más de seis líneas; Esc descarta la sugerencia sin editar el documento.
- [x] Respetar indentación, texto existente, ámbito Java y las predicciones anteriores. Reconocer solamente un activador completo en su propia línea.
- [x] Construir un nuevo ZIP y comprobar las pruebas del editor, la estructura y el Plugin Verifier.

La versión 0.3.0 pasa 40 pruebas y Plugin Verifier declara compatibilidad con IU-263.8311.190. El ZIP se cargó en una instancia aislada con Ultimate deshabilitado.

## Tech Stack

- IntelliJ IDEA 2026.3.1 o actualización posterior de la rama `263`, con Java PSI y el plugin Java integrado (`com.intellij.java`).
- Kotlin 2.x para el código del plugin y JVM 25, correspondiente al runtime de la plataforma 2026.3.
- Gradle 9 y el plugin oficial IntelliJ Platform Gradle Plugin 2.x. El wrapper y la versión de plataforma se fijarán en el repositorio para reproducibilidad.
- `InlineCompletionProvider` y las acciones nativas de inline completion para visualizar, aceptar y cancelar sugerencias.
- Java PSI y utilidades de alcance de IntelliJ para analizar sintaxis y tipos. Se evaluará la reutilización de Live Templates cuando sus contextos y expansiones sean compatibles con las sugerencias en línea.
- Motor de coincidencias de código propio, pequeño y determinista. Se utilizarán las API de la plataforma para indexación, análisis, formato y edición siempre que cubran el caso.

## Commands

Comandos que se habilitarán mediante el wrapper de Gradle durante la implementación:

- `./gradlew test` — pruebas del motor y comportamiento con Java PSI.
- `./gradlew runIde` — arranque de una instancia de desarrollo aislada.
- `./gradlew buildPlugin` — producción del ZIP en `build/distributions/`.
- `./gradlew verifyPluginStructure` — comprobación de la estructura del plugin.
- `./gradlew verifyPlugin` — comprobación de compatibilidad binaria con la plataforma objetivo.

## Project Structure

```text
build.gradle.kts
settings.gradle.kts
src/main/kotlin/        Motor, contexto Java e integración con el editor
src/main/resources/     Descriptor META-INF/plugin.xml y patrones incluidos
src/test/kotlin/        Pruebas unitarias y de integración de IntelliJ
src/test/testData/      Archivos Java para las pruebas
memory-bank/           Especificación, tareas y evidencias de Seed
```

## Code Style

Kotlin idiomático, nombres descriptivos y funciones pequeñas. El motor usa datos simples y puede probarse sin abrir el IDE. Los detalles de IntelliJ se encapsulan en las clases que extraen contexto y exponen sugerencias.

```kotlin
data class PredictionCandidate(
    val text: String,
    val frequency: Int,
)
```

## Testing Strategy

- TDD con las pruebas del motor de coincidencias y ranking, incluyendo empates, prefijos incompletos, criterios de descarte y fragmentos multilínea.
- Pruebas funcionales usando fixtures Java del IntelliJ Platform SDK para validar la detección de lenguaje, resolución de variables, adaptación de nombres y tipos, la indentación y los cambios de proyecto.
- Prueba del flujo mediante el proveedor registrado en el editor, incluyendo cancelación e inserción. Complementar con la instancia de desarrollo y una prueba de instalación del ZIP usando el modo gratuito.
- Verificación de estructura y compatibilidad binaria del ZIP. Documentar la versión del IDE y el modo de licencia efectivamente probados.

## Boundaries

- Always: conservar el texto existente durante la sugerencia, utilizar las API de Java de IntelliJ, mantener el procesamiento local y verificar cambios con pruebas.
- Ask first: ampliar el alcance a otros lenguajes, otros proyectos o distribución pública.
- Never: modelos de IA, aprendizaje automático, envío de código, servicios de predicción remotos o dependencia de funciones Ultimate de pago.

## Success Criteria

- [x] En un proyecto nuevo, el usuario escribe `fo` o `for`, con una colección visible, y puede aceptar una propuesta de bucle compatible.
- [x] En un proyecto con código repetido, se ofrece una línea o bloque existente cuando coincide con el prefijo y el contexto.
- [x] Un fragmento con una variable puede adaptarse a otra de tipo compatible si la correspondencia es inequívoca. Se rechazan referencias que no se puedan resolver correctamente.
- [x] La sugerencia aparece en gris y Tab inserta el código esperado sin duplicar lo escrito. Esc permite continuar editando.
- [x] El formato respeta la indentación de destino; no se producen sugerencias en otros lenguajes ni se fuerza una sugerencia cuando no hay coincidencias fiables.
- [x] Los cambios en el código del proyecto se reflejan en las predicciones, sin consultas ni pausas apreciables en la interfaz por analizar todos los archivos en cada pulsación.
- [x] El ZIP se construye, supera las verificaciones y se instala localmente en IntelliJ IDEA 2026.3.1 o actualización posterior de la rama `263` con la funcionalidad gratuita.

## Verificación del MVP

Se verificó `0.1.0` en IntelliJ IDEA 2026.3.1 (build `263.8311.190`), con 19 pruebas, comprobación del ZIP y Plugin Verifier compatible. El archivo fue cargado en una instancia de desarrollo aislada que tenía deshabilitado Ultimate. La consulta del proyecto está acotada y se ejecuta en una acción de lectura cancelable fuera de la interfaz. No se realizó un benchmark cuantitativo de repositorios grandes ni una comprobación separada en 2026.3.2.

## Open Questions

Ninguna sobre el alcance funcional. Las decisiones de implementación se detallarán en el plan tras aprobar esta especificación.

## References

- [IntelliJ IDEA, versión actual y funcionalidad gratuita](https://www.jetbrains.com/idea/download/)
- [Java PSI](https://plugins.jetbrains.com/docs/intellij/psi-elements.html)
- [Inline completion](https://intellij-support.jetbrains.com/hc/en-us/community/posts/18887869433106-How-to-create-an-inline-completion-that-can-be-accepted-on-Tab)
- [Live Templates](https://plugins.jetbrains.com/docs/intellij/live-templates.html)
- [IntelliJ Platform Gradle Plugin](https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html)
- [Versiones de plataforma y JVM](https://plugins.jetbrains.com/docs/intellij/build-number-ranges.html)
