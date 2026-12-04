package org.utl.cloishop.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.utl.cloishop.R
import org.utl.cloishop.ShopViewModel
import org.utl.cloishop.data.*
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(vm: ShopViewModel, configuracion: () -> Unit) {
    val productos by vm.productosAdmin.collectAsStateWithLifecycle()
    val pedidos by vm.pedidosAdmin.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    var seccion by rememberSaveable { mutableIntStateOf(0) }
    var formulario by rememberSaveable { mutableStateOf(false) }
    var editar by rememberSaveable { mutableStateOf<Long?>(null) }
    var formKey by rememberSaveable { mutableIntStateOf(0) }
    var gestionar by rememberSaveable { mutableStateOf<Long?>(null) }
    var filtro by rememberSaveable { mutableStateOf("Todo") }
    var salir by remember { mutableStateOf(false) }
    var eliminarGuia by remember { mutableStateOf<Envio?>(null) }
    var eliminarPrenda by remember { mutableStateOf<Producto?>(null) }
    val lista = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Scaffold(topBar = {
        TopAppBar(title = { Column {
            Text("CloiShop", fontWeight = FontWeight.Black)
            Text(stringResource(R.string.admin_badge), style = MaterialTheme.typography.labelSmall)
        } }, actions = {
            IconButton(onClick = configuracion) { Icon(Icons.Outlined.Settings, stringResource(R.string.settings)) }
            TextButton(onClick = { salir = true }) { Text(stringResource(R.string.logout)) }
        }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface))
    }) { padding ->
        LazyColumn(state = lista, modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            item { Heading(stringResource(R.string.admin_title), stringResource(R.string.admin_subtitle)) }
            item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminMetric(productos.count { it.publicado }.toString(), stringResource(R.string.published_items), Modifier.weight(1f))
                AdminMetric(pedidos.size.toString(), stringResource(R.string.orders_received), Modifier.weight(1f))
            } }
            item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(seccion == 0, { seccion = 0 }, label = { Text(stringResource(R.string.clothes_section)) })
                FilterChip(seccion == 1, { seccion = 1 }, label = { Text(stringResource(R.string.orders_section)) })
            } }
            if (seccion == 0) {
                item { Principal(stringResource(R.string.publish_item), !ocupado) {
                    editar = null; formulario = true; formKey++
                } }
                if (formulario) item(key = "formulario") { key(formKey) {
                    ProductEditor(vm, productos.find { it.id == editar }, ocupado,
                        cerrar = { formulario = false }, guardar = { p -> vm.guardarProducto(p) {
                            formulario = false
                            scope.launch { lista.animateScrollToItem(0) }
                        } })
                } }
                item { Text(stringResource(R.string.your_publications), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                if (productos.isEmpty()) item { Empty(stringResource(R.string.no_publications), stringResource(R.string.no_publications_hint)) }
                items(productos, key = { "producto-${it.id}" }) { p ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Prenda(p, Modifier.width(86.dp).height(116.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(nombreProducto(p.id, p.nombre), fontWeight = FontWeight.Bold)
                                Text(dinero(p.precioCentavos), style = MaterialTheme.typography.titleMedium)
                                Etiqueta(stringResource(if (p.publicado) R.string.published else R.string.hidden))
                                Text("${textoCatalogo(p.genero)} / ${textoCatalogo(p.categoria)}", style = MaterialTheme.typography.bodySmall)
                                FlowRow {
                                    TextButton(onClick = {
                                        editar = p.id; formulario = true; formKey++
                                        scope.launch { lista.animateScrollToItem(3) }
                                    }, enabled = !ocupado) { Text(stringResource(R.string.edit)) }
                                    TextButton(onClick = { vm.publicarProducto(p) }, enabled = !ocupado) {
                                        Text(stringResource(if (p.publicado) R.string.hide_publication else R.string.republish))
                                    }
                                    val borrarLabel = stringResource(R.string.delete_product_label, nombreProducto(p.id, p.nombre))
                                    TextButton(onClick = { eliminarPrenda = p }, enabled = !ocupado,
                                        modifier = Modifier.semantics { contentDescription = borrarLabel },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                                        Text(stringResource(R.string.delete))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item { Heading(stringResource(R.string.manage_orders), stringResource(R.string.manage_orders_hint)) }
                item { Opciones(listOf("Todo") + Catalogo.estados, filtro) { filtro = it } }
                val filtrados = pedidos.filter { filtro == "Todo" || it.estado == filtro }
                if (filtrados.isEmpty()) item { Empty(stringResource(R.string.no_admin_orders), stringResource(R.string.no_admin_orders_hint)) }
                items(filtrados, key = { "pedido-${it.pedido.id}" }) { p ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.order_number, p.pedido.id), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Etiqueta(textoCatalogo(p.estado))
                            Text(p.cliente?.nombre.orEmpty(), fontWeight = FontWeight.SemiBold)
                            Text(p.cliente?.correo.orEmpty(), style = MaterialTheme.typography.bodySmall)
                            Text(fecha(p.pedido.fecha), style = MaterialTheme.typography.bodySmall)
                            p.detalles.forEach { d ->
                                Text("${nombreProducto(d.productoId, d.nombre)} / ${d.talla} × ${d.cantidad}")
                            }
                            Text(dinero(p.pedido.totalCentavos) + " MXN", fontWeight = FontWeight.Bold)
                            Text(direccionVisible(p.pedido.direccion), style = MaterialTheme.typography.bodySmall)
                            if (p.pedido.nota.isNotBlank()) Text(p.pedido.nota, style = MaterialTheme.typography.bodySmall)
                            if (gestionar == p.pedido.id) {
                                OrderAdminEditor(p, ocupado, cerrar = { gestionar = null },
                                    guardar = { estado, carrier, guia, nota ->
                                        vm.actualizarPedidoAdmin(p.pedido.id, estado, carrier, guia, nota) {
                                            gestionar = null
                                            scope.launch { lista.animateScrollToItem(0) }
                                        }
                                    }, eliminar = { eliminarGuia = it })
                            } else Principal(stringResource(R.string.manage_order), !ocupado) { gestionar = p.pedido.id }
                        }
                    }
                }
            }
        }
    }
    if (salir) AlertDialog(onDismissRequest = { salir = false }, title = { Text(stringResource(R.string.logout_title)) },
        text = { Text(stringResource(R.string.logout_message)) },
        confirmButton = { TextButton(onClick = vm::logout) { Text(stringResource(R.string.logout)) } },
        dismissButton = { TextButton(onClick = { salir = false }) { Text(stringResource(R.string.back)) } })
    eliminarGuia?.let { e -> Confirmar(stringResource(R.string.delete_shipment_title), stringResource(R.string.delete_shipment_message), ocupado,
        { eliminarGuia = null }, { vm.eliminarEnvio(e); eliminarGuia = null; gestionar = null }) }
    eliminarPrenda?.let { p -> Confirmar(stringResource(R.string.delete_product_title),
        stringResource(R.string.delete_product_message, nombreProducto(p.id, p.nombre)), ocupado,
        { eliminarPrenda = null }, { vm.eliminarProducto(p) {
            eliminarPrenda = null
            if (editar == p.id) { editar = null; formulario = false }
        } }) }
}

@Composable
private fun AdminMetric(number: String, label: String, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(18.dp)) {
            Text(number, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ProductEditor(vm: ShopViewModel, p: Producto?, ocupado: Boolean, cerrar: () -> Unit, guardar: (Producto) -> Unit) {
    var nombre by rememberSaveable { mutableStateOf(p?.nombre.orEmpty()) }
    var descripcion by rememberSaveable { mutableStateOf(p?.descripcion.orEmpty()) }
    var precio by rememberSaveable { mutableStateOf(p?.let { BigDecimal.valueOf(it.precioCentavos, 2).toPlainString() }.orEmpty()) }
    var categoria by rememberSaveable { mutableStateOf(p?.categoria ?: Catalogo.categorias.first()) }
    var genero by rememberSaveable { mutableStateOf(p?.genero ?: Catalogo.generos.first()) }
    var tallas by rememberSaveable { mutableStateOf(p?.tallas ?: "XS,S,M,L,XL") }
    var foto by rememberSaveable { mutableStateOf(p?.imagenLocal.orEmpty()) }
    var captura by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val photos = remember(context) { ProductPhotos(context) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = captura?.let(Uri::parse)
        if (ok && uri != null) vm.importarFoto(uri) { foto = it }
        else if (uri != null) photos.discardCapture(uri)
        captura = null
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.importarFoto(uri) { foto = it }
    }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Heading(stringResource(if (p == null) R.string.new_product else R.string.edit_product), stringResource(R.string.product_form_hint))
            if (foto.isNotEmpty()) ProductPhoto(foto, nombre, Modifier.fillMaxWidth().height(210.dp))
            else Surface(Modifier.fillMaxWidth().height(105.dp), shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Box(contentAlignment = Alignment.Center) { Text(stringResource(R.string.add_photo_hint)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    runCatching { val uri = photos.captureUri(); captura = uri.toString(); camera.launch(uri) }
                        .onFailure { captura = null; vm.error.value = R.string.camera_unavailable }
                }, enabled = !ocupado, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.take_photo)) }
                OutlinedButton(onClick = {
                    runCatching { gallery.launch("image/*") }.onFailure { vm.error.value = R.string.err_photo }
                }, enabled = !ocupado, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.choose_photo)) }
            }
            Campo(stringResource(R.string.product_name), nombre, { nombre = it.take(80) })
            Campo(stringResource(R.string.product_description), descripcion, { descripcion = it.take(600) }, singleLine = false)
            Campo(stringResource(R.string.product_price), precio, { precio = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(12) }, type = KeyboardType.Decimal)
            Text(stringResource(R.string.product_gender), fontWeight = FontWeight.SemiBold)
            Opciones(Catalogo.generos, genero) { genero = it }
            Text(stringResource(R.string.product_category), fontWeight = FontWeight.SemiBold)
            Opciones(Catalogo.categorias, categoria) { categoria = it }
            Text(stringResource(R.string.product_sizes), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Catalogo.tallas.forEach { t -> FilterChip(t in tallas.split(','), {
                    val selected = tallas.split(',').filter { it.isNotBlank() }.toMutableSet()
                    if (t in selected) selected.remove(t) else selected.add(t)
                    tallas = Catalogo.tallas.filter { it in selected }.joinToString(",")
                }, label = { Text(t) }) }
            }
            Principal(stringResource(if (p == null) R.string.publish_catalog else R.string.save_product), !ocupado) {
                val cents = runCatching { BigDecimal(precio.replace(',', '.')).setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact() }.getOrDefault(0L)
                guardar(Producto(id = p?.id ?: 0, nombre = nombre, descripcion = descripcion, categoria = categoria,
                    genero = genero, precioCentavos = cents, estilo = p?.estilo ?: "playera", tono = p?.tono ?: 0xFFDDDAD3,
                    imagenLocal = foto, publicado = p?.publicado ?: true, tallas = tallas))
            }
            TextButton(onClick = cerrar, enabled = !ocupado) { Text(stringResource(R.string.cancel)) }
        }
    }
}

@Composable
private fun OrderAdminEditor(p: PedidoCompleto, ocupado: Boolean, cerrar: () -> Unit,
    guardar: (String, String, String, String) -> Unit, eliminar: (Envio) -> Unit) {
    val e = p.envios.firstOrNull()
    var estado by rememberSaveable(p.pedido.id) { mutableStateOf(p.estado) }
    var carrier by rememberSaveable(p.pedido.id) { mutableStateOf(e?.paqueteria.orEmpty()) }
    var guia by rememberSaveable(p.pedido.id) { mutableStateOf(e?.guia.orEmpty()) }
    var observaciones by rememberSaveable(p.pedido.id) { mutableStateOf(p.pedido.observacionesAdmin) }
    HorizontalDivider()
    Text(stringResource(R.string.shipment_status), fontWeight = FontWeight.Bold)
    Opciones(Catalogo.estados, estado) { estado = it }
    Campo(stringResource(R.string.carrier), carrier, { carrier = it.take(50) })
    Campo(stringResource(R.string.tracking_number), guia, { guia = it.take(50) })
    Text(stringResource(R.string.tracking_required_hint), style = MaterialTheme.typography.bodySmall)
    Campo(stringResource(R.string.observations), observaciones, { observaciones = it.take(200) }, singleLine = false)
    Principal(stringResource(R.string.update_order), !ocupado) { guardar(estado, carrier, guia, observaciones) }
    Row {
        TextButton(onClick = cerrar, enabled = !ocupado) { Text(stringResource(R.string.cancel)) }
        if (e != null) TextButton(onClick = { eliminar(e) }, enabled = !ocupado) { Text(stringResource(R.string.remove_tracking)) }
    }
}
