# Tu Inventario Móvil

App Android de inventario con acceso por roles, escaneo de códigos de barras, papelera
y sincronización contra una API REST.

## Funcionalidades

- **Inventario** en lista o cuadrícula, con búsqueda por nombre, código o descripción.
- **Resumen en vivo**: número de productos, unidades y valor total en existencias.
- **Filtros de existencias**: todos, stock bajo o agotados, con el umbral configurable.
- **Ficha de producto** de solo consulta: imagen completa sin recortar, existencias
  y precio enfrentados, y código de barras generado (EAN-13, Code 128 o QR según el
  contenido). Se refresca sola si alguien edita ese producto.
- **Escáner** de códigos: abre la ficha si el producto existe, o el alta si no.
- **Papelera** con restauración, y **deshacer** inmediato al enviar algo a ella.
- **Sincronización automática**: mientras la pantalla está abierta se consulta el
  servidor y se avisa de lo que otra persona haya cambiado.
- **Exportación a CSV** compartible por correo, Drive o mensajería.
- **Ajustes**: tema claro/oscuro/sistema, umbral de stock bajo y dirección del
  servidor con prueba de conexión.

## Configuración

La dirección del backend se puede cambiar **desde Ajustes dentro de la app**, sin
recompilar. El valor de fábrica está en `app/build.gradle.kts`:

```kotlin
buildConfigField("String", "API_BASE_URL", "\"https://tu-servidor/\"")
```

`Preferencias.urlServidor()` devuelve la personalizada si existe y, si no, esta.
Al cambiarla se rehace el cliente HTTP y se descarta la caché.

## Estructura

```
InventarioApp          inicializa ajustes y tema antes de la primera pantalla
data/
  api/          ApiService (Retrofit), RetrofitClient, ErrorApi
  model/        Producto, Rol, OrdenProducto, FiltroStock, ResumenInventario
  ProductoRepository   acceso a datos + caché en memoria
  SessionManager       sesión local (nunca guarda la contraseña)
  Preferencias         tema, umbral de stock, URL del servidor, disposición
ui/
  ListadoActivity      base de AdminView, UserView y PapeleraActivity
  FormProductoActivity base de FormCrearProducto y EditView
  DetalleProductoActivity, AjustesActivity
  InventarioViewModel, LoginViewModel, ProductoFormViewModel,
  DetalleProductoViewModel
  adapter/ProductoAdapter
util/
  ImagenUtil           compresión de fotos fuera del hilo principal
  GlideBase64Module    carga de imágenes Base64 con caché
  CodigoBarras         genera EAN-13 / Code 128 / QR
  ExportadorCsv        volcado del inventario a CSV (RFC 4180)
  Ui, Evento, AppExecutors
```

Los ViewModel guardan el estado (lista, orden, búsqueda, imagen elegida), así que
rotar la pantalla no vuelve a descargar el inventario ni pierde lo escrito.

## Roles

El backend devuelve el rol en el login. `Rol.desde()` acepta `Admin`/`Administrador`
y `User`/`Usuario`. Un rol no reconocido no da acceso.

| Rol      | Inventario   | Ficha | Crear / editar | Papelera | Exportar |
|----------|:------------:|:-----:|:--------------:|:--------:|:--------:|
| Admin    | ✔            | ✔     | ✔              | ✔        | ✔        |
| Usuario  | ✔ (consulta) | ✔     | ✘              | ✘        | ✘        |

## Compilar

```bash
./gradlew assembleDebug        # APK de desarrollo
./gradlew test                 # pruebas unitarias
./gradlew lintDebug            # análisis estático
./gradlew assembleRelease      # APK optimizado (R8 + shrink de recursos)
```

Requiere JDK 17. `minSdk 24`, `targetSdk 36`.
