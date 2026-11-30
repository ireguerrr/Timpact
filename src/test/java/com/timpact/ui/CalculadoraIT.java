package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba de interfaz: Calculadora (con un perfil de 8,66 €/h ya guardado).
class CalculadoraIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        crearPerfil();                        // con perfil, la aplicación abre la Calculadora
    }

    @Test
    void conPerfilYSinDeseosListosSeAbreLaCalculadoraSinAviso() {
        assertTrue(visible("txtProducto"), "Con perfil, debería abrirse la Calculadora");
        assertFalse(visible("avisoDeseos"), "Sin deseos listos no hay aviso");
    }

    @Test
    void ochentaYNueveConNoventaYNueveSonDiezHorasYVeintitresMinutos() {
        escribirEn("txtProducto", "Auriculares");
        escribirEn("txtPrecio", "89,99");
        clickOn("Calcular");

        // 89,99 / 8,66 x 60 = 623 min: la cifra grande, en horas; junto a la equivalencia, los días
        assertTrue(visible("panelResultado"), "Debería verse el resultado");
        assertEquals("10\u00A0h\u00A023\u00A0min", texto("lblTiempo"));
        assertEquals("≈ 1,3 días de trabajo", texto("lblDias"));      // 623 / 480 = 1,30
    }

    @Test
    void siCuestaMenosDeUnaJornadaLaEquivalenciaVaEnHorasYNuncaEnCero() {
        escribirEn("txtProducto", "Libro");
        escribirEn("txtPrecio", "20");
        clickOn("Calcular");

        // 20 / 8,66 x 60 = 139 min: menos de una jornada, así que en horas, nunca «≈ 0 días»
        assertTrue(texto("lblTiempo").matches("\\d+\u00A0h\u00A0\\d+\u00A0min"), "Menos de 8\u00A0h: en horas y minutos");
        assertEquals("≈ 2,3 horas de trabajo", texto("lblDias"));
    }

    @Test
    void siCuestaMenosDeUnaHoraLoDiceConPalabras() {
        escribirEn("txtProducto", "Café");
        escribirEn("txtPrecio", "3");
        clickOn("Calcular");

        assertEquals("21\u00A0min", texto("lblTiempo"));                 // 3 / 8,66 x 60 = 20,8
        assertEquals("Menos de 1 hora de trabajo", texto("lblDias"));
    }

    @Test
    void precioCeroMuestraElErrorJuntoAlCampo() {
        escribirEn("txtProducto", "Chicle");
        escribirEn("txtPrecio", "0");
        clickOn("Calcular");

        assertTrue(visible("lblErrorPrecio"), "El error debería verse debajo del precio");
        assertEquals("El precio debe estar entre 0,01\u00A0€ y 100.000.000\u00A0€.", texto("lblErrorPrecio"),
                "Debería explicar los dos límites (RN-05)");
        assertTrue(lookup("#txtPrecio").queryAs(TextField.class).getStyleClass().contains("con-error"),
                   "El campo del precio debería marcarse en rojo");
        assertFalse(visible("panelResultado"), "Con el precio mal no se calcula nada");
        assertFalse(visible("lblErrorProducto"), "El producto está bien: sin error");
    }

    @Test
    void aLaListaDeDeseosGuardaElDeseo() throws Exception {
        escribirEn("txtProducto", "Auriculares");
        escribirEn("txtPrecio", "89,99");
        clickOn("Calcular");
        desplazarHasta("btnDesear");          // a 1366 × 768 la pausa de reflexión queda debajo del resultado
        clickOn("#btnDesear");

        // Aviso en pantalla y deseo guardado en la base de datos, con sus minutos
        assertTrue(visible("avisoTexto"), "El aviso se ve arriba, en la zona de aviso");
        assertTrue(texto("avisoTexto").contains("lista de deseos"));
        assertTrue(lookup("#zonaAviso").query().getStyleClass().contains("aviso-exito"), "Aviso de éxito (verde)");
        List<Compra> deseos = compraDAO.buscar("", 0, EstadoCompra.DESEADA);
        assertEquals(1, deseos.size());
        assertEquals("Auriculares", deseos.get(0).getNombre());
        assertEquals(623, deseos.get(0).getMinutosTrabajo());
        assertTrue(compraDAO.buscar("", 0, EstadoCompra.COMPRADA).isEmpty(), "No es una compra");
    }

    @Test
    void elMotivoElegidoSeGuardaConElDeseoYSePuedeDesmarcar() throws Exception {
        escribirEn("txtProducto", "Auriculares");
        escribirEn("txtPrecio", "89,99");
        clickOn("Calcular");
        desplazarHasta("btnDesear");
        ToggleButton meApetece = lookup("#motivo2").queryAs(ToggleButton.class);
        assertEquals("Me apetece", meApetece.getText());
        clickOn(meApetece);
        clickOn(meApetece);
        assertFalse(meApetece.isSelected(), "Pulsarla otra vez la desmarca");
        clickOn("#motivo4");
        clickOn("#motivo2");
        assertFalse(lookup("#motivo4").queryAs(ToggleButton.class).isSelected(), "Solo se elige uno");
        clickOn("#btnDesear");

        List<Compra> deseos = compraDAO.buscar("", 0, EstadoCompra.DESEADA);
        assertEquals("Me apetece", deseos.get(0).getNombreMotivo());
    }

    @Test
    void conNuevaSeCreaUnMotivoQueQuedaElegidoYSeGuardaConLaCompra() throws Exception {
        escribirEn("txtProducto", "Esterilla");
        escribirEn("txtPrecio", "25");
        clickOn("Calcular");
        desplazarHasta("btnComprar");
        clickOn("#btnNuevoMotivo");

        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        assertEquals("Nuevo motivo", dialogo.getHeaderText());
        TextField nombre = from(dialogo).lookup(".text-field").queryAs(TextField.class);
        clickOn(nombre).write("Yoga");
        clickOn(from(dialogo).lookup((Button b) -> "Crear".equals(b.getText())).queryAs(Button.class));

        ToggleButton yoga = lookup((ToggleButton b) -> "Yoga".equals(b.getText())).queryAs(ToggleButton.class);
        assertTrue(yoga.isSelected(), "El motivo nuevo queda elegido");
        desplazarHasta("btnComprar");
        clickOn("#btnComprar");
        assertEquals("Yoga", compraDAO.buscar("", 0, EstadoCompra.COMPRADA).get(0).getNombreMotivo());
    }

    @Test
    void alDescartarElMotivoSeOlvida() throws Exception {
        escribirEn("txtProducto", "Chaqueta");
        escribirEn("txtPrecio", "60");
        clickOn("Calcular");
        desplazarHasta("btnDescartar");
        clickOn("#motivo5");
        clickOn("#btnDescartar");
        assertNull(compraDAO.buscar("", 0, EstadoCompra.DESCARTADA).get(0).getIdMotivo());
    }

    @Test
    void elCalculoSigueAhiAlVolverDeOtraPantallaYSeRehaceConElPerfilNuevo() throws Exception {
        escribirEn("txtProducto", "Auriculares");
        escribirEn("txtPrecio", "89,99");
        clickOn("Calcular");
        desplazarHasta("btnDesear");
        clickOn("#motivo2");

        irA("btnCompras");
        irA("btnCalculadora");
        assertEquals("Auriculares", lookup("#txtProducto").queryAs(TextField.class).getText());
        assertEquals("89,99", lookup("#txtPrecio").queryAs(TextField.class).getText());
        assertTrue(visible("panelResultado"), "El resultado sigue ahí");
        assertEquals("10\u00A0h\u00A023\u00A0min", texto("lblTiempo"));
        assertTrue(lookup("#motivo2").queryAs(ToggleButton.class).isSelected(), "Y el motivo también");

        // Con el doble de ingresos la hora vale el doble: al volver sale la mitad de tiempo
        com.timpact.model.PerfilLaboral perfil = perfilDAO.obtener();
        perfil.setIngresoMensual(3000);
        perfilDAO.guardar(perfil);
        irA("btnCompras");
        irA("btnCalculadora");
        assertEquals("5\u00A0h\u00A012\u00A0min", texto("lblTiempo"), "Se recalcula con el perfil de ahora");
    }

    @Test
    void alDecidirLaCalculadoraEmpiezaDeCeroAlVolver() throws Exception {
        escribirEn("txtProducto", "Libro");
        escribirEn("txtPrecio", "20");
        clickOn("Calcular");
        desplazarHasta("btnComprar");
        clickOn("#btnComprar");

        irA("btnCompras");
        irA("btnCalculadora");
        assertEquals("", lookup("#txtProducto").queryAs(TextField.class).getText());
        assertFalse(visible("panelResultado"));
    }
}
