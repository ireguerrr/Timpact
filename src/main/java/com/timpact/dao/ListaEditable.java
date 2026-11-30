package com.timpact.dao;

import com.timpact.model.ElementoLista;
import java.sql.SQLException;
import java.util.List;

/**
 * Lo que necesita el diálogo de «+ Nueva» y «Editar» de una lista editable (categorías y motivos):
 * así las dos listas comparten el mismo diálogo y se comportan igual.
 *
 * @author Irene Guerrero Recio
 */
public interface ListaEditable<T extends ElementoLista> {

    /** Todos los elementos, en el orden en que se enseñan. */
    List<T> listar() throws SQLException;

    /** Crea un elemento y devuelve su id. */
    int insertar(String nombre) throws SQLException;

    /** Cambia el nombre de un elemento. */
    void renombrar(int id, String nombre) throws SQLException;

    /** Cuántos registros (compras, deseos y descartes) lo usan. */
    int contarCompras(int id) throws SQLException;

    /** Lo borra sin borrar los registros que lo usan. */
    void eliminar(int id) throws SQLException;
}
