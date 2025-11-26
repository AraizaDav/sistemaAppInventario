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

import com.bumptech.glide.Glide; // IMPORTANTE: Usamos Glide aquí también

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

    String rutaImagenNueva = null; // Foto nueva (si la toma)
    String rutaImagenActualDB = null; // Foto que ya tenía (respaldo)

    Uri uriFotoCamara = null;
    String currentPhotoPathCamara;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form_editar_producto);

        imagenProducto = findViewById(R.id.imagenProducto);
        txtNombre = findViewById(R.id.txtNombre);
        txtPrecio = findViewById(R.id.txtPrecio);
        txtStock = findViewById(R.id.txtStock);
        txtDescripcion = findViewById(R.id.txtDescripcion);
        btnAtrasEditar = findViewById(R.id.btnAtrasUser);

        btnGuardarCambios = findViewById(R.id.btnEditarProducto);
        btnGuardarCambios.setText("Actualizar");

        btnEliminar = findViewById(R.id.btnEliminar);
        btnEliminar.setText("Eliminar");

        dbProductos = new DbProductos(this);

        // 1. RECUPERAR DATOS
        if (getIntent().hasExtra("ID_ENVIADO")) {
            idProducto = getIntent().getStringExtra("ID_ENVIADO");
            llenarDatos(idProducto);
        } else {
            Toast.makeText(this, "Error: No se recibió ID", Toast.LENGTH_SHORT).show();
            finish();
        }

        // Listener para cambiar foto
        imagenProducto.setOnClickListener(v -> mostrarDialogoOpciones());

        // 2. BOTÓN ACTUALIZAR
        btnGuardarCambios.setOnClickListener(v -> {
            String nombre = txtNombre.getText().toString().trim();
            String precioTexto = txtPrecio.getText().toString().trim();
            String stockTexto = txtStock.getText().toString().trim();
            String descripcion = txtDescripcion.getText().toString().trim();

            if (nombre.isEmpty() || precioTexto.isEmpty() || stockTexto.isEmpty()) {
                Toast.makeText(this, "Llena los campos obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                Float precioNum = Float.parseFloat(precioTexto);
                Integer stockNum = Integer.parseInt(stockTexto);

                // LÓGICA DE PROTECCIÓN DE IMAGEN
                // Si el usuario NO tomó foto nueva (null), usamos la que ya tenía en la BD.
                String rutaFinalParaGuardar;
                if (rutaImagenNueva != null) {
                    rutaFinalParaGuardar = rutaImagenNueva; // Tomó foto nueva
                } else {
                    rutaFinalParaGuardar = rutaImagenActualDB; // Mantenemos la vieja
                }

                boolean correcto = dbProductos.editarProducto(
                        idProducto,
                        nombre,
                        precioNum,
                        stockNum,
                        descripcion,
                        rutaFinalParaGuardar // Enviamos la ruta correcta
                );

                if (correcto) {
                    Toast.makeText(this, "Producto Actualizado", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(this, "Error al actualizar en BD", Toast.LENGTH_SHORT).show();
                }

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Precio o Stock inválidos", Toast.LENGTH_SHORT).show();
            }
        });

        // 3. BOTÓN ELIMINAR
        btnEliminar.setOnClickListener(v -> {
            new AlertDialog.Builder(EditView.this)
                    .setTitle("Eliminar Definitivamente")
                    .setMessage("¿Deseas eliminar este producto?")
                    .setPositiveButton("SÍ, ELIMINAR", (dialogInterface, i) -> {

                        // Opcional: Borrar foto física para no llenar el celular de basura
                        // borrarFotoFisicaSiExiste(idProducto);

                        if (dbProductos.eliminarProducto(idProducto)) {
                            Toast.makeText(EditView.this, "Se eliminó correctamente", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(EditView.this, "Error al eliminar", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("NO", (dialog, i) -> dialog.dismiss())
                    .show();
        });

        btnAtrasEditar.setOnClickListener(v -> finish());
    }

    private void llenarDatos(String id) {
        Cursor cursor = dbProductos.obtenerProductoPorId(id);
        if (cursor != null && cursor.moveToFirst()) {
            txtNombre.setText(cursor.getString(1));
            txtPrecio.setText(cursor.getString(2));
            txtStock.setText(cursor.getString(3));
            txtDescripcion.setText(cursor.getString(4));

            // Guardamos la ruta actual en la variable de respaldo
            rutaImagenActualDB = cursor.getString(6);

            // Cargamos la imagen con GLIDE (Más rápido y seguro)
            Glide.with(this)
                    .load(rutaImagenActualDB)
                    .placeholder(android.R.drawable.ic_menu_camera) // Imagen mientras carga
                    .error(android.R.drawable.ic_menu_camera) // Imagen si falla o es null
                    .into(imagenProducto);

            cursor.close();
        } else {
            Toast.makeText(this, "No se encontraron datos", Toast.LENGTH_SHORT).show();
        }
    }

    private void mostrarDialogoOpciones() {
        CharSequence[] opciones = {"Tomar Foto HD", "Galería", "Cancelar"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Cambiar Imagen");
        builder.setItems(opciones, (dialog, item) -> {
            if (opciones[item].equals("Tomar Foto HD")) {
                abrirCamara();
            } else if (opciones[item].equals("Galería")) {
                abrirGaleria();
            } else {
                dialog.dismiss();
            }
        });
        builder.show();
    }

    private void abrirCamara() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 100);
            return;
        }
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) {
            File archivoFoto = null;
            try {
                archivoFoto = crearArchivoImagen();
            } catch (IOException ex) {
                Toast.makeText(this, "Error creando archivo", Toast.LENGTH_SHORT).show();
            }
            if (archivoFoto != null) {
                uriFotoCamara = FileProvider.getUriForFile(this,
                        "araiza.david.tuinventariomovil.fileprovider",
                        archivoFoto);
                intent.putExtra(MediaStore.EXTRA_OUTPUT, uriFotoCamara);
                launcherCamara.launch(intent);
            }
        }
    }

    private File crearArchivoImagen() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getFilesDir();
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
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
                    // Actualizamos la vista con Glide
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
                        // Actualizamos la vista con Glide
                        Glide.with(this).load(rutaLocal).into(imagenProducto);
                        rutaImagenNueva = rutaLocal;
                    }
                }
            }
    );

    private String copiarImagenAGaleriaLocal(Uri uriSource) {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String imageFileName = "JPEG_" + timeStamp + ".jpg";

            File storageDir = getFilesDir();
            File destFile = new File(storageDir, imageFileName);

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