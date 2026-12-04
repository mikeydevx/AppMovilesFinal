package org.utl.cloishop.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.utl.cloishop.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.utl.cloishop.ShopViewModel
import org.utl.cloishop.data.*

@Composable
fun CarritoScreen(vm: ShopViewModel, catalogo: () -> Unit, checkout: () -> Unit) {
    val carrito by vm.carrito.collectAsStateWithLifecycle()
    val productos by vm.productosCarrito.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    var editar by remember { mutableStateOf<CarritoItem?>(null) }
    var borrar by remember { mutableStateOf<CarritoItem?>(null) }
    val total = carrito.sumOf { i -> (productos.find { it.id == i.productoId }?.precioCentavos ?: 0) * i.cantidad }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Heading(stringResource(R.string.your_cart), pluralStringResource(R.plurals.cart_count, carrito.sumOf { it.cantidad }, carrito.sumOf { it.cantidad })) }
        if (carrito.isEmpty()) item { Empty(stringResource(R.string.empty_cart), stringResource(R.string.empty_cart_hint), stringResource(R.string.go_catalog), catalogo) }
        items(carrito, key = { it.id }) { i ->
            productos.find { it.id == i.productoId }?.let { p -> OutlinedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Prenda(p, Modifier.width(85.dp).height(115.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(nombreProducto(p.id, p.nombre), fontWeight = FontWeight.Bold)
                        if (!p.publicado || i.talla !in p.tallasDisponibles) Etiqueta(stringResource(R.string.product_hidden))
                        Text(pluralStringResource(R.plurals.size_quantity, i.cantidad, i.talla, i.cantidad), style = MaterialTheme.typography.bodySmall)
                        Text(dinero(p.precioCentavos * i.cantidad), fontWeight = FontWeight.Bold)
                        Row {
                            TextButton(onClick = { editar = i }, enabled = p.publicado) { Text(stringResource(R.string.edit)) }
                            TextButton(onClick = { borrar = i }) { Text(stringResource(R.string.remove)) }
                        }
                    }
                }
            } }
        }
        if (carrito.isNotEmpty()) {
            item { HorizontalDivider() }
            item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(R.string.total), style = MaterialTheme.typography.titleLarge); Text(dinero(total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) } }
            item { Principal(stringResource(R.string.continue_order), !ocupado && carrito.all { i -> productos.any { p -> p.id == i.productoId && p.publicado && i.talla in p.tallasDisponibles } }, checkout) }
            if (carrito.any { i -> productos.none { p -> p.id == i.productoId && p.publicado && i.talla in p.tallasDisponibles } })
                item { Text(stringResource(R.string.err_product_hidden)) }
            item { Text(stringResource(R.string.cart_footer), style = MaterialTheme.typography.bodySmall) }
        }
    }
    editar?.let { i -> key(i.id) { ItemForm(i, productos.find { it.id == i.productoId }?.tallasDisponibles ?: emptyList(), ocupado, { editar = null }) { talla, cantidad -> vm.editarItem(i.id, talla, cantidad) { editar = null } } } }
    borrar?.let { i -> Confirmar(stringResource(R.string.remove_item_title), stringResource(R.string.remove_item_message), ocupado,
        { borrar = null }, { vm.eliminarItem(i.id); borrar = null }) }
}

@Composable
private fun ItemForm(i: CarritoItem, tallas: List<String>, ocupado: Boolean, cerrar: () -> Unit, guardar: (String, Int) -> Unit) {
    var talla by rememberSaveable { mutableStateOf(i.talla) }
    var cantidad by rememberSaveable { mutableIntStateOf(i.cantidad) }
    AlertDialog(onDismissRequest = cerrar, title = { Text(stringResource(R.string.edit_item)) }, text = { Column {
        Text(stringResource(R.string.size))
        Opciones(tallas, talla) { talla = it }
        Text(stringResource(R.string.quantity))
        Cantidad(cantidad) { cantidad = it }
    } }, confirmButton = { TextButton(onClick = { guardar(talla, cantidad) }, enabled = !ocupado) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = cerrar) { Text(stringResource(R.string.cancel)) } })
}

@Composable
fun DireccionSelector(direcciones: List<Direccion>, seleccion: Long?, change: (Long) -> Unit) {
    direcciones.forEach { d -> OutlinedCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { change(d.id) }) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = seleccion == d.id, onClick = { change(d.id) })
            Column(Modifier.weight(1f)) { Text(d.alias, fontWeight = FontWeight.Bold); Text(direccionVisible(d.resumen()), style = MaterialTheme.typography.bodySmall) }
        }
    } }
}

@Composable
fun CheckoutScreen(vm: ShopViewModel, direccionesScreen: () -> Unit, hecho: () -> Unit) {
    val direcciones by vm.direcciones.collectAsStateWithLifecycle()
    val carrito by vm.carrito.collectAsStateWithLifecycle()
    val productos by vm.productosCarrito.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    var seleccion by rememberSaveable { mutableStateOf<Long?>(null) }
    var nota by rememberSaveable { mutableStateOf("") }
    var confirmar by remember { mutableStateOf(false) }
    val total = carrito.sumOf { i -> (productos.find { it.id == i.productoId }?.precioCentavos ?: 0) * i.cantidad }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Heading(stringResource(R.string.almost_yours), stringResource(R.string.checkout_subtitle))
        Text(stringResource(R.string.checkout_address), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (direcciones.isEmpty()) Text(stringResource(R.string.checkout_add_address))
        DireccionSelector(direcciones, seleccion) { seleccion = it }
        OutlinedButton(onClick = direccionesScreen, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.manage_addresses)) }
        Text(stringResource(R.string.checkout_note), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Campo(stringResource(R.string.note_optional), nota, { nota = it.take(200) }, singleLine = false)
        HorizontalDivider()
        Text(pluralStringResource(R.plurals.checkout_summary, carrito.sumOf { it.cantidad }, carrito.sumOf { it.cantidad }, dinero(total)), fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.free_shipping), style = MaterialTheme.typography.bodySmall)
        Principal(stringResource(R.string.place_order), !ocupado && carrito.isNotEmpty() && carrito.all { i -> productos.any { p -> p.id == i.productoId && p.publicado && i.talla in p.tallasDisponibles } } && direcciones.any { it.id == seleccion }) { confirmar = true }
    }
    if (confirmar) AlertDialog(onDismissRequest = { confirmar = false }, title = { Text(stringResource(R.string.confirm_order)) },
        text = { Text(stringResource(R.string.confirm_order_message, dinero(total))) },
        confirmButton = { TextButton(enabled = !ocupado, onClick = { seleccion?.let { vm.comprar(it, nota, hecho) }; confirmar = false }) { Text(stringResource(R.string.confirm)) } },
        dismissButton = { TextButton(onClick = { confirmar = false }) { Text(stringResource(R.string.back)) } })
}


