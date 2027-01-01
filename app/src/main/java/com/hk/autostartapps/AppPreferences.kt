package com.hk.autostartapps

import android.content.Context
import android.content.SharedPreferences

object AppPreferences {
    private const val PREF_NAME = "hk_autostart_prefs"
    private const val KEY_BOOT = "key_boot_enabled"
    private const val KEY_SCREEN_ON = "key_screen_on_enabled"
    private const val KEY_USER_PRESENT = "key_user_present_enabled"
    private const val KEY_DELAY = "key_delay_seconds"
    private const val KEY_PACKAGES = "key_selected_packages"
    private const val KEY_APP_DELAYS_PREFIX = "key_app_delay_"
    private const val KEY_APP_INTENT_PREFIX = "key_app_intent_"
    private const val KEY_WAIT_FOR_NETWORK = "key_wait_for_network"
    private const val KEY_AUTO_RETRY = "key_auto_retry"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun isBootEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_BOOT, true)
    fun setBootEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_BOOT, enabled).apply()

    fun isScreenOnEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_SCREEN_ON, false)
    fun setScreenOnEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_SCREEN_ON, enabled).apply()

    fun isUserPresentEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_USER_PRESENT, false)
    fun setUserPresentEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_USER_PRESENT, enabled).apply()

    fun getDelaySeconds(context: Context): Int = getPrefs(context).getInt(KEY_DELAY, 0)
    fun setDelaySeconds(context: Context, delay: Int) = getPrefs(context).edit().putInt(KEY_DELAY, delay).apply()

    fun getSelectedPackages(context: Context): Set<String> = getPrefs(context).getStringSet(KEY_PACKAGES, emptySet()) ?: emptySet()
    fun setSelectedPackages(context: Context, packages: Set<String>) = getPrefs(context).edit().putStringSet(KEY_PACKAGES, packages).apply()

    fun getAppDelay(context: Context, packageName: String): Int = getPrefs(context).getInt("$KEY_APP_DELAYS_PREFIX$packageName", 0)
    fun setAppDelay(context: Context, packageName: String, delay: Int) = getPrefs(context).edit().putInt("$KEY_APP_DELAYS_PREFIX$packageName", delay).apply()

    fun getAppCustomIntent(context: Context, packageName: String): String = getPrefs(context).getString("$KEY_APP_INTENT_PREFIX$packageName", "") ?: ""
    fun setAppCustomIntent(context: Context, packageName: String, intentUri: String) = getPrefs(context).edit().putString("$KEY_APP_INTENT_PREFIX$packageName", intentUri).apply()

    fun isWaitForNetworkEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_WAIT_FOR_NETWORK, true)
    fun setWaitForNetworkEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_WAIT_FOR_NETWORK, enabled).apply()

    fun isAutoRetryEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_AUTO_RETRY, true)
    fun setAutoRetryEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_AUTO_RETRY, enabled).apply()
}
