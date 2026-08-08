package araiza.david.tuinventariomovil.util;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Confirmación táctil corta.
 *
 * Contando un estante no se mira la pantalla y el pitido del lector se pierde en
 * cuanto hay algo de ruido, así que el único acuse de recibo fiable es el que se
 * nota en la mano.
 */
public final class Vibracion {

    /** Lo justo para notarlo sin que resulte molesto repetido cien veces. */
    private static final long DURACION_MS = 40L;

    private Vibracion() {
    }

    public static void breve(@NonNull Context context) {
        Vibrator vibrador = obtener(context);
        // Muchas tablets no tienen motor de vibración; ahí simplemente no pasa nada.
        if (vibrador == null || !vibrador.hasVibrator()) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrador.vibrate(VibrationEffect.createOneShot(
                    DURACION_MS, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrador.vibrate(DURACION_MS);
        }
    }

    @Nullable
    private static Vibrator obtener(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager gestor = context.getSystemService(VibratorManager.class);
            return gestor != null ? gestor.getDefaultVibrator() : null;
        }
        return context.getSystemService(Vibrator.class);
    }
}
