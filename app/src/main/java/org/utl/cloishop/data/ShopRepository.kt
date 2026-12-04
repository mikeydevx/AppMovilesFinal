package org.utl.cloishop.data

import androidx.room.withTransaction
import java.util.Locale
import org.utl.cloishop.R

class ShopRepository(private val db: ShopDatabase) {
    val dao = db.dao()
    suspend fun seed() = db.withTransaction {
        if (dao.estadoCatalogo() == null) {
            dao.insertarProductos(Catalogo.productos)
            dao.guardarEstadoCatalogo(EstadoCatalogo(siguienteId = Catalogo.productos.maxOf { it.id } + 1))
        }
        if (dao.usuarioPorCorreo(AdminAccount.EMAIL) == null) {
            val salt = PasswordHasher.salt()
            dao.insertarUsuario(Usuario(nombre = "Administración CloiShop", correo = AdminAccount.EMAIL,
                telefono = "", passwordHash = PasswordHasher.hash(AdminAccount.PASSWORD, salt), salt = salt, rol = "ADMIN"))
        }
    }
    private suspend fun administrador(uid: Long) {
        validar(dao.usuario(uid)?.esAdmin == true) { R.string.admin_only }
    }

    suspend fun guardarProducto(uid: Long, producto: Producto) = db.withTransaction {
        administrador(uid)
        validar(producto.nombre.trim().length in 2..80) { R.string.err_product_name }
        validar(producto.descripcion.trim().length in 10..600) { R.string.err_product_description }
        validar(producto.precioCentavos in 1..99_999_999L) { R.string.err_product_price }
        validar(producto.categoria in Catalogo.categorias && producto.genero in Catalogo.generos) { R.string.err_product_category }
        val sizes = producto.tallas.split(',')
        validar(sizes.isNotEmpty() && sizes.all { it in Catalogo.tallas } && sizes.distinct().size == sizes.size) { R.string.err_product_sizes }
        validar(producto.imagenLocal.isEmpty() || Regex("[a-f0-9-]{36}\\.jpg").matches(producto.imagenLocal)) { R.string.err_photo }
        validar(producto.id != 0L || producto.imagenLocal.isNotEmpty()) { R.string.photo_required }
        val nuevo = producto.copy(nombre = producto.nombre.trim(), descripcion = producto.descripcion.trim(),
            estilo = when (producto.categoria) { "Pantalones" -> "pantalon"; "Sudaderas" -> "sudadera"; "Chamarras" -> "chamarra"; else -> "playera" })
        if (nuevo.id == 0L) {
            val estado = requireNotNull(dao.estadoCatalogo())
            dao.insertarProducto(nuevo.copy(id = estado.siguienteId))
            dao.guardarEstadoCatalogo(estado.copy(siguienteId = estado.siguienteId + 1))
        } else {
            necesario(dao.producto(nuevo.id)) { R.string.err_product }
            dao.actualizarProducto(nuevo)
        }
    }

    suspend fun publicarProducto(uid: Long, id: Long, publicado: Boolean) = db.withTransaction {
        administrador(uid)
        val p = necesario(dao.producto(id)) { R.string.err_product }
        dao.actualizarProducto(p.copy(publicado = publicado))
    }

    // Los detalles de compra son instantáneas históricas y permanecen sin la publicación.
    suspend fun eliminarProducto(uid: Long, id: Long): String = db.withTransaction {
        administrador(uid)
        val p = necesario(dao.producto(id)) { R.string.err_product }
        dao.eliminarCarritosProducto(id)
        dao.eliminarProducto(id)
        if (p.imagenLocal.isNotEmpty() && dao.referenciasFoto(p.imagenLocal) == 0) p.imagenLocal else ""
    }

    private fun correo(value: String): String = value.trim().lowercase(Locale.ROOT).also {
        validar(Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$").matches(it)) { R.string.err_email }
    }
    private fun validarPerfil(nombre: String, telefono: String) {
        validar(nombre.trim().length in 2..60) { R.string.err_name }
        validar(telefono.isBlank() || Regex("^[0-9]{10}$").matches(telefono)) { R.string.err_phone }
    }
    suspend fun registrar(nombre: String, email: String, telefono: String, password: String): Usuario {
        validarPerfil(nombre, telefono)
        validar(password.length in 8..72) { R.string.err_password_length }
        val emailNormalizado = correo(email)
        val salt = PasswordHasher.salt()
        val nuevo = Usuario(nombre = nombre.trim(), correo = emailNormalizado, telefono = telefono,
            passwordHash = PasswordHasher.hash(password, salt), salt = salt)
        return db.withTransaction {
            validar(dao.usuarioPorCorreo(emailNormalizado) == null) { R.string.err_email_exists }
            nuevo.copy(id = dao.insertarUsuario(nuevo))
        }
    }
    suspend fun login(email: String, password: String): Usuario {
        val user = dao.usuarioPorCorreo(correo(email))
        validar(user != null && PasswordHasher.matches(password, user)) { R.string.err_credentials }
        return necesario(user)
    }
    suspend fun editarPerfil(uid: Long, nombre: String, email: String, telefono: String, nuevaPassword: String): Usuario {
        validarPerfil(nombre, telefono)
        val normalizado = correo(email)
        validar(nuevaPassword.isEmpty() || nuevaPassword.length in 8..72) { R.string.err_password_length }
        return db.withTransaction {
            val actual = necesario(dao.usuario(uid)) { R.string.err_session }
            val otro = dao.usuarioPorCorreo(normalizado)
            validar(otro == null || otro.id == uid) { R.string.err_email_exists }
            val salt = if (nuevaPassword.isEmpty()) actual.salt else PasswordHasher.salt()
            actual.copy(nombre = nombre.trim(), correo = normalizado, telefono = telefono, salt = salt,
                passwordHash = if (nuevaPassword.isEmpty()) actual.passwordHash else PasswordHasher.hash(nuevaPassword, salt)
            ).also { dao.actualizarUsuario(it) }
        }
    }
    suspend fun eliminarCuenta(uid: Long, password: String) {
        db.withTransaction {
            val user = necesario(dao.usuario(uid))
            validar(PasswordHasher.matches(password, user)) { R.string.err_password }
            dao.eliminarUsuario(uid)
        }
    }
    suspend fun guardarDireccion(uid: Long, direccion: Direccion) {
        val d = direccion.copy(usuarioId = uid, alias = direccion.alias.trim(), destinatario = direccion.destinatario.trim(),
            calle = direccion.calle.trim(), ciudad = direccion.ciudad.trim(), estado = direccion.estado.trim())
        validar(listOf(d.alias, d.destinatario, d.calle, d.ciudad, d.estado).all { it.length in 2..150 }) { R.string.err_address_fields }
        validar(Regex("^[0-9]{5}$").matches(d.codigoPostal)) { R.string.err_postal }
        if (d.id == 0L) dao.insertarDireccion(d) else {
            necesario(dao.direccion(d.id, uid)) { R.string.err_address }
            dao.actualizarDireccion(d)
        }
    }
    suspend fun eliminarDireccion(uid: Long, id: Long) = dao.eliminarDireccion(id, uid)

    suspend fun agregarCarrito(uid: Long, productoId: Long, talla: String, cantidad: Int) = db.withTransaction {
        val producto = necesario(dao.producto(productoId)) { R.string.err_product }
        validar(producto.publicado) { R.string.err_product_hidden }
        validar(talla in producto.tallasDisponibles) { R.string.err_size }
        validar(cantidad in 1..10) { R.string.err_units }
        val existente = dao.carritoActual(uid).find { it.productoId == productoId && it.talla == talla }
        if (existente == null) dao.insertarItem(CarritoItem(usuarioId = uid, productoId = productoId, talla = talla, cantidad = cantidad))
        else {
            validar(existente.cantidad + cantidad <= 10) { R.string.err_max_units }
            dao.actualizarItem(existente.copy(cantidad = existente.cantidad + cantidad))
        }
    }
    suspend fun editarCarrito(uid: Long, id: Long, talla: String, cantidad: Int) = db.withTransaction {
        validar(talla in Catalogo.tallas && cantidad in 1..10) { R.string.err_size_units }
        val actual = necesario(dao.item(id, uid)) { R.string.err_item }
        val producto = necesario(dao.producto(actual.productoId)) { R.string.err_product }
        validar(producto.publicado && talla in producto.tallasDisponibles) { R.string.err_product_hidden }
        val repetido = dao.carritoActual(uid).find { it.id != id && it.productoId == actual.productoId && it.talla == talla }
        validar(repetido == null) { R.string.err_duplicate_size }
        dao.actualizarItem(actual.copy(talla = talla, cantidad = cantidad))
    }
    suspend fun eliminarItem(uid: Long, id: Long) = dao.eliminarItem(id, uid)

    // Pedido, líneas y vaciado del carrito se confirman juntos o se revierten juntos.
    suspend fun comprar(uid: Long, direccionId: Long, nota: String): Long = db.withTransaction {
        val direccion = necesario(dao.direccion(direccionId, uid)) { R.string.err_shipping_address }
        val items = dao.carritoActual(uid)
        validar(items.isNotEmpty()) { R.string.err_empty_cart }
        validar(nota.length <= 200) { R.string.err_note }
        val detalles = items.map {
            val p = necesario(dao.producto(it.productoId))
            validar(p.publicado && it.talla in p.tallasDisponibles) { R.string.err_product_hidden }
            DetallePedido(pedidoId = 0, productoId = p.id, nombre = p.nombre, talla = it.talla,
                cantidad = it.cantidad, precioCentavos = p.precioCentavos)
        }
        val id = dao.insertarPedido(Pedido(usuarioId = uid, totalCentavos = detalles.sumOf { it.precioCentavos * it.cantidad },
            direccion = direccion.resumen(), nota = nota.trim()))
        dao.insertarDetalles(detalles.map { it.copy(pedidoId = id) })
        dao.vaciarCarrito(uid)
        id
    }
    suspend fun editarPedido(uid: Long, id: Long, direccionId: Long?, nota: String) = db.withTransaction {
        val completo = necesario(dao.pedido(id, uid)) { R.string.err_order }
        validar(completo.editable) { R.string.err_edit_order }
        validar(nota.length <= 200) { R.string.err_note }
        val resumen = if (direccionId == null) completo.pedido.direccion else
            necesario(dao.direccion(direccionId, uid)) { R.string.err_address }.resumen()
        dao.actualizarPedido(completo.pedido.copy(direccion = resumen, nota = nota.trim()))
    }
    suspend fun eliminarPedido(uid: Long, id: Long) = db.withTransaction {
        validar(necesario(dao.pedido(id, uid)).editable) { R.string.err_delete_order }
        dao.eliminarPedido(id, uid)
    }
    suspend fun guardarEnvio(uid: Long, envio: Envio) = db.withTransaction {
        administrador(uid)
        val p = necesario(dao.pedidoAdmin(envio.pedidoId)) { R.string.err_order }
        validar(envio.estado in Catalogo.estados) { R.string.err_status }
        validar(envio.paqueteria.trim().length in 2..50 && envio.guia.trim().length in 3..50) { R.string.err_carrier }
        validar(envio.observaciones.length <= 200) { R.string.err_comments }
        val actual = p.envios.firstOrNull()
        val nuevo = envio.copy(paqueteria = envio.paqueteria.trim(), guia = envio.guia.trim(), observaciones = envio.observaciones.trim())
        if (nuevo.id == 0L) {
            validar(actual == null) { R.string.err_shipment_exists }
            dao.insertarEnvio(nuevo)
        } else {
            validar(actual?.id == nuevo.id) { R.string.err_shipment }
            dao.actualizarEnvio(nuevo)
        }
        dao.actualizarPedido(p.pedido.copy(estado = nuevo.estado, observacionesAdmin = nuevo.observaciones))
    }

    suspend fun actualizarPedidoAdmin(uid: Long, pedidoId: Long, estado: String,
        paqueteria: String, guia: String, observaciones: String) = db.withTransaction {
        administrador(uid)
        val p = necesario(dao.pedidoAdmin(pedidoId)) { R.string.err_order }
        validar(estado in Catalogo.estados) { R.string.err_status }
        validar(observaciones.length <= 200) { R.string.err_comments }
        val actual = p.envios.firstOrNull()
        val requiereGuia = Catalogo.estados.indexOf(estado) >= Catalogo.estados.indexOf("Enviado")
        if (requiereGuia || paqueteria.isNotBlank() || guia.isNotBlank() || actual != null) {
            guardarEnvio(uid, Envio(id = actual?.id ?: 0, pedidoId = pedidoId,
                paqueteria = paqueteria, guia = guia, estado = estado, observaciones = observaciones))
        } else dao.actualizarPedido(p.pedido.copy(estado = estado, observacionesAdmin = observaciones.trim()))
    }

    suspend fun eliminarEnvio(uid: Long, pedidoId: Long, envioId: Long) = db.withTransaction {
        administrador(uid)
        val p = necesario(dao.pedidoAdmin(pedidoId)) { R.string.err_order }
        validar(p.envios.any { it.id == envioId }) { R.string.err_shipment }
        dao.eliminarEnvio(envioId)
        dao.actualizarPedido(p.pedido.copy(estado = "Recibido", observacionesAdmin = ""))
    }
}
