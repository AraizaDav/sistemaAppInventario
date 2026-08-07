package araiza.david.tuinventariomovil.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Convierte la foto elegida por el usuario en el Base64 que espera el backend.
 *
 * Todo el trabajo pesado corre fuera del hilo principal y el bitmap se submuestrea
 * al decodificar: una foto de 12 MP cargada entera son ~48 MB en memoria y provocaba
 * OutOfMemory en gama media.
 */
public final class ImagenUtil {

    private static final String TAG = "ImagenUtil";

    /** Lado maximo de la imagen enviada al servidor. */
    private static final int LADO_MAXIMO = 800;

    /** Calidad JPEG: equilibrio entre nitidez y tamano del JSON. */
    private static final int CALIDAD_JPEG = 75;

    private ImagenUtil() {
    }

    public interface Resultado {
        void alTerminar(@Nullable String base64);
    }

    /** Procesa la imagen en segundo plano y entrega el Base64 en el hilo principal. */
    public static void comprimirAsync(@NonNull Context context, @NonNull Uri uri,
                                      @NonNull Resultado resultado) {
        Context app = context.getApplicationContext();
        AppExecutors.enSegundoPlano(() -> {
            String base64 = comprimir(app, uri);
            AppExecutors.enHiloPrincipal(() -> resultado.alTerminar(base64));
        });
    }

    @Nullable
    private static String comprimir(Context context, Uri uri) {
        try {
            BitmapFactory.Options medida = new BitmapFactory.Options();
            medida.inJustDecodeBounds = true;
            try (InputStream in = abrir(context, uri)) {
                if (in == null) return null;
                BitmapFactory.decodeStream(in, null, medida);
            }
            if (medida.outWidth <= 0 || medida.outHeight <= 0) return null;

            BitmapFactory.Options opciones = new BitmapFactory.Options();
            opciones.inSampleSize = calcularSubmuestreo(medida.outWidth, medida.outHeight);

            Bitmap bitmap;
            try (InputStream in = abrir(context, uri)) {
                if (in == null) return null;
                bitmap = BitmapFactory.decodeStream(in, null, opciones);
            }
            if (bitmap == null) return null;

            bitmap = escalar(bitmap);
            bitmap = corregirOrientacion(context, uri, bitmap);

            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida);
            bitmap.recycle();

            // NO_WRAP: sin saltos de linea el payload es mas pequeno y no hay
            // sorpresas al deserializarlo en el servidor.
            return Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP);
        } catch (IOException | OutOfMemoryError e) {
            Log.e(TAG, "No se pudo procesar la imagen", e);
            return null;
        }
    }

    @Nullable
    private static InputStream abrir(Context context, Uri uri) throws IOException {
        return context.getContentResolver().openInputStream(uri);
    }

    /** Potencia de dos que deja la imagen apenas por encima del lado maximo. */
    private static int calcularSubmuestreo(int ancho, int alto) {
        return submuestreoHasta(ancho, alto, LADO_MAXIMO);
    }

    private static int submuestreoHasta(int ancho, int alto, int ladoMaximo) {
        int muestreo = 1;
        int mayor = Math.max(ancho, alto);
        while (mayor / (muestreo * 2) >= ladoMaximo) {
            muestreo *= 2;
        }
        return muestreo;
    }

    private static Bitmap escalar(Bitmap original) {
        int ancho = original.getWidth();
        int alto = original.getHeight();
        if (ancho <= LADO_MAXIMO && alto <= LADO_MAXIMO) return original;

        float factor = Math.min((float) LADO_MAXIMO / ancho, (float) LADO_MAXIMO / alto);
        Bitmap escalado = Bitmap.createScaledBitmap(original,
                Math.round(ancho * factor), Math.round(alto * factor), true);
        if (escalado != original) original.recycle();
        return escalado;
    }

    private static Bitmap corregirOrientacion(Context context, Uri uri, Bitmap bitmap) {
        int grados;
        try (InputStream in = abrir(context, uri)) {
            if (in == null) return bitmap;
            int orientacion = new ExifInterface(in)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientacion) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    grados = 90;
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    grados = 180;
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    grados = 270;
                    break;
                default:
                    return bitmap;
            }
        } catch (IOException e) {
            return bitmap;
        }

        Matrix matriz = new Matrix();
        matriz.postRotate(grados);
        Bitmap rotado = Bitmap.createBitmap(bitmap, 0, 0,
                bitmap.getWidth(), bitmap.getHeight(), matriz, true);
        if (rotado != bitmap) bitmap.recycle();
        return rotado;
    }
}
