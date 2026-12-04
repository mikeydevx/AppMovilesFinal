package org.utl.cloishop.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import org.utl.cloishop.R
import org.utl.cloishop.data.Producto
import org.utl.cloishop.data.Catalogo
import java.text.SimpleDateFormat
import java.util.Date

// Los valores de Room y de los filtros son estables en ambos idiomas.
@Composable
fun textoCatalogo(valor: String): String = when (valor) {
    "Todo" -> stringResource(R.string.filter_all)
    "Todas" -> stringResource(R.string.filter_categories)
    "Mujer" -> stringResource(R.string.women)
    "Hombre" -> stringResource(R.string.men)
    "Playeras" -> stringResource(R.string.tshirts)
    "Pantalones" -> stringResource(R.string.pants)
    "Sudaderas" -> stringResource(R.string.hoodies)
    "Chamarras" -> stringResource(R.string.jackets)
    "Recibido" -> stringResource(R.string.received)
    "Empaquetando" -> stringResource(R.string.packing)
    "Pendiente" -> stringResource(R.string.pending)
    "En preparación" -> stringResource(R.string.preparing)
    "Enviado" -> stringResource(R.string.shipped)
    "En camino" -> stringResource(R.string.in_transit)
    "Entregado" -> stringResource(R.string.delivered)
    else -> valor
}

fun nombreProducto(resources: Resources, id: Long, fallback: String): String {
    if (Catalogo.productos.firstOrNull { it.id == id }?.nombre != fallback) return fallback
    return when (id) {
    1L -> resources.getString(R.string.product_1_name)
    2L -> resources.getString(R.string.product_2_name)
    3L -> resources.getString(R.string.product_3_name)
    4L -> resources.getString(R.string.product_4_name)
    5L -> resources.getString(R.string.product_5_name)
    6L -> resources.getString(R.string.product_6_name)
    7L -> resources.getString(R.string.product_7_name)
    8L -> resources.getString(R.string.product_8_name)
    9L -> resources.getString(R.string.product_9_name)
    10L -> resources.getString(R.string.product_10_name)
    11L -> resources.getString(R.string.product_11_name)
    12L -> resources.getString(R.string.product_12_name)
    else -> fallback
    }
}

@Composable
fun nombreProducto(id: Long, fallback: String): String = nombreProducto(LocalResources.current, id, fallback)

@Composable
fun descripcionProducto(p: Producto): String {
    if (Catalogo.productos.firstOrNull { it.id == p.id }?.descripcion != p.descripcion) return p.descripcion
    return when (p.id) {
    1L -> stringResource(R.string.product_1_description)
    2L -> stringResource(R.string.product_2_description)
    3L -> stringResource(R.string.product_3_description)
    4L -> stringResource(R.string.product_4_description)
    5L -> stringResource(R.string.product_5_description)
    6L -> stringResource(R.string.product_6_description)
    7L -> stringResource(R.string.product_7_description)
    8L -> stringResource(R.string.product_8_description)
    9L -> stringResource(R.string.product_9_description)
    10L -> stringResource(R.string.product_10_description)
    11L -> stringResource(R.string.product_11_description)
    12L -> stringResource(R.string.product_12_description)
    else -> p.descripcion
    }
}

@Composable
fun fecha(millis: Long): String = SimpleDateFormat("dd MMM yyyy · HH:mm", LocalConfiguration.current.locales[0]).format(Date(millis))

@Composable
fun direccionVisible(resumen: String): String = if (LocalConfiguration.current.locales[0].language == "en")
    resumen.replace(", C.P. ", ", ZIP ") else resumen
