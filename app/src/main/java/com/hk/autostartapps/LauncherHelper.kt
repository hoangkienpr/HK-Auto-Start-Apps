package com.hk.autostartapps

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.Executors

object LauncherHelper {
    private const val TAG = "LauncherHelper"
    private val executor = Executors.newSingleThreadExecutor()

    fun launchSelectedApps(context: Context) {
        val selectedPackages = AppPreferences.getSelectedPackages(context)
        if (selectedPackages.isEmpty()) {
            Log.d(TAG, "No apps selected for auto start.")
            return
        }

        val waitForNetwork = AppPreferences.isWaitForNetworkEnabled(context)
        val autoRetry = AppPreferences.isAutoRetryEnabled(context)
        val globalDelaySeconds = AppPreferences.getDelaySeconds(context)

        executor.execute {
            if (waitForNetwork) {
                waitForNetworkConnection(context, maxWaitSeconds = 25)
            }

            val handler = Handler(Looper.getMainLooper())
            for (packageName in selectedPackages) {
                val appDelay = AppPreferences.getAppDelay(context, packageName)
                val effectiveDelay = if (appDelay > 0) appDelay else globalDelaySeconds
                val delayMillis = (effectiveDelay * 1000).toLong()

                handler.postDelayed({
                    executeLaunch(context, packageName, autoRetry)
                }, delayMillis)
            }
        }
    }

    private fun waitForNetworkConnection(context: Context, maxWaitSeconds: Int) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        var elapsed = 0
        while (elapsed < maxWaitSeconds) {
            if (isNetworkAvailable(cm)) {
                Log.d(TAG, "Network is available after ${elapsed}s")
                return
            }
            try {
                Thread.sleep(1000)
            } catch (_: InterruptedException) {
                break
            }
            elapsed++
        }
        Log.w(TAG, "Timed out waiting for network connection, proceeding to launch apps anyway.")
    }

    private fun isNetworkAvailable(cm: ConnectivityManager): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val network = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(network) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            } else {
                val activeInfo = cm.activeNetworkInfo
                activeInfo != null && activeInfo.isConnected
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun executeLaunch(context: Context, packageName: String, autoRetry: Boolean, isRetry: Boolean = false) {
        try {
            val customIntentUri = AppPreferences.getAppCustomIntent(context, packageName)
            val intent = if (customIntentUri.isNotEmpty()) {
                try {
                    Intent.parseUri(customIntentUri, Intent.URI_INTENT_SCHEME)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to parse custom intent for $packageName, falling back to default launch intent", e)
                    context.packageManager.getLaunchIntentForPackage(packageName)
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName)
            }

            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                context.startActivity(intent)
                Log.d(TAG, "Successfully launched: $packageName (retry=$isRetry)")
            } else {
                Log.w(TAG, "Launch intent is null for package: $packageName")
                if (autoRetry && !isRetry) {
                    retryLaunch(context, packageName)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch package: $packageName", e)
            if (autoRetry && !isRetry) {
                retryLaunch(context, packageName)
            }
        }
    }

    private fun retryLaunch(context: Context, packageName: String) {
        Log.d(TAG, "Scheduling auto-retry for package: $packageName in 3 seconds")
        Handler(Looper.getMainLooper()).postDelayed({
            executeLaunch(context, packageName, autoRetry = false, isRetry = true)
        }, 3000)
    }
}
