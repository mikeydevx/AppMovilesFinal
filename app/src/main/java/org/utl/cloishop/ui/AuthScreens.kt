package org.utl.cloishop.ui

import androidx.compose.ui.res.stringResource
import org.utl.cloishop.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.utl.cloishop.ShopViewModel

@Composable
fun LoginScreen(vm: ShopViewModel, configuracion: () -> Unit, registro: () -> Unit) {
    var correo by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(Color(0xFF161616)).padding(28.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("CloiShop", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
            Text(stringResource(R.string.brand_slogan), color = Color.White, fontSize = 40.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.brand_collection), color = Color.LightGray, fontSize = 11.sp, letterSpacing = 2.sp)
        }
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = configuracion) { Text(stringResource(R.string.settings)) }
            }
            Heading(stringResource(R.string.welcome_back), stringResource(R.string.login_subtitle))
            Campo(stringResource(R.string.email), correo, { correo = it }, type = KeyboardType.Email)
            Campo(stringResource(R.string.password), password, { password = it }, password = true)
            Principal(stringResource(R.string.login), correo.isNotBlank() && password.isNotEmpty()) { vm.login(correo, password) }
            OutlinedButton(onClick = registro, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) { Text(stringResource(R.string.create_account)) }
            Text(stringResource(R.string.style_starts), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun RegistroScreen(vm: ShopViewModel, volver: () -> Unit) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = volver) { Text(stringResource(R.string.back_login)) }
        Heading(stringResource(R.string.join), stringResource(R.string.register_subtitle))
        Campo(stringResource(R.string.name), nombre, { nombre = it.take(60) })
        Campo(stringResource(R.string.email), correo, { correo = it.take(100) }, type = KeyboardType.Email)
        Campo(stringResource(R.string.phone_optional), telefono, { telefono = it.filter(Char::isDigit).take(10) }, type = KeyboardType.Phone)
        Campo(stringResource(R.string.password_min), password, { password = it.take(72) }, password = true)
        Campo(stringResource(R.string.confirm_password), confirmar, { confirmar = it.take(72) }, password = true)
        if (confirmar.isNotEmpty() && confirmar != password) Text(stringResource(R.string.password_mismatch), color = MaterialTheme.colorScheme.error)
        Principal(stringResource(R.string.create_my_account), nombre.isNotBlank() && correo.isNotBlank() && password.length >= 8 && password == confirmar) {
            vm.registrar(nombre, correo, telefono, password)
        }
        Text(stringResource(R.string.register_footer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


