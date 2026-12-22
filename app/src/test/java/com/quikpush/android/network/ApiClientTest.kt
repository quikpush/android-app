// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.network

import android.content.Context
import android.content.ContextWrapper
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import com.quikpush.android.settings.AppSettings
import com.quikpush.android.settings.Urls

class ApiClientTest
{
    private val server = MockWebServer()
    private val context: Context = ContextWrapper(null)
    private lateinit var http: JsonHttp
    private lateinit var baseUrl: String

    private val settings: suspend () -> AppSettings = { AppSettings(urls = Urls(pushServer = baseUrl, authServer = baseUrl)) }

    @Before
    fun setUp()
    {
        server.start()
        http = JsonHttp(OkHttpClient())
        baseUrl = server.url("/").toString().trimEnd('/')
    }

    @After
    fun tearDown()
    {
        server.close()
    }

    @Test
    fun loginPostsCredentialsAndReadsTheSession() = runTest {
        server.enqueue(MockResponse.Builder().code(200).body("""{"session_token":"tok","expires_at":1700000000,"extra":1}""").build())

        val response: AuthApi.LoginResponse = AuthApi(http, settings).login("ann", "secret")

        val request: RecordedRequest = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/auth/login", request.url.encodedPath)
        assertEquals("""{"username":"ann","password":"secret"}""", request.body?.utf8())
        assertEquals("tok", response.sessionToken)
        assertEquals(1_700_000_000L, response.expiresAt)
    }

    @Test
    fun loginFailureCarriesStatusAndServerError() = runTest {
        server.enqueue(MockResponse.Builder().code(401).body("""{"error":"invalid credentials"}""").build())

        try
        {
            AuthApi(http, settings).login("ann", "wrong")
            fail("expected ApiException")
        }
        catch (exception: ApiException)
        {
            assertTrue(exception.isUnauthorized)
            assertEquals("invalid credentials", exception.serverMessage)
        }
    }

    @Test
    fun registerSendsBearerTokenAndDevice() = runTest {
        server.enqueue(MockResponse.Builder().code(204).build())

        DeviceApi(context, http, settings).register("session", "fcm-token")

        val request: RecordedRequest = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/v1/devices", request.url.encodedPath)
        assertEquals("Bearer session", request.headers["Authorization"])
        assertEquals("""{"device_token":"fcm-token","platform":"android"}""", request.body?.utf8())
    }

    @Test
    fun unregisterTreatsNotFoundAsDone() = runTest {
        server.enqueue(MockResponse.Builder().code(404).body("""{"error":"not found"}""").build())

        DeviceApi(context, http, settings).unregister("session", "fcm-token")

        val request: RecordedRequest = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("""{"device_token":"fcm-token"}""", request.body?.utf8())
    }

    @Test
    fun errorBodyThatIsNotJsonStillGivesTheStatus() = runTest {
        server.enqueue(MockResponse.Builder().code(502).body("<html>bad gateway</html>").build())

        try
        {
            DeviceApi(context, http, settings).register("session", "fcm-token")
            fail("expected ApiException")
        }
        catch (exception: ApiException)
        {
            assertEquals(502, exception.statusCode)
            assertNull(exception.serverMessage)
        }
    }
}
