package com.timpact.controller;

import com.timpact.dao.CategoriaDAO;
import com.timpact.dao.ListaEditable;
import com.timpact.dao.MotivoDAO;
import com.timpact.model.Categoria;
import com.timpact.model.ElementoLista;
import com.timpact.model.Motivo;
import com.timpact.util.Alertas;
import com.timpact.util.Validador;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * «+ Nueva» y «Editar» de las dos listas que la persona puede cambiar, las categorías y los motivos,
 * con el mismo diálogo y el mismo comportamiento: crear(), modificar() (renombrar o eliminar) y
 * llenarCombo(). Solo cambian los textos y adónde van los registros al eliminar ({@link Textos}).
 *
 * @author Irene Guerrero Recio
 */
class DialogoLista<T extends ElementoLista> {

    /**
     * Los textos de cada lista. {@code alEliminarUno} y {@code alEliminarVarios}: qué pasa con los registros
     * del elemento que se borra (los motivos: se quedan «Sin indicar»). Las categorías no los usan: toda
     * compra tiene categoría, así que al borrar una con compras se elige a cuál pasan ({@link #eliminar}).
     */
    record Textos(String nuevo, String modificar, String elElemento, String losElementos, String campo,
                  String ejemplo, int maxCaracteres, String alEliminarUno, String alEliminarVarios) { }

    static final Textos CATEGORIAS = new Textos("Nueva categoría", "Modificar categorías", "la categoría",
            "categorías", "Nombre de la categoría", "Ej. Viajes", Validador.MAX_CATEGORIA, null, null);
    static final Textos MOTIVOS = new Textos("Nuevo motivo", "Modificar motivos", "el motivo",
            "motivos", "Nombre del motivo", "Ej. Navidad", Validador.MAX_MOTIVO,
            "se quedará como «" + MotivoDAO.SIN_INDICAR + "»", "se quedarán como «" + MotivoDAO.SIN_INDICAR + "»");

    private final ListaEditable<T> dao;
    private final Textos textos;

    DialogoLista(ListaEditable<T> dao, Textos textos) {
        this.dao = dao;
        this.textos = textos;
    }

    /** El diálogo de las categorías. */
    static DialogoLista<Categoria> categorias() {
        return new DialogoLista<>(new CategoriaDAO(), CATEGORIAS);
    }

    /** El diálogo de los motivos. */
    static DialogoLista<Motivo> motivos() {
        return new DialogoLista<>(new MotivoDAO(), MOTIVOS);
    }

    /** Pide el nombre y crea el elemento. Devuelve su id (o el del que ya existía), o null si se cancela. */
    Integer crear() {
        String nombre = Alertas.pedirTexto(textos.nuevo(), textos.campo() + ":", textos.ejemplo(), "", "Crear");
        if (nombre == null || !longitudCorrecta(nombre)) {
            return null;                                  // ha cancelado, lo ha dejado vacío o es muy largo
        }
        try {
            T existente = buscarPorNombre(dao.listar(), nombre);   // sin duplicados
            if (existente != null) {
                Alertas.info("Ya existe", "Ya tienes " + textos.elElemento() + " «" + existente.getNombre() + "» y se ha seleccionado.");
                return existente.getId();
            }
            return dao.insertar(nombre);
        } catch (IllegalArgumentException e) {           // el límite de motivos
            Alertas.error("No se puede crear", e.getMessage());
            return null;
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido guardar", e);
            return null;
        }
    }

    // Lista con los botones «Renombrar» y «Eliminar».
    // Devuelve true si se ha cambiado algo (la pantalla que lo abre debe recargar sus datos).
    boolean modificar() {
        // Dentro de una lambda no se puede cambiar una variable local; un array de una posición, sí
        boolean[] cambios = {false};

        ListView<T> lista = new ListView<>();
        lista.getStyleClass().add("lista-categorias");
        lista.setPrefSize(ANCHO_LISTA, ALTO_LISTA);
        if (!cargarLista(lista, null)) {
            return false;
        }

        Button btnRenombrar = botonDeLista("Renombrar", lista, el -> renombrar(el, lista), cambios);
        Button btnEliminar = botonDeLista("Eliminar", lista, el -> eliminar(el, lista), cambios);
        btnEliminar.getStyleClass().add("boton-peligro");
        lista.setOnMouseClicked(clic -> {                    // doble clic = renombrar
            if (clic.getClickCount() == 2 && lista.getSelectionModel().getSelectedItem() != null) {
                btnRenombrar.fire();
            }
        });

        Label ayuda = new Label("Elige uno para cambiarle el nombre o eliminarlo.");
        ayuda.setWrapText(true);
        HBox botones = new HBox(8, btnRenombrar, btnEliminar);
        VBox contenido = new VBox(12, ayuda, lista, botones);
        contenido.getStyleClass().add("modificar-categorias");

        Dialog<Void> dialogo = new Dialog<>();
        dialogo.setHeaderText(textos.modificar());
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().getButtonTypes().add(new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE));
        Alertas.aplicarEstilo(dialogo);
        dialogo.showAndWait();
        return cambios[0];
    }

    // Botón que actúa sobre el elemento elegido (solo se activa con uno elegido). Si la acción cambia
    // algo, lo apunta en cambios[0] para que la pantalla recargue al cerrar
    private Button botonDeLista(String texto, ListView<T> lista, Predicate<T> accion, boolean[] cambios) {
        Button boton = new Button(texto);
        boton.getStyleClass().add("boton");
        boton.disableProperty().bind(lista.getSelectionModel().selectedItemProperty().isNull());
        boton.setOnAction(evento -> {
            if (accion.test(lista.getSelectionModel().getSelectedItem())) {
                cambios[0] = true;
            }
        });
        return boton;
    }

    private boolean renombrar(T elemento, ListView<T> lista) {
        String nombre = Alertas.pedirTexto("Renombrar", "Nuevo nombre para «" + elemento.getNombre() + "»:",
                textos.ejemplo(), elemento.getNombre(), "Renombrar");
        if (nombre == null || nombre.equals(elemento.getNombre()) || !longitudCorrecta(nombre)) {
            return false;                                 // cancelado, vacío, sin cambios o muy largo
        }
        try {
            T otro = buscarPorNombre(dao.listar(), nombre);
            if (otro != null && otro.getId() != elemento.getId()) {
                Alertas.error("Ya existe", "Ya tienes " + textos.elElemento() + " «" + otro.getNombre() + "». Prueba con otro nombre.");
                return false;
            }
            dao.renombrar(elemento.getId(), nombre);
            cargarLista(lista, elemento.getId());
            return true;
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido cambiar el nombre", e);
            return false;
        }
    }

    private boolean eliminar(T elemento, ListView<T> lista) {
        try {
            int usadas = dao.contarCompras(elemento.getId());
            if (dao instanceof CategoriaDAO categorias) return eliminarCategoria(categorias, elemento, usadas, lista);
            String mensaje = usadas == 0 ? "Ninguna compra lo usa."
                    : usadas == 1 ? "La compra, deseo o descarte que lo usa no se eliminará: " + textos.alEliminarUno() + "."
                    : "Sus " + usadas + " compras, deseos o descartes no se eliminarán: " + textos.alEliminarVarios() + ".";
            if (!Alertas.confirmar("¿Eliminar " + textos.elElemento() + " «" + elemento.getNombre() + "»?",
                    mensaje + "\n\nEsta acción no se puede deshacer.", "Eliminar", true)) {
                return false;
            }
            dao.eliminar(elemento.getId());
            cargarLista(lista, null);
            return true;
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido eliminar", e);
            return false;
        }
    }

    /**
     * Las categorías: toda compra tiene una. No se puede borrar la última; sin compras, la confirmación de
     * siempre; con compras, se elige a qué categoría pasan («Mover y eliminar», en rojo, o «Cancelar», el
     * botón por defecto), y se pasan y se borra en una transacción (CategoriaDAO.eliminarYReasignar).
     */
    private boolean eliminarCategoria(CategoriaDAO categorias, T elemento, int usadas, ListView<T> lista)
            throws SQLException {
        List<Categoria> otras = categorias.listar().stream().filter(c -> c.getId() != elemento.getId()).toList();
        if (otras.isEmpty()) {
            Alertas.info("No se puede eliminar «" + elemento.getNombre() + "»", CategoriaDAO.MINIMO_UNA);
            return false;
        }
        String titulo = "¿Eliminar la categoría «" + elemento.getNombre() + "»?";
        if (usadas == 0) {
            if (!Alertas.confirmar(titulo, "Ninguna compra la usa.\n\nEsta acción no se puede deshacer.", "Eliminar", true)) {
                return false;
            }
            categorias.eliminar(elemento.getId());
        } else {
            String pregunta = usadas == 1 ? "¿A qué categoría pasa su compra?"
                                          : "¿A qué categoría pasan sus " + usadas + " compras?";
            Categoria propuesta = otras.stream().filter(c -> CategoriaDAO.esOtros(c.getNombre())).findFirst().orElse(null);
            Categoria destino = Alertas.elegir(titulo, pregunta, otras, propuesta, "Mover y eliminar");
            if (destino == null) return false;
            categorias.eliminarYReasignar(elemento.getId(), destino.getId());
        }
        cargarLista(lista, null);
        return true;
    }

    // Lee la lista y selecciona el indicado (si existe)
    private boolean cargarLista(ListView<T> lista, Integer idSeleccionar) {
        try {
            List<T> elementos = dao.listar();
            lista.setItems(FXCollections.observableArrayList(elementos));
            elementos.stream().filter(e -> idSeleccionar != null && e.getId() == idSeleccionar)
                     .findFirst().ifPresent(e -> lista.getSelectionModel().select(e));
            return true;
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido cargar las " + textos.losElementos(), e);
            return false;
        }
    }

    /** Id de la opción «Añadir nueva…» de los desplegables: no es ninguna fila de la base de datos. */
    static final int ID_ANADIR = -1;
    private static final double ANCHO_LISTA = 320, ALTO_LISTA = 240;   // la lista del diálogo «Editar»

    /**
     * Pone al final del desplegable la opción «Añadir nueva…» (separada por una línea, {@code .opcion-anadir})
     * en lugar de un botón «+ Nueva» al lado. Hay que llamarlo cada vez que se rellena el desplegable.
     */
    static <E extends ElementoLista> void anadirOpcion(ComboBox<E> combo, E opcion) {
        combo.getItems().add(opcion);
        StringConverter<E> convertidor = combo.getConverter();
        combo.setCellFactory(lista -> new ListCell<>() {
            @Override protected void updateItem(E valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia ? null : convertidor.toString(valor));
                getStyleClass().remove("opcion-anadir");
                if (!vacia && valor != null && valor.getId() == ID_ANADIR) getStyleClass().add("opcion-anadir");
            }
        });
    }

    /**
     * Al elegir «Añadir nueva…» se abre el diálogo de crear: si se crea, {@code recargar} vuelve a llenar el
     * desplegable con la nueva elegida; si se cancela, el desplegable vuelve a lo que tenía. Se llama una
     * sola vez, al preparar la pantalla.
     */
    static <E extends ElementoLista> void alElegirAnadir(ComboBox<E> combo, Supplier<Integer> crear,
                                                       Consumer<Integer> recargar) {
        combo.valueProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null || ahora.getId() != ID_ANADIR) return;
            E anterior = antes != null && antes.getId() == ID_ANADIR ? null : antes;
            Platform.runLater(() -> {
                combo.setValue(anterior);
                Integer id = crear.get();
                if (id != null) recargar.accept(id);
            });
        });
    }

    // Carga la lista en un desplegable y selecciona la del id indicado.
    // Si ese id ya no existe (se ha borrado) o es null, se selecciona la primera.
    static <E extends ElementoLista> void llenarCombo(ComboBox<E> combo, List<E> elementos, Integer idSeleccionar) {
        combo.setItems(FXCollections.observableArrayList(elementos));
        E elegido = elementos.isEmpty() ? null : elementos.get(0);
        for (E elemento : elementos) {
            if (idSeleccionar != null && elemento.getId() == idSeleccionar) {
                elegido = elemento;
            }
        }
        combo.setValue(elegido);
    }

    private boolean longitudCorrecta(String nombre) {
        try {
            Validador.texto(nombre, textos.campo(), textos.maxCaracteres());
            return true;
        } catch (IllegalArgumentException e) {
            Alertas.error("Nombre demasiado largo", e.getMessage());
            return false;
        }
    }

    // Busca por nombre sin distinguir mayúsculas
    private static <E extends ElementoLista> E buscarPorNombre(List<E> elementos, String nombre) {
        return elementos.stream().filter(e -> e.getNombre().equalsIgnoreCase(nombre)).findFirst().orElse(null);
    }
}
