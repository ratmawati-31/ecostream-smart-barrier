package id.polbeng.ecostream.util

import android.content.Context
import android.content.SharedPreferences

class TokenManager(private val prefs: SharedPreferences) {

    companion object {
        const val PREFS_NAME = "ecostream_auth"
        private const val KEY_TOKEN = "access_token"
        private const val KEY_USER = "user_json"

        fun from(context: Context): TokenManager =
            TokenManager(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
    }

    fun save(token: String, userJson: String) {
        prefs.edit().putString(KEY_TOKEN, token).putString(KEY_USER, userJson).apply()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getUserJson(): String? = prefs.getString(KEY_USER, null)

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun isLoggedIn(): Boolean = getToken() != null
}
