package araiza.david.tuinventariomovil.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.List;

import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ResumenInventario;

/**
 * Consulta el inventario una vez al día y avisa si hay algo por reponer.
 *
 * Corre en el hilo de fondo que le da WorkManager, así que la descarga puede
 * bloquear sin problema.
 */
public class AvisoStockWorker extends Worker {

    public AvisoStockWorker(@NonNull Context context, @NonNull WorkerParameters parametros) {
        super(context, parametros);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();

        // Si nadie ha iniciado sesion, avisar del inventario de otro no tiene
        // sentido -y ni siquiera se sabria a quien pertenece-.
        if (!new SessionManager(context).haySesion()) return Result.success();

        // Sin inventario elegido, la consulta pediria el numero 0 y el servidor
        // responderia 404. Devolver retry ahi dejaria el trabajo reintentando para
        // siempre contra un error que no se va a arreglar solo.
        if (Preferencias.obtener().inventarioActivo() == Preferencias.SIN_INVENTARIO) {
            return Result.success();
        }

        List<Producto> inventario = ProductoRepository.obtener().listarBloqueante();
        if (inventario == null) {
            // El servidor no respondio: se reintenta, que para eso el trabajo tiene
            // la condicion de red y WorkManager espacia los reintentos solo.
            return Result.retry();
        }

        ResumenInventario resumen = ResumenInventario.calcular(
                inventario, Preferencias.obtener().umbralStockBajo());

        AvisoStock.notificar(context, resumen);
        return Result.success();
    }
}
