package org.utl.cloishop

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.os.LocaleListCompat
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertFalse
import org.utl.cloishop.data.*
import java.io.File

class AdminJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private fun waitText(text: String) {
        rule.waitUntil(60_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun click(text: String, last: Boolean = false) {
        rule.waitUntil(60_000) { rule.onAllNodesWithTag("aviso").fetchSemanticsNodes().isEmpty() }
        val matcher = hasText(text) and hasClickAction()
        if (rule.onAllNodes(matcher).fetchSemanticsNodes().isEmpty())
            rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(matcher)
        val node = if (last) rule.onAllNodes(matcher).onLast() else rule.onAllNodes(matcher).onFirst()
        runCatching { node.performScrollTo() }
        node.performClick()
    }
    private fun fill(label: String, value: String) {
        val matcher = hasText(label) and hasSetTextAction()
        if (rule.onAllNodes(matcher).fetchSemanticsNodes().isEmpty())
            rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(matcher)
        val node = rule.onNode(matcher)
        runCatching { node.performScrollTo() }
        node.performTextReplacement(value)
    }
    private fun login(email: String, password: String) {
        waitText("Hola de nuevo")
        fill("Correo electrónico", email); fill("Contraseña", password); click("Iniciar sesión")
    }
    private fun logout() { click("Cerrar sesión"); click("Cerrar sesión", last = true); waitText("Hola de nuevo") }
    private fun capture(name: String) {
        rule.waitForIdle()
        val folder = File(rule.activity.getExternalFilesDir(null), "evidencias").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun administradorPublicaYClienteCompraYRecibeSeguimiento() {
        rule.runOnUiThread { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("es")) }
        val name = "Camisa Campus ${System.nanoTime().toString().takeLast(5)}"
        val email = "campus${System.nanoTime()}@prueba.com"
        login(AdminAccount.EMAIL, AdminAccount.PASSWORD)
        waitText("Tu tienda, al día")
        click("Publicar prenda")
        // Imagen controlada: se intercepta únicamente el selector externo de archivos.
        // La importación, la publicación y el resto del recorrido usan la app real.
        val uri = ProductPhotos(rule.activity).captureUri()
        val bitmap = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawColor(Color.rgb(238, 237, 234))
            drawRect(85f, 90f, 215f, 325f, Paint().apply { color = Color.DKGRAY })
        }
        rule.activity.contentResolver.openOutputStream(uri)!!.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        val filter = IntentFilter(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); addDataType("image/*")
        }
        val monitor = instrumentation.addMonitor(filter,
            Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(uri)), true)
        try { click("Elegir foto"); fill("Nombre de la prenda", name) }
        finally { instrumentation.removeMonitor(monitor) }
        fill("Características y descripción", "Camisa de algodon con manga larga y corte relajado para el campus.")
        fill("Precio (MXN)", "349.90")
        click("Publicar en catálogo")
        waitText(name)
        capture("admin_01_publicacion")
        logout()
        click("Crear una cuenta")
        fill("Nombre", "Cliente Campus UI")
        fill("Correo electrónico", email)
        fill("Contraseña (mínimo 8 caracteres)", "Prueba123")
        fill("Confirmar contraseña", "Prueba123")
        click("Crear mi cuenta")
        waitText(name)
        click(name)
        waitText("Selecciona tu talla")
        rule.onNodeWithText("349.90", substring = true).assertExists()
        capture("admin_02_cliente_producto")
        click("M"); click("Agregar al carrito")
        waitText("Tu carrito"); click("Continuar con mi pedido")
        click("Gestionar direcciones"); click("Agregar dirección")
        fill("Alias (Casa, Escuela…)", "Campus")
        fill("Destinatario", "Cliente Campus UI")
        fill("Calle, número y colonia", "Calle Campus 123")
        fill("Ciudad", "Leon"); fill("Estado", "Guanajuato"); fill("Código postal", "37000")
        click("Guardar"); waitText("Campus")
        rule.onNodeWithContentDescription("Volver").performClick()
        click("Campus"); click("Realizar pedido"); click("Confirmar")
        waitText("Mis pedidos"); rule.onNodeWithText("Recibido").assertExists()
        click("Cuenta"); logout()
        login(AdminAccount.EMAIL, AdminAccount.PASSWORD)
        waitText("Tu tienda, al día"); click("Pedidos")
        waitText("Cliente Campus UI")
        click("Gestionar pedido"); click("Empaquetando", last = true); click("Actualizar pedido")
        waitText("Empaquetando")
        click("Gestionar pedido"); click("Enviado", last = true)
        fill("Paquetería", "Cloi Express"); fill("Número de guía", "CLOI-CAMPUS-UI")
        click("Actualizar pedido"); waitText("Enviado")
        capture("admin_03_pedido_enviado")
        click("Prendas")
        val borrar = hasContentDescription("Eliminar $name")
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(borrar)
        rule.onNode(borrar).performClick()
        waitText("¿Eliminar esta prenda?")
        click("Conservar")
        rule.onNode(borrar).assertExists()
        rule.onNode(borrar).performClick()
        rule.onNode(hasText("Eliminar") and hasAnyAncestor(isDialog())).performClick()
        rule.waitUntil(60_000) { rule.onAllNodes(borrar).fetchSemanticsNodes().isEmpty() }
        rule.activityRule.scenario.recreate()
        waitText("Tu tienda, al día")
        runBlocking {
            val repo = ShopRepository(ShopDatabase.get(rule.activity))
            assertFalse(repo.dao.productosAdmin().first().any { it.nombre == name })
        }
        logout(); login(email, "Prueba123")
        waitText("Explorar colección  →"); click("Pedidos")
        waitText("Enviado"); click("Ver detalles  →")
        rule.onAllNodesWithText("Editar pedido").assertCountEquals(0)
        click("Consultar mis envíos")
        waitText("Guía: CLOI-CAMPUS-UI")
        rule.onAllNodesWithText("Agregar envío").assertCountEquals(0)
        capture("admin_04_cliente_seguimiento")
        rule.onNodeWithContentDescription("Volver").performClick()
        rule.onNodeWithContentDescription("Volver").performClick()
        click("Cuenta"); click("Mi perfil"); click("Eliminar mi cuenta")
        fill("Contraseña actual", "Prueba123"); click("Eliminar cuenta")
        waitText("Hola de nuevo")
    }
}
