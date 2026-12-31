# RokkaTV

Reproductor IPTV Android independiente y ligero.

## Estado 0.6.0

- Aplicación Android nativa en Kotlin.
- Carga de listas M3U mediante URL HTTP/HTTPS.
- Lectura de metadatos M3U: nombre, grupo, logo e identificador del canal.
- Reproducción con AndroidX Media3.
- Redirecciones HTTP, límites de tiempo y mensajes de error más claros.
- Sin anuncios propios, analítica ni rastreadores añadidos.

## Catálogo y fuente de datos

RokkaTV incorpora una pantalla de catálogo para películas y series, fichas, temporadas, episodios, portadas remotas y reproducción Media3. Para cargar contenido real necesita un endpoint JSON autorizado; consulta [docs/CATALOG_FEED.md](docs/CATALOG_FEED.md). La comparación técnica está en [docs/XUPER_COMPARISON.md](docs/XUPER_COMPARISON.md). No se incluyen tokens extraídos, credenciales ajenas ni recursos propietarios.

## Compilar

En GitHub abre **Actions**, ejecuta **Android APK** o espera a que termine la compilación después de un cambio. El artefacto se publica con el nombre **RokkaTV**.

## Requisitos

- Android 6.0 o superior (API 23).
- JDK 17 y Gradle 8.9 para compilación.
