# Timpact · Technical documentation

This document complements the [project overview](README.en.md) with the technical details: business rules, privacy, architecture, build, decisions, visual system and testing. It covers version 1.0.0.

> The app's interface and code identifiers are in Spanish. On-screen labels are shown in Spanish with an English translation; class, package and file names are kept as they appear in the code.

---

## Contents

1. [Business rules](#business-rules)
2. [Diagrams](#diagrams)
3. [Privacy, verified](#privacy-verified)
4. [Accessibility](#accessibility)
5. [Architecture](#architecture)
6. [What's in the project folder](#whats-in-the-project-folder)
7. [Tech stack](#tech-stack)
8. [Maven from scratch](#maven-from-scratch)
9. [Build, test and package the executable](#build-test-and-package-the-executable)
10. [Technical decisions](#technical-decisions)
11. [Product decisions](#product-decisions)
12. [Visual system](#visual-system)
13. [Quality and testing](#quality-and-testing)
14. [Third-party components](#third-party-components)
15. [Known technical debt](#known-technical-debt)
16. [Known limitations](#known-limitations)
17. [FAQ](#faq)
18. [Glossary](#glossary)
19. [License and authorship](#license-and-authorship)

---

## Business rules

### Field limits

They're the same in the UI (`Validador`) and in the database (the `CHECK` constraints in `01_crear_tablas.sql`).

| Field | Limit |
|---|---|
| Price | €0.01 to €100,000,000 |
| Monthly net income | €1 to €1,000,000 |
| Hours per week | 1 to 168 |
| Hours per day | 1 to 24, and consistent with weekly hours (no more than the weekly total, and not so few that 7 days can't cover it) |
| Product name | up to 60 characters |
| Category name | up to 30 characters |
| Reason name | up to 24 characters (10 reasons at most) |
| Notes | up to 200 characters |
| Your name | up to 30 characters |

### Rules

Code comments reference these rules by their ID (for example, `// RN-05`).

| ID | Rule |
|---|---|
| RN-01 | Hourly value is monthly net income ÷ (weekly hours × 4.33). |
| RN-02 | Work time is price ÷ hourly value × 60, rounded, with a minimum of 1 minute. |
| RN-03 | Each purchase stores the hourly value at the time it was recorded. When it's edited, its minutes are recalculated with that value, not with the current profile. |
| RN-04 | Nothing can be calculated without a profile: the app opens Profile on startup and the Calculator asks you to create one. |
| RN-05 | Fields have the limits in the table above, identical in the UI and in the database. |
| RN-06 | A wish can only become purchased or discarded. |
| RN-07 | A purchase date can't be later than today. |
| RN-08 | Recovered hours are the sum of discarded wishes (deleting a wish doesn't count). |
| RN-09 | Deleting asks for confirmation, with "Cancelar" (Cancel) as the default button. |
| RN-10 | Category and reason names can't be repeated, case-insensitive. |

## Diagrams

The diagrams are in [`docs/Diagramas/`](docs/Diagramas/), in draw.io format (open them at [app.diagrams.net](https://app.diagrams.net) or with the draw.io desktop app):

| Diagram | File |
|---|---|
| Use cases (CU-01 to CU-10) | [`Diagrama_de_casos_de_uso.drawio`](docs/Diagramas/Diagrama_de_casos_de_uso.drawio) |
| Entity-relationship | [`Diagrama_ER.drawio`](docs/Diagramas/Diagrama_ER.drawio) |
| Layered class diagram | [`Diagrama_de_clases.drawio`](docs/Diagramas/Diagrama_de_clases.drawio) |
| Architecture | [`Arquitectura_Timpact.drawio`](docs/Diagramas/Arquitectura_Timpact.drawio) |

## Privacy, verified

Timpact has no accounts and sends nothing anywhere. These are the checks, so anyone can repeat them.

### Network

| Check | Result |
|---|---|
| Search for `java.net`, `HttpClient`, `URL`, `URI`, `Socket`, `InetAddress`, `URLConnection`, `HostServices` and `WebView` in `src/main` | No matches: Timpact's code doesn't use the network. |
| Dependencies bundled in the `.jar` | JavaFX (`controls` and `fxml`, without `javafx-web`) and `sqlite-jdbc`. The `java.net` references in `sqlite-jdbc` and JavaFX are in the code that reads their native libraries from inside the `.jar` itself (`getResource`) to extract them. |
| Processes it launches | One: `reg query` (from Windows) to read whether the Windows theme is light or dark (`TemaSistemaService`). |

### What it writes and where

| What | Where | When |
|---|---|---|
| The database | `%USERPROFILE%\.timpact\timpact.db` (or the folder set with `-Dtimpact.carpeta`) | Always |
| Copy before a schema upgrade | `timpact.db.antes-vN`, in the same folder | Only if it finds a database with an older schema |
| Backup | The `.db` file you choose | Only when you ask for it |
| Purchases CSV | The file you choose | Only when you ask for it |
| Preferences (theme, window, notices already shown, wishes already notified) | Windows registry: `HKEY_CURRENT_USER\Software\JavaSoft\Prefs\com\timpact\util` | While using the app |
| SQLite native library | Windows temp folder (`%TEMP%`, `sqlite-…` files) | When opening the database; written by `sqlite-jdbc` |
| JavaFX native libraries | `%USERPROFILE%\.openjfx\cache\` | On startup; written by JavaFX because they're bundled in the `.jar` |

To check it yourself: `Select-String -Path src\main\java\**\*.java -Pattern 'java.net|HttpClient|Socket'` returns nothing, and all writes are in `ConexionBD`, `InicializadorBD`, `DatosDAO`, `ExportadorCsv` and the uses of `Tema.preferencias()`.

### Managing your data

- **Database:** the first time, it's created empty, with only the default categories (Ocio/Leisure, Tecnología/Tech, Ropa/Clothing, Alimentación/Food, Hogar/Home and Otros/Other) and the default reasons. The exact path on your computer is shown in Profile → **Acerca de Timpact** (About Timpact).
- **Copy before upgrading:** if Timpact finds a database with an older schema, before touching it, it saves a copy in the same folder (`timpact.db.antes-vN`, where N is the schema number it upgrades to) and then upgrades it without losing anything.
- **Different data folder:** with the `timpact.carpeta` property the app uses another folder (for example, `java "-Dtimpact.carpeta=C:\temp\timpact-prueba" -jar target\Timpact.jar`). Useful for testing without touching your data; the automated tests always use it.
- **Preferences aren't stored in `.timpact`:** deleting that folder doesn't delete them.

| You want to… | How |
|---|---|
| Make a backup | Profile → **Exportar copia de seguridad…** (Export backup…) and choose where to save it. |
| Restore a backup | Close Timpact and copy the file into `%USERPROFILE%\.timpact` named `timpact.db` (replacing the existing one). |
| Start from scratch | Profile → **Borrar todos mis datos…** (Delete all my data…) and type BORRAR (DELETE). Your profile, purchases, wishes and discards are deleted, along with any categories and reasons you created; the defaults come back. Theme and window settings are kept. |
| Uninstall completely | Close Timpact and delete the `Timpact-1.0.0` folder, the `%USERPROFILE%\.timpact` folder, and the preferences with the command below. |

```powershell
reg delete "HKCU\Software\JavaSoft\Prefs\com\timpact" /f
```

## Accessibility

Only what has been measured or verified by tests.

| What | How it's verified |
|---|---|
| Contrast: text at 4.5:1 or higher and borders, bars and icons at 3:1 or higher, in light and dark themes (WCAG 2.1 AA) | `ContrasteTemaTest` reads the colors from `tema-claro.css` and `tema-oscuro.css` and fails if any pair falls short. Icons (`-c-texto-suave`) are held to 4.5:1, like text. |
| Keyboard use: Ctrl+N, Ctrl+F, Enter, Delete, Esc and Space, and where focus lands when screens and dialogs open | `InteraccionIT`, `EscritorioIT` and `DialogosIT`. |
| Visible focus | A 2 px outline on every focusable element, defined in `base.css` (`:focus-visible`). It's in the CSS, but no test measures it. |
| Accessible names | `accessibleText` is set on 2 elements in the FXML files and in 11 places in the code (for example, icon buttons). `PerfilIT`, `BandejaAvisosIT` and `InicioConDeseosListosIT` check some of them. Not every control has been reviewed. |
| Font size | Nothing goes below 13 px (`EscalaTipograficaTest`), and the base font grows with the window: 14, 15, 16 or 17 px (`EscalaTextoServiceTest`). |
| Window sizes | `TamanosVentanaIT`: from 911 × 485 (a 1366 × 768 laptop at 150%) to 2560 × 1440, with no clipped text. |

**Not verified:** use with a screen reader (Narrator, NVDA), the full Tab order on every screen, and Windows high-contrast mode.

## Architecture

Timpact follows the **MVC + DAO** pattern. Each screen is an FXML view with its controller; business rules and calculations live in the services, and database access in the DAOs.

| Layer | Package | Responsibility |
|---|---|---|
| Model | `model` | The data (profile, purchase, category, reason…). Doesn't depend on any other Timpact package, nor on JavaFX or SQL. |
| DAO | `dao` | The only place with SQL: reads and writes to SQLite, creates the database and upgrades its schema. |
| Services | `services` | Business rules, calculations and copy. No JavaFX, no SQL. |
| Controllers | `controller` | One per screen: read user input, request data from the DAOs, use the services for the rules and display the result. Each screen's display text is assembled in its controller. |
| Utilities | `util` | Shared pieces: number/date formatting and validation (`Formato`, `Validador`, no JavaFX), and UI pieces (notices, dialogs, themes, tables, icons). |
| Views | `view`, `css` | How each screen looks (FXML) and its styles (CSS). |

Dependencies go one way: controllers → services → DAO → model. No DAO knows about a service or controller, no service knows about a controller, and the model knows about nothing. `Formato` and `Validador` depend only on the model, and are used by DAOs and services. **The exception** is four UI pieces in `util` that apply a service rule to JavaFX: `EscalaTexto` (with `EscalaTextoService`), `EstadoVentana` (with `VentanaService`), `Hitos` (with `HitosService`) and `Tema` (with `TemaSistemaService`). Because of them, `util` and `services` depend on each other.

```
Timpact/
├── pom.xml                        Maven configuration
├── mvnw, mvnw.cmd, .mvn/          Maven Wrapper: downloads Maven automatically
├── README.md                      Project overview (Spanish)
├── README.en.md                   Project overview (English)
├── Documentacion_tecnica.md       Technical documentation (Spanish)
├── Technical_documentation.md     This document (English)
├── LICENSE                        License
├── THIRD-PARTY-NOTICES.md         Third-party components and their licenses
├── docs/Diagramas/                draw.io diagrams
└── src/
    ├── main/java/com/timpact/
    │   ├── App.java               The JavaFX application: prepares the database and opens the window
    │   ├── Launcher.java          Entry point for the .jar and the .exe
    │   ├── model/                 Data
    │   ├── dao/                   SQLite access
    │   ├── services/              Business rules
    │   ├── controller/            One controller per screen
    │   └── util/                  Formatting, validation, notices, dialogs, themes, tables, icons, version
    ├── main/resources/com/timpact/
    │   ├── view/                  The six FXML views (main window and five screens)
    │   ├── css/                   Shared styles and light/dark theme colors
    │   ├── i18n/messages.properties   Rotating copy
    │   ├── img/                   Logo (SVG), window icons (PNG) and Timpact.ico
    │   ├── sql/01_crear_tablas.sql    Tables, limits and seed data
    │   └── version.properties     The version, copied from pom.xml by Maven
    └── test/java/com/timpact/     Unit tests (*Test) and UI tests (*IT)
```

## What's in the project folder

### Root

| File or folder | What it is |
|---|---|
| `pom.xml` | Maven configuration: version, dependencies, plugins and build setup (see [Maven from scratch](#maven-from-scratch)). |
| `mvnw` | Maven Wrapper for Linux and macOS (on Windows, use `mvnw.cmd`). |
| `mvnw.cmd` | Maven Wrapper for Windows: the command used throughout this document (`.\mvnw`). |
| `.mvn/wrapper/maven-wrapper.properties` | Which Maven version the wrapper downloads (3.9.9) and from where. |
| `README.md` | The project overview in Spanish: what it is, how to use it and how it was designed. |
| `README.en.md` | The project overview in English. |
| `Documentacion_tecnica.md` | The technical documentation in Spanish. |
| `Technical_documentation.md` | This document: the technical documentation in English. |
| `LICENSE` | Timpact's license. |
| `THIRD-PARTY-NOTICES.md` | Third-party components bundled with Timpact and their licenses. |
| `src/` | Source code, resources and tests. |
| `docs/Diagramas/` | draw.io diagrams: use cases, entity-relationship, classes and architecture. Included in the repository and in the source zip. |
| `salida/` | Created when building the executable: the `Timpact-1.0.0` folder and the zips. Not in the repository. |
| `target/` | Created by Maven when building: classes, `Timpact.jar` and reports. Safe to delete; it's regenerated. |
| `dist/` | Staging folder for `jpackage` (contains only `Timpact.jar`). Safe to delete after building the executable. |

### Code: `src/main/java/com/timpact`

| Package or file | Contents |
|---|---|
| `App.java` | The JavaFX application: prepares the database, picks the initial size and theme, and opens the window. |
| `Launcher.java` | Entry point for the `.jar` and the `.exe`; calls `App` (see [Technical decisions](#technical-decisions)). |
| `model/` | The data: `PerfilLaboral` (work profile, with 4.33 weeks per month), `Compra` (purchase), `Categoria`, `Motivo` (reason), `EstadoCompra` (purchased, wished or discarded), `ModoTema`, `Valoraciones`, `ElementoLista` (shared by categories and reasons) and `EstadoCalculadora` (what's typed in the Calculator while the app is open). |
| `dao/` | SQLite access: `ConexionBD` (opens connections), `InicializadorBD` (creates the database and upgrades its schema), `PerfilDAO`, `CompraDAO`, `CategoriaDAO`, `MotivoDAO`, `DatosDAO` (backup and deletion) and `ListaEditable` (shared by categories and reasons). |
| `services/` | Business rules: calculations (`CalculadoraService`), wishes and pause (`DeseosService`, with `HORAS_PAUSA`), statistics (`AprendizajeService`, `DescubrimientoService`, `HorasPorMesService`, `CategoriasGraficoService`, `ResumenService`), copy (`Repertorio`, `EquivalenciasService`, `ReflexionService`), ratings (`ValoracionService`, `AvisoComprasService`), milestones (`HitosService`), categories (`CategoriaService`, `FiltrosService`), editing (`EdicionCompraService`), data (`DatosService`), Windows theme (`TemaSistemaService`), font scale (`EscalaTextoService`) and window (`VentanaService`). |
| `controller/` | One controller per screen (`MainController`, `CalculadoraController`, `ComprasController`, `DeseosController`, `EstadisticasController`, `PerfilController`) and `DialogoLista` (create, rename and delete categories and reasons). |
| `util/` | Formatting (`Formato`), validation (`Validador`), dialogs (`Alertas`), notices (`Aviso`, `BandejaAvisos`), theme (`Tema`), tables (`Tablas`), screen helpers (`Pantalla`), icons (`Iconos`, `LogoTimpact`), font scale (`EscalaTexto`), window (`EstadoVentana`), CSV (`ExportadorCsv`), milestones (`Hitos`), animation (`Animacion`), notifications (`NotificacionWindows`), version (`Version`) and the icon generator tool (`GeneradorIcono`, see [Known technical debt](#known-technical-debt)). |

### Resources: `src/main/resources/com/timpact`

| File or folder | What it is |
|---|---|
| `view/*.fxml` | The views: `main.fxml` (window and sidebar), `calculadora.fxml`, `compras.fxml`, `deseos.fxml`, `estadisticas.fxml` and `perfil.fxml`. |
| `css/base.css` | All style rules (sizes, spacing, components). |
| `css/tema-claro.css`, `css/tema-oscuro.css` | Each theme's colors, as variables (`-c-texto`, `-c-principal`…). |
| `i18n/messages.properties` | The pool of rotating copy (equivalences, reflections, wish notices…): at least 50 per section, and in "Deseos que descartas" (Wishes you discard), at least 10 per range and 50 across the four. It's not a translation: the app is Spanish only. |
| `img/timpact-logo.svg` | The logo: the single source of the artwork. |
| `img/timpact-logo-simple.svg` | The logo with thicker strokes, for the 16 and 24 px icons. |
| `img/icono-16.png` … `img/icono-256.png` | Window icons (16, 24, 32, 48, 64, 128 and 256 px), generated from the SVG. |
| `img/Timpact.ico` | The executable's icon, generated from the SVG; used by `jpackage`. |
| `sql/01_crear_tablas.sql` | Database schema (tables, limits, indexes) and the default categories and reasons. Bundled in the `.jar`. |
| `version.properties` | The app version. Maven writes the `pom.xml` version into it at build time. |

### Tests: `src/test/java/com/timpact`

| Package | What it tests |
|---|---|
| `dao/` | The database: creation, queries, deletion with category reassignment, reasons, and schema upgrades without data loss (`ActualizacionEsquemaTest`, `CategoriaObligatoriaTest`, `PrecioMaximoTest`). |
| `services/` | Business rules: calculations, pause, statistics, equivalences, ratings, milestones, editing, data, and copy (`RepertorioTest`: count per section, no duplicates and no words that push you to buy; `PuntoFinalTest`: punctuation). |
| `util/` | Formatting and validation, CSV, color contrast in both themes (`ContrasteTemaTest`), font and spacing scale (`EscalaTipograficaTest`), icons and logo, version (`VersionTest`) and the background on resize. |
| `ui/` | UI tests (TestFX): every screen, dialogs, keyboard, window sizes, themes, copy and the "Acerca de" (About) card. `PruebaInterfaz` is the shared base (database in a temporary folder). `DatosDePrueba` fills that database with realistic usage (purchases, wishes and discards over several months, with names like "Alex" or "Piso en el centro"), to test screens with data. |

## Tech stack

| For | What | Version |
|---|---|---|
| Language | Java | 21 |
| UI | JavaFX (FXML and CSS) | 21.0.8 |
| Database | SQLite, with the `sqlite-jdbc` driver | 3.46.1.2 |
| Build | Maven, with the Maven Wrapper | 3.9.9 |
| Unit testing | JUnit 5 | 5.10.2 |
| UI testing | TestFX and Monocle (headless JavaFX) | 4.0.18 and 21.0.2 |
| Coverage | JaCoCo | 0.8.12 |
| Windows executable | jpackage, from JDK 21 | |

## Maven from scratch

**Maven** is the tool that builds the project, downloads the libraries it needs, runs the tests and packages the program into a single `.jar`. Everything it does is described in `pom.xml`.

**The Maven Wrapper** (`mvnw`, `mvnw.cmd` and the `.mvn` folder) means you don't have to install Maven: the first time you run `.\mvnw`, it downloads the exact Maven version specified in `.mvn/wrapper/maven-wrapper.properties` (3.9.9) and stores it in your user folder. That way everyone builds with the same version. That's why it's included in the project.

Maven works in **phases**, always in the same order: `validate` → `compile` → `test` (unit tests) → `package` (create the `.jar`) → `verify` (UI tests and coverage report). Running a phase also runs all the previous ones. `clean` deletes the `target/` folder before starting.

### `pom.xml` properties

| Property | Value | Purpose |
|---|---|---|
| `project.build.sourceEncoding` | UTF-8 | Source files are read as UTF-8 (accents, ñ, «»). |
| `project.build.outputTimestamp` | 2026-01-01T00:00:00Z | A fixed date inside the `.jar`: building the same code twice produces exactly the same file (see [Technical decisions](#technical-decisions)). |
| `maven.compiler.release` | 21 | Compiles for Java 21. |
| `javafx.version` | 21.0.8 | The JavaFX version, shared by both its dependencies. |

Also: `groupId` `com.timpact`, `artifactId` `Timpact`, `version` 1.0.0 (the one the app displays), `name`, `description`, `inceptionYear` 2026, `licenses` (from the `LICENSE` file), `developers` (the author) and `finalName` `Timpact` (the `.jar` is named `Timpact.jar`).

### Dependencies

| Dependency | Version | Purpose | Scope |
|---|---|---|---|
| `org.openjfx:javafx-controls` | 21.0.8 | Windows, buttons, tables, charts (includes `javafx-graphics` and `javafx-base`) | Always |
| `org.openjfx:javafx-fxml` | 21.0.8 | Loading `.fxml` views | Always |
| `org.xerial:sqlite-jdbc` | 3.46.1.2 | SQLite JDBC driver, with the database engine included | Always |
| `org.junit.jupiter:junit-jupiter` | 5.10.2 | JUnit 5, to write and run tests | Tests only |
| `org.testfx:testfx-core` | 4.0.18 | TestFX: clicks buttons and types like a real person in UI tests | Tests only |
| `org.testfx:openjfx-monocle` | 21.0.2 | Monocle: headless JavaFX, so UI tests don't open windows | Tests only |

Maven downloads the Windows builds of JavaFX (`-win`), since it builds on Windows.

### Plugins

| Plugin | Version | What it does | Phase |
|---|---|---|---|
| `maven-enforcer-plugin` | 3.5.0 | Stops the build with a clear message if Java 21 or later isn't being used | `validate` |
| `maven-resources-plugin` | 3.3.1 | Copies resources to `target/classes`; writes the pom version into `version.properties` (filtering), in UTF-8 | `process-resources` (before `compile`) |
| `maven-compiler-plugin` | 3.13.0 | Compiles the code with `-Xlint:all`, which flags anything questionable | `compile` |
| `maven-surefire-plugin` | 3.2.5 | Runs unit tests (`*Test`), with a dedicated test data folder | `test` |
| `maven-failsafe-plugin` | 3.2.5 | Runs UI tests (`*IT`) and fails the build if any fail | `integration-test` and `verify` |
| `jacoco-maven-plugin` | 0.8.12 | Measures which parts of the code the tests cover and generates the report | `prepare-agent` at the start; `report` in `verify` |
| `javafx-maven-plugin` | 0.0.8 | Runs the app from Maven (`javafx:run`) and generates the icons (`javafx:run@generar-icono`) | Only on demand |
| `maven-shade-plugin` | 3.6.0 | Creates a single `Timpact.jar` with the app and all its libraries, without `module-info.class` or signatures, and writes the manifest (`Launcher` main class, `Built-By` and `Implementation-Vendor`) | `package` |

## Build, test and package the executable

### Build requirements

| Requirement | How to check |
|---|---|
| **Windows** | UI tests use the Windows theme and registry: they only work on Windows. |
| **JDK 21** (the Java Development Kit, not just the runtime) | `java -version` should show `21` |
| **`JAVA_HOME`** pointing to JDK 21 (used by `mvnw` and `jpackage`) | `echo $env:JAVA_HOME` should print the JDK folder, e.g. `C:\Program Files\Java\jdk-21` |
| **Internet the first time**, so the wrapper can download Maven and Maven can download the libraries | Not needed afterwards |
| **Free memory** for `verify` | UI tests need quite a lot. If `verify` gets cut off, close heavy programs and run it again. |

No need to install Maven. All commands run in PowerShell, from the project folder.

### Commands

Times were measured on the development machine, with libraries already downloaded; the first run takes longer.

| Command | What it does | Time | Output |
|---|---|---|---|
| `.\mvnw clean` | Deletes `target/` | a few seconds | The `target/` folder is gone |
| `.\mvnw compile` | Copies resources and compiles the code | a few seconds | `target/classes/` |
| `.\mvnw test` | Compiles and runs the unit tests | about 10 s | 340 tests, in `target/surefire-reports/` |
| `.\mvnw package -DskipTests` | Compiles and creates the `.jar` without running tests | about 10 s | `target/Timpact.jar` |
| `.\mvnw clean verify` | Everything: compiles, runs unit and UI tests, creates the `.jar` and the coverage report | about 6.5 min | `target/Timpact.jar` and report at `target/site/jacoco/index.html` |
| `.\mvnw javafx:run` | Runs the app from source | a few seconds | The Timpact window |
| `java -jar target\Timpact.jar` | Runs the app from the `.jar` (after building) | a few seconds | The Timpact window |
| `.\mvnw compile javafx:run@generar-icono` | Regenerates `Timpact.ico` and the PNGs from the logo SVG | a few seconds | `img/Timpact.ico` and `img/icono-*.png` |

To try the app without touching your data, point it to another folder:

```powershell
java "-Dtimpact.carpeta=C:\temp\timpact-prueba" -jar target\Timpact.jar
```

When packaging, `maven-shade-plugin` shows warnings like "javafx-base-21.0.8-win.jar, javafx-controls-21.0.8-win.jar… define 1 overlapping resource". It means several JavaFX jars contain files with the same name (for example, `META-INF/MANIFEST.MF` or configs for other platforms), and only one of each fits in the final `.jar`. They're harmless: Timpact doesn't use those files, and the plugin writes the manifest itself. Compiling the code produces no warnings with `-Xlint:all`.

UI tests don't need a display: they use Monocle (headless JavaFX) and a database in a temporary folder. To watch them in a real window, run `.\mvnw verify "-Dtestfx.headless=false"` and don't touch the mouse in the meantime: the tests move it.

### Building the Windows executable

1. Build and copy the `.jar` into an empty `dist` folder:

   ```powershell
   .\mvnw clean verify
   New-Item -ItemType Directory -Force dist
   Copy-Item target\Timpact.jar dist\
   ```

2. Generate the executable folder with `jpackage` (if `salida\Timpact-1.0.0` already exists, delete it first, since `jpackage` doesn't overwrite):

   ```powershell
   jpackage --type app-image --name Timpact --input dist --main-jar Timpact.jar `
     --main-class com.timpact.Launcher --icon src\main\resources\com\timpact\img\Timpact.ico `
     --app-version 1.0.0 --vendor "Irene Guerrero Recio" `
     --description "Timpact: el impacto de tu tiempo" `
     --copyright "© 2026 Irene Guerrero Recio" --dest salida
   Rename-Item salida\Timpact Timpact-1.0.0
   ```

3. Zip it for sharing with the `tar` built into Windows, which stores paths with "/" so the zip opens correctly on any system:

   ```powershell
   tar -a -c -f salida\Timpact-1.0.0-windows.zip -C salida Timpact-1.0.0
   ```

What each `jpackage` option does:

| Option | What it does |
|---|---|
| `--type app-image` | Creates a ready-to-use folder (not an installer) |
| `--name Timpact` | Name of the executable and folder: `Timpact.exe` |
| `--input dist` | Folder with the app files (the `.jar`) |
| `--main-jar Timpact.jar` | The `.jar` to run |
| `--main-class com.timpact.Launcher` | The class it starts from |
| `--icon …\Timpact.ico` | The `.exe` icon |
| `--app-version 1.0.0` | Version shown in the `.exe` properties |
| `--vendor "Irene Guerrero Recio"` | Company or author, in the `.exe` properties |
| `--description "…"` | The `.exe` description |
| `--copyright "© 2026 Irene Guerrero Recio"` | The `.exe` copyright |
| `--dest salida` | Where the folder is created |

The result is `salida\Timpact-1.0.0`: `Timpact.exe` alongside `app\` (the `.jar` and `Timpact.cfg`) and `runtime\` (a bundled Java runtime, from the JDK used to build it, with its licenses in `runtime\legal\`). The whole folder must be copied: the `.exe` alone won't run. `dist\` can be deleted afterwards.

## Technical decisions

The less common parts of the code, two lines each:

| What | Why |
|---|---|
| **`Launcher`** | The `.jar` starts from a class that doesn't extend `Application` and calls `App.main`. If the `.jar` started directly from `App`, Java would look for JavaFX as a module and throw "JavaFX runtime components are missing". |
| **`maven-shade-plugin`** | Bundles the app and all its libraries into a single `Timpact.jar`, so one file is enough to run it with `java -jar` and for `jpackage`. |
| **`project.build.outputTimestamp`** | Fixes the timestamp of files inside the `.jar`. Without it, each build stores the current time and the `.jar` changes even if the code doesn't; with it, two builds produce the same SHA-256. |
| **`version.properties` filtering** | Maven writes the pom version into that file at build time and `util.Version` reads it: the version is changed in one place only. Only that file is filtered, so CSS and FXML are left untouched. |
| **`PRAGMA user_version`** | SQLite stores its schema number inside the database itself. On startup, `InicializadorBD` compares it with the current one and, if it's lower, copies the file and upgrades the database in a transaction. |
| **`VACUUM INTO`** | Writes a consistent copy of the database even while the app has it open. Used by the backup and the copy before a schema upgrade. |
| **`Preferences`** | Java's API for storing small settings; on Windows, in the user's registry. Stores theme, window and what's already been shown, which aren't purchase data. |
| **`Timeline`** | A JavaFX timer that runs on the UI thread. Every minute it updates the wish countdowns and the automatic theme, and stops on its own when you switch screens. |
| **`ResourceBundle` and "bag"** | Copy lives in `messages.properties`. `Repertorio` shuffles it and doesn't repeat any line until all have been shown. |
| **`TrayIcon`** | The Windows system tray icon that allows native notifications from Java. Removed when the app closes. |
| **Monocle** | A JavaFX implementation that renders in memory: UI tests run without opening windows. |
| **`maven-enforcer-plugin`** | With a different JDK, Maven would fail later with hard-to-read errors; this way it stops at the start and says what's missing. |

## Product decisions

Why Timpact works the way it does.

### Product

| Decision | Why | Discarded alternative |
|---|---|---|
| The big number is always work time ("X h Y min"); euros stay in the background and the equivalent in days goes below, in grey. | Hours are the unit everyone can feel: you know what an afternoon of work is. "≈ 1.3 days" is harder to grasp and rounds. | Euros first; time in the "most impactful" unit. |
| Next to the hours, an everyday equivalence in the same time range ("3 free afternoons…"), picked at random. Always free time. | Comparing with free time connects with what you lose, and variety keeps it from becoming noise. | Comparing with other products ("that's 3 coffees"), which brings it back to money; a single fixed equivalence. |
| The equivalence uses the unit that fits its size: "less than 1 hour", hours, days, weeks, months (week × 4.33) or years. Never "≈ 0". | Understood at first glance. A test walks through the rule minute by minute with three profiles. | "≈ 0.1 days"; hiding the equivalence for small amounts. |
| A wish has a 72-hour pause (`DeseosService.HORAS_PAUSA`). You can decide earlier: the app asks, but lets you. | A hard lock turns the app into an obstacle. 72 hours is enough for the impulse to pass without forgetting the wish. | Blocking the purchase until the pause ends; configurable pauses; 48 hours. |
| When buying a wish early, "Esperar" (Wait) is the default button (Enter, Esc and the X); "Comprarlo ya" (Buy it now) is outlined and only reachable with the mouse or Space. | It's the only question with one irreversible option and one that costs nothing: a slip should lead to the one that costs nothing. | Two equal buttons; blocking the purchase. |
| Only "Descartar" (Discard) adds recovered hours; "Eliminar" (Delete) removes without adding (RN-08). | Delete is for fixing mistakes; if it counted, recovered hours would no longer be reliable. | A single button; letting delete count. |
| The button says what you gain: "Descartar · +10 h 23 min", and the notice turns it into something concrete. | You don't lose the product, you recover time, and you see it right as you decide. | A neutral "Discard"; a generic congratulation. |
| No points, streaks or badges. Milestones (first day, week and month recovered) are a one-time message. | Streaks create guilt when they break; the goal is to decide calmly, not to win. | Streaks, levels or a mascot. |
| Everything is stored in SQLite on the computer, with no accounts or connection. | If the app asks for your salary, it has to be able to honestly say it never leaves your machine. | A cloud account with sync. |
| Reasons are optional and user-defined: they can be unchecked, aren't saved when discarding, and are managed with the same dialog as categories. Five by default, 10 at most. | A unique name allows grouping in Statistics; with 10 at most, the pills fit in one or two lines. | Mandatory reason; free text; no limit. |
| Every purchase has a category (in the database, `NOT NULL` and `ON DELETE RESTRICT`). "Otros" (Other) is a regular category, last in the lists. Categories are managed from the form itself and, when deleting one that has purchases, you choose where they go, in a transaction. | A required field is handled the same everywhere, and the person knows which category those purchases belong to. Managing them where they're used avoids switching screens. | Allowing purchases without a category; deleting purchases with their category; an undeletable "Other"; a separate categories screen. |
| Prices from €0.01 to €100,000,000 (`Validador.PRECIO_MAXIMO`); from €10,000 the Calculator adds "Es una compra grande: tómate tu tiempo para decidir." (It's a big purchase: take your time to decide.), without blocking. | A big purchase is exactly when seeing it in hours helps most, and a finite limit protects against an extra zero. | No limit; €1,000,000 (too low for a home). |
| "¿Volverías a comprar…?" (Would you buy … again?) in Purchases, for the oldest unrated purchase between 7 and 30 days old; "Ahora no" (Not now) sets it aside until the next day. | After 7 days it's been used and the excitement has faded; after 30 it's no longer well remembered. | Asking at purchase time; asking about all of them at once. |
| From 3 unrated purchases, Purchases shows a notice with "Valorar ahora" (Rate now); "Ahora no" sets it aside for 7 days. "Sin valorar" (Unrated) is counted the same in Purchases and Statistics. | If two screens give two numbers for the same thing, people stop trusting it. | Also counting yesterday's purchases; two different counts. |
| Backup uses `VACUUM INTO`; deleting everything takes two steps and typing BORRAR (DELETE), and keeps the theme and window as they were. | It's the most destructive action: two steps and a word make it very hard to do by accident. | Copying the file manually (it could be copied half-written); a single "Are you sure?". |
| There's no "Undo": irreversible actions ask for confirmation (RN-09) and everything else is fixed by editing. | A real "Undo" means deferring every change, and a button that disappears in seconds can't be used calmly or by keyboard. | "Undo" for a few seconds in the notice. |
| Wishes already notified are stored per database; when the app opens, the ready ones appear in a single notification, and while it's open, one per wish. | The notice has to arrive even if the app was closed, but only once. | One notification per wish on open; storing it in the database. |
| The notification uses the program's name: with the `.exe`, "Timpact". | People use the executable, and there the name is already correct. | A native notifications library. |
| "Acerca de Timpact" (About Timpact) is a card at the bottom of Profile, with the version taken from `pom.xml`. | Profile is already the "your stuff" screen, and a single-source version always matches across the pom, the `.jar`, the `.exe` and the screen. | A separate window; a hand-written version. |

### Statistics

| Decision | Why | Discarded alternative |
|---|---|---|
| The main metric is the percentage of discarded wishes over decisions (purchases and discards), from 3 decisions, at the very top. | The goal is to decide better, not to stop buying. A percentage doesn't depend on salary, and with fewer than 3 decisions a 100% would be misleading. | Euros saved; total recovered hours. |
| The balance is framed positively: "Has recuperado el 40 % de lo que has gastado" (You've recovered 40% of what you've spent). | A negative number that rarely improves is discouraging; a percentage that rises with each discard shows progress. | The signed difference ("− 65 h"). |
| The monthly trend is compared with the same days of the previous month. | Comparing half a month with a full month is misleading; the same days aren't. | Comparing with the full previous month. |
| "Lo que destaca" (What stands out) is a single sentence with a fixed priority: the category with the most hours, otherwise the reason, otherwise recovered vs. spent. | One sentence gets read; three compete. The category answers the first question: where are my hours going? | Rotating several conclusions. |
| Sections separated by a thin line, and every card in the same order: title → grey sentence → figure → grey line → divider → conclusion. | If they all follow the same order, they're read the same way without thinking. | One box per section (boxes inside boxes). |
| "Por qué compras" (Why you buy) shows at most 5 reasons; "¿Valió la pena?" (Was it worth it?) has two columns whose percentages add up to exactly 100 (largest remainder method). | Two columns adding up to 100 are understood at a glance. | Rounding each percentage separately (1 out of 3 added up to 99%). |
| Big figures are shown as "X h Y min" and, from one working day up, with the equivalence below; in rows, "≈ 2.1 days · 42%" with the exact figure in the tooltip. | "≈ 2.1 days" is easier to picture than "16 h 35 min". | Removing exact hours. |
| The monthly chart starts at zero, with 3 months, four fixed rows below (month, equivalence, "Top", difference) and the current month not compared. | An axis starting at zero shows the real difference, and comparing half a month with a full one is misleading. | An axis that doesn't start at zero; a line chart. |
| The change is green if favorable and orange if not, arrow included; unchanged or no data, grey. | Color says whether the change is good for the person, without scolding. | Red for rising spending (red means delete and errors). |
| The category chart has at most 6 slices (the rest in "Otras"/Other), with a neutral palette alternating dark and light shades, and says what it includes. | A category in green would look like "recovered time". | A fixed color per category. |
| Without enough data, the card is dimmed and says what's missing ("Te faltan 2 compras con motivo para ver esto." — You need 2 more purchases with a reason to see this.). The 72-hour note appears in full the first time and then collapses into an (i). | An empty state should say what's missing and sit where the data will appear. | Hiding empty cards entirely. |

### Visual design

| Decision | Why | Discarded alternative |
|---|---|---|
| One color, one meaning: blue for brand and calculation, orange for spending, violet for wishes, green for recovered time and red for delete and errors. Color goes on the data, not the title. | That way color is learnable, and there's always text saying the same thing. | Decorative colors; colored titles. |
| A single orange for spending (`#B85000` in light, `#F0A05A` in dark). | Spending isn't an error: orange informs without scolding and reaches 4.5:1. | Red for spending, like a bank. |
| Wishes are violet (button, badge, pause bar). | Orange is already spending, and both appear together. | Wishes in another orange. |
| Only two radii (4 px for things you click, 6 px for containers), no shadows or gradients. | With two radii, shape also tells you what each thing is. | Rounded pills. |
| Equivalence bands take the tint of their data; all explanation boxes use the soft brand blue. | The background tells you what each box is about before you read it. | A dedicated color for notices. |
| An eight-size type scale on a 14 px base font that grows with the window. | With a few well-separated levels, hierarchy is visible without thinking. | The Calculator result at 34 px like everything else. |
| Italics only mark provisional data ("en curso", in progress). | If italics mean one thing only, it's learnable. | Another color for the current month. |
| Content is at most 1200 px wide and centered. | Very long lines are hard to read. | Left-aligned. |
| In a decision, all options carry the same weight (solid fill in their color). | The decision belongs to the person: persuasion lives in the information, not the design. | Filling only "Lo compro" or only "Descartar". |
| Rotating copy comes from a pool (at least 50 per section; in "Deseos que descartas", at least 10 per range and 50 across the four), drawn from a "bag", warm and never encouraging purchases. | A repeated sentence stops being noticed, and the tone has to be on your side. | Hard-coded copy. |
| All dialogs are set up in a single method (`Alertas.aplicarEstilo`). | No new dialog is left with JavaFX's default look. | Hand-styled buttons in each dialog. |
| All notices appear in a tray below each screen's title, and don't close on their own. | A single place is quickly learned, doesn't cover anything, and gives time to read. | Notices in a corner; auto-dismissing. |
| The logo is a progress ring with a T: three quarters in blue and the 12-to-3 quarter in orange. It comes from a single SVG. | Two shapes and two colors are recognizable at any size, and every icon is generated from the SVG. | A gradient logo. |
| The "Deseos" (Wishlist) button shows the tooltip "3 deseos listos para decidir" (3 wishes ready to decide) while there are any. | The badge is understood without knowing what the pause is. | Another counter somewhere else. |

### Interaction

| Decision | Why | Discarded alternative |
|---|---|---|
| Desktop-first: Wishlist buttons say what they act on ("Lo compré: Teclado mecánico" — I bought it: Mechanical keyboard), there are shortcuts (Ctrl+N, Ctrl+F, Delete, Enter, Esc), tables sort by header and there's no context menu. | One action, one place: what you see is what you can do. | A right-click menu. |
| The window opens at 80% of the screen (minimum 1100 × 700, never larger than the screen), remembers its size on close, and the sidebar has a fixed 210 px width. | Each frame does as little work as possible while resizing. | Saving the size while dragging. |

## Visual system

Colors live in `tema-claro.css` and `tema-oscuro.css`, as variables; rules in `base.css`. `ContrasteTemaTest` checks in both themes that every text reaches 4.5:1 against its background and that bars and borders reach 3:1.

### Colors and meaning

| Variable | Meaning | Light | Dark |
|---|---|---|---|
| `-c-fondo` | Window background | `#F4F5F7` | `#121416` |
| `-c-superficie` | Cards | `#FFFFFF` | `#1B1E22` |
| `-c-linea` | Borders and lines | `#E2E5EA` | `#353B42` |
| `-c-texto` | Text and neutral figures | `#1D2430` | `#E9ECEF` |
| `-c-texto-secundario` | Supporting text (grey) | `#3E4855` | `#CBD2DA` |
| `-c-texto-suave` | Icons and arrows | `#4A5462` | `#B4BCC5` |
| `-c-principal` | Brand, calculation and reflection (blue) | `#2F5F8A` | `#7FB0D3` |
| `-c-acento-texto` | Spending text and figures (orange) | `#B85000` | `#F0A05A` |
| `-c-acento` | Spending bars | `#D97D2E` | `#D9955A` |
| `-c-exito` | Recovered time (green) | `#1F6B45` | `#6FCB9C` |
| `-c-peligro` | Delete and errors (red) | `#A2362F` | `#EE8F94` |
| `-c-relleno-desear` | "Añadir a la lista de deseos" (Add to wishlist) button (violet) | `#6E4FA3` | `#7B5CB3` |
| `-c-relleno-descartar` | "Descartar" (Discard) button (green) | `#2E7D57` | `#2F7D58` |
| `-c-relleno-comprar` | Buy buttons and primary action (blue) | `#2F5F8A` | `#3A6E9C` |
| `-c-pausa-relleno` | Pause bar | `#7A5BB5` | `#B9A3E3` |
| `-c-deseo-fondo` / `-c-deseo-texto` | "Listo para decidir" (Ready to decide) and the sidebar badge | `#E9E1F5` / `#4B2E83` | `#3B2D57` / `#D8CCF2` |
| `-c-franja-marca` | Calculator band and explanation boxes | `#E4EDF6` | `#1C2A38` |
| `-c-franja-exito` | Wishlist band | `#E5F2EA` | `#1B2E24` |
| `-c-aviso-exito-fondo` / `-c-aviso-error-fondo` | Tray notices | `#E6EEF6` / `#F8E8E9` | `#1A2733` / `#331D20` |
| `-c-serie-1` … `-c-serie-6` | Category chart slices (for distinction only) | blues, teal and greys | light blues and greys |
| `-c-logo-azul` / `-c-logo-naranja` | Logo (same in both themes) | `#3A74A8` / `#D9822B` | `#3A74A8` / `#D9822B` |

### Type scale

Everything is in `em` on a 14 px base font, which grows with the window (14, 15, 16 or 17 px). There are eight sizes, the same ones listed in the `base.css` header, and `EscalaTipograficaTest` fails if another appears or anything goes below 13 px. Pixel values are based on the 14 px base font.

| Level | Size | Where |
|---|---|---|
| Calculator hero number | 56 px (4 em) | The Calculator result, the only one at this size |
| Large figure | 34 px (2.43 em) | `.dato` |
| Page title | 28 px (2 em) | `.titulo-pagina` |
| Section title | 20 px (1.43 em), semibold | `.titulo-bloque`, `.frase-destacada`, dialogs, app name |
| Card title | 16 px (1.14 em), semibold | `.nombre-dato`, `.titulo-seccion`, `.frase-intencion` |
| Main label and card conclusion | 15 px (1.07 em) | `.etiqueta-principal`, `.conclusion-tarjeta` |
| Body | 14 px (1 em) | Body text and tables |
| Supporting | 13 px (0.93 em), the minimum | `.explicacion`, `.ayuda`, `.linea-datos` |

The font is Segoe UI, with its true semibold, Segoe UI Semibold.

### Spacing and radii

| What | Values |
|---|---|
| Spacing | 4, 8, 12, 16, 24 and 32 px (`EscalaTipograficaTest` checks them in the CSS and FXML) |
| Radius for things you click or fill (buttons, fields, filters, tables, chips, badges) | 4 px |
| Radius for containers (cards, panels, bands, explanation boxes, notices) | 6 px |
| Max content width | 1200 px, centered |

Nothing is fully rounded, and there are no shadows, gradients or glows.

### Components

| Component | Look | Class |
|---|---|---|
| Card | Surface background, 1 px border, radius 6 | `.tarjeta` |
| Primary action (Calcular, "+ Añadir compra", Guardar) | Blue fill, white semibold text, 32 px tall | `.boton-primario` |
| Decision options (Lo compro / Añadir a la lista de deseos / Descartar; Lo compré / Descartar) | Solid fill in their color, all with the same weight | `.boton-comprar`, `.boton-desear`, `.boton-descartar` |
| Secondary action (Limpiar filtros, Exportar CSV, Ir a…) | Surface with grey border | `.boton` |
| Delete | Red border and text | `.boton-peligro` |
| Focus | 2 px outline in the text color with a white inner line | — |
| Notice | In each screen's tray, soft blue with its icon (errors in red) and an "×" to close it | `.bandeja-avisos`, `.aviso-exito`, `.aviso-error` |
| Statistics card | Title → grey sentence (13 px, with period) → figure with bar → grey data line (13 px, no period) → 1 px divider → conclusion (15 px, semibold) | `.nombre-dato`, `.subtitulo-tarjeta`, `.linea-datos`, `.separador-frase`, `.conclusion-tarjeta` |
| "Acerca de Timpact" (About Timpact) | Title, the logo at 32 px, four 14 px lines, divider and a grey line with the data folder | `.acerca-de-fila`, `.acerca-de-logo`, `.acerca-de-lineas` |

### Punctuation and language rules

These rules apply to the app's Spanish copy.

| Rule | Example |
|---|---|
| Sentences, notices, descriptions, explanations and conclusions end with a period. | «Perfil guardado.» |
| Titles, labels and standalone data have no period. | «≈ 2,1 semanas de trabajo», «Top: Ropa · 45 %» |
| Standalone data with two counts uses "y" (and), not "·". | «5 compras valoradas y 3 sin valorar» |
| Quotation marks are always «». | «Lo compro» |
| A non-breaking space goes between a number and its unit. | «10 h 23 min», «89,99 €» |
| Spanish formatting: decimal comma, dot for thousands, dd/MM/yyyy dates. | «1.234,56 €», «03/09/2026» |
| Informal "tú", warm tone, no guilt or lecturing, never encouraging purchases. | «Cada deseo que descartes sumará horas recuperadas.» |
| The same names for the same things: deseo (wish), compra (purchase), descartar (discard), horas recuperadas (recovered hours), pausa (pause), categoría (category), motivo (reason), valorar (rate). | — |

`PuntoFinalTest` checks the punctuation of all rotating copy and notices, and `RepertorioTest` checks that lines aren't repeated and don't encourage buying.

## Quality and testing

`.\mvnw clean verify` passes **340 unit tests and 124 UI tests**, with no failures and no compiler warnings under `-Xlint:all`. Tests cover 89.9% of lines, 79.9% of branches and 94.4% of methods (JaCoCo); what's left out is mainly startup (`App`, `Launcher`), the icon generator and some error branches. The report is at `target/site/jacoco/index.html`.

- **Unit tests** (JUnit 5, `*Test` classes): calculations, service rules, copy, formatting, validation, color contrast in both themes, and the database.
- **UI tests** (TestFX, `*IT` classes): they open the app headless (Monocle) and use it like a person would, on every screen and at window sizes from 911 × 485 (a 1366 × 768 laptop at 150%) to 2560 × 1440. Windows only.
- **Data safety:** all tests use a database in a temporary folder and their own preferences node; they never touch real data. On top of that, `pom.xml` gives them a dedicated data folder inside `target/` in case one doesn't set it.
- **Clean checkout:** the project builds and passes all tests from a folder containing only the repository files.
- **Reproducible build:** two consecutive builds of the same code produce the same `Timpact.jar` (same SHA-256).

To run a single test: `.\mvnw test "-Dtest=CalculadoraServiceTest"` (unit) or `.\mvnw verify "-Dit.test=PerfilIT" "-Dtest=NoHay" "-Dsurefire.failIfNoSpecifiedTests=false"` (UI).

## Third-party components

Timpact bundles JavaFX 21.0.8 (GPLv2 with the Classpath Exception), SQLite JDBC 3.46.1.2 (Apache 2.0) with SQLite, and, in the executable, the Java runtime from the JDK used to build it (Oracle No-Fee Terms and Conditions). For building and testing it uses JUnit, TestFX, Monocle, JaCoCo and Maven plugins, plus the Maven Wrapper (Apache 2.0). The full list, with versions, licenses and links, is in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

## Known technical debt

| What | Why it's like this |
|---|---|
| **Shared static state:** `MainController.instancia`, `EstadoCalculadora.ACTUAL`, `Aviso.bandeja` and `Tema.oscuroAplicado`. | There's a single window and a single session, so it works, but it couples the classes and forces tests to restore that state. Changing it now carries more risk than benefit. |
| **`util` and `services` depend on each other** through four UI pieces (`EscalaTexto`, `EstadoVentana`, `Hitos`, `Tema`). | Those pieces apply a service rule to JavaFX. The clean solution would be a dedicated package for them; see [Architecture](#architecture). |
| **Scattered strings:** rotating copy lives in `messages.properties`, but each screen's fixed text is in the services and controllers. | The `i18n` folder is a pool of copy, not a translation: the app is Spanish only. Translating it would first require extracting all fixed strings. |
| **`GeneradorIcono` lives in the app code** (`util`). | It's a development tool, but `javafx:run@generar-icono` only sees classes in `src/main`. Moving it out would need another source folder and another plugin; it stays here and isn't used at runtime. |

## Known limitations

- **Windows only.** The `.jar` includes the Windows JavaFX libraries, and the automatic theme and notifications rely on Windows.
- **A single work profile.** Timpact calculates with one income and one work schedule; there are no multiple profiles or users.
- **No sync.** Data lives in a local file, by design. Backups are restored by copying the file manually.
- **Unsigned executable.** That's why Windows SmartScreen warns you the first time.
- **Notifications only while the app is open or minimized.** With `java -jar`, they appear under the name `java.exe`.
- **Spanish only.**
- **Not tested with a screen reader** (see [Accessibility](#accessibility)).
- A discarded wish can't be edited or undone.
- While dragging the window edge, Windows may briefly show a stale frame (or black in the new area), especially at 150% scaling; this isn't caused by Timpact.

## FAQ

**Windows won't let me open Timpact ("Windows protected your PC").**
That's SmartScreen: it warns you because the executable isn't digitally signed. Click **More info** → **Run anyway**.

**Where is my data?**
In `%USERPROFILE%\.timpact\timpact.db`. The exact path is shown in Profile → **Acerca de Timpact** (About Timpact). Preferences are in the registry (see [Privacy, verified](#privacy-verified)).

**How do I start from scratch?**
Profile → **Borrar todos mis datos…** (Delete all my data…) and type BORRAR to confirm. It can't be undone, so you may want to make a backup first.

**How do I make a backup? And how do I restore it?**
Profile → **Exportar copia de seguridad…** (Export backup…) saves a `.db` file. To restore it, close Timpact and copy that file into `%USERPROFILE%\.timpact` named `timpact.db`.

**I don't get a notification when a wish's pause ends.**
Notifications only appear while Timpact is open or minimized. If Windows "Do not disturb" is on, Windows decides whether to show it. Even if it doesn't appear, the wish shows as "Listo para decidir" (Ready to decide) in Wishlist and in the sidebar.

**With `java -jar` the notification says "Java(TM) Platform SE binary" instead of "Timpact".**
Windows labels the notification with the name of the program that sends it. With the `.exe`, the program is `Timpact.exe` and it shows "Timpact" with its icon. With `java -jar` or `mvnw javafx:run` the program is `java.exe`: with Oracle's JDK it's called "Java(TM) Platform SE binary" (with another JDK, the name of its `java.exe`).

**Running the `.jar` shows "WARNING: Unsupported JavaFX configuration…".**
It appears in the console with `java -jar target\Timpact.jar`. JavaFX prefers to be loaded as a module, and inside the `.jar` it's just another library; it warns, but works normally. With `Timpact.exe` you won't see it, because the `.exe` doesn't open a console.

**Does it work on macOS or Linux?**
No. See [Known limitations](#known-limitations).

## Glossary

| Term | What it is |
|---|---|
| JavaFX CSS | Stylesheets like those on the web, with their own properties starting with `-fx-`. |
| CSV | A text file with one row per record and separated columns (here, by ";"), which Excel opens. |
| DAO | *Data Access Object*: the class that reads and writes one database table. |
| FXML | An XML file describing a JavaFX screen: which controls it has and how they're laid out. |
| JaCoCo | A tool that measures which parts of the code the tests exercise (coverage). |
| jar | A compressed file containing a Java program and what it needs; run with `java -jar`. |
| JavaFX | Java's library for building desktop interfaces (windows, buttons, tables, charts). |
| JDK | *Java Development Kit*: Java plus the tools to compile (`javac`) and package (`jpackage`). |
| jpackage | A JDK tool that turns a `.jar` into an `.exe` with its own Java runtime. |
| JUnit | Java's unit testing library. |
| Launcher | The class the `.jar` starts from; it exists so JavaFX works inside a single `.jar`. |
| Maven | A tool that builds the project, downloads libraries, runs tests and packages it. |
| Monocle | A JavaFX implementation that renders in memory, to run UI tests without a window. |
| MVC | Model-View-Controller: separating data, how it looks, and what connects them. |
| pom | `pom.xml`, the file that describes a Maven project. |
| Preferences | Java's API for storing small settings; on Windows, in the registry. |
| Windows Registry | Windows' configuration database; each user has their own (`HKEY_CURRENT_USER`). |
| SHA-256 | A file's "fingerprint": if two files have the same one, they're identical. |
| shade | `maven-shade-plugin`: bundles the app and all its libraries into a single `.jar`. |
| SmartScreen | The Windows filter that warns you before opening unsigned or little-known programs. |
| SQLite | A database that lives in a single file, with no server. |
| TestFX | A library for testing JavaFX interfaces by clicking buttons and typing like a person. |
| `user_version` | A number SQLite stores inside the database; Timpact uses it as its schema number. |
| WCAG | The W3C's Web Content Accessibility Guidelines; Timpact uses their minimum contrast levels (AA). |
| wrapper | The Maven Wrapper (`mvnw`): downloads and uses the right Maven version without installing it. |

## License and authorship

All rights reserved © 2026 Irene Guerrero Recio. You're free to use Timpact; to reuse or redistribute the code, please contact the author. The full text is in [LICENSE](LICENSE).

Contact: [LinkedIn](https://www.linkedin.com/in/ireneguerr)
