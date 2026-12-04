package org.utl.cloishop.ui

import androidx.compose.ui.res.stringResource
import org.utl.cloishop.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.*
import org.utl.cloishop.data.Producto
import java.text.NumberFormat
import java.util.*

fun dinero(centavos: Long): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(centavos / 100.0)

@Composable
fun Heading(titulo: String, subtitulo: String? = null) {
    Column(Modifier.padding(vertical = 10.dp)) {
        Text(titulo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        subtitulo?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
fun Campo(label: String, value: String, change: (String) -> Unit, modifier: Modifier = Modifier,
          type: KeyboardType = KeyboardType.Text, password: Boolean = false, singleLine: Boolean = true) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(value = value, onValueChange = change, label = { Text(label) },
        modifier = modifier.fillMaxWidth(), singleLine = singleLine, maxLines = if (singleLine) 1 else 3,
        shape = RoundedCornerShape(10.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else type),
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (password) { { TextButton(onClick = { visible = !visible }) {
            Text(if (visible) stringResource(R.string.hide) else stringResource(R.string.show))
        } } } else null)
}

@Composable
fun Principal(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(8.dp)) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun Empty(titulo: String, texto: String, boton: String? = null, action: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(Icons.Outlined.ShoppingCart, null, Modifier.size(38.dp))
        Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(texto, color = MaterialTheme.colorScheme.onSurfaceVariant)
        boton?.let { Principal(it, onClick = action) }
    }
}

@Composable
fun Etiqueta(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier
        .clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 9.dp, vertical = 5.dp))
}

@Composable
fun Confirmar(titulo: String, texto: String, ocupado: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(titulo) }, text = { Text(texto) },
        confirmButton = { TextButton(onClick = onConfirm, enabled = !ocupado) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.keep)) } })
}

@Composable
fun Cantidad(cantidad: Int, change: (Int) -> Unit) {
    val decrease = stringResource(R.string.decrease_quantity)
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        OutlinedIconButton(onClick = { change(cantidad - 1) }, enabled = cantidad > 1) { Text("−", modifier = Modifier.semantics { contentDescription = decrease }) }
        Text("$cantidad", modifier = Modifier.padding(horizontal = 18.dp), fontWeight = FontWeight.Bold)
        OutlinedIconButton(onClick = { change(cantidad + 1) }, enabled = cantidad < 10) { Icon(Icons.Outlined.Add, stringResource(R.string.increase_quantity)) }
    }
}

@Composable
fun Opciones(opciones: List<String>, seleccion: String, change: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { option -> FilterChip(selected = seleccion == option, onClick = { change(option) }, label = { Text(textoCatalogo(option)) }) }
    }
}

@Composable
fun ProductoCard(p: Producto, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Prenda(p, Modifier.fillMaxWidth().aspectRatio(.82f))
        Column(Modifier.padding(top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(textoCatalogo(p.genero).uppercase(), fontSize = 10.sp, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(nombreProducto(p.id, p.nombre), style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(dinero(p.precioCentavos), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// Ilustraciones vectoriales originales: no dependen de imágenes remotas.
@Composable
fun Prenda(p: Producto, modifier: Modifier = Modifier) {
    if (p.imagenLocal.isNotEmpty()) {
        ProductPhoto(p.imagenLocal, nombreProducto(p.id, p.nombre), modifier)
        return
    }
    val backdrop = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier.clip(RoundedCornerShape(8.dp)).background(backdrop)) {
        val illustrationWidth = 360f
        val illustrationHeight = 440f
        val fitScale = minOf(size.width / illustrationWidth, size.height / illustrationHeight)
        // Escala uniforme: la prenda conserva su forma en cualquier tamaño de tarjeta.
        withTransform({
            translate(
                left = (size.width - illustrationWidth * fitScale) / 2f,
                top = (size.height - illustrationHeight * fitScale) / 2f
            )
            scale(scaleX = fitScale, scaleY = fitScale, pivot = Offset.Zero)
        }) {
            val w = illustrationWidth; val h = illustrationHeight
            fun path(vararg coords: Float): Path = Path().apply {
                moveTo(coords[0] * w, coords[1] * h)
                for (i in 2 until coords.size step 2) lineTo(coords[i] * w, coords[i + 1] * h)
                close()
            }
            val pantalon = p.estilo == "pantalon"
            val prenda = if (pantalon) path(.30f,.18f,.70f,.18f,.78f,.85f,.55f,.85f,.50f,.48f,.45f,.85f,.22f,.85f)
            else path(.36f,.23f,.22f,.29f,.10f,.47f,.25f,.56f,.31f,.45f,.29f,.80f,.71f,.80f,.69f,.45f,.75f,.56f,.90f,.47f,.78f,.29f,.64f,.23f)
            drawOval(Color.Black.copy(alpha = .07f), topLeft = Offset(w*.20f,h*.85f), size = androidx.compose.ui.geometry.Size(w*.60f,h*.04f))
            drawPath(prenda, Color(p.tono))
            drawPath(prenda, Color.Black.copy(alpha = .12f), style = Stroke(w*.006f))
            if (pantalon) {
                drawLine(Color.Black.copy(alpha = .2f), Offset(w*.31f,h*.24f), Offset(w*.69f,h*.24f), w*.007f)
                drawLine(Color.Black.copy(alpha = .16f), Offset(w*.50f,h*.25f), Offset(w*.50f,h*.44f), w*.006f)
                drawLine(Color.White.copy(alpha = .18f), Offset(w*.36f,h*.40f), Offset(w*.33f,h*.81f), w*.008f)
            } else {
                drawArc(Color.Black.copy(alpha = .24f), 0f, 180f, false, Offset(w*.37f,h*.16f), androidx.compose.ui.geometry.Size(w*.26f,h*.15f), style = Stroke(w*.025f))
                drawLine(Color.Black.copy(alpha = .13f), Offset(w*.32f,h*.76f), Offset(w*.68f,h*.76f), w*.006f)
                if (p.estilo == "sudadera") {
                    drawPath(path(.36f,.23f,.38f,.14f,.50f,.10f,.62f,.14f,.64f,.23f,.50f,.30f), Color(p.tono))
                    drawPath(path(.40f,.60f,.60f,.60f,.64f,.70f,.36f,.70f), Color.Black.copy(alpha = .09f))
                    drawLine(Color.White.copy(alpha=.5f), Offset(w*.45f,h*.30f), Offset(w*.44f,h*.44f), w*.008f)
                    drawLine(Color.White.copy(alpha=.5f), Offset(w*.55f,h*.30f), Offset(w*.56f,h*.44f), w*.008f)
                }
                if (p.estilo == "chamarra") {
                    drawLine(Color.White.copy(alpha = .6f), Offset(w*.50f,h*.29f), Offset(w*.50f,h*.80f), w*.009f)
                    drawLine(Color.Black.copy(alpha = .4f), Offset(w*.35f,h*.55f), Offset(w*.42f,h*.59f), w*.009f)
                    drawLine(Color.Black.copy(alpha = .4f), Offset(w*.58f,h*.59f), Offset(w*.65f,h*.55f), w*.009f)
                }
            }
        }
    }
}


