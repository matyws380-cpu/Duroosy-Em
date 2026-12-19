package com.example.community

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.ui.theme.RoyalBlue
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

object GoogleAuthHelper {
  private const val TAG = "GoogleAuthHelper"

  fun currentUser(): FirebaseUser? = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()

  fun privacySafeDisplayName(user: FirebaseUser?, fallbackName: String): String {
    val raw = user?.displayName?.trim().orEmpty()
    if (raw.isNotEmpty()) {
      val parts = raw.split("\\s+".toRegex()).filter { it.isNotBlank() }
      return if (parts.size >= 2) "${parts[0]} ${parts[1].first()}." else parts.first()
    }
    val fb = fallbackName.trim()
    return if (fb.isNotEmpty()) fb.take(24) else "طالب دروسي"
  }

  /** Silent auto-sign-in attempt with authorized Google accounts only. */
  suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
    val activity = context.findActivity() ?: return currentUser()
    val existing = currentUser()
    if (existing != null) return existing
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
    if (webClientId.isNullOrBlank()) return null

    return try {
      val credentialManager = CredentialManager.create(activity)
      val option =
        GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(true)
          .setServerClientId(webClientId)
          .setAutoSelectEnabled(true)
          .build()
      val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
      val response = credentialManager.getCredential(activity, request)
      handleCredentialResponse(response.credential)
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      null
    }
  }

  /** Explicit user-initiated Google Sign-In using GetSignInWithGoogleOption. */
  suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
    val activity =
      context.findActivity()
        ?: return Result.failure(IllegalStateException("تعذر فتح نافذة تسجيل الدخول حالياً."))
    val webClientId =
      runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
    if (webClientId.isNullOrBlank()) {
      return Result.failure(IllegalStateException("إعداد Google Sign-In غير مكتمل في المشروع."))
    }

    return try {
      val credentialManager = CredentialManager.create(activity)
      val option = GetSignInWithGoogleOption.Builder(webClientId).build()
      val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
      val response = credentialManager.getCredential(activity, request)
      val user =
        handleCredentialResponse(response.credential)
          ?: return Result.failure(IllegalStateException("تعذر التحقق من حساب Google."))
      Result.success(user)
    } catch (_: GetCredentialCancellationException) {
      Result.failure(IllegalStateException("تم إلغاء تسجيل الدخول."))
    } catch (ce: CancellationException) {
      throw ce
    } catch (ge: GetCredentialException) {
      Log.w(TAG, "CredentialManager sign-in failed", ge)
      Result.failure(IllegalStateException("تعذر إتمام تسجيل الدخول بحساب Google. تأكد من توفر خدمات Google Play."))
    } catch (e: Exception) {
      Log.w(TAG, "Firebase auth sign-in failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "تعذر تسجيل الدخول حالياً."))
    }
  }

  private suspend fun handleCredentialResponse(credential: androidx.credentials.Credential): FirebaseUser? {
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
      val authCredential = GoogleAuthProvider.getCredential(idToken, null)
      val result = FirebaseAuth.getInstance().signInWithCredential(authCredential).await()
      return result.user
    }
    return null
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      runCatching { FirebaseAuth.getInstance().signOut() }
      runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      }
    }
  }
}

@Composable
fun GoogleSignInButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  loading: Boolean = false,
  label: String = "تسجيل الدخول بحساب Google",
) {
  Button(
    onClick = onClick,
    enabled = !loading,
    shape = RoundedCornerShape(16.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = Color.White,
        contentColor = RoyalBlue,
      ),
    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f)),
    modifier = modifier.fillMaxWidth().height(50.dp).testTag("google_signin_button"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (loading) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = RoyalBlue)
      } else {
        Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(22.dp))
      }
      Spacer(Modifier.width(8.dp))
      Text(
        text = if (loading) "جارٍ تسجيل الدخول..." else label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
