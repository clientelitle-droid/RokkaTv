# RokkaTV

Reproductor IPTV Android independiente y ligero.

## Estado 0.2.0

- Aplicación Android nativa en Kotlin.
- Carga de listas M3U mediante URL HTTP/HTTPS.
- Lectura de metadatos M3U: nombre, grupo, logo e identificador del canal.
- Reproducción con AndroidX Media3.
- Redirecciones HTTP, límites de tiempo y mensajes de error más claros.
- Sin anuncios propios, analítica ni rastreadores añadidos.

## Catálogo Xuper

RokkaTV todavía no incluye el catálogo de Xuper. La comparación técnica está documentada en [docs/XUPER_COMPARISON.md](docs/XUPER_COMPARISON.md). La integración del catálogo requiere una fuente y acceso autorizados por su proveedor; no se incluyen tokens extraídos, credenciales ajenas ni recursos propietarios.

## Compilar

En GitHub abre **Actions**, ejecuta **Android APK** o espera a que termine la compilación después de un cambio. El artefacto se publica con el nombre **RokkaTV**.

## Requisitos

- Android 6.0 o superior (API 23).
- JDK 17 y Gradle 8.9 para compilación.
