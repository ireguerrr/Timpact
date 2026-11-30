package com.timpact.services;

import com.timpact.services.VentanaService.Zona;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// Pruebas de las reglas para recuperar el tamaño y la posición de la ventana.
class VentanaServiceTest {

    private final VentanaService servicio = new VentanaService();
    private final Zona pantalla = new Zona(0, 0, 1920, 1040);                 // 1920 x 1080 sin la barra de tareas
    private final Zona segunda = new Zona(1920, 0, 1280, 680);                 // un portátil a la derecha

    @Test
    void sinNadaGuardadoNoHayZona() {
        assertNull(servicio.zonaValida(null, List.of(pantalla), 1000, 560));
    }

    @Test
    void siSeVeBienSeUsaTalCual() {
        Zona guardada = new Zona(100, 80, 1200, 800);
        assertEquals(guardada, servicio.zonaValida(guardada, List.of(pantalla), 1000, 560));
    }

    @Test
    void siEstabaEnUnMonitorQueYaNoEstaSeAbreConElTamanoPorDefecto() {
        Zona enLaSegunda = new Zona(2000, 50, 1100, 600);
        assertEquals(enLaSegunda, servicio.zonaValida(enLaSegunda, List.of(pantalla, segunda), 1000, 560));
        assertNull(servicio.zonaValida(enLaSegunda, List.of(pantalla), 1000, 560), "Sin la segunda pantalla, no se vería");
    }

    @Test
    void siEsMasGrandeQueLaPantallaSeAjustaAElla() {
        // guardada en un monitor grande; ahora solo hay uno de 1366 x 728 útiles
        Zona guardada = new Zona(0, 0, 1800, 1000);
        Zona ajustada = servicio.zonaValida(guardada, List.of(new Zona(0, 0, 1366, 728)), 1000, 560);
        assertEquals(new Zona(0, 0, 1366, 728), ajustada);
    }

    @Test
    void nuncaMasPequenaQueElMinimo() {
        Zona guardada = new Zona(50, 50, 400, 300);
        assertEquals(new Zona(50, 50, 1000, 560), servicio.zonaValida(guardada, List.of(pantalla), 1000, 560));
    }

    @Test
    void laBarraDeTituloQuedaSiempreDentroParaPoderMoverla() {
        Zona medioFuera = new Zona(1700, 100, 1200, 700);       // 220 px visibles a la derecha
        Zona ajustada = servicio.zonaValida(medioFuera, List.of(pantalla), 1000, 560);
        assertEquals(new Zona(720, 100, 1200, 700), ajustada, "Se mete entera en la pantalla");
        assertNull(servicio.zonaValida(new Zona(1850, 100, 1200, 700), List.of(pantalla), 1000, 560),
                "Con solo 70 px visibles no se puede agarrar: tamaño por defecto");
        assertNull(servicio.zonaValida(new Zona(100, -400, 1200, 700), List.of(pantalla), 1000, 560),
                "La barra de título por encima de la pantalla: tamaño por defecto");
    }
}
