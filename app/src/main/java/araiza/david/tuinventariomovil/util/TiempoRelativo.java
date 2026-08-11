package araiza.david.tuinventariomovil.util;

import androidx.annotation.NonNull;

import java.util.concurrent.TimeUnit;

/**
 * Expresa cuánto hace que pasó algo, en lenguaje corriente.
 *
 * Se escribe a mano en lugar de usar {@code DateUtils} de Android por dos motivos:
 * el texto cabe en una línea estrecha («hace 2 h», no «hace 2 horas»), y siendo
 * código puro se puede probar, que es donde se cuelan los errores de redondeo.
 */
public final class TiempoRelativo {

    /** Por debajo de este margen no merece la pena dar una cifra. */
    private static final long RECIENTE_MS = TimeUnit.MINUTES.toMillis(1);

    private TiempoRelativo() {
    }

    /**
     * Resuelve un texto que depende de la cantidad.
     *
     * Hace falta para los días, que son la única unidad que se declina en
     * castellano: «hace 1 día» frente a «hace 2 días». Minutos y horas usan
     * abreviatura y no cambian.
     */
    public interface SegunCantidad {
        String texto(long cantidad);
    }

    /** Las piezas del texto; salen de los recursos para no fijar el idioma aquí. */
    public static final class Plantilla {

        private final String recien;
        private final String minutos;
        private final String horas;
        private final SegunCantidad dias;

        public Plantilla(@NonNull String recien, @NonNull String minutos,
                         @NonNull String horas, @NonNull SegunCantidad dias) {
            this.recien = recien;
            this.minutos = minutos;
            this.horas = horas;
            this.dias = dias;
        }
    }

    /**
     * @param instante momento a describir, en milisegundos desde la época.
     * @param ahora    momento actual, en las mismas unidades.
     */
    public static String describir(long instante, long ahora, @NonNull Plantilla plantilla) {
        long transcurrido = ahora - instante;

        // Un reloj que se atrasa o una zona horaria mal puesta pueden dar un
        // instante en el futuro; decir "hace -3 min" seria peor que decir "recien".
        if (transcurrido < RECIENTE_MS) return plantilla.recien;

        long minutos = TimeUnit.MILLISECONDS.toMinutes(transcurrido);
        if (minutos < 60) return String.format(plantilla.minutos, minutos);

        long horas = TimeUnit.MILLISECONDS.toHours(transcurrido);
        if (horas < 24) return String.format(plantilla.horas, horas);

        long dias = TimeUnit.MILLISECONDS.toDays(transcurrido);
        return plantilla.dias.texto(dias);
    }
}
