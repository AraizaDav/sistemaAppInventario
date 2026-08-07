package araiza.david.tuinventariomovil.util;

import android.content.Context;
import android.util.Base64;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.bumptech.glide.GlideBuilder;
import com.bumptech.glide.Priority;
import com.bumptech.glide.Registry;
import com.bumptech.glide.annotation.GlideModule;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.Options;
import com.bumptech.glide.load.data.DataFetcher;
import com.bumptech.glide.load.engine.bitmap_recycle.LruBitmapPool;
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory;
import com.bumptech.glide.load.engine.cache.LruResourceCache;
import com.bumptech.glide.load.engine.cache.MemorySizeCalculator;
import com.bumptech.glide.integration.okhttp3.OkHttpUrlLoader;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.ModelLoader;
import com.bumptech.glide.load.model.ModelLoaderFactory;
import com.bumptech.glide.load.model.MultiModelLoaderFactory;
import com.bumptech.glide.module.AppGlideModule;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.signature.ObjectKey;

import araiza.david.tuinventariomovil.data.api.RetrofitClient;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/**
 * Configuracion de Glide para la app.
 *
 * Cubre dos origenes de foto: las que ya estan guardadas en el servidor, que se
 * descargan por su propia direccion con el cliente HTTP compartido, y la que el
 * usuario acaba de hacer con la camara, que todavia no se ha subido y solo existe
 * como {@link ImagenBase64} en memoria.
 */
@GlideModule
public final class GlideBase64Module extends AppGlideModule {

    /** Espacio maximo para las fotos guardadas en disco. */
    private static final long TAMANO_CACHE_DISCO = 96L * 1024 * 1024;

    @Override
    public void applyOptions(@NonNull Context context, @NonNull GlideBuilder builder) {
        MemorySizeCalculator calculador = new MemorySizeCalculator.Builder(context)
                .setMemoryCacheScreens(2f)
                .build();
        builder.setMemoryCache(new LruResourceCache(calculador.getMemoryCacheSize()));
        builder.setBitmapPool(new LruBitmapPool(calculador.getBitmapPoolSize()));
        builder.setDefaultRequestOptions(new RequestOptions().format(
                com.bumptech.glide.load.DecodeFormat.PREFER_RGB_565));

        // Las fotos ahora se descargan aparte, asi que esta cache es lo unico que
        // permite verlas sin conexion. 96 MB dan margen a un inventario grande sin
        // comerse el almacenamiento del movil.
        builder.setDiskCache(new InternalCacheDiskCacheFactory(context, TAMANO_CACHE_DISCO));
    }

    @Override
    public void registerComponents(@NonNull Context context, @NonNull Glide glide,
                                   @NonNull Registry registry) {
        registry.prepend(ImagenBase64.class, InputStream.class, new Factory());

        // Las fotos se descargan por el mismo cliente que el resto de la API: asi
        // reutilizan sus conexiones y, sobre todo, llevan las cabeceras que evitan
        // la pagina de aviso de los tuneles de desarrollo. Se pasa una fabrica en
        // lugar del cliente para que cambiar la direccion del servidor en los
        // ajustes no deje a Glide con el cliente viejo.
        registry.replace(GlideUrl.class, InputStream.class,
                new OkHttpUrlLoader.Factory(peticion -> RetrofitClient.http().newCall(peticion)));
    }

    @Override
    public boolean isManifestParsingEnabled() {
        return false;
    }

    private static final class Factory implements ModelLoaderFactory<ImagenBase64, InputStream> {

        @NonNull
        @Override
        public ModelLoader<ImagenBase64, InputStream> build(
                @NonNull MultiModelLoaderFactory multiFactory) {
            return new Base64Loader();
        }

        @Override
        public void teardown() {
            // Sin recursos que liberar.
        }
    }

    private static final class Base64Loader implements ModelLoader<ImagenBase64, InputStream> {

        @Override
        public LoadData<InputStream> buildLoadData(@NonNull ImagenBase64 modelo, int ancho,
                                                   int alto, @NonNull Options opciones) {
            return new LoadData<>(new ObjectKey(modelo.clave()), new Base64Fetcher(modelo));
        }

        @Override
        public boolean handles(@NonNull ImagenBase64 modelo) {
            return !modelo.vacia();
        }
    }

    private static final class Base64Fetcher implements DataFetcher<InputStream> {

        private final ImagenBase64 modelo;
        private InputStream flujo;

        Base64Fetcher(ImagenBase64 modelo) {
            this.modelo = modelo;
        }

        @Override
        public void loadData(@NonNull Priority prioridad,
                             @NonNull DataCallback<? super InputStream> callback) {
            try {
                byte[] bytes = Base64.decode(modelo.base64Limpio(), Base64.DEFAULT);
                flujo = new ByteArrayInputStream(bytes);
                callback.onDataReady(flujo);
            } catch (IllegalArgumentException e) {
                callback.onLoadFailed(e);
            }
        }

        @Override
        public void cleanup() {
            if (flujo != null) {
                try {
                    flujo.close();
                } catch (Exception ignorada) {
                    // Cerrar un ByteArrayInputStream no puede fallar de forma util.
                }
                flujo = null;
            }
        }

        @Override
        public void cancel() {
            // La decodificacion es inmediata; no hay nada que cancelar.
        }

        @NonNull
        @Override
        public Class<InputStream> getDataClass() {
            return InputStream.class;
        }

        @NonNull
        @Override
        public DataSource getDataSource() {
            return DataSource.LOCAL;
        }
    }
}
