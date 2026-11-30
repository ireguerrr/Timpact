package com.timpact.services;

import com.timpact.util.Formato;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Todas las secciones de frases que varían: al menos 50 frases en cada grupo, sin duplicados ni frases
// casi iguales, sin palabras raras, con solo los marcadores que admite cada una y todos sustituidos, con
// sus signos de apertura, y la elección en «bolsa»: ninguna se repite hasta haberlas enseñado todas.
class RepertorioTest {

    private static final int MINIMO = 50;
    // «Deseos que descartas»: un grupo por tramo de porcentaje; al menos 10 en cada uno y 50 entre todos
    private static final List<String> TRAMOS_DESCARTES = List.of("descartes.tramo1", "descartes.tramo2",
            "descartes.tramo3", "descartes.tramo4");
    private static final int MINIMO_POR_TRAMO = 10;

    // sección -> los prefijos que la forman y cuántos datos ({0}, {1}...) admiten sus frases
    static Stream<Arguments> secciones() {
        return Stream.of(
            Arguments.of("Equivalencias (menos de 30\u00A0min)", List.of("equivalencia.corta"), 0),
            Arguments.of("Frases de Deseos", List.of("deseos.frase"), 3),
            Arguments.of("Reflexiones de Estadísticas", List.of("reflexion"), 0),
            Arguments.of("Por qué compras", List.of("porque"), 3),
            Arguments.of("Gráfica mensual", List.of("meses.mayor", "meses.encurso"), 2),
            Arguments.of("Aviso de deseos listos (varios)", List.of("aviso.listos"), 1),
            Arguments.of("Aviso de deseos listos (uno)", List.of("aviso.listo"), 0));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("secciones")
    void cadaSeccionTieneAlMenos50FrasesDistintasYBienEscritas(String seccion, List<String> prefijos, int datos) {
        List<String> frases = new ArrayList<>();
        prefijos.forEach(p -> frases.addAll(Repertorio.frases(p)));
        assertTrue(frases.size() >= MINIMO, seccion + ": " + frases.size() + " frases");
        assertEquals(frases.size(), new HashSet<>(frases).size(), seccion + ": hay frases repetidas");
        Object[] ejemplo = {"para animarme", "12\u00A0h\u00A030\u00A0min", "40"};
        for (String frase : frases) {
            Matcher m = Pattern.compile("\\{(\\d+)}").matcher(frase);
            while (m.find()) {
                assertTrue(Integer.parseInt(m.group(1)) < datos, seccion + ": marcador {" + m.group(1) + "} no válido en «" + frase + "»");
            }
            String rellena = datos == 0 ? frase : new MessageFormat(frase, Formato.ES).format(ejemplo);
            assertFalse(rellena.contains("{") || rellena.contains("}"), seccion + ": marcador sin sustituir en «" + rellena + "»");
            assertEquals(cuenta(frase, '¿'), cuenta(frase, '?'), seccion + ": falta «¿» o «?» en «" + frase + "»");
            assertEquals(cuenta(frase, '¡'), cuenta(frase, '!'), seccion + ": falta «¡» o «!» en «" + frase + "»");
            assertFalse(frase.contains("  ") || frase.isBlank(), seccion + ": espacios de más en «" + frase + "»");
        }
    }

    // Cada grupo de frases por separado, también los que forman una sección entre dos (Lo que destaca y la
    // gráfica mensual): así ninguna parte se queda corta y se repite antes
    @Test
    void cadaGrupoTieneAlMenos50Frases() {
        secciones().forEach(s -> {
            @SuppressWarnings("unchecked")
            List<String> prefijos = (List<String>) s.get()[1];
            prefijos.forEach(p -> assertTrue(Repertorio.frases(p).size() >= MINIMO,
                    p + ": " + Repertorio.frases(p).size() + " frases"));
        });
        assertTrue(Repertorio.frases("equivalencia.corta").size() >= MINIMO);
        assertTrue(Repertorio.frases("equivalencia.meses").size() >= MINIMO, "Tiempos de meses");
        assertTrue(Repertorio.frases("equivalencia.anios").size() >= MINIMO, "Tiempos de años");
    }

    // «Deseos que descartas»: 4 tramos con 10 frases o más cada uno, 50 o más en total y ninguna repetida
    // (tampoco de un tramo a otro), todas sin datos y con su punto
    @Test
    void lasFrasesDeDescartesTienenSusCuatroTramos() {
        List<String> todas = new ArrayList<>();
        for (String tramo : TRAMOS_DESCARTES) {
            List<String> frases = Repertorio.frases(tramo);
            assertTrue(frases.size() >= MINIMO_POR_TRAMO, tramo + ": " + frases.size() + " frases");
            todas.addAll(frases);
        }
        assertTrue(todas.size() >= MINIMO, "En total: " + todas.size());
        assertEquals(todas.size(), new HashSet<>(todas).size(), "Hay frases repetidas entre los tramos");
        for (String f : todas) {
            assertFalse(f.contains("{") || f.contains("  ") || f.isBlank(), "«" + f + "»");
            assertTrue(f.endsWith("."), "Le falta el punto: «" + f + "»");
        }
    }

    // «Frases casi iguales»: la misma estructura con una palabra cambiada. Se compara qué parte de las
    // palabras comparten dos frases de un mismo grupo (sin contar los datos {0}, {1}...): a partir de
    // 3 de cada 4, son la misma frase.
    @Test
    void ningunaFraseEsCasiIgualAOtraDeSuGrupo() {
        List<String> grupos = new ArrayList<>(List.of("equivalencia.corta", "equivalencia.meses", "equivalencia.anios"));
        grupos.addAll(TRAMOS_DESCARTES);
        secciones().forEach(s -> {
            @SuppressWarnings("unchecked")
            List<String> prefijos = (List<String>) s.get()[1];
            grupos.addAll(prefijos);
        });
        for (String grupo : grupos) {
            List<String> frases = Repertorio.frases(grupo);
            for (int i = 0; i < frases.size(); i++) {
                for (int j = i + 1; j < frases.size(); j++) {
                    double parecido = parecido(frases.get(i), frases.get(j));
                    assertTrue(parecido < 0.75, String.format("%s: casi iguales (%.2f):%n  «%s»%n  «%s»",
                            grupo, parecido, frases.get(i), frases.get(j)));
                }
            }
        }
    }

    // Lenguaje de todos los días: ninguna palabra que haya que buscar en el diccionario ni que no
    // entienda cualquiera, y nada de culpa ni de sermones
    @Test
    void sinPalabrasRarasNiDeCulpa() {
        Pattern raras = Pattern.compile("(?iu)\\b(bis|rol|crítico|spinning|pódcast|táper|inercia|impulsiva|reproche|"
                + "culpa|castig\\w*|derroche|despilfarro|caprich\\w*|"
                // nada que invite a comprar, premie el gasto o haga del descarte una pérdida
                + "merec(es|erte|értelo)|te lo merec\\w*|cómpra\\w*|comprarlo|cómpralo|date un|darte|regálate|regalarte|"
                + "te lo has ganado|renunci\\w*|sacrifici\\w*|privarte|"
                // el tiempo recuperado es tiempo libre: ni estudiar, ni el móvil, ni ser productivo,
                // ni el voluntariado
                + "estudi\\w*|examen|asignatura|apuntes|biblioteca|móvil|audios|videollamada|productiv\\w*|"
                + "voluntari\\w*)\\b");
        List<String> todas = new ArrayList<>(Repertorio.frases("equivalencia.corta"));
        TRAMOS_DESCARTES.forEach(t -> todas.addAll(Repertorio.frases(t)));
        todas.addAll(Repertorio.frases("equivalencia.meses"));
        todas.addAll(Repertorio.frases("equivalencia.anios"));
        secciones().forEach(s -> {
            @SuppressWarnings("unchecked")
            List<String> prefijos = (List<String>) s.get()[1];
            prefijos.forEach(p -> todas.addAll(Repertorio.frases(p)));
        });
        for (int i = 1; Repertorio.existe("equivalencia." + i + ".singular"); i++) {
            todas.add(Repertorio.texto("equivalencia." + i + ".singular"));
            todas.add(Repertorio.texto("equivalencia." + i + ".plural"));
            todas.add(Repertorio.texto("equivalencia." + i + ".explicacion"));
        }
        for (String f : todas) {
            Matcher m = raras.matcher(f);
            assertFalse(m.find(), "Palabra poco clara o de culpa «" + (m.hitEnd() ? "" : m.group()) + "» en «" + f + "»");
        }
    }

    // Comillas coherentes en todo el proyecto: siempre «», nunca las inglesas ni las rectas
    @Test
    void todasLasFrasesUsanComillasEspanolas() throws Exception {
        String inglesaAbre = String.valueOf((char) 0x201C), inglesaCierra = String.valueOf((char) 0x201D);
        String textos;
        try (java.io.InputStream in = RepertorioTest.class.getResourceAsStream("/com/timpact/i18n/messages.properties")) {
            textos = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        for (String linea : textos.split("\n")) {
            if (linea.startsWith("#")) continue;
            assertFalse(linea.contains(inglesaAbre) || linea.contains(inglesaCierra) || linea.contains("\""),
                    "Comillas que no son «»: " + linea);
        }
    }

    @Test
    void hayAlMenos50Equivalencias() {
        int i = 1;
        while (Repertorio.existe("equivalencia." + i + ".singular")) i++;
        assertTrue(i - 1 >= MINIMO, "Equivalencias: " + (i - 1));
    }

    @Test
    void ningunaFraseLlevaExclamaciones() {
        secciones().forEach(s -> {
            @SuppressWarnings("unchecked")
            List<String> prefijos = (List<String>) s.get()[1];
            prefijos.forEach(p -> Repertorio.frases(p).forEach(f ->
                    assertFalse(f.contains("!") || f.contains("¡"), "Sin exclamaciones: «" + f + "»")));
        });
    }

    @Test
    void lasFrasesConElMotivoValenParaCualquierNombre() {
        // «las compras «Gimnasio»» no se entiende; «las compras marcadas como «Gimnasio»», sí
        List<String> frases = new ArrayList<>(Repertorio.frases("porque"));
        for (String f : frases) {
            assertFalse(f.matches(".*(compras?|algo|compras con|Cuando compras) «[{]0}».*"), "Estructura no neutra: «" + f + "»");
        }
    }

    @Test
    void lasFrasesDeDeseosNoRepitenLasHorasRecuperadas() {
        for (String f : Repertorio.frases("deseos.frase")) {
            assertFalse(f.toLowerCase().contains("has recuperado") || f.contains("{1}"), "Repite las horas: «" + f + "»");
        }
    }

    @Test
    void laBolsaNoRepiteNingunaHastaAgotarlasYLaUltimaNoAbreLaRondaSiguiente() {
        List<String> opciones = List.of("a", "b", "c", "d", "e", "f", "g");
        Random azar = new Random(1);
        String anterior = null;
        for (int ronda = 0; ronda < 200; ronda++) {
            Set<String> vistas = new LinkedHashSet<>();
            for (int i = 0; i < opciones.size(); i++) {
                String nueva = Repertorio.elegir("prueba-bolsa", opciones, azar);
                assertNotEquals(anterior, nueva, "La misma dos veces seguidas, también entre rondas");
                assertTrue(vistas.add(nueva), "Repetida antes de agotar la bolsa: " + nueva + " en " + vistas);
                anterior = nueva;
            }
            assertEquals(Set.copyOf(opciones), vistas, "Cada ronda enseña todas");
        }
    }

    @Test
    void ningunaFraseDejaSuUltimaPalabraSolaEnUnaLinea() {
        assertEquals("Una siesta larga de\u00A0domingo.", Repertorio.sinPalabraSuelta("Una siesta larga de domingo."));
        assertEquals("Dos palabras.", Repertorio.sinPalabraSuelta("Dos palabras."), "Con dos palabras no hace falta");
        for (String f : Repertorio.frases("reflexion")) {
            assertTrue(f.substring(f.lastIndexOf(' ') + 1).contains("\u00A0"), "La última palabra va unida a la anterior: «" + f + "»");
        }
    }

    @Test
    void conUnaSolaOpcionSaleSiempreEsa() {
        Random azar = new Random(2);
        assertEquals("x", Repertorio.elegir("prueba-una", List.of("x"), azar));
        assertEquals("x", Repertorio.elegir("prueba-una", List.of("x"), azar));
    }

    @Test
    void conOpcionesQueCambianNoSeRepiteLaMismaClave() {
        // Como las equivalencias: «3 tardes» y «4 tardes» son la misma actividad (misma clave)
        Random azar = new Random(3);
        List<String> conTres = List.of("3 tardes", "3 cenas", "3 paseos");
        List<String> conCuatro = List.of("4 tardes", "4 cenas", "4 paseos");
        Set<Character> vistas = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            String elegida = Repertorio.elegir("prueba-claves", i % 2 == 0 ? conTres : conCuatro, azar, f -> f.charAt(2));
            assertTrue(vistas.add(elegida.charAt(2)), "Repite actividad antes de agotarlas: " + elegida);
        }
    }

    @Test
    void laBolsaSoloSacaOpcionesQueValenAhora() {
        Random azar = new Random(4);
        Repertorio.elegir("prueba-filtro", List.of("a", "b", "c", "d"), azar);
        // en las llamadas siguientes solo valen dos (como Deseos, que sin 30 minutos quita las frases con equivalencia)
        for (int i = 0; i < 20; i++) {
            String elegida = Repertorio.elegir("prueba-filtro", List.of("a", "b"), azar);
            assertTrue(elegida.equals("a") || elegida.equals("b"), elegida);
        }
    }

    // Parte de las palabras que comparten dos frases (0 = ninguna, 1 = las mismas), sin los datos
    private static double parecido(String a, String b) {
        Set<String> pa = palabras(a), pb = palabras(b);
        Set<String> comunes = new HashSet<>(pa);
        comunes.retainAll(pb);
        Set<String> todas = new HashSet<>(pa);
        todas.addAll(pb);
        return todas.isEmpty() ? 0 : (double) comunes.size() / todas.size();
    }

    private static Set<String> palabras(String frase) {
        Set<String> palabras = new HashSet<>();
        Matcher m = Pattern.compile("\\p{L}+").matcher(frase.replaceAll("\\{\\d}", " ").toLowerCase());
        while (m.find()) palabras.add(m.group());
        return palabras;
    }

    private static long cuenta(String texto, char signo) {
        return texto.chars().filter(c -> c == signo).count();
    }
}
