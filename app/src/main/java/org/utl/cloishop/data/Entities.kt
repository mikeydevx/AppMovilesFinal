package org.utl.cloishop.data

import androidx.room.*

@Entity(tableName = "usuarios", indices = [Index(value = ["correo"], unique = true)])
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String, val correo: String, val telefono: String,
    val passwordHash: String, val salt: String,
    @ColumnInfo(defaultValue = "'CLIENTE'") val rol: String = "CLIENTE"
) {
    val esAdmin: Boolean get() = rol == "ADMIN"
}

@Entity(tableName = "direcciones", foreignKeys = [ForeignKey(
    entity = Usuario::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE
)], indices = [Index("usuarioId")])
data class Direccion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long, val alias: String, val destinatario: String,
    val calle: String, val ciudad: String, val estado: String, val codigoPostal: String
) {
    fun resumen() = "$destinatario · $calle, $ciudad, $estado, C.P. $codigoPostal"
}

@Entity(tableName = "productos")
data class Producto(
    @PrimaryKey val id: Long = 0, val nombre: String, val descripcion: String,
    val categoria: String, val genero: String, val precioCentavos: Long,
    val estilo: String, val tono: Long,
    @ColumnInfo(defaultValue = "''") val imagenLocal: String = "",
    @ColumnInfo(defaultValue = "1") val publicado: Boolean = true,
    @ColumnInfo(defaultValue = "'XS,S,M,L,XL'") val tallas: String = "XS,S,M,L,XL"
) {
    val tallasDisponibles: List<String> get() = tallas.split(',').filter { it in Catalogo.tallas }.distinct()
}

@Entity(tableName = "carrito", foreignKeys = [
    ForeignKey(entity = Usuario::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = Producto::class, parentColumns = ["id"], childColumns = ["productoId"])
], indices = [Index("productoId"), Index(value = ["usuarioId", "productoId", "talla"], unique = true)])
data class CarritoItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long, val productoId: Long, val talla: String, val cantidad: Int
)

@Entity(tableName = "pedidos", foreignKeys = [ForeignKey(
    entity = Usuario::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE
)], indices = [Index("usuarioId")])
data class Pedido(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long, val fecha: Long = System.currentTimeMillis(),
    val totalCentavos: Long, val direccion: String, val nota: String,
    @ColumnInfo(defaultValue = "'Recibido'") val estado: String = "Recibido",
    @ColumnInfo(defaultValue = "''") val observacionesAdmin: String = ""
)

@Entity(tableName = "detalles_pedido", foreignKeys = [
    ForeignKey(entity = Pedido::class, parentColumns = ["id"], childColumns = ["pedidoId"], onDelete = ForeignKey.CASCADE)
], indices = [Index("pedidoId"), Index("productoId")])
data class DetallePedido(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, val pedidoId: Long,
    val productoId: Long, val nombre: String, val talla: String,
    val cantidad: Int, val precioCentavos: Long
)

// Inicialización y contador persistentes: una prenda borrada no reaparece ni reutiliza su ID.
@Entity(tableName = "estado_catalogo")
data class EstadoCatalogo(@PrimaryKey val id: Int = 1, val siguienteId: Long)

@Entity(tableName = "envios", foreignKeys = [ForeignKey(
    entity = Pedido::class, parentColumns = ["id"], childColumns = ["pedidoId"], onDelete = ForeignKey.CASCADE
)], indices = [Index(value = ["pedidoId"], unique = true)])
data class Envio(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pedidoId: Long, val paqueteria: String, val guia: String,
    val estado: String, val observaciones: String
)

data class PedidoCompleto(
    @Embedded val pedido: Pedido,
    @Relation(parentColumn = "id", entityColumn = "pedidoId") val detalles: List<DetallePedido>,
    @Relation(parentColumn = "id", entityColumn = "pedidoId") val envios: List<Envio>,
    @Relation(parentColumn = "usuarioId", entityColumn = "id") val cliente: Usuario? = null
) {
    val estado: String get() = pedido.estado
    val editable: Boolean get() = estado == "Recibido" || estado == "Empaquetando"
}
