package araiza.david.tuinventariomovil;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Objects;

import araiza.david.tuinventariomovil.db.DbProductos;

public class FormCrearProducto extends AppCompatActivity {

    Button btnCrearProducto, btnCancelarCrear;
    ImageButton imagenProducto, btnAtras;
    TextInputEditText txtNombre, txtPrecio, txtStock, txtDescripcion, txtCodeBarras;
    TextInputLayout layoutCodeBarras;

    String rutaImagen = null;
    Uri uriFotoCamara = null;
    String currentPhotoPath = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form_crear_producto);

        btnCrearProducto = findViewById(R.id.btnCrearProducto);
        btnCancelarCrear = findViewById(R.id.btnCancelarCrear);
        imagenProducto = findViewById(R.id.imagenProducto);
        btnAtras = findViewById(R.id.btnAtrasUser);

        txtNombre = findViewById(R.id.txtNombre);
        txtPrecio = findViewById(R.id.txtPrecio);
        txtStock = findViewById(R.id.txtStock);
        txtDescripcion = findViewById(R.id.txtDescripcion);
        txtCodeBarras = findViewById(R.id.txtCodeBarras);
        layoutCodeBarras = findViewById(R.id.layoutCodeBarras);

        btnAtras.setOnClickListener(v -> finish());
        imagenProducto.setOnClickListener(v -> mostrarDialogoOpciones());

        layoutCodeBarras.setEndIconOnClickListener(v -> {
            IntentIntegrator integrator = new IntentIntegrator(FormCrearProducto.this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
            integrator.setPrompt("Escanea el código");
            integrator.setCameraId(0);
            integrator.setBeepEnabled(true);
            integrator.setBarcodeImageEnabled(false);
            integrator.initiateScan();
        });

        btnCrearProducto.setOnClickListener(v -> {
            String nombre = Objects.requireNonNull(txtNombre.getText()).toString().trim();
            String precioStr = Objects.requireNonNull(txtPrecio.getText()).toString().trim();
            String stockStr = Objects.requireNonNull(txtStock.getText()).toString().trim();
            String descripcion = Objects.requireNonNull(txtDescripcion.getText()).toString().trim();
            String codeBarras = Objects.requireNonNull(txtCodeBarras.getText()).toString().trim();

            if (nombre.isEmpty() || precioStr.isEmpty() || stockStr.isEmpty() || codeBarras.isEmpty()) {
                Toast.makeText(this, "Faltan datos obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

            DbProductos dbValidacion = new DbProductos(this);

            if (dbValidacion.verificarCodigoExistente(codeBarras)) {
                layoutCodeBarras.setError("¡El código ya existe en el inventario!");
                Toast.makeText(this, "Código duplicado", Toast.LENGTH_SHORT).show();
                return;
            }
            else if (dbValidacion.verificarCodigoEnPapelera(codeBarras)) {
                layoutCodeBarras.setError("¡Código en Papelera!");
                Toast.makeText(this, "HAY UN PRODUCTO EN LA PAPELERA CON ESE CODIGO", Toast.LENGTH_LONG).show();
                return;
            }
            else {
                layoutCodeBarras.setError(null);
            }

            try {
                Float precio = Float.parseFloat(precioStr);
                Integer stock = Integer.parseInt(stockStr);

                long id = dbValidacion.insertarProducto(nombre, precio, stock, descripcion, codeBarras, rutaImagen);

                if (id > 0) {
                    Toast.makeText(this, "REGISTRO GUARDADO", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    Toast.makeText(this, "ERROR AL GUARDAR EN BD", Toast.LENGTH_LONG).show();
                }
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Precio o Stock no válidos", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancelarCrear.setOnClickListener(v -> finish());

        // --- RECIBIR CÓDIGO DESDE ADMIN (AUTORRELLENADO) ---
        if (getIntent().hasExtra("CODIGO_ESCANEADO")) {
            String codigoRecibido = getIntent().getStringExtra("CODIGO_ESCANEADO");
            txtCodeBarras.setText(codigoRecibido);
            // Opcional: Poner foco en el nombre para facilitar la captura rápida
            txtNombre.requestFocus();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() != null) txtCodeBarras.setText(result.getContents());
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void mostrarDialogoOpciones() {
        CharSequence[] opciones = {"Tomar Foto", "Galería", "Cancelar"};
        new AlertDialog.Builder(this).setTitle("Seleccionar Imagen")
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
                Toast.makeText(this, "Error al crear archivo", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        launcherGaleria.launch(intent);
    }

    private File crearArchivoImagen() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile("JPEG_" + timeStamp + "_", ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    ActivityResultLauncher<Intent> launcherCamara = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    rutaImagen = currentPhotoPath;
                    Glide.with(this).load(rutaImagen).apply(new RequestOptions().centerCrop()).into(imagenProducto);
                }
            });

    ActivityResultLauncher<Intent> launcherGaleria = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    String rutaLocal = copiarImagenAGaleriaLocal(uri);
                    if (rutaLocal != null) {
                        rutaImagen = rutaLocal;
                        Glide.with(this).load(rutaImagen).apply(new RequestOptions().centerCrop()).into(imagenProducto);
                    }
                }
            });

    private String copiarImagenAGaleriaLocal(Uri uriSource) {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            File destFile = new File(getFilesDir(), "IMG_" + timeStamp + ".jpg");
            InputStream in = getContentResolver().openInputStream(uriSource);
            FileOutputStream out = new FileOutputStream(destFile);
            byte[] buf = new byte[1024];
            int len;
            while ((in != null) && ((len = in.read(buf)) > 0)) out.write(buf, 0, len);
            if (in != null) in.close();
            out.close();
            return destFile.getAbsolutePath();
        } catch (IOException e) { return null; }
    }
}