package org.utl.cloishop

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.utl.cloishop.data.*

@RunWith(AndroidJUnit4::class)
class ShopSessionTest {
    @Test fun otraCuentaNoRecibeDireccionesDeLaSesionAnterior() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repository = ShopRepository(ShopDatabase.get(app))
        val suffix = System.nanoTime()
        val a = repository.registrar("Cliente A", "a$suffix@prueba.com", "", "Prueba123")
        val b = repository.registrar("Cliente B", "b$suffix@prueba.com", "", "Prueba123")
        val store = ViewModelStore()
        val vm = withContext(Dispatchers.Main) {
            ViewModelProvider(store, ViewModelProvider.AndroidViewModelFactory.getInstance(app))[ShopViewModel::class.java]
        }
        try {
            repository.guardarDireccion(a.id, Direccion(usuarioId = a.id, alias = "Solo cuenta A",
                destinatario = "Cliente A", calle = "Calle Ficticia 123", ciudad = "León",
                estado = "Guanajuato", codigoPostal = "37000"))
            withTimeout(30_000) { vm.iniciando.first { !it } }
            withContext(Dispatchers.Main) { vm.login(a.correo, "Prueba123") }
            withTimeout(30_000) { vm.ocupado.first { !it } }
            assertEquals(a.id, vm.usuario.value?.id)
            val collecting = launch(Dispatchers.Main) { vm.direcciones.collect { } }
            withTimeout(30_000) { vm.direcciones.first { it.any { d -> d.usuarioId == a.id } } }
            collecting.cancelAndJoin()
            // Una pantalla cerrada no conserva datos personales para la siguiente sesión.
            withTimeout(2_000) {
                while (vm.direcciones.value.isNotEmpty()) delay(10)
            }
            withContext(Dispatchers.Main) { vm.logout(); vm.login(b.correo, "Prueba123") }
            withTimeout(30_000) { vm.ocupado.first { !it } }
            assertEquals(b.id, vm.usuario.value?.id)
            assertTrue(vm.direcciones.value.isEmpty())
            assertTrue(withTimeout(10_000) { vm.direcciones.first() }.none { it.usuarioId == a.id })
        } finally {
            withContext(Dispatchers.Main) { vm.logout(); store.clear() }
            repository.eliminarCuenta(a.id, "Prueba123")
            repository.eliminarCuenta(b.id, "Prueba123")
        }
    }
}
