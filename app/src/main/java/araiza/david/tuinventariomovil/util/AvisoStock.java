package araiza.david.tuinventariomovil.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.concurrent.TimeUnit;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.Calendar;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.ResumenInventario;

/**
 * Recordatorio diario de existencias.
 *
 * La app ya detecta lo agotado y lo que está bajo mínimos, pero solo lo dice cuando
 * alguien la abre. Esto saca ese aviso a la barra de notificaciones una vez al día,
 * que es cuando de verdad sirve para pedir a tiempo.
 *
 * No hay pronósticos ni nada inteligente: es exactamente la misma cuenta que ya se
 * ve en pantalla, solo que llega sola.
 */
public final class AvisoStock {

    private static final String CANAL = "avisos_existencias";
    private static final String TRABAJO = "aviso-diario-existencias";
    private static final int ID_NOTIFICACION = 1001;

    /** Hora del día a la que se avisa, en formato 24 h. */
    private static final int HORA_DEL_AVISO = 9;

    private AvisoStock() {
    }

    // ------------------------------------------------------------ programacion

    /**
     * Deja programado el aviso diario, reemplazando el anterior si lo hubiera.
     */
    public static void programar(@NonNull Context context) {
        // Sin red no se puede consultar el inventario; que el sistema espere a que
        // la haya en lugar de despertar la app para nada.
        Constraints condiciones = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest peticion =
                new PeriodicWorkRequest.Builder(AvisoStockWorker.class, 1, TimeUnit.DAYS)
                        .setConstraints(condiciones)
                        .setInitialDelay(minutosHastaElAviso(), TimeUnit.MINUTES)
                        .build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                TRABAJO, ExistingPeriodicWorkPolicy.UPDATE, peticion);
    }

    public static void cancelar(@NonNull Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(TRABAJO);
        NotificationManagerCompat.from(context).cancel(ID_NOTIFICACION);
    }

    /**
     * Minutos que faltan hasta la próxima hora del aviso.
     *
     * Sin esto el primer aviso saltaría en cuanto se activa el ajuste, que puede ser
     * de madrugada; y los siguientes heredarían esa hora para siempre.
     */
    static long minutosHastaElAviso() {
        Calendar ahora = Calendar.getInstance();
        Calendar objetivo = (Calendar) ahora.clone();
        objetivo.set(Calendar.HOUR_OF_DAY, HORA_DEL_AVISO);
        objetivo.set(Calendar.MINUTE, 0);
        objetivo.set(Calendar.SECOND, 0);
        objetivo.set(Calendar.MILLISECOND, 0);

        if (!objetivo.after(ahora)) {
            objetivo.add(Calendar.DAY_OF_YEAR, 1);
        }
        return (objetivo.getTimeInMillis() - ahora.getTimeInMillis()) / 60_000L;
    }

    // ------------------------------------------------------------ notificacion

    /** Android 13+ exige permiso explícito; sin él, publicar no hace nada. */
    public static boolean puedeNotificar(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled();
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Publica el aviso, o no hace nada si no hay motivo.
     *
     * @return true si se llegó a mostrar algo.
     */
    public static boolean notificar(@NonNull Context context,
                                    @NonNull ResumenInventario resumen) {
        String texto = componer(context, resumen);
        if (texto == null || !puedeNotificar(context)) return false;

        crearCanal(context);

        NotificationCompat.Builder aviso = new NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_aviso_stock)
                .setContentTitle(context.getString(R.string.aviso_diario_titulo))
                .setContentText(texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(alAbrirLaApp(context));

        try {
            NotificationManagerCompat.from(context).notify(ID_NOTIFICACION, aviso.build());
            return true;
        } catch (SecurityException e) {
            // El permiso pudo revocarse entre la comprobacion y el envio.
            return false;
        }
    }

    /**
     * Texto del aviso, o null si el inventario está sano y no hay nada que decir.
     * Notificar «todo bien» cada mañana es la forma más rápida de que se silencie.
     */
    @Nullable
    static String componer(@NonNull Context context, @NonNull ResumenInventario resumen) {
        int agotados = resumen.agotados();
        int bajos = resumen.conStockBajo();

        if (agotados > 0 && bajos > 0) {
            return context.getString(R.string.aviso_diario_ambos, agotados, bajos);
        }
        if (agotados > 0) {
            return context.getResources().getQuantityString(
                    R.plurals.aviso_inicio_agotados, agotados, agotados);
        }
        if (bajos > 0) {
            return context.getResources().getQuantityString(
                    R.plurals.aviso_inicio_stock_bajo, bajos, bajos);
        }
        return null;
    }

    private static PendingIntent alAbrirLaApp(Context context) {
        Intent intent = context.getPackageManager()
                .getLaunchIntentForPackage(context.getPackageName());
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        return PendingIntent.getActivity(context, 0,
                intent != null ? intent : new Intent(),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void crearCanal(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationChannel canal = new NotificationChannel(CANAL,
                context.getString(R.string.aviso_diario_canal),
                NotificationManager.IMPORTANCE_DEFAULT);
        canal.setDescription(context.getString(R.string.aviso_diario_canal_desc));

        NotificationManager gestor = context.getSystemService(NotificationManager.class);
        if (gestor != null) gestor.createNotificationChannel(canal);
    }
}
