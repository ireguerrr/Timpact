# Timpact

**El impacto de tu tiempo**

Timpact es una aplicación de escritorio para Windows que traduce el precio de lo que quieres comprar a las horas y minutos de trabajo que te cuesta pagarlo. Con esa cifra delante decides con calma: lo compras, lo dejas 72 horas en tu lista de deseos o lo descartas y recuperas ese tiempo. Funciona sin cuentas y sin conexión, y tus datos no salen de tu equipo.

Versión 1.0.0 · Creado por Irene Guerrero Recio · [Descargar la última versión](../../releases/latest) · Contacto: [LinkedIn](https://www.linkedin.com/in/ireneguerr)

---

## Contenido

1. [Qué es y qué problema resuelve](#qué-es-y-qué-problema-resuelve)
2. [Descarga e instalación](#descarga-e-instalación)
3. [Qué hace](#qué-hace)
4. [Cómo se diseñó: del problema al producto](#cómo-se-diseñó-del-problema-al-producto)
5. [Cómo funciona el cálculo](#cómo-funciona-el-cálculo)
6. [Privacidad, comprobada](#privacidad-comprobada)
7. [Accesibilidad](#accesibilidad)
8. [Arquitectura](#arquitectura)
9. [Qué es cada cosa de la carpeta](#qué-es-cada-cosa-de-la-carpeta)
10. [Tecnologías](#tecnologías)
11. [Maven desde cero](#maven-desde-cero)
12. [Compilar, probar y generar el ejecutable](#compilar-probar-y-generar-el-ejecutable)
13. [Decisiones técnicas](#decisiones-técnicas)
14. [Decisiones de producto](#decisiones-de-producto)
15. [Sistema visual](#sistema-visual)
16. [Calidad y pruebas](#calidad-y-pruebas)
17. [Componentes de terceros](#componentes-de-terceros)
18. [Deuda técnica conocida](#deuda-técnica-conocida)
19. [Limitaciones conocidas](#limitaciones-conocidas)
20. [Preguntas frecuentes](#preguntas-frecuentes)
21. [Glosario](#glosario)
22. [Licencia y autoría](#licencia-y-autoría)

---

## Qué es y qué problema resuelve

Un precio en euros se compara con otros precios, no con tu vida: 90 € «parecen poco» o «parecen mucho» según el día. Pagar con tarjeta lo aleja todavía más, porque no se ve salir nada. Timpact lo pasa a la unidad que todo el mundo siente, las horas de trabajo: con tu sueldo neto y tu jornada calcula cuánto vale una hora tuya y, con ella, cuánto trabajo te cuesta cada cosa.

No te prohíbe nada ni te regaña: te ayuda a pararte a pensar. Si algo no está claro, lo dejas 72 horas en la lista de deseos; si lo descartas, esas horas se suman a tu tiempo recuperado. Es para cualquier persona que cobre un sueldo y quiera gastar con más calma, sin hojas de cálculo.

## Descarga e instalación

**Requisitos para usarla:** Windows 10 u 11 de 64 bits. No hace falta instalar Java: Timpact lleva el suyo.

En [Releases](../../releases/latest) hay dos zips:

| Zip | Para quién | Qué lleva |
|---|---|---|
| `Timpact-1.0.0-windows.zip` | Para usar la app | La carpeta `Timpact-1.0.0` con `Timpact.exe`, `app\` (el programa: `Timpact.jar` y su configuración, `Timpact.cfg`) y `runtime\` (el Java que usa la app). |
| `Timpact-1.0.0-codigo.zip` | Para leer, compilar o modificar el código | `src\`, `.mvn\`, `mvnw`, `mvnw.cmd`, `pom.xml`, `README.md`, `LICENSE`, `THIRD-PARTY-NOTICES.md`, `docs\`, `.gitignore` y `.gitattributes`. |

Para usarla:

1. Descarga `Timpact-1.0.0-windows.zip`.
2. Descomprímelo donde quieras, por ejemplo en `Documentos`. Se crea la carpeta `Timpact-1.0.0`.
3. Abre `Timpact.exe`, dentro de esa carpeta. No muevas el `.exe` fuera de ella: necesita las carpetas `app` y `runtime` que tiene al lado.

**Si Windows muestra «Windows protegió su PC» (SmartScreen):** pulsa **Más información** y después **Ejecutar de todas formas**. Sale porque el ejecutable no está firmado digitalmente, así que Windows no sabe quién lo publica.

**Para desinstalar:** borra la carpeta `Timpact-1.0.0`. Timpact no instala nada más. Para borrar también tus datos y tus preferencias, mira [Qué hacer con tus datos](#qué-hacer-con-tus-datos).

### Primeros pasos

1. **Crea tu perfil.** La primera vez, Timpact abre Perfil: escribe tu ingreso mensual neto y tus horas de trabajo y pulsa **Guardar perfil**. Verás cuánto vale tu hora.
2. **Calcula.** En la Calculadora, escribe qué quieres comprar y su precio, y pulsa **Calcular**.
3. **Decide.** **Lo compro** lo guarda en Compras; **Añadir a la lista de deseos** lo deja 72 horas en Deseos para pensarlo; **Descartar** suma ese tiempo a tus horas recuperadas.
4. **Mira tus estadísticas.** Cuando lleves unas cuantas decisiones, Estadísticas te enseña en qué se van tus horas y cuánto tiempo has recuperado.

## Qué hace

### Por pantalla

| Pantalla | Qué puedes hacer |
|---|---|
| **Calculadora** | Escribes qué quieres y su precio, y te dice cuánto trabajo cuesta («10 h 23 min»), con su equivalencia en horas o días de trabajo, una comparación con algo de la vida diaria y la parte de tu mes laboral que se lleva. Puedes marcar por qué lo quieres (*Lo necesito*, *Me apetece*, *Es un regalo*, *Por aburrimiento*, *Para animarme* o un motivo tuyo) y elegir su categoría. Luego decides: **Lo compro**, **Añadir a la lista de deseos** o **Descartar**. Si te vas a otra pantalla, el cálculo te espera hasta que decides. |
| **Compras** | Tu historial de compras, con búsqueda por nombre, filtro por categoría, alta manual, edición y borrado con confirmación. Arriba, el resumen: número de compras, horas y euros en total y las horas de este mes. |
| **Deseos** | Tu lista de deseos, cada uno con su pausa de reflexión de 72 horas y la cuenta atrás. Cuando termina, el deseo queda «Listo para decidir»: **Lo compré** o **Descartar**. La pausa es una sugerencia, no un bloqueo: puedes decidir antes. Arriba, las horas que has recuperado descartando deseos; debajo, los descartados recientes. |
| **Estadísticas** | Lo que destaca de tus compras, el balance entre horas recuperadas y gastadas, lo que aprendes de tus compras (qué parte de tus deseos descartas, por qué compras y si las compras valieron la pena), las horas gastadas y recuperadas este mes, las horas por categoría y las horas por mes. Pulsando una categoría ves sus compras. |
| **Perfil** | Tu nombre (opcional), tu ingreso mensual neto y tus horas de trabajo por semana y por día, comprobados mientras escribes. Enseña cuánto vale tu hora y, con el botón **(i)**, la fórmula con tus datos. Desde aquí haces la copia de seguridad, borras todos tus datos y ves la tarjeta **Acerca de Timpact** (versión, autoría y la carpeta real donde están tus datos). |

### Además

- **Temas claro, oscuro y automático.** En Automático, Timpact sigue el tema de Windows, también si lo cambias con la app abierta.
- **Exportar a CSV.** Compras → **Exportar CSV** guarda las compras que estás viendo (con los filtros puestos) en un archivo que Excel abre directamente: UTF-8 con BOM, columnas separadas por «;» y coma decimal.
- **Copia de seguridad.** Perfil → **Exportar copia de seguridad…** guarda toda tu base de datos en un archivo `.db`.
- **Borrar todos los datos.** Perfil → **Borrar todos mis datos…** lo borra todo después de confirmarlo dos veces (la segunda, escribiendo BORRAR). Timpact queda como el primer día.
- **Categorías y motivos propios.** Se crean, se renombran y se eliminan desde el propio formulario, en la Calculadora y en Compras. Toda compra tiene categoría: si eliminas una que tiene compras, eliges a cuál pasan.
- **«¿Volverías a comprarlo?».** Entre 7 y 30 días después de una compra, Compras te pregunta si la volverías a comprar. Con tus respuestas, Estadísticas te dice qué parte de tus compras valió la pena.
- **Avisos.** Las confirmaciones, los errores y los hitos (tu primera jornada, semana y mes de trabajo recuperados) salen debajo del título de cada pantalla y se quedan hasta que los cierras.
- **Notificaciones de Windows.** Cuando un deseo termina su pausa, Windows te avisa con una notificación, si Timpact está abierta o minimizada.

### Teclado

Puedes moverte con Tab y usar estos atajos:

| Atajo | Qué hace |
|---|---|
| Ctrl+N | Compra nueva (desde Deseos, abre la Calculadora para un deseo nuevo) |
| Ctrl+F | Buscar en Compras |
| Intro o doble clic | Editar la compra elegida en Compras |
| Supr | Eliminar la fila elegida (pide confirmación) |
| Esc | Cerrar un diálogo o un aviso; en Compras, dejar de editar y volver a una compra nueva |

## Cómo se diseñó: del problema al producto

### 1. Problema y referencias

| Referencia | Qué aporta a Timpact |
|---|---|
| Prelec y Simester (2001) | Pagar con tarjeta hace gastar más: el precio, solo en euros, se nota poco. |
| Thoreau, *Walden* (1854) | El coste de algo es la cantidad de vida que se cambia por ello. |
| Robin y Domínguez, *La bolsa o la vida* (1992) | La energía vital: el dinero como horas de vida que se cambian por él. |

De ahí sale la idea central: enseñar el precio en la unidad que sí se nota, las horas de tu trabajo, en el momento de decidir.

### 2. Lo que ya existe

| Aplicación | Qué hace | Qué añade Timpact |
|---|---|---|
| Monefy | Registra ingresos y gastos en dinero, por categorías, con estadísticas. | El gasto se mide en horas de trabajo, no en euros. |
| Time Is Money | Extensión del navegador que convierte los precios de las páginas web en horas de trabajo a partir de un sueldo por hora. | Parte del sueldo mensual neto y la jornada, y no se queda en la cifra: lleva a una decisión. |
| Worth My Time Calculator | Calcula cuántas horas y días de trabajo cuesta un precio. | Lo que pasa después de ver la cifra: la pausa de 72 horas, las horas recuperadas al descartar y lo que aprendes de tus compras. |

### 3. Hipótesis y alcance

**Hipótesis:** si ves el precio en horas de tu trabajo justo antes de comprar, y tienes una forma cómoda de aplazar la decisión, decides con más calma, sin sentir que te vigilan ni que te regañan.

| Entra | Se queda fuera, y por qué |
|---|---|
| Un solo perfil laboral, en un único equipo | Varias personas o perfiles complican el cálculo y no hacen falta para probar la idea. |
| Todo local, en SQLite | Sin cuentas ni conexión: si la app pide el sueldo, tiene que poder decir con honestidad que no sale del equipo. |
| Una pausa sugerida, no un bloqueo | Un bloqueo convierte la app en un obstáculo y se abandona. |
| Hitos que salen una sola vez | Sin rachas, puntos ni medallas: las rachas generan culpa al romperse. |

### 4. Requisitos, casos de uso y plan de pruebas

Los diagramas están en [`docs/Diagramas/`](docs/Diagramas/), en formato draw.io (se abren en [app.diagrams.net](https://app.diagrams.net) o con draw.io de escritorio):

| Diagrama | Archivo |
|---|---|
| Casos de uso (CU-01 a CU-10) | [`Diagrama_de_casos_de_uso.drawio`](docs/Diagramas/Diagrama_de_casos_de_uso.drawio) |
| Entidad-relación | [`Diagrama_ER.drawio`](docs/Diagramas/Diagrama_ER.drawio) |
| Clases por capas | [`Diagrama_de_clases.drawio`](docs/Diagramas/Diagrama_de_clases.drawio) |
| Arquitectura | [`Arquitectura_Timpact.drawio`](docs/Diagramas/Arquitectura_Timpact.drawio) |

Las reglas de negocio (RN-01 a RN-10) están en [Cómo funciona el cálculo](#reglas-de-negocio), y las pruebas que las comprueban, en [Calidad y pruebas](#calidad-y-pruebas).

### 5. Diseño

- **Wireframes y prototipo en Figma** de las cinco pantallas, en claro y en oscuro.
- **Sistema visual** con variables de color, una escala tipográfica y una de espaciados: ver [Sistema visual](#sistema-visual).
- **Contraste WCAG 2.1 AA** medido en los dos temas: `ContrasteTemaTest` lo comprueba en cada compilación (ver [Accesibilidad](#accesibilidad)).

### 6. Construcción

MVC + DAO en Java 21 y JavaFX, con SQLite. Las reglas viven en servicios sin JavaFX ni SQL, para poder probarlas solas. Ver [Arquitectura](#arquitectura) y [Decisiones técnicas](#decisiones-técnicas).

### 7. Pruebas

Pruebas unitarias, pruebas de interfaz que usan la app como una persona y pruebas en tamaños de ventana desde un portátil pequeño al 150 % hasta 2560 × 1440. Ver [Calidad y pruebas](#calidad-y-pruebas).

### 8. Qué cambió después de escuchar a personas

Una prueba de usabilidad cualitativa con 5 personas, del 13 al 21 de noviembre de 2026. Después de ella:

| Qué | Resultado |
|---|---|
| La pausa de reflexión | Pasó de 48 a 72 horas. |
| Las categorías | Se gestionan desde el propio formulario (Calculadora y Compras). |
| La tendencia del mes | Se compara con los mismos días del mes anterior. |

### 9. Qué queda fuera y qué aprendí

Lo que no hace Timpact está en [Limitaciones conocidas](#limitaciones-conocidas), y lo que conviene mejorar en el código, en [Deuda técnica conocida](#deuda-técnica-conocida).

## Cómo funciona el cálculo

| Regla | Fórmula |
|---|---|
| Valor de tu hora | ingreso mensual neto ÷ (horas semanales × 4,33) |
| Tiempo de trabajo | precio ÷ valor de la hora × 60, redondeado al minuto y como mínimo 1 minuto |
| Pausa de reflexión | 72 horas desde que añades el deseo |

Se cuentan 4,33 semanas por mes (52 semanas ÷ 12 meses).

**Ejemplo.** Con 1.500 € netos al mes y 40 horas a la semana, tu hora vale 1.500 ÷ (40 × 4,33) = **8,66 €**. Unos auriculares de 89,99 € cuestan 89,99 ÷ 8,66 × 60 = 623 minutos: **10 h 23 min de trabajo**, unos 1,3 días si trabajas 8 horas al día. Un café de 3 € son 21 minutos.

Algunas cosas que conviene saber:

- Cada compra guarda el valor de tu hora del día en que la registraste. Si cambias el perfil, las compras ya guardadas no se recalculan.
- Si cobras pagas extra, escribe tu **neto anual dividido entre 12** (por ejemplo, 14 pagas de 1.500 € son 21.000 ÷ 12 = 1.750 €).
- No se tienen en cuenta las vacaciones: el resultado es orientativo.
- Los importes se escriben con coma o con punto decimal, como mucho 2 decimales y sin puntos de miles (`1500`, `49,99`, `49.99`). Si escribes `1.500,50`, Timpact te pide que lo escribas sin el punto.

### Límites de los campos

Son los mismos en la pantalla (`Validador`) y en la base de datos (los `CHECK` de `01_crear_tablas.sql`).

| Campo | Límite |
|---|---|
| Precio | de 0,01 € a 100.000.000 € |
| Ingreso mensual neto | de 1 € a 1.000.000 € |
| Horas por semana | de 1 a 168 |
| Horas por día | de 1 a 24, y que encajen con las de la semana (no más que las de la semana, ni tan pocas que 7 días no lleguen) |
| Nombre del producto | hasta 60 caracteres |
| Nombre de una categoría | hasta 30 caracteres |
| Nombre de un motivo | hasta 24 caracteres (como mucho 10 motivos) |
| Notas | hasta 200 caracteres |
| Tu nombre | hasta 30 caracteres |

### Reglas de negocio

Los comentarios del código citan estas reglas por su código (por ejemplo, `// RN-05`).

| Código | Regla |
|---|---|
| RN-01 | El valor de la hora es el ingreso mensual neto ÷ (horas semanales × 4,33). |
| RN-02 | El tiempo de trabajo es precio ÷ valor de la hora × 60, redondeado y como mínimo 1 minuto. |
| RN-03 | Cada compra guarda el valor de la hora del momento en que se registró. Al editarla, sus minutos se recalculan con ese valor, no con el perfil actual. |
| RN-04 | Sin perfil no se puede calcular: la app abre Perfil al arrancar y la Calculadora pide crearlo. |
| RN-05 | Los campos tienen los límites de la tabla de arriba, iguales en la pantalla y en la base de datos. |
| RN-06 | Un deseo solo puede pasar a comprado o a descartado. |
| RN-07 | La fecha de una compra no puede ser posterior a hoy. |
| RN-08 | Las horas recuperadas son la suma de los deseos descartados (eliminar un deseo no suma). |
| RN-09 | Eliminar pide confirmación, con «Cancelar» como botón por defecto. |
| RN-10 | Los nombres de las categorías y de los motivos no se repiten, sin distinguir mayúsculas. |

## Privacidad, comprobada

Timpact no tiene cuentas y no envía nada a ningún sitio. Estas son las comprobaciones, para que cualquiera pueda repetirlas.

### Red

| Comprobación | Resultado |
|---|---|
| Buscar `java.net`, `HttpClient`, `URL`, `URI`, `Socket`, `InetAddress`, `URLConnection`, `HostServices` y `WebView` en `src/main` | Ninguna coincidencia: el código de Timpact no usa la red. |
| Dependencias que van en el `.jar` | JavaFX (`controls` y `fxml`, sin `javafx-web`) y `sqlite-jdbc`. Las referencias a `java.net` que tienen `sqlite-jdbc` y JavaFX están en el código que lee sus bibliotecas nativas desde dentro del propio `.jar` (`getResource`) para extraerlas. |
| Procesos que lanza | Uno: `reg query` (de Windows) para leer si el tema de Windows es claro u oscuro (`TemaSistemaService`). |

### Qué escribe y dónde

| Qué | Dónde | Cuándo |
|---|---|---|
| La base de datos | `%USERPROFILE%\.timpact\timpact.db` (o la carpeta de `-Dtimpact.carpeta`) | Siempre |
| Copia antes de actualizar el esquema | `timpact.db.antes-vN`, en la misma carpeta | Solo si encuentra una base con un esquema más antiguo |
| Copia de seguridad | El archivo `.db` que elijas | Solo cuando la pides |
| CSV de compras | El archivo que elijas | Solo cuando lo pides |
| Preferencias (tema, ventana, avisos ya vistos, deseos ya notificados) | Registro de Windows: `HKEY_CURRENT_USER\Software\JavaSoft\Prefs\com\timpact\util` | Al usar la app |
| La biblioteca nativa de SQLite | Carpeta temporal de Windows (`%TEMP%`, archivos `sqlite-…`) | Al abrir la base; la escribe `sqlite-jdbc` |
| Las bibliotecas nativas de JavaFX | `%USERPROFILE%\.openjfx\cache\` | Al arrancar; las escribe JavaFX porque van dentro del `.jar` |

Para buscarlo tú: `Select-String -Path src\main\java\**\*.java -Pattern 'java.net|HttpClient|Socket'` no devuelve nada, y las escrituras están en `ConexionBD`, `InicializadorBD`, `DatosDAO`, `ExportadorCsv` y los usos de `Tema.preferencias()`.

### Qué hacer con tus datos

- **Base de datos:** la primera vez se crea vacía, solo con las categorías (Ocio, Tecnología, Ropa, Alimentación, Hogar y Otros) y los motivos de partida. La ruta exacta de tu equipo sale en Perfil → **Acerca de Timpact**.
- **Copia antes de actualizar:** si Timpact encuentra una base de datos con un esquema más antiguo, antes de tocarla guarda una copia en la misma carpeta (`timpact.db.antes-vN`, donde N es el número del esquema al que se actualiza) y después la actualiza sin perder nada.
- **Otra carpeta de datos:** con la propiedad `timpact.carpeta` la app usa otra carpeta (por ejemplo, `java "-Dtimpact.carpeta=C:\temp\timpact-prueba" -jar target\Timpact.jar`). Sirve para probar sin tocar tus datos; las pruebas automáticas la usan siempre.
- **Las preferencias no están en `.timpact`:** borrar esa carpeta no las borra.

| Quieres… | Cómo |
|---|---|
| Hacer una copia de seguridad | Perfil → **Exportar copia de seguridad…** y elige dónde guardarla. |
| Recuperar una copia | Cierra Timpact y copia el archivo a `%USERPROFILE%\.timpact` con el nombre `timpact.db` (sustituye al que haya). |
| Empezar de cero | Perfil → **Borrar todos mis datos…** y escribe BORRAR. Se borran tu perfil, tus compras, deseos y descartes, y las categorías y motivos que hayas creado; vuelven las de partida. El tema y la ventana se quedan. |
| Desinstalar del todo | Cierra Timpact y borra la carpeta `Timpact-1.0.0`, la carpeta `%USERPROFILE%\.timpact` y las preferencias con el comando de abajo. |

```powershell
reg delete "HKCU\Software\JavaSoft\Prefs\com\timpact" /f
```

## Accesibilidad

Solo lo que está medido o comprobado en pruebas.

| Qué | Cómo se comprueba |
|---|---|
| Contraste: texto a 4,5:1 o más y bordes, barras e iconos a 3:1 o más, en los temas claro y oscuro (WCAG 2.1 AA) | `ContrasteTemaTest` lee los colores de `tema-claro.css` y `tema-oscuro.css` y falla si alguna pareja no llega. Los iconos (`-c-texto-suave`) se exigen a 4,5:1, como un texto. |
| Uso con teclado: Ctrl+N, Ctrl+F, Intro, Supr, Esc y Espacio, y dónde queda el foco al abrir pantallas y diálogos | `InteraccionIT`, `EscritorioIT` y `DialogosIT`. |
| Foco visible | Un borde de 2 px en todo lo que se puede enfocar, definido en `base.css` (`:focus-visible`). Está en el CSS, pero no hay una prueba que lo mida. |
| Nombres accesibles | Hay `accessibleText` en 2 elementos de los FXML y en 11 sitios del código (por ejemplo, los botones de icono). `PerfilIT`, `BandejaAvisosIT` e `InicioConDeseosListosIT` comprueban algunos. No se ha revisado que todos los controles lo tengan. |
| Tamaño de letra | Nada baja de 13 px (`EscalaTipograficaTest`), y la letra base crece con la ventana: 14, 15, 16 o 17 px (`EscalaTextoServiceTest`). |
| Tamaños de ventana | `TamanosVentanaIT`: de 911 × 485 (un portátil de 1366 × 768 al 150 %) a 2560 × 1440, sin textos cortados. |

**Lo que no se ha comprobado:** el uso con un lector de pantalla (Narrador, NVDA), el orden completo de Tab en cada pantalla y el modo de alto contraste de Windows.

## Arquitectura

Timpact sigue el patrón **MVC + DAO**. Cada pantalla es una vista FXML con su controlador; las reglas de negocio y los cálculos están en los servicios, y el acceso a la base de datos, en los DAO.

| Capa | Paquete | Qué hace |
|---|---|---|
| Modelo | `model` | Los datos (perfil, compra, categoría, motivo…). No depende de ningún otro paquete de Timpact, ni de JavaFX ni de SQL. |
| DAO | `dao` | El único sitio con SQL: lee y escribe en SQLite, crea la base y actualiza su esquema. |
| Servicios | `services` | Las reglas de negocio, los cálculos y las frases. Sin JavaFX ni SQL. |
| Controladores | `controller` | Uno por pantalla: leen lo que escribes, piden los datos a los DAO, usan los servicios para las reglas y enseñan el resultado. Los textos de presentación de cada pantalla se montan en su controlador. |
| Utilidades | `util` | Piezas compartidas: formato de números y fechas y validación (`Formato`, `Validador`, sin JavaFX), y piezas de interfaz (avisos, diálogos, temas, tablas, iconos). |
| Vistas | `view`, `css` | Cómo se ve cada pantalla (FXML) y sus estilos (CSS). |

Las dependencias van en un sentido: controladores → servicios → DAO → modelo. Ningún DAO conoce a un servicio ni a un controlador, ningún servicio conoce a un controlador y el modelo no conoce a nadie. `Formato` y `Validador` solo dependen del modelo, y los usan los DAO y los servicios. **La excepción** son cuatro piezas de interfaz de `util` que aplican a JavaFX una regla de un servicio: `EscalaTexto` (con `EscalaTextoService`), `EstadoVentana` (con `VentanaService`), `Hitos` (con `HitosService`) y `Tema` (con `TemaSistemaService`). Por ellas, `util` y `services` se usan mutuamente.

```
Timpact/
├── pom.xml                        Configuración de Maven
├── mvnw, mvnw.cmd, .mvn/          Maven Wrapper: descarga Maven solo
├── README.md                      Este documento
├── LICENSE                        Licencia
├── THIRD-PARTY-NOTICES.md         Componentes de terceros y sus licencias
├── docs/Diagramas/                Diagramas en draw.io
└── src/
    ├── main/java/com/timpact/
    │   ├── App.java               La aplicación JavaFX: prepara la base de datos y abre la ventana
    │   ├── Launcher.java          Punto de entrada del .jar y del .exe
    │   ├── model/                 Datos
    │   ├── dao/                   Acceso a SQLite
    │   ├── services/              Reglas de negocio
    │   ├── controller/            Un controlador por pantalla
    │   └── util/                  Formato, validación, avisos, diálogos, temas, tablas, iconos, versión
    ├── main/resources/com/timpact/
    │   ├── view/                  Las seis vistas FXML (ventana principal y cinco pantallas)
    │   ├── css/                   Estilos comunes y colores de los temas claro y oscuro
    │   ├── i18n/messages.properties   Las frases que varían
    │   ├── img/                   Logo (SVG), iconos de la ventana (PNG) y Timpact.ico
    │   ├── sql/01_crear_tablas.sql    Tablas, límites y datos de partida
    │   └── version.properties     La versión, que Maven copia del pom.xml
    └── test/java/com/timpact/     Pruebas unitarias (*Test) y de interfaz (*IT)
```

## Qué es cada cosa de la carpeta

### Raíz

| Archivo o carpeta | Qué es |
|---|---|
| `pom.xml` | La configuración de Maven: versión, dependencias, plugins y cómo se compila (ver [Maven desde cero](#maven-desde-cero)). |
| `mvnw` | Maven Wrapper para Linux y macOS (en Windows se usa `mvnw.cmd`). |
| `mvnw.cmd` | Maven Wrapper para Windows: el comando que se usa en este documento (`.\mvnw`). |
| `.mvn/wrapper/maven-wrapper.properties` | Qué versión de Maven descarga el wrapper (3.9.9) y de dónde. |
| `README.md` | Este documento. |
| `LICENSE` | La licencia de Timpact. |
| `THIRD-PARTY-NOTICES.md` | Los componentes de terceros que lleva Timpact y sus licencias. |
| `.gitignore`, `.gitattributes` | Qué no se sube al repositorio y cómo trata git los finales de línea y los binarios. |
| `src/` | El código fuente, los recursos y las pruebas. |
| `docs/Diagramas/` | Diagramas de draw.io: casos de uso, entidad-relación, clases y arquitectura. Van en el repositorio y en el zip de código. |
| `salida/` | Se crea al generar el ejecutable: la carpeta `Timpact-1.0.0` y los zips. No va en el repositorio. |
| `target/` | Lo crea Maven al compilar: clases, `Timpact.jar` e informes. Se puede borrar; se vuelve a crear. |
| `dist/` | Carpeta de paso para `jpackage` (solo lleva `Timpact.jar`). Se puede borrar después de generar el ejecutable. |

### Código: `src/main/java/com/timpact`

| Paquete o archivo | Qué contiene |
|---|---|
| `App.java` | La aplicación JavaFX: prepara la base de datos, elige el tamaño inicial y el tema, y abre la ventana. |
| `Launcher.java` | El punto de entrada del `.jar` y del `.exe`; llama a `App` (ver [Decisiones técnicas](#decisiones-técnicas)). |
| `model/` | Los datos: `PerfilLaboral` (con las 4,33 semanas por mes), `Compra`, `Categoria`, `Motivo`, `EstadoCompra` (comprada, deseada o descartada), `ModoTema`, `Valoraciones`, `ElementoLista` (lo común a categorías y motivos) y `EstadoCalculadora` (lo que hay escrito en la Calculadora mientras la app está abierta). |
| `dao/` | El acceso a SQLite: `ConexionBD` (abre las conexiones), `InicializadorBD` (crea la base y actualiza su esquema), `PerfilDAO`, `CompraDAO`, `CategoriaDAO`, `MotivoDAO`, `DatosDAO` (copia de seguridad y borrado) y `ListaEditable` (lo común a categorías y motivos). |
| `services/` | Las reglas de negocio: cálculos (`CalculadoraService`), deseos y pausa (`DeseosService`, con `HORAS_PAUSA`), estadísticas (`AprendizajeService`, `DescubrimientoService`, `HorasPorMesService`, `CategoriasGraficoService`, `ResumenService`), frases (`Repertorio`, `EquivalenciasService`, `ReflexionService`), valoraciones (`ValoracionService`, `AvisoComprasService`), hitos (`HitosService`), categorías (`CategoriaService`, `FiltrosService`), edición (`EdicionCompraService`), datos (`DatosService`), tema de Windows (`TemaSistemaService`), letra (`EscalaTextoService`) y ventana (`VentanaService`). |
| `controller/` | Un controlador por pantalla (`MainController`, `CalculadoraController`, `ComprasController`, `DeseosController`, `EstadisticasController`, `PerfilController`) y `DialogoLista` (crear, renombrar y eliminar categorías y motivos). |
| `util/` | Formato (`Formato`), validación (`Validador`), diálogos (`Alertas`), avisos (`Aviso`, `BandejaAvisos`), tema (`Tema`), tablas (`Tablas`), ayudas de pantalla (`Pantalla`), iconos (`Iconos`, `LogoTimpact`), letra (`EscalaTexto`), ventana (`EstadoVentana`), CSV (`ExportadorCsv`), hitos (`Hitos`), animación (`Animacion`), notificaciones (`NotificacionWindows`), versión (`Version`) y la herramienta que genera los iconos (`GeneradorIcono`, ver [Deuda técnica conocida](#deuda-técnica-conocida)). |

### Recursos: `src/main/resources/com/timpact`

| Archivo o carpeta | Qué es |
|---|---|
| `view/*.fxml` | Las vistas: `main.fxml` (ventana y menú lateral), `calculadora.fxml`, `compras.fxml`, `deseos.fxml`, `estadisticas.fxml` y `perfil.fxml`. |
| `css/base.css` | Todas las reglas de estilo (tamaños, espacios, componentes). |
| `css/tema-claro.css`, `css/tema-oscuro.css` | Los colores de cada tema, como variables (`-c-texto`, `-c-principal`…). |
| `i18n/messages.properties` | El repertorio de frases que varían (equivalencias, reflexiones, avisos de deseos…): al menos 50 por sección, y en «Deseos que descartas», al menos 10 por tramo y 50 entre los cuatro. No es una traducción: la app está solo en español. |
| `img/timpact-logo.svg` | El logo: la única fuente del dibujo. |
| `img/timpact-logo-simple.svg` | El logo con trazos más gruesos, para los iconos de 16 y 24 px. |
| `img/icono-16.png` … `img/icono-256.png` | Los iconos de la ventana (16, 24, 32, 48, 64, 128 y 256 px), generados desde el SVG. |
| `img/Timpact.ico` | El icono del ejecutable, generado desde el SVG; lo usa `jpackage`. |
| `sql/01_crear_tablas.sql` | El esquema de la base de datos (tablas, límites, índices) y las categorías y motivos de partida. Va dentro del `.jar`. |
| `version.properties` | La versión de la app. Maven escribe en él la del `pom.xml` al compilar. |

### Pruebas: `src/test/java/com/timpact`

| Paquete | Qué prueba |
|---|---|
| `dao/` | La base de datos: creación, consultas, borrado con reasignación de categoría, motivos y la actualización del esquema sin perder datos (`ActualizacionEsquemaTest`, `CategoriaObligatoriaTest`, `PrecioMaximoTest`). |
| `services/` | Las reglas de negocio: cálculos, pausa, estadísticas, equivalencias, valoraciones, hitos, edición, datos y las frases (`RepertorioTest`: cuántas hay por sección, sin duplicados ni palabras que empujen a comprar; `PuntoFinalTest`: puntuación). |
| `util/` | Formato y validación, el CSV, el contraste de colores de los dos temas (`ContrasteTemaTest`), la escala de letra y espacios (`EscalaTipograficaTest`), iconos y logo, la versión (`VersionTest`) y el fondo al redimensionar. |
| `ui/` | Las pruebas de interfaz (TestFX): cada pantalla, los diálogos, el teclado, los tamaños de ventana, los temas, los textos y la tarjeta «Acerca de». `PruebaInterfaz` es la base común (base de datos en una carpeta temporal). `DatosDePrueba` llena esa base con un uso realista (compras, deseos y descartes de varios meses, con nombres como «Alex» o «Piso en el centro»), para probar pantallas con datos. |

## Tecnologías

| Para | Qué | Versión |
|---|---|---|
| Lenguaje | Java | 21 |
| Interfaz | JavaFX (FXML y CSS) | 21.0.8 |
| Base de datos | SQLite, con el driver `sqlite-jdbc` | 3.46.1.2 |
| Compilación | Maven, con el Maven Wrapper | 3.9.9 |
| Pruebas unitarias | JUnit 5 | 5.10.2 |
| Pruebas de interfaz | TestFX y Monocle (JavaFX sin ventana) | 4.0.18 y 21.0.2 |
| Cobertura | JaCoCo | 0.8.12 |
| Ejecutable de Windows | jpackage, del JDK 21 | |

## Maven desde cero

**Maven** es la herramienta que compila el proyecto, descarga las librerías que necesita, pasa las pruebas y empaqueta el programa en un único `.jar`. Todo lo que hace se describe en el archivo `pom.xml`.

**El Maven Wrapper** (`mvnw`, `mvnw.cmd` y la carpeta `.mvn`) evita tener que instalar Maven: la primera vez que se ejecuta `.\mvnw`, descarga la versión exacta de Maven que dice `.mvn/wrapper/maven-wrapper.properties` (3.9.9) y la guarda en tu carpeta de usuario. Así todo el mundo compila con la misma versión. Por eso están en el proyecto.

Maven trabaja por **fases**, siempre en el mismo orden: `validate` → `compile` (compilar) → `test` (pruebas unitarias) → `package` (crear el `.jar`) → `verify` (pruebas de interfaz e informe de cobertura). Pedir una fase ejecuta también todas las anteriores. `clean` borra la carpeta `target/` antes de empezar.

### Propiedades del `pom.xml`

| Propiedad | Valor | Para qué |
|---|---|---|
| `project.build.sourceEncoding` | UTF-8 | Los archivos del código se leen en UTF-8 (tildes, ñ, «»). |
| `project.build.outputTimestamp` | 2026-01-01T00:00:00Z | Fecha fija dentro del `.jar`: compilar dos veces el mismo código da exactamente el mismo archivo (ver [Decisiones técnicas](#decisiones-técnicas)). |
| `maven.compiler.release` | 21 | Se compila para Java 21. |
| `javafx.version` | 21.0.8 | La versión de JavaFX, compartida por sus dos dependencias. |

Además: `groupId` `com.timpact`, `artifactId` `Timpact`, `version` 1.0.0 (la que enseña la app), `name`, `description`, `inceptionYear` 2026, `licenses` (la del archivo `LICENSE`), `developers` (la autora) y `finalName` `Timpact` (el `.jar` se llama `Timpact.jar`).

### Dependencias

| Dependencia | Versión | Para qué | Cuándo |
|---|---|---|---|
| `org.openjfx:javafx-controls` | 21.0.8 | Ventanas, botones, tablas, gráficos (incluye `javafx-graphics` y `javafx-base`) | Siempre |
| `org.openjfx:javafx-fxml` | 21.0.8 | Leer las vistas `.fxml` | Siempre |
| `org.xerial:sqlite-jdbc` | 3.46.1.2 | El driver JDBC de SQLite, con la base de datos incluida | Siempre |
| `org.junit.jupiter:junit-jupiter` | 5.10.2 | JUnit 5, para escribir y ejecutar las pruebas | Solo pruebas |
| `org.testfx:testfx-core` | 4.0.18 | TestFX: pulsa botones y escribe como una persona en las pruebas de interfaz | Solo pruebas |
| `org.testfx:openjfx-monocle` | 21.0.2 | Monocle: JavaFX sin pantalla, para que las pruebas de interfaz no abran ventanas | Solo pruebas |

Maven descarga las de JavaFX en su versión para Windows (`-win`), porque compila en Windows.

### Plugins

| Plugin | Versión | Qué hace | Fase |
|---|---|---|---|
| `maven-enforcer-plugin` | 3.5.0 | Para la compilación con un mensaje claro si no se usa Java 21 o posterior | `validate` |
| `maven-resources-plugin` | 3.3.1 | Copia los recursos a `target/classes`; en `version.properties` escribe la versión del pom (filtrado), en UTF-8 | `process-resources` (antes de `compile`) |
| `maven-compiler-plugin` | 3.13.0 | Compila el código con `-Xlint:all`, que avisa de todo lo dudoso | `compile` |
| `maven-surefire-plugin` | 3.2.5 | Ejecuta las pruebas unitarias (`*Test`), con una carpeta de datos de pruebas | `test` |
| `maven-failsafe-plugin` | 3.2.5 | Ejecuta las pruebas de interfaz (`*IT`) y falla la compilación si alguna no pasa | `integration-test` y `verify` |
| `jacoco-maven-plugin` | 0.8.12 | Mide qué partes del código recorren las pruebas y genera el informe | `prepare-agent` al empezar; `report` en `verify` |
| `javafx-maven-plugin` | 0.0.8 | Arranca la app desde Maven (`javafx:run`) y genera los iconos (`javafx:run@generar-icono`) | Solo cuando se pide |
| `maven-shade-plugin` | 3.6.0 | Crea un único `Timpact.jar` con la app y todas sus librerías dentro, sin `module-info.class` ni firmas, y escribe el manifiesto (clase de arranque `Launcher`, `Built-By` e `Implementation-Vendor`) | `package` |

## Compilar, probar y generar el ejecutable

### Requisitos para compilar

| Requisito | Cómo comprobarlo |
|---|---|
| **Windows** | Las pruebas de interfaz usan el tema y el registro de Windows: solo funcionan en Windows. |
| **JDK 21** (el kit de desarrollo de Java, no solo Java) | `java -version` debe decir `21` |
| **`JAVA_HOME`** apuntando al JDK 21 (lo usan `mvnw` y `jpackage`) | `echo $env:JAVA_HOME` debe dar la carpeta del JDK, por ejemplo `C:\Program Files\Java\jdk-21` |
| **Internet la primera vez**, para que el wrapper descargue Maven y Maven descargue las librerías | Después ya no hace falta |
| **Memoria libre** para `verify` | Las pruebas de interfaz necesitan bastante. Si `verify` se corta, cierra los programas pesados y vuelve a lanzarlo. |

No hace falta instalar Maven. Todos los comandos se ejecutan en PowerShell, desde la carpeta del proyecto.

### Comandos

Los tiempos se midieron en el equipo de desarrollo, con las librerías ya descargadas; la primera vez tarda más.

| Comando | Qué hace | Tiempo | Resultado |
|---|---|---|---|
| `.\mvnw clean` | Borra `target/` | unos segundos | La carpeta `target/` desaparece |
| `.\mvnw compile` | Copia los recursos y compila el código | unos segundos | `target/classes/` |
| `.\mvnw test` | Compila y pasa las pruebas unitarias | unos 10 s | 338 pruebas, en `target/surefire-reports/` |
| `.\mvnw package -DskipTests` | Compila y crea el `.jar` sin pasar pruebas | unos 10 s | `target/Timpact.jar` |
| `.\mvnw clean verify` | Todo: compila, pasa las pruebas unitarias y de interfaz, crea el `.jar` y el informe de cobertura | unos 6 min y medio | `target/Timpact.jar` e informe en `target/site/jacoco/index.html` |
| `.\mvnw javafx:run` | Arranca la app desde el código | unos segundos | La ventana de Timpact |
| `java -jar target\Timpact.jar` | Arranca la app desde el `.jar` (después de compilar) | unos segundos | La ventana de Timpact |
| `.\mvnw compile javafx:run@generar-icono` | Vuelve a generar `Timpact.ico` y los PNG desde el SVG del logo | unos segundos | `img/Timpact.ico` e `img/icono-*.png` |

Para probar la app sin tocar tus datos, dale otra carpeta:

```powershell
java "-Dtimpact.carpeta=C:\temp\timpact-prueba" -jar target\Timpact.jar
```

Al empaquetar salen avisos de `maven-shade-plugin` como «javafx-base-21.0.8-win.jar, javafx-controls-21.0.8-win.jar… define 1 overlapping resource». Significa que varios jars de JavaFX llevan archivos con el mismo nombre (por ejemplo, `META-INF/MANIFEST.MF` o configuraciones para otros sistemas), y en el `.jar` final solo cabe uno de cada. No afectan: esos archivos no los usa Timpact, y el manifiesto lo escribe el propio plugin. La compilación del código no da avisos con `-Xlint:all`.

Las pruebas de interfaz no necesitan pantalla: usan Monocle (JavaFX sin ventana) y una base de datos en una carpeta temporal. Si quieres verlas en una ventana de verdad, usa `.\mvnw verify "-Dtestfx.headless=false"` y no toques el ratón mientras tanto: las pruebas lo mueven.

### Generar el ejecutable de Windows

1. Compila y copia el `.jar` a una carpeta `dist` vacía:

   ```powershell
   .\mvnw clean verify
   New-Item -ItemType Directory -Force dist
   Copy-Item target\Timpact.jar dist\
   ```

2. Genera la carpeta del ejecutable con `jpackage` (si ya existe `salida\Timpact-1.0.0`, bórrala antes, porque `jpackage` no sobrescribe):

   ```powershell
   jpackage --type app-image --name Timpact --input dist --main-jar Timpact.jar `
     --main-class com.timpact.Launcher --icon src\main\resources\com\timpact\img\Timpact.ico `
     --app-version 1.0.0 --vendor "Irene Guerrero Recio" `
     --description "Timpact: el impacto de tu tiempo" `
     --copyright "© 2026 Irene Guerrero Recio" --dest salida
   Rename-Item salida\Timpact Timpact-1.0.0
   ```

3. Comprímela para compartirla con el `tar` que trae Windows, que guarda las rutas con «/» y el zip se abre bien en cualquier sistema:

   ```powershell
   tar -a -c -f salida\Timpact-1.0.0-windows.zip -C salida Timpact-1.0.0
   ```

Qué significa cada opción de `jpackage`:

| Opción | Qué hace |
|---|---|
| `--type app-image` | Crea una carpeta lista para usar (no un instalador) |
| `--name Timpact` | Nombre del ejecutable y de la carpeta: `Timpact.exe` |
| `--input dist` | Carpeta con los archivos de la app (el `.jar`) |
| `--main-jar Timpact.jar` | El `.jar` que se ejecuta |
| `--main-class com.timpact.Launcher` | La clase por la que arranca |
| `--icon …\Timpact.ico` | El icono del `.exe` |
| `--app-version 1.0.0` | Versión que sale en las propiedades del `.exe` |
| `--vendor "Irene Guerrero Recio"` | Empresa o autora, en las propiedades del `.exe` |
| `--description "…"` | Descripción del `.exe` |
| `--copyright "© 2026 Irene Guerrero Recio"` | Copyright del `.exe` |
| `--dest salida` | Dónde se crea la carpeta |

El resultado es `salida\Timpact-1.0.0`: `Timpact.exe` junto a `app\` (el `.jar` y `Timpact.cfg`) y `runtime\` (un Java propio, el del JDK con el que se genera, con sus licencias en `runtime\legal\`). Hay que copiar la carpeta entera: el `.exe` solo no funciona. `dist\` se puede borrar después.

## Decisiones técnicas

Lo menos habitual del código, en dos líneas cada cosa:

| Qué | Por qué |
|---|---|
| **`Launcher`** | El `.jar` arranca por una clase que no hereda de `Application` y llama a `App.main`. Si el `.jar` arrancara directamente por `App`, Java buscaría JavaFX como módulo y daría el error «JavaFX runtime components are missing». |
| **`maven-shade-plugin`** | Mete la app y todas sus librerías en un único `Timpact.jar`, así basta un archivo para ejecutarla con `java -jar` y para `jpackage`. |
| **`project.build.outputTimestamp`** | Fija la fecha de los archivos dentro del `.jar`. Sin ella, cada compilación guarda la hora actual y el `.jar` cambia aunque el código sea el mismo; con ella, dos compilaciones dan el mismo SHA-256. |
| **Filtrado de `version.properties`** | Maven escribe la versión del pom en ese archivo al compilar y `util.Version` la lee: la versión se cambia en un solo sitio. Solo se filtra ese archivo, para no tocar CSS ni FXML. |
| **`PRAGMA user_version`** | SQLite guarda en la propia base el número de su esquema. Al arrancar, `InicializadorBD` lo compara con el actual y, si es menor, hace una copia del archivo y actualiza la base en una transacción. |
| **`VACUUM INTO`** | Escribe una copia coherente de la base aunque la app la tenga abierta. Lo usan la copia de seguridad y la copia antes de actualizar el esquema. |
| **`Preferences`** | La API de Java para guardar ajustes pequeños; en Windows, en el registro del usuario. Guarda el tema, la ventana y lo ya enseñado, que no son datos de las compras. |
| **`Timeline`** | Un reloj de JavaFX que se ejecuta en el hilo de la interfaz. Cada minuto actualiza la cuenta atrás de los deseos y el tema automático, y se para solo al cambiar de pantalla. |
| **`ResourceBundle` y «bolsa»** | Las frases están en `messages.properties`. `Repertorio` las baraja y no repite ninguna hasta haberlas dicho todas. |
| **`TrayIcon`** | El icono en la bandeja de Windows que permite mostrar notificaciones nativas desde Java. Se quita al cerrar la app. |
| **Monocle** | Una versión de JavaFX que dibuja en memoria: las pruebas de interfaz se ejecutan sin abrir ventanas. |
| **`maven-enforcer-plugin`** | Con otro JDK, Maven fallaría más tarde con errores difíciles de entender; así para al principio y dice qué falta. |

## Decisiones de producto

Por qué Timpact funciona como funciona.

### Producto

| Decisión | Por qué | Alternativa descartada |
|---|---|---|
| La cifra grande es siempre el tiempo de trabajo («X h Y min»); los euros van en segundo plano y la equivalencia en días, debajo y en gris. | Las horas son la unidad que todo el mundo siente: sabes lo que es una tarde de trabajo. «≈ 1,3 días» se entiende peor y redondea. | Los euros primero; el tiempo en la unidad «más impactante». |
| Junto a las horas, una equivalencia cotidiana del mismo rango de tiempo («3 tardes libres…»), elegida al azar. Siempre tiempo libre. | Comparar con tiempo libre conecta con lo que se pierde, y que varíe evita que se vuelva ruido. | Comparar con otros productos («son 3 cafés»), que vuelve al dinero; una sola equivalencia fija. |
| La equivalencia va en la unidad de su tamaño: «menos de 1 hora», horas, días, semanas, meses (la semana × 4,33) o años. Nunca «≈ 0». | Se entiende a la primera. Una prueba recorre la regla minuto a minuto con tres perfiles. | «≈ 0,1 días»; esconder la equivalencia con tiempos pequeños. |
| Un deseo tiene 72 horas de pausa (`DeseosService.HORAS_PAUSA`). Se puede decidir antes: la app pregunta, pero deja. | Un bloqueo convierte la app en un obstáculo. 72 horas bastan para que pase el impulso sin olvidar el deseo; la prueba de usabilidad lo confirmó frente a 48. | Bloquear la compra hasta el final de la pausa; pausas configurables; 48 horas. |
| Al comprar un deseo antes de tiempo, «Esperar» es el botón por defecto (Intro, Esc y la X); «Comprarlo ya» va con borde y solo con el ratón o Espacio. | Es la única pregunta con una opción irreversible y otra que no cuesta nada: un despiste debe llevar a la que no cuesta nada. | Dos botones iguales; bloquear la compra. |
| Solo «Descartar» suma horas recuperadas; «Eliminar» borra sin sumar (RN-08). | Eliminar sirve para corregir errores; si sumara, las horas recuperadas dejarían de ser fiables. | Un único botón; que eliminar sumara. |
| El botón dice lo que se gana: «Descartar · +10 h 23 min», y el aviso lo traduce en algo concreto. | No pierdes el producto, recuperas tiempo, y lo ves justo al decidir. | Un «Descartar» neutro; una felicitación genérica. |
| Sin puntos, rachas ni medallas. Los hitos (primera jornada, semana y mes recuperados) son una frase que sale una vez. | Las rachas generan culpa al romperse; el objetivo es decidir con calma, no ganar. | Rachas, niveles o una mascota. |
| Todo se guarda en SQLite en el equipo, sin cuentas ni conexión. | Si la app pide el sueldo, tiene que poder decir con honestidad que no sale del equipo. | Una cuenta en la nube con sincronización. |
| Los motivos son opcionales y propios: se pueden desmarcar, no se guardan al descartar y se gestionan con el mismo diálogo que las categorías. Cinco de partida y 10 como mucho. | Un nombre único permite agrupar en Estadísticas; con 10 como mucho, las píldoras caben en una o dos líneas. | Motivo obligatorio; texto libre; sin límite. |
| Toda compra tiene categoría (en la base, `NOT NULL` y `ON DELETE RESTRICT`). «Otros» es una categoría normal, la última en las listas. Se gestionan desde el propio formulario y, al borrar una con compras, eliges a cuál pasan, en una transacción. | Un dato obligatorio se trata igual en todas partes, y a qué categoría van esas compras lo sabe la persona. Gestionarlas donde se usan evita ir a otra pantalla. | Permitir compras sin categoría; borrar las compras con su categoría; un «Otros» imborrable; una pantalla aparte de categorías. |
| Precios de 0,01 € a 100.000.000 € (`Validador.PRECIO_MAXIMO`); desde 10.000 € la Calculadora añade «Es una compra grande: tómate tu tiempo para decidir.», sin bloquear. | Una compra grande es justo cuando más ayuda verla en horas, y un límite finito protege de un cero de más. | Sin límite; 1.000.000 € (corto para una casa). |
| «¿Volverías a comprar…?» en Compras, con la compra sin valorar más antigua de entre 7 y 30 días; «Ahora no» la aparta hasta el día siguiente. | A los 7 días ya se ha usado y el entusiasmo ha bajado; después de 30 ya no se recuerda bien. | Preguntar al comprar; preguntar por todas a la vez. |
| Desde 3 compras sin valorar, Compras enseña un aviso con «Valorar ahora»; «Ahora no» lo aparta 7 días. «Sin valorar» cuenta igual en Compras y en Estadísticas. | Si dos pantallas dan dos números para lo mismo, la persona deja de fiarse. | Contar también las compras de ayer; dos cuentas distintas. |
| La copia de seguridad usa `VACUUM INTO`; borrar todo pide dos pasos y escribir BORRAR, y deja el tema y la ventana como estaban. | Es la acción más destructiva: dos pasos y una palabra hacen muy difícil borrarlo sin querer. | Copiar el archivo a mano (podría copiarse a medias); un solo «¿Seguro?». |
| No hay «Deshacer»: lo irreversible pide confirmación (RN-09) y lo demás se corrige editando. | Un «Deshacer» de verdad obliga a aplazar cada cambio, y un botón que desaparece en segundos no se usa con calma ni con teclado. | «Deshacer» durante unos segundos en el aviso. |
| Los deseos ya notificados se guardan por base de datos; al abrir la app, los listos salen en una sola notificación, y con la app abierta, uno por deseo. | El aviso tiene que llegar aunque la app estuviera cerrada, pero una sola vez. | Una notificación por deseo al abrir; guardarlo en la base de datos. |
| La notificación usa el nombre del programa: con el `.exe`, «Timpact». | Lo que usa la persona es el ejecutable, y ahí el nombre ya es el correcto. | Una librería nativa de notificaciones. |
| «Acerca de Timpact» es una tarjeta al final de Perfil, con la versión que sale del `pom.xml`. | Perfil ya es la pantalla de «tus cosas», y la versión en un solo sitio dice siempre lo mismo en el pom, el `.jar`, el `.exe` y la pantalla. | Una ventana aparte; la versión escrita a mano. |

### Estadísticas

| Decisión | Por qué | Alternativa descartada |
|---|---|---|
| La métrica principal es el porcentaje de deseos descartados sobre las decisiones (compras y descartes), desde 3 decisiones y arriba del todo. | El objetivo es decidir mejor, no dejar de comprar. Un porcentaje no depende del sueldo, y con menos de 3 decisiones un 100 % engañaría. | Euros ahorrados; horas recuperadas totales. |
| El balance se cuenta en positivo: «Has recuperado el 40 % de lo que has gastado». | Un número negativo que casi nunca mejora desanima; un porcentaje que sube con cada descarte enseña el progreso. | La diferencia con signo («− 65 h»). |
| La tendencia del mes se compara con los mismos días del mes anterior. | Comparar medio mes con un mes entero engaña; los mismos días, no. | Comparar con el mes anterior completo. |
| «Lo que destaca» es una sola frase con prioridad fija: la categoría con más horas, si no el motivo, si no lo recuperado frente a lo gastado. | Una frase se lee; tres compiten. La categoría responde a la primera pregunta: en qué se van mis horas. | Rotar varias conclusiones. |
| Secciones separadas por una línea fina, y todas las tarjetas en el mismo orden: título → frase gris → dato → línea gris → separador → conclusión. | Si todas siguen el mismo orden, se leen igual sin pensar. | Una caja por sección (cajas dentro de cajas). |
| «Por qué compras» enseña como mucho 5 motivos; «¿Valió la pena?» tiene dos columnas cuyos porcentajes suman exactamente 100 (método del mayor resto). | Dos columnas que suman 100 se entienden de un vistazo. | Redondear cada porcentaje por separado (1 de 3 sumaba 99 %). |
| Las cifras grandes van en «X h Y min» y, desde una jornada, con la equivalencia debajo; en filas, «≈ 2,1 días · 42 %» con la cifra exacta en la ayuda. | «≈ 2,1 días» se imagina mejor que «16 h 35 min». | Quitar las horas exactas. |
| El gráfico por mes parte de cero, con 3 meses, cuatro filas fijas debajo (mes, equivalencia, «Top», diferencia) y el mes en curso sin comparar. | Un eje desde cero enseña la diferencia real, y comparar medio mes con uno entero engaña. | Un eje que no empiece en cero; un gráfico de líneas. |
| La variación va en verde si es favorable y en naranja si no, flecha incluida; igual o sin datos, en gris. | El color dice si el cambio es bueno para la persona, sin regañar. | Rojo para el gasto que sube (el rojo es borrar y errores). |
| El gráfico de categorías tiene como mucho 6 sectores (el resto, en «Otras»), con una paleta neutra que alterna tonos oscuros y claros, y dice qué incluye. | Una categoría en verde parecería «tiempo recuperado». | Un color fijo por categoría. |
| Sin datos suficientes, la tarjeta se apaga y dice cuánto falta («Te faltan 2 compras con motivo para ver esto.»). La nota de las 72 horas sale entera la primera vez y después queda en un (i). | Un estado vacío tiene que decir qué falta y estar donde saldrá el dato. | Ocultar del todo las tarjetas vacías. |

### Aspecto visual

| Decisión | Por qué | Alternativa descartada |
|---|---|---|
| Un color, un significado: azul para la marca y el cálculo, naranja para el gasto, violeta para el deseo, verde para lo recuperado y rojo para eliminar y errores. El color va en el dato, no en el título. | Así el color se aprende, y siempre hay texto que dice lo mismo. | Colores decorativos; títulos en color. |
| Un único naranja para el gasto (`#B85000` en claro, `#F0A05A` en oscuro). | Gastar no es un error: el naranja informa sin regañar y llega a 4,5:1. | Rojo para el gasto, como un banco. |
| El deseo es violeta (botón, distintivo, barra de la pausa). | El naranja ya es el gasto, y los dos salen juntos. | El deseo en otro naranja. |
| Solo dos radios (4 px en lo que se pulsa, 6 px en lo que contiene), sin sombras ni degradados. | Con dos radios, la forma también dice qué es cada cosa. | Píldoras redondas. |
| Las franjas de equivalencia llevan el tinte de su dato; todas las cajas de explicación, el azul suave de la marca. | El fondo cuenta de qué va cada caja antes de leerla. | Un color propio para los avisos. |
| Escala tipográfica de ocho tamaños sobre una letra base de 14 px que crece con la ventana. | Con pocos niveles bien separados, la jerarquía se ve sin pensar. | El resultado de la Calculadora a 34 px como el resto. |
| La cursiva solo marca datos provisionales («en curso»). | Si la cursiva significa una sola cosa, se aprende. | Otro color para el mes en curso. |
| El contenido mide como mucho 1200 px y se centra. | Las líneas muy largas cuestan de leer. | Alinear a la izquierda. |
| En una decisión, todas las opciones pesan lo mismo (relleno sólido de su tono). | La decisión es de la persona: la persuasión va en la información, no en el diseño. | Rellenar solo «Lo compro» o solo «Descartar». |
| Las frases que varían salen de un repertorio (al menos 50 por sección; en «Deseos que descartas», al menos 10 por tramo y 50 entre los cuatro), en «bolsa», cálidas y sin invitar a comprar. | Una frase repetida deja de verse, y el tono tiene que estar de tu parte. | Frases fijas en el código. |
| Todos los diálogos se preparan en un único método (`Alertas.aplicarEstilo`). | Ningún diálogo nuevo se queda con el aspecto por defecto de JavaFX. | Botones a mano en cada diálogo. |
| Todos los avisos van en una bandeja debajo del título de cada pantalla, y no se cierran solos. | Un único sitio se aprende enseguida, no tapa nada y da tiempo a leer. | Avisos en una esquina; cerrarlos solos. |
| El logo es un anillo de progreso con una T: tres cuartos en azul y el cuarto de las 12 a las 3 en naranja. Sale de un único SVG. | Dos formas y dos colores se reconocen en cualquier tamaño, y del SVG salen todos los iconos. | Un logo con degradado. |
| El botón «Deseos» lleva la ayuda «3 deseos listos para decidir» mientras haya alguno. | El distintivo se entiende sin saber qué es la pausa. | Otro contador en otro sitio. |

### Interacción

| Decisión | Por qué | Alternativa descartada |
|---|---|---|
| Uso de escritorio: los botones de Deseos dicen sobre qué actúan («Lo compré: Teclado mecánico»), hay atajos (Ctrl+N, Ctrl+F, Supr, Intro, Esc), las tablas se ordenan por cabecera y no hay menú contextual. | Una acción, un sitio: lo que se ve es lo que se puede hacer. | Un menú de clic derecho. |
| La ventana abre al 80 % de la pantalla (mínimo 1100 × 700, nunca más que la pantalla), recuerda su tamaño al cerrar, y la barra lateral tiene un ancho fijo de 210 px. | Cada fotograma hace el menor trabajo posible al redimensionar. | Guardar el tamaño mientras se arrastra. |

## Sistema visual

Los colores están en `tema-claro.css` y `tema-oscuro.css`, como variables; las reglas, en `base.css`. `ContrasteTemaTest` comprueba en los dos temas que cada texto llega a 4,5:1 sobre su fondo y que barras y bordes llegan a 3:1.

### Colores y significado

| Variable | Significado | Claro | Oscuro |
|---|---|---|---|
| `-c-fondo` | Fondo de la ventana | `#F4F5F7` | `#121416` |
| `-c-superficie` | Tarjetas | `#FFFFFF` | `#1B1E22` |
| `-c-linea` | Bordes y líneas | `#E2E5EA` | `#353B42` |
| `-c-texto` | Texto y cifras neutras | `#1D2430` | `#E9ECEF` |
| `-c-texto-secundario` | Texto de apoyo (gris) | `#3E4855` | `#CBD2DA` |
| `-c-texto-suave` | Iconos y flechas | `#4A5462` | `#B4BCC5` |
| `-c-principal` | Marca, cálculo y reflexión (azul) | `#2F5F8A` | `#7FB0D3` |
| `-c-acento-texto` | Texto y cifras de gasto (naranja) | `#B85000` | `#F0A05A` |
| `-c-acento` | Barras de gasto | `#D97D2E` | `#D9955A` |
| `-c-exito` | Lo recuperado (verde) | `#1F6B45` | `#6FCB9C` |
| `-c-peligro` | Eliminar y errores (rojo) | `#A2362F` | `#EE8F94` |
| `-c-relleno-desear` | Botón «Añadir a la lista de deseos» (violeta) | `#6E4FA3` | `#7B5CB3` |
| `-c-relleno-descartar` | Botón «Descartar» (verde) | `#2E7D57` | `#2F7D58` |
| `-c-relleno-comprar` | Botones de comprar y acción principal (azul) | `#2F5F8A` | `#3A6E9C` |
| `-c-pausa-relleno` | Barra de la pausa | `#7A5BB5` | `#B9A3E3` |
| `-c-deseo-fondo` / `-c-deseo-texto` | «Listo para decidir» y el distintivo del menú | `#E9E1F5` / `#4B2E83` | `#3B2D57` / `#D8CCF2` |
| `-c-franja-marca` | Franja de la Calculadora y cajas de explicación | `#E4EDF6` | `#1C2A38` |
| `-c-franja-exito` | Franja de Deseos | `#E5F2EA` | `#1B2E24` |
| `-c-aviso-exito-fondo` / `-c-aviso-error-fondo` | Avisos de la bandeja | `#E6EEF6` / `#F8E8E9` | `#1A2733` / `#331D20` |
| `-c-serie-1` … `-c-serie-6` | Sectores del gráfico de categorías (solo distinguen) | azules, azul petróleo y grises | azules claros y grises |
| `-c-logo-azul` / `-c-logo-naranja` | Logo (iguales en los dos temas) | `#3A74A8` / `#D9822B` | `#3A74A8` / `#D9822B` |

### Escala tipográfica

Todo va en `em` sobre una letra base de 14 px, que crece con la ventana (14, 15, 16 o 17 px). Son ocho tamaños, los mismos que lista la cabecera de `base.css`, y `EscalaTipograficaTest` falla si aparece otro o algo por debajo de 13 px. Los píxeles son los de la letra base de 14 px.

| Nivel | Tamaño | Dónde |
|---|---|---|
| Cifra grande de la Calculadora | 56 px (4 em) | El resultado de la Calculadora, el único a este tamaño |
| Cifra grande | 34 px (2,43 em) | `.dato` |
| Título de página | 28 px (2 em) | `.titulo-pagina` |
| Título de sección | 20 px (1,43 em), seminegrita | `.titulo-bloque`, `.frase-destacada`, diálogos, nombre de la app |
| Título de tarjeta | 16 px (1,14 em), seminegrita | `.nombre-dato`, `.titulo-seccion`, `.frase-intencion` |
| Etiqueta principal y conclusión de tarjeta | 15 px (1,07 em) | `.etiqueta-principal`, `.conclusion-tarjeta` |
| Texto | 14 px (1 em) | Texto normal y tablas |
| Apoyo | 13 px (0,93 em), el mínimo | `.explicacion`, `.ayuda`, `.linea-datos` |

La fuente es Segoe UI y su seminegrita real, Segoe UI Semibold.

### Espaciados y radios

| Qué | Valores |
|---|---|
| Espaciados | 4, 8, 12, 16, 24 y 32 px (`EscalaTipograficaTest` los comprueba en el CSS y los FXML) |
| Radio de lo que se pulsa o se rellena (botones, campos, filtros, tablas, chips, insignias) | 4 px |
| Radio de lo que contiene (tarjetas, paneles, franjas, cajas de explicación, avisos) | 6 px |
| Ancho máximo del contenido | 1200 px, centrado |

Nada es totalmente redondo, y no hay sombras, degradados ni brillos.

### Componentes

| Componente | Aspecto | Clase |
|---|---|---|
| Tarjeta | Fondo de superficie, borde de 1 px, radio 6 | `.tarjeta` |
| Acción principal (Calcular, «+ Añadir compra», Guardar) | Relleno azul, texto blanco en seminegrita, 32 px de alto | `.boton-primario` |
| Opciones de una decisión (Lo compro / Añadir a la lista de deseos / Descartar; Lo compré / Descartar) | Relleno sólido de su tono, todas con el mismo peso | `.boton-comprar`, `.boton-desear`, `.boton-descartar` |
| Acción secundaria (Limpiar filtros, Exportar CSV, Ir a…) | Superficie con borde gris | `.boton` |
| Eliminar | Borde y texto rojos | `.boton-peligro` |
| Foco | Borde de 2 px del color del texto con una línea blanca por dentro | — |
| Aviso | En la bandeja de cada pantalla, azul suave con su icono (errores, en rojo) y una «×» para cerrarlo | `.bandeja-avisos`, `.aviso-exito`, `.aviso-error` |
| Tarjeta de Estadísticas | Título → frase gris (13 px, con punto) → dato con barra → línea gris de datos (13 px, sin punto) → separador de 1 px → conclusión (15 px, seminegrita) | `.nombre-dato`, `.subtitulo-tarjeta`, `.linea-datos`, `.separador-frase`, `.conclusion-tarjeta` |
| «Acerca de Timpact» | Título, el logo a 32 px, cuatro líneas de 14 px, separador y una línea gris con la carpeta de los datos | `.acerca-de-fila`, `.acerca-de-logo`, `.acerca-de-lineas` |

### Reglas de puntuación y de lenguaje

| Regla | Ejemplo |
|---|---|
| Llevan punto final las frases, avisos, descripciones, explicaciones y conclusiones. | «Perfil guardado.» |
| No llevan punto los títulos, las etiquetas ni los datos sueltos. | «≈ 2,1 semanas de trabajo», «Top: Ropa · 45 %» |
| En los datos sueltos con dos cuentas se usa «y», no «·». | «5 compras valoradas y 3 sin valorar» |
| Las comillas son siempre «». | «Lo compro» |
| Entre un número y su unidad va un espacio que no parte la línea. | «10 h 23 min», «89,99 €» |
| Formato de España: coma decimal, punto de miles y fechas dd/MM/aaaa. | «1.234,56 €», «03/09/2026» |
| Se habla de tú, en un tono cálido, sin culpa ni sermones y sin invitar a comprar. | «Cada deseo que descartes sumará horas recuperadas.» |
| Los mismos nombres para lo mismo: deseo, compra, descartar, horas recuperadas, pausa, categoría, motivo, valorar. | — |

`PuntoFinalTest` comprueba la puntuación de todas las frases que varían y de los avisos, y `RepertorioTest`, que las frases no se repiten ni invitan a comprar.

## Calidad y pruebas

`.\mvnw clean verify` pasa **338 pruebas unitarias y 124 de interfaz**, sin fallos, y no da avisos del compilador con `-Xlint:all`. Las pruebas recorren el 89,9 % de las líneas, el 79,9 % de las ramas y el 94,4 % de los métodos (JaCoCo); lo que queda fuera es sobre todo el arranque (`App`, `Launcher`), el generador de iconos y algunas ramas de error. El informe queda en `target/site/jacoco/index.html`.

- **Pruebas unitarias** (JUnit 5, clases `*Test`): cálculos, reglas de los servicios, frases, formato, validación, contraste de colores de los dos temas y la base de datos.
- **Pruebas de interfaz** (TestFX, clases `*IT`): abren la aplicación sin ventana (Monocle) y la usan como lo haría una persona, en cada pantalla y en tamaños de ventana de 911 × 485 (un portátil de 1366 × 768 al 150 %) a 2560 × 1440. Solo funcionan en Windows.
- **Seguridad de los datos:** todas las pruebas usan una base de datos en una carpeta temporal y su propio nodo de preferencias; nunca tocan los datos reales. Además, el `pom.xml` les da una carpeta de datos propia dentro de `target/` por si alguna no la pusiera.
- **Copia limpia:** el proyecto se compila y pasa todas las pruebas desde una carpeta con solo los archivos del repositorio.
- **Compilación reproducible:** dos compilaciones seguidas del mismo código dan el mismo `Timpact.jar` (mismo SHA-256).

Para pasar solo una prueba: `.\mvnw test "-Dtest=CalculadoraServiceTest"` (unitaria) o `.\mvnw verify "-Dit.test=PerfilIT" "-Dtest=NoHay" "-Dsurefire.failIfNoSpecifiedTests=false"` (de interfaz).

## Componentes de terceros

Timpact lleva dentro JavaFX 21.0.8 (GPLv2 con la Classpath Exception), SQLite JDBC 3.46.1.2 (Apache 2.0) con SQLite, y, en el ejecutable, el runtime de Java del JDK con el que se genera (Oracle No-Fee Terms and Conditions). Para compilar y probar usa JUnit, TestFX, Monocle, JaCoCo y plugins de Maven, y el Maven Wrapper (Apache 2.0). La lista completa, con versiones, licencias y enlaces, está en [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

## Deuda técnica conocida

| Qué | Por qué está así |
|---|---|
| **Estado estático compartido:** `MainController.instancia`, `EstadoCalculadora.ACTUAL`, `Aviso.bandeja` y `Tema.oscuroAplicado`. | Hay una sola ventana y una sola sesión, así que funciona, pero acopla las clases y obliga a las pruebas a restaurar ese estado. Cambiarlo ahora tiene más riesgo que beneficio. |
| **`util` y `services` se usan mutuamente** a través de cuatro piezas de interfaz (`EscalaTexto`, `EstadoVentana`, `Hitos`, `Tema`). | Esas piezas aplican a JavaFX una regla de un servicio. Lo limpio sería un paquete propio para ellas; ver [Arquitectura](#arquitectura). |
| **Textos repartidos:** las frases que varían están en `messages.properties`, pero los textos fijos de cada pantalla están en los servicios y los controladores. | La carpeta `i18n` es un repertorio de frases, no una traducción: la app solo está en español. Traducirla obligaría a sacar antes todos los textos fijos. |
| **`GeneradorIcono` va en el código de la app** (`util`). | Es una herramienta de desarrollo, pero `javafx:run@generar-icono` solo ve las clases de `src/main`. Sacarla exigiría otra carpeta de código y otro plugin; se queda así y no se usa al ejecutar la app. |

## Limitaciones conocidas

- **Solo Windows.** El `.jar` incluye las librerías de JavaFX para Windows, y el tema automático y las notificaciones usan Windows.
- **Un único perfil laboral.** Timpact calcula con un solo ingreso y una sola jornada; no hay varios perfiles ni varias personas.
- **Sin sincronización.** Los datos viven en un archivo local, a propósito. La copia de seguridad se recupera copiando el archivo a mano.
- **Ejecutable sin firma digital.** Por eso Windows SmartScreen avisa la primera vez.
- **Notificaciones solo con la app abierta o minimizada.** Con `java -jar`, salen con el nombre de `java.exe`.
- **Solo en español.**
- **No probada con lector de pantalla** (ver [Accesibilidad](#accesibilidad)).
- Un deseo descartado no se puede editar ni deshacer.
- La búsqueda de Compras distingue los acentos: «lampara» no encuentra «Lámpara».
- Mientras se arrastra el borde de la ventana, Windows puede enseñar un instante un fotograma sin actualizar (o negro en la parte nueva), sobre todo con el escalado al 150 %; no depende de Timpact.

## Preguntas frecuentes

**Windows no me deja abrir Timpact («Windows protegió su PC»).**
Es SmartScreen: avisa porque el ejecutable no está firmado digitalmente. Pulsa **Más información** → **Ejecutar de todas formas**.

**¿Dónde están mis datos?**
En `%USERPROFILE%\.timpact\timpact.db`. La ruta exacta sale en Perfil → **Acerca de Timpact**. Las preferencias están en el registro (ver [Privacidad, comprobada](#privacidad-comprobada)).

**¿Cómo empiezo de cero?**
Perfil → **Borrar todos mis datos…** y escribe BORRAR para confirmarlo. No se puede deshacer, así que antes puedes hacer una copia.

**¿Cómo hago una copia de seguridad? ¿Y cómo la recupero?**
Perfil → **Exportar copia de seguridad…** guarda un archivo `.db`. Para recuperarla, cierra Timpact y copia ese archivo a `%USERPROFILE%\.timpact` con el nombre `timpact.db`.

**No me sale la notificación cuando un deseo termina su pausa.**
La notificación solo sale con Timpact abierta o minimizada. Si tienes activado «No molestar» en Windows, Windows decide si la enseña. Aunque no salga, el deseo aparece como «Listo para decidir» en Deseos y en el menú lateral.

**Con `java -jar` la notificación dice «Java(TM) Platform SE binary» y no «Timpact».**
Windows pone en la notificación el nombre del programa que la lanza. Con el `.exe`, el programa es `Timpact.exe` y sale «Timpact» con su icono. Con `java -jar` o `mvnw javafx:run` el programa es `java.exe`: con el JDK de Oracle se llama «Java(TM) Platform SE binary» (con otro JDK, el nombre de su `java.exe`).

**Al ejecutar el `.jar` sale «WARNING: Unsupported JavaFX configuration…».**
Sale en la consola con `java -jar target\Timpact.jar`. JavaFX prefiere cargarse como módulo, y dentro del `.jar` va como una librería más; avisa, pero funciona con normalidad. Con `Timpact.exe` no se ve, porque el `.exe` no abre consola.

**¿Funciona en macOS o Linux?**
No. Ver [Limitaciones conocidas](#limitaciones-conocidas).

## Glosario

| Término | Qué es |
|---|---|
| CSS de JavaFX | Hojas de estilo como las de la web, con propiedades propias que empiezan por `-fx-`. |
| CSV | Archivo de texto con una fila por registro y columnas separadas (aquí, por «;»), que abre Excel. |
| DAO | *Data Access Object*: la clase que lee y escribe una tabla de la base de datos. |
| FXML | Archivo XML que describe una pantalla de JavaFX: qué controles tiene y cómo se colocan. |
| JaCoCo | Herramienta que mide qué partes del código recorren las pruebas (cobertura). |
| jar | Archivo comprimido con un programa Java y lo que necesita; se ejecuta con `java -jar`. |
| JavaFX | La librería de Java para hacer interfaces de escritorio (ventanas, botones, tablas, gráficos). |
| JDK | *Java Development Kit*: Java con las herramientas para compilar (`javac`) y empaquetar (`jpackage`). |
| jpackage | Herramienta del JDK que convierte un `.jar` en un `.exe` con su propio Java. |
| JUnit | La librería de pruebas unitarias de Java. |
| Launcher | La clase por la que arranca el `.jar`; existe para que JavaFX funcione dentro de un único `.jar`. |
| Maven | Herramienta que compila, descarga las librerías, pasa las pruebas y empaqueta el proyecto. |
| Monocle | Una versión de JavaFX que dibuja en memoria, para pasar pruebas de interfaz sin ventana. |
| MVC | Modelo-Vista-Controlador: separar los datos, cómo se ven y quién los conecta. |
| pom | `pom.xml`, el archivo que describe un proyecto de Maven. |
| Preferences | La API de Java para guardar ajustes pequeños; en Windows, en el registro. |
| Registro de Windows | La base de datos de configuración de Windows; cada usuario tiene la suya (`HKEY_CURRENT_USER`). |
| SHA-256 | Una «huella» de un archivo: si dos archivos tienen la misma, son idénticos. |
| shade | `maven-shade-plugin`: mete la app y todas sus librerías en un único `.jar`. |
| SmartScreen | El filtro de Windows que avisa antes de abrir programas sin firma digital o poco conocidos. |
| SQLite | Una base de datos que vive en un único archivo, sin servidor. |
| TestFX | Librería para probar interfaces de JavaFX pulsando botones y escribiendo como una persona. |
| `user_version` | Un número que SQLite guarda dentro de la base; Timpact lo usa como número de su esquema. |
| WCAG | Las pautas de accesibilidad para contenido web del W3C; Timpact usa sus mínimos de contraste (nivel AA). |
| wrapper | El Maven Wrapper (`mvnw`): descarga y usa la versión correcta de Maven sin instalarla. |

## Licencia y autoría

Creado por Irene Guerrero Recio, 2026. Proyecto Final del Ciclo Superior de Formación Profesional de Desarrollo de Aplicaciones Multiplataforma (DAM).

Todos los derechos reservados © 2026 Irene Guerrero Recio. Puedes usar Timpact libremente; para reutilizar o redistribuir el código, ponte en contacto con la autora. El texto completo está en [LICENSE](LICENSE).

Contacto: [www.linkedin.com/in/ireneguerr](https://www.linkedin.com/in/ireneguerr)
