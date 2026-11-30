package com.timpact.ui;

import com.timpact.dao.CategoriaDAO;
import com.timpact.dao.CompraDAO;
import com.timpact.dao.ConexionBD;
import com.timpact.dao.InicializadorBD;
import com.timpact.dao.PerfilDAO;
import com.timpact.model.Categoria;
import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import com.timpact.util.Animacion;
import com.timpact.util.Tema;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.concurrent.TimeoutException;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

/**
 * Base de las pruebas de interfaz con TestFX.
 * Antes de cada prueba: base de datos NUEVA en una carpeta temporal (propiedad timpact.carpeta),
 * datos de partida (prepararDatos) y la ventana principal abierta, sin pantalla gracias a Monocle.
 * Después: se cierra la ventana y se deja la propiedad como estaba. Nunca se toca la BD real.
 */
abstract class PruebaInterfaz extends FxRobot {

    // Monocle: JavaFX sin pantalla, igual con Maven que desde el IDE. Se pone aquí, antes de que
    // arranque JavaFX. Para ver las pruebas en una ventana de verdad: -Dtestfx.headless=false
    static {
        if (!"false".equals(System.getProperty("testfx.headless"))) {
            ponerSiFalta("testfx.robot", "glass");
            ponerSiFalta("testfx.headless", "true");
            ponerSiFalta("glass.platform", "Monocle");
            ponerSiFalta("monocle.platform", "Headless");
            // pantalla virtual de 2560 x 1440 (TamanosVentanaIT abre la ventana a ese tamaño): con una más pequeña que
            // la ventana, Monocle falla con BufferOverflowException
            ponerSiFalta("headless.geometry", "2560x1440-32");
            ponerSiFalta("prism.order", "sw");
            ponerSiFalta("java.awt.headless", "true");
        }
        // Las cifras que cuentan hacia arriba salen ya con su valor final (util.Animacion)
        ponerSiFalta(Animacion.PROPIEDAD, "no");
    }

    @TempDir
    Path carpetaBD;                       // JUnit la crea antes de cada prueba y la borra después

    protected final PerfilDAO perfilDAO = new PerfilDAO();
    protected final CompraDAO compraDAO = new CompraDAO();
    protected final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private String carpetaAnterior;
    // Preferencias (tema elegido) de las pruebas: un nodo propio que se borra al terminar
    static final String NODO_PREFERENCIAS = "/com/timpact/pruebas-interfaz";

    @BeforeEach
    void abrirAplicacion() throws Exception {
        carpetaAnterior = System.getProperty(ConexionBD.PROPIEDAD_CARPETA);
        System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpetaBD.toString());
        System.setProperty(Tema.PROPIEDAD_PREFERENCIAS, NODO_PREFERENCIAS);   // nunca las preferencias reales
        InicializadorBD.inicializar();              // tablas + categorías iniciales, como la app
        com.timpact.model.EstadoCalculadora.ACTUAL.vaciar();   // cada prueba abre la Calculadora vacía
        com.timpact.model.EstadoCalculadora.ACTUAL.setUltimaCategoria(null);   // y sin la última categoría de otra prueba
        prepararDatos();

        FxToolkit.registerPrimaryStage();
        FxToolkit.setupStage(stage -> {
            try {
                Parent raiz = FXMLLoader.load(Tema.class.getResource("/com/timpact/view/main.fxml"));
                Scene escena = new Scene(raiz, 1366, 768);
                Tema.aplicar(escena, false);        // tema claro fijo (no lee el registro de Windows)
                stage.setScene(escena);
                // la ventana se reutiliza entre pruebas: si una la cambió de tamaño, vuelve a 1366 × 768
                stage.sizeToScene();
                stage.show();
                stage.toFront();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();
    }

    @AfterEach
    void cerrarAplicacion() throws TimeoutException, BackingStoreException {
        FxToolkit.cleanupStages();                  // cierra también los diálogos que hayan quedado
        Preferences.userRoot().node(NODO_PREFERENCIAS).removeNode();
        System.clearProperty(Tema.PROPIEDAD_PREFERENCIAS);
        if (carpetaAnterior == null) {
            System.clearProperty(ConexionBD.PROPIEDAD_CARPETA);
        } else {
            System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpetaAnterior);
        }
    }

    /** Datos de partida de cada prueba (por defecto, ninguno: base de datos recién creada). */
    protected void prepararDatos() throws Exception {
    }

    /** Perfil de ejemplo: 1500 € / 40 h por semana / 8 h por día (8,66 €/h). */
    protected PerfilLaboral crearPerfil() throws Exception {
        perfilDAO.guardar(new PerfilLaboral(1500, 40, 8));
        return perfilDAO.obtener();
    }

    /** Guarda una compra o un deseo con el valor de la hora del perfil, como haría la Calculadora. */
    protected Compra crear(PerfilLaboral perfil, String nombre, double precio, String categoria,
                           EstadoCompra estado) throws Exception {
        return crear(perfil, nombre, precio, categoria, estado, LocalDate.now());
    }

    /** Lo mismo, con la fecha que se indique (para compras de hace unos días). */
    protected Compra crear(PerfilLaboral perfil, String nombre, double precio, String categoria,
                           EstadoCompra estado, LocalDate fecha) throws Exception {
        CalculadoraService calc = new CalculadoraService();
        double vh = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());
        Compra c = new Compra(nombre, precio, fecha, estado, vh, calc.minutosDeTrabajo(precio, vh),
                              null, idCategoria(categoria), perfil.getId());
        compraDAO.insertar(c);
        return c;
    }

    protected int idCategoria(String nombre) throws Exception {
        return categoriaDAO.listar().stream().filter(c -> c.getNombre().equals(nombre))
                           .mapToInt(Categoria::getId).findFirst()
                           .orElseThrow(() -> new IllegalArgumentException("No existe la categoría " + nombre));
    }

    /**
     * Baja (o sube) la página hasta que se vea el nodo, como haría el usuario con la rueda del ratón.
     * Así las pruebas no dependen de si un botón cae justo por encima o por debajo del borde de la ventana.
     */
    protected void desplazarHasta(String idNodo) {
        interact(() -> {
            ScrollPane desplazamiento = lookup("#desplazamiento").queryAs(ScrollPane.class);
            Node nodo = lookup("#" + idNodo).query();
            Node contenido = desplazamiento.getContent();
            Bounds enContenido = contenido.sceneToLocal(nodo.localToScene(nodo.getBoundsInLocal()));
            double alto = desplazamiento.getViewportBounds().getHeight();
            double sobrante = contenido.getBoundsInLocal().getHeight() - alto;
            if (sobrante > 0) {
                desplazamiento.setVvalue(Math.min(1, Math.max(0, enContenido.getMaxY() - alto) / sobrante));
            }
        });
        WaitForAsyncUtils.waitForFxEvents();
    }

    /** Navega con el menú lateral, como el usuario. */
    protected void irA(String idBotonMenu) {
        clickOn("#" + idBotonMenu);
        WaitForAsyncUtils.waitForFxEvents();
    }

    /** Borra un campo y escribe un texto nuevo. */
    protected void escribirEn(String idCampo, String texto) {
        TextInputControl campo = lookup("#" + idCampo).queryAs(TextInputControl.class);
        interact(campo::clear);
        clickOn(campo).write(texto);
    }

    protected String texto(String idEtiqueta) {
        return lookup("#" + idEtiqueta).queryAs(Labeled.class).getText();
    }

    protected boolean visible(String id) {
        Node n = lookup("#" + id).query();
        for (Node x = n; x != null; x = x.getParent()) {
            if (!x.isVisible()) return false;
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    protected TableView<Compra> tabla() {
        return lookup("#tabla").queryAs(TableView.class);
    }

    private static void ponerSiFalta(String clave, String valor) {
        if (System.getProperty(clave) == null) {
            System.setProperty(clave, valor);
        }
    }
}
