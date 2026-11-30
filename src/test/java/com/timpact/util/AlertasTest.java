package com.timpact.util;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas de los mensajes de error que ve el usuario
class AlertasTest {

    @Test
    void traduceLosErroresDeSQLiteAUnMensajeClaro() {
        String repetido = Alertas.mensajeAmable(new SQLException("[SQLITE_CONSTRAINT_UNIQUE] UNIQUE constraint failed"));
        assertTrue(repetido.contains("Ya existe"));
        String raro = Alertas.mensajeAmable(new SQLException("disk I/O error"));
        assertTrue(raro.contains("problema al acceder a tus datos"));
    }
}
