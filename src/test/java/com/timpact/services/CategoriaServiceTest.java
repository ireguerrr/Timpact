package com.timpact.services;

import com.timpact.model.Categoria;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// La categoría que proponen los desplegables: la que ya estaba elegida o la última usada en la sesión; si
// no, «Otros»; si tampoco hay «Otros», la primera. Nunca «Añadir nueva…».
class CategoriaServiceTest {

    private final CategoriaService servicio = new CategoriaService();
    private final List<Categoria> categorias = List.of(new Categoria(4, "Alimentación"), new Categoria(1, "Ocio"),
            new Categoria(6, "Otros"), new Categoria(-1, "Añadir nueva…"));

    @Test
    void laPreferidaSiSigueExistiendo() {
        assertEquals(1, servicio.porDefecto(categorias, 1));
    }

    @Test
    void sinPreferidaOSiYaNoExisteOtros() {
        assertEquals(6, servicio.porDefecto(categorias, null));
        assertEquals(6, servicio.porDefecto(categorias, 99), "La última usada se ha borrado");
        assertEquals(6, servicio.porDefecto(categorias, -1), "«Añadir nueva…» no es una categoría");
    }

    @Test
    void sinOtrosLaPrimeraYSinCategoriasNinguna() {
        assertEquals(4, servicio.porDefecto(List.of(new Categoria(4, "Alimentación"), new Categoria(1, "Ocio")), null));
        assertNull(servicio.porDefecto(List.of(), null));
    }
}
