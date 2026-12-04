package org.utl.cloishop.ui

import androidx.compose.ui.res.stringResource
import org.utl.cloishop.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.utl.cloishop.ShopViewModel
import org.utl.cloishop.data.Direccion

@Composable
fun CuentaScreen(vm: ShopViewModel, perfil: () -> Unit, direcciones: () -> Unit, envios: () -> Unit, configuracion: () -> Unit) {
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    var salir by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Heading(stringResource(R.string.my_account), stringResource(R.string.account_subtitle))
        Icon(Icons.Outlined.AccountCircle, null, Modifier.size(64.dp))
        Text(usuario?.nombre ?: "", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(usuario?.correo ?: "")
        HorizontalDivider()
        ListItem(headlineContent = { Text(stringResource(R.string.my_profile)) }, supportingContent = { Text(stringResource(R.string.profile_hint)) }, leadingContent = { Icon(Icons.Outlined.Person, null) }, trailingContent = { Text("→") }, modifier = Modifier.clickable(onClick = perfil))
        ListItem(headlineContent = { Text(stringResource(R.string.my_addresses)) }, supportingContent = { Text(stringResource(R.string.addresses_hint)) }, leadingContent = { Icon(Icons.Outlined.LocationOn, null) }, trailingContent = { Text("→") }, modifier = Modifier.clickable(onClick = direcciones))
        ListItem(headlineContent = { Text(stringResource(R.string.my_shipments)) }, supportingContent = { Text(stringResource(R.string.shipments_hint)) }, leadingContent = { Icon(Icons.Outlined.Place, null) }, trailingContent = { Text("→") }, modifier = Modifier.clickable(onClick = envios))
        HorizontalDivider()
        ListItem(headlineContent = { Text(stringResource(R.string.settings)) },
            supportingContent = { Text(stringResource(R.string.settings_hint)) },
            leadingContent = { Icon(Icons.Outlined.Settings, null) }, trailingContent = { Text("→") },
            modifier = Modifier.clickable(onClick = configuracion))
        OutlinedButton(onClick = { salir = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.logout)) }
        Text(stringResource(R.string.brand_footer), style = MaterialTheme.typography.bodySmall)
    }
    if (salir) AlertDialog(onDismissRequest = { salir = false }, title = { Text(stringResource(R.string.logout_title)) },
        text = { Text(stringResource(R.string.logout_message)) },
        confirmButton = { TextButton(onClick = vm::logout) { Text(stringResource(R.string.logout)) } },
        dismissButton = { TextButton(onClick = { salir = false }) { Text(stringResource(R.string.back)) } })
}

@Composable
fun PerfilScreen(vm: ShopViewModel, volver: () -> Unit) {
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    val u = usuario ?: return
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    var nombre by rememberSaveable { mutableStateOf(u.nombre) }
    var correo by rememberSaveable { mutableStateOf(u.correo) }
    var telefono by rememberSaveable { mutableStateOf(u.telefono) }
    var password by rememberSaveable { mutableStateOf("") }
    var borrar by remember { mutableStateOf(false) }
    var confirmarPassword by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Heading(stringResource(R.string.my_profile), stringResource(R.string.profile_subtitle))
        Campo(stringResource(R.string.name), nombre, { nombre = it.take(60) })
        Campo(stringResource(R.string.email), correo, { correo = it.take(100) }, type = KeyboardType.Email)
        Campo(stringResource(R.string.phone_optional), telefono, { telefono = it.filter(Char::isDigit).take(10) }, type = KeyboardType.Phone)
        Campo(stringResource(R.string.new_password), password, { password = it.take(72) }, password = true)
        Text(stringResource(R.string.keep_password), style = MaterialTheme.typography.bodySmall)
        Principal(stringResource(R.string.save_profile), !ocupado) { vm.perfil(nombre, correo, telefono, password, volver) }
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text(stringResource(R.string.delete_account), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.delete_account_hint), style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { borrar = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.delete_my_account)) }
    }
    if (borrar) AlertDialog(onDismissRequest = { borrar = false }, title = { Text(stringResource(R.string.delete_account_title)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.delete_account_message))
            Campo(stringResource(R.string.current_password), confirmarPassword, { confirmarPassword = it }, password = true)
        } }, confirmButton = { TextButton(onClick = { vm.eliminarCuenta(confirmarPassword) }, enabled = !ocupado && confirmarPassword.isNotEmpty()) { Text(stringResource(R.string.delete_account)) } },
        dismissButton = { TextButton(onClick = { borrar = false; confirmarPassword = "" }) { Text(stringResource(R.string.keep)) } })
}

@Composable
fun DireccionesScreen(vm: ShopViewModel) {
    val direcciones by vm.direcciones.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    var form by remember { mutableStateOf(false) }
    var editar by remember { mutableStateOf<Direccion?>(null) }
    var borrar by remember { mutableStateOf<Direccion?>(null) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Heading(stringResource(R.string.my_addresses), stringResource(R.string.addresses_subtitle)) }
        item { Principal(stringResource(R.string.add_address)) { editar = null; form = true } }
        if (direcciones.isEmpty()) item { Empty(stringResource(R.string.no_addresses), stringResource(R.string.no_addresses_hint)) }
        items(direcciones, key = { it.id }) { d -> OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(d.alias, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(direccionVisible(d.resumen()))
                Row {
                    TextButton(onClick = { editar = d; form = true }) { Text(stringResource(R.string.edit)) }
                    TextButton(onClick = { borrar = d }) { Text(stringResource(R.string.delete)) }
                }
            }
        } }
    }
    if (form) DireccionForm(editar, ocupado, { form = false }) { d -> vm.guardarDireccion(d) { form = false } }
    borrar?.let { d -> Confirmar(stringResource(R.string.delete_address_title, d.alias), stringResource(R.string.delete_address_message), ocupado,
        { borrar = null }, { vm.eliminarDireccion(d.id); borrar = null }) }
}

@Composable
private fun DireccionForm(d: Direccion?, ocupado: Boolean, cerrar: () -> Unit, guardar: (Direccion) -> Unit) {
    var alias by rememberSaveable { mutableStateOf(d?.alias ?: "") }
    var destinatario by rememberSaveable { mutableStateOf(d?.destinatario ?: "") }
    var calle by rememberSaveable { mutableStateOf(d?.calle ?: "") }
    var ciudad by rememberSaveable { mutableStateOf(d?.ciudad ?: "") }
    var estado by rememberSaveable { mutableStateOf(d?.estado ?: "") }
    var cp by rememberSaveable { mutableStateOf(d?.codigoPostal ?: "") }
    AlertDialog(onDismissRequest = cerrar, title = { Text(if (d == null) stringResource(R.string.new_address) else stringResource(R.string.edit_address)) },
        text = { Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Campo(stringResource(R.string.address_alias), alias, { alias = it.take(50) })
            Campo(stringResource(R.string.recipient), destinatario, { destinatario = it.take(100) })
            Campo(stringResource(R.string.street), calle, { calle = it.take(150) })
            Campo(stringResource(R.string.city), ciudad, { ciudad = it.take(80) })
            Campo(stringResource(R.string.state), estado, { estado = it.take(80) })
            Campo(stringResource(R.string.postal_code), cp, { cp = it.filter(Char::isDigit).take(5) }, type = KeyboardType.Number)
        } }, confirmButton = { TextButton(enabled = !ocupado, onClick = {
            guardar(Direccion(id = d?.id ?: 0, usuarioId = d?.usuarioId ?: 0, alias = alias, destinatario = destinatario,
                calle = calle, ciudad = ciudad, estado = estado, codigoPostal = cp))
        }) { Text(stringResource(R.string.save)) } }, dismissButton = { TextButton(onClick = cerrar) { Text(stringResource(R.string.cancel)) } })
}


