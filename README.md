# MonoPack Studio

**MonoPack Studio** es una aplicación nativa para Android desarrollada en **Kotlin** y **Jetpack Compose** que genera paquetes de iconos monocromáticos personalizados (en blanco y negro o con tinte duotono mediante rueda de color HSV) a partir de las aplicaciones instaladas en el dispositivo, exportando un archivo `.apk` firmado e instalable directamente desde el teléfono sin necesidad de PC, root ni Shizuku.

## Características principales

* **Detección automática del cajón de aplicaciones:** Consulta el `PackageManager` del sistema (`CATEGORY_LAUNCHER`) para listar únicamente las aplicaciones visibles en el lanzador, extrayendo sus iconos reales ya renderizados (PNG, WebP o `AdaptiveIconDrawable` XML).
* **Procesamiento gráfico en tiempo real:**
  * Contenedor circular negro sólido (`#000000`).
  * Desaturación a escala de grises con control dinámico de **contraste** (`0.80x` – `2.20x`).
  * Ajuste del **tamaño del logotipo** dentro del círculo (`50 %` – `88 %`).
  * **Rueda de color HSV interactiva (360°)** y accesos rápidos (*B/N puro, Azul, Verde, Ámbar, Coral*) para aplicar tintes duotono monocromáticos a juego con el fondo de pantalla.
* **Exportación y firma APK 100 % offline en el dispositivo:**
  * Inyecta los iconos renderizados (256×256 px) y el mapeo `ComponentInfo` completo en una plantilla precompilada (`base_pack.apk`).
  * Firma el paquete resultante con esquema **APK Signature v1 y v2** mediante `com.android.tools.build:apksig` usando una clave persistente (`monopack_key.p12`) para permitir actualizaciones directas sin conflictos de firma.
  * Lanza el instalador nativo de Android mediante `FileProvider` y guarda una copia de respaldo en `/Download/MonoPackIcons.apk`.
* **Compilación automatizada en la nube:** Flujo de **GitHub Actions** que genera la plantilla de recursos con `aapt2` y compila el proyecto con Gradle.

## Arquitectura del proyecto

* `.github/workflows/build.yml`: Pipeline CI que genera `base_pack.apk` y compila el proyecto con Gradle.
* `make_base_template.py`: Script de compilación que crea 250 ranuras PNG precompiladas con `aapt2`.
* `settings.gradle.kts` / `build.gradle.kts`: Configuración de Android Gradle Plugin (8.7.3) y Kotlin (2.0.21).
* `app/build.gradle.kts`: Dependencias de Jetpack Compose, Material 3 y `apksig`.
* `app/src/main/AndroidManifest.xml`: Permisos `QUERY_ALL_PACKAGES`, `REQUEST_INSTALL_PACKAGES` y `FileProvider`.
* `app/src/main/java/com/khonsaloh/monopackstudio/MainActivity.kt`: Interfaz Compose, rueda HSV, motor gráfico `Bitmap` y exportador APK.
* `app/src/main/java/com/khonsaloh/monopackstudio/SelfSignedCertGenerator.kt`: Generador X.509 v3 DER en Kotlin puro para firma local.

## Uso

1. Descarga e instala `MonoPackStudio-APK` desde la pestaña **Actions** del repositorio.
2. Selecciona un color en la rueda HSV (o deja el centro blanco para B/N puro) y ajusta el **contraste** y el **tamaño del logo**.
3. Pulsa **Instalar Pack** en la barra superior para generar, firmar e instalar **MonoPack Icons**.
4. Aplícalo en **Lawnchair → General → Paquete de iconos → MonoPack Icons**.
