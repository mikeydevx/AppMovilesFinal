package org.utl.cloishop

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.os.LocaleListCompat
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.Locale

class ShopSettingsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun waitText(text: String) {
        Log.i("CloiShopSettingsTest", "Esperando: $text")
        rule.waitUntil(60_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun click(text: String) {
        Log.i("CloiShopSettingsTest", "Pulsando: $text")
        rule.waitUntil(60_000) { rule.onAllNodesWithTag("aviso").fetchSemanticsNodes().isEmpty() }
        val target = hasText(text) and hasClickAction()
        if (rule.onAllNodes(target).fetchSemanticsNodes().isEmpty()) {
            rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(target)
        }
        val node = rule.onNode(target)
        runCatching { node.performScrollTo() }
        node.performClick()
    }
    private fun fill(label: String, text: String) {
        val node = rule.onNode(hasText(label) and hasSetTextAction())
        runCatching { node.performScrollTo() }
        node.performTextInput(text)
    }
    private fun capture(name: String) {
        rule.waitForIdle()
        val folder = File(rule.activity.getExternalFilesDir(null), "evidencias").apply { mkdirs() }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun temaEIdiomaPersistenYConservanCarritoYPedidos() {
        rule.runOnUiThread { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("es")) }
        waitText("Crear una cuenta")
        click("Configuración")
        click("Claro")
        click("Listo")
        click("Crear una cuenta")
        fill("Nombre", "Cliente Bilingüe")
        fill("Correo electrónico", "settings${System.nanoTime()}@prueba.com")
        fill("Contraseña (mínimo 8 caracteres)", "Prueba123")
        fill("Confirmar contraseña", "Prueba123")
        click("Crear mi cuenta")
        waitText("Explorar colección  →")
        click("Catálogo")
        waitText("La colección")
        click("Playera Essential")
        click("M")
        click("Agregar al carrito")
        waitText("Tu carrito")
        click("Cuenta")
        click("Configuración")
        click("Oscuro")
        click("English")
        waitText("Settings")
        click("Done")
        waitText("My account")
        assertEquals("DARK", rule.activity.getSharedPreferences("apariencia", Context.MODE_PRIVATE).getString("tema", null))
        rule.activityRule.scenario.recreate()
        waitText("My account")
        assertEquals("en", rule.activity.resources.configuration.locales[0].language)
        assertEquals(AppTheme.DARK, AppSettings(rule.activity).theme.value)
        click("Catalog")
        if (rule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithContentDescription("Back").performClick()
        }
        // El catálogo conserva el desplazamiento al volver del detalle.
        rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0)
        waitText("The collection")
        rule.onNode(hasSetTextAction()).performTextInput("T-shirt")
        click("Women")
        waitText("2 items")
        capture("10_catalogo_oscuro_ingles")
        click("Essential T-shirt")
        waitText("Select your size")
        rule.onNodeWithText("Relaxed fit, round neckline and a soft finish. An everyday essential.").assertExists()
        capture("11_producto_oscuro_ingles")
        rule.onNodeWithContentDescription("Back").performClick()
        click("Cart")
        waitText("Your cart")
        rule.onNodeWithText("Size M · 1 unit").assertExists()
        rule.onNodeWithText("Essential T-shirt").assertExists()
        click("Continue to checkout")
        click("Manage addresses")
        click("Add address")
        fill("Label (Home, School…)", "Home")
        fill("Recipient", "Cliente Bilingüe")
        fill("Street, number and neighborhood", "Calle Uno 123")
        fill("City", "León")
        fill("State", "Guanajuato")
        fill("Postal code", "37000")
        click("Save")
        waitText("Home")
        rule.onNodeWithContentDescription("Back").performClick()
        click("Home")
        click("Place order")
        click("Confirm")
        waitText("My orders")
        rule.onNodeWithText("Received").assertExists()
        click("My shipments  →")
        waitText("Received")
        rule.onAllNodesWithText("Add shipment").assertCountEquals(0)
        capture("12_envios_oscuro_ingles")
        rule.onNodeWithContentDescription("Back").performClick()
        click("Account")
        click("Settings")
        click("Light")
        click("Español")
        waitText("Configuración")
        click("Listo")
        rule.activityRule.scenario.recreate()
        waitText("Mi cuenta")
        assertEquals(AppTheme.LIGHT, AppSettings(rule.activity).theme.value)
        assertEquals("es", rule.activity.resources.configuration.locales[0].language)
        click("Mis envíos")
        waitText("Recibido")
        rule.onNodeWithText("Cliente Bilingüe", substring = true).assertExists()
        rule.onNodeWithContentDescription("Volver").performClick()
        click("Configuración")
        click("Usar el tema del dispositivo")
        click("Listo")
        assertEquals(AppTheme.SYSTEM, AppSettings(rule.activity).theme.value)
        // Los recursos de validación también responden al idioma elegido.
        val english = rule.activity.createConfigurationContext(Configuration(rule.activity.resources.configuration).apply { setLocale(Locale.ENGLISH) })
        assertEquals("Enter a valid email address.", english.getString(R.string.err_email))
        click("Mi perfil")
        click("Eliminar mi cuenta")
        fill("Contraseña actual", "Prueba123")
        click("Eliminar cuenta")
        waitText("Hola de nuevo")
    }
}
