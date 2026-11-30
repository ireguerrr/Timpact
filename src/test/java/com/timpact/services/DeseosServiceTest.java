package com.timpact.services;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Locale;
import java.util.List;
import java.util.Random;
import java.util.ResourceBundle;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static com.timpact.services.DeseosService.HORAS_PAUSA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas del aviso de fin de la pausa de reflexión. Se usa una hora «ahora» fija,
// así el resultado no depende de cuándo se ejecuten las pruebas.
class DeseosServiceTest {

    private final DeseosService servicio = new DeseosService();
    private static final PerfilLaboral PERFIL = new PerfilLaboral(1500, 40, 8);
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 26, 12, 0);

    private static Compra deseoCreado(LocalDateTime creadoEn) {
        Compra c = new Compra("Deseo", 50, LocalDate.of(2026, 11, 1), EstadoCompra.DESEADA, 10, 300, null, 1, 1);
        c.setCreadoEn(creadoEn);
        return c;
    }

    @Test
    void justoAlCumplirLaPausaYaEstaListo() {
        assertTrue(servicio.estaListo(AHORA.minusHours(HORAS_PAUSA), AHORA));
        assertTrue(servicio.estaListo(AHORA.minusHours(HORAS_PAUSA + 5), AHORA));
    }

    @Test
    void unMinutoAntesTodaviaNoEstaListo() {
        assertFalse(servicio.estaListo(AHORA.minusHours(HORAS_PAUSA).plusMinutes(1), AHORA));
        assertFalse(servicio.estaListo(AHORA, AHORA));
    }

    @Test
    void calculaLosMinutosQueFaltanDeLaPausa() {
        assertEquals((HORAS_PAUSA - 2) * 60, servicio.minutosRestantes(AHORA.minusHours(2), AHORA));
        assertEquals(30, servicio.minutosRestantes(AHORA.minusMinutes(HORAS_PAUSA * 60 - 30), AHORA));
        assertEquals(0, servicio.minutosRestantes(AHORA.minusHours(HORAS_PAUSA + 2), AHORA));
    }

    @Test
    void cuentaSoloLosQueHanCumplidoLaPausa() {
        List<Compra> deseos = List.of(
                deseoCreado(AHORA.minusDays(10)),                        // listo
                deseoCreado(AHORA.minusHours(HORAS_PAUSA)),              // listo (justo)
                deseoCreado(AHORA.minusHours(HORAS_PAUSA - 1)),          // le falta 1 h
                deseoCreado(AHORA.minusMinutes(5)));                     // recién añadido
        assertEquals(2, servicio.contarListos(deseos, AHORA));
    }

    @Test
    void sinDeseosNoHayNingunoListo() {
        assertEquals(0, servicio.contarListos(List.of(), AHORA));
    }

    @Test
    void desde24HorasLaCuentaAtrasVaEnDiasYHoras() {
        assertEquals("faltan 2 días y 3\u00A0h", servicio.textoRestante(2 * 1440 + 3 * 60 + 40));   // los minutos sobran
        assertEquals("faltan 1 día y 23\u00A0h", servicio.textoRestante(1440 + 23 * 60 + 59));
        assertEquals("faltan 1 día", servicio.textoRestante(1440), "24 h exactas: un día, sin «y 0 h»");
        assertEquals("faltan 3 días", servicio.textoRestante(3 * 1440));
    }

    // Diálogo de comprar antes de tiempo: lo que lleva en la lista (minutos, horas o días y horas)
    @Test
    void elTituloDelDialogoDiceCuantoLlevaEnLaLista() {
        assertEquals("«Lámpara» lleva 40\u00A0min en tu lista", servicio.tituloCompraAntesDeTiempo("Lámpara", 40));
        assertEquals("«Lámpara» lleva 0\u00A0min en tu lista", servicio.tituloCompraAntesDeTiempo("Lámpara", 0));
        assertEquals("«Lámpara» lleva 1\u00A0h en tu lista", servicio.tituloCompraAntesDeTiempo("Lámpara", 60));
        assertEquals("«Lámpara» lleva 23\u00A0h en tu lista", servicio.tituloCompraAntesDeTiempo("Lámpara", 23 * 60 + 59));
        assertEquals("«Lámpara» lleva 1 día y 8\u00A0h en tu lista", servicio.tituloCompraAntesDeTiempo("Lámpara", 1440 + 8 * 60 + 5));
        assertEquals("«Lámpara» lleva 2 días en tu lista", servicio.tituloCompraAntesDeTiempo("Lámpara", 2 * 1440));
    }

    // Y lo que queda de pausa, con el mismo formato que el contador de la tabla y el verbo en su número
    @Test
    void elTextoDelDialogoDiceCuantoQuedaDePausa() {
        String finalDelTexto = " de pausa. Esperar te da tiempo para decidir con calma; si lo tienes claro, puedes comprarlo ya.";
        assertEquals("Aún quedan 2 días y 18\u00A0h" + finalDelTexto, servicio.textoCompraAntesDeTiempo(66 * 60 + 50));
        assertEquals("Aún queda 1 día" + finalDelTexto, servicio.textoCompraAntesDeTiempo(1440));
        assertEquals("Aún quedan 5\u00A0h\u00A012\u00A0min" + finalDelTexto, servicio.textoCompraAntesDeTiempo(5 * 60 + 12));
        assertEquals("Aún queda 1\u00A0h" + finalDelTexto, servicio.textoCompraAntesDeTiempo(60));
        assertEquals("Aún quedan 40\u00A0min" + finalDelTexto, servicio.textoCompraAntesDeTiempo(40));
        assertEquals("faltan " + servicio.duracionPausa(66 * 60 + 50), servicio.textoRestante(66 * 60 + 50),
                "El mismo formato que el contador de la tabla");
    }

    @Test
    void conMenosDe24HorasVaEnHorasYMinutos() {
        assertEquals("faltan 23\u00A0h\u00A059\u00A0min", servicio.textoRestante(1439));
        assertEquals("faltan 5\u00A0h\u00A012\u00A0min", servicio.textoRestante(5 * 60 + 12));
        assertEquals("faltan 1\u00A0h", servicio.textoRestante(60), "60 min exactos: una hora");
    }

    @Test
    void conMenosDeUnaHoraSoloMinutos() {
        assertEquals("faltan 59\u00A0min", servicio.textoRestante(59));
        assertEquals("faltan 1\u00A0min", servicio.textoRestante(1));
    }

    @Test
    void losBotonesDicenSobreQueDeseoActuanYRecortanLosNombresLargos() {
        assertEquals("Lo compré: Teclado mecánico", servicio.textoComprado("Teclado mecánico"));
        assertEquals("Descartar: Teclado mecánico · +13\u00A0h\u00A044\u00A0min", servicio.textoDescartar("Teclado mecánico", 824));
        assertEquals("Lo compré", servicio.textoComprado(null));
        assertEquals("Descartar", servicio.textoDescartar(null, 0));
        String largo = servicio.recortar("Auriculares inalámbricos con cancelación de ruido");
        assertTrue(largo.endsWith("…") && largo.length() <= DeseosService.MAX_NOMBRE_BOTON, largo);
    }

    @Test
    void laNotaDeLaPausaSaleEnteraSoloLaPrimeraVez() {
        assertTrue(servicio.mostrarNotaPausa(null));
        assertFalse(servicio.mostrarNotaPausa("2026-11-28"));
    }

    @Test
    void elDistintivoDelMenuDiceCuantosDeseosEstanListosEnSingularOPlural() {
        assertNull(servicio.textoDistintivo(0), "Sin deseos listos no hay distintivo");
        assertEquals("1 listo", servicio.textoDistintivo(1));
        assertEquals("2 listos", servicio.textoDistintivo(2));
    }

    @Test
    void laAyudaDelDistintivoDiceCuantosDeseosEstanListosParaDecidir() {
        assertNull(servicio.ayudaDistintivo(0), "Sin deseos listos, sin ayuda");
        assertEquals("1 deseo listo para decidir", servicio.ayudaDistintivo(1));
        assertEquals("3 deseos listos para decidir", servicio.ayudaDistintivo(3));
    }

    @Test
    void elAvisoDeDeseosListosNombraCuantosYVaEnSingularOEnPlural() {
        Random azar = new Random(11);
        assertNull(servicio.avisoListos(0, azar));
        for (int i = 0; i < 100; i++) {
            DeseosService.Aviso uno = servicio.avisoListos(1, azar);
            String frase = uno.titulo() + " " + uno.detalle();
            String minusculas = frase.replace('\u00A0', ' ').toLowerCase();    // sin el espacio que no parte
            assertTrue(minusculas.contains("un deseo") || minusculas.contains("el deseo") || minusculas.contains("tu deseo")
                    || minusculas.contains("este deseo"), "En singular: " + frase);
            assertFalse(frase.contains("deseos"), "Nada en plural con un solo deseo: " + frase);
            DeseosService.Aviso tres = servicio.avisoListos(3, azar);
            assertTrue((tres.titulo() + " " + tres.detalle()).replace('\u00A0', ' ').contains("3 deseos"), "Dice cuántos: " + tres);
        }
    }

    @Test
    void elAvisoPoneEnNegritaLaPrimeraFraseYElRestoDebajo() {
        assertEquals(new DeseosService.Aviso("Un deseo te espera.", "Puede que ya no te parezca tan urgente."),
                DeseosService.dividir("Un deseo te espera. Puede que ya no te parezca tan urgente."));
        assertEquals(new DeseosService.Aviso("¿Te acuerdas del deseo que guardaste?", "Ya puedes decidir."),
                DeseosService.dividir("¿Te acuerdas del deseo que guardaste? Ya puedes decidir."));
        assertEquals(new DeseosService.Aviso("Ha llegado el momento: comprar o descartar.", ""),
                DeseosService.dividir("Ha llegado el momento: comprar o descartar."));
    }

    @Test
    void soloSeAvisaCuandoHayMasListosQueLaUltimaVez() {
        assertTrue(servicio.hayQueAvisar(1, 0));      // el primero
        assertFalse(servicio.hayQueAvisar(2, 2));     // los mismos: no se repite cada minuto
        assertTrue(servicio.hayQueAvisar(3, 2));      // uno nuevo
        assertFalse(servicio.hayQueAvisar(1, 2));     // ha decidido sobre alguno
    }

    @Test
    void cadaDeseoListoSeNotificaUnaSolaVez() {
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 27, 12, 0);
        Compra listo = deseoCreado(1, ahora.minusHours(HORAS_PAUSA));
        Compra enPausa = deseoCreado(2, ahora.minusHours(HORAS_PAUSA - 1));
        Set<Integer> notificados = new HashSet<>();

        List<Compra> primera = servicio.sinNotificar(List.of(listo, enPausa), notificados, ahora);
        assertEquals(List.of(listo), primera, "Solo el que ha terminado la pausa");
        notificados.add(listo.getId());
        assertTrue(servicio.sinNotificar(List.of(listo, enPausa), notificados, ahora).isEmpty(), "No se repite");
        assertEquals(List.of(enPausa), servicio.sinNotificar(List.of(listo, enPausa), notificados, ahora.plusHours(1)),
                "El otro, cuando termina su pausa");
    }

    // Los deseos ya notificados se guardan con una clave propia de cada base de datos: los id se repiten
    // entre bases (todas empiezan en 1) y una demo no debe marcar como avisado un deseo de la base real
    @Test
    void laClaveDeLosNotificadosDependeDeLaBaseDeDatos() {
        String real = servicio.claveNotificados("D:/datos/ana/.timpact/timpact.db");
        String demo = servicio.claveNotificados("C:/pruebas/notificaciones/timpact.db");
        assertTrue(real.startsWith(DeseosService.CLAVE_NOTIFICADOS), real);
        assertEquals(DeseosService.CLAVE_NOTIFICADOS.length() + 8, real.length(), "Un resumen corto de 8 cifras");
        assertNotEquals(real, demo, "Otra carpeta, otra clave");
        assertEquals(real, servicio.claveNotificados("D:/datos/ana/.timpact/timpact.db"), "Siempre la misma para la misma base");
        assertEquals(demo, servicio.claveNotificados("c:/Pruebas/Notificaciones/./timpact.db"),
                "En Windows da igual cómo se escriba la misma ruta");
    }

    @Test
    void losNotificadosSeGuardanSoloMientrasSiguenSiendoDeseos() {
        Compra uno = deseoCreado(3, AHORA), dos = deseoCreado(7, AHORA);
        assertEquals(Set.of(3, 7, 12), servicio.leerNotificados("3,7,12"));
        assertTrue(servicio.leerNotificados(null).isEmpty());
        assertTrue(servicio.leerNotificados("").isEmpty());
        assertEquals(Set.of(3), servicio.leerNotificados("3,x,"), "Un valor raro se ignora");
        // el 12 ya no es un deseo (se compró o se descartó): se olvida
        assertEquals("3,7", servicio.guardarNotificados(new HashSet<>(Set.of(3, 7, 12)), List.of(uno, dos)));
    }

    // Al abrir la app con varios deseos listos sin avisar: UNA notificación, no una por deseo
    @Test
    void conVariosListosLaNotificacionVaAgrupada() {
        assertNull(servicio.textoNotificacionNuevos(List.of()));
        Compra uno = deseoCreado(1, AHORA);
        uno.setNombre("Auriculares");
        assertEquals(servicio.textoNotificacion("Auriculares"), servicio.textoNotificacionNuevos(List.of(uno)));
        assertEquals("3 deseos han terminado su pausa. Cuando quieras, decide con calma qué haces con ellos.",
                servicio.textoNotificacionNuevos(List.of(uno, deseoCreado(2, AHORA), deseoCreado(3, AHORA))));
    }

    @Test
    void laNotificacionPreguntaSiLoSiguesQueriendo() {
        assertEquals("«Auriculares» ha terminado su pausa. ¿Lo sigues queriendo?",
                servicio.textoNotificacion("Auriculares"));
    }

    @Test
    void elProgresoDeLaPausaVaDelMinimoAUno() {
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 27, 12, 0);
        // recién añadido: el 4 %, para que la barra se vea desde el primer momento
        assertEquals(DeseosService.PROGRESO_MINIMO_PAUSA, servicio.progresoPausa(ahora, ahora), 1e-9);
        assertEquals(DeseosService.PROGRESO_MINIMO_PAUSA, servicio.progresoPausa(ahora.minusHours(1), ahora), 1e-9);
        assertEquals(0.5, servicio.progresoPausa(ahora.minusHours(HORAS_PAUSA / 2), ahora), 1e-9);
        assertEquals(1.0, servicio.progresoPausa(ahora.minusHours(HORAS_PAUSA + 5), ahora), 1e-9);
    }

    @Test
    void laFraseDeDescartadosSeRellenaYNuncaRepiteLaAnterior() {
        Compra ultimo = new Compra("Teclado mecánico", 119, LocalDate.now(), EstadoCompra.DESCARTADA, 8.66, 824, null, 1, 1);
        Random azar = new Random(3);
        String anterior = servicio.fraseDescartados(ultimo, 1700, PERFIL, azar);
        for (int i = 0; i < 300; i++) {
            String frase = servicio.fraseDescartados(ultimo, 1700, PERFIL, azar);
            assertFalse(frase.contains("{") || frase.contains("}"), "Quedan huecos: " + frase);
            assertNotEquals(anterior, frase, "La misma frase dos veces seguidas");
            anterior = frase;
        }
    }

    @Test
    void conMenosDeTreintaMinutosRecuperadosNoSeUsanFrasesConEquivalencia() {
        Compra ultimo = new Compra("Café", 2, LocalDate.now(), EstadoCompra.DESCARTADA, 8.66, 14, null, 1, 1);
        Random azar = new Random(5);
        for (int i = 0; i < 100; i++) {
            String frase = servicio.fraseDescartados(ultimo, 14, PERFIL, azar);
            assertFalse(frase.contains("{") || frase.contains("}"), frase);
            assertFalse(frase.contains(".."), "Una frase corta no puede acabar dentro de otra: " + frase);
        }
    }

    private static Compra deseoCreado(int id, LocalDateTime creadoEn) {
        Compra d = new Compra("Deseo " + id, 10, creadoEn.toLocalDate(), EstadoCompra.DESEADA, 8.66, 69, null, 1, 1);
        d.setId(id);
        d.setCreadoEn(creadoEn);
        return d;
    }

    // Las frases de deseos listos (aviso.listo.N y aviso.listos.N) dicen la pausa con palabras: «72 horas»,
    // «tres días». Si cambia HORAS_PAUSA, esta prueba falla para que se cambien también esas frases.
    @Test
    void lasFrasesDeDeseosListosDicenLaMismaPausaQueLaConstante() {
        ResourceBundle textos = ResourceBundle.getBundle(Repertorio.MENSAJES, Locale.ROOT);
        long conLaPausa = textos.keySet().stream().filter(k -> k.startsWith("aviso.listo"))
                .map(textos::getString).filter(f -> f.contains("72 horas") || f.contains("tres días")).count();
        assertTrue(conLaPausa > 0, "Hay frases que dicen la pausa con palabras");
        assertEquals(72, HORAS_PAUSA, "Las frases aviso.listo(s).N dicen «72 horas» y «tres días»: cámbialas también");
    }
}
