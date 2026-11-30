package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Regla de los puntos finales: las frases, avisos, explicaciones y conclusiones acaban en punto, signo
// de cierre o comilla. Los títulos, etiquetas y datos sueltos no llevan punto; de las etiquetas se
// comprueban las de «¿Valió la pena?».
class PuntoFinalTest {

    private static final Pattern BIEN_ACABADA = Pattern.compile(".*[.?!»”\"…]$", Pattern.DOTALL);
    private static final List<String> SECCIONES = List.of("equivalencia.corta", "deseos.frase",
            "reflexion", "porque", "meses.mayor", "meses.encurso", "aviso.listos", "aviso.listo",
            "descartes.tramo1", "descartes.tramo2", "descartes.tramo3", "descartes.tramo4");

    @Test
    void todasLasFrasesDeLosRepertoriosAcabanBien() {
        List<String> frases = new ArrayList<>();
        SECCIONES.forEach(s -> frases.addAll(Repertorio.frases(s)));
        for (int i = 1; Repertorio.existe("equivalencia." + i + ".explicacion"); i++) {
            String explicacion = Repertorio.texto("equivalencia." + i + ".explicacion");
            if (!explicacion.isEmpty()) frases.add(explicacion);
        }
        frases.forEach(PuntoFinalTest::comprobar);
        // recuento de lo revisado: 12 grupos y las explicaciones de las equivalencias
        assertTrue(frases.size() >= 450, "Se han revisado " + frases.size() + " frases");
    }

    @Test
    void losAvisosYLasFrasesQueMontaElCodigoAcabanBien() {
        Random azar = new Random(4);
        PerfilLaboral perfil = new PerfilLaboral(1500, 40, 8);
        List<String> textos = List.of(
                new AvisoComprasService().texto(1),
                new AvisoComprasService().texto(7),
                new AprendizajeService().fraseBalance(300, 1000),
                new AprendizajeService().fraseBalance(1200, 1000),
                new AprendizajeService().fraseValio(new com.timpact.model.Valoraciones(3, 1, 125), perfil),
                new AprendizajeService().fraseValio(new com.timpact.model.Valoraciones(3, 0, 0), perfil),
                new DescubrimientoService().categoria(java.util.Map.of("Ropa", 12.0, "Ocio", 3.0)).texto(),
                new DescubrimientoService().motivo(java.util.Map.of("Para animarme", 300L)).texto(),
                new DescubrimientoService().balance(90, 300, perfil).texto(),
                new DescubrimientoService().balance(900, 0, perfil).texto(),
                DescubrimientoService.SIN_DATOS.texto(),
                new DeseosService().avisoListos(2, azar).titulo(),
                new DeseosService().avisoListos(1, azar).titulo(),
                new CalculadoraService().textoParteDelMes(623, 40),
                new CalculadoraService().explicacionValorHora(perfil),
                new EquivalenciasService().queSigueSiendoTuyaFrase(new EquivalenciasService().elegir(720, perfil, azar)));
        textos.forEach(PuntoFinalTest::comprobar);
        assertEquals(16, textos.size());
    }

    // Cada servicio rellena sus frases con datos de verdad: ninguna se queda con un {0} a medias y todas
    // acaban bien. Se piden más frases de las que tiene cada bolsa, así salen todas al menos una vez.
    @Test
    void lasFrasesRellenasPorLosServiciosNoDejanMarcadoresYAcabanBien() {
        Random azar = new Random(7);
        PerfilLaboral perfil = new PerfilLaboral(1500, 40, 8);
        AprendizajeService aprendizaje = new AprendizajeService();
        DeseosService deseos = new DeseosService();
        HorasPorMesService meses = new HorasPorMesService();
        java.time.YearMonth noviembre = java.time.YearMonth.of(2026, 11);
        var cerrado = meses.ultimosMeses(java.util.Map.of("2026-10", 30.0, "2026-11", 2d), noviembre);
        var enCurso = meses.ultimosMeses(java.util.Map.of("2026-10", 3.0, "2026-11", 20.0), noviembre);
        com.timpact.model.Compra ultimo = new com.timpact.model.Compra("Auriculares", 60, java.time.LocalDate.now(),
                com.timpact.model.EstadoCompra.DESCARTADA, 8.66, 415, null, 1, 1);
        List<String> textos = new ArrayList<>();
        for (int i = 0; i < 120; i++) {
            textos.add(aprendizaje.frasePorQue("Para animarme", i % 2 == 0 ? 750 : 300, 40, perfil, azar));
            textos.add(aprendizaje.fraseDescartes(i % 101, azar));
            textos.add(deseos.fraseDescartados(ultimo, i % 3 == 0 ? 20 : 900, perfil, azar));
            textos.add(meses.frase(i % 2 == 0 ? cerrado : enCurso, perfil, azar));
            textos.add(new ReflexionService().elegir(azar));
        }
        for (String t : textos) {
            assertFalse(t.contains("{") || t.contains("}"), "Marcador sin sustituir: «" + t + "»");
            comprobar(t);
        }
    }

    @Test
    void laAyudaDelGraficoDeCategoriasEsUnaFraseYLlevaPunto() throws java.io.IOException {
        String fxml;
        try (java.io.InputStream in = getClass().getResourceAsStream("/com/timpact/view/estadisticas.fxml")) {
            fxml = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        java.util.regex.Matcher m = Pattern.compile("fx:id=\"lblPulsaCategoria\" text=\"([^\"]*)\"").matcher(fxml);
        assertTrue(m.find(), "No se encuentra la ayuda del gráfico de categorías");
        assertEquals("Pulsa una categoría para ver sus compras.", m.group(1));
        comprobar(m.group(1));
    }

    // Las columnas de «¿Valió la pena?» son etiquetas, como «Recuperadas» o «Gastadas»: sin punto final
    @Test
    void lasEtiquetasDeValioLaPenaNoLlevanPunto() throws java.io.IOException {
        String fxml;
        try (java.io.InputStream in = getClass().getResourceAsStream("/com/timpact/view/estadisticas.fxml")) {
            fxml = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        for (String etiqueta : List.of("Volverías a comprarlas", "No volverías a comprarlas")) {
            assertTrue(fxml.contains("text=\"" + etiqueta + "\""), "No se encuentra la etiqueta «" + etiqueta + "»");
            assertFalse(fxml.contains("text=\"" + etiqueta + ".\""), "La etiqueta lleva punto: «" + etiqueta + ".»");
        }
    }

    private static void comprobar(String frase) {
        assertTrue(BIEN_ACABADA.matcher(frase.strip()).matches(), "Le falta el punto final: «" + frase + "»");
    }
}
