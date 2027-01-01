package com.hk.autostartapps

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object UpdateChecker {
    private const val TAG = "UpdateChecker"
    private const val VERSION_JSON_URL = "https://raw.githubusercontent.com/hoangkienpr/HK-Auto-Start-Apps-release/main/version.json"
    private val executor = Executors.newSingleThreadExecutor()

    fun checkForUpdate(context: Context, showNoUpdateToast: Boolean = false) {
        executor.execute {
            try {
                val url = URL(VERSION_JSON_URL)
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    val json = JSONObject(response.toString())
                    val remoteVersionCode = json.optInt("versionCode", 1)
                    val remoteVersionName = json.optString("versionName", "1.0.0")
                    val apkUrl = json.optString("apkUrl", "")
                    val releaseNotes = json.optString("releaseNotes", "Cập nhật phiên bản mới.")

                    val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                    val currentVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        pInfo.longVersionCode.toInt()
                    } else {
                        @Suppress("DEPRECATION")
                        pInfo.versionCode
                    }

                    Log.d(TAG, "Current versionCode: $currentVersionCode, Remote versionCode: $remoteVersionCode")

                    if (remoteVersionCode > currentVersionCode && apkUrl.isNotEmpty()) {
                        Handler(Looper.getMainLooper()).post {
                            showUpdateDialog(context, remoteVersionName, releaseNotes, apkUrl)
                        }
                    } else if (showNoUpdateToast) {
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(context, "Ứng dụng đã là phiên bản mới nhất!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to check for updates", e)
            }
        }
    }

    private fun showUpdateDialog(context: Context, versionName: String, notes: String, apkUrl: String) {
        try {
            AlertDialog.Builder(context)
                .setTitle("Cập nhật phiên bản mới ($versionName)")
                .setMessage("Có phiên bản mới!\n\nNội dung:\n$notes\n\nBạn có muốn tải xuống và cài đặt ngay trong app không?")
                .setPositiveButton("Tải và cài đặt") { _, _ ->
                    downloadAndInstallApk(context, apkUrl)
                }
                .setNegativeButton("Để sau", null)
                .show()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show update dialog", e)
        }
    }

    private fun downloadAndInstallApk(context: Context, apkUrl: String) {
        val toast = Toast.makeText(context, "Đang tải xuống bản cập nhật...", Toast.LENGTH_LONG)
        toast.show()

        executor.execute {
            try {
                val url = URL(apkUrl)
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val apkFile = File(context.cacheDir, "update.apk")
                    if (apkFile.exists()) apkFile.delete()

                    val inputStream = conn.inputStream
                    val outputStream = FileOutputStream(apkFile)
                    val buffer = ByteArray(4096)
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                    }
                    outputStream.close()
                    inputStream.close()

                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context, "Tải xuống thành công! Đang mở trình cài đặt...", Toast.LENGTH_SHORT).show()
                        installApk(context, apkFile)
                    }
                } else {
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context, "Tải xuống thất bại (HTTP ${conn.responseCode})", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to download APK", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "Lỗi tải xuống: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun installApk(context: Context, apkFile: File) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                val apkUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
                } else {
                    Uri.fromFile(apkFile)
                }
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to install APK", e)
            Toast.makeText(context, "Không thể mở trình cài đặt: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
