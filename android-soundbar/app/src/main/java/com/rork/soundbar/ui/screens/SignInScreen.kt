package com.rork.soundbar.ui.screens

import com.rork.soundbar.ui.components.sheen
import com.rork.soundbar.ui.components.FitText
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.soundbar.data.AuthState
import com.rork.soundbar.data.LegalLinks
import com.rork.soundbar.ui.theme.LocalConcept

/**
 * The door, opened from the menu's invitation. The guest signs in or creates
 * an account with email + password so the house keeps their shelf, recipes,
 * and notes waiting; but they are free to browse, mix, and pour without ever
 * knocking.
 */
@Composable
fun SignInScreen(
    state: AuthState,
    onEmailSubmit: (isSignUp: Boolean, email: String, password: String) -> Unit,
    onForgotPassword: (String) -> Unit = {},
    onNewPassword: (String) -> Unit = {},
    onLeaveReset: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onContinueAsGuest: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    val inProgress = state as? AuthState.InProgress
    val failure = state as? AuthState.Failed
    val pending = state as? AuthState.EmailConfirmationPending
    val resetSent = state as? AuthState.PasswordResetEmailSent
    val recovery = state as? AuthState.PasswordRecovery

    Box(modifier = modifier.fillMaxSize()) {
        BarGlow()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    TextButton(onClick = onBack) {
                        Text(text = "Back", fontSize = 14.sp)
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                // The way out, always in reach: browsing needs no account.
                if (recovery == null && onContinueAsGuest != null) {
                    IconButton(onClick = onContinueAsGuest) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = concept.continueAsGuestLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1.1f))
            Text(
                text = "Soundbar",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = concept.authHeadline,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = concept.authBody,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            if (state is AuthState.EmailConfirmed) {
                // The link came home: the address checks out, only the sign-in remains.
                Text(
                    text = concept.emailConfirmedBanner,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }
            failure?.let {
                Text(
                    text = it.message,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }
            if (recovery != null) {
                // The reset link came home: a new password finishes the visit.
                NewPasswordPanel(
                    error = recovery.error,
                    isSaving = recovery.isSaving,
                    onSave = onNewPassword,
                    onCancel = onLeaveReset
                )
            } else if (pending != null) {
                // The inbox holds the last step: the door gives way to the wait.
                ConfirmationPanel(email = pending.email)
            } else if (resetSent != null) {
                ResetSentPanel(email = resetSent.email, onBack = onLeaveReset)
            } else {
                EmailDoor(
                    isLoading = inProgress != null && inProgress.provider == null,
                    enabled = inProgress == null,
                    onEmailSubmit = onEmailSubmit,
                    onForgotPassword = onForgotPassword,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            // The clear exit for guests — the whole house is open without an
            // account; signing in only keeps the shelf safe in the cloud.
            if (recovery == null && onContinueAsGuest != null) {
                Surface(
                    onClick = onContinueAsGuest,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                        .height(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = concept.continueAsGuestLabel,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            LegalLinksFootnote()
            Spacer(modifier = Modifier.weight(1.4f))
        }
    }
}

/** The paperwork at the foot of the door: the privacy promise and the rules. */
@Composable
private fun LegalLinksFootnote() {
    val concept = LocalConcept.current
    val context = LocalContext.current
    Row(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        TextButton(onClick = { openInBrowser(context, LegalLinks.PRIVACY_URL) }) {
            Text(
                text = concept.privacyPolicyLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        Text(
            text = "·",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 20.dp)
        )
        TextButton(onClick = { openInBrowser(context, LegalLinks.TERMS_URL) }) {
            Text(
                text = concept.termsLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }
}

/** Opens a web address in whatever browser the reader has. */
private fun openInBrowser(context: android.content.Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

/** The eye at the end of a password field: shows the typed password plain, then hides it again. */
@Composable
private fun PasswordVisibilityIcon(shown: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val concept = LocalConcept.current
    IconButton(onClick = onToggle, enabled = enabled) {
        Icon(
            imageVector = if (shown) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
            contentDescription = if (shown) concept.hidePasswordLabel else concept.showPasswordLabel,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * The email door: address and password fields with a sign in / create account
 * toggle underneath the social doors.
 */
@Composable
private fun EmailDoor(
    isLoading: Boolean,
    enabled: Boolean,
    onEmailSubmit: (isSignUp: Boolean, email: String, password: String) -> Unit,
    onForgotPassword: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordShown by rememberSaveable { mutableStateOf(false) }
    var signUpMode by rememberSaveable { mutableStateOf(false) }
    var showEmailHint by rememberSaveable { mutableStateOf(false) }
    val canSubmit = enabled && email.contains('@') && password.length >= 6

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = email,
            onValueChange = { value -> email = value.trim(); showEmailHint = false },
            label = { Text(text = concept.authEmailLabel) },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { value -> password = value },
            label = { Text(text = concept.authPasswordLabel) },
            singleLine = true,
            enabled = enabled,
            visualTransformation = if (passwordShown) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (passwordShown) KeyboardType.Text else KeyboardType.Password
            ),
            trailingIcon = {
                PasswordVisibilityIcon(passwordShown, enabled) { passwordShown = !passwordShown }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
        )
        // The quiet way back in — only on the sign-in side of the toggle,
        // where a forgotten password actually locks anyone out.
        if (!signUpMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        if (email.contains('@')) onForgotPassword(email) else showEmailHint = true
                    },
                    enabled = enabled
                ) {
                    Text(text = concept.forgotPasswordLabel, fontSize = 12.sp)
                }
            }
            if (showEmailHint) {
                Text(
                    text = concept.resetEmailFirstHint,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                )
            }
        }
        Surface(
            onClick = { onEmailSubmit(signUpMode, email, password) },
            enabled = canSubmit,
            shadowElevation = if (canSubmit) 4.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .height(52.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Row(
                modifier = Modifier.sheen().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                FitText(
                    text = if (signUpMode) concept.authSignUpButton else concept.authSignInButton,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        TextButton(
            onClick = { signUpMode = !signUpMode },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            Text(
                text = if (signUpMode) concept.authToggleSignInLabel else concept.authToggleSignUpLabel,
                fontSize = 13.sp
            )
        }
    }
}

/** The wait for the confirmation link: what was sent, and where to look. */
@Composable
private fun ConfirmationPanel(
    email: String,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Outlined.MarkEmailRead,
                    contentDescription = concept.emailPendingTitle,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(
            text = concept.emailPendingTitle,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 14.dp)
        )
        Text(
            text = concept.emailPendingBody(email),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = concept.emailPendingHint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

/** The reset email is on its way: where it went, and the way back to the door. */
@Composable
private fun ResetSentPanel(email: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val concept = LocalConcept.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Outlined.MarkEmailRead,
                    contentDescription = concept.resetSentTitle,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(
            text = concept.resetSentTitle,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 14.dp)
        )
        Text(
            text = concept.resetSentBody(email),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = concept.resetSentHint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp)
        )
        TextButton(onClick = onBack, modifier = Modifier.padding(top = 6.dp)) {
            Text(text = concept.backToSignInLabel, fontSize = 13.sp)
        }
    }
}

/**
 * The reset link came home holding a session: choose the new key, and the
 * saved password signs the reader straight in. Leaving spends the session.
 */
@Composable
private fun NewPasswordPanel(
    error: String?,
    isSaving: Boolean,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    var newPassword by rememberSaveable { mutableStateOf("") }
    var newPasswordShown by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf("") }
    var confirmShown by rememberSaveable { mutableStateOf(false) }
    var mismatch by rememberSaveable { mutableStateOf(false) }
    val canSave = !isSaving && newPassword.length >= 6 && confirm.isNotEmpty()

    Column(modifier = modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)) {
        Text(
            text = concept.newPasswordTitle,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = concept.newPasswordBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        OutlinedTextField(
            value = newPassword,
            onValueChange = { value -> newPassword = value; mismatch = false },
            label = { Text(text = concept.newPasswordLabel) },
            singleLine = true,
            enabled = !isSaving,
            visualTransformation = if (newPasswordShown) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (newPasswordShown) KeyboardType.Text else KeyboardType.Password
            ),
            trailingIcon = {
                PasswordVisibilityIcon(newPasswordShown, !isSaving) { newPasswordShown = !newPasswordShown }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        )
        OutlinedTextField(
            value = confirm,
            onValueChange = { value -> confirm = value; mismatch = false },
            label = { Text(text = concept.confirmPasswordLabel) },
            singleLine = true,
            enabled = !isSaving,
            visualTransformation = if (confirmShown) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (confirmShown) KeyboardType.Text else KeyboardType.Password
            ),
            trailingIcon = {
                PasswordVisibilityIcon(confirmShown, !isSaving) { confirmShown = !confirmShown }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
        val shownError = error ?: if (mismatch) concept.resetPasswordsMismatch else null
        if (shownError != null) {
            Text(
                text = shownError,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
        Surface(
            onClick = {
                if (newPassword != confirm) mismatch = true else onSave(newPassword)
            },
            enabled = canSave,
            shadowElevation = if (canSave) 4.dp else 0.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(52.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Row(
                modifier = Modifier.sheen().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                FitText(
                    text = concept.saveNewPasswordLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        TextButton(
            onClick = onCancel,
            enabled = !isSaving,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp)
        ) {
            Text(text = concept.backToSignInLabel, fontSize = 13.sp)
        }
    }
}
