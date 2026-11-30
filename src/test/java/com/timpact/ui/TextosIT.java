package com.timpact.ui;

import com.timpact.util.EscalaTexto;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Textos de las cinco pantallas (con los datos de prueba): todos en tipo frase, sin palabras
// enteras en mayúsculas, y con la fuente de Windows (Segoe UI y su seminegrita real).
// También comprueba que las tres cifras de gasto de Compras caben a 40 px con valores largos.
class TextosIT extends PruebaInterfaz {

    private static final List<String> PANTALLAS =
            List.of("btnCalculadora", "btnCompras", "btnDeseos", "btnEstadisticas", "btnPerfil");
    // siglas que sí se escriben en mayúsculas
    private static final Set<String> SIGLAS = Set.of("CSV");
    private static final Pattern MAYUSCULAS = Pattern.compile("\\b\\p{Lu}{2,}\\b");

    @Override
    protected void prepararDatos() throws Exception {
        new DatosDePrueba().cargar();
    }

    @Test
    void ningunTextoTienePalabrasEnterasEnMayusculas() {
        List<String> gritos = new ArrayList<>();
        for (String pantalla : PANTALLAS) {
            irA(pantalla);
            if (pantalla.equals("btnCalculadora")) {
                escribirEn("txtProducto", "Auriculares");
                escribirEn("txtPrecio", "89,99");
                clickOn("Calcular");
            }
            recorrer(lookup("#contenido").query().getScene().getRoot(), pantalla, gritos);
        }
        assertTrue(gritos.isEmpty(), "Textos con palabras en mayúsculas: " + gritos);
    }

    @Test
    void laFuenteEsSegoeUIYLaSeminegritaEsLaReal() {
        Label titulo = lookup(".titulo-pagina").queryAs(Label.class);
        assertEquals("Segoe UI Semibold", titulo.getFont().getName(), "Los títulos, en la seminegrita de Segoe UI");
        Label texto = lookup(".subtitulo").queryAs(Label.class);
        assertEquals("Segoe UI", texto.getFont().getFamily(), "El texto, en Segoe UI");
        assertTrue(Font.getFamilies().contains("Segoe UI Semibold"));
    }

    @Test
    void lasCuatroCifrasDeComprasMidenLoMismoYCabenConValoresLargos() {
        irA("btnCompras");
        interact(() -> {
            lookup("#lblNumCompras").queryAs(Label.class).setText("1250");
            lookup("#lblHorasTotal").queryAs(Label.class).setText("2077\u00A0h\u00A047\u00A0min");
            lookup("#lblEurosTotal").queryAs(Label.class).setText("12345,67\u00A0€");
            lookup("#lblHorasMes").queryAs(Label.class).setText("692\u00A0h\u00A050\u00A0min");
        });
        WaitForAsyncUtils.waitForFxEvents();
        for (String id : List.of("lblNumCompras", "lblHorasTotal", "lblEurosTotal", "lblHorasMes")) {
            Label l = lookup("#" + id).queryAs(Label.class);
            // cifras de resumen: la cifra grande, 2,43 veces la letra base (34 px con la de 14; EscalaTexto la sube con la ventana)
            assertEquals(EscalaTexto.tamano() * 2.43, l.getFont().getSize(), 0.5, id + " debería medir 2,43 em");
            assertTrue(l.getWidth() + 0.5 >= l.prefWidth(-1), id + " no cabe: «" + l.getText() + "» se cortaría");
        }
    }

    private void recorrer(Node nodo, String pantalla, List<String> gritos) {
        if (!nodo.isVisible()) return;
        String texto = null;
        if (nodo instanceof Labeled l) texto = l.getText();
        else if (nodo instanceof Text t) texto = t.getText();
        else if (nodo instanceof TextInputControl c) texto = c.getPromptText();
        if (texto != null) {
            Matcher m = MAYUSCULAS.matcher(texto);
            while (m.find()) {
                if (!SIGLAS.contains(m.group())) gritos.add(pantalla + ": «" + texto + "»");
            }
        }
        if (nodo instanceof Parent p) {
            for (Node hijo : p.getChildrenUnmodifiable()) recorrer(hijo, pantalla, gritos);
        }
    }
}
