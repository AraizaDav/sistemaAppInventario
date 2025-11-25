package araiza.david.tuinventariomovil;

public class Producto {

    // Nuevos campos necesarios
    private String id;
    private String rutaImagen; // Para la foto

    // Tus campos originales
    private String nombre;
    private double precio;
    private int stock;
    private String descripcion;

    // Constructor Actualizado (¡OJO: Ahora recibe ID e Imagen!)
    public Producto(String id, String nombre, double precio, int stock, String descripcion, String rutaImagen) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
        this.stock = stock;
        this.descripcion = descripcion;
        this.rutaImagen = rutaImagen;
    }

    // --- GETTERS ---
    public String getId() { return id; } // <--- ESTE ES EL QUE FALTABA
    public String getRutaImagen() { return rutaImagen; }

    public String getNombre() { return nombre; }
    public double getPrecio() { return precio; }
    public int getStock() { return stock; }
    public String getDescripcion() { return descripcion; }

    // --- SETTERS ---
    public void setId(String id) { this.id = id; }
    public void setRutaImagen(String rutaImagen) { this.rutaImagen = rutaImagen; }

    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setPrecio(double precio) { this.precio = precio; }
    public void setStock(int stock) { this.stock = stock; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}