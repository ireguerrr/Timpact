package com.timpact.util;

import com.timpact.model.PerfilLaboral;
import java.util.prefs.Preferences;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// Los hitos se recuerdan con Preferences (en un nodo de pruebas, nunca en el real): cada uno sale una vez.
class HitosTest {

    private static final String NODO = "/com/timpact/pruebas-hitos";
    private final PerfilLaboral perfil = new PerfilLaboral(1500, 40, 8);

    @BeforeEach
    void usarNodoDePruebas() {
        System.setProperty(Tema.PROPIEDAD_PREFERENCIAS, NODO);
    }

    @AfterEach
    void borrarNodo() throws Exception {
        Preferences.userRoot().node(NODO).removeNode();
        System.clearProperty(Tema.PROPIEDAD_PREFERENCIAS);
    }

    @Test
    void cadaHitoSaleUnaSolaVez() {
        assertNull(Hitos.nuevoHito(200, perfil));
        assertEquals("Has recuperado tu primera jornada entera de trabajo.", Hitos.nuevoHito(500, perfil));
        assertNull(Hitos.nuevoHito(600, perfil), "La jornada ya se ha celebrado");
        assertEquals("Has recuperado una semana entera de trabajo.", Hitos.nuevoHito(2500, perfil));
    }

    @Test
    void siSeAlcanzanVariosSaleElMayorYLosDemasYaNoSalen() {
        assertEquals("Has recuperado un mes entero de trabajo.", Hitos.nuevoHito(11000, perfil));
        assertNull(Hitos.nuevoHito(11000, perfil));
    }
}
