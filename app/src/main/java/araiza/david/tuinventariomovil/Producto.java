package araiza.david.tuinventariomovil;

public class Producto {

    private String id;
    private String nombre;
    private double precio;
    private int stock;
    private String descripcion;
    private String codigo; // <--- NUEVO CAMPO
    private String rutaImagen;

    // CONSTRUCTOR ACTUALIZADO (Ahora recibe 'codigo')
    public Producto(String id, String nombre, double precio, int stock, String descripcion, String codigo, String rutaImagen) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
        this.stock = stock;
        this.descripcion = descripcion;
        this.codigo = codigo; // <--- ASIGNACIÓN
        this.rutaImagen = rutaImagen;
    }

    // GETTERS
    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public double getPrecio() { return precio; }
    public int getStock() { return stock; }
    public String getDescripcion() { return descripcion; }
    public String getCodigo() { return codigo; } // <--- NUEVO GETTER
    public String getRutaImagen() { return rutaImagen; }
}