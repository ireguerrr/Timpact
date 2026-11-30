# Componentes de terceros

Timpact es obra de Irene Guerrero Recio (ver [LICENSE](LICENSE)). Para funcionar incluye componentes de otros autores, cada uno con su propia licencia. Las licencias de esta lista se han comprobado en los archivos que trae cada componente: el POM o la carpeta `META-INF` del `.jar` en el caso de las librerías, y los archivos `LICENSE` y `legal\` en el caso del JDK.

## Dentro de `Timpact.jar` y de `Timpact.exe`

| Componente | Versión | Licencia | Dónde se ha comprobado | Sitio oficial |
|---|---|---|---|---|
| OpenJFX (JavaFX): `javafx-base`, `javafx-graphics`, `javafx-controls` y `javafx-fxml`, versión para Windows | 21.0.8 | GNU General Public License, versión 2, con la Classpath Exception (GPLv2+CE) | `javafx-21.0.8.pom`, sección `<licenses>` | <https://openjfx.io> |
| SQLite JDBC (`org.xerial:sqlite-jdbc`) | 3.46.1.2 | Apache License 2.0. Incluye además código de David Crawshaw con licencia BSD de dos cláusulas («Zentus») | `sqlite-jdbc-3.46.1.2.pom` y `META-INF/maven/org.xerial/sqlite-jdbc/LICENSE` y `LICENSE.zentus`, que también van dentro de `Timpact.jar` | <https://github.com/xerial/sqlite-jdbc> |
| SQLite, la base de datos que va compilada dentro de SQLite JDBC | La que incluye SQLite JDBC 3.46.1.2 | Los archivos de SQLite JDBC no dicen cuál es su licencia. Está publicada en el sitio oficial de SQLite | — | <https://www.sqlite.org> |

`javafx-graphics` para Windows lleva dentro las bibliotecas de ejecución de Microsoft Visual C++ (`msvcp140*.dll`, `vcruntime140*.dll`, `ucrtbase.dll` y `api-ms-win-*.dll`), que también acaban dentro de `Timpact.jar`. Los archivos de JavaFX no incluyen ninguna licencia aparte para ellas.

## Solo dentro de `Timpact.exe` (carpeta `runtime\`)

| Componente | Versión | Licencia | Dónde se ha comprobado | Sitio oficial |
|---|---|---|---|---|
| Java SE Runtime de Oracle, que `jpackage` reduce y copia en `runtime\` | 21.0.12.1 (21.0.12.1+1-LTS-4) | Oracle No-Fee Terms and Conditions (NFTC). Partes concretas tienen sus propias licencias, en `runtime\legal\` | `LICENSE` en la carpeta del JDK y `legal\java.base\LICENSE` | <https://www.oracle.com/java/> |

Los avisos completos del runtime van con el propio ejecutable, en `runtime\legal\`.

## Solo para compilar y probar (no van ni en el `.jar` ni en el `.exe`)

| Componente | Versión | Licencia |
|---|---|---|
| JUnit Jupiter | 5.10.2 | Eclipse Public License 2.0 |
| TestFX (`testfx-core`) | 4.0.18 | European Union Public Licence 1.1 |
| Monocle (`openjfx-monocle`) | 21.0.2 | GPLv2 con la Classpath Exception |
| JaCoCo (`jacoco-maven-plugin`) | 0.8.12 | Eclipse Public License 2.0 |
| Plugins de Apache Maven: `resources` 3.3.1, `compiler` 3.13.0, `surefire` y `failsafe` 3.2.5, `shade` 3.6.0 | — | Apache License 2.0 |
| `javafx-maven-plugin` | 0.0.8 | Apache License 2.0 |

## Maven Wrapper

`mvnw`, `mvnw.cmd` y `.mvn/wrapper/maven-wrapper.properties` son el Apache Maven Wrapper 3.3.2, con licencia Apache License 2.0. Cada archivo conserva su cabecera de licencia original. Descargan Apache Maven 3.9.9 (Apache License 2.0) la primera vez que se usan.
