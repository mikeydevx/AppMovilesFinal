package org.utl.cloishop.data

// Ilustraciones y catálogo propios, disponibles sin conexión ni servicios externos.
object Catalogo {
    val tallas = listOf("XS", "S", "M", "L", "XL")
    val estados = listOf("Recibido", "Empaquetando", "Enviado", "En camino", "Entregado")
    val categorias = listOf("Playeras", "Pantalones", "Sudaderas", "Chamarras")
    val generos = listOf("Mujer", "Hombre")
    val productos = listOf(
        Producto(1, "Playera Essential", "Corte relajado, cuello redondo y acabado suave. Un básico para todos los días.", "Playeras", "Mujer", 19900, "playera", 0xFFE1DED7),
        Producto(2, "Jeans Straight", "Mezclilla de corte recto, tiro alto y cinco bolsillos.", "Pantalones", "Mujer", 45900, "pantalon", 0xFF68717C),
        Producto(3, "Sudadera Cloud", "Sudadera amplia con capucha y bolsillo frontal. Comodidad en cada plan.", "Sudaderas", "Mujer", 38900, "sudadera", 0xFFB7B3AE),
        Producto(4, "Chamarra City", "Chamarra corta con cierre frontal. Perfecta para combinar en capas.", "Chamarras", "Mujer", 59900, "chamarra", 0xFF3E3E3E),
        Producto(5, "Playera Studio", "Playera de corte regular con cuello redondo. Estilo sencillo y versátil.", "Playeras", "Hombre", 22900, "playera", 0xFF444444),
        Producto(6, "Pantalón Urban", "Pantalón recto de estilo casual, cómodo y fácil de combinar.", "Pantalones", "Hombre", 49900, "pantalon", 0xFFB6AA96),
        Producto(7, "Sudadera Weekend", "Corte amplio con capucha para un look relajado de fin de semana.", "Sudaderas", "Hombre", 42900, "sudadera", 0xFF777C75),
        Producto(8, "Chamarra Outline", "Chamarra ligera con cierre y bolsillos frontales para el día a día.", "Chamarras", "Hombre", 64900, "chamarra", 0xFF565B62),
        Producto(9, "Playera Rib", "Básico de manga corta y silueta ajustada para tus combinaciones favoritas.", "Playeras", "Mujer", 17900, "playera", 0xFFFAFAF8),
        Producto(10, "Pantalón Wide", "Pierna amplia y caída cómoda para un estilo contemporáneo.", "Pantalones", "Mujer", 47900, "pantalon", 0xFF4A4846),
        Producto(11, "Playera Everyday", "Corte relajado y tono neutro. El punto de partida de tu outfit.", "Playeras", "Hombre", 21900, "playera", 0xFFE7E3DA),
        Producto(12, "Sudadera Mono", "Sudadera de capucha en color negro con acabado minimalista.", "Sudaderas", "Hombre", 44900, "sudadera", 0xFF303030)
    )
}
