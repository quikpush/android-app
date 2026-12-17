// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.quikpush.android.R
import com.quikpush.android.data.Message

/**
 * @brief Share, copy and open-link helpers used by the screens.
 */
object Share
{
    fun share(context: Context, text: String)
    {
        val send: Intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, context.getString(R.string.action_share)))
    }

    fun shareMessages(context: Context, messages: List<Message>)
    {
        share(context, messages.joinToString("\n\n---\n\n") { it.toShareText() })
    }

    fun copy(context: Context, text: String)
    {
        val clipboard: ClipboardManager = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
        // Android 13 and later show their own confirmation.
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU)
        {
            Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }

    fun openUrl(context: Context, url: String)
    {
        try
        {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        catch (exception: ActivityNotFoundException)
        {
            Toast.makeText(context, R.string.error_no_browser, Toast.LENGTH_SHORT).show()
        }
    }
}
