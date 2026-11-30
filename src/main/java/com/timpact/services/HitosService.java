package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Hitos de horas recuperadas: la primera vez que llegan a una jornada (8 h), a una semana (40 h) y
 * a un mes de trabajo (las horas mensuales del perfil), se celebra una sola vez con un aviso.
 * Sin puntos ni medallas: solo una frase. Qué hitos se han enseñado ya lo guarda quien llama
 * (util.Hitos, con Preferences).
 *
 * @author Irene Guerrero Recio
 */
public class HitosService {

    /** Cada hito, con su texto. */
    public enum Hito {
        JORNADA("Has recuperado tu primera jornada entera de trabajo."),
        SEMANA("Has recuperado una semana entera de trabajo."),
        MES("Has recuperado un mes entero de trabajo.");

        private final String texto;

        Hito(String texto) {
            this.texto = texto;
        }

        /** El texto del aviso. */
        public String getTexto() {
            return texto;
        }
    }

    private static final long MINUTOS_JORNADA = 8 * 60;
    private static final long MINUTOS_SEMANA = 40 * 60;

    /** Minutos que hay que recuperar para cada hito (el mes, con las horas del perfil; sin perfil, no cuenta). */
    public Long minutosDe(Hito hito, PerfilLaboral perfil) {
        return switch (hito) {
            case JORNADA -> MINUTOS_JORNADA;
            case SEMANA -> MINUTOS_SEMANA;
            case MES -> perfil == null ? null
                      : Math.round(perfil.getHorasSemanales() * PerfilLaboral.SEMANAS_POR_MES * 60);
        };
    }

    /**
     * Hitos alcanzados con estos minutos recuperados que todavía no se han enseñado, de menor a mayor.
     * Si se alcanzan varios a la vez, quien llama enseña el último (el mayor) y los apunta todos.
     */
    public List<Hito> nuevos(long recuperados, PerfilLaboral perfil, Set<Hito> mostrados) {
        List<Hito> nuevos = new ArrayList<>();
        for (Hito hito : Hito.values()) {
            Long necesarios = minutosDe(hito, perfil);
            if (necesarios != null && recuperados >= necesarios && !mostrados.contains(hito)) nuevos.add(hito);
        }
        return nuevos;
    }
}
