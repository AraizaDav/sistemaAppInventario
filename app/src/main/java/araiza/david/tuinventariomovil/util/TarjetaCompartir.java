package araiza.david.tuinventariomovil.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.FutureTarget;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import araiza.david.tuinventariomovil.BuildConfig;
import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.databinding.ShareFichaProductoBinding;

/**
 * Convierte la ficha de un producto en una imagen compartible.
 *
 * La tarjeta se infla con el contexto de la Activity, asi que hereda el tema en uso
 * y la imagen sale en claro u oscuro segun lo tenga configurado el usuario.
 */
public final class TarjetaCompartir {

    private static final String TAG = "TarjetaCompartir";

    /** Espera maxima por la foto; pasado ese punto la tarjeta sale sin ella. */
    private static final long TIEMPO_MAXIMO_FOTO_S = 15L;

    private static final String AUTORIDAD_FICHEROS =
            BuildConfig.APPLICATION_ID + ".fileprovider";

    /**
     * Ancho de composicion. Se dibuja siempre a este ancho en dp y despues se escala,
     * para que la tarjeta salga igual en cualquier densidad de pantalla.
     */
    private static final int ANCHO_COMPOSICION_DP = 360;

    /** Ancho final del PNG. Suficiente para verse nitido al ampliarlo. */
    private static final int ANCHO_SALIDA_PX = 1080;

    /** Lado maximo de la foto del producto dentro de la tarjeta. */
    private static final int LADO_FOTO_PX = 900;

    private TarjetaCompartir() {
    }

    public interface Resultado {
        void alTerminar(@Nullable Uri imagen, @Nullable String error);
    }

    /**
     * Genera la imagen y la deja lista para compartir.
     *
     * El reparto de trabajo importa: decodificar la foto y el codigo de barras es
     * lento y va en segundo plano, mientras que inflar y dibujar vistas tiene que
     * ocurrir en el hilo principal porque las View no son seguras entre hilos.
     */
    public static void generarAsync(@NonNull Activity actividad, @NonNull Producto producto,
                                    @NonNull Resultado resultado) {
        // Para escribir en disco basta el contexto de aplicacion; retener la Activity
        // en un hilo de fondo la mantendria viva despues de cerrarse.
        Context app = actividad.getApplicationContext();

        AppExecutors.enSegundoPlano(() -> {
            Bitmap foto = descargarFoto(app, producto);
            Bitmap codigo = CodigoBarras.generar(producto.getCodigo(), 900, 260);

            AppExecutors.enHiloPrincipal(() -> {
                if (actividad.isFinishing() || actividad.isDestroyed()) {
                    reciclar(foto, codigo);
                    return;
                }

                Bitmap tarjeta;
                try {
                    // Se dibuja con el contexto de la Activity y no con el de
                    // aplicacion: es el unico que lleva el tema elegido.
                    tarjeta = dibujar(actividad, producto, foto, codigo);
                } catch (RuntimeException | OutOfMemoryError e) {
                    resultado.alTerminar(null, e.getMessage());
                    return;
                } finally {
                    // Ya estan copiados en el lienzo.
                    reciclar(foto, codigo);
                }

                // Guardar en disco vuelve a ser trabajo de fondo.
                AppExecutors.enSegundoPlano(() -> {
                    try {
                        Uri uri = guardar(app, tarjeta, producto);
                        AppExecutors.enHiloPrincipal(() -> resultado.alTerminar(uri, null));
                    } catch (IOException | IllegalArgumentException e) {
                        AppExecutors.enHiloPrincipal(
                                () -> resultado.alTerminar(null, e.getMessage()));
                    } finally {
                        tarjeta.recycle();
                    }
                });
            });
        });
    }

    /**
     * Trae la foto del producto de forma sincrona.
     *
     * Aqui hace falta el Bitmap ya resuelto para dibujarlo en la tarjeta, asi que se
     * bloquea a proposito -estamos en un hilo de fondo-. Si la foto ya esta en la
     * cache de Glide no llega a haber peticion de red, y si no hay conexion se
     * devuelve null y la tarjeta sale con el icono de reserva.
     */
    @Nullable
    private static Bitmap descargarFoto(Context contexto, Producto producto) {
        if (!producto.tieneImagen()) return null;

        FutureTarget<Bitmap> peticion = Glide.with(contexto)
                .asBitmap()
                .load(Imagenes.url(producto))
                .signature(Imagenes.firma(producto))
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .fitCenter()
                .submit(LADO_FOTO_PX, LADO_FOTO_PX);

        try {
            // Se copia a proposito. El bitmap que entrega Glide sigue siendo suyo:
            // al liberar la peticion vuelve a su pool y puede reutilizarlo para otra
            // imagen, asi que dibujarlo -o reciclarlo- despues seria un error. La
            // copia es nuestra y se recicla con el resto de la tarjeta.
            Bitmap deGlide = peticion.get(TIEMPO_MAXIMO_FOTO_S, TimeUnit.SECONDS);
            if (deGlide == null) return null;

            Bitmap.Config formato = deGlide.getConfig() != null
                    ? deGlide.getConfig() : Bitmap.Config.ARGB_8888;
            return deGlide.copy(formato, false);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (ExecutionException | TimeoutException | OutOfMemoryError e) {
            Log.w(TAG, "No se pudo obtener la foto para la tarjeta", e);
            return null;
        } finally {
            // Sin esto Glide se queda con el bitmap reservado indefinidamente.
            Glide.with(contexto).clear(peticion);
        }
    }

    private static void reciclar(@Nullable Bitmap... bitmaps) {
        for (Bitmap bitmap : bitmaps) {
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        }
    }

    // ------------------------------------------------------------------- dibujo

    private static Bitmap dibujar(Context contexto, Producto producto,
                                  @Nullable Bitmap foto, @Nullable Bitmap codigo) {
        ShareFichaProductoBinding tarjeta =
                ShareFichaProductoBinding.inflate(LayoutInflater.from(contexto));

        rellenar(contexto, tarjeta, producto, foto, codigo);

        int anchoPx = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                ANCHO_COMPOSICION_DP, contexto.getResources().getDisplayMetrics());

        View raiz = tarjeta.getRoot();
        raiz.measure(
                View.MeasureSpec.makeMeasureSpec(anchoPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        raiz.layout(0, 0, raiz.getMeasuredWidth(), raiz.getMeasuredHeight());

        Bitmap lienzo = Bitmap.createBitmap(
                raiz.getMeasuredWidth(), raiz.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        raiz.draw(new Canvas(lienzo));

        return escalarASalida(lienzo);
    }

    private static void rellenar(Context contexto, ShareFichaProductoBinding tarjeta,
                                 Producto producto, @Nullable Bitmap foto,
                                 @Nullable Bitmap codigo) {
        tarjeta.tvNombre.setText(producto.getNombre());
        tarjeta.tvPrecio.setText(Ui.moneda(producto.getPrecio()));
        tarjeta.tvPrecioUnitario.setText(Ui.moneda(producto.getPrecio()));
        // Con la unidad, como en el listado y en la ficha: una tarjeta que dice
        // "8" donde la app dice "8 cajas" siembra la duda de cual es la buena.
        tarjeta.tvStock.setText(Unidades.cantidad(contexto, producto.getStock(),
                producto.unidadMedida()));

        String descripcion = producto.getDescripcion();
        tarjeta.tvDescripcion.setText(descripcion);
        tarjeta.tvDescripcion.setVisibility(descripcion.isEmpty() ? View.GONE : View.VISIBLE);

        if (foto != null) {
            tarjeta.imgProducto.setImageBitmap(foto);
        } else {
            tarjeta.imgProducto.setImageResource(R.drawable.img_sin_foto);
        }

        if (codigo != null) {
            tarjeta.imgCodigoBarras.setImageBitmap(codigo);
            tarjeta.imgCodigoBarras.setVisibility(View.VISIBLE);
        }
        tarjeta.tvCodigo.setText(producto.getCodigo().isEmpty()
                ? contexto.getString(R.string.sin_codigo) : producto.getCodigo());
        tarjeta.tarjetaCodigo.setVisibility(
                producto.getCodigo().isEmpty() ? View.GONE : View.VISIBLE);

        pintarAvisoDeStock(contexto, tarjeta.tvAvisoStock, producto.getStock());

        tarjeta.tvFecha.setText(
                new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date()));
    }

    private static void pintarAvisoDeStock(Context contexto, TextView aviso, int stock) {
        int umbral = Preferencias.obtener().umbralStockBajo();

        if (stock <= 0) {
            aviso.setVisibility(View.VISIBLE);
            aviso.setText(R.string.aviso_agotado);
            aviso.setTextColor(contexto.getColor(R.color.estado_agotado));
        } else if (stock <= umbral) {
            aviso.setVisibility(View.VISIBLE);
            aviso.setText(contexto.getResources().getQuantityString(
                    R.plurals.aviso_stock_bajo, umbral, umbral));
            aviso.setTextColor(contexto.getColor(R.color.estado_bajo));
        } else {
            aviso.setVisibility(View.GONE);
        }
    }

    /** Sube la tarjeta a un ancho fijo para que no dependa de la pantalla del movil. */
    private static Bitmap escalarASalida(Bitmap original) {
        if (original.getWidth() == ANCHO_SALIDA_PX) return original;

        float factor = (float) ANCHO_SALIDA_PX / original.getWidth();
        int alto = Math.round(original.getHeight() * factor);
        Bitmap escalada = Bitmap.createScaledBitmap(original, ANCHO_SALIDA_PX, alto, true);
        if (escalada != original) original.recycle();
        return escalada;
    }

    // ----------------------------------------------------------------- guardado

    private static Uri guardar(Context contexto, Bitmap tarjeta, Producto producto)
            throws IOException {
        File carpeta = new File(contexto.getFilesDir(), "compartidos");
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta de compartidos");
        }

        // Solo se conserva la ultima tarjeta: las anteriores ya se enviaron.
        File[] previas = carpeta.listFiles();
        if (previas != null) {
            for (File vieja : previas) {
                //noinspection ResultOfMethodCallIgnored
                vieja.delete();
            }
        }

        File archivo = new File(carpeta,
                "producto_" + (producto.getId() != null ? producto.getId() : 0) + ".png");
        try (OutputStream salida = new FileOutputStream(archivo)) {
            tarjeta.compress(Bitmap.CompressFormat.PNG, 100, salida);
        }

        return FileProvider.getUriForFile(contexto.getApplicationContext(),
                AUTORIDAD_FICHEROS, archivo);
    }

    /** Imagen mas el pie de texto que la acompaña en el chat. */
    public static Intent intentDeCompartir(@NonNull Context contexto, @NonNull Uri imagen,
                                           @NonNull Producto producto) {
        String pie = contexto.getString(R.string.compartir_pie,
                producto.getNombre(),
                producto.getId() != null ? String.valueOf(producto.getId()) : "—",
                contexto.getResources().getQuantityString(
                        R.plurals.conteo_unidades, producto.getStock(), producto.getStock()));

        Intent envio = new Intent(Intent.ACTION_SEND);
        envio.setType("image/png");
        envio.putExtra(Intent.EXTRA_STREAM, imagen);
        envio.putExtra(Intent.EXTRA_TEXT, pie);
        envio.putExtra(Intent.EXTRA_SUBJECT, producto.getNombre());
        envio.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return envio;
    }
}
