package araiza.david.tuinventariomovil;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

import araiza.david.tuinventariomovil.db.DbProductos;

public class EditView extends AppCompatActivity {

    EditText txtNombre, txtPrecio, txtStock, txtDescripcion;
    ImageView imagenProducto;
    ImageButton btnAtrasEditar;
    Button btnGuardarCambios, btnEliminar;

    String idProducto;
    DbProductos dbProductos;

    String rutaImagenNueva = null;
    String rutaImagenActualDB = null;

    Uri uriFotoCamara = null;
    String currentPhotoPathCamara;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form_editar_producto);

        // Vinculación
        imagenProducto = findViewById(R.id.imagenProducto);
        txtNombre = findViewById(R.id.txtNombre);
        txtPrecio = findViewById(R.id.txtPrecio);
        txtStock = findViewById(R.id.txtStock);
        txtDescripcion = findViewById(R.id.txtDescripcion);
        btnAtrasEditar = findViewById(R.id.btnAtrasUser);
        btnGuardarCambios = findViewById(R.id.btnEditar);
        btnEliminar = findViewById(R.id.btnEliminar);

        // Configuración inicial de textos
        btnGuardarCambios.setText("Actualizar");
        btnEliminar.setText("Eliminar");

        dbProductos = new DbProductos(this);

        // --- VALIDACIÓN DE ID RECIBIDO ---
        if (getIntent().hasExtra("ID_ENVIADO")) {
            idProducto = getIntent().getStringExtra("ID_ENVIADO");
            if (idProducto == null || idProducto.isEmpty()) {
                Toast.makeText(this, "Error: ID de producto inválido", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            llenarDatos(idProducto);
        } else {
            Toast.makeText(this, "Error: No se recibió ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        imagenProducto.setOnClickListener(v -> mostrarDialogoOpciones());

        btnGuardarCambios.setOnClickListener(v -> guardarCambios());

        btnEliminar.setOnClickListener(v -> confirmarEliminacion());

        btnAtrasEditar.setOnClickListener(v -> finish());
    }

    private void guardarCambios() {
        String nombre = txtNombre.getText().toString().trim();
        String precioTexto = txtPrecio.getText().toString().trim();
        String stockTexto = txtStock.getText().toString().trim();
        String descripcion = txtDescripcion.getText().toString().trim();

        if (nombre.isEmpty() || precioTexto.isEmpty() || stockTexto.isEmpty()) {
            Toast.makeText(this, "El nombre, precio y stock son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Float precioNum = Float.parseFloat(precioTexto);
            Integer stockNum = Integer.parseInt(stockTexto);

            String rutaFinal = (rutaImagenNueva != null) ? rutaImagenNueva : rutaImagenActualDB;

            boolean correcto = dbProductos.editarProducto(idProducto, nombre, precioNum, stockNum, descripcion, rutaFinal);

            if (correcto) {
                Toast.makeText(this, "Producto Actualizado", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "No se pudo actualizar la base de datos", Toast.LENGTH_SHORT).show();
            }

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Error: Precio o Stock deben ser números válidos", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmarEliminacion() {
        new AlertDialog.Builder(EditView.this)
                .setTitle("Eliminar Definitivamente")
                .setMessage("¿Deseas eliminar este producto del inventario?")
                .setPositiveButton("SÍ, ELIMINAR", (dialog, i) -> {
                    if (dbProductos.eliminarProducto(idProducto)) {
                        Toast.makeText(EditView.this, "Producto eliminado", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(EditView.this, "Error al eliminar", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void llenarDatos(String id) {
        Cursor cursor = dbProductos.obtenerProductoPorId(id);
        if (cursor != null && cursor.moveToFirst()) {
            txtNombre.setText(cursor.getString(1));
            txtPrecio.setText(cursor.getString(2));
            txtStock.setText(cursor.getString(3));
            txtDescripcion.setText(cursor.getString(4));

            rutaImagenActualDB = cursor.getString(6); // Asumiendo que índice 6 es ruta

            Glide.with(this)
                    .load(rutaImagenActualDB)
                    .placeholder(android.R.drawable.ic_menu_camera)
                    .error(android.R.drawable.ic_menu_camera)
                    .into(imagenProducto);

            cursor.close();
        } else {
            Toast.makeText(this, "Producto no encontrado en BD", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    // --- MÉTODOS DE CÁMARA E IMAGEN (Sin cambios mayores, solo limpieza) ---

    private void mostrarDialogoOpciones() {
        CharSequence[] opciones = {"Tomar Foto", "Galería", "Cancelar"};
        new AlertDialog.Builder(this)
                .setTitle("Cambiar Imagen")
                .setItems(opciones, (dialog, item) -> {
                    if (item == 0) abrirCamara();
                    else if (item == 1) abrirGaleria();
                    else dialog.dismiss();
                }).show();
    }

    private void abrirCamara() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 100);
            return;
        }
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) {
            try {
                File archivoFoto = crearArchivoImagen();
                if (archivoFoto != null) {
                    uriFotoCamara = FileProvider.getUriForFile(this, "araiza.david.tuinventariomovil.fileprovider", archivoFoto);
                    intent.putExtra(MediaStore.EXTRA_OUTPUT, uriFotoCamara);
                    launcherCamara.launch(intent);
                }
            } catch (IOException ex) {
                Toast.makeText(this, "Error al crear archivo de imagen", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private File crearArchivoImagen() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        File storageDir = getFilesDir();
        File image = File.createTempFile("JPEG_" + timeStamp + "_", ".jpg", storageDir);
        currentPhotoPathCamara = image.getAbsolutePath();
        return image;
    }

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        launcherGaleria.launch(intent);
    }

    ActivityResultLauncher<Intent> launcherCamara = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    Glide.with(this).load(currentPhotoPathCamara).into(imagenProducto);
                    rutaImagenNueva = currentPhotoPathCamara;
                }
            }
    );

    ActivityResultLauncher<Intent> launcherGaleria = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uriSeleccionada = result.getData().getData();
                    String rutaLocal = copiarImagenAGaleriaLocal(uriSeleccionada);
                    if (rutaLocal != null) {
                        Glide.with(this).load(rutaLocal).into(imagenProducto);
                        rutaImagenNueva = rutaLocal;
                    }
                }
            }
    );

    private String copiarImagenAGaleriaLocal(Uri uriSource) {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            File destFile = new File(getFilesDir(), "JPEG_" + timeStamp + ".jpg");

            java.io.InputStream inputStream = getContentResolver().openInputStream(uriSource);
            java.io.FileOutputStream outputStream = new java.io.FileOutputStream(destFile);

            byte[] buffer = new byte[1024];
            int length;
            while ((inputStream != null) && ((length = inputStream.read(buffer)) > 0)) {
                outputStream.write(buffer, 0, length);
            }
            if (inputStream != null) inputStream.close();
            outputStream.close();
            return destFile.getAbsolutePath();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}