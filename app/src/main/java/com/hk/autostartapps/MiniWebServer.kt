package com.hk.autostartapps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.Executors

class MiniWebServer(
    private val context: Context,
    private val port: Int = 9898,
    private val onConfigChanged: (() -> Unit)? = null
) {
    private var serverSocket: ServerSocket? = null
    private var isRunning = false
    private val executor = Executors.newCachedThreadPool()

    fun start() {
        if (isRunning) return
        executor.execute {
            try {
                serverSocket = ServerSocket(port)
                isRunning = true
                Log.d("MiniWebServer", "Mini server started on port $port")

                while (isRunning) {
                    val socket = serverSocket?.accept() ?: break
                    executor.execute { handleClient(socket) }
                }
            } catch (e: Exception) {
                Log.e("MiniWebServer", "Server error", e)
            }
        }
    }

    fun stop() {
        isRunning = false
        try {
            serverSocket?.close()
        } catch (_: Exception) {}
    }

    private fun handleClient(socket: Socket) {
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val line = reader.readLine() ?: return
            Log.d("MiniWebServer", "Request line: $line")
            val parts = line.split(" ")
            if (parts.size < 2) {
                socket.close()
                return
            }

            val pathQuery = parts[1]
            val pathParts = pathQuery.split("?")
            val path = pathParts[0]
            val query = if (pathParts.size > 1) pathParts[1] else ""

            if (path == "/save") {
                parseAndSaveQuery(query)
                onConfigChanged?.invoke()
                sendTextResponse(socket, "OK")
                return
            } else if (path == "/open_overlay") {
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Log.e("MiniWebServer", "Failed to open overlay settings", e)
                }
                sendRedirectResponse(socket, "/")
                return
            } else if (path == "/open_accessibility") {
                try {
                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Log.e("MiniWebServer", "Failed to open accessibility settings", e)
                }
                sendRedirectResponse(socket, "/")
                return
            } else if (path == "/open_battery") {
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Log.e("MiniWebServer", "Failed to open battery settings", e)
                }
                sendRedirectResponse(socket, "/")
                return
            } else if (path == "/check_update") {
                try {
                    UpdateChecker.checkForUpdate(context, showNoUpdateToast = true)
                } catch (e: Exception) {
                    Log.e("MiniWebServer", "Failed to check update", e)
                }
                sendRedirectResponse(socket, "/")
                return
            } else if (path == "/favicon.ico") {
                sendTextResponse(socket, "")
                return
            }

            val html = buildHtmlPage()
            val responseBytes = html.toByteArray(Charsets.UTF_8)
            val responseHeader = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/html; charset=UTF-8\r\n" +
                    "Content-Length: ${responseBytes.size}\r\n" +
                    "Connection: close\r\n\r\n"

            val output = socket.getOutputStream()
            output.write(responseHeader.toByteArray(Charsets.UTF_8))
            output.write(responseBytes)
            output.flush()
            socket.close()
        } catch (e: Exception) {
            Log.e("MiniWebServer", "Error handling client", e)
            try {
                socket.close()
            } catch (_: Exception) {}
        }
    }

    private fun sendTextResponse(socket: Socket, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val response = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/plain; charset=UTF-8\r\n" +
                "Content-Length: ${bytes.size}\r\n" +
                "Connection: close\r\n\r\n"
        val output = socket.getOutputStream()
        output.write(response.toByteArray(Charsets.UTF_8))
        output.write(bytes)
        output.flush()
        socket.close()
    }

    private fun sendRedirectResponse(socket: Socket, location: String) {
        val response = "HTTP/1.1 303 See Other\r\n" +
                "Location: $location\r\n" +
                "Connection: close\r\n\r\n"
        val output = socket.getOutputStream()
        output.write(response.toByteArray(Charsets.UTF_8))
        output.flush()
        socket.close()
    }

    private fun parseAndSaveQuery(query: String) {
        val params = query.split("&")
        val selectedPkgs = mutableSetOf<String>()
        var boot = false
        var screenOn = false
        var userPresent = false
        var waitForNetwork = false
        var autoRetry = false
        var delay = 0

        val customIntentsMap = mutableMapOf<String, String>()

        for (param in params) {
            val kv = param.split("=")
            if (kv.size == 2) {
                val key = URLDecoder.decode(kv[0], "UTF-8")
                val value = URLDecoder.decode(kv[1], "UTF-8")
                when {
                    key == "boot" -> boot = value == "true"
                    key == "screenOn" -> screenOn = value == "true"
                    key == "userPresent" -> userPresent = value == "true"
                    key == "waitForNetwork" -> waitForNetwork = value == "true"
                    key == "autoRetry" -> autoRetry = value == "true"
                    key == "delay" -> delay = value.toIntOrNull() ?: 0
                    key == "pkg" -> selectedPkgs.add(value)
                    key.startsWith("intent_") -> {
                        val pkgName = key.substring(7)
                        customIntentsMap[pkgName] = value
                    }
                }
            }
        }

        AppPreferences.setBootEnabled(context, boot)
        AppPreferences.setScreenOnEnabled(context, screenOn)
        AppPreferences.setUserPresentEnabled(context, userPresent)
        AppPreferences.setWaitForNetworkEnabled(context, waitForNetwork)
        AppPreferences.setAutoRetryEnabled(context, autoRetry)
        AppPreferences.setDelaySeconds(context, delay)
        AppPreferences.setSelectedPackages(context, selectedPkgs)

        // Save custom intents for all installed apps
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        for (info in resolveInfos) {
            val pkg = info.activityInfo.packageName
            val customUri = customIntentsMap[pkg] ?: ""
            AppPreferences.setAppCustomIntent(context, pkg, customUri)
        }
    }

    private fun buildHtmlPage(): String {
        val boot = AppPreferences.isBootEnabled(context)
        val screenOn = AppPreferences.isScreenOnEnabled(context)
        val userPresent = AppPreferences.isUserPresentEnabled(context)
        val waitForNetwork = AppPreferences.isWaitForNetworkEnabled(context)
        val autoRetry = AppPreferences.isAutoRetryEnabled(context)
        val delay = AppPreferences.getDelaySeconds(context)
        val selectedPkgs = AppPreferences.getSelectedPackages(context)

        // Permission status check
        val hasOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
        val overlayText = if (hasOverlay) "<span style='color:#03DAC5;'>Đã cấp</span>" else "<span style='color:#CF6679;'>Chưa cấp</span>"

        val enabledServices = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
        val hasAccessibility = enabledServices.contains(context.packageName, ignoreCase = true)
        val accessibilityText = if (hasAccessibility) "<span style='color:#03DAC5;'>Đã bật</span>" else "<span style='color:#CF6679;'>Chưa bật</span>"

        val hasBatteryOpt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(PowerManager::class.java)
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        } else {
            true
        }
        val batteryText = if (hasBatteryOpt) "<span style='color:#03DAC5;'>Đã bỏ qua (OK)</span>" else "<span style='color:#CF6679;'>Đang bật tối ưu</span>"

        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = pm.queryIntentActivities(intent, 0)

        val appsHtml = StringBuilder()
        for (info in resolveInfos) {
            val actInfo = info.activityInfo
            val pkg = actInfo.packageName
            if (pkg == context.packageName) continue
            val name = try { actInfo.loadLabel(pm).toString() } catch (_: Exception) { pkg }
            val checked = if (selectedPkgs.contains(pkg)) "checked" else ""
            val customIntent = AppPreferences.getAppCustomIntent(context, pkg)

            val defaultLaunchIntent = pm.getLaunchIntentForPackage(pkg)
            val defaultIntentUri = defaultLaunchIntent?.toUri(Intent.URI_INTENT_SCHEME) ?: "intent:#Intent;package=$pkg;end"

            appsHtml.append("""
                <div class="app-item" style="flex-direction: column; align-items: stretch; border-bottom: 1px solid #2A2A2A; padding: 10px 0;">
                    <div style="display: flex; align-items: center;">
                        <input type="checkbox" name="pkg" value="$pkg" $checked id="app_$pkg" onchange="autoSave()" style="transform: scale(1.3); margin-right: 12px;">
                        <label for="app_$pkg" style="font-weight: bold; font-size: 15px; cursor: pointer;">$name <span class="pkg-name" style="color: #B0BEC5; font-size: 12px;">($pkg)</span></label>
                    </div>
                    <div style="display: flex; gap: 6px; margin-top: 8px;">
                        <input type="text" name="intent_$pkg" value="$customIntent" placeholder="Custom Intent URI (để trống nếu mở bình thường)..." class="search-box" style="margin-bottom: 0; font-size: 12px; padding: 6px 10px; flex: 1;" id="input_$pkg" onchange="autoSave()">
                        <button type="button" onclick="document.getElementById('input_$pkg').value='$defaultIntentUri'; autoSave();" style="background: #2A2A2A; color: #03DAC5; border: 1px solid #03DAC5; border-radius: 6px; font-size: 11px; padding: 4px 8px; cursor: pointer; white-space: nowrap;">Lấy Intent mẫu</button>
                    </div>
                </div>
            """.trimIndent())
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>HK Tự Động Mở App - Điều Khiển Từ Xa</title>
                <style>
                    body { background: #121212; color: #FFFFFF; font-family: sans-serif; padding: 16px; margin: 0; padding-bottom: 90px; }
                    h1 { color: #BB86FC; text-align: center; font-size: 22px; }
                    .card { background: #1E1E1E; border-radius: 12px; padding: 16px; margin-bottom: 16px; box-shadow: 0 4px 6px rgba(0,0,0,0.3); }
                    h3 { color: #03DAC5; margin-top: 0; font-size: 16px; }
                    label { font-size: 15px; display: inline-block; cursor: pointer; }
                    .perm-row { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; border-bottom: 1px solid #2A2A2A; font-size: 14px; }
                    .perm-btn { background: #03DAC5; color: black; padding: 6px 12px; border-radius: 6px; text-decoration: none; font-weight: bold; font-size: 13px; white-space: nowrap; margin-left: 8px; }
                    .perm-btn:active { background: #018786; }
                    .pkg-name { color: #B0BEC5; font-size: 12px; }
                    .search-box { width: 100%; padding: 10px; background: #2A2A2A; border: 1px solid #444; border-radius: 8px; color: white; font-size: 15px; margin-bottom: 12px; box-sizing: border-box; }
                    .sticky-footer { position: fixed; bottom: 0; left: 0; right: 0; background: #1E1E1E; padding: 12px 16px; box-shadow: 0 -4px 10px rgba(0,0,0,0.5); z-index: 1000; text-align: center; color: #03DAC5; font-weight: bold; font-size: 14px; }
                    .success { background: #03DAC5; color: black; padding: 10px; border-radius: 8px; text-align: center; font-weight: bold; margin-bottom: 16px; }
                </style>
            </head>
            <body>
                <h1>HK Tự Động Mở App</h1>
                <div id="msg" class="success" style="display:none;">Đã tự động cập nhật!</div>
                <form id="configForm">
                    <div class="card">
                        <h3>Trạng Thái Quyền Bắt Buộc</h3>
                        <div class="perm-row">
                            <span>Hiển thị trên ứng dụng khác: $overlayText</span>
                            <a href="/open_overlay" class="perm-btn">Mở trên TV</a>
                        </div>
                        <div class="perm-row">
                            <span>Dịch vụ Trợ năng: $accessibilityText</span>
                            <a href="/open_accessibility" class="perm-btn">Mở trên TV</a>
                        </div>
                        <div class="perm-row">
                            <span>Tối ưu hóa pin: $batteryText</span>
                            <a href="/open_battery" class="perm-btn">Mở trên TV</a>
                        </div>
                    </div>
                    <div class="card">
                        <h3>Cập Nhật Ứng Dụng</h3>
                        <a href="/check_update" class="btn" style="background:#03DAC5; color:black; text-decoration:none; display:block; text-align:center; padding:12px; border-radius:8px; font-weight:bold;">Kiểm tra cập nhật trên TV</a>
                    </div>
                    <div class="card">
                        <h3>Sự Kiện Kích Hoạt</h3>
                        <label><input type="checkbox" name="boot" value="true" ${if (boot) "checked" else ""} onchange="autoSave()"> Tự chạy khi khởi động máy</label><br><br>
                        <label><input type="checkbox" name="screenOn" value="true" ${if (screenOn) "checked" else ""} onchange="autoSave()"> Tự chạy khi bật sáng màn hình</label><br><br>
                        <label><input type="checkbox" name="userPresent" value="true" ${if (userPresent) "checked" else ""} onchange="autoSave()"> Tự chạy khi mở khóa màn hình</label>
                    </div>
                    <div class="card">
                        <h3>Tùy Chọn Nâng Cao</h3>
                        <label><input type="checkbox" name="waitForNetwork" value="true" ${if (waitForNetwork) "checked" else ""} onchange="autoSave()"> Chờ có mạng Internet trước khi mở app</label><br><br>
                        <label><input type="checkbox" name="autoRetry" value="true" ${if (autoRetry) "checked" else ""} onchange="autoSave()"> Tự động thử lại nếu mở app lỗi</label>
                    </div>
                    <div class="card">
                        <h3>Độ Trễ Khởi Chạy</h3>
                        <label><input type="radio" name="delay" value="0" ${if (delay == 0) "checked" else ""} onchange="autoSave()"> 0 Giây</label><br><br>
                        <label><input type="radio" name="delay" value="3" ${if (delay == 3) "checked" else ""} onchange="autoSave()"> 3 Giây</label><br><br>
                        <label><input type="radio" name="delay" value="5" ${if (delay == 5) "checked" else ""} onchange="autoSave()"> 5 Giây</label><br><br>
                        <label><input type="radio" name="delay" value="10" ${if (delay == 10) "checked" else ""} onchange="autoSave()"> 10 Giây</label>
                    </div>
                    <div class="card">
                        <h3>Chọn Ứng Dụng Tự Động &amp; Custom Intent</h3>
                        <input type="text" id="searchBox" class="search-box" placeholder="Tìm kiếm ứng dụng trên web..." onkeyup="filterApps()">
                        <div id="appList">
                            $appsHtml
                        </div>
                    </div>
                    <div class="sticky-footer">
                        ⚡ Trạng thái: <span id="statusText">Đã kết nối &amp; Tự động lưu</span>
                    </div>
                </form>
                <script>
                    function filterApps() {
                        var input = document.getElementById('searchBox');
                        var filter = input.value.toLowerCase();
                        var items = document.getElementsByClassName('app-item');
                        for (var i = 0; i < items.length; i++) {
                            var label = items[i].getElementsByTagName('label')[0];
                            if (label) {
                                var testText = label.textContent || label.innerText;
                                if (testText.toLowerCase().indexOf(filter) > -1) {
                                    items[i].style.display = "";
                                } else {
                                    items[i].style.display = "none";
                                }
                            }
                        }
                    }

                    function autoSave() {
                        var form = document.getElementById('configForm');
                        var formData = new FormData(form);
                        var params = new URLSearchParams(formData).toString();
                        
                        var checkboxes = form.querySelectorAll('input[type="checkbox"]');
                        checkboxes.forEach(function(cb) {
                            if (!cb.checked) {
                                params += '&' + cb.name + '=false';
                            }
                        });

                        fetch('/save?' + params)
                            .then(response => {
                                var msg = document.getElementById('msg');
                                msg.style.display = 'block';
                                setTimeout(() => { msg.style.display = 'none'; }, 1200);
                            })
                            .catch(err => {
                                console.error('Save failed', err);
                            });
                    }
                </script>
            </body>
            </html>
        """.trimIndent()
    }
}
