package com.timpact.util;

import com.timpact.model.PerfilLaboral;
import com.timpact.services.HitosService;
import com.timpact.services.HitosService.Hito;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.prefs.Preferences;

/**
 * Recuerda con Preferences qué hitos de horas recuperadas se han enseñado ya (HitosService decide
 * cuáles se alcanzan), para que cada uno salga una sola vez en la vida de la app.
 *
 * @author Irene Guerrero Recio
 */
public class Hitos {

    private static final String CLAVE = "hitosMostrados";
    private static final HitosService SERVICIO = new HitosService();

    private Hitos() {
    }

    /**
     * Texto del hito nuevo que se acaba de alcanzar (el mayor, si son varios) o null si no hay
     * ninguno. Los apunta como mostrados: la próxima vez ya no salen.
     */
    public static String nuevoHito(long recuperados, PerfilLaboral perfil) {
        Preferences prefs = Tema.preferencias();
        Set<Hito> mostrados = leer(prefs.get(CLAVE, ""));
        List<Hito> nuevos = SERVICIO.nuevos(recuperados, perfil, mostrados);
        if (nuevos.isEmpty()) return null;
        mostrados.addAll(nuevos);
        prefs.put(CLAVE, String.join(",", mostrados.stream().map(Enum::name).toList()));
        return nuevos.get(nuevos.size() - 1).getTexto();
    }

    /** Olvida los hitos ya enseñados (al borrar todos los datos, vuelven a salir desde el principio). */
    public static void olvidar() {
        Tema.preferencias().remove(CLAVE);
    }

    // «JORNADA,SEMANA» -> {JORNADA, SEMANA}; los nombres desconocidos se ignoran
    private static Set<Hito> leer(String guardado) {
        Set<Hito> hitos = EnumSet.noneOf(Hito.class);
        for (String nombre : guardado.split(",")) {
            for (Hito hito : Hito.values()) {
                if (hito.name().equals(nombre.trim())) hitos.add(hito);
            }
        }
        return hitos;
    }
}
