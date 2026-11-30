package com.timpact.services;

import com.timpact.model.ModoTema;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tema de Windows: ¿el usuario tiene las aplicaciones en modo claro u oscuro?
 * Se lee del registro (HKCU\Software\Microsoft\Windows\CurrentVersion\Themes\Personalize,
 * valor AppsUseLightTheme: 1 = claro, 0 = oscuro) con el comando «reg query» de Windows.
 * Si no se puede leer (otro sistema, valor que no existe, error...), se usa el tema claro.
 *
 * @author Irene Guerrero Recio
 */
public class TemaSistemaService {

    private static final String CLAVE = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize";
    private static final String VALOR = "AppsUseLightTheme";
    private static final int SEGUNDOS_MAXIMOS = 2;          // si reg tarda más, se abandona: claro

    /** ¿Windows está en modo oscuro? Lee el registro; ante cualquier problema devuelve false (claro). */
    public boolean windowsEnOscuro() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("windows")) {
            return false;
        }
        try {
            Process proceso = new ProcessBuilder("reg", "query", CLAVE, "/v", VALOR).redirectErrorStream(true).start();
            if (!proceso.waitFor(SEGUNDOS_MAXIMOS, TimeUnit.SECONDS)) {
                proceso.destroyForcibly();
                return false;
            }
            try (InputStream salida = proceso.getInputStream()) {
                return interpretar(new String(salida.readAllBytes(), StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            Logger.getLogger("Timpact").log(Level.INFO, "No se ha podido leer el tema de Windows", e);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Interpreta la salida de «reg query»: true (oscuro) solo si AppsUseLightTheme vale 0.
     * La línea buscada es «    AppsUseLightTheme    REG_DWORD    0x0».
     * Vacía, null, con un error o con otro valor: false (claro).
     */
    public boolean interpretar(String salidaReg) {
        if (salidaReg == null) return false;
        for (String linea : salidaReg.split("\n")) {
            if (linea.contains(VALOR)) {
                return linea.trim().endsWith(" 0x0");
            }
        }
        return false;
    }

    /**
     * Modo guardado en las preferencias (el nombre del enum, p. ej. «OSCURO»).
     * Si no hay nada guardado o no se reconoce, se usa Automático, el modo por defecto.
     */
    public ModoTema leerModo(String guardado) {
        if (guardado != null) {
            for (ModoTema modo : ModoTema.values()) {
                if (modo.name().equals(guardado)) return modo;
            }
        }
        return ModoTema.AUTOMATICO;
    }

    /**
     * ¿Hay que poner el tema oscuro? Claro u Oscuro mandan siempre; en Automático, manda Windows.
     */
    public boolean decidirOscuro(ModoTema modo, boolean windowsOscuro) {
        return switch (modo) {
            case CLARO -> false;
            case OSCURO -> true;
            case AUTOMATICO -> windowsOscuro;
        };
    }
}
