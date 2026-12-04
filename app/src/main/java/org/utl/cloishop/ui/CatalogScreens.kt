package org.utl.cloishop.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.utl.cloishop.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.utl.cloishop.ShopViewModel
import org.utl.cloishop.data.Catalogo

@Composable
fun InicioScreen(vm: ShopViewModel, catalogo: () -> Unit, producto: (Long) -> Unit) {
    val productos by vm.productos.collectAsStateWithLifecycle()
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { Text(stringResource(R.string.hello_name, usuario?.nombre?.substringBefore(' ')?.uppercase() ?: ""), fontSize = 11.sp, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Column(Modifier.fillMaxWidth().background(Color(0xFF171717)).padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("THE EVERYDAY EDIT / 01", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(stringResource(R.string.hero_title), fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 39.sp, color = Color.White)
                Text(stringResource(R.string.hero_subtitle), color = Color.LightGray, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = catalogo, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) { Text(stringResource(R.string.explore_collection)) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.favorites), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = catalogo) { Text(stringResource(R.string.view_all)) }
            }
        }
        productos.take(4).chunked(2).forEach { fila -> item {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                fila.forEach { p -> ProductoCard(p, { producto(p.id) }, Modifier.weight(1f)) }
            }
        } }
        item { Text(stringResource(R.string.home_footer), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
fun CatalogoScreen(vm: ShopViewModel, detalle: (Long) -> Unit) {
    val productos by vm.productos.collectAsStateWithLifecycle()
    var busqueda by rememberSaveable { mutableStateOf("") }
    var genero by rememberSaveable { mutableStateOf("Todo") }
    var categoria by rememberSaveable { mutableStateOf("Todas") }
    val resources = LocalResources.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val filtrados = productos.filter { (genero == "Todo" || it.genero == genero) &&
        (categoria == "Todas" || it.categoria == categoria) && nombreProducto(resources, it.id, it.nombre).contains(busqueda.trim(), ignoreCase = true) }
    LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item(span = { GridItemSpan(2) }) { Heading(stringResource(R.string.collection), stringResource(R.string.collection_subtitle)) }
        item(span = { GridItemSpan(2) }) { OutlinedTextField(busqueda, { busqueda = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.search_clothing)) }, singleLine = true, leadingIcon = { Icon(Icons.Outlined.Search, null) }) }
        item(span = { GridItemSpan(2) }) { Column {
            Opciones(listOf("Todo", "Mujer", "Hombre"), genero) { genero = it }
            Opciones(listOf("Todas", "Playeras", "Pantalones", "Sudaderas", "Chamarras"), categoria) { categoria = it }
            Text(pluralStringResource(R.plurals.item_count, filtrados.size, filtrados.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } }
        if (filtrados.isEmpty()) item(span = { GridItemSpan(2) }) { Empty(stringResource(R.string.no_results), stringResource(R.string.no_results_hint)) }
        items(filtrados, key = { it.id }) { p -> ProductoCard(p, { focus.clearFocus(); keyboard?.hide(); detalle(p.id) }) }
    }
}

@Composable
fun ProductoScreen(vm: ShopViewModel, id: Long, carrito: () -> Unit) {
    val productos by vm.productos.collectAsStateWithLifecycle()
    val p = productos.find { it.id == id }
    var talla by rememberSaveable(id) { mutableStateOf("") }
    var cantidad by rememberSaveable(id) { mutableIntStateOf(1) }
    if (p == null) { Box(Modifier.padding(24.dp)) { Empty(stringResource(R.string.product_unavailable), stringResource(R.string.return_catalog)) }; return }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Prenda(p, Modifier.fillMaxWidth().height(300.dp))
        Etiqueta("${textoCatalogo(p.genero)} / ${textoCatalogo(p.categoria)}")
        Heading(nombreProducto(p.id, p.nombre), descripcionProducto(p))
        Text(dinero(p.precioCentavos), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.select_size), fontWeight = FontWeight.SemiBold)
        Opciones(p.tallasDisponibles, talla) { talla = it }
        Text(stringResource(R.string.quantity), fontWeight = FontWeight.SemiBold)
        Cantidad(cantidad) { cantidad = it }
        Principal(stringResource(R.string.add_to_cart), talla.isNotEmpty()) { vm.agregar(p.id, talla, cantidad, carrito) }
        Text(stringResource(R.string.max_units), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}


