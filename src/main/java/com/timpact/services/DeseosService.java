package com.timpact.services;

import com.timpact.model.Compra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.EquivalenciasService.Equivalencia;
import com.timpact.util.Formato;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.MessageFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pausa de reflexión de los deseos: si ya han cumplido sus {@link #HORAS_PAUSA}
 * horas, cuánto les falta y los textos del menú y del aviso.
 * Solo cálculos: sin pantallas ni SQL. «ahora» se recibe como parámetro para poder probarlo.
 *
 * @author Irene Guerrero Recio
 */
public class DeseosService {

    /** Horas de la pausa de reflexión de cada deseo (RN de Deseos). */
    public static final int HORAS_PAUSA = 72;
    private static final long MINUTOS_PAUSA = HORAS_PAUSA * 60L;
    private static final long MINUTOS_DIA = 24 * 60L;
    /** Lo mínimo que se ve de la barra de la pausa: recién añadido, ya se ve que ha empezado. */
    public static final double PROGRESO_MINIMO_PAUSA = 0.04;
    /** Preferences: día en que se enseñó por primera vez la nota completa de la pausa de 72 horas. */
    public static final String CLAVE_NOTA_PAUSA_VISTA = "notaPausaVistaEl";
    private static final String FRASES_DESEOS = "deseos.frase";
    private static final String AVISO_UNO = "aviso.listo";
    private static final String AVISO_VARIOS = "aviso.listos";
    private final List<String> frasesAvisoUno = Repertorio.frases(AVISO_UNO);
    private final List<String> frasesAvisoVarios = Repertorio.frases(AVISO_VARIOS);

    private final EquivalenciasService equivalencias = new EquivalenciasService();
    private final List<String> frasesDeseos = Repertorio.frases(FRASES_DESEOS);

    /**
     * Frase en verde junto a «Descartados recientemente», nunca la misma dos veces seguidas. Puede
     * nombrar el último deseo descartado ({0}) y una equivalencia de todo lo recuperado ({2}); si lo
     * recuperado no llega a 30 minutos, solo las frases sin equivalencia. {1}, el tiempo del último
     * descarte, se sigue pasando por si alguna frase lo necesita, pero las de ahora no lo usan: las
     * horas ya se ven en «Has recuperado».
     */
    public String fraseDescartados(Compra ultimo, long recuperados, PerfilLaboral perfil, Random azar) {
        Equivalencia equivalencia = equivalencias.elegir(recuperados, perfil, azar);
        List<String> frases = frasesDeseos.stream().filter(f -> !equivalencia.esCorta() || !f.contains("{2}")).toList();
        String frase = Repertorio.elegir(FRASES_DESEOS, frases, azar);
        return new MessageFormat(frase, Formato.ES).format(new Object[]{ultimo.getNombre(),
                Formato.tiempo(ultimo.getMinutosTrabajo()), equivalencia.actividad()});
    }

    /** Si han pasado al menos HORAS_PAUSA horas desde que se añadió el deseo. */
    public boolean estaListo(LocalDateTime creadoEn, LocalDateTime ahora) {
        return Duration.between(creadoEn, ahora).toMinutes() >= MINUTOS_PAUSA;
    }

    /** Caracteres del nombre del producto que caben en un botón; si es más largo, se recorta con «…». */
    public static final int MAX_NOMBRE_BOTON = 22;

    /** «Lo compré: Teclado mecánico» (sin deseo elegido, «Lo compré»). */
    public String textoComprado(String producto) {
        return producto == null ? "Lo compré" : "Lo compré: " + recortar(producto);
    }

    /** «Descartar: Teclado mecánico · +13 h 44 min» (sin deseo elegido, «Descartar»). */
    public String textoDescartar(String producto, long minutos) {
        return producto == null ? "Descartar" : "Descartar: " + recortar(producto) + " · +" + Formato.tiempo(minutos);
    }

    /** El nombre tal cual o, si no cabe en el botón, recortado con «…»: «Auriculares inalámbricos co…». */
    public String recortar(String producto) {
        String nombre = producto.strip();
        return nombre.length() <= MAX_NOMBRE_BOTON ? nombre : nombre.substring(0, MAX_NOMBRE_BOTON - 1).strip() + "…";
    }

    /** Si la nota de la pausa se enseña completa: solo la primera vez (aún no hay día guardado). */
    public boolean mostrarNotaPausa(String vistaEl) {
        return vistaEl == null;
    }

    /**
     * Cuánto falta de la pausa, en la unidad que mejor se lee: desde 24 h, días y horas («faltan 2 días
     * y 3 h», «faltan 1 día»); de 1 h a menos de 24 h, horas y minutos («faltan 5 h 12 min»); por debajo
     * de 1 h, solo minutos («faltan 40 min»).
     */
    public String textoRestante(long minutos) {
        return "faltan " + duracionPausa(minutos);
    }

    /**
     * Una duración de la pausa en la unidad que mejor se lee, sin verbo: «2 días y 3 h», «1 día»,
     * «5 h 12 min» o «40 min». La usan el contador de la tabla y el diálogo de comprar antes de tiempo.
     */
    public String duracionPausa(long minutos) {
        if (minutos >= MINUTOS_DIA) {
            long dias = minutos / MINUTOS_DIA;
            long horas = minutos % MINUTOS_DIA / 60;
            String texto = Formato.cantidad(dias, "día", "días");
            return horas == 0 ? texto : texto + " y " + horas + Formato.ESPACIO + "h";
        }
        return Formato.tiempo(minutos);
    }

    /**
     * Título del diálogo de comprar un deseo antes de que acabe su pausa: «Teclado» lleva 5 h en tu
     * lista. Con menos de 1 h, en minutos («lleva 40 min»); desde 1 día, «lleva 1 día y 8 h».
     */
    public String tituloCompraAntesDeTiempo(String producto, long minutosEnLista) {
        String tiempo;
        if (minutosEnLista < 60) {
            tiempo = Math.max(0, minutosEnLista) + Formato.ESPACIO + "min";
        } else if (minutosEnLista < MINUTOS_DIA) {
            tiempo = minutosEnLista / 60 + Formato.ESPACIO + "h";
        } else {
            tiempo = duracionPausa(minutosEnLista);
        }
        return "«" + producto + "» lleva " + tiempo + " en tu lista";
    }

    /**
     * Texto de ese diálogo, con lo que falta de pausa en el mismo formato que el contador de la tabla:
     * esperar se presenta como lo que es (tiempo para decidir con calma), sin culpa por comprar.
     */
    public String textoCompraAntesDeTiempo(long minutosRestantes) {
        String falta = duracionPausa(minutosRestantes);
        boolean uno = falta.startsWith("1 ") || falta.startsWith("1" + Formato.ESPACIO);      // «1 día», «1 h 5 min»
        String verbo = uno ? "queda " : "quedan ";
        return "Aún " + verbo + falta + " de pausa. Esperar te da tiempo para decidir con calma; "
                + "si lo tienes claro, puedes comprarlo ya.";
    }

    /** Minutos que faltan para terminar la pausa (0 si ya ha terminado). */
    public long minutosRestantes(LocalDateTime creadoEn, LocalDateTime ahora) {
        long pasados = Duration.between(creadoEn, ahora).toMinutes();
        return Math.max(0, MINUTOS_PAUSA - pasados);
    }

    /**
     * Parte de la pausa que ya ha pasado, de {@link #PROGRESO_MINIMO_PAUSA} (recién añadido) a 1 (pausa
     * terminada). Con 0 la barra no se vería al principio y parecería que no hay pausa.
     */
    public double progresoPausa(LocalDateTime creadoEn, LocalDateTime ahora) {
        return Math.max(PROGRESO_MINIMO_PAUSA, 1 - (double) minutosRestantes(creadoEn, ahora) / MINUTOS_PAUSA);
    }

    /**
     * Deseos que ya han terminado su pausa y todavía no se han notificado (sus id no están en
     * {@code notificados}): cada deseo se notifica una sola vez.
     */
    public List<Compra> sinNotificar(List<Compra> deseos, Set<Integer> notificados, LocalDateTime ahora) {
        return deseos.stream().filter(d -> estaListo(d.getCreadoEn(), ahora) && !notificados.contains(d.getId())).toList();
    }

    /** Texto de la notificación de Windows: «"Auriculares" ha terminado su pausa. ¿Lo sigues queriendo?». */
    public String textoNotificacion(String producto) {
        return "«" + producto + "» ha terminado su pausa. ¿Lo sigues queriendo?";
    }

    /** Prefijo de la clave de Preferences con los deseos ya notificados de una base de datos. */
    public static final String CLAVE_NOTIFICADOS = "deseosNotificados.";

    /**
     * Clave de Preferences donde se guardan los deseos ya notificados de UNA base de datos:
     * «deseosNotificados.» y un resumen corto (8 cifras hexadecimales del SHA-256) de su ruta. Los id de
     * los deseos se repiten entre bases (cada una empieza en 1), así que una demo o una prueba con otra
     * carpeta nunca marca como avisado un deseo de la base real, ni al revés. La ruta se normaliza y va en
     * minúsculas: en Windows «C:\Datos» y «c:\datos\.» son la misma carpeta.
     */
    public String claveNotificados(String rutaBaseDeDatos) {
        String ruta = Path.of(rutaBaseDeDatos).toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT);
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256")
                    .digest(ruta.getBytes(StandardCharsets.UTF_8));
            return CLAVE_NOTIFICADOS + HexFormat.of().formatHex(resumen, 0, 4);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Java siempre trae SHA-256", e);
        }
    }

    /** Los id guardados en Preferences («3,7,12»); vacío si no hay nada o el texto no se entiende. */
    public Set<Integer> leerNotificados(String guardado) {
        Set<Integer> ids = new TreeSet<>();
        if (guardado == null) return ids;
        for (String trozo : guardado.split(",")) {
            try {
                if (!trozo.isBlank()) ids.add(Integer.parseInt(trozo.strip()));
            } catch (NumberFormatException e) {
                // un valor raro no impide avisar: se ignora ese trozo
            }
        }
        return ids;
    }

    /**
     * Lo que se guarda en Preferences: los id notificados que siguen siendo deseos («3,7,12»). Los que ya
     * se compraron, descartaron o borraron se quitan, así la lista nunca crece sin límite.
     */
    public String guardarNotificados(Set<Integer> notificados, List<Compra> deseos) {
        Set<Integer> siguen = new TreeSet<>();
        for (Compra deseo : deseos) {
            if (notificados.contains(deseo.getId())) siguen.add(deseo.getId());
        }
        return String.join(",", siguen.stream().map(String::valueOf).toList());
    }

    /**
     * Texto de la notificación de Windows para los deseos que acaban de terminar su pausa: con uno, el de
     * siempre; con varios (al abrir la app después de unos días), UNA sola notificación agrupada en vez
     * de una por deseo. Null si no hay ninguno.
     */
    public String textoNotificacionNuevos(List<Compra> nuevos) {
        if (nuevos.isEmpty()) return null;
        if (nuevos.size() == 1) return textoNotificacion(nuevos.get(0).getNombre());
        return nuevos.size() + " deseos han terminado su pausa. Cuando quieras, decide con calma qué haces con ellos.";
    }

    /** Deseos de la lista que ya pueden decidirse. */
    public int contarListos(List<Compra> deseos, LocalDateTime ahora) {
        return (int) deseos.stream().filter(d -> estaListo(d.getCreadoEn(), ahora)).count();
    }

    /** Distintivo de Deseos en el menú: «1 listo» o «2 listos»; sin deseos listos, null (no se muestra). */
    public String textoDistintivo(int listos) {
        if (listos <= 0) return null;
        return listos + (listos == 1 ? " listo" : " listos");
    }

    /**
     * Ayuda del distintivo (al pasar el ratón por «Deseos») y texto para los lectores de pantalla:
     * «1 deseo listo para decidir» o «3 deseos listos para decidir»; sin deseos listos, null.
     */
    public String ayudaDistintivo(int listos) {
        if (listos <= 0) return null;
        return listos + (listos == 1 ? " deseo listo" : " deseos listos") + " para decidir";
    }

    /** El aviso de deseos listos: la primera frase, en negrita, y el resto debajo (puede ir vacío). */
    public record Aviso(String titulo, String detalle) { }

    /**
     * Aviso de arriba de la ventana cuando hay deseos listos, del repertorio: en plural
     * ({@code aviso.listos.N}, con {0} = cuántos) o en singular ({@code aviso.listo.N}). Nunca el mismo
     * dos veces seguidas. Null si no hay ninguno listo.
     */
    public Aviso avisoListos(int listos, Random azar) {
        if (listos <= 0) return null;
        String frase = listos == 1 ? Repertorio.elegir(AVISO_UNO, frasesAvisoUno, azar)
                                   : new MessageFormat(Repertorio.elegir(AVISO_VARIOS, frasesAvisoVarios, azar), Formato.ES)
                                         .format(new Object[]{listos});
        return dividir(frase);
    }

    // «Un deseo te espera. Puede que…» -> título «Un deseo te espera.» y detalle «Puede que…»
    static Aviso dividir(String frase) {
        for (int i = 0; i < frase.length() - 2; i++) {
            char letra = frase.charAt(i);
            if ((letra == '.' || letra == '?') && frase.charAt(i + 1) == ' ') {
                return new Aviso(frase.substring(0, i + 1), frase.substring(i + 2));
            }
        }
        return new Aviso(frase, "");
    }

    /**
     * Las ayudas de debajo de los botones de decisión («Se añadirá a tu historial…») solo hacen
     * falta la primera vez: se ven hasta que hay alguna compra o algún descarte registrado; después
     * pasan al tooltip del botón.
     */
    public boolean mostrarAyudasDeDecision(int compradas, int descartadas) {
        return compradas + descartadas == 0;
    }

    /**
     * Solo se vuelve a avisar si hay MÁS deseos listos que la última vez:
     * así el aviso no reaparece cada minuto con los mismos.
     */
    public boolean hayQueAvisar(int listosAhora, int listosAvisados) {
        return listosAhora > listosAvisados;
    }
}
