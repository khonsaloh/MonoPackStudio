# MonoPack Studio

[![Build APK](https://github.com/khonsaloh/MonoPackStudio/actions/workflows/build.yml/badge.svg)](https://github.com/khonsaloh/MonoPackStudio/actions/workflows/build.yml)
[![Última Release](https://img.shields.io/github/v/release/khonsaloh/MonoPackStudio?label=Release&color=black)](https://github.com/khonsaloh/MonoPackStudio/releases/latest)
[![Licencia GPL-3.0](https://img.shields.io/github/license/khonsaloh/MonoPackStudio?label=Licencia&color=blue)](LICENSE)
[![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)](https://github.com/khonsaloh/MonoPackStudio)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://github.com/khonsaloh/MonoPackStudio)

🌐 **Idioma:** **Español** | [Galego](README.gl.md)

**MonoPack Studio** es una aplicación nativa para Android desarrollada en **Kotlin** y **Jetpack Compose** que genera paquetes de iconos monocromáticos personalizados (en blanco y negro o con tinte duotono mediante rueda de color HSV o extracción directa del fondo de pantalla) a partir de las aplicaciones instaladas en el dispositivo, exportando un archivo `.apk` firmado e instalable directamente desde el teléfono sin necesidad de PC, root ni Shizuku.

## Capturas de pantalla

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="32%" alt="Vista previa en azul pastel" />
  &nbsp;&nbsp;&nbsp;
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="32%" alt="Vista previa en tono ámbar" />
</p>

## Características principales

* **Detección automática del cajón de aplicaciones:** Consulta el `PackageManager` del sistema (`CATEGORY_LAUNCHER`) para listar únicamente las aplicaciones visibles en el lanzador, extrayendo sus iconos reales ya renderizados (PNG, WebP o `AdaptiveIconDrawable` XML).
* **Vista previa acelerada por GPU (120 FPS) y memoria optimizada:**
  * Pre-renderizado único de los iconos base en segundo plano (`Dispatchers.Default`) con recorte circular limpio.
  * Aplicación en tiempo real del contraste y tinte de color mediante `ColorFilter.colorMatrix` directamente en GPU.
  * Contenedor circular negro sólido (`#000000`) con ajustes dinámicos de **contraste** (`0.80x` – `2.20x`) y **tamaño del logotipo** (`50 %` – `88 %`).
  * **Rueda de color HSV interactiva (360°)**, presets rápidos (*B/N puro, Azul, Verde, Ámbar, Coral*) y **extracción automática del color dominante del fondo de pantalla** mediante `WallpaperManager` con lectura submuestreada (`inSampleSize = 16`) de bajo consumo de RAM.
  * **Persistencia automática (`SharedPreferences`):** Conserva tu configuración exacta de contraste, escala y color entre sesiones.
* **Exportación, alineación y firma APK 100 % offline en el dispositivo:**
  * Renderizado eficiente reutilizando un único lienzo `Bitmap` de 256×256 px y buffer en memoria.
  * Alineación exacta a **4 bytes (`zipalign`)** mediante `CountingOutputStream` para compatibilidad total con Android 11–16.
  * Firma criptográfica con esquema **APK Signature v1 y v2** mediante `com.android.tools.build:apksig` usando una clave persistente (`monopack_key.p12`) para actualizaciones sin conflictos.
  * Lanza el instalador nativo de Android mediante `FileProvider` y guarda una copia de respaldo en `/Download/MonoPackIcons.apk`.
* **CI/CD automatizado en GitHub Actions:** Compilación `Release` firmada, optimizada con **R8** y publicación automática de Releases con cada etiqueta `v*` (compatible con **Obtainium**).


## Descarga e instalación

<p align="left">
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fadd%2Fhttps%3A%2F%2Fgithub.com%2Fkhonsaloh%2FMonoPackStudio">
    <img src="https://img.shields.io/badge/Añadir_en-Obtainium-6750A4?style=for-the-badge&logo=android&logoColor=white" alt="Añadir en-Obtainium" />
  </a>
</p>

1. Pulsa el botón **Añadir en Obtainium** (o descarga el `.apk` desde [Releases](https://github.com/khonsaloh/MonoPackStudio/releases/latest)).

## Uso
1. Instala **MonoPack Studio** desde Obtainium o GitHub Releases.
2. Selecciona un color en la rueda HSV, pulsa **Fondo** para extraer el tono de tu fondo de pantalla o deja el centro blanco para B/N puro, y ajusta el **contraste** y el **tamaño del logo**.
3. Pulsa **Instalar Pack** en la barra superior para generar, alinear, firmar e instalar **MonoPack Icons**.
4. Aplícalo en **Lawnchair → General → Paquete de iconos → MonoPack Icons** (compatible también con Nova, Niagara, Smart Launcher y KISS).

## Convención de commits

Este repositorio sigue **Conventional Commits** en gallego (`feat:`, `fix:`, `ui:`, `perf:`, `docs:`, `ci:`, `chore:`).
