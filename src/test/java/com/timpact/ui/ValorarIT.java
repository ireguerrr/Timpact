package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// «¿Volverías a comprarlo?»: en Compras se pregunta por la compra sin valorar más antigua de entre
// 7 y 30 días, una sola a la vez.
class ValorarIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        comprar(perfil, "Hoy", LocalDate.now());                        // demasiado reciente
        comprar(perfil, "Zapatillas", LocalDate.now().minusDays(20));   // la más antigua dentro del plazo
        comprar(perfil, "Libro", LocalDate.now().minusDays(10));
        comprar(perfil, "Muy antigua", LocalDate.now().minusDays(45));  // ya no se pregunta
    }

    private void comprar(PerfilLaboral perfil, String nombre, LocalDate fecha) throws Exception {
        CalculadoraService calc = new CalculadoraService();
        double vh = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());
        compraDAO.insertar(new Compra(nombre, 30, fecha, EstadoCompra.COMPRADA, vh, calc.minutosDeTrabajo(30, vh),
                null, idCategoria("Ropa"), perfil.getId()));
    }

    private Compra leer(String nombre) throws Exception {
        return compraDAO.buscar(nombre, 0, EstadoCompra.COMPRADA).get(0);
    }

    @Test
    void responderSiGuardaLaValoracionYQuitaLaPregunta() throws Exception {
        irA("btnCompras");
        assertTrue(visible("cajaValorar"));
        assertEquals("¿Volverías a comprar «Zapatillas»?", texto("lblValorar"));

        clickOn("#btnVolveriaSi");

        assertEquals(Boolean.TRUE, leer("Zapatillas").getVolveria());
        assertFalse(visible("cajaValorar"), "Una sola pregunta a la vez");
        irA("btnCalculadora");
        irA("btnCompras");
        assertEquals("¿Volverías a comprar «Libro»?", texto("lblValorar"), "La siguiente, otro día o al volver");
    }

    @Test
    void responderNoTambienSeGuarda() throws Exception {
        irA("btnCompras");
        clickOn("#btnVolveriaNo");
        assertEquals(Boolean.FALSE, leer("Zapatillas").getVolveria());
    }

    @Test
    void ahoraNoLaOcultaHastaManana() throws Exception {
        irA("btnCompras");
        clickOn("#btnAhoraNo");
        assertFalse(visible("cajaValorar"));
        assertNull(leer("Zapatillas").getVolveria(), "Sin respuesta");
        irA("btnCalculadora");
        irA("btnCompras");
        assertFalse(visible("cajaValorar"), "Hoy ya no se vuelve a preguntar");
    }
}
