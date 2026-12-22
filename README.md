# Yibri

Plugin de autocompletado predictivo de Java para IntelliJ IDEA 2026.3.1 y actualizaciones de la rama 2026.3. Funciona con las prestaciones gratuitas del IDE.

Yibri calcula las sugerencias mediante reglas, coincidencias de prefijo y frecuencia de fragmentos de código. Usa Java PSI para analizar tipos y variables visibles. El procesamiento es local y no requiere IA, modelos de aprendizaje automático, suscripciones ni servicios de predicción.

## Instalación

1. Abre IntelliJ IDEA y entra en **Settings / Preferences → Plugins**.
2. En el menú del engranaje, elige **Install Plugin from Disk…**.
3. Selecciona `build/distributions/yibri-0.3.0.zip` y reinicia el IDE si te lo solicita.

## Uso

Escribe código dentro de un bloque Java. Cuando Yibri encuentra una coincidencia, aparece la continuación en gris. Pulsa **Tab** para insertarla o **Esc** para descartarla.

Al escribir `fo` con una colección o un array visible, el plugin puede completar un `for` que utiliza esa variable. Si el proyecto contiene un fragmento compatible con el prefijo, Yibri prioriza el código del proyecto y adapta los nombres de las variables cuando la correspondencia por tipo es inequívoca.

El catálogo integrado expande cada palabra clave en los bloques más habituales y solo los ofrece donde el contexto Java los hace válidos:

| Palabra clave | Bloques |
|---|---|
| `for` | for-each sobre la colección o el array visible; bucle con índice hasta `.size()`, `.length` o el `int` visible |
| `while` / `do` | `it.hasNext()` con un `Iterator`, `!cola.isEmpty()` con una `Queue`, el `boolean` visible o `true` |
| `if` / `else` | condición booleana, `!= null`, cláusula de guarda `== null` con `return;`, `isEmpty()`, `> 0`; `else` y `else if` solo tras un `if` sin `else` |
| `switch` | un `case` por constante con un `enum` (hasta cuatro) o `default`; sintaxis con flecha desde Java 14 |
| `try` / `catch` / `finally` | `try/catch (Exception e)`, `try/finally`; tras un `try`, `catch` de la excepción comprobada que lanza el bloque |
| `throw` | `IllegalArgumentException`, `IllegalStateException`, `UnsupportedOperationException` |
| `return` | `return;`, la variable compatible o el valor por defecto del tipo (`null`, `false`, `0`…) |
| `break` / `continue` | solo dentro de un bucle (o un `switch` para `break`) |

También se completa `System.out.println`. Las sugerencias del proyecto abarcan sentencias y pequeños bloques que pueden ocupar hasta seis líneas. Para mantener ágil el editor, la búsqueda inicial se acota a 150 archivos Java de las raíces de código fuente, 500 sentencias por archivo y fragmentos de 400 caracteres. El caché se actualiza al cambiar el código. Los comentarios, las cadenas de texto y los archivos de otros lenguajes se omiten como contextos de sugerencia.

## Snippets personalizados

1. Abre **Settings → Tools → Yibri Snippets** (o busca «Yibri Snippets» en los ajustes).
2. Pulsa **+** y escribe un activador, por ejemplo `ejercicio1`, y el código Java que quieres guardar.
3. Guarda el snippet y pulsa **Apply** u **OK** en los ajustes.
4. En cualquier archivo Java, escribe el activador como único texto de una línea. Yibri muestra el bloque completo en gris. Pulsa **Tab** para reemplazar el activador por el código, o **Esc** para descartarlo.

Puedes editar o eliminar los snippets desde los mismos ajustes. Se guardan localmente, se conservan entre reinicios y están disponibles en tus proyectos Java. El código de los snippets personalizados es el que introduces, con su indentación relativa, y puede superar las seis líneas del autocompletado habitual.

## Verificación

- 0.3.0: 40 pruebas superadas, incluidos los ajustes de snippets y la expansión en el editor. Plugin Verifier compatible e instalación aislada con Ultimate desactivado.
- 0.2.0: 27 pruebas unitarias, Java PSI y del editor superadas; Plugin Verifier compatible con IU-263.8311.190.
- 0.1.0: 19 pruebas unitarias, Java PSI y del editor superadas.
- ZIP válido y compatible según IntelliJ Plugin Verifier.
- Instalación y carga verificadas en IntelliJ IDEA 2026.3.1 de macOS con Ultimate desactivado.

## Desarrollo

Se utiliza Gradle Wrapper, Kotlin y JVM 25 con el SDK oficial de IntelliJ.

```sh
./gradlew test buildPlugin verifyPluginStructure verifyPlugin
./gradlew runIde
```

Para aprovechar una instalación local de IntelliJ IDEA en macOS, configura `JAVA_HOME` con el JBR 25 de IntelliJ y pasa su ruta al build:

```sh
export JAVA_HOME="$HOME/Applications/IntelliJ IDEA.app/Contents/jbr/Contents/Home"
./gradlew -PidePath="$HOME/Applications/IntelliJ IDEA.app" test buildPlugin verifyPluginStructure verifyPlugin
```

Las especificaciones y el plan de desarrollo viven en [`memory-bank/`](memory-bank/).
