// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.network

import java.io.IOException

/**
 * @brief An HTTP call reached the server but did not succeed.
 * @param statusCode The HTTP status code.
 * @param serverMessage The `error` field of the response body, when the server sent one.
 */
class ApiException(val statusCode: Int, val serverMessage: String?) : IOException("HTTP $statusCode" + (serverMessage?.let { ": $it" } ?: ""))
{
    val isUnauthorized: Boolean
        get() = statusCode == 401
}
