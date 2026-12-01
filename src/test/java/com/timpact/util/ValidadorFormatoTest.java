package com.timpact.util;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas de las utilidades que usan todas las pantallas:
// Validador (comprueba lo que escribe el usuario) y Formato (textos de pantalla).
class ValidadorFormatoTest {

    @Test
    void formateaMinutosEnHorasYMinutos() {
        assertEquals("10\u00A0h\u00A023\u00A0min", Formato.tiempo(623));
        assertEquals("45\u00A0min", Formato.tiempo(45));
        assertEquals("10\u00A0h", Formato.tiempo(600));
        assertEquals("0\u00A0min", Formato.tiempo(0));
    }

    @Test
    void formateaEurosConComaDecimal() {
        assertEquals("89,99\u00A0€", Formato.euros(89.99));
    }

    @Test
    void escribeYLeeFechasEnFormatoEspanol() {
        LocalDate f = LocalDate.of(2026, 9, 3);
        assertEquals("03/09/2026", Formato.fecha(f));
        assertEquals(f, Formato.leerFecha(" 03/09/2026 "));
        assertNull(Formato.leerFecha("32/13/2026"));       // mal escrita
        assertNull(Formato.leerFecha(""));
    }

    @Test
    void aceptaPrecioConComaOConPunto() {
        assertEquals(89.99, Validador.precio("89,99"), 0.001);
        assertEquals(89.99, Validador.precio("89.99"), 0.001);
    }

    @Test
    void rechazaPrecioVacioTextoOFueraDeRango() {
        IllegalArgumentException vacio = assertThrows(IllegalArgumentException.class,
                () -> Validador.precio(""));
        assertTrue(vacio.getMessage().contains("Completa"));

        IllegalArgumentException texto = assertThrows(IllegalArgumentException.class,
                () -> Validador.precio("abc"));
        assertTrue(texto.getMessage().contains("con números, sin puntos de miles"));

        IllegalArgumentException cero = assertThrows(IllegalArgumentException.class, () -> Validador.precio("0"));
        assertEquals("El precio debe estar entre 0,01\u00A0€ y 100.000.000\u00A0€.", cero.getMessage());
    }

    @Test
    void rechazaTextosQueJavaConvertiriaEnNumero() {
        // Double.parseDouble sí acepta estos textos, pero no son precios válidos
        for (String raro : new String[] {"NaN", "Infinity", "1e3", "5d", "5f", "-3", "1.000,50", "89,999", "1.500"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> Validador.precio(raro), "Debería rechazar: " + raro);
        }
    }

    @Test
    void unValorPorDebajoDelMinimoSeRechaza() {
        assertThrows(IllegalArgumentException.class,
                () -> Validador.decimal("0", "Horas por semana", Validador.HORAS_MIN, Validador.HORAS_SEMANA_MAX));
        assertEquals(1, Validador.decimal("1", "Horas por semana", Validador.HORAS_MIN, Validador.HORAS_SEMANA_MAX), 0.001);
    }

    @Test
    void unValorPorEncimaDelMaximoSeRechaza() {
        assertThrows(IllegalArgumentException.class,
                () -> Validador.decimal("200", "Horas por semana", 1, Validador.HORAS_SEMANA_MAX));   // más de 168
        assertEquals(40, Validador.decimal("40", "Horas por semana", 1, Validador.HORAS_SEMANA_MAX), 0.001);
    }

    @Test
    void aceptaUnoODosDecimales() {
        assertEquals(7.5, Validador.decimal("7,5", "Horas por día", 1, 24), 0.001);
        assertEquals(1500, Validador.decimal("1500", "Ingreso", 1, Validador.INGRESO_MAX), 0.001);
    }

    @Test
    void textoObligatorioYConLongitudMaxima() {
        assertEquals("Auriculares", Validador.texto("  Auriculares  ", "Producto", 60));   // quita espacios
        assertThrows(IllegalArgumentException.class, () -> Validador.texto("   ", "Producto", 60));
        assertThrows(IllegalArgumentException.class, () -> Validador.texto("a".repeat(61), "Producto", 60));
    }

    // RN-05: el precio llega hasta 100 millones, con 2 decimales
    @Test
    void elPrecioSeAceptaHastaCienMillonesConComaOPunto() {
        assertEquals(0.01, Validador.precio("0,01"), 0.0001);
        assertEquals(1_000_000.01, Validador.precio("1000000,01"), 0.0001);
        assertEquals(99_999_999.99, Validador.precio("99999999,99"), 0.0001);
        assertEquals(99_999_999.99, Validador.precio("99999999.99"), 0.0001);
        assertEquals(100_000_000, Validador.precio("100000000"), 0.0001);
        assertEquals(Validador.PRECIO_MAXIMO, Validador.precio("100000000,00"), 0.0001);
    }

    @Test
    void fueraDeLosLimitesElMensajeDiceLosDosConSusEuros() {
        for (String fuera : new String[] {"0,00", "0", "100000000,01", "250000000"}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Validador.precio(fuera), fuera);
            assertEquals("El precio debe estar entre 0,01\u00A0€ y 100.000.000\u00A0€.", e.getMessage());
        }
    }

    // Los mensajes de error son frases: todos acaban en punto, como el resto de avisos de la app
    @Test
    void todosLosMensajesDeErrorAcabanEnPunto() {
        java.util.List<org.junit.jupiter.api.function.Executable> casos = java.util.List.of(
                () -> Validador.texto("  ", "Producto", 60),
                () -> Validador.texto("a".repeat(61), "Producto", 60),
                () -> Validador.textoOpcional("a".repeat(201), "Notas", 200),
                () -> Validador.precio(""),
                () -> Validador.precio("abc"),
                () -> Validador.precio("-5"),
                () -> Validador.precio("100000000,01"),
                () -> Validador.precio("1.500,00"),
                () -> Validador.decimal("0", "Ingreso mensual", 1, 1_000_000));
        for (org.junit.jupiter.api.function.Executable caso : casos) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, caso);
            assertTrue(e.getMessage().endsWith("."), "Sin punto final: " + e.getMessage());
        }
    }

    @Test
    void unPrecioPegadoConPuntosDeMilesSeExplicaConUnEjemplo() {
        for (String conPuntos : new String[] {"1.500.000,50", "2.000", "12.345.678,90"}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Validador.precio(conPuntos));
            assertEquals("Escribe el precio sin puntos de miles, por ejemplo 1500000,50.", e.getMessage());
        }
    }

    @Test
    void conCifrasDeNueveDigitosNoSePierdenLosCentimos() {
        // con double hay unas 15 cifras exactas: 99.999.999,99 tiene 10, así que los céntimos no se pierden
        assertEquals("1.234.567,89\u00A0€", Formato.euros(Validador.precio("1234567,89")));
        assertEquals("99.999.999,99\u00A0€", Formato.euros(Validador.precio("99999999,99")));
        assertEquals("100.000.000,00\u00A0€", Formato.euros(Validador.PRECIO_MAXIMO));
        assertEquals("0,01\u00A0€", Formato.importe(Validador.PRECIO_MINIMO));
        assertEquals("100.000.000\u00A0€", Formato.importe(Validador.PRECIO_MAXIMO));
    }
    
    @Test
    void preparaElTextoParaBuscarSinTildesNiMayusculas() {
        assertEquals("lampara", Formato.paraBuscar("  Lámpara "));
        assertEquals("pinguino", Formato.paraBuscar("PINGÜINO"));
        assertEquals("año", Formato.paraBuscar("AÑO"));
        assertEquals("", Formato.paraBuscar(null));
    }
}
