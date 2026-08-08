package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Una línea del historial de existencias de un producto.
 *
 * No es un kardex contable: responde a «aquí faltan tres, ¿quién los movió?» sin
 * tener que creerse la cifra a ciegas. Solo se registran los cambios de stock;
 * corregir el nombre o la foto no genera línea, o el historial sería ilegible.
 */
public final class MovimientoStock {

    @SerializedName("id")
    private int id;

    @SerializedName("stockAnterior")
    private int stockAnterior;

    @SerializedName("stockNuevo")
    private int stockNuevo;

    /** Instante en UTC, formato ISO-8601 tal como lo emite el servidor. */
    @SerializedName("fecha")
    private String fecha;

    @SerializedName("usuario")
    private String usuario;

    @SerializedName("nota")
    private String nota;

    /** Requerido por Gson. */
    public MovimientoStock() {
    }

    public MovimientoStock(int id, int stockAnterior, int stockNuevo, @Nullable String fecha,
                           @Nullable String usuario, @Nullable String nota) {
        this.id = id;
        this.stockAnterior = stockAnterior;
        this.stockNuevo = stockNuevo;
        this.fecha = fecha;
        this.usuario = usuario;
        this.nota = nota;
    }

    public int getId() {
        return id;
    }

    public int getStockAnterior() {
        return stockAnterior;
    }

    public int getStockNuevo() {
        return stockNuevo;
    }

    public String getFecha() {
        return fecha != null ? fecha : "";
    }

    public String getUsuario() {
        return usuario != null ? usuario : "";
    }

    public String getNota() {
        return nota != null ? nota : "";
    }

    /** Cuánto varió: positivo si entró mercancía, negativo si salió. */
    public int diferencia() {
        return stockNuevo - stockAnterior;
    }

    public boolean esEntrada() {
        return diferencia() > 0;
    }

    /** El primer movimiento de un producto, que es su alta en el inventario. */
    public boolean esAlta() {
        return stockAnterior == 0 && stockNuevo > 0 && "Alta".equalsIgnoreCase(getNota());
    }
}
