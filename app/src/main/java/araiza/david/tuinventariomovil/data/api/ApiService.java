package araiza.david.tuinventariomovil.data.api;

import java.util.List;

import araiza.david.tuinventariomovil.data.model.Inventario;
import araiza.david.tuinventariomovil.data.model.InventarioRequest;
import araiza.david.tuinventariomovil.data.model.LoginRequest;
import araiza.david.tuinventariomovil.data.model.LoginResponse;
import araiza.david.tuinventariomovil.data.model.MovimientoStock;
import araiza.david.tuinventariomovil.data.model.PaginaProductos;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ProductoRequest;
import araiza.david.tuinventariomovil.data.model.VersionInventario;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    /**
     * Firma del estado del inventario. La consulta el sondeo periódico para decidir
     * si hace falta descargar algo, en vez de bajar la lista entera cada vez.
     */
    @GET("api/productos/version")
    Call<VersionInventario> obtenerVersion(@Query("inventario") int inventario);

    @GET("api/productos")
    Call<PaginaProductos> obtenerProductos(@Query("inventario") int inventario,
                                           @Query("pagina") int pagina,
                                           @Query("tamano") int tamano);

    @GET("api/productos/papelera")
    Call<PaginaProductos> obtenerProductosEnPapelera(@Query("inventario") int inventario,
                                                     @Query("pagina") int pagina,
                                                     @Query("tamano") int tamano);

    @GET("api/productos/{id}")
    Call<Producto> obtenerProductoPorId(@Path("id") Integer id);

    /** Historial de existencias del producto, de lo mas reciente hacia atras. */
    @GET("api/productos/{id}/movimientos")
    Call<List<MovimientoStock>> obtenerMovimientos(@Path("id") Integer id,
                                                   @Query("limite") int limite);

    @POST("api/productos")
    Call<Producto> crearProducto(@Body ProductoRequest producto);

    @PUT("api/productos/{id}")
    Call<Producto> actualizarProducto(@Path("id") Integer id, @Body ProductoRequest producto);

    @PUT("api/productos/MoverAPapelera/{id}")
    Call<Void> moverAPapelera(@Path("id") Integer id);

    @PUT("api/productos/Restaurar/{id}")
    Call<Void> restaurarProducto(@Path("id") Integer id);

    @DELETE("api/productos/Definitivo/{id}")
    Call<Void> eliminarDefinitivamente(@Path("id") Integer id);

    // ------------------------------------------------------------- inventarios

    @GET("api/inventarios")
    Call<List<Inventario>> obtenerInventarios();

    @POST("api/inventarios")
    Call<Inventario> crearInventario(@Body InventarioRequest peticion);

    @PUT("api/inventarios/{id}")
    Call<Void> renombrarInventario(@Path("id") int id, @Body InventarioRequest peticion);

    @DELETE("api/inventarios/{id}")
    Call<Void> eliminarInventario(@Path("id") int id);

    @POST("api/usuarios/login")
    Call<LoginResponse> validarLogin(@Body LoginRequest request);
}
