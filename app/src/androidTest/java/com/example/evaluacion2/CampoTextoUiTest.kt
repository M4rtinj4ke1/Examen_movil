
package com.example.evaluacion2.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.evaluacion2.MainActivity
import org.junit.Rule
import org.junit.Test

class CampoTextoUiTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // Esperar a que aparezca la pantalla de inicio de sesión.
    private fun esperarLogin() {
        composeTestRule.waitUntil(timeoutMillis = 15000) {
            composeTestRule
                .onAllNodesWithText("Radar Corporativo")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    // PRUEBA 1: Comprobar que se muestre el nombre de la aplicación.
    @Test
    fun login_muestraNombreAplicacion() {
        esperarLogin()

        composeTestRule
            .onNodeWithText("Radar Corporativo")
            .assertIsDisplayed()
    }

    // PRUEBA 2: Comprobar que se muestre el logo.
    @Test
    fun login_muestraLogo() {
        esperarLogin()

        composeTestRule
            .onNodeWithContentDescription("Logo Radar Corporativo")
            .assertIsDisplayed()
    }

    // PRUEBA 3: Comprobar que se muestre el campo Correo.
    @Test
    fun login_muestraCampoCorreo() {
        esperarLogin()

        composeTestRule
            .onNodeWithText("Correo")
            .assertIsDisplayed()
    }

    // PRUEBA 4: Comprobar que se muestre el campo Contraseña.
    @Test
    fun login_muestraCampoContrasena() {
        esperarLogin()

        composeTestRule
            .onNodeWithText("Contraseña")
            .assertIsDisplayed()
    }

    // PRUEBA 5: Comprobar que se pueda acceder al registro.
    @Test
    fun login_permiteIrARegistro() {
        esperarLogin()

        composeTestRule
            .onNodeWithText("Crear una cuenta")
            .performClick()

        composeTestRule
            .onNodeWithText("Crear cuenta")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Nombre completo")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Registrarme")
            .assertIsDisplayed()
    }
}
