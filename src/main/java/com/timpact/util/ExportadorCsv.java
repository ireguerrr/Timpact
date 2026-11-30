package com.timpact.util;

import com.timpact.model.Compra;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Exporta una lista de compras a un archivo CSV que Excel abre directamente.
 * Usa «;» como separador y coma decimal, que es lo que espera Excel en español.
 *
 * @author Irene Guerrero Recio
 */
public class ExportadorCsv {

    static final String CABECERA = "producto;categoria;fecha;precio;minutos_trabajo;tiempo;notas;motivo";

    /** Escribe las compras en el archivo destino (UTF-8 con BOM, una fila por compra). */
    public static void exportar(List<Compra> compras, File destino) throws IOException {
        try (PrintWriter pw = new PrintWriter(destino, StandardCharsets.UTF_8)) {
            pw.print('\uFEFF');             // marca BOM: para que Excel lea bien las tildes
            pw.println(CABECERA);
            for (Compra compra : compras) {
                pw.println(campo(compra.getNombre()) + ";" + campo(compra.getNombreCategoria()) + ";"
                        + Formato.fecha(compra.getFecha()) + ";" + Formato.numero(compra.getPrecio()) + ";"
                        + compra.getMinutosTrabajo() + ";" + Formato.tiempo(compra.getMinutosTrabajo()) + ";" + campo(compra.getNotas()) + ";"
                        + campo(compra.getNombreMotivo()));
            }
            // PrintWriter no lanza excepciones al escribir: hay que preguntarle si algo ha fallado
            if (pw.checkError()) {
                throw new IOException("No se ha podido escribir el archivo completo");
            }
        }
    }

    // Si un texto lleva ;, comillas o un salto de línea, se rodea de comillas para no romper las columnas
    // (y las comillas de dentro se duplican, como manda el formato CSV)
    static String campo(String texto) {
        if (texto == null) return "";
        if (texto.contains(";") || texto.contains("\"") || texto.contains("\n") || texto.contains("\r")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}
