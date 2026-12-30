# Comparación técnica: Xuper Hydra y RokkaTV

Fecha de revisión: 2026-12-30.

## Hallazgos públicos

El repositorio comunitario [XUPER-HYDRA-PORT-WEBOS](https://github.com/cristianco7/XUPER-HYDRA-PORT-WEBOS) describe una reconstrucción para LG webOS, no una librería Android lista para incorporar. Su arquitectura separa:

- Interfaz de catálogo y navegación.
- Servicio local que realiza las consultas de catálogo, búsqueda, detalle y resolución de reproducción.
- Adaptación de medios y proxy local para ciertos flujos.
- Datos de respaldo para mostrar contenido mientras se actualiza el catálogo.

La documentación del propio proyecto describe comunicación cifrada con un portal de Xuper/Magis, además de dependencias y recursos de terceros. Su archivo THIRD_PARTY.md advierte que los recursos gráficos originales y otros datos mantienen derechos de sus titulares.

## Comparación con RokkaTV

| Área | Xuper Hydra webOS | RokkaTV 0.2.0 |
|---|---|---|
| Plataforma | LG webOS, HTML/JS + servicio Node | Android nativo, Kotlin |
| Catálogo remoto | Cliente de portal documentado por el proyecto | No integrado |
| Búsqueda y detalles | Servicio del port | Pendiente |
| TV en vivo | Categorías y canales del portal | M3U |
| VOD | Detalle y resolución documentados | Pendiente |
| Reproducción | Player webOS + proxy/relay según formato | AndroidX Media3 |
| Metadatos | Catálogo del portal | M3U: grupo, logo, ID |
| Credenciales | Sesión/portal del proveedor descritos por el proyecto | Ninguna almacenada |

## Qué se aprovechó en esta pasada

Se adoptó únicamente una mejora de arquitectura genérica: separar la lectura de metadatos de la reproducción y conservar grupo, logo e identificador del canal en el modelo de datos. También se reforzó el cliente M3U con redirecciones, tiempos de espera, comprobación HTTP y límite de tamaño.

No se copió el código de Xuper Hydra, sus imágenes, el protocolo cifrado, endpoints privados, tokens ni credenciales. Tampoco se intentó eludir autenticación o restricciones del servicio.

## Bloqueo real para obtener el catálogo Xuper

La documentación pública describe el protocolo, pero eso no demuestra que el servicio siga disponible ni que tengamos autorización para consumirlo. Para una integración real se necesita una API/documentación y acceso autorizados por el proveedor. Hasta entonces, RokkaTV puede ofrecer un reproductor M3U independiente, pero no afirmar que contiene el catálogo Xuper.

## Próximos módulos de producto

1. Modelo común de catálogo: categorías, títulos, póster, descripción, temporadas y episodios.
2. Interfaz de inicio, búsqueda, detalle y favoritos con datos de prueba propios.
3. Adaptador de proveedor basado exclusivamente en una API autorizada.
4. Adaptación de URLs y formatos de medios compatibles con Media3.
5. Pruebas de red, errores, memoria y reproducción en dispositivos reales.
