# CloiShop

Proyecto final de Aplicaciones Móviles: una tienda de ropa para mujer y hombre, desarrollada con **Kotlin, Jetpack Compose y Room**. Versión 1.3.

## Abrir y ejecutar

1. Clona este repositorio:

   ```bash
   git clone https://github.com/mikeydevx/AppMovilesFinal.git
   ```

2. En Android Studio, selecciona **Open** y abre la carpeta `AppMovilesFinal`, que contiene `app`, `gradle` y `settings.gradle.kts`.
3. Espera la sincronización de Gradle. Android Studio configura la ruta local del SDK; cada computadora utiliza su propio `local.properties`.
4. Ejecuta el módulo `app` en un emulador o teléfono con Android 10 (API 29) o superior.

## Cuentas

La cuenta inicial de administración se crea automáticamente al abrir la app:

| Rol | Acceso |
| --- | --- |
| Administrador | Correo: `admin@cloishop.test` / contraseña: `CloiAdmin2026!` |
| Cliente | Crear una cuenta desde la pantalla de registro. |

Son credenciales de demostración para este proyecto escolar.

## Funciones

- Registro, inicio/cierre de sesión y perfil.
- Catálogo, búsqueda, filtros y detalle de prendas.
- Selección de tallas, cantidades, carrito y direcciones.
- Pedidos y consulta de seguimiento por cliente.
- Panel único del administrador con secciones **Prendas** y **Pedidos**.
- Publicación y edición con cámara o galería, características, precio y tallas.
- Ocultar, volver a publicar o eliminar definitivamente una prenda, con confirmación.
- El borrado retira la prenda de los carritos y conserva los datos históricos de pedidos.
- Consulta de pedidos de todos los clientes y actualización de estados y guías.
- Estados: **Recibido, Empaquetando, Enviado, En camino y Entregado**.
- Tema claro, oscuro o del dispositivo; interfaz en español e inglés.

Room guarda los datos en el dispositivo y las fotos en el almacenamiento privado de la app. Para demostrar la publicación y compra entre cuentas, utiliza **la misma instalación** y cambia de sesión. Las instalaciones en computadoras o teléfonos distintos tienen datos independientes.

## Recorrido para exponer

1. Inicia sesión como administrador y publica una prenda con foto.
2. Cierra sesión y registra una cuenta de cliente en ese mismo dispositivo.
3. Busca la prenda, elige talla, agrégala al carrito y confirma un pedido con dirección.
4. Vuelve al administrador y gestiona el pedido: Empaquetando, después Enviado con paquetería y guía.
5. Regresa al cliente y consulta el seguimiento actualizado.

## Compilar el APK

Desde la terminal de la raíz del proyecto en Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

El instalador se genera en `app/build/outputs/apk/debug/app-debug.apk`. También puedes ejecutar `COMPILAR_APK.bat`.

## Validación

```powershell
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Las pruebas de interfaz requieren un emulador o dispositivo de pruebas, sin una sesión iniciada. Se aprobaron pruebas de datos, permisos, borrado, migraciones y recorridos por grupos y se verificó la captura nativa con cámara en emulador. El informe incluye las condiciones de ejecución y el alcance de la revisión.

## Código y documentación

| Ubicación | Responsabilidad |
| --- | --- |
| `MainActivity.kt` | Inicio de la aplicación. |
| `ui/AppNavigation.kt` | Navegación y selección de interfaz según el rol. |
| `ui/AdminScreen.kt` | Publicación de prendas y gestión de pedidos. |
| `ui/*Screens.kt` | Pantallas del cliente. |
| `ShopViewModel.kt` | Sesión, estado y coordinación de acciones. |
| `data/ShopRepository.kt` | Validaciones, permisos y transacciones. |
| `data/ShopDao.kt`, `Entities.kt`, `ShopDatabase.kt` | Consultas, tablas y migración de Room 1 y 2 a 3. |
| `data/ProductPhotos.kt` | Captura, importación y almacenamiento de fotos. |
| `app/schemas` | Esquemas de Room. |
| `app/src/androidTest` | Pruebas de datos, migración y recorridos de interfaz. |

- [Investigación, planeación y guía actualizadas](documentacion/CloiShop_Investigacion_Plan_y_Guia.pdf)
- [Demostración entre administrador y cliente](documentacion/Guia_Demostracion.txt)
- [Informe de validación](documentacion/Validacion_CloiShop.txt)
- [Detalle de la actualización 1.2](ACTUALIZACION_ADMIN.txt)

## Entrega al profesor

El APK, el proyecto y la documentación se entregan mediante una carpeta pública de Drive. El QR debe abrir esa carpeta. El enlace ya está codificado en [QR_CloiShop.png](documentacion/QR_CloiShop.png). Sustituye el APK anterior en [la carpeta de Drive](https://drive.google.com/drive/folders/1_CxjPOhS92lJ8_ijLiMfvdndBBKoluYD?usp=drive_link) por la versión 1.3 y verifica la descarga.

La versión 1.3 incorpora `estado_catalogo`, una tabla auxiliar para recordar la inicialización y asignar IDs sin reutilizarlos. Los pedidos guardan sus datos históricos aunque se elimine una publicación.
