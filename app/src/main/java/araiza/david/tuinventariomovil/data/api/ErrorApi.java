package araiza.david.tuinventariomovil.data.api;

import android.util.Log;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.annotations.SerializedName;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLException;

import okhttp3.ResponseBody;
import retrofit2.Response;

/** Traduce fallos HTTP y de red a mensajes que el usuario pueda entender. */
public final class ErrorApi {

    private static final String TAG = "ErrorApi";

    /** Tope al leer el cuerpo de error: no vale la pena traerse una página entera. */
    private static final int MAXIMO_CUERPO = 4_096;

    private static final Gson GSON = new Gson();

    private ErrorApi() {
    }

    public static String deRespuesta(Response<?> respuesta) {
        // El servidor explica el motivo concreto ("ese código ya existe", "alguien
        // modificó este producto"...). Es mucho más útil que un texto genérico.
        String delServidor = mensajeDelCuerpo(respuesta.errorBody());
        if (delServidor != null) return delServidor;

        int codigo = respuesta.code();
        if (codigo == 400) return "Datos inválidos. Revisa el formulario.";
        if (codigo == 401 || codigo == 403) return "Usuario o contraseña incorrectos.";
        if (codigo == 404) return "No se encontró el recurso en el servidor.";
        if (codigo == 409) return "Alguien cambió este producto mientras lo editabas.";
        if (codigo == 413) return "La imagen es demasiado grande para el servidor.";
        if (codigo >= 500) return "Error del servidor. Inténtalo más tarde.";
        return "Error inesperado (" + codigo + ").";
    }

    public static String deFallo(@Nullable Throwable t) {
        if (t instanceof SocketTimeoutException) {
            return "El servidor tardó demasiado en responder.";
        }
        if (t instanceof UnknownHostException) {
            return "Sin conexión. Revisa tu red o la dirección del servidor.";
        }
        if (t instanceof SSLException) {
            return "Error de seguridad en la conexión con el servidor.";
        }
        if (t instanceof IOException) {
            return "No se pudo conectar con el servidor.";
        }
        return "Ocurrió un error inesperado.";
    }

    @Nullable
    private static String mensajeDelCuerpo(@Nullable ResponseBody cuerpo) {
        if (cuerpo == null) return null;
        try {
            String texto = cuerpo.string();
            if (texto.isEmpty() || texto.length() > MAXIMO_CUERPO) return null;

            CuerpoError error = GSON.fromJson(texto, CuerpoError.class);
            if (error == null) return null;

            String mensaje = error.mensaje != null ? error.mensaje : error.title;
            return mensaje != null && !mensaje.trim().isEmpty() ? mensaje.trim() : null;
        } catch (IOException | JsonSyntaxException | IllegalStateException e) {
            // Que el cuerpo no sea el JSON esperado no es motivo para tapar el error
            // original: se cae al mensaje por código HTTP.
            Log.d(TAG, "Cuerpo de error no interpretable", e);
            return null;
        }
    }

    /** Las dos formas en que el backend describe un fallo. */
    private static final class CuerpoError {

        @SerializedName("mensaje")
        String mensaje;

        /** ProblemDetails de ASP.NET Core. */
        @SerializedName("title")
        String title;
    }
}
