package org.utl.cloishop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.utl.cloishop.data.*
import java.io.File

@RunWith(AndroidJUnit4::class)
class AdminRepositoryTest {
    private lateinit var db: ShopDatabase
    private lateinit var repo: ShopRepository
    private lateinit var admin: Usuario
    private lateinit var cliente: Usuario
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val photos = mutableListOf<String>()

    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, ShopDatabase::class.java).build()
        repo = ShopRepository(db); repo.seed()
        admin = repo.login(AdminAccount.EMAIL, AdminAccount.PASSWORD)
        cliente = repo.registrar("Cliente Campus", "campus@prueba.com", "", "Prueba123")
    }
    @After fun close() { db.close(); photos.forEach { ProductPhotos(context).file(it)?.delete() } }
    private suspend fun rejects(block: suspend () -> Unit) {
        try { block(); fail("Debía rechazarse la operación") } catch (_: ShopValidationException) { }
    }
    private fun foto(): String {
        val input = File.createTempFile("producto-test", ".png", context.cacheDir)
        val bitmap = Bitmap.createBitmap(120, 180, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.LTGRAY) }
        input.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
        return try { ProductPhotos(context).importPhoto(Uri.fromFile(input)).also { photos.add(it) } } finally { input.delete() }
    }
    private fun prenda() = Producto(nombre = "Prenda Campus", descripcion = "Camisa de algodón de manga larga para todos los días.",
        categoria = "Playeras", genero = "Mujer", precioCentavos = 32900, estilo = "playera", tono = 0xFFE1DED7,
        imagenLocal = foto(), tallas = "S,M,L")
    private suspend fun comprar(): Long {
        repo.guardarDireccion(cliente.id, Direccion(usuarioId = cliente.id, alias = "Casa", destinatario = cliente.nombre,
            calle = "Calle Campus 123", ciudad = "León", estado = "Guanajuato", codigoPostal = "37000"))
        val d = repo.dao.direcciones(cliente.id).first().single()
        repo.agregarCarrito(cliente.id, 1, "M", 2)
        return repo.comprar(cliente.id, d.id, "Recibir por la tarde")
    }

    @Test fun borrarPrendaConservaPedidoYRetiraTodosLosCarritos() = runBlocking {
        val pedidoId = comprar()
        val original = repo.dao.pedido(pedidoId, cliente.id)!!
        val otro = repo.registrar("Otro cliente", "carrito@prueba.com", "", "Prueba123")
        repo.agregarCarrito(cliente.id, 1, "S", 1)
        repo.agregarCarrito(otro.id, 1, "L", 3)
        rejects { repo.eliminarProducto(cliente.id, 1) }
        assertNotNull(repo.dao.producto(1))
        assertEquals(1, repo.dao.carritoActual(otro.id).size)
        repo.eliminarProducto(admin.id, 1)
        assertNull(repo.dao.producto(1))
        assertTrue(repo.dao.carritoActual(cliente.id).isEmpty())
        assertTrue(repo.dao.carritoActual(otro.id).isEmpty())
        val historico = repo.dao.pedido(pedidoId, cliente.id)!!
        assertEquals(original.detalles, historico.detalles)
        assertEquals(original.pedido, historico.pedido)
        repo.actualizarPedidoAdmin(admin.id, pedidoId, "Enviado", "Cloi Express", "BORRADO-1", "")
        assertEquals("Enviado", repo.dao.pedido(pedidoId, cliente.id)!!.estado)
        repo.seed()
        assertNull(repo.dao.producto(1))
        rejects { repo.agregarCarrito(cliente.id, 1, "M", 1) }
    }

    @Test fun catalogoVacioNoSeRepueblaYLosIdentificadoresNoSeReutilizan() = runBlocking {
        val ids = repo.dao.productosAdmin().first().map { it.id }
        ids.forEach { repo.eliminarProducto(admin.id, it) }
        repo.seed()
        assertTrue(repo.dao.productosAdmin().first().isEmpty())
        repo.guardarProducto(admin.id, prenda())
        val primera = repo.dao.productosAdmin().first().single()
        assertTrue(primera.id > ids.max())
        repo.eliminarProducto(admin.id, primera.id)
        repo.seed()
        repo.guardarProducto(admin.id, prenda())
        assertTrue(repo.dao.productosAdmin().first().single().id > primera.id)
    }

    @Test fun fotoCompartidaSoloSeRetiraCuandoNingunaPrendaLaUsa() = runBlocking {
        val p = prenda()
        repo.guardarProducto(admin.id, p)
        repo.guardarProducto(admin.id, p.copy(nombre = "Otra prenda"))
        val publicaciones = repo.dao.productosAdmin().first().filter { it.imagenLocal == p.imagenLocal }
        assertEquals("", repo.eliminarProducto(admin.id, publicaciones[0].id))
        assertEquals(p.imagenLocal, repo.eliminarProducto(admin.id, publicaciones[1].id))
    }

    @Test fun rolSeAsignaEnLaBaseYElClienteNoPuedeAdministrar() = runBlocking {
        assertTrue(admin.esAdmin); assertFalse(cliente.esAdmin)
        val p = prenda()
        rejects { repo.guardarProducto(cliente.id, p) }
        rejects { repo.publicarProducto(cliente.id, 1, false) }
        rejects { repo.actualizarPedidoAdmin(cliente.id, comprar(), "Empaquetando", "", "", "") }
        repo.seed()
        assertTrue(repo.login(AdminAccount.EMAIL, AdminAccount.PASSWORD).esAdmin)
        assertEquals("CLIENTE", repo.editarPerfil(cliente.id, "Nuevo nombre", cliente.correo, "", "").rol)
        rejects { repo.registrar("Otro admin", AdminAccount.EMAIL, "", "Prueba123") }
    }

    @Test fun publicacionConFotoSeVeEnOtraCuentaYSePuedePausar() = runBlocking {
        val p = prenda()
        repo.guardarProducto(admin.id, p)
        val publicado = repo.dao.productos().first().first { it.nombre == p.nombre }
        assertTrue(publicado.id > 12)
        assertEquals(p.imagenLocal, publicado.imagenLocal)
        assertNotNull(ProductPhotos(context).load(publicado.imagenLocal))
        val otro = repo.registrar("Otro cliente", "otrocliente@prueba.com", "", "Prueba123")
        assertFalse(repo.login(otro.correo, "Prueba123").esAdmin)
        repo.agregarCarrito(otro.id, publicado.id, "M", 1)
        rejects { repo.agregarCarrito(otro.id, publicado.id, "XL", 1) }
        repo.publicarProducto(admin.id, publicado.id, false)
        assertFalse(repo.dao.productos().first().any { it.id == publicado.id })
        assertTrue(repo.dao.productosAdmin().first().any { it.id == publicado.id })
        rejects { repo.agregarCarrito(otro.id, publicado.id, "M", 1) }
        repo.publicarProducto(admin.id, publicado.id, true)
        repo.guardarProducto(admin.id, publicado.copy(nombre = "Prenda Campus actualizada", precioCentavos = 34900))
        assertEquals("Prenda Campus actualizada", repo.dao.producto(publicado.id)?.nombre)
    }

    @Test fun pedidosDeClientesCambianDeEstadoSoloConAdministrador() = runBlocking {
        val id = comprar()
        assertEquals("Recibido", repo.dao.pedido(id, cliente.id)?.estado)
        assertTrue(repo.dao.pedidosAdmin().first().any { it.pedido.id == id && it.cliente?.id == cliente.id })
        repo.actualizarPedidoAdmin(admin.id, id, "Empaquetando", "", "", "Preparando tus prendas")
        assertEquals("Empaquetando", repo.dao.pedido(id, cliente.id)?.estado)
        assertTrue(repo.dao.pedido(id, cliente.id)!!.envios.isEmpty())
        assertEquals("Preparando tus prendas", repo.dao.pedido(id, cliente.id)!!.pedido.observacionesAdmin)
        rejects { repo.actualizarPedidoAdmin(admin.id, id, "Enviado", "", "", "") }
        assertEquals("Empaquetando", repo.dao.pedido(id, cliente.id)?.estado)
        repo.actualizarPedidoAdmin(admin.id, id, "Enviado", "Cloi Express", "CLOI-CAMPUS-1", "Recibido por paquetería")
        val enviado = repo.dao.pedido(id, cliente.id)!!
        assertEquals("Enviado", enviado.estado)
        assertEquals("CLOI-CAMPUS-1", enviado.envios.single().guia)
        rejects { repo.editarPedido(cliente.id, id, null, "Cambio fuera de tiempo") }
        rejects { repo.eliminarPedido(cliente.id, id) }
        rejects { repo.guardarEnvio(cliente.id, enviado.envios.single().copy(estado = "Entregado")) }
        rejects { repo.eliminarEnvio(cliente.id, id, enviado.envios.single().id) }
        repo.actualizarPedidoAdmin(admin.id, id, "Entregado", "Cloi Express", "CLOI-CAMPUS-1", "Entregado")
        assertEquals("Entregado", repo.dao.pedido(id, cliente.id)?.estado)
        repo.eliminarEnvio(admin.id, id, enviado.envios.single().id)
        assertEquals("Recibido", repo.dao.pedido(id, cliente.id)?.estado)
    }

    @Test fun validacionesDePublicacionYFotoRechazanDatosInvalidos() = runBlocking {
        val p = prenda()
        rejects { repo.guardarProducto(admin.id, p.copy(imagenLocal = "")) }
        rejects { repo.guardarProducto(admin.id, p.copy(precioCentavos = 0)) }
        rejects { repo.guardarProducto(admin.id, p.copy(tallas = "")) }
        rejects { repo.guardarProducto(admin.id, p.copy(tallas = "XXL")) }
        rejects { repo.guardarProducto(admin.id, p.copy(imagenLocal = "../../fuera.jpg")) }
        val bad = File.createTempFile("no-es-foto", ".txt", context.cacheDir).apply { writeText("No es una imagen") }
        try { rejects { ProductPhotos(context).importPhoto(Uri.fromFile(bad)) } } finally { bad.delete() }
    }
}
