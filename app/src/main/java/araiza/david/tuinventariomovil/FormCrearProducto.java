package araiza.david.tuinventariomovil;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

import araiza.david.tuinventariomovil.db.DbProductos;

public class FormCrearProducto extends AppCompatActivity {

    Button btnCrearProducto, btnCancelarCrear;
    ImageButton btnEscanear;
    ImageView imagenProducto;
    EditText txtNombre, txtPrecio, txtStock, txtDescripcion, txtCodeBarras;

    String rutaImagen = null;
    Uri uriFotoCamara = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form_crear_producto);

        btnCrearProducto = findViewById(R.id.btnCrearProducto);
        btnCancelarCrear = findViewById(R.id.btnCancelarCrear);
        btnEscanear = findViewById(R.id.btnEscanear);
        imagenProducto = findViewById(R.id.imagenProducto);
        txtNombre = findViewById(R.id.txtNombre);
        txtPrecio = findViewById(R.id.txtPrecio);
        txtStock = findViewById(R.id.txtStock);
        txtDescripcion = findViewById(R.id.txtDescripcion);
        txtCodeBarras = findViewById(R.id.txtCodeBarras);

        imagenProducto.setOnClickListener(v -> mostrarDialogoOpciones());

        btnEscanear.setOnClickListener(v -> {
            IntentIntegrator integrator = new IntentIntegrator(FormCrearProducto.this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
            integrator.setPrompt("Escanea el código del producto");
            integrator.setCameraId(0);
            integrator.setBeepEnabled(true);
            integrator.setBarcodeImageEnabled(false);
            integrator.initiateScan(); // Esto abrirá la cámara del escáner
        });

        btnCrearProducto.setOnClickListener(v -> {
            String nombre = txtNombre.getText().toString().trim();
            String precioStr = txtPrecio.getText().toString().trim();
            String stockStr = txtStock.getText().toString().trim();
            String descripcion = txtDescripcion.getText().toString().trim();
            String codeBarras = txtCodeBarras.getText().toString().trim();

            if (nombre.isEmpty() || precioStr.isEmpty() || stockStr.isEmpty() || codeBarras.isEmpty()) {
                Toast.makeText(FormCrearProducto.this, "Faltan datos obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

            // VALIDACIÓN DE CÓDIGO DUPLICADO
            DbProductos dbValidacion = new DbProductos(FormCrearProducto.this);
            if (dbValidacion.verificarCodigoExistente(codeBarras)) {
                Toast.makeText(FormCrearProducto.this, "¡ERROR! Ya existe un producto con este código de barras.", Toast.LENGTH_LONG).show();
                txtCodeBarras.setError("Código duplicado");
                return;
            }

            try {
                Float precio = Float.parseFloat(precioStr);
                Integer stock = Integer.parseInt(stockStr);

                long id = dbValidacion.insertarProducto(nombre, precio, stock, descripcion, codeBarras, rutaImagen);

                if (id > 0) {
                    Toast.makeText(FormCrearProducto.this, "REGISTRO GUARDADO", Toast.LENGTH_LONG).show();
                    limpiarFormulario();
                } else {
                    Toast.makeText(FormCrearProducto.this, "ERROR AL GUARDAR EN BD", Toast.LENGTH_LONG).show();
                }
            } catch (NumberFormatException e) {
                Toast.makeText(FormCrearProducto.this, "Precio o Stock no válidos", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancelarCrear.setOnClickListener(v -> finish());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        // Interceptamos el resultado del Escáner
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);

        if (result != null) {
            if (result.getContents() == null) {
                Toast.makeText(this, "Escaneo cancelado", Toast.LENGTH_SHORT).show();
            } else {
                // ¡ÉXITO! Ponemos el código en el EditText automáticamente
                txtCodeBarras.setText(result.getContents());
                Toast.makeText(this, "Código detectado: " + result.getContents(), Toast.LENGTH_SHORT).show();
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void mostrarDialogoOpciones() {
        CharSequence[] opciones = {"Tomar Foto", "Seleccionar desde la Galería", "Cancelar"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Imagen del Producto");
        builder.setItems(opciones, (dialog, item) -> {
            if (opciones[item].equals("Tomar Foto")) {
                abrirCamara();
            } else if (opciones[item].equals("Seleccionar desde la Galería")) {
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
                // GENERAR LA URI CON FILEPROVIDER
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
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        launcherGaleria.launch(intent);
    }

    // RESULTADO DE CÁMARA
    ActivityResultLauncher<Intent> launcherCamara = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {

                    imagenProducto.setImageURI(uriFotoCamara);
                    rutaImagen = uriFotoCamara.toString(); // Guarda la ruta string
                }
            }
    );

    // RESULTADO DE GALERÍA
    ActivityResultLauncher<Intent> launcherGaleria = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uriSeleccionada = result.getData().getData();
                    imagenProducto.setImageURI(uriSeleccionada);
                    rutaImagen = uriSeleccionada.toString();
                }
            }
    );

    private void limpiarFormulario() {
        txtNombre.setText("");
        txtPrecio.setText("");
        txtStock.setText("");
        txtDescripcion.setText("");
        txtCodeBarras.setText("");
        imagenProducto.setImageResource(android.R.drawable.ic_menu_camera);
        rutaImagen = null;
        txtCodeBarras.setError(null);
    }
}