package io.supabase.compose.auth

import io.supabase.auth.Auth
import io.supabase.auth.auth
import io.supabase.auth.minimalConfig
import io.supabase.auth.user.UserSession
import io.supabase.testing.createMockedSupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class ComposeAuthTest {

    @Test
    fun testFailingSignOutHandlerKeepsListening() = runTest {
        val signOuts = Channel<Unit>(Channel.UNLIMITED)
        val client = createMockedSupabaseClient(
            configuration = {
                install(Auth) {
                    minimalConfig()
                }
                install(ComposeAuth) {
                    googleNativeLogin(
                        serverClientId = "client-id",
                        handleSignOut = {
                            signOuts.send(Unit)
                            error("clearCredentialStateAsync no provider dependencies found")
                        }
                    )
                }
            }
        )
        repeat(2) {
            client.auth.importSession(UserSession("access-token", "refresh-token", expiresIn = 3600, tokenType = "bearer"))
            // give the listener time to see the new session before signing out again
            withContext(Dispatchers.Default) { delay(200.milliseconds) }
            client.auth.signOut()
            withContext(Dispatchers.Default) {
                withTimeout(5.seconds) { signOuts.receive() }
            }
        }
    }

}
