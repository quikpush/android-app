// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * @brief Small helper around OkHttp for the JSON APIs of the push server and the auth service.
 */
class JsonHttp(private val client: OkHttpClient)
{
    val json: Json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    /**
     * @brief Sends a request and returns the response body.
     * @param method HTTP method.
     * @param url Full URL.
     * @param bearer Bearer token for the Authorization header, or null.
     * @param body JSON body, or null.
     * @return The response body text (may be empty).
     * @throws ApiException When the server answers with a non-2xx status.
     * @throws java.io.IOException When the server cannot be reached.
     */
    suspend fun send(method: String, url: String, bearer: String?, body: String?): String = withContext(Dispatchers.IO) {
        val requestBody: RequestBody? = body?.toRequestBody(JSON_MEDIA_TYPE)
        val builder: Request.Builder = Request.Builder().url(url).method(method, requestBody).header("Accept", "application/json")
        if (bearer != null)
        {
            builder.header("Authorization", "Bearer $bearer")
        }

        client.newCall(builder.build()).execute().use { response ->
            val text: String = response.body.string()
            if (!response.isSuccessful)
            {
                throw ApiException(response.code, parseError(text))
            }

            text
        }
    }

    private fun parseError(text: String): String?
    {
        return try
        {
            json.decodeFromString<ErrorBody>(text).error
        }
        catch (exception: IllegalArgumentException)
        {
            // Not every error comes from our servers (proxies, load balancers); the status code is enough then.
            null
        }
    }

    @Serializable
    private data class ErrorBody(val error: String? = null)

    private companion object
    {
        val JSON_MEDIA_TYPE: MediaType = "application/json; charset=utf-8".toMediaType()
    }
}
