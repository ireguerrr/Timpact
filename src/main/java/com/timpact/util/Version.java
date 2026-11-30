package com.timpact.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Versión de Timpact. Sale del pom.xml: Maven la escribe en version.properties al compilar, así que
 * solo hay que cambiarla en un sitio.
 *
 * @author Irene Guerrero Recio
 */
public final class Version {

    /** Recurso con la versión, dentro del .jar. */
    static final String RECURSO = "/com/timpact/version.properties";

    private static final String VERSION = leer(Version.class.getResourceAsStream(RECURSO));

    private Version() {
    }

    /** La versión, por ejemplo «1.0.0»; vacía si no se ha podido leer. */
    public static String numero() {
        return VERSION;
    }

    /** El nombre con la versión, «Timpact 1.0.0»; solo «Timpact» si no se ha podido leer. */
    public static String nombreConVersion() {
        return VERSION.isEmpty() ? "Timpact" : "Timpact " + VERSION;
    }

    // Si falta el archivo, no se puede leer o no se filtró (sigue el marcador de Maven), la versión
    // queda vacía: la app no falla por esto
    static String leer(InputStream entrada) {
        if (entrada == null) return "";
        try (Reader lector = new InputStreamReader(entrada, StandardCharsets.UTF_8)) {
            Properties propiedades = new Properties();
            propiedades.load(lector);
            String version = propiedades.getProperty("version", "").strip();
            return version.contains("${") ? "" : version;
        } catch (IOException | IllegalArgumentException e) {
            return "";
        }
    }
}
