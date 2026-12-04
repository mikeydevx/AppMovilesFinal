package org.utl.cloishop.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.utl.cloishop.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.utl.cloishop.ShopViewModel
import org.utl.cloishop.data.*

@Composable
fun PedidosScreen(vm: ShopViewModel, detalle: (Long) -> Unit, envios: () -> Unit, catalogo: () -> Unit) {
    val pedidos by vm.pedidos.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Heading(stringResource(R.string.my_orders), stringResource(R.string.orders_subtitle)) }
        item { OutlinedButton(onClick = envios, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.my_shipments_link)) } }
        if (pedidos.isEmpty()) item { Empty(stringResource(R.string.empty_orders), stringResource(R.string.empty_orders_hint), stringResource(R.string.explore_clothes), catalogo) }
        items(pedidos, key = { it.pedido.id }) { completo ->
            val p = completo.pedido
            OutlinedCard(onClick = { detalle(p.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.order_number, p.id), fontWeight = FontWeight.Bold); Etiqueta(textoCatalogo(completo.estado))
                    }
                    Text(fecha(p.fecha), style = MaterialTheme.typography.bodySmall)
                    Text(pluralStringResource(R.plurals.order_summary, completo.detalles.sumOf { it.cantidad }, completo.detalles.sumOf { it.cantidad }, dinero(p.totalCentavos)), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.view_details), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun PedidoScreen(vm: ShopViewModel, id: Long, envios: () -> Unit, direccionesScreen: () -> Unit, volver: () -> Unit) {
    val pedidos by vm.pedidos.collectAsStateWithLifecycle()
    val direcciones by vm.direcciones.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    val completo = pedidos.find { it.pedido.id == id }
    var editar by remember { mutableStateOf(false) }
    var borrar by remember { mutableStateOf(false) }
    if (completo == null) { Box(Modifier.padding(20.dp)) { Empty(stringResource(R.string.order_unavailable), stringResource(R.string.return_orders)) }; return }
    val p = completo.pedido
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Heading(stringResource(R.string.order_number, p.id), fecha(p.fecha)) }
        item { Etiqueta(textoCatalogo(completo.estado)) }
        item { Text(stringResource(R.string.your_items), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        items(completo.detalles, key = { it.id }) { d ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(nombreProducto(d.productoId, d.nombre), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.order_line, d.talla, d.cantidad, dinero(d.precioCentavos)))
                Text(dinero(d.precioCentavos * d.cantidad), fontWeight = FontWeight.Bold)
                HorizontalDivider(Modifier.padding(top = 10.dp))
            }
        }
        item { Text(stringResource(R.string.total_currency, dinero(p.totalCentavos)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(stringResource(R.string.shipping_address), fontWeight = FontWeight.Bold); Text(direccionVisible(p.direccion)) } }
        item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(stringResource(R.string.note), fontWeight = FontWeight.Bold); Text(p.nota.ifEmpty { stringResource(R.string.no_note) }) } }
        item { Principal(stringResource(R.string.check_shipments), onClick = envios) }
        if (completo.editable) item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { editar = true }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.edit_order)) }
                OutlinedButton(onClick = { borrar = true }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.delete)) }
            }
        } else item { Text(stringResource(R.string.order_locked), style = MaterialTheme.typography.bodySmall) }
        item { Text(stringResource(R.string.thanks), style = MaterialTheme.typography.bodySmall) }
    }
    if (editar) PedidoForm(p, direcciones, ocupado, { editar = false }, direccionesScreen) { direccion, nota -> vm.editarPedido(p.id, direccion, nota) { editar = false } }
    if (borrar) Confirmar(stringResource(R.string.delete_order_title, p.id), stringResource(R.string.delete_order_message), ocupado,
        { borrar = false }, { vm.eliminarPedido(p.id, volver); borrar = false })
}

@Composable
private fun PedidoForm(p: Pedido, direcciones: List<Direccion>, ocupado: Boolean, cerrar: () -> Unit,
                       gestionar: () -> Unit, guardar: (Long?, String) -> Unit) {
    var direccion by rememberSaveable { mutableStateOf<Long?>(null) }
    var nota by rememberSaveable { mutableStateOf(p.nota) }
    AlertDialog(onDismissRequest = cerrar, title = { Text(stringResource(R.string.edit_order_title, p.id)) }, text = {
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.current_address, direccionVisible(p.direccion)))
            Text(stringResource(R.string.choose_new_address), style = MaterialTheme.typography.bodySmall)
            DireccionSelector(direcciones, direccion) { direccion = it }
            TextButton(onClick = { cerrar(); gestionar() }) { Text(stringResource(R.string.manage_addresses)) }
            Campo(stringResource(R.string.note), nota, { nota = it.take(200) }, singleLine = false)
        }
    }, confirmButton = { TextButton(onClick = { guardar(direccion, nota) }, enabled = !ocupado) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = cerrar) { Text(stringResource(R.string.cancel)) } })
}


