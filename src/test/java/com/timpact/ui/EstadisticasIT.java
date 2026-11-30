package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import java.time.LocalDate;
import javafx.css.PseudoClass;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.shape.Arc;
import javafx.scene.shape.SVGPath;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba de interfaz de Estadísticas: la flecha de la comparación con el mes anterior y la
// tarjeta «Compras registradas este mes».
class EstadisticasIT extends PruebaInterfaz {

    private PerfilLaboral perfil;

    @Override
    protected void prepararDatos() throws Exception {
        perfil = crearPerfil();
        crear(perfil, "Café", 3.50, "Alimentación", EstadoCompra.COMPRADA);      // este mes
    }

    // Compra del día 1 del mes anterior: entra siempre en «los mismos días del mes anterior»
    private void comprarElMesPasado(double precio) throws Exception {
        CalculadoraService calc = new CalculadoraService();
        double vh = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());
        LocalDate dia1 = LocalDate.now().minusMonths(1).withDayOfMonth(1);
        compraDAO.insertar(new Compra("Mes pasado", precio, dia1, EstadoCompra.COMPRADA, vh,
                calc.minutosDeTrabajo(precio, vh), null, idCategoria("Ocio"), perfil.getId()));
    }

    private Label tendencia() {
        return lookup("#lblTendencia").queryAs(Label.class);
    }

    private String trazoDeLaFlecha() {
        Node grafico = tendencia().getGraphic();
        assertNotNull(grafico, "Debería haber una flecha");
        return ((Group) grafico).getChildren().stream().filter(n -> n instanceof SVGPath)
                .map(n -> ((SVGPath) n).getContent()).findFirst().orElseThrow();
    }

    @Test
    void sinDatosDelMesAnteriorNoHayFlecha() {
        irA("btnEstadisticas");
        assertTrue(tendencia().getText().startsWith("Sin compras"));
        assertNull(tendencia().getGraphic());
    }

    @Test
    void siHasGastadoMenosLaFlechaBajaEnVerde() throws Exception {
        comprarElMesPasado(100);
        irA("btnEstadisticas");
        assertTrue(tendencia().getText().contains("% menos"));
        assertTrue(tendencia().getStyleClass().contains("tendencia-favorable"), "Menos gasto: en verde");
        assertTrue(trazoDeLaFlecha().endsWith("L9.5 7"), "Flecha hacia abajo");
    }

    @Test
    void siHasGastadoMasLaFlechaSubeEnNaranja() throws Exception {
        comprarElMesPasado(1);
        irA("btnEstadisticas");
        assertTrue(tendencia().getText().contains("% más"));
        assertTrue(tendencia().getStyleClass().contains("tendencia-desfavorable"), "Más gasto: en naranja, no en rojo");
        assertFalse(tendencia().getStyleClass().contains("tendencia-favorable"));
        assertTrue(trazoDeLaFlecha().endsWith("L9.5 5"), "Flecha hacia arriba");
    }

    // Gráfico por mes: los dos meses anteriores no tienen compras, así que no tienen Top ni diferencia; el
    // actual, sí su Top y «en curso», junto a su nombre. Cada dato va en su fila, la misma en todos los meses
    @Test
    void elGraficoPorMesPoneCadaDatoEnSuFilaYNadaEnLosMesesSinCompras() {
        irA("btnEstadisticas");
        javafx.scene.layout.GridPane columnas = lookup("#columnasMes").queryAs(javafx.scene.layout.GridPane.class);
        List<Label> tops = columnas.getChildren().stream().filter(n -> n.getStyleClass().contains("mes-top"))
                .map(n -> (Label) n).toList();
        assertEquals(1, tops.size(), "Solo el mes con compras tiene Top");
        assertEquals("Top: Alimentación · 100\u00A0%", tops.get(0).getText());
        assertEquals(3, (int) javafx.scene.layout.GridPane.getRowIndex(tops.get(0)), "El Top, en la tercera fila");
        assertEquals(2, (int) javafx.scene.layout.GridPane.getColumnIndex(tops.get(0)), "Del mes actual");
        assertTrue(columnas.getChildren().stream().noneMatch(n -> n instanceof Label l
                && l.getText().startsWith("Igual")), "Nada de «Igual que en…»");
        // «en curso», en la misma fila y el mismo TextFlow que el nombre del mes actual, en cursiva
        List<javafx.scene.text.TextFlow> nombres = columnas.getChildren().stream()
                .filter(n -> n instanceof javafx.scene.text.TextFlow).map(n -> (javafx.scene.text.TextFlow) n).toList();
        assertEquals(3, nombres.size(), "Un nombre por mes");
        javafx.scene.text.TextFlow actual = nombres.stream()
                .filter(f -> javafx.scene.layout.GridPane.getColumnIndex(f) == 2).findFirst().orElseThrow();
        assertEquals(1, (int) javafx.scene.layout.GridPane.getRowIndex(actual), "El mes, en la primera fila");
        assertEquals(2, actual.getChildren().size(), "El mes y, a su lado, «en curso»");
        javafx.scene.text.Text enCurso = (javafx.scene.text.Text) actual.getChildren().get(1);
        assertEquals("en curso", enCurso.getText().strip().replace('\u00A0', ' '));
        assertTrue(enCurso.getFont().getStyle().toLowerCase().contains("italic"), "«en curso», en cursiva");
        // Tamaños de base.css con la letra base de 14 px de las pruebas: 0.93em = 13 px, 1em = 14 px
        assertEquals(13, enCurso.getFont().getSize(), 0.5, "«en curso», en 13 px");
        assertTrue(nombres.stream().filter(f -> f != actual).allMatch(f -> f.getChildren().size() == 1),
                "Los meses cerrados, sin «en curso»");
        assertTrue(columnas.getChildren().stream().noneMatch(n -> javafx.scene.layout.GridPane.getRowIndex(n) != null
                && javafx.scene.layout.GridPane.getRowIndex(n) > 4), "Cuatro filas por columna, ni una más");
        assertEquals(14, tops.get(0).getFont().getSize(), 0.5, "El Top, en 14 px");
    }

    @Test
    void laTarjetaDeComprasEsUnaSolaFrase() {
        irA("btnEstadisticas");
        assertTrue(lookup(n -> n instanceof Label l && "Compras registradas este mes".equals(l.getText()))
                .tryQuery().isPresent());
        assertTrue(lookup(n -> n instanceof Label l && "Este mes".equals(l.getText())).tryQuery().isEmpty(),
                "Sin la línea suelta «Este mes»");
        assertEquals("1", texto("lblComprasMes"));
    }

    @Test
    void laTarjetaDelMesTieneUnaSolaLineaDeApoyo() throws Exception {
        crear(perfil, "Regalo", 900, "Ocio", EstadoCompra.COMPRADA);   // más de una jornada
        irA("btnEstadisticas");
        assertEquals("Aún no has descartado ningún deseo este mes.", texto("lblRecuperadasTexto"));
        assertEquals("de 2 en todo tu historial", texto("lblComprasTexto"));
    }

    @Test
    void elBalanceSeCuentaEnPositivo() {
        irA("btnEstadisticas");
        // 3,50 € a 8,66 €/h = 24 min gastados y nada recuperado
        assertEquals("24\u00A0min", texto("lblBalanceGastadas"));
        assertEquals("Has recuperado el 0 % de lo que has gastado.", texto("lblBalanceProgreso"));
        assertEquals("de 1 compra", texto("lblGastadasDatos"), "En singular");
        assertEquals("Incluye la única compra de tu historial", texto("lblAlcanceCategorias"), "Con una sola compra");
    }

    @Test
    void conMenosDeTresDatosLoQueAprendesEnsenaSuEstadoVacio() {
        irA("btnEstadisticas");
        // Una sola compra: «1 de 1» sería un porcentaje engañoso, así que no se enseña. Cada tarjeta se
        // apaga y dice en una línea cuánto falta
        assertFalse(visible("lblPorcentajeDescartes"));
        assertEquals("Te faltan 2 decisiones para ver esto.", texto("lblFaltanDescartes"));
        assertEquals("Te faltan 3 compras con motivo para ver esto.", texto("lblFaltanPorQue"));
        assertEquals("Te faltan 3 compras valoradas para ver esto.", texto("lblFaltanValio"));
        assertFalse(visible("lblPorcentajeVolverias"));
        for (String tarjeta : List.of("tarjetaDescartes", "tarjetaPorQue", "tarjetaValio")) {
            assertTrue(lookup("#" + tarjeta).query().getStyleClass().contains("tarjeta-vacia"), tarjeta + " apagada");
        }
    }

    // Compra valorada («¿Volverías a comprarlo?»), con un motivo de los de partida (id 1 = el primero)
    private void comprarValorada(String nombre, double precio, Boolean volveria, int motivo) throws Exception {
        CalculadoraService calc = new CalculadoraService();
        double vh = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());
        Compra c = new Compra(nombre, precio, LocalDate.now(), EstadoCompra.COMPRADA, vh,
                calc.minutosDeTrabajo(precio, vh), null, idCategoria("Ocio"), perfil.getId());
        c.setVolveria(volveria);
        c.setIdMotivo(motivo);
        compraDAO.insertar(c);
    }

    // «¿Valió la pena?» en dos columnas: 1 sí y 2 no son 33 % y 67 % (suman 100), cada una con sus compras
    // y su tiempo, y debajo cuántas hay valoradas y sin valorar. «Sin valorar» cuenta lo mismo que el aviso
    // de Compras: solo las de 7 días o más (el paraguas); el café de prepararDatos es de hoy y aún no cuenta
    @Test
    void valioLaPenaEnsenaLasDosColumnasQueSuman100() throws Exception {
        crear(perfilDAO.obtener(), "Paraguas", 12, "Alimentación", EstadoCompra.COMPRADA, LocalDate.now().minusDays(10));
        comprarValorada("Libro", 20, true, 1);
        comprarValorada("Sudadera", 40, false, 2);
        comprarValorada("Juego", 60, false, 2);
        irA("btnEstadisticas");
        assertFalse(lookup("#tarjetaValio").query().getStyleClass().contains("tarjeta-vacia"));
        assertEquals("33 %", texto("lblPorcentajeVolverias"));
        assertEquals("67 %", texto("lblPorcentajeNoVolverias"));
        assertTrue(texto("lblVolveriasTexto").startsWith("1 compra · "), texto("lblVolveriasTexto"));
        assertTrue(texto("lblNoVolveriasTexto").startsWith("2 compras · ≈ "), texto("lblNoVolveriasTexto"));
        assertTrue(texto("lblNoVolveriasTexto").endsWith(" de trabajo"), "El tiempo, en la unidad de su tamaño");
        assertEquals("3 compras valoradas y 1 sin valorar", texto("lblValoradas"));
        assertEquals(0.33, lookup("#barraVolverias").queryAs(javafx.scene.control.ProgressBar.class).getProgress(), 0.001);
        // la conclusión, en el color de texto y sin horas: 40 € + 60 € a 8,66 €/h son 11 h 33 min, 1,4 jornadas
        assertEquals("Según lo que has respondido, hay ≈ 1,4 días de trabajo en compras que no te convencieron del todo.",
                texto("lblFraseValio"));
        assertTrue(texto("lblNoVolveriasTexto").endsWith("≈ 1,4 días de trabajo"), "La misma unidad que la columna");
        assertTrue(lookup("#lblFraseValio").query().getStyleClass().contains("conclusion-tarjeta"));
        assertEquals("No volverías a comprarlas", lookup((Label l) -> l.getText() != null && l.getText().startsWith("No volverías")).queryAs(Label.class).getText());
    }

    // «Por qué compras»: cada fila acaba en «tiempo · %» en seminegrita y la sección se llama «Lo que destaca»
    @Test
    void porQueComprasEnsenaTiempoYPorcentajeEnCadaFila() throws Exception {
        comprarValorada("Libro", 20, null, 1);
        comprarValorada("Sudadera", 40, null, 1);
        comprarValorada("Juego", 60, null, 1);
        irA("btnEstadisticas");
        List<String> cifras = lookup("#barrasMotivo .cifra-motivo").queryAll().stream()
                .map(n -> ((Label) n).getText()).toList();
        assertEquals(1, cifras.size(), "Un solo motivo: una fila");
        assertTrue(cifras.get(0).endsWith(" · 100 %"), cifras.get(0));
        // 120 € a 8,66 €/h son unas 13 h 52 min (cada compra redondea sus minutos), más de una jornada: la
        // fila dice los días y la ayuda, la cifra exacta
        Label cifra = lookup("#barrasMotivo .cifra-motivo").queryAs(Label.class);
        assertTrue(cifra.getText().startsWith("≈ 1,7 días"), cifra.getText());
        assertEquals("13\u00A0h\u00A052\u00A0min", cifra.getTooltip().getText());
        Label motivo = lookup("#barrasMotivo .etiqueta-motivo").queryAs(Label.class);
        // .etiqueta-motivo: 1.07em con la letra base de 14 px de las pruebas
        assertEquals(15, motivo.getFont().getSize(), 0.5, "El motivo, etiqueta principal de 15 px");
        assertEquals("3 compras con motivo y 1 sin indicar", texto("lblMotivosDatos"), "El café no tiene motivo");
        assertTrue(lookup("#lblFrasePorQue").query().getStyleClass().contains("conclusion-tarjeta"));
        assertTrue(lookup((Label l) -> "Lo que destaca".equals(l.getText())).tryQuery().isPresent());
    }

    @Test
    void conTresDecisionesSaleQueParteDescartas() throws Exception {
        crear(perfil, "Revista", 4, "Ocio", EstadoCompra.DESCARTADA);
        crear(perfil, "Camiseta", 15, "Ocio", EstadoCompra.DESCARTADA);
        irA("btnEstadisticas");
        // Métrica principal: 2 descartes de 3 decisiones = 67 %
        assertTrue(visible("lblPorcentajeDescartes"));
        assertFalse(lookup("#tarjetaDescartes").query().getStyleClass().contains("tarjeta-vacia"), "Con datos, tamaño normal");
        assertEquals("67 %", texto("lblPorcentajeDescartes"));
        assertEquals("de 3 decisiones: 2 descartadas y 1 comprada", texto("lblDecisiones"));
        // y su conclusión, de las frases del tramo de 50 a 74 %
        assertTrue(com.timpact.services.AprendizajeService.frasesDescartes(3).contains(texto("lblFraseDescartes")),
                texto("lblFraseDescartes"));
    }

    // El patrón de tarjeta y las líneas de datos: el título del Balance por encima de «Recuperadas» y
    // «Gastadas»; debajo del gráfico de categorías, qué compras incluye; y en «Lo que destaca», la categoría
    // con más horas, sin excluir ninguna («Otros» también cuenta)
    @Test
    void lasTarjetasSiguenElPatronYLoQueDestacaNombraLaCategoria() throws Exception {
        crear(perfil, "Cuaderno", 6, "Otros", EstadoCompra.COMPRADA);
        irA("btnEstadisticas");
        Label titulo = lookup((Label l) -> "Balance de decisiones".equals(l.getText())).queryAs(Label.class);
        Label recuperadas = lookup((Label l) -> "Recuperadas".equals(l.getText())).queryAs(Label.class);
        assertTrue(titulo.getFont().getSize() > recuperadas.getFont().getSize(), "El título manda sobre las columnas");
        // etiqueta principal: 15 px, color de texto, peso normal (el título, 16 px en seminegrita)
        assertTrue(recuperadas.getStyleClass().contains("etiqueta-principal"));
        assertEquals(15, recuperadas.getFont().getSize(), 0.5);   // .etiqueta-principal: 1.07em sobre 14 px
        assertFalse(recuperadas.getFont().getName().contains("Semibold"), recuperadas.getFont().getName());
        // una línea de datos bajo cada columna
        assertEquals("de 0 deseos descartados", texto("lblRecuperadasDatos"));
        assertEquals("de 2 compras", texto("lblGastadasDatos"));
        assertTrue(lookup("#lblBalanceProgreso").query().getStyleClass().contains("conclusion-tarjeta"));

        // el gráfico de categorías suma todo el historial, y lo dice
        assertEquals("Incluye las 2 compras de todo tu historial", texto("lblAlcanceCategorias"));
        String destaca = lookup("#conclusiones .descubrimiento-trozo").queryAll().stream()
                .map(n -> ((javafx.scene.text.Text) n).getText()).reduce("", String::concat);
        assertTrue(destaca.startsWith("Tu categoría con más horas es Otros: el "), "6 € de Otros frente a 3,50 € de café: " + destaca);
    }

    @Test
    void alPasarPorUnaCategoriaSeResaltanSuFilaYSuSector() {
        irA("btnEstadisticas");
        desplazarHasta("zonaDonut");
        assertTrue(visible("lblPulsaCategoria"), "Debajo del título se explica que se puede pulsar");
        Node fila = lookup(".leyenda-fila").query();
        Arc sector = lookup(n -> n instanceof Arc).queryAs(Arc.class);
        double grosor = sector.getStrokeWidth();
        assertTrue(lookup(".leyenda-flecha").queryAs(Label.class).isVisible(), "La fila acaba en «›»");

        moveTo(fila);
        assertTrue(fila.getPseudoClassStates().contains(PseudoClass.getPseudoClass("resaltada")));
        assertTrue(sector.getStrokeWidth() > grosor, "El sector se ensancha a la vez que la fila");
        assertEquals(Cursor.HAND, fila.getCursor());
        assertEquals(Cursor.HAND, sector.getCursor());

        moveTo("#lblReflexion");
        assertFalse(fila.getPseudoClassStates().contains(PseudoClass.getPseudoClass("resaltada")));
        assertEquals(grosor, sector.getStrokeWidth());
    }
}
