package com.timpact.util;

import com.timpact.model.ModoTema;
import com.timpact.services.TemaSistemaService;
import java.util.concurrent.CompletableFuture;
import java.util.prefs.Preferences;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.paint.Color;

/**
 * Tema claro u oscuro de la aplicación.
 * El usuario elige con el botón de tema entre Automático (por defecto: sigue a Windows), Claro
 * u Oscuro. La elección se recuerda entre sesiones con Preferences, la API de Java para guardar
 * ajustes pequeños del usuario (en Windows se guarda en el registro, no en la base de datos).
 * En Automático, MainController llama cada minuto a {@link #seguirWindows(Scene)}: si el
 * usuario cambia el tema de Windows con la app abierta, la app cambia también.
 *
 * @author Irene Guerrero Recio
 */
public class Tema {

    private static final String CLAVE_MODO = "modoTema";
    /** Propiedad para guardar las preferencias en otro nodo (las pruebas no tocan las reales). */
    public static final String PROPIEDAD_PREFERENCIAS = "timpact.preferencias";
    private static final TemaSistemaService SISTEMA = new TemaSistemaService();
    private static Boolean oscuroAplicado;      // lo último que se puso en la ventana (null = nada aún)

    private Tema() {
    }

    /**
     * Nodo de Preferences de Timpact (tema, ventana, «Ahora no» de las valoraciones e hitos). Las
     * pruebas usan otro nodo con la propiedad {@link #PROPIEDAD_PREFERENCIAS}: nunca las reales.
     */
    public static Preferences preferencias() {
        String nodo = System.getProperty(PROPIEDAD_PREFERENCIAS);
        return nodo == null ? Preferences.userNodeForPackage(Tema.class) : Preferences.userRoot().node(nodo);
    }

    /** Modo elegido por el usuario (Automático si nunca ha elegido). */
    public static ModoTema modo() {
        return SISTEMA.leerModo(preferencias().get(CLAVE_MODO, null));
    }

    /**
     * ¿Arrancar en oscuro? Según el modo guardado; en Automático se lee el tema de Windows
     * (el registro solo se consulta en ese caso).
     */
    public static boolean oscuroAlArrancar() {
        ModoTema modo = modo();
        return SISTEMA.decidirOscuro(modo, modo == ModoTema.AUTOMATICO && SISTEMA.windowsEnOscuro());
    }

    /** Fondo de la ventana del tema claro: el mismo que -c-fondo de tema-claro.css. */
    public static final String FONDO_CLARO = "#F4F5F7";
    /** Fondo de la ventana del tema oscuro: el mismo que -c-fondo de tema-oscuro.css. */
    public static final String FONDO_OSCURO = "#121416";

    /**
     * Pone las hojas de estilo del tema (base + claro u oscuro) y el fondo de la escena en el color del
     * tema. Sin ese fondo, la escena es blanca por defecto: al agrandar la ventana, la parte nueva podía
     * verse blanca (o del color que pinte Windows) hasta el siguiente fotograma. No guarda nada.
     */
    public static void aplicar(Scene escena, boolean oscuro) {
        escena.setFill(Color.web(oscuro ? FONDO_OSCURO : FONDO_CLARO));
        String tema = oscuro ? "tema-oscuro.css" : "tema-claro.css";
        escena.getStylesheets().setAll(
                Tema.class.getResource("/com/timpact/css/base.css").toExternalForm(),
                Tema.class.getResource("/com/timpact/css/" + tema).toExternalForm());
        oscuroAplicado = oscuro;
    }

    /**
     * El usuario ha elegido un modo con el botón: se recuerda para los próximos arranques y se
     * aplica (en Automático, en cuanto se haya leído el tema de Windows).
     */
    public static void elegir(Scene escena, ModoTema modo) {
        Preferences prefs = preferencias();
        prefs.put(CLAVE_MODO, modo.name());
        if (modo == ModoTema.AUTOMATICO) {
            seguirWindows(escena);
        } else {
            aplicar(escena, modo == ModoTema.OSCURO);
        }
    }

    /**
     * En modo Automático, vuelve a leer el tema de Windows y, si no coincide con el de la
     * ventana, lo cambia. Leer el registro lanza el comando «reg» (puede tardar), así que se
     * hace en otro hilo y el cambio de CSS se hace después en el hilo de JavaFX: la ventana
     * nunca se queda congelada. En Claro u Oscuro no hace nada.
     */
    public static void seguirWindows(Scene escena) {
        if (escena == null || modo() != ModoTema.AUTOMATICO) {
            return;
        }
        CompletableFuture.supplyAsync(SISTEMA::windowsEnOscuro)
                .thenAccept(oscuro -> Platform.runLater(() -> {
                    // se vuelve a mirar el modo: el usuario puede haber elegido otro mientras tanto
                    if (modo() == ModoTema.AUTOMATICO && !oscuro.equals(oscuroAplicado)) {
                        aplicar(escena, oscuro);
                    }
                }));
    }
}
