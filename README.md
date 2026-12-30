# RokkaTV

Reproductor IPTV Android independiente y ligero.

## Estado inicial

- Aplicación Android nativa en Kotlin.
- Carga de listas M3U mediante URL HTTP/HTTPS.
- Lista de canales y reproducción con AndroidX Media3.
- Sin anuncios propios, analítica ni rastreadores añadidos.
- Compilación automática con GitHub Actions.

## Compilar

En GitHub abre **Actions**, ejecuta **Android APK** o espera a que termine la compilación después de un cambio. El artefacto se publica con el nombre **RokkaTV**.

## Alcance

Esta primera versión es un reproductor local de listas M3U. No incluye un catálogo remoto ni credenciales de servicios de terceros. Para integrar un catálogo se necesita una API o fuente autorizada.

## Requisitos

- Android 6.0 o superior (API 23).
- JDK 17 y Gradle 8.9 para compilación.
