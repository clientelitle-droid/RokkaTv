# Formato de fuente de catálogo RokkaTV

RokkaTV acepta un endpoint HTTP/HTTPS que devuelva JSON UTF-8. La fuente debe estar autorizada para distribuir los metadatos y las direcciones de reproducción incluidas.

## Esquema

La raíz contiene un arreglo `items`. Cada elemento puede ser una película o una serie.

```json
{
  "items": [
    {
      "id": "movie-001",
      "title": "Título de ejemplo",
      "type": "movie",
      "overview": "Descripción del contenido.",
      "poster": "https://servidor.example/poster.jpg",
      "category": "Drama",
      "year": "2025",
      "streamUrl": "https://servidor.example/video.m3u8"
    },
    {
      "id": "series-001",
      "title": "Serie de ejemplo",
      "type": "series",
      "overview": "Descripción de la serie.",
      "poster": "https://servidor.example/series.jpg",
      "category": "Ciencia ficción",
      "year": "2024",
      "seasons": [
        {
          "title": "Temporada 1",
          "episodes": [
            {
              "number": 1,
              "title": "Episodio 1",
              "streamUrl": "https://servidor.example/episode-1.m3u8"
            }
          ]
        }
      ]
    }
  ]
}
```

## Campos

- `id`, `title`, `type`: identificador, nombre y tipo (`movie` o `series`).
- `overview`, `poster`, `category`, `year`: descripción y metadatos de presentación.
- `streamUrl`: dirección HTTP/HTTPS para una película.
- `seasons[].episodes[]`: temporadas y episodios de una serie, con su propia dirección `streamUrl`.

La aplicación limita la descarga del JSON a 5 MB y aplica tiempos de espera de conexión/lectura. Las imágenes se cargan de forma asíncrona, con caché en memoria y límite de tamaño por imagen.

## Estado de integración

La pantalla de catálogo, el lector JSON, las fichas, la navegación de temporadas/episodios y el reproductor Media3 ya están incorporados como base. El catálogo real no aparece hasta conectar un endpoint autorizado que entregue los elementos y URLs de reproducción. No se incluyen datos ficticios ni se simula que el catálogo esté completo.
