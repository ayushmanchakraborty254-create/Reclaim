package app.reclaim.focus.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AuthSession(
    val userId: String,
    val email: String,
    val displayName: String,
    val accessToken: String,
    val avatarUrl: String? = null
)

/**
 * Clean native one-tap Google Sign-In (Android Credential Manager) + Supabase REST sync.
 * Uses ONLY public values (Supabase URL, publishable key, Google Web Client ID).
 * Zero client secret is ever stored in the app or repo.
 */
object SupabaseAuthManager {
    private const val SUPABASE_URL = "https://xfuyndaludomrcgfqhap.supabase.co"
    private const val SUPABASE_KEY = "sb_publishable_Kx-Uk3sUOCLWvA2iPhb4DQ_HDBxQVba"
    private const val GOOGLE_WEB_CLIENT_ID =
        "422303237138-6l426pitp6tbbk94d95gpumr6ptsle3g.apps.googleusercontent.com"

    private const val PREFS = "reclaim_auth_store"

    fun loadSession(context: Context): AuthSession? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val token = p.getString("access_token", null) ?: return null
        val uid = p.getString("user_id", null) ?: return null
        val email = p.getString("email", "") ?: ""
        val name = p.getString("display_name", "Friend") ?: "Friend"
        val avatar = p.getString("avatar_url", null)
        return AuthSession(uid, email, name, token, avatar)
    }

    fun signOut(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<AuthSession> = runCatching {
        val cm = CredentialManager.create(activityContext)
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(GOOGLE_WEB_CLIENT_ID)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        val response = cm.getCredential(activityContext, request)
        val cred = response.credential
        val idToken = if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleIdTokenCredential.createFrom(cred.data).idToken
        } else {
            error("Unexpected Google credential type.")
        }

        val session = exchangeIdTokenWithSupabase(idToken).getOrThrow()
        saveSession(activityContext, session)
        session
    }

    private suspend fun exchangeIdTokenWithSupabase(idToken: String): Result<AuthSession> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$SUPABASE_URL/auth/v1/token?grant_type=id_token")
            val body = JSONObject()
                .put("provider", "google")
                .put("id_token", idToken)
                .toString()

            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("apikey", SUPABASE_KEY)
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(body.toByteArray()) }

            val code = conn.responseCode
            val raw = if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                error("Supabase auth failed ($code): $err")
            }
            conn.disconnect()

            val json = JSONObject(raw)
            val token = json.getString("access_token")
            val user = json.getJSONObject("user")
            val uid = user.getString("id")
            val email = user.optString("email", "")
            val meta = user.optJSONObject("user_metadata")
            val displayName = meta?.optString("full_name")
                ?.ifBlank { meta.optString("name", "") }
                ?.ifBlank { email.substringBefore("@") }
                ?: email.substringBefore("@").ifBlank { "Friend" }
            val avatarUrl = meta?.optString("avatar_url")
                ?.ifBlank { meta.optString("picture", "") }
                ?.ifBlank { null }

            AuthSession(uid, email, displayName, token, avatarUrl)
        }
    }

    suspend fun syncProfileBackup(
        session: AuthSession,
        dailyGoalHours: Int,
        streakDays: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$SUPABASE_URL/rest/v1/user_profiles?on_conflict=auth_user_id")
            val payload = JSONObject()
                .put("auth_user_id", session.userId)
                .put("display_name", session.displayName)
                .put("daily_focus_goal_minutes", dailyGoalHours * 60)
                .put("streak_count", streakDays)
                .put("onboarding_completed", true)
                .toString()

            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("apikey", SUPABASE_KEY)
                setRequestProperty("Authorization", "Bearer ${session.accessToken}")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
            }
            conn.outputStream.use { it.write(payload.toByteArray()) }
            val code = conn.responseCode
            val err = if (code !in 200..299) conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty() else ""
            conn.disconnect()
            if (code !in 200..299) {
                error("Sync failed ($code): $err")
            }
            "Backed up to cloud!"
        }
    }

    suspend fun restoreProfile(session: AuthSession): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$SUPABASE_URL/rest/v1/user_profiles?auth_user_id=eq.${session.userId}&select=daily_focus_goal_minutes,streak_count")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("apikey", SUPABASE_KEY)
                setRequestProperty("Authorization", "Bearer ${session.accessToken}")
            }
            val code = conn.responseCode
            val raw = if (code in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else error("Restore failed ($code)")
            conn.disconnect()

            val arr = org.json.JSONArray(raw)
            if (arr.length() == 0) error("No cloud backup found yet.")
            val row = arr.getJSONObject(0)
            val goalHours = (row.optInt("daily_focus_goal_minutes", 180) / 60).coerceIn(1, 12)
            val streak = row.optInt("streak_count", 1).coerceAtLeast(0)
            goalHours to streak
        }
    }

    suspend fun loadAvatarBitmap(urlString: String?): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
        if (urlString.isNullOrBlank()) return@withContext null
        runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
                instanceFollowRedirects = true
            }
            conn.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    private fun saveSession(context: Context, session: AuthSession) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("user_id", session.userId)
            .putString("email", session.email)
            .putString("display_name", session.displayName)
            .putString("access_token", session.accessToken)
            .putString("avatar_url", session.avatarUrl)
            .apply()
    }
}
