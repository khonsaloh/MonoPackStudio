# MonoPack Studio

[![Build APK](https://github.com/khonsaloh/MonoPackStudio/actions/workflows/build.yml/badge.svg)](https://github.com/khonsaloh/MonoPackStudio/actions/workflows/build.yml)
[![Última Release](https://img.shields.io/github/v/release/khonsaloh/MonoPackStudio?label=Release&color=black)](https://github.com/khonsaloh/MonoPackStudio/releases/latest)
[![Licencia GPL-3.0](https://img.shields.io/github/license/khonsaloh/MonoPackStudio?label=Licencia&color=blue)](LICENSE)
[![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)](https://github.com/khonsaloh/MonoPackStudio)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://github.com/khonsaloh/MonoPackStudio)

🌐 **Idioma:** [Español](README.md) | **Galego**

**MonoPack Studio** é unha aplicación nativa para Android desenvolvida en **Kotlin** e **Jetpack Compose** que xera paquetes de iconas monocromáticas personalizadas (en branco e negro ou con tinguidura duotono mediante roda de cor HSV ou extracción directa do fondo de pantalla) a partir das aplicacións instaladas no dispositivo, exportando un arquivo `.apk` asinado e instalable directamente desde o teléfono sen necesidade de PC, root nin Shizuku.

## Capturas de pantalla

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="32%" alt="Vista previa en azul pastel" />
  &nbsp;&nbsp;&nbsp;
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="32%" alt="Vista previa en ton ámbar" />
</p>

## Características principais

* **Detección automática do caixón de aplicacións:** Consulta o `PackageManager` do sistema (`CATEGORY_LAUNCHER`) para listar unicamente as aplicacións visibles no lanzador, extraendo as súas iconas reais xa renderizadas (PNG, WebP ou `AdaptiveIconDrawable` XML).
* **Vista previa acelerada por GPU (120 FPS) e memoria optimizada:**
  * Pre-renderizado único das iconas base en segundo plano (`Dispatchers.Default`) con recorte circular limpo.
  * Aplicación en tempo real do contraste e tinguidura de cor mediante `ColorFilter.colorMatrix` directamente na GPU.
  * Contedor circular negro sólido (`#000000`) con axustes dinámicos de **contraste** (`0.80x` – `2.20x`) e **tamaño do logotipo** (`50 %` – `88 %`).
  * **Roda de cor HSV interactiva (360°)**, preaxustes rápidos (*B/N puro, Azul, Verde, Ámbar, Coral*) e **extracción automática da cor dominante do fondo de pantalla** mediante `WallpaperManager` con lectura submostreada (`inSampleSize = 16`) de baixo consumo de RAM.
  * **Persistencia automática (`SharedPreferences`):** Conserva a túa configuración exacta de contraste, escala e cor entre sesións.
* **Exportación, aliñamento e sinatura APK 100 % offline no dispositivo:**
  * Renderizado eficiente reutilizando un único lenzo `Bitmap` de 256×256 px e búfer en memoria.
  * Aliñamento exacto a **4 bytes (`zipalign`)** mediante `CountingOutputStream` para compatibilidade total con Android 11–16.
  * Sinatura criptográfica con esquema **APK Signature v1 e v2** mediante `com.android.tools.build:apksig` usando unha clave persistente (`monopack_key.p12`) para actualizacións sen conflitos.
  * Lanza o instalador nativo de Android mediante `FileProvider` e garda unha copia de seguridade en `/Download/MonoPackIcons.apk`.
* **CI/CD automatizado en GitHub Actions:** Compilación `Release` asinada, optimizada con **R8** e publicación automática de Releases con cada etiqueta `v*` (compatible con **Obtainium**).

## Arquitectura do proxecto

* `.github/workflows/build.yml`: Pipeline CI que xera `base_pack.apk`, compila `assembleRelease` asinado e publica Releases por tag.
* `make_base_template.py`: Script de compilación que crea 250 rañuras PNG precompiladas e `classes.dex` mínimo con `aapt2` e `d8`.
* `app/build.gradle.kts` / `app/proguard-rules.pro`: Configuración de Jetpack Compose, Material 3, `apksig` e regras R8.
* `app/src/main/AndroidManifest.xml`: Permisos `QUERY_ALL_PACKAGES`, `REQUEST_INSTALL_PACKAGES`, `READ_MEDIA_IMAGES` e `FileProvider`.
* `app/src/main/res/mipmap-anydpi-v26/`: Icona adaptativa vectorial propia con capa `<monochrome>` nativa para Android 13+.
* `app/src/main/java/com/khonsaloh/monopackstudio/MainActivity.kt`: Interface Compose, roda HSV, extractor de wallpaper, renderizado GPU e exportador APK.
* `app/src/main/java/com/khonsaloh/monopackstudio/SelfSignedCertGenerator.kt`: Xerador X.509 v3 DER en Kotlin puro para sinatura local.
* `fastlane/metadata/android/`: Metadatos e changelogs estruturados en `gl-ES`, `es-ES` e `en-US` para F-Droid / IzzyOnDroid.

## Uso

1. Descarga e instala `MonoPackStudio-vX.Y.apk` desde a sección **Releases** (ou engádeo directamente a **Obtainium**).
2. Selecciona unha cor na roda HSV, preme **Fondo** para extraer o ton do teu fondo de pantalla ou deixa o centro branco para B/N puro, e axusta o **contraste** e o **tamaño do logo**.
3. Preme **Instalar Pack** na barra superior para xerar, aliñar, asinar e instalar **MonoPack Icons**.
4. Aplícao en **Lawnchair → Xeral → Paquete de iconas → MonoPack Icons** (compatible tamén con Nova, Niagara, Smart Launcher e KISS).

## Convención de commits

Este repositorio segue **Conventional Commits** en galego (`feat:`, `fix:`, `ui:`, `perf:`, `docs:`, `ci:`, `chore:`).
