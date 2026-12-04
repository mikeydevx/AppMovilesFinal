package org.utl.cloishop

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.Before
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import org.junit.rules.TestWatcher
import org.junit.runner.Description

class ShopJourneyTest {
    @get:Rule(order = 0) val rule = createAndroidComposeRule<MainActivity>()
    @Before fun idiomaDeLaPrueba() {
        rule.runOnUiThread { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("es")) }
    }
    @get:Rule(order = 1) val evidenceOnFailure = object : TestWatcher() {
        override fun failed(e: Throwable?, description: Description?) {
            runCatching { capture("99_error") }
        }
    }
    private fun click(text: String) {
        rule.waitUntil(60_000) { rule.onAllNodesWithTag("aviso").fetchSemanticsNodes().isEmpty() }
        val target = hasText(text) and hasClickAction()
        if (rule.onAllNodes(target).fetchSemanticsNodes().isEmpty()) {
            rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(target)
        }
        val node = rule.onNode(target)
        runCatching { node.performScrollTo() }
        node.performClick()
    }
    private fun fill(label: String, value: String) {
        val field = rule.onNode(hasText(label) and hasSetTextAction())
        runCatching { field.performScrollTo() }
        field.performTextInput(value)
    }
    private fun waitText(text: String) {
        rule.waitUntil(60_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun tab(text: String) { rule.onNodeWithText(text, useUnmergedTree = false).performClick() }
    private fun capture(name: String) {
        rule.waitForIdle()
        val folder = File(rule.activity.getExternalFilesDir(null), "evidencias").apply { mkdirs() }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun clienteCompletaCompraYCrudDesdePantallas() {
        waitText("Crear una cuenta")
        capture("01_login")
        click("Crear una cuenta")
        fill("Nombre", "Cliente de prueba")
        fill("Correo electrónico", "ui${System.currentTimeMillis()}@prueba.com")
        fill("Contraseña (mínimo 8 caracteres)", "Prueba123")
        fill("Confirmar contraseña", "Prueba123")
        click("Crear mi cuenta")
        waitText("Explorar colección  →")
        capture("02_inicio")
        tab("Catálogo")
        waitText("La colección")
        capture("03_catalogo")
        click("Playera Essential")
        click("M")
        click("Agregar al carrito")
        waitText("Tu carrito")
        click("Editar")
        rule.onNodeWithContentDescription("Aumentar cantidad").performClick()
        click("Guardar")
        waitText("Talla M · 2 unidades")
        capture("04_carrito")
        click("Continuar con mi pedido")
        click("Gestionar direcciones")
        click("Agregar dirección")
        fill("Alias (Casa, Escuela…)", "Escuela")
        fill("Destinatario", "Cliente de prueba")
        fill("Calle, número y colonia", "Calle Ficticia 123")
        fill("Ciudad", "León")
        fill("Estado", "Guanajuato")
        fill("Código postal", "37000")
        click("Guardar")
        waitText("Escuela")
        rule.onNodeWithContentDescription("Volver").performClick()
        waitText("Casi es tuyo")
        click("Escuela")
        click("Realizar pedido")
        click("Confirmar")
        waitText("Mis pedidos")
        capture("05_pedidos")
        click("Ver detalles  →")
        waitText("Tus prendas")
        click("Editar pedido")
        fill("Nota", "Entrega ficticia en recepción")
        click("Guardar")
        waitText("Entrega ficticia en recepción")
        click("Consultar mis envíos")
        waitText("Recibido")
        rule.onAllNodesWithText("Agregar envío").assertCountEquals(0)
        capture("06_envios_cliente")
        rule.onNodeWithContentDescription("Volver").performClick()
        waitText("Tus prendas")
        click("Eliminar")
        rule.onAllNodesWithText("Eliminar").onLast().performClick()
        waitText("Tu primer look te espera")
        tab("Cuenta")
        click("Mis direcciones")
        waitText("Editar")
        click("Editar")
        rule.onNodeWithText("Alias (Casa, Escuela…)").performTextReplacement("Casa")
        click("Guardar")
        waitText("Casa")
        click("Eliminar")
        rule.onAllNodesWithText("Eliminar").onLast().performClick()
        waitText("Aún no tienes direcciones")
        rule.onNodeWithContentDescription("Volver").performClick()
        waitText("Mi perfil")
        click("Mi perfil")
        waitText("Guardar perfil")
        rule.onNodeWithText("Nombre").performTextReplacement("Cliente actualizado")
        click("Guardar perfil")
        waitText("Cliente actualizado")
        click("Mi perfil")
        waitText("Guardar perfil")
        click("Eliminar mi cuenta")
        fill("Contraseña actual", "Prueba123")
        click("Eliminar cuenta")
        waitText("Hola de nuevo")
    }
}
