package com.example.caprichoapp.feature.auth

import com.example.caprichoapp.domain.auth.RecoveryLink
import com.example.caprichoapp.domain.validation.EmailError
import com.example.caprichoapp.domain.validation.PasswordError
import com.example.caprichoapp.testutil.FakeAuthRepository
import com.example.caprichoapp.testutil.FakeProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PasswordRecoveryTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    // --- Pedir el correo (pantalla Ingresar) ---

    @Test
    fun `olvide mi contrasena arranca con el correo escrito y manda el link`() = runTest {
        val auth = FakeAuthRepository()
        val vm = AccountViewModel(auth, FakeProfileRepository())
        vm.onModeChange(AccountMode.SIGN_IN)
        vm.onEmailChange("  Lucia@Mail.com ")

        vm.onForgotPassword()
        assertEquals("  Lucia@Mail.com ", vm.uiState.value.forgot?.email)
        vm.onForgotSubmit()

        assertEquals(listOf("lucia@mail.com"), auth.resetEmails)
        assertNull(vm.uiState.value.forgot)
        assertTrue(vm.uiState.value.infoMessage.orEmpty().contains("lucia@mail.com"))
    }

    @Test
    fun `sin un correo valido no se manda nada`() = runTest {
        val auth = FakeAuthRepository()
        val vm = AccountViewModel(auth, FakeProfileRepository())
        vm.onForgotPassword()
        vm.onForgotEmailChange("lucia")
        vm.onForgotSubmit()

        assertTrue(auth.resetEmails.isEmpty())
        assertEquals(EmailError.INVALID, vm.uiState.value.forgot?.emailError)
    }

    @Test
    fun `si se pidieron muchos correos seguidos se avisa y el dialogo sigue abierto`() = runTest {
        val auth = FakeAuthRepository().apply { recoveryFailWith = RuntimeException("email rate limit exceeded") }
        val vm = AccountViewModel(auth, FakeProfileRepository())
        vm.onForgotPassword()
        vm.onForgotEmailChange("lucia@mail.com")
        vm.onForgotSubmit()

        val form = assertNotNull(vm.uiState.value.forgot)
        assertTrue(form.error.orEmpty().contains("muchos intentos"))
    }

    // --- Abrir el link y elegir la nueva ---

    @Test
    fun `el link abre la sesion y la contrasena nueva se guarda`() = runTest {
        val auth = FakeAuthRepository()
        val vm = PasswordRecoveryViewModel(auth)
        val link = RecoveryLink.Tokens("access_token=a&refresh_token=b")

        vm.open(link)
        assertEquals(listOf<RecoveryLink>(link), auth.openedLinks)
        assertEquals(RecoveryStep.NEW_PASSWORD, vm.uiState.value.step)

        vm.onPasswordChange("nueva123", "nueva123")
        vm.onSave()
        assertEquals(listOf("nueva123"), auth.newPasswords)
        assertEquals(RecoveryStep.DONE, vm.uiState.value.step)
    }

    @Test
    fun `contrasena corta o que no coincide no se guarda`() = runTest {
        val auth = FakeAuthRepository()
        val vm = PasswordRecoveryViewModel(auth)
        vm.open(RecoveryLink.Code("c"))

        vm.onPasswordChange("abc", "abc")
        vm.onSave()
        assertEquals(PasswordError.TOO_SHORT, vm.uiState.value.passwordError)

        vm.onPasswordChange("nueva123", "nueva124")
        vm.onSave()
        assertTrue(vm.uiState.value.passwordsDiffer)
        assertTrue(auth.newPasswords.isEmpty())
    }

    @Test
    fun `un link vencido no abre nada y explica como pedir otro`() = runTest {
        val auth = FakeAuthRepository()
        val vm = PasswordRecoveryViewModel(auth)
        vm.open(RecoveryLink.Failed(expired = true))

        assertTrue(auth.openedLinks.isEmpty())
        assertEquals(RecoveryStep.FAILED, vm.uiState.value.step)
        assertTrue(vm.uiState.value.error.orEmpty().contains("venció"))
    }

    @Test
    fun `si la sesion del link no abre se avisa`() = runTest {
        val auth = FakeAuthRepository().apply { recoveryFailWith = RuntimeException("invalid flow state") }
        val vm = PasswordRecoveryViewModel(auth)
        vm.open(RecoveryLink.Code("c"))

        assertEquals(RecoveryStep.FAILED, vm.uiState.value.step)
    }

    @Test
    fun `la misma contrasena de antes se rechaza con un mensaje claro`() = runTest {
        val auth = FakeAuthRepository()
        val vm = PasswordRecoveryViewModel(auth)
        vm.open(RecoveryLink.Code("c"))
        auth.recoveryFailWith = RuntimeException("New password should be different from the old password.")

        vm.onPasswordChange("vieja123", "vieja123")
        vm.onSave()
        assertEquals(RecoveryStep.NEW_PASSWORD, vm.uiState.value.step)
        assertTrue(vm.uiState.value.error.orEmpty().contains("distinta"))
    }
}
