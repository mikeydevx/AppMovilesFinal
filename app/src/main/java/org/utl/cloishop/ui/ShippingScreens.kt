package org.utl.cloishop.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.utl.cloishop.R
import org.utl.cloishop.ShopViewModel
import org.utl.cloishop.data.Catalogo

// El cliente consulta; la administración actualiza estados y guías.
@Composable
fun EnviosScreen(vm: ShopViewModel, pedidosScreen: () -> Unit) {
    val pedidos by vm.pedidos.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { Heading(stringResource(R.string.my_shipments), stringResource(R.string.customer_tracking_hint)) }
        if (pedidos.isEmpty()) item {
            Empty(stringResource(R.string.first_order), stringResource(R.string.first_order_hint), stringResource(R.string.go_orders), pedidosScreen)
        }
        items(pedidos, key = { it.pedido.id }) { p ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.order_number, p.pedido.id), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Etiqueta(textoCatalogo(p.estado))
                    val paso = Catalogo.estados.indexOf(p.estado)
                    Catalogo.estados.forEachIndexed { index, status ->
                        Text("${if (index <= paso) "●" else "○"}  ${textoCatalogo(status)}")
                    }
                    val e = p.envios.firstOrNull()
                    if (p.pedido.observacionesAdmin.isNotBlank()) Text(p.pedido.observacionesAdmin, style = MaterialTheme.typography.bodySmall)
                    if (e == null) Text(stringResource(R.string.tracking_not_ready), style = MaterialTheme.typography.bodySmall)
                    else {
                        Text(e.paqueteria.removeSuffix(" (ficticia)"), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.tracking_value, e.guia))
                    }
                    HorizontalDivider()
                    Text(direccionVisible(p.pedido.direccion), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
