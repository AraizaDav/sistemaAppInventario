package araiza.david.tuinventariomovil.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.PluralsRes;
import androidx.annotation.StringRes;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.UnidadMedida;

/**
 * Pone en palabras las unidades de medida.
 *
 * La correspondencia entre la unidad y sus textos vive aquí y no en el propio enum
 * para que {@link UnidadMedida} siga siendo código puro y comprobable sin Android.
 */
public final class Unidades {

    private Unidades() {
    }

    /** Nombre en singular, para el selector del formulario. */
    public static String nombre(@NonNull Context contexto, @NonNull UnidadMedida unidad) {
        return contexto.getString(recursoDeNombre(unidad));
    }

    /** Todos los nombres, en el orden del enum, para ofrecerlos en una lista. */
    public static String[] nombres(@NonNull Context contexto) {
        UnidadMedida[] unidades = UnidadMedida.values();
        String[] textos = new String[unidades.length];
        for (int i = 0; i < unidades.length; i++) {
            textos[i] = nombre(contexto, unidades[i]);
        }
        return textos;
    }

    /**
     * Cantidad con su unidad: «8 cajas», «1 pieza», «3 kg».
     *
     * Las unidades de peso, volumen y longitud usan su abreviatura porque es como
     * se escriben de verdad; las que se cuentan de una en una van con la palabra
     * entera, que se lee mejor en una lista.
     */
    public static String cantidad(@NonNull Context contexto, int cantidad,
                                  @NonNull UnidadMedida unidad) {
        return contexto.getResources().getQuantityString(
                recursoDeCantidad(unidad), cantidad, cantidad);
    }

    @StringRes
    private static int recursoDeNombre(UnidadMedida unidad) {
        switch (unidad) {
            case CAJA:
                return R.string.unidad_caja;
            case PAQUETE:
                return R.string.unidad_paquete;
            case KILO:
                return R.string.unidad_kilo;
            case LITRO:
                return R.string.unidad_litro;
            case METRO:
                return R.string.unidad_metro;
            case PIEZA:
            default:
                return R.string.unidad_pieza;
        }
    }

    @PluralsRes
    private static int recursoDeCantidad(UnidadMedida unidad) {
        switch (unidad) {
            case CAJA:
                return R.plurals.cantidad_caja;
            case PAQUETE:
                return R.plurals.cantidad_paquete;
            case KILO:
                return R.plurals.cantidad_kilo;
            case LITRO:
                return R.plurals.cantidad_litro;
            case METRO:
                return R.plurals.cantidad_metro;
            case PIEZA:
            default:
                return R.plurals.cantidad_pieza;
        }
    }
}
