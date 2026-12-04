package org.utl.cloishop

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.utl.cloishop.data.*

@RunWith(AndroidJUnit4::class)
class ShopRepositoryTest {
    private lateinit var db: ShopDatabase
    private lateinit var repo: ShopRepository
    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), ShopDatabase::class.java).build()
        repo = ShopRepository(db)
        repo.seed()
    }
    @After fun close() { db.close() }
    private suspend fun admin() = repo.login(AdminAccount.EMAIL, AdminAccount.PASSWORD)
    private suspend fun user(email: String = "ana@prueba.com") = repo.registrar("Ana Prueba", email, "4771234567", "Prueba123")
    private suspend fun rejects(block: suspend () -> Unit) {
        try { block(); fail("La operación debía rechazarse") } catch (_: IllegalArgumentException) { }
    }
    private suspend fun direccion(u: Usuario): Direccion {
        repo.guardarDireccion(u.id, Direccion(usuarioId = u.id, alias = "Casa", destinatario = "Ana Prueba", calle = "Calle Ejemplo 123", ciudad = "León", estado = "Guanajuato", codigoPostal = "37000"))
        return repo.dao.direcciones(u.id).first().single()
    }

    @Test fun perfilRegistroLoginEdicionYBorrado() = runBlocking {
        val u = user()
        assertNotEquals("Prueba123", u.passwordHash)
        assertEquals(u.id, repo.login(" ANA@PRUEBA.COM ", "Prueba123").id)
        rejects { repo.login(u.correo, "incorrecta") }
        rejects { user("ANA@prueba.com") }
        rejects { repo.registrar("Ana", "sin-correo", "", "Prueba123") }
        val nuevo = repo.editarPerfil(u.id, "Ana Nueva", "nueva@prueba.com", "", "Nueva123")
        assertEquals("Ana Nueva", repo.login(nuevo.correo, "Nueva123").nombre)
        rejects { repo.login(nuevo.correo, "Prueba123") }
        rejects { repo.eliminarCuenta(u.id, "incorrecta") }
        repo.eliminarCuenta(u.id, "Nueva123")
        assertNull(repo.dao.usuario(u.id))
    }

    @Test fun direccionesCarritoValidacionYAislamiento() = runBlocking {
        val u = user(); val otro = user("otro@prueba.com")
        val d = direccion(u)
        repo.guardarDireccion(u.id, d.copy(alias = "Escuela"))
        assertEquals("Escuela", repo.dao.direccion(d.id, u.id)?.alias)
        rejects { repo.guardarDireccion(otro.id, d) }
        rejects { repo.guardarDireccion(u.id, d.copy(codigoPostal = "12")) }
        assertTrue(repo.dao.direcciones(otro.id).first().isEmpty())
        repo.agregarCarrito(u.id, 1, "M", 2)
        repo.agregarCarrito(u.id, 1, "M", 1)
        val i = repo.dao.carritoActual(u.id).single()
        assertEquals(3, i.cantidad)
        rejects { repo.agregarCarrito(u.id, 1, "M", 10) }
        rejects { repo.editarCarrito(otro.id, i.id, "L", 1) }
        repo.editarCarrito(u.id, i.id, "L", 4)
        assertEquals("L", repo.dao.carritoActual(u.id).single().talla)
        repo.eliminarItem(otro.id, i.id)
        assertEquals(1, repo.dao.carritoActual(u.id).size)
        repo.eliminarItem(u.id, i.id)
        repo.eliminarDireccion(u.id, d.id)
        assertTrue(repo.dao.carritoActual(u.id).isEmpty())
        assertTrue(repo.dao.direcciones(u.id).first().isEmpty())
    }

    @Test fun compraTransaccionalPedidosYEnviosCrud() = runBlocking {
        val u = user(); val otro = user("otro@prueba.com"); val d = direccion(u)
        repo.agregarCarrito(u.id, 1, "M", 2)
        repo.agregarCarrito(u.id, 2, "L", 1)
        rejects { repo.comprar(u.id, -1, "") }
        assertEquals(2, repo.dao.carritoActual(u.id).size)
        val id = repo.comprar(u.id, d.id, "Mi pedido")
        val p = repo.dao.pedido(id, u.id)!!
        assertEquals(85700L, p.pedido.totalCentavos)
        assertEquals(2, p.detalles.size)
        assertTrue(repo.dao.carritoActual(u.id).isEmpty())
        rejects { repo.comprar(u.id, d.id, "") }
        assertNull(repo.dao.pedido(id, otro.id))
        rejects { repo.editarPedido(otro.id, id, null, "Ajeno") }
        repo.editarPedido(u.id, id, null, "Nota editada")
        assertEquals("Nota editada", repo.dao.pedido(id, u.id)?.pedido?.nota)
        val envio = Envio(pedidoId = id, paqueteria = "Simulada", guia = "TEST-123", estado = "Empaquetando", observaciones = "")
        rejects { repo.guardarEnvio(otro.id, envio) }
        repo.guardarEnvio(admin().id, envio)
        rejects { repo.guardarEnvio(admin().id, envio) }
        val e = repo.dao.pedido(id, u.id)!!.envios.single()
        repo.guardarEnvio(admin().id, e.copy(estado = "Enviado"))
        assertEquals("Enviado", repo.dao.pedido(id, u.id)?.estado)
        rejects { repo.eliminarPedido(u.id, id) }
        rejects { repo.editarPedido(u.id, id, null, "No permitido") }
        repo.eliminarEnvio(admin().id, id, e.id)
        assertEquals("Recibido", repo.dao.pedido(id, u.id)?.estado)
        repo.guardarEnvio(admin().id, envio)
        repo.eliminarDireccion(u.id, d.id)
        assertEquals(d.resumen(), repo.dao.pedido(id, u.id)?.pedido?.direccion)
        repo.eliminarPedido(u.id, id)
        assertNull(repo.dao.pedido(id, u.id))
        assertTrue(repo.dao.pedidos(u.id).first().isEmpty())
    }

    @Test fun borrarCuentaEliminaRelacionadosConservaCatalogo() = runBlocking {
        val u = user(); val otro = user("otro@prueba.com"); val d = direccion(u)
        repo.agregarCarrito(u.id, 3, "M", 1)
        val id = repo.comprar(u.id, d.id, "")
        repo.guardarEnvio(admin().id, Envio(pedidoId = id, paqueteria = "Simulada", guia = "TEST", estado = "Entregado", observaciones = ""))
        repo.agregarCarrito(u.id, 4, "S", 1)
        repo.eliminarCuenta(u.id, "Prueba123")
        assertNull(repo.dao.usuario(u.id))
        assertTrue(repo.dao.direcciones(u.id).first().isEmpty())
        assertTrue(repo.dao.carritoActual(u.id).isEmpty())
        assertTrue(repo.dao.pedidos(u.id).first().isEmpty())
        assertNotNull(repo.dao.usuario(otro.id))
        assertEquals(12, repo.dao.productos().first().size)
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM detalles_pedido").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM envios").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
    }

    @Test fun datosPersistenAlReabrirLaBaseEnDisco() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "persistencia-${System.nanoTime()}.db"
        var disk = Room.databaseBuilder(context, ShopDatabase::class.java, name).build()
        try {
            val r = ShopRepository(disk)
            r.seed()
            val u = r.registrar("Prueba persistencia", "disco@prueba.com", "", "Prueba123")
            r.agregarCarrito(u.id, 1, "S", 3)
            disk.close()
            disk = Room.databaseBuilder(context, ShopDatabase::class.java, name).build()
            val reopened = ShopRepository(disk)
            assertEquals(u.id, reopened.login(u.correo, "Prueba123").id)
            assertEquals(3, reopened.dao.carritoActual(u.id).single().cantidad)
        } finally { disk.close(); context.deleteDatabase(name) }
    }
}
