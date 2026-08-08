package araiza.david.tuinventariomovil.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Traduce las fechas del servidor a algo legible.
 *
 * El backend las emite en UTC con formato ISO-8601 y precisión de hasta siete
 * decimales de segundo, que ningún parser estándar de Java acepta tal cual. Aquí se
 * normalizan y se pasan a la zona horaria del móvil: una hora en UTC mostrada como
 * local haría creer que el movimiento ocurrió con horas de diferencia.
 */
public final class Fechas {

    private Fechas() {
    }

    /**
     * @return la fecha en formato local, o la cadena original si no se entiende;
     * mostrar algo raro es mejor que dejar el hueco vacío.
     */
    @NonNull
    public static String legible(@Nullable String iso) {
        Date fecha = interpretar(iso);
        if (fecha == null) return iso != null ? iso : "";

        DateFormat formato = DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault());
        formato.setTimeZone(TimeZone.getDefault());
        return formato.format(fecha);
    }

    /** Convierte el ISO-8601 del servidor en una fecha; null si no se puede. */
    @Nullable
    public static Date interpretar(@Nullable String iso) {
        if (iso == null || iso.trim().isEmpty()) return null;

        String limpio = normalizar(iso.trim());
        SimpleDateFormat formato =
                new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US);
        // El servidor guarda en UTC; sin fijarlo aquí se interpretaría como local y
        // la hora saldría desplazada.
        formato.setTimeZone(TimeZone.getTimeZone("UTC"));
        formato.setLenient(false);

        try {
            return formato.parse(limpio);
        } catch (ParseException e) {
            return null;
        }
    }

    /**
     * Deja la cadena con exactamente tres decimales de segundo y sin sufijo de zona.
     *
     * .NET emite hasta siete decimales y a veces ninguno, según el valor guardado.
     */
    private static String normalizar(String iso) {
        String sinZona = iso;
        if (sinZona.endsWith("Z")) {
            sinZona = sinZona.substring(0, sinZona.length() - 1);
        }

        int punto = sinZona.indexOf('.');
        if (punto < 0) return sinZona + ".000";

        String base = sinZona.substring(0, punto);
        String decimales = sinZona.substring(punto + 1);

        StringBuilder tresDigitos = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            tresDigitos.append(i < decimales.length() ? decimales.charAt(i) : '0');
        }
        return base + "." + tresDigitos;
    }
}
