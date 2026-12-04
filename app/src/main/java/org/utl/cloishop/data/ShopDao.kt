package org.utl.cloishop.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopDao {
    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun usuarioPorCorreo(correo: String): Usuario?
    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun usuario(id: Long): Usuario?
    @Insert suspend fun insertarUsuario(usuario: Usuario): Long
    @Update suspend fun actualizarUsuario(usuario: Usuario)
    @Query("DELETE FROM usuarios WHERE id = :id") suspend fun eliminarUsuario(id: Long)

    @Query("SELECT * FROM productos WHERE publicado = 1 ORDER BY id DESC") fun productos(): Flow<List<Producto>>
    @Query("SELECT * FROM productos WHERE id = :id") suspend fun producto(id: Long): Producto?
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertarProductos(productos: List<Producto>)
    @Query("SELECT * FROM productos ORDER BY id DESC") fun productosAdmin(): Flow<List<Producto>>
    @Query("SELECT * FROM estado_catalogo WHERE id = 1") suspend fun estadoCatalogo(): EstadoCatalogo?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun guardarEstadoCatalogo(estado: EstadoCatalogo)
    @Insert suspend fun insertarProducto(producto: Producto)
    @Update suspend fun actualizarProducto(producto: Producto)
    @Query("DELETE FROM carrito WHERE productoId = :id") suspend fun eliminarCarritosProducto(id: Long)
    @Query("DELETE FROM productos WHERE id = :id") suspend fun eliminarProducto(id: Long)
    @Query("SELECT COUNT(*) FROM productos WHERE imagenLocal = :foto") suspend fun referenciasFoto(foto: String): Int

    @Query("SELECT * FROM direcciones WHERE usuarioId = :uid ORDER BY id DESC")
    fun direcciones(uid: Long): Flow<List<Direccion>>
    @Query("SELECT * FROM direcciones WHERE id = :id AND usuarioId = :uid")
    suspend fun direccion(id: Long, uid: Long): Direccion?
    @Insert suspend fun insertarDireccion(direccion: Direccion): Long
    @Update suspend fun actualizarDireccion(direccion: Direccion)
    @Query("DELETE FROM direcciones WHERE id = :id AND usuarioId = :uid")
    suspend fun eliminarDireccion(id: Long, uid: Long)

    @Query("SELECT * FROM carrito WHERE usuarioId = :uid ORDER BY id DESC")
    fun carrito(uid: Long): Flow<List<CarritoItem>>
    @Query("SELECT * FROM carrito WHERE usuarioId = :uid") suspend fun carritoActual(uid: Long): List<CarritoItem>
    @Query("SELECT * FROM carrito WHERE id = :id AND usuarioId = :uid") suspend fun item(id: Long, uid: Long): CarritoItem?
    @Insert suspend fun insertarItem(item: CarritoItem): Long
    @Update suspend fun actualizarItem(item: CarritoItem)
    @Query("DELETE FROM carrito WHERE id = :id AND usuarioId = :uid") suspend fun eliminarItem(id: Long, uid: Long)
    @Query("DELETE FROM carrito WHERE usuarioId = :uid") suspend fun vaciarCarrito(uid: Long)

    @Transaction @Query("SELECT * FROM pedidos WHERE usuarioId = :uid ORDER BY id DESC")
    fun pedidos(uid: Long): Flow<List<PedidoCompleto>>
    @Transaction @Query("SELECT * FROM pedidos ORDER BY id DESC")
    fun pedidosAdmin(): Flow<List<PedidoCompleto>>
    @Transaction @Query("SELECT * FROM pedidos WHERE id = :id")
    suspend fun pedidoAdmin(id: Long): PedidoCompleto?
    @Transaction @Query("SELECT * FROM pedidos WHERE id = :id AND usuarioId = :uid")
    suspend fun pedido(id: Long, uid: Long): PedidoCompleto?
    @Insert suspend fun insertarPedido(pedido: Pedido): Long
    @Insert suspend fun insertarDetalles(detalles: List<DetallePedido>)
    @Update suspend fun actualizarPedido(pedido: Pedido)
    @Query("DELETE FROM pedidos WHERE id = :id AND usuarioId = :uid") suspend fun eliminarPedido(id: Long, uid: Long)

    @Insert suspend fun insertarEnvio(envio: Envio): Long
    @Update suspend fun actualizarEnvio(envio: Envio)
    @Query("DELETE FROM envios WHERE id = :id") suspend fun eliminarEnvio(id: Long)
}
