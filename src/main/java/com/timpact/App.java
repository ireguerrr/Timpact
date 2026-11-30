package com.timpact;

import com.timpact.dao.InicializadorBD;
import com.timpact.util.Alertas;
import com.timpact.util.EstadoVentana;
import com.timpact.util.LogoTimpact;
import com.timpact.util.NotificacionWindows;
import com.timpact.util.Tema;
import java.sql.SQLException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Aplicación JavaFX: prepara la base de datos y abre la ventana principal.
 *
 * @author Irene Guerrero Recio
 */
public class App extends Application {

    private static final double ANCHO_INICIAL = 1100, ALTO_INICIAL = 700;
    private static final double ANCHO_MINIMO = 1000, ALTO_MINIMO = 560;
    private static final double PARTE_DE_LA_PANTALLA = 0.8;

    /** Prepara la base de datos, carga la ventana principal con el último tema y la muestra. */
    @Override
    public void start(Stage stage) throws Exception {
        try {
            InicializadorBD.inicializar();
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido preparar la base de datos", e);
            Platform.exit();
            return;
        }

        // Tamaño inicial: una parte de la pantalla, con un mínimo y nunca más que la pantalla.
        // Las medidas son «lógicas»: con el escalado de Windows al 150 %, una pantalla de
        // 1920 x 1080 son 1280 x 720, así que la ventana se adapta sola al escalado.
        Rectangle2D pantalla = Screen.getPrimary().getVisualBounds();     // sin la barra de tareas
        double ancho = Math.min(pantalla.getWidth(), Math.max(ANCHO_INICIAL, pantalla.getWidth() * PARTE_DE_LA_PANTALLA));
        double alto = Math.min(pantalla.getHeight(), Math.max(ALTO_INICIAL, pantalla.getHeight() * PARTE_DE_LA_PANTALLA));
        boolean oscuro = Tema.oscuroAlArrancar();      // antes de cargar el menú, que pinta el botón de tema
        Parent raiz = FXMLLoader.load(getClass().getResource("/com/timpact/view/main.fxml"));
        Scene escena = new Scene(raiz, ancho, alto);
        Tema.aplicar(escena, oscuro);

        stage.setTitle("Timpact");
        LogoTimpact.ponerIcono(stage);       // el logo en todos sus tamaños, no la taza de Java
        // Mínimo 1000 x 560 (un portátil de 1366 x 768 al 125 % deja unos 1093 x 576 útiles),
        // pero nunca más grande que la pantalla
        stage.setMinWidth(Math.min(ANCHO_MINIMO, pantalla.getWidth()));
        stage.setMinHeight(Math.min(ALTO_MINIMO, pantalla.getHeight()));
        stage.setScene(escena);
        // Tamaño, posición y maximizada como la última vez (Preferences); si no, el tamaño inicial
        EstadoVentana.restaurar(stage, ancho, alto);
        stage.show();
    }

    /** Al cerrar la ventana: quita el icono de la bandeja de Windows (si no, Java no terminaría). */
    @Override
    public void stop() {
        NotificacionWindows.cerrar();
    }

    /** Arranca JavaFX (el .jar y el .exe entran por Launcher, que llama a este método). */
    public static void main(String[] args) {
        launch(args);
    }
}
