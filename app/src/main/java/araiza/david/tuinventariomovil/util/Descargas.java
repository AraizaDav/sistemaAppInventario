package araiza.david.tuinventariomovil.util;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Guarda archivos en la carpeta Descargas del móvil.
 *
 * Los exportes se escribían en el almacenamiento interno de la app, que el usuario
 * no puede abrir: la única forma de llegar al archivo era compartirlo en el momento.
 * Aquí queda donde queda cualquier otra descarga, y ya se decide después qué hacer
 * con él.
 *
 * Hay dos caminos porque a partir de Android 10 la app no puede escribir
 * directamente en el almacenamiento compartido: hay que pasar por MediaStore, que
 * además hace visible el archivo en el gestor de archivos sin pedir ningún permiso.
 */
public final class Descargas {

    private Descargas() {
    }

    /** Escribe el contenido del archivo en el flujo que se le entrega. */
    public interface Contenido {
        void escribir(@NonNull OutputStream salida) throws IOException;
    }

    /** Resultado de guardar: dónde quedó y cómo volver a abrirlo. */
    public static final class Guardado {

        private final String nombre;

        @Nullable
        private final Uri uri;

        Guardado(String nombre, @Nullable Uri uri) {
            this.nombre = nombre;
            this.uri = uri;
        }

        public String nombre() {
            return nombre;
        }

        /**
         * Direccion del archivo, o null en versiones antiguas donde se escribió
         * directamente en disco y no hay un content:// que ofrecer.
         */
        @Nullable
        public Uri uri() {
            return uri;
        }
    }

    /**
     * Antes de Android 10 escribir en Descargas exige permiso; a partir de ahí,
     * MediaStore se encarga y no hace falta pedir nada.
     */
    public static boolean necesitaPermiso() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q;
    }

    /**
     * @param nombre nombre del archivo tal como debe aparecer en Descargas.
     * @throws IOException si no se pudo crear o escribir.
     */
    @NonNull
    public static Guardado guardar(@NonNull Context context, @NonNull String nombre,
                                   @NonNull String mime, @NonNull Contenido contenido)
            throws IOException {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? guardarConMediaStore(context, nombre, mime, contenido)
                : guardarEnDisco(nombre, contenido);
    }

    /**
     * La anotacion no es decorativa: el guard de version esta en {@link #guardar},
     * y desde aqui el analisis estatico no puede verlo. Sin ella, lint marca como
     * error el uso de MediaStore.Downloads, que solo existe desde Android 10.
     */
    @RequiresApi(api = Build.VERSION_CODES.Q)
    private static Guardado guardarConMediaStore(Context context, String nombre, String mime,
                                                 Contenido contenido) throws IOException {
        ContentResolver resolutor = context.getContentResolver();

        ContentValues datos = new ContentValues();
        datos.put(MediaStore.Downloads.DISPLAY_NAME, nombre);
        datos.put(MediaStore.Downloads.MIME_TYPE, mime);
        // Pendiente mientras se escribe: hasta que no se marca como listo, ninguna
        // otra app ve un archivo a medias.
        datos.put(MediaStore.Downloads.IS_PENDING, 1);

        Uri destino = resolutor.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, datos);
        if (destino == null) throw new IOException("No se pudo crear el archivo en Descargas");

        try {
            try (OutputStream salida = resolutor.openOutputStream(destino)) {
                if (salida == null) throw new IOException("No se pudo abrir el archivo");
                contenido.escribir(salida);
            }
        } catch (IOException | RuntimeException e) {
            // Sin esto quedaria una entrada pendiente e invisible ocupando espacio.
            resolutor.delete(destino, null, null);
            throw e;
        }

        ContentValues listo = new ContentValues();
        listo.put(MediaStore.Downloads.IS_PENDING, 0);
        resolutor.update(destino, listo, null, null);

        return new Guardado(nombre, destino);
    }

    private static Guardado guardarEnDisco(String nombre, Contenido contenido)
            throws IOException {
        File carpeta = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS);
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo acceder a la carpeta de descargas");
        }

        File archivo = new File(carpeta, nombre);
        try (OutputStream salida = new FileOutputStream(archivo)) {
            contenido.escribir(salida);
        }

        return new Guardado(nombre, null);
    }
}
