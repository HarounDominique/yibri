# Yibri

Yibri completa código Java en IntelliJ IDEA mientras escribes. Muestra la propuesta en gris junto al cursor. Pulsa **Tab** para aceptarla o **Esc** para descartarla.

El plugin usa reglas de Java, fragmentos de tu proyecto y snippets que tú defines. Funciona localmente, sin IA y con la edición gratuita de IntelliJ IDEA.

**[Descargar Yibri 0.3.0 para IntelliJ IDEA](https://github.com/HarounDominique/yibri/releases/download/v0.3.0/yibri-0.3.0.zip)**

El ZIP está listo para instalar. Puedes usarlo sin clonar el repositorio, abrir una terminal ni compilar el plugin.

## Índice

- [Instalación paso a paso](#instalación-paso-a-paso)
- [Primera prueba con un bucle](#primera-prueba-con-un-bucle)
- [Reutilizar código del proyecto](#reutilizar-código-del-proyecto)
- [Crear un snippet personalizado](#crear-un-snippet-personalizado)
- [Patrones de Java disponibles](#patrones-de-java-disponibles)
- [Cómo elige una sugerencia](#cómo-elige-una-sugerencia)
- [Solución de problemas](#solución-de-problemas)
- [Actualizar, desactivar o desinstalar](#actualizar-desactivar-o-desinstalar)
- [Desarrollo y pruebas](#desarrollo-y-pruebas)

## Instalación paso a paso

### 1. Comprueba tu versión de IntelliJ IDEA

En macOS, abre **IntelliJ IDEA → About IntelliJ IDEA**. En Windows o Linux, abre **Help → About**.

Yibri 0.3.0 admite IntelliJ IDEA **2026.3.1** y las actualizaciones posteriores de la rama **2026.3**. El intervalo de compilaciones admitido va desde `263.8311.190` hasta `263.*`. La instalación y las pruebas se verificaron en macOS con IntelliJ IDEA 2026.3.1 y Ultimate desactivado.

El plugin necesita el soporte de Java incluido en IntelliJ. Si lo has desactivado, actívalo en **Settings → Plugins → Installed → Java**.

### 2. Descarga el instalador

1. Abre la [release v0.3.0](https://github.com/HarounDominique/yibri/releases/tag/v0.3.0).
2. Despliega **Assets** al final de la página.
3. Haz clic en **[yibri-0.3.0.zip](https://github.com/HarounDominique/yibri/releases/download/v0.3.0/yibri-0.3.0.zip)**.
4. Guarda el archivo en **Descargas** y **déjalo comprimido**.

GitHub también ofrece `Source code (zip)` y `Source code (tar.gz)`. Esos archivos contienen el proyecto para desarrolladores. Para instalar Yibri, elige el ZIP que lleva el nombre y la versión del plugin.

### 3. Instala el ZIP desde IntelliJ

1. Abre IntelliJ IDEA. Puedes hacerlo desde la pantalla de bienvenida o con un proyecto abierto.
2. En la pantalla de bienvenida, pulsa **Plugins**. Si estás en el editor, abre **Settings** con **⌘ + ,** en macOS o **Ctrl + Alt + S** en Windows y Linux, y entra en **Plugins**.
3. En la pantalla de plugins, pulsa el **engranaje ⚙** y elige **Install Plugin from Disk…**.
4. En la ventana **Choose Plugin File**, abre **Descargas** o la carpeta donde guardaste el ZIP.
5. Selecciona el archivo **`yibri-0.3.0.zip`**. Al seleccionar el archivo, se habilita **Open**. Pulsa ese botón.
6. Aplica los cambios con **OK** o **Apply**. Si IntelliJ pide reiniciar, guarda tu trabajo y pulsa **Restart IDE**.

En macOS puedes ir directamente al archivo desde el selector con **⌘ + ⇧ + G**. Si lo guardaste en Descargas, escribe `~/Downloads/yibri-0.3.0.zip`, pulsa **Intro** y comprueba que el ZIP esté seleccionado antes de pulsar **Open**.

[Guía de JetBrains para instalar plugins desde disco](https://www.jetbrains.com/help/idea/managing-plugins.html#install_plugin_from_disk)

### 4. Comprueba que Yibri está activo

1. Abre **Settings → Plugins → Installed**.
2. Busca **Yibri** y comprueba que aparece la versión **0.3.0** y está habilitada.
3. Busca **Yibri Snippets** en los ajustes. Debe aparecer en **Tools → Yibri Snippets**.
4. Abre un archivo Java editable. El autocompletado está disponible desde la primera sesión, aunque la lista de snippets esté vacía.

## Primera prueba con un bucle

Para reproducir el ejemplo, usa un proyecto Java con nivel de lenguaje 21. Si ya tienes uno, empieza en el paso 3.

1. Desde la bienvenida, pulsa **New → Project**. Si tienes un proyecto abierto, usa **File → New Project**.
2. Selecciona **Java**, elige **IntelliJ** como sistema de construcción y selecciona un JDK 21. Si necesitas uno, usa **Download JDK**. Crea el proyecto y espera a que termine la indexación.
3. En el panel **Project**, haz clic derecho en `src` o en una carpeta de fuentes Java. Elige **New → Java Class** y escribe `Demo`.
4. Sustituye el contenido de `Demo.java` por este código. Si tu archivo ya tiene una declaración `package`, consérvala al principio.

```java
public class Demo {
    void saludar(String[] nombres) {
        // Escribe aquí
    }
}
```

5. Borra la línea del comentario y escribe **`fo`** en su lugar, dentro de `saludar`. Deja el cursor justo después de la `o`.
6. Espera a que aparezca la continuación en gris. En un proyecto nuevo, Yibri reconoce el array `nombres` y propone un bucle para recorrerlo.
7. Pulsa **Tab**. El archivo `Demo.java` quedará así.

```java
public class Demo {
    void saludar(String[] nombres) {
        for (var item : nombres) {
        }
    }
}
```

8. Coloca el cursor entre las llaves del bucle y escribe `System.out.println(item);` para imprimir cada nombre.

Para probar la cancelación, escribe `fo` en otra línea del método y espera la propuesta. Pulsa **Esc**. La sugerencia desaparece y las letras `fo` permanecen en el editor.

[Guía de JetBrains para crear un proyecto Java](https://www.jetbrains.com/help/idea/creating-and-running-your-first-java-application.html)

## Reutilizar código del proyecto

Yibri puede recuperar una sentencia de otro archivo y adaptarla a una variable visible. En este ejemplo, `usuario` y `seleccionado` tienen el mismo tipo.

1. En la misma carpeta de fuentes, crea una clase llamada `Origen`.
2. Guarda este código en `Origen.java`.

```java
class Origen {
    void cargar(String usuario) {
        if (usuario == null) {
            return;
        }
    }
}
```

3. Crea otra clase, `Destino`, en la misma carpeta y copia el siguiente código.

```java
class Destino {
    void guardar(String seleccionado) {
        // Escribe aquí
    }
}
```

4. Borra el comentario y escribe `if (` en esa línea. Si IntelliJ añade el paréntesis de cierre, deja el cursor entre ambos.
5. En este ejemplo, Yibri puede reutilizar la comprobación de `Origen` y cambiar `usuario` por `seleccionado`. Acepta con **Tab**.

```java
class Destino {
    void guardar(String seleccionado) {
        if (seleccionado == null) {
            return;
        }
    }
}
```

Si hay varias variables compatibles y ninguna conserva el nombre original, Yibri descarta esa adaptación. En un proyecto con más código, puede aparecer otra propuesta según las coincidencias que encuentre.

## Crear un snippet personalizado

Un snippet asocia una palabra a un bloque de código que tú eliges. Puedes guardar un ejercicio completo y recuperarlo con **Tab**.

### 1. Guarda el ejercicio

1. Abre **Settings → Tools → Yibri Snippets**.
2. Pulsa **+**. Se abrirá **Add Yibri Snippet**.
3. En **Trigger**, escribe `ejercicio1`.
4. En **Java code**, pega este bloque de siete líneas.

```java
int total = 0;
for (int i = 1; i <= 5; i++) {
    total += i;
}
System.out.println("Suma del 1 al 5");
System.out.println(total);
System.out.println("Fin");
```

5. Pulsa **OK** en el diálogo del snippet. Comprueba que `ejercicio1` aparece en la lista.
6. Pulsa **Apply** u **OK** en la ventana de ajustes para guardar los cambios.

### 2. Inserta el ejercicio y ejecútalo

1. Crea una clase Java llamada `Ejercicio` en la carpeta de fuentes.
2. Copia este código en `Ejercicio.java`.

```java
public class Ejercicio {
    public static void main(String[] args) {
        // Escribe aquí
    }
}
```

3. Sustituye el comentario por **`ejercicio1`**. El activador debe ser el único texto de la línea, aparte de la indentación. Escríbelo sin punto y coma.
4. Al completar la palabra, verás las siete líneas en gris. Pulsa **Tab** para sustituir `ejercicio1` por el bloque.
5. Comprueba que el código está dentro de `main` y que la indentación del bucle se ha conservado.
6. Pulsa el triángulo verde junto a `main` y elige **Run 'Ejercicio.main()'**. La consola debe mostrar lo siguiente.

```text
Suma del 1 al 5
15
Fin
```

Para deshacer la expansión, vuelve al editor y pulsa **⌘ + Z** en macOS o **Ctrl + Z** en Windows y Linux. Una sola acción recupera el activador.

### 3. Elige activadores y administra tus snippets

- **Nombres.** Usa una palabra con formato de identificador Java, como `ejercicio1`, `forLista` o `validacion`. Puede tener un solo carácter. Distingue mayúsculas de minúsculas y debe ser única.
- **Coincidencia exacta.** Si guardas `ejercicio1`, escribir `ejercicio` solo deja el activador incompleto. La coincidencia exacta tiene prioridad sobre las propuestas automáticas.
- **Contenido.** El código se inserta tal como lo escribiste, ajustando la indentación al destino. Los nombres de las variables del snippet se conservan. Puedes guardar varias sentencias o un método completo. Para insertar un método, escribe su activador dentro de la clase y fuera de otros métodos.
- **Edición.** En **Yibri Snippets**, selecciona la entrada, pulsa **Edit**, modifica el activador o el código y confirma con **OK**. Aplica los cambios en los ajustes.
- **Eliminación.** Selecciona la entrada, pulsa **−** y después **Apply** u **OK**. **Cancel** descarta los cambios pendientes.
- **Persistencia.** Los snippets se guardan en la configuración local de IntelliJ, en `yibri-snippets.xml`. Están disponibles en todos tus proyectos Java de esa instalación y se conservan al reiniciar. Yibri desactiva la sincronización de este archivo.

## Patrones de Java disponibles

Las sugerencias automáticas empiezan a partir de dos caracteres escritos al inicio de una línea de código dentro de un bloque Java. El contexto determina qué propuesta aparece. La tabla muestra posibilidades, con nombres de variables de ejemplo.

| Escribe | Qué puede proponer Yibri |
|---|---|
| `fo` | Un `for` sobre un array o un `Iterable`. También un bucle con índice usando `.length`, `.size()`, un entero visible o el límite 10. |
| `wh` | `while (it.hasNext())` con un iterador, `while (!cola.isEmpty())` con una cola, una condición booleana o `while (true)`. |
| `do` | Un bloque `do … while` con un iterador, un booleano o `true`. |
| `if` | Una condición booleana, una comprobación de nulos, `.isEmpty()` o una comparación con cero. En métodos `void` puede sugerir una salida temprana con `return;`. |
| `el` | `else` o `else if` después de un `if` que todavía admite esa rama. |
| `sw` | Un `switch` con los casos de un enum de hasta cuatro constantes, o una rama `default`. También reconoce `int`, `char` y `String`. |
| `tr` | Un bloque `try/catch` o `try/finally`. |
| `ca`, `fi` | Tras un `try` compatible, una cláusula `catch` o `finally`. Puede identificar una excepción comprobada que aún falta capturar. |
| `th` | `throw new IllegalArgumentException();`, `IllegalStateException` o `UnsupportedOperationException`. |
| `re` | `return;` en un método `void`, una variable compatible o un valor por defecto como `false`, `0` o `null`. |
| `br`, `co` | `break;` en un bucle o un `switch`, y `continue;` dentro de un bucle. |
| `System.out.pr` | `System.out.println(variable);` cuando hay una sola variable visible, o `System.out.println();`. |

Yibri usa el nivel de lenguaje del proyecto. Por ejemplo, desde Java 10 puede usar `var` en un bucle y desde Java 14 puede sugerir casos de `switch` con flechas.

## Cómo elige una sugerencia

1. **Activador exacto.** Un snippet personalizado que ocupa su propia línea tiene prioridad.
2. **Código existente.** Yibri busca sentencias y pequeños bloques del archivo actual y de las fuentes Java del proyecto. Primero considera las coincidencias del archivo actual, después las de otros archivos y finalmente los patrones incluidos.
3. **Contexto Java.** Usa Java PSI, el análisis de código de IntelliJ, para comprobar tipos, variables visibles, referencias, declaraciones duplicadas y retornos. Si puede adaptar una variable de forma inequívoca, usa su nombre en el destino.
4. **Orden.** Entre opciones de la misma procedencia, prioriza las más frecuentes. En caso de empate, prefiere las más cortas y después aplica un orden alfabético.
5. **Vista previa.** Muestra solo la continuación que falta y conserva delimitadores existentes cuando encajan. Si sigues escribiendo, vuelve a evaluar el prefijo.

Las predicciones automáticas admiten hasta **6 líneas y 400 caracteres**. La búsqueda considera el archivo actual y una lista de hasta **150 archivos** Java de las raíces de código fuente, con un máximo de **500 fragmentos por archivo** y **200 000 caracteres por archivo**. Excluye fuentes generadas y bibliotecas. El plugin conserva una caché local y vuelve a analizar los archivos que cambian.

Los snippets personalizados pueden superar esos límites de longitud. Yibri solo propone código en archivos Java editables y omite comentarios, cadenas de texto y bloques de texto.

## Solución de problemas

| Qué ocurre | Cómo resolverlo |
|---|---|
| **Open** aparece en gris. | Selecciona el archivo `yibri-0.3.0.zip` dentro de la carpeta de descargas. Si estás viendo la carpeta del proyecto, vuelve a **Descargas** y busca el ZIP de la release. |
| El navegador ha descomprimido el archivo. | Vuelve a descargar [el ZIP de Yibri](https://github.com/HarounDominique/yibri/releases/download/v0.3.0/yibri-0.3.0.zip) y conserva el archivo comprimido. |
| IntelliJ indica que el plugin es incompatible. | Comprueba la versión en **About** y verifica que el ZIP corresponde a Yibri 0.3.0. Esta versión admite la rama 2026.3 desde 2026.3.1. |
| No aparece **Yibri Snippets**. | Busca **Yibri** en **Plugins → Installed**, comprueba la versión, habilítalo y reinicia si el IDE lo solicita. Busca el nombre completo del panel en **Settings**. |
| No aparece texto gris al escribir `fo`. | Espera a que termine la indexación, comprueba que el archivo es Java y escribe `fo` al inicio de una línea dentro de un método. Repite la primera prueba con `String[] nombres`. |
| Aparece otra propuesta. | Revisa qué variables hay en el ámbito y qué código similar existe en el proyecto. El archivo actual tiene prioridad. Para insertar un bloque concreto, usa un activador personalizado. |
| El snippet no aparece. | Confirma que guardaste con **Apply** u **OK**. Comprueba mayúsculas, minúsculas y que el activador esté solo en una línea, fuera de comentarios y cadenas. |
| **Tab** selecciona un elemento de una lista. | Si la lista de autocompletado de IntelliJ está abierta, ciérrala con **Esc** y vuelve a escribir el último carácter del prefijo. Pulsa **Tab** cuando veas la propuesta gris. |

## Actualizar, desactivar o desinstalar

- **Actualizar.** Descarga el ZIP de la versión compatible desde [Releases](https://github.com/HarounDominique/yibri/releases) y repite la instalación desde disco. Comprueba la nueva versión en **Plugins → Installed → Yibri**.
- **Desactivar.** En **Plugins → Installed**, busca **Yibri**, desactívalo y aplica el cambio. Puedes volver a habilitarlo desde el mismo panel.
- **Desinstalar.** Selecciona **Yibri** en **Plugins → Installed**, abre el menú de acciones del plugin y elige **Uninstall**. Confirma la operación y reinicia si IntelliJ lo solicita.

## Desarrollo y pruebas

Esta sección está dirigida a quienes quieran modificar Yibri. El plugin está escrito en Kotlin y utiliza el SDK de IntelliJ, Java PSI y la API de autocompletado en línea.

1. Instala un JDK 25 para compilar el plugin y configura `JAVA_HOME` para que apunte a él.
2. Clona el repositorio y entra en su directorio.

```sh
git clone https://github.com/HarounDominique/yibri.git
cd yibri
```

3. Ejecuta las pruebas, construye el ZIP y comprueba su estructura y compatibilidad.

```sh
./gradlew test buildPlugin verifyPluginStructure verifyPlugin
```

En Windows, usa `.\gradlew.bat` en lugar de `./gradlew`. Gradle descarga las dependencias del SDK de IntelliJ IDEA 2026.3.2 por defecto. El ZIP generado queda en `build/distributions/yibri-0.3.0.zip`.

4. Para abrir una instancia de desarrollo aislada, ejecuta `./gradlew runIde`.

Si ya tienes IntelliJ instalado, puedes usar su SDK local con `-PidePath`. Este ejemplo para macOS supone que la aplicación está en `~/Applications`. Ajusta la ruta a tu instalación.

```sh
IDE="$HOME/Applications/IntelliJ IDEA.app"
export JAVA_HOME="$IDE/Contents/jbr/Contents/Home"
./gradlew -PidePath="$IDE" test buildPlugin verifyPluginStructure verifyPlugin
```

### Verificación de la versión 0.3.0

- **40 pruebas superadas** del motor, Java PSI, ajustes, persistencia y editor. Incluyen la aceptación con Tab, la cancelación con Esc y el deshacer de snippets.
- **IntelliJ Plugin Verifier 1.411** informó de compatibilidad con la compilación `IU-263.8311.190`.
- El ZIP se cargó en una instancia aislada de IntelliJ IDEA 2026.3.1 en macOS con Ultimate desactivado.
- SHA-256 de `yibri-0.3.0.zip` para comprobar la descarga.

```text
dbd4bc313b5d88966a6e49e741d12d3a687d4ac8904d1eac03df13a07355e9d3
```

El [código del plugin](src/main/kotlin/com/yibri), las [pruebas](src/test/kotlin/com/yibri) y la [especificación](memory-bank/specs/SPEC-yibri.md) están disponibles en el repositorio.
