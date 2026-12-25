# MonoPack Studio

[![Build APK](https://github.com/khonsaloh/MonoPackStudio/actions/workflows/build.yml/badge.svg)](https://github.com/khonsaloh/MonoPackStudio/actions/workflows/build.yml)
[![Última Release](https://img.shields.io/github/v/release/khonsaloh/MonoPackStudio?label=Release&color=black)](https://github.com/khonsaloh/MonoPackStudio/releases/latest)
[![Licencia GPL-3.0](https://img.shields.io/github/license/khonsaloh/MonoPackStudio?label=Licencia&color=blue)](LICENSE)
[![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)](https://github.com/khonsaloh/MonoPackStudio)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://github.com/khonsaloh/MonoPackStudio)

🌐 **Idioma:** **Español** | [Galego](README.gl.md)

Generador nativo para Android de paquetes de iconos monocromáticos y duotono a partir de las aplicaciones instaladas en el dispositivo. Exporta e instala un `.apk` firmado localmente en segundos.

## Capturas de pantalla

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="32%" alt="Vista previa 1" />
  &nbsp;&nbsp;&nbsp;
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="32%" alt="Vista previa 2" />
</p>

## Características

* **Detección del lanzador:** Lee las aplicaciones visibles del cajón mediante `PackageManager`.
* **6 formas de icono:** Círculo, Cuadrado redondeado, Squircle, Gota, Hexágono y Sin fondo.
* **Control cromático:** Rueda HSV de 360°, preajustes rápidos y extracción de color desde el fondo de pantalla (`WallpaperColors` o galería).
* **Ajustes en tiempo real:** Contraste monocromo, escala del logotipo y persistencia automática de configuración.
* **Accesos web tematizados (`+ Web`):** Crea accesos directos web en el lanzador y los actualiza al cambiar de color o forma.
* **Exportación offline:** Empaquetado alineado a 4 bytes y firma local v1/v2 (`apksig`).

## Descarga

<p align="left">
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fadd%2Fhttps%3A%2F%2Fgithub.com%2Fkhonsaloh%2FMonoPackStudio">
    <img src="https://img.shields.io/badge/Añadir_en-Obtainium-6750A4?style=for-the-badge&logo=android&logoColor=white" alt="Añadir en Obtainium" />
  </a>
</p>

También disponible en [GitHub Releases](https://github.com/khonsaloh/MonoPackStudio/releases/latest).

## Uso

1. Ajusta forma, color, contraste y tamaño del logotipo.
2. Pulsa **Instalar Pack** para generar e instalar **MonoPack Icons**.
3. Aplícalo en los ajustes de tu lanzador (Lawnchair, Nova, Niagara, Smart Launcher, KISS).
