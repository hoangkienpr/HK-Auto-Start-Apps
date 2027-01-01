package com.hk.autostartapps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.text.format.Formatter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : AppCompatActivity() {

    private lateinit var tvOverlayStatus: TextView
    private lateinit var tvAccessibilityStatus: TextView
    private lateinit var tvBatteryStatus: TextView
    private lateinit var tvServerUrl: TextView
    private lateinit var tvSelectedHeader: TextView
    private lateinit var tvAppVersion: TextView

    private lateinit var btnOverlay: Button
    private lateinit var btnAccessibility: Button
    private lateinit var btnBattery: Button

    private lateinit var btnFilterAll: Button
    private lateinit var btnFilterUser: Button
    private lateinit var btnFilterSystem: Button
    private lateinit var btnFilterSelected: Button
    private var currentFilterCategory = "all" // "all", "user", "system", "selected"

    private lateinit var switchBoot: Switch
    private lateinit var switchScreenOn: Switch
    private lateinit var switchUserPresent: Switch
    private lateinit var switchWaitForNetwork: Switch
    private lateinit var switchAutoRetry: Switch

    private lateinit var radioGroupDelay: RadioGroup
    private lateinit var etSearchApp: EditText
    private lateinit var recyclerViewApps: RecyclerView
    private lateinit var recyclerViewSelectedApps: RecyclerView

    private lateinit var appAdapter: AppAdapter
    private lateinit var selectedAppAdapter: SelectedAppAdapter
    private val appList = mutableListOf<AppModel>()
    private val filteredAppList = mutableListOf<AppModel>()
    private val selectedAppList = mutableListOf<AppModel>()

    private var miniWebServer: MiniWebServer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupListeners()
        loadInstalledApps()

        // Start MonitorService
        val serviceIntent = Intent(this, MonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        // Start Embedded Mini Web Server on port 9898 with live UI sync callback
        miniWebServer = MiniWebServer(this, 9898) {
            runOnUiThread {
                reloadPreferencesToUi()
                updatePermissionsStatus()
            }
        }
        miniWebServer?.start()

        val ip = getLocalIpAddress()
        tvServerUrl.text = "Điều khiển qua Web: http://$ip:9898"

        // Check for updates automatically on startup
        UpdateChecker.checkForUpdate(this)
    }

    override fun onResume() {
        super.onResume()
        updatePermissionsStatus()
        reloadPreferencesToUi()
    }

    override fun onDestroy() {
        super.onDestroy()
        miniWebServer?.stop()
    }

    private fun reloadPreferencesToUi() {
        switchBoot.isChecked = AppPreferences.isBootEnabled(this)
        switchScreenOn.isChecked = AppPreferences.isScreenOnEnabled(this)
        switchUserPresent.isChecked = AppPreferences.isUserPresentEnabled(this)
        switchWaitForNetwork.isChecked = AppPreferences.isWaitForNetworkEnabled(this)
        switchAutoRetry.isChecked = AppPreferences.isAutoRetryEnabled(this)

        when (AppPreferences.getDelaySeconds(this)) {
            3 -> findViewById<RadioButton>(R.id.radio3s)?.isChecked = true
            5 -> findViewById<RadioButton>(R.id.radio5s)?.isChecked = true
            10 -> findViewById<RadioButton>(R.id.radio10s)?.isChecked = true
            else -> findViewById<RadioButton>(R.id.radio0s)?.isChecked = true
        }
        loadInstalledApps()
    }

    private fun getLocalIpAddress(): String {
        try {
            val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val wifiInfo = wifiManager?.connectionInfo
            val ipInt = wifiInfo?.ipAddress ?: 0
            if (ipInt != 0) {
                val ipStr = Formatter.formatIpAddress(ipInt)
                if (ipStr.isNotEmpty() && ipStr != "0.0.0.0") {
                    return ipStr
                }
            }
        } catch (_: Exception) {}

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val name = intf.name.lowercase()
                if (name.contains("rmnet") || name.contains("p2p") || name.contains("dummy") || name.contains("tun")) {
                    continue
                }
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val hostAddress = addr.hostAddress ?: continue
                        if (hostAddress.startsWith("192.168.") || hostAddress.startsWith("10.") || hostAddress.startsWith("172.")) {
                            return hostAddress
                        }
                    }
                }
            }
            val interfaces2 = NetworkInterface.getNetworkInterfaces()
            while (interfaces2.hasMoreElements()) {
                val intf = interfaces2.nextElement()
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val hostAddress = addr.hostAddress ?: continue
                        if (!hostAddress.startsWith("127.")) {
                            return hostAddress
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        return "127.0.0.1"
    }

    private fun initViews() {
        tvOverlayStatus = findViewById(R.id.tvOverlayStatus)
        tvAccessibilityStatus = findViewById(R.id.tvAccessibilityStatus)
        tvBatteryStatus = findViewById(R.id.tvBatteryStatus)
        tvServerUrl = findViewById(R.id.tvServerUrl)
        tvSelectedHeader = findViewById(R.id.tvSelectedHeader)
        tvAppVersion = findViewById(R.id.tvAppVersion)

        btnOverlay = findViewById(R.id.btnOverlay)
        btnAccessibility = findViewById(R.id.btnAccessibility)
        btnBattery = findViewById(R.id.btnBattery)

        btnFilterAll = findViewById(R.id.btnFilterAll)
        btnFilterUser = findViewById(R.id.btnFilterUser)
        btnFilterSystem = findViewById(R.id.btnFilterSystem)
        btnFilterSelected = findViewById(R.id.btnFilterSelected)

        switchBoot = findViewById(R.id.switchBoot)
        switchScreenOn = findViewById(R.id.switchScreenOn)
        switchUserPresent = findViewById(R.id.switchUserPresent)
        switchWaitForNetwork = findViewById(R.id.switchWaitForNetwork)
        switchAutoRetry = findViewById(R.id.switchAutoRetry)

        radioGroupDelay = findViewById(R.id.radioGroupDelay)
        etSearchApp = findViewById(R.id.etSearchApp)
        recyclerViewApps = findViewById(R.id.recyclerViewApps)
        recyclerViewApps.layoutManager = LinearLayoutManager(this)

        recyclerViewSelectedApps = findViewById(R.id.recyclerViewSelectedApps)
        recyclerViewSelectedApps.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        // Set App Version text
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            val vName = pInfo.versionName
            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
            tvAppVersion.text = "Phiên bản: v$vName ($vCode)"
        } catch (_: Exception) {
            tvAppVersion.text = "Phiên bản: v1.0"
        }

        // Load saved preferences into UI
        switchBoot.isChecked = AppPreferences.isBootEnabled(this)
        switchScreenOn.isChecked = AppPreferences.isScreenOnEnabled(this)
        switchUserPresent.isChecked = AppPreferences.isUserPresentEnabled(this)
        switchWaitForNetwork.isChecked = AppPreferences.isWaitForNetworkEnabled(this)
        switchAutoRetry.isChecked = AppPreferences.isAutoRetryEnabled(this)

        when (AppPreferences.getDelaySeconds(this)) {
            3 -> findViewById<RadioButton>(R.id.radio3s).isChecked = true
            5 -> findViewById<RadioButton>(R.id.radio5s).isChecked = true
            10 -> findViewById<RadioButton>(R.id.radio10s).isChecked = true
            else -> findViewById<RadioButton>(R.id.radio0s).isChecked = true
        }

        appAdapter = AppAdapter(filteredAppList) { app, isSelected ->
            val currentSelected = AppPreferences.getSelectedPackages(this).toMutableSet()
            if (isSelected) {
                currentSelected.add(app.packageName)
            } else {
                currentSelected.remove(app.packageName)
            }
            AppPreferences.setSelectedPackages(this, currentSelected)
            app.isSelected = isSelected
            updateSelectedAppsView()
            filterApps(etSearchApp.text.toString())
        }
        recyclerViewApps.adapter = appAdapter

        selectedAppAdapter = SelectedAppAdapter(selectedAppList) { app ->
            app.isSelected = false
            val currentSelected = AppPreferences.getSelectedPackages(this).toMutableSet()
            currentSelected.remove(app.packageName)
            AppPreferences.setSelectedPackages(this, currentSelected)
            updateSelectedAppsView()
            filterApps(etSearchApp.text.toString())
        }
        recyclerViewSelectedApps.adapter = selectedAppAdapter
    }

    private fun setupListeners() {
        btnOverlay.setOnClickListener {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
        }

        btnAccessibility.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }

        btnBattery.setOnClickListener {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
            startActivity(intent)
        }

        btnFilterAll.setOnClickListener {
            currentFilterCategory = "all"
            highlightActiveFilterButton()
            filterApps(etSearchApp.text.toString())
        }
        btnFilterUser.setOnClickListener {
            currentFilterCategory = "user"
            highlightActiveFilterButton()
            filterApps(etSearchApp.text.toString())
        }
        btnFilterSystem.setOnClickListener {
            currentFilterCategory = "system"
            highlightActiveFilterButton()
            filterApps(etSearchApp.text.toString())
        }
        btnFilterSelected.setOnClickListener {
            currentFilterCategory = "selected"
            highlightActiveFilterButton()
            filterApps(etSearchApp.text.toString())
        }

        switchBoot.setOnCheckedChangeListener { _, isChecked ->
            AppPreferences.setBootEnabled(this, isChecked)
        }

        switchScreenOn.setOnCheckedChangeListener { _, isChecked ->
            AppPreferences.setScreenOnEnabled(this, isChecked)
        }

        switchUserPresent.setOnCheckedChangeListener { _, isChecked ->
            AppPreferences.setUserPresentEnabled(this, isChecked)
        }

        switchWaitForNetwork.setOnCheckedChangeListener { _, isChecked ->
            AppPreferences.setWaitForNetworkEnabled(this, isChecked)
        }

        switchAutoRetry.setOnCheckedChangeListener { _, isChecked ->
            AppPreferences.setAutoRetryEnabled(this, isChecked)
        }

        radioGroupDelay.setOnCheckedChangeListener { _, checkedId ->
            val delay = when (checkedId) {
                R.id.radio3s -> 3
                R.id.radio5s -> 5
                R.id.radio10s -> 10
                else -> 0
            }
            AppPreferences.setDelaySeconds(this, delay)
        }

        etSearchApp.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterApps(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun highlightActiveFilterButton() {
        val activeColor = 0xFF03DAC5.toInt()
        val defaultColor = 0xFF6200EE.toInt()

        btnFilterAll.setBackgroundColor(if (currentFilterCategory == "all") activeColor else defaultColor)
        btnFilterUser.setBackgroundColor(if (currentFilterCategory == "user") activeColor else defaultColor)
        btnFilterSystem.setBackgroundColor(if (currentFilterCategory == "system") activeColor else defaultColor)
        btnFilterSelected.setBackgroundColor(if (currentFilterCategory == "selected") activeColor else defaultColor)
    }

    private fun updateSelectedAppsView() {
        selectedAppList.clear()
        for (app in appList) {
            if (app.isSelected) {
                selectedAppList.add(app)
            }
        }
        tvSelectedHeader.text = "Ứng dụng đang chọn (${selectedAppList.size}):"
        selectedAppAdapter.notifyDataSetChanged()
    }

    private fun filterApps(query: String) {
        filteredAppList.clear()
        val q = query.lowercase()

        val matchingApps = appList.filter { app ->
            val matchesQuery = q.isEmpty() || app.appName.lowercase().contains(q) || app.packageName.lowercase().contains(q)
            val matchesCategory = when (currentFilterCategory) {
                "user" -> !app.isSystemApp
                "system" -> app.isSystemApp
                "selected" -> app.isSelected
                else -> true
            }
            matchesQuery && matchesCategory
        }

        val sorted = matchingApps.sortedWith(compareByDescending<AppModel> { it.isSelected }.thenBy { it.appName.lowercase() })
        filteredAppList.addAll(sorted)
        appAdapter.notifyDataSetChanged()
    }

    private fun updatePermissionsStatus() {
        val hasOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
        tvOverlayStatus.text = if (hasOverlay) "Hiển thị trên ứng dụng khác: Đã cấp" else "Hiển thị trên ứng dụng khác: Chưa cấp"
        btnOverlay.isEnabled = !hasOverlay

        val hasAccessibility = isAccessibilityServiceEnabled()
        tvAccessibilityStatus.text = if (hasAccessibility) "Dịch vụ Trợ năng: Đã bật" else "Dịch vụ Trợ năng: Chưa bật"
        btnAccessibility.isEnabled = !hasAccessibility

        val hasBatteryOpt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = getSystemService(PowerManager::class.java)
            pm?.isIgnoringBatteryOptimizations(packageName) ?: true
        } else {
            true
        }
        tvBatteryStatus.text = if (hasBatteryOpt) "Tối ưu hóa pin: Đã bỏ qua (OK)" else "Tối ưu hóa pin: Đang bật tối ưu (Cần tắt)"
        btnBattery.isEnabled = !hasBatteryOpt
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedServiceName = "${packageName}/${AutoStartAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val splitter = android.text.TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentName = splitter.next()
            if (componentName.equals(expectedServiceName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun loadInstalledApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        val selectedPackages = AppPreferences.getSelectedPackages(this)

        appList.clear()
        for (resolveInfo in resolveInfos) {
            val activityInfo = resolveInfo.activityInfo
            val pkgName = activityInfo.packageName
            if (pkgName == packageName) continue

            try {
                val appName = activityInfo.loadLabel(pm).toString()
                val icon = activityInfo.loadIcon(pm)
                val isSelected = selectedPackages.contains(pkgName)
                val isSystemApp = (activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                appList.add(AppModel(appName, pkgName, icon, isSelected, isSystemApp))
            } catch (_: Exception) {}
        }

        updateSelectedAppsView()
        filterApps(etSearchApp.text.toString())
        highlightActiveFilterButton()
    }
}
