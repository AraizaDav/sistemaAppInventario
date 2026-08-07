package araiza.david.tuinventariomovil.data.api;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.TimeUnit;

import araiza.david.tuinventariomovil.BuildConfig;
import araiza.david.tuinventariomovil.data.Preferencias;
import okhttp3.ConnectionPool;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Punto unico de construccion del cliente HTTP.
 *
 * La direccion del servidor sale de {@link Preferencias}, asi que se puede cambiar
 * desde los ajustes sin recompilar; {@link #reiniciar()} rehace el cliente.
 *
 * El {@link OkHttpClient} se comparte con Glide para que las fotos viajen por las
 * mismas conexiones y con las mismas cabeceras que el resto de la API.
 */
public final class RetrofitClient {

    private static final String TAG = "RetrofitClient";

    private static volatile ApiService instancia;
    private static volatile OkHttpClient http;

    private RetrofitClient() {
    }

    public static ApiService api() {
        ApiService local = instancia;
        if (local == null) {
            synchronized (RetrofitClient.class) {
                local = instancia;
                if (local == null) {
                    local = instancia = construir();
                }
            }
        }
        return local;
    }

    /**
     * Cliente HTTP compartido. No depende de la direccion del servidor, asi que
     * sobrevive a un cambio de URL y conserva su pool de conexiones y su cache.
     */
    public static OkHttpClient http() {
        OkHttpClient local = http;
        if (local == null) {
            synchronized (RetrofitClient.class) {
                local = http;
                if (local == null) {
                    local = http = construirHttp();
                }
            }
        }
        return local;
    }

    /** Descarta el cliente actual: la proxima llamada usara la URL nueva. */
    public static void reiniciar() {
        synchronized (RetrofitClient.class) {
            instancia = null;
        }
    }

    private static OkHttpClient construirHttp() {
        OkHttpClient.Builder constructor = new OkHttpClient.Builder()
                // Los listados ya no arrastran imagenes en Base64, asi que las
                // lecturas son pequenas; el margen amplio de escritura se mantiene
                // porque al guardar un producto la foto si sube en el cuerpo.
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .connectionPool(new ConnectionPool(5, 5, TimeUnit.MINUTES))
                .addInterceptor(RetrofitClient::conCabecerasComunes);

        if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor log = new HttpLoggingInterceptor(m -> Log.d(TAG, m));
            log.setLevel(HttpLoggingInterceptor.Level.BASIC);
            constructor.addInterceptor(log);
        }

        return constructor.build();
    }

    private static ApiService construir() {
        Gson gson = new GsonBuilder()
                .serializeNulls()
                .create();

        return new Retrofit.Builder()
                .baseUrl(Preferencias.obtener().urlServidor())
                .client(http())
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(ApiService.class);
    }

    private static okhttp3.Response conCabecerasComunes(@NonNull okhttp3.Interceptor.Chain chain)
            throws java.io.IOException {
        Request original = chain.request();
        Request conCabeceras = original.newBuilder()
                // Los tuneles de desarrollo devuelven una pagina HTML de aviso en la
                // primera visita; sin estas cabeceras esa pagina llegaria en lugar
                // del JSON -o de los bytes de la foto- y el parseo fallaria.
                .header("ngrok-skip-browser-warning", "true")
                .header("X-Tunnel-Skip-AntiPhishing-Page", "true")
                .build();
        return chain.proceed(conCabeceras);
    }
}
