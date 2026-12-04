package org.utl.cloishop.ui

import androidx.compose.ui.res.stringResource
import org.utl.cloishop.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalResources
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import org.utl.cloishop.ShopViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow

@Composable
fun CloiShopApp(vm: ShopViewModel) {
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    val iniciando by vm.iniciando.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    var settings by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(vm, resources) { vm.mensajes.receiveAsFlow().collectLatest { snackbar.showSnackbar(resources.getString(it)) } }
    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = {
        SnackbarHost(snackbar, Modifier.navigationBarsPadding().padding(bottom = if (usuario == null || usuario?.esAdmin == true) 0.dp else 80.dp)) {
            Snackbar(it, modifier = Modifier.testTag("aviso"))
        }
    }) { outer ->
        Box(Modifier.fillMaxSize().padding(outer)) {
            if (iniciando) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else key(usuario?.id) {
                when {
                    usuario == null -> AuthNavigation(vm) { settings = true }
                    usuario?.esAdmin == true -> AdminScreen(vm) { settings = true }
                    else -> ShopNavigation(vm) { settings = true }
                }
            }
            if (ocupado) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface.copy(alpha = .65f)), contentAlignment = Alignment.Center) {
                    // Bloquea pulsaciones repetidas mientras se confirma la operación.
                    Surface(onClick = {}, modifier = Modifier.fillMaxSize(), color = Color.Transparent) {}
                    CircularProgressIndicator()
                }
            }
        }
    }
    if (settings) SettingsDialog(vm) { settings = false }
    error?.let { message -> AlertDialog(onDismissRequest = { vm.error.value = null }, title = { Text(stringResource(R.string.review_data)) },
        text = { Text(stringResource(message)) }, confirmButton = { TextButton(onClick = { vm.error.value = null }) { Text(stringResource(R.string.understood)) } }) }
}

@Composable
private fun AuthNavigation(vm: ShopViewModel, configuracion: () -> Unit) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "login", modifier = Modifier.safeDrawingPadding()) {
        composable("login") { LoginScreen(vm, configuracion) { nav.navigate("registro") } }
        composable("registro") { RegistroScreen(vm) { nav.popBackStack() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShopNavigation(vm: ShopViewModel, configuracion: () -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val ruta = entry?.destination?.route ?: "inicio"
    val carrito by vm.carrito.collectAsStateWithLifecycle()
    val tabs = listOf("inicio", "catalogo", "carrito", "pedidos", "cuenta")
    val labels = listOf(stringResource(R.string.home), stringResource(R.string.catalog), stringResource(R.string.cart), stringResource(R.string.orders), stringResource(R.string.account))
    val icons = listOf(Icons.Outlined.Home, Icons.AutoMirrored.Outlined.List, Icons.Outlined.ShoppingCart, Icons.Outlined.DateRange, Icons.Outlined.Person)
    fun tab(route: String) { nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true
    } }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("CloiShop", fontWeight = FontWeight.Black, fontSize = 26.sp, letterSpacing = (-1).sp) },
                navigationIcon = { if (ruta !in tabs) IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) } },
                actions = { Text("EST. 2026", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 20.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface))
        },
        bottomBar = {
            if (ruta in tabs) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                tabs.forEachIndexed { i, route -> NavigationBarItem(selected = ruta == route, onClick = { tab(route) },
                    icon = { BadgedBox(badge = { if (route == "carrito" && carrito.isNotEmpty()) Badge { Text("${carrito.sumOf { it.cantidad }}") } }) {
                        Icon(icons[i], null)
                    } }, label = { Text(labels[i]) }, colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer)) }
            }
        }
    ) { inner ->
        NavHost(nav, startDestination = "inicio", modifier = Modifier.padding(inner)) {
            composable("inicio") { InicioScreen(vm, { tab("catalogo") }, { nav.navigate("producto/$it") }) }
            composable("catalogo") { CatalogoScreen(vm) { nav.navigate("producto/$it") } }
            composable("producto/{id}") { e -> ProductoScreen(vm, e.arguments?.getString("id")?.toLongOrNull() ?: 0) { tab("carrito") } }
            composable("carrito") { CarritoScreen(vm, { tab("catalogo") }, { nav.navigate("checkout") }) }
            composable("checkout") { CheckoutScreen(vm, { nav.navigate("direcciones") }, { tab("pedidos") }) }
            composable("pedidos") { PedidosScreen(vm, { nav.navigate("pedido/$it") }, { nav.navigate("envios") }, { tab("catalogo") }) }
            composable("pedido/{id}") { e -> PedidoScreen(vm, e.arguments?.getString("id")?.toLongOrNull() ?: 0,
                { nav.navigate("envios") }, { nav.navigate("direcciones") }, { nav.popBackStack() }) }
            composable("envios") { EnviosScreen(vm) { tab("pedidos") } }
            composable("cuenta") { CuentaScreen(vm, { nav.navigate("perfil") }, { nav.navigate("direcciones") }, { nav.navigate("envios") }, configuracion) }
            composable("perfil") { PerfilScreen(vm) { nav.popBackStack() } }
            composable("direcciones") { DireccionesScreen(vm) }
        }
    }
}

