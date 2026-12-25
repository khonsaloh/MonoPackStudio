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


## Descarga e instalación

<p align="left">
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fadd%2Fhttps%3A%2F%2Fgithub.com%2Fkhonsaloh%2FMonoPackStudio">
    <img src="https://img.shields.io/badge/Engadir_en-Obtainium-6750A4?style=for-the-badge&logo=android&logoColor=white" alt="Engadir en-Obtainium" />
  </a>
</p>

1. Preme o botón **Engadir en Obtainium** (ou descarga o `.apk` desde [Releases](https://github.com/khonsaloh/MonoPackStudio/releases/latest)).

## Uso
1. Instala **MonoPack Studio** desde Obtainium ou GitHub Releases.
2. Selecciona unha cor na roda HSV, preme **Fondo** para extraer o ton do teu fondo de pantalla ou deixa o centro branco para B/N puro, e axusta o **contraste** e o **tamaño do logo**.
3. Preme **Instalar Pack** na barra superior para xerar, aliñar, asinar e instalar **MonoPack Icons**.
4. Aplícao en **Lawnchair → Xeral → Paquete de iconas → MonoPack Icons** (compatible tamén con Nova, Niagara, Smart Launcher e KISS).

## Convención de commits

Este repositorio segue **Conventional Commits** en galego (`feat:`, `fix:`, `ui:`, `perf:`, `docs:`, `ci:`, `chore:`).
