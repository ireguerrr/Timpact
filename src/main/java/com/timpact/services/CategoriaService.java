package com.timpact.services;

import com.timpact.dao.CategoriaDAO;
import com.timpact.model.Categoria;
import java.util.List;

/**
 * Reglas de las categorías que no son de la base de datos. Toda compra tiene categoría, así que los
 * desplegables nunca empiezan vacíos: proponen la última que se ha usado en esta sesión y, si no hay
 * ninguna (o ya no existe), «Otros».
 *
 * @author Irene Guerrero Recio
 */
public class CategoriaService {

    /**
     * El id de la categoría que se propone al abrir un desplegable: {@code preferida} (la que ya estaba
     * elegida o la última usada en la sesión) si sigue existiendo; si no, «Otros»; y si tampoco existe,
     * la primera de la lista. Null solo si no hay categorías. Las opciones que no son categorías (como
     * «Añadir nueva…», con id negativo) no se proponen nunca.
     */
    public Integer porDefecto(List<Categoria> categorias, Integer preferida) {
        List<Categoria> reales = categorias.stream().filter(c -> c.getId() > 0).toList();
        if (preferida != null && reales.stream().anyMatch(c -> c.getId() == preferida)) return preferida;
        return reales.stream().filter(c -> CategoriaDAO.esOtros(c.getNombre())).map(Categoria::getId).findFirst()
                     .orElse(reales.isEmpty() ? null : reales.get(0).getId());
    }
}
