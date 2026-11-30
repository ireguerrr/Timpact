package com.timpact.util;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Pruebas del CSV exportado
class ExportadorCsvTest {

    @TempDir
    Path carpeta;

    @Test
    void escribeCabeceraYUnaFilaPorCompra() throws Exception {
        Compra c = new Compra("Auriculares", 89.99, LocalDate.of(2026, 9, 3), EstadoCompra.COMPRADA,
                8.66, 623, "Para el gimnasio", 2, 1);
        c.setNombreCategoria("Tecnología");
        c.setNombreMotivo("Me apetece");
        File destino = carpeta.resolve("compras.csv").toFile();

        ExportadorCsv.exportar(List.of(c), destino);

        List<String> lineas = Files.readAllLines(destino.toPath(), StandardCharsets.UTF_8);
        assertEquals(2, lineas.size());
        assertEquals("\uFEFF" + ExportadorCsv.CABECERA, lineas.get(0));   // con la marca BOM para Excel
        assertEquals("Auriculares;Tecnología;03/09/2026;89,99;623;10\u00A0h\u00A023\u00A0min;Para el gimnasio;Me apetece", lineas.get(1));
    }

    @Test
    void unMotivoPropioSeExportaPorSuNombreYSinMotivoQuedaVacio() throws Exception {
        Compra c = new Compra("Esterilla", 25, LocalDate.of(2026, 9, 3), EstadoCompra.COMPRADA, 8.66, 173, null, 1, 1);
        c.setNombreCategoria("Ocio");
        c.setNombreMotivo("Yoga");
        Compra sin = new Compra("Pan", 2, LocalDate.of(2026, 9, 3), EstadoCompra.COMPRADA, 8.66, 14, null, 4, 1);
        sin.setNombreCategoria("Alimentación");
        File destino = carpeta.resolve("otro.csv").toFile();

        ExportadorCsv.exportar(List.of(c, sin), destino);

        List<String> lineas = Files.readAllLines(destino.toPath(), StandardCharsets.UTF_8);
        assertEquals("Esterilla;Ocio;03/09/2026;25;173;2\u00A0h\u00A053\u00A0min;;Yoga", lineas.get(1));
        assertEquals("Pan;Alimentación;03/09/2026;2;14;14\u00A0min;;", lineas.get(2));
    }

    @Test
    void protegeLosTextosConPuntoYComaOComillas() {
        assertEquals("Normal", ExportadorCsv.campo("Normal"));
        assertEquals("\"Pan; leche\"", ExportadorCsv.campo("Pan; leche"));
        assertEquals("\"Monitor 27\"\"\"", ExportadorCsv.campo("Monitor 27\""));   // la comilla se duplica
        assertEquals("", ExportadorCsv.campo(null));
    }
}
