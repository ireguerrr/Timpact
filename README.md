# Timpact

**El impacto de tu tiempo**

Timpact es una aplicación de escritorio para Windows que traduce el precio de lo que quieres comprar a las horas y minutos de trabajo que te cuesta pagarlo. Con esa cifra delante decides con calma: lo compras, lo dejas 72 horas en tu lista de deseos o lo descartas y recuperas ese tiempo. Funciona sin cuentas y sin conexión, y tus datos no salen de tu equipo.

Versión 1.0.0 · Creada por Irene Guerrero Recio · [Descargar la última versión]

[English version](README.en.md) of this document.

(https://github.com/ireguerrr/Timpact/releases/latest)

Contacto: [LinkedIn](https://www.linkedin.com/in/ireneguerr)

---

## Contenido

1. [Qué es y qué problema resuelve](#qué-es-y-qué-problema-resuelve)
2. [Descarga e instalación](#descarga-e-instalación)
3. [Qué hace](#qué-hace)
4. [Cómo se diseñó](#cómo-se-diseñó)
5. [Pruebas y mejoras](#pruebas-y-mejoras)
6. [Cómo funciona el cálculo](#cómo-funciona-el-cálculo)
7. [Decisiones](#decisiones)
8. [Privacidad](#privacidad)
9. [Calidad y accesibilidad](#calidad-y-accesibilidad)
10. [Tecnologías y compilación](#tecnologías-y-compilación)
11. [Limitaciones](#limitaciones)
12. [Licencia](#licencia)

La arquitectura, Maven, la generación del ejecutable, el sistema visual y todas las decisiones con su alternativa descartada están en la **[documentación técnica](Documentacion_tecnica.md)**.

---

## Qué es y qué problema resuelve

Un precio en euros se compara con otros precios, no con tu vida: 90 € «parecen poco» o «parecen mucho» según el día. Pagar con tarjeta lo aleja todavía más, porque no se ve salir nada. Timpact lo pasa a la unidad que todo el mundo siente, las horas de trabajo: con tu sueldo neto y tu jornada calcula cuánto vale una hora tuya y, con ella, cuánto trabajo te cuesta cada cosa.

No te prohíbe nada ni te regaña: te ayuda a pararte a pensar. Si algo no está claro, lo dejas 72 horas en la lista de deseos; si lo descartas, esas horas se suman a tu tiempo recuperado. Es para cualquier persona que cobre un sueldo y quiera gastar con más calma, sin hojas de cálculo.

## Descarga e instalación

**Requisitos:** Windows 10 u 11 de 64 bits. No hace falta instalar Java: Timpact lleva el suyo.

En [Releases](https://github.com/ireguerrr/Timpact/releases/latest) hay dos zips:

| Zip | Para quién | Qué lleva |
|---|---|---|
| `Timpact-1.0.0-windows.zip` | Para usar la app | La carpeta `Timpact-1.0.0` con `Timpact.exe`, `app\` (el programa) y `runtime\` (el Java que usa la app). |
| `Timpact-1.0.0-codigo.zip` | Para leer o compilar el código | El proyecto completo, igual que este repositorio. |

Para usarla:

1. Descarga `Timpact-1.0.0-windows.zip`.
2. Descomprímelo donde quieras, por ejemplo en `Documentos`. Se crea la carpeta `Timpact-1.0.0`.
3. Abre `Timpact.exe`, dentro de esa carpeta. No lo saques de ella: necesita las carpetas `app` y `runtime` que tiene al lado.

**Si Windows muestra «Windows protegió su PC» (SmartScreen):** pulsa **Más información** y después **Ejecutar de todas formas**. Sale porque el ejecutable no está firmado digitalmente.

**Para desinstalar:** borra la carpeta `Timpact-1.0.0`. Para borrar también tus datos y tus preferencias, mira [Privacidad](#privacidad).

### Primeros pasos

1. **Crea tu perfil.** La primera vez, Timpact abre Perfil: escribe tu ingreso mensual neto y tus horas de trabajo y pulsa **Guardar perfil**. Verás cuánto vale tu hora.
2. **Calcula.** En la Calculadora, escribe qué quieres comprar y su precio, y pulsa **Calcular**.
3. **Decide.** **Lo compro** lo guarda en Compras; **Añadir a la lista de deseos** lo deja 72 horas en Deseos para pensarlo; **Descartar** suma ese tiempo a tus horas recuperadas.
4. **Mira tus estadísticas.** Cuando lleves unas cuantas decisiones, Estadísticas te enseña en qué se van tus horas y cuánto tiempo has recuperado.

## Qué hace

| Pantalla | Qué puedes hacer |
|---|---|
| **Calculadora** | Escribes qué quieres y su precio, y te dice cuánto trabajo cuesta («10 h 23 min»), con una comparación de la vida diaria. |
| **Compras** | Historial con búsqueda (sin importar tildes ni mayúsculas), filtros y edición. Entre 7 y 30 días después de una compra, te pregunta si la volverías a comprar. |
| **Deseos** | Cada deseo con su pausa de 72 horas y su cuenta atrás. Es una sugerencia, no un bloqueo. |
| **Estadísticas** | En qué se van tus horas, cuánto tiempo has recuperado y qué aprendes de tus compras. |
| **Perfil** | Tu ingreso y tu jornada, el valor de tu hora con su fórmula, copia de seguridad y borrado de datos. |

Además: tema claro, oscuro o el de Windows, exportar a CSV (Excel lo abre directamente), categorías y motivos propios, avisos de Windows cuando termina una pausa y atajos de teclado (Ctrl+N, Ctrl+F, Intro, Supr, Esc).

## Cómo se diseñó

### Problema y referencias

| Referencia | Qué aporta a Timpact |
|---|---|
| Prelec y Simester (2001) | Pagar con tarjeta hace gastar más: el precio, solo en euros, se nota poco. |
| Thoreau, *Walden* (1854) | El coste de algo es la cantidad de vida que se cambia por ello. |
| Robin y Domínguez, *La bolsa o la vida* (1992) | La energía vital: el dinero como horas de vida que se cambian por él. |

De ahí sale la idea central: enseñar el precio en la unidad que sí se nota, las horas de tu trabajo, en el momento de decidir.

### Lo que ya existe

| Aplicación | Qué hace | Qué añade Timpact |
|---|---|---|
| Monefy | Registra ingresos y gastos en dinero, por categorías. | El gasto se mide en horas de trabajo, no en euros. |
| Time Is Money | Extensión del navegador que convierte los precios de las webs en horas de trabajo. | Parte del sueldo mensual neto y la jornada, y no se queda en la cifra: lleva a una decisión. |
| Worth My Time Calculator | Calcula cuántas horas y días de trabajo cuesta un precio. | Lo que pasa después de ver la cifra: la pausa de 72 horas, las horas recuperadas y lo que aprendes de tus compras. |

### Hipótesis y alcance

Quería comprobar que, si ves cuánto trabajo cuesta algo justo antes de comprarlo y puedes dejar la decisión para más tarde, compras con más calma. Y que se puede conseguir sin que la app te regañe ni te vigile.

**Qué incluye y qué no:**

- **Un solo perfil.** Una persona, un sueldo y una jornada. Varios perfiles complicarían el cálculo y no hacen falta para probar la idea.
- **Todo en tu equipo.** Los datos se guardan en el ordenador, sin cuentas ni internet. Si la app te pide tu sueldo, tiene que poder decirte con honestidad que no sale de ahí.
- **Una pausa que sugiere, no obliga.** Si bloqueara la compra, la app sería un obstáculo y la dejarías de usar.
- **Sin puntos ni rachas.** Solo unos mensajes que salen una vez, cuando recuperas tu primera jornada, semana o mes de trabajo. Las rachas dan culpa cuando se rompen.

Los diagramas de casos de uso, entidad-relación, clases y arquitectura están en [`docs/Diagramas/`](docs/Diagramas/).

## Pruebas y mejoras

Timpact nació como proyecto final del ciclo de Desarrollo de Aplicaciones Multiplataforma. En esa fase se hicieron tres tipos de pruebas:

- **Pruebas automáticas** con JUnit sobre las reglas de negocio.
- **37 casos de caja negra** con el ejecutable en Windows 11.
- **Una prueba de usabilidad**, entre el 13 y el 21 de noviembre de 2026: cinco personas de mi entorno, algunas con experiencia en programación, usaron el ejecutable en su propio ordenador. El uso fue libre, sin tareas ni guion, y después enviaron sus comentarios. Es una prueba cualitativa: no se midieron tiempos.

**Qué salió.** Les pareció «bastante intuitiva y sencilla». Nadie encontró fallos en las funciones: los comentarios hablaban de presentación, comodidad, pantallas grandes y calidad del código. Lo que más se repitió fue querer ver también el dinero en euros.

Antes de cerrar la entrega, solo se corrigió lo que era un error o podía hacer perder datos; las mejoras quedaron como propuestas. **La versión 1.0.0 es el lanzamiento que las aplica:**

| Lo que se propuso | En 1.0.0 |
|---|---|
| Mostrar el gasto en euros junto a las horas | Compras muestra horas y euros en total. |
| Aplicar el tema de Windows | Tema automático, que sigue a Windows. |
| Pantallas grandes y escalado de Windows | La letra crece con la ventana; probada de 911 × 485 (portátil al 150 %) a 2560 × 1440. |
| Aviso al terminar la pausa | Notificación de Windows. |
| Copia de seguridad desde la app | Perfil → **Exportar copia de seguridad…** |
| Gráfico más legible | Hasta 6 sectores; el resto, en «Otras». |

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
- Los importes se escriben con coma o con punto decimal, como mucho 2 decimales y sin puntos de miles (`1500`, `49,99`, `49.99`).

Las reglas de negocio (RN-01 a RN-10) y los límites de cada campo están en la [documentación técnica](Documentacion_tecnica.md#reglas-de-negocio).

## Decisiones

| Decisión | Por qué |
|---|---|
| La cifra grande es el tiempo de trabajo; los euros van en segundo plano. | Las horas son la unidad que todo el mundo siente. |
| La pausa de 72 horas se puede saltar: la app pregunta, pero deja. | Un bloqueo convierte la app en un obstáculo, y se abandona. |
| Sin puntos, rachas ni medallas. | Las rachas generan culpa al romperse. |
| Solo «Descartar» suma horas recuperadas; «Eliminar» no. | Si eliminar sumara, las horas dejarían de ser fiables. |
| Todas las opciones de una decisión pesan igual visualmente. | La decisión es de la persona: la persuasión va en la información. |
| Un color, un significado: azul marca, naranja gasto, violeta deseo, verde lo recuperado, rojo eliminar. | El color se aprende, y siempre hay texto que dice lo mismo. |

En lo técnico: MVC + DAO con el SQL solo en los DAO, un `Launcher` que evita el error de módulos de JavaFX, compilación reproducible (mismo `.jar`, mismo SHA-256) y esquema de base de datos versionado con copia automática antes de actualizar.

Todas las decisiones, con la alternativa descartada, están en la documentación técnica: [de producto](Documentacion_tecnica.md#decisiones-de-producto) y [técnicas](Documentacion_tecnica.md#decisiones-técnicas).

## Privacidad

Timpact no tiene cuentas y no envía nada a ningún sitio. Se puede comprobar: buscar `java.net`, `HttpClient` o `Socket` en `src/main` no devuelve nada.

Guarda solo en tu equipo: la base de datos en `%USERPROFILE%\.timpact`, las preferencias en el registro de Windows y las bibliotecas nativas en carpetas temporales.

**Para borrar tus datos:** Perfil → **Borrar todos mis datos…**. Para desinstalar del todo, borra también `%USERPROFILE%\.timpact` y las preferencias con `reg delete "HKCU\Software\JavaSoft\Prefs\com\timpact" /f`.

El detalle de qué escribe, dónde y cómo comprobarlo está en la [documentación técnica](Documentacion_tecnica.md#privacidad-comprobada).

## Calidad y accesibilidad

`.\mvnw clean verify` pasa **340 pruebas unitarias y 124 de interfaz**, sin avisos del compilador. Cobertura (JaCoCo): 89,9 % de líneas, 79,9 % de ramas, 94,4 % de métodos.

- Todas las pruebas usan una base de datos temporal: nunca tocan datos reales.
- Contraste WCAG 2.1 AA en los dos temas, comprobado en cada compilación.
- Uso con teclado comprobado; letra nunca por debajo de 13 px.
- **No comprobado:** lector de pantalla (Narrador, NVDA) y modo de alto contraste de Windows.

## Tecnologías y compilación

Java 21 · JavaFX 21 (FXML y CSS) · SQLite · Maven Wrapper · JUnit 5 · TestFX y Monocle · JaCoCo · jpackage.

Con Windows y el JDK 21, desde la carpeta del proyecto (no hace falta instalar Maven):

```powershell
.\mvnw clean verify    # compila y pasa todas las pruebas
.\mvnw javafx:run      # arranca la app
```

Maven desde cero, cómo generar el `.exe` y qué es cada carpeta están en la [documentación técnica](Documentacion_tecnica.md).

## Limitaciones

- Solo Windows y solo en español.
- Un único perfil laboral y sin sincronización: los datos viven en un archivo local, a propósito.
- Ejecutable sin firma digital: SmartScreen avisa la primera vez.
- Un deseo descartado no se puede editar ni deshacer.

La lista completa y la deuda técnica conocida están en la [documentación técnica](Documentacion_tecnica.md#limitaciones-conocidas).

## Próximos pasos

Timpact nació como app de escritorio, pero el momento de decidir una compra suele llegar con el móvil en la mano. Por eso me gustaría llevarla a móvil en el futuro.

## Licencia

Todos los derechos reservados © 2026 Irene Guerrero Recio. Puedes usar Timpact libremente; para reutilizar o redistribuir el código, ponte en contacto con la autora. El texto completo está en [LICENSE](LICENSE), y los componentes de terceros y sus licencias, en [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
