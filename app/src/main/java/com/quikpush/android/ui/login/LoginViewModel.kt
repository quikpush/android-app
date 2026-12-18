// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.login

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quikpush.android.R
import com.quikpush.android.network.ApiException
import com.quikpush.android.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

/**
 * @brief Login form state.
 */
data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val isBusy: Boolean = false,
    @StringRes val errorRes: Int? = null,
    val errorDetail: String? = null
)
{
    val canSubmit: Boolean
        get() = !isBusy && username.isNotBlank() && password.isNotEmpty()
}

@HiltViewModel
class LoginViewModel @Inject constructor(private val sessionRepository: SessionRepository) : ViewModel()
{
    private val _state = MutableStateFlow(LoginUiState())

    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onUsernameChange(value: String)
    {
        _state.update { it.copy(username = value, errorRes = null) }
    }

    fun onPasswordChange(value: String)
    {
        _state.update { it.copy(password = value, errorRes = null) }
    }

    fun submit()
    {
        val current: LoginUiState = _state.value
        if (!current.canSubmit)
        {
            return
        }

        _state.update { it.copy(isBusy = true, errorRes = null, errorDetail = null) }
        viewModelScope.launch {
            val password: CharArray = current.password.toCharArray()
            try
            {
                sessionRepository.login(current.username, password)
                // The root switches to the message list when the session appears.
                _state.update { LoginUiState() }
            }
            catch (exception: ApiException)
            {
                val errorRes: Int = if (exception.isUnauthorized) R.string.login_error_credentials else R.string.login_error_server
                _state.update { it.copy(isBusy = false, errorRes = errorRes, errorDetail = exception.serverMessage ?: "HTTP ${exception.statusCode}") }
            }
            catch (exception: IOException)
            {
                _state.update { it.copy(isBusy = false, errorRes = R.string.login_error_network, errorDetail = exception.message) }
            }
            finally
            {
                password.fill('\u0000')
            }
        }
    }
}
