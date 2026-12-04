package org.utl.cloishop

import android.app.Application
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import org.utl.cloishop.data.*

@OptIn(ExperimentalCoroutinesApi::class)
class ShopViewModel(app: Application) : AndroidViewModel(app) {
    val settings = AppSettings(app)
    private val repository = ShopRepository(ShopDatabase.get(app))
    private val prefs = app.getSharedPreferences("sesion", 0)
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario = _usuario.asStateFlow()
    val ocupado = MutableStateFlow(false)
    val iniciando = MutableStateFlow(true)
    val error = MutableStateFlow<Int?>(null)
    val mensajes = Channel<Int>(Channel.CONFLATED)
    val productos = repository.dao.productos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val productosCarrito = repository.dao.productosAdmin().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val productosAdmin = usuario.flatMapLatest { u -> if (u?.esAdmin == true) repository.dao.productosAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), emptyList())
    val pedidosAdmin = usuario.flatMapLatest { u -> if (u?.esAdmin == true) repository.dao.pedidosAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), emptyList())
    val direcciones = usuario.flatMapLatest { u -> u?.let { repository.dao.direcciones(it.id) } ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), emptyList())
    val carrito = usuario.flatMapLatest { u -> u?.let { repository.dao.carrito(it.id) } ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), emptyList())
    val pedidos = usuario.flatMapLatest { u -> u?.let { repository.dao.pedidos(it.id) } ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), emptyList())

    init {
        viewModelScope.launch {
            try {
                _usuario.value = withContext(Dispatchers.IO) {
                    repository.seed()
                    repository.dao.usuario(prefs.getLong("uid", 0))
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                mensajes.send(R.string.load_failed)
            } finally { iniciando.value = false }
        }
    }
    private fun accion(mensaje: Int? = null, onSuccess: () -> Unit = {}, block: suspend () -> Unit) {
        if (ocupado.value) return
        ocupado.value = true
        error.value = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                onSuccess()
                mensaje?.let { mensajes.send(it) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error.value = if (e is ShopValidationException) e.messageRes else R.string.save_failed
            } finally { ocupado.value = false }
        }
    }
    private fun setUsuario(u: Usuario) { prefs.edit { putLong("uid", u.id) }; _usuario.value = u }
    fun login(email: String, password: String) = accion { setUsuario(repository.login(email, password)) }
    fun registrar(nombre: String, email: String, telefono: String, password: String) = accion(R.string.welcome_message) {
        setUsuario(repository.registrar(nombre, email, telefono, password))
    }
    fun logout() { prefs.edit { clear() }; _usuario.value = null }
    fun perfil(nombre: String, email: String, telefono: String, password: String, done: () -> Unit) = accion(R.string.profile_saved, done) {
        setUsuario(repository.editarPerfil(requireNotNull(usuario.value).id, nombre, email, telefono, password))
    }
    fun eliminarCuenta(password: String) = accion(R.string.account_deleted, ::logout) { repository.eliminarCuenta(requireNotNull(usuario.value).id, password) }
    fun guardarDireccion(d: Direccion, done: () -> Unit) = accion(R.string.address_saved, done) { repository.guardarDireccion(requireNotNull(usuario.value).id, d) }
    fun eliminarDireccion(id: Long) = accion(R.string.address_deleted) { repository.eliminarDireccion(requireNotNull(usuario.value).id, id) }
    fun agregar(p: Long, talla: String, cantidad: Int, done: () -> Unit) = accion(R.string.cart_added, done) { repository.agregarCarrito(requireNotNull(usuario.value).id, p, talla, cantidad) }
    fun editarItem(id: Long, talla: String, cantidad: Int, done: () -> Unit) = accion(R.string.cart_saved, done) { repository.editarCarrito(requireNotNull(usuario.value).id, id, talla, cantidad) }
    fun eliminarItem(id: Long) = accion(R.string.item_deleted) { repository.eliminarItem(requireNotNull(usuario.value).id, id) }
    fun comprar(direccion: Long, nota: String, done: () -> Unit) = accion(R.string.order_created, done) { repository.comprar(requireNotNull(usuario.value).id, direccion, nota) }
    fun editarPedido(id: Long, direccion: Long?, nota: String, done: () -> Unit) = accion(R.string.order_saved, done) { repository.editarPedido(requireNotNull(usuario.value).id, id, direccion, nota) }
    fun eliminarPedido(id: Long, done: () -> Unit = {}) = accion(R.string.order_deleted, done) { repository.eliminarPedido(requireNotNull(usuario.value).id, id) }
    fun guardarEnvio(e: Envio, done: () -> Unit) = accion(R.string.shipment_saved, done) { repository.guardarEnvio(requireNotNull(usuario.value).id, e) }
    fun eliminarEnvio(e: Envio) = accion(R.string.shipment_deleted) { repository.eliminarEnvio(requireNotNull(usuario.value).id, e.pedidoId, e.id) }
    fun guardarProducto(p: Producto, done: () -> Unit) = accion(R.string.product_saved, done) {
        repository.guardarProducto(requireNotNull(usuario.value).id, p)
    }
    fun publicarProducto(p: Producto) = accion(R.string.product_saved) {
        repository.publicarProducto(requireNotNull(usuario.value).id, p.id, !p.publicado)
    }
    fun eliminarProducto(p: Producto, done: () -> Unit) = accion(R.string.product_deleted, done) {
        val foto = repository.eliminarProducto(requireNotNull(usuario.value).id, p.id)
        if (foto.isNotEmpty()) ProductPhotos(getApplication()).file(foto)?.delete()
    }
    fun actualizarPedidoAdmin(id: Long, estado: String, paqueteria: String, guia: String, observaciones: String, done: () -> Unit) = accion(R.string.order_saved, done) {
        repository.actualizarPedidoAdmin(requireNotNull(usuario.value).id, id, estado, paqueteria, guia, observaciones)
    }
    fun importarFoto(uri: android.net.Uri, done: (String) -> Unit) = accion {
        val name = ProductPhotos(getApplication()).importPhoto(uri)
        withContext(Dispatchers.Main) { done(name) }
    }

}
