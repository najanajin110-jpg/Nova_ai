package com.shieldnova.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Build
import android.app.ActivityManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.StatFs
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URI
import java.net.IDN
import java.util.Random
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date
import java.security.MessageDigest
import java.io.File
import java.util.zip.ZipFile
import android.net.Uri
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.ExistingPeriodicWorkPolicy
import java.util.concurrent.TimeUnit

private const val API_BASE = "https://shieldnova-api.shieldguard-app.workers.dev"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        schedulePeriodicSecurityReview(this)
        setContent { ShieldNovaApp() }
    }
}

private data class ScanFinding(val appName: String, val packageName: String, val risk: String, val reasons: String, val sensitivePermissionCount: Int)

@Composable
private fun ShieldNovaApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) }
    var licenseCode by remember { mutableStateOf("") }
    var licenseStatus by remember { mutableStateOf("برای فعال‌سازی، کد اشتراک را وارد کنید.") }
    var isScanning by remember { mutableStateOf(false) }
    var scanDone by remember { mutableStateOf(false) }
    var findings by remember { mutableStateOf<List<ScanFinding>>(emptyList()) }
    var scanMessage by remember { mutableStateOf("هنوز اسکن انجام نشده است.") }
    var scanHistory by remember { mutableStateOf(loadScanHistory(context)) }
    var performanceStatus by remember { mutableStateOf(readPerformanceSnapshot(context)) }
    var urlInput by remember { mutableStateOf("") }
    var urlResult by remember { mutableStateOf<String?>(null) }
    var customerName by remember { mutableStateOf("") }
    var customerContact by remember { mutableStateOf("") }
    var paymentReference by remember { mutableStateOf("") }
    var planDays by remember { mutableStateOf("30") }
    var orderStatus by remember { mutableStateOf("برای ثبت سفارش، اطلاعات پرداخت را پس از پرداخت وارد کن.") }
    var apkResult by remember { mutableStateOf("هنوز فایلی انتخاب نشده است.") }
    var isCheckingApk by remember { mutableStateOf(false) }
    var selectedApkUri by remember { mutableStateOf<Uri?>(null) }
    var cloudScanResult by remember { mutableStateOf<String?>(null) }
    var isCloudScanning by remember { mutableStateOf(false) }
    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            selectedApkUri = uri
            cloudScanResult = null
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            scope.launch {
                isCheckingApk = true
                apkResult = "در حال بررسی فایل انتخاب‌شده…"
                apkResult = withContext(Dispatchers.IO) { inspectApk(context, uri) }
                isCheckingApk = false
            }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF63D7C5),
            background = androidx.compose.ui.graphics.Color(0xFF101820),
            surface = androidx.compose.ui.graphics.Color(0xFF182630)
        )
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("SHIELDNOVA", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Text("محافظ هوشمند دستگاه", color = MaterialTheme.colorScheme.onBackground.copy(alpha = .72f))
                }
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Text("⌂") }, label = { Text("خانه") })
                    NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Text("◉") }, label = { Text("اسکن") })
                    NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Text("↗") }, label = { Text("لینک") })
                    NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Text("♙") }, label = { Text("اشتراک") })
                    NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 }, icon = { Text("＋") }, label = { Text("خرید") })
                    NavigationBarItem(selected = selectedTab == 5, onClick = { selectedTab = 5 }, icon = { Text("⌘") }, label = { Text("ابزارها") })
                    NavigationBarItem(selected = selectedTab == 6, onClick = { selectedTab = 6 }, icon = { Text("⚡") }, label = { Text("TurboJet") })
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> HomeScreen(
                    Modifier.padding(padding), licenseStatus, scanMessage,
                    onScan = { selectedTab = 1 },
                    onLink = { selectedTab = 2 },
                    onLicense = { selectedTab = 3 },
                    onBuy = { selectedTab = 4 },
                    onTools = { selectedTab = 5 },
                    onPerformanceHelp = {
                        performanceStatus = cleanAppCacheAndRefresh(context)
                    },
                    performance = performanceStatus
                )
                1 -> ScanScreen(Modifier.padding(padding), isScanning, scanDone, findings, scanMessage, scanHistory, apkResult, isCheckingApk, selectedApkUri != null, cloudScanResult, isCloudScanning,
                    onPickApk = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream")) },
                    onCloudScan = {
                        val uri = selectedApkUri
                        if (uri != null) scope.launch {
                            isCloudScanning = true
                            cloudScanResult = "در حال ارسال فایل انتخاب‌شده به موتور ClamAV…"
                            cloudScanResult = withContext(Dispatchers.IO) { scanApkOnServer(context, uri) }
                            isCloudScanning = false
                        }
                    },
                    onScan = {
                        scope.launch {
                            isScanning = true
                            scanDone = false
                            scanMessage = "در حال بررسی اطلاعات برنامه‌های نصب‌شده…"
                            val result = withContext(Dispatchers.IO) { scanInstalledApps(context.packageManager, context.packageName) }
                            findings = result
                            scanHistory = recordScanHistory(context, result.size)
                            notifySecurityReview(context, result.size)
                            isScanning = false
                            scanDone = true
                            scanMessage = "بررسی اولیه تمام شد؛ نتیجه‌ها بر اساس نشانه‌های مجوزها هستند و تشخیص قطعی بدافزار نیستند."
                        }
                    })
                2 -> LinkScreen(Modifier.padding(padding), urlInput, { urlInput = it }, urlResult, {
                    val localReport = assessUrl(urlInput)
                    urlResult = "$localReport\n\nبررسی آنلاین اعتبار دامنه با Quad9 در حال انجام است…"
                    scope.launch {
                        val onlineReport = withContext(Dispatchers.IO) { checkDomainWithQuad9(urlInput) }
                        urlResult = "$localReport\n\n$onlineReport"
                    }
                })
                3 -> LicenseScreen(Modifier.padding(padding), licenseCode, { licenseCode = it }, licenseStatus, {
                    scope.launch {
                        licenseStatus = "در حال بررسی کد اشتراک…"
                        val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown-device"
                        licenseStatus = withContext(Dispatchers.IO) { activateLicense(licenseCode.trim(), deviceId) }
                    }
                })
                6 -> TurboJetScreen(Modifier.padding(padding))
                5 -> ToolsScreen(
                    Modifier.padding(padding),
                    onAppInfo = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) },
                    onStorage = { context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) },
                    onWifi = { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) },
                    onSecurity = { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) },
                    onPrivacy = { context.startActivity(Intent(Settings.ACTION_PRIVACY_SETTINGS)) },
                    onNotifications = { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) },
                    onApps = { context.startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) },
                    onAllSettings = { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                )
                else -> OrderScreen(
                    Modifier.padding(padding), customerName, { customerName = it },
                    customerContact, { customerContact = it }, paymentReference, { paymentReference = it },
                    planDays, { planDays = it }, orderStatus,
                    onSubmit = {
                        scope.launch {
                            orderStatus = "در حال ارسال سفارش به سرور…"
                            orderStatus = withContext(Dispatchers.IO) {
                                submitOrder(customerName.trim(), customerContact.trim(), planDays.toInt(), paymentReference.trim())
                            }
                        }
                    }
                )
            }
        }
    }
}

 
@Composable
private fun TurboJetScreen(modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var mode by remember { mutableStateOf("quick") }
    var scanning by remember { mutableStateOf(false) }
    var scanResult by remember { mutableStateOf<List<ScanFinding>>(emptyList()) }
    var scanStatus by remember { mutableStateOf("TurboJet آماده است؛ یک حالت اسکن انتخاب کن.") }
    var message by remember { mutableStateOf("") }
    var messageResult by remember { mutableStateOf<String?>(null) }
    var monitoring by remember { mutableStateOf(false) }
    var monitorStatus by remember { mutableStateOf("پایش خاموش است.") }
    var networkStatus by remember { mutableStateOf(readNetworkSecuritySnapshot(context)) }
    var urlInput by remember { mutableStateOf("") }
    var urlResult by remember { mutableStateOf<String?>(null) }
    val history = remember { loadScanHistory(context) }

    DisposableEffect(context, monitoring) {
        if (!monitoring) {
            onDispose { }
        } else {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val packageName = intent?.data?.schemeSpecificPart ?: "بسته نامشخص"
                    monitorStatus = when (intent?.action) {
                        Intent.ACTION_PACKAGE_ADDED -> "رویداد نصب/به‌روزرسانی برنامه: $packageName"
                        Intent.ACTION_PACKAGE_REMOVED -> "رویداد حذف برنامه: $packageName"
                        else -> "رویداد تغییر برنامه دریافت شد: $packageName"
                    } + " — این رویداد به‌تنهایی نشانه بدافزار نیست."
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            }
            if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
            monitorStatus = "پایش رویدادهای نصب و حذف برنامه‌ها فعال است؛ فقط تا وقتی این صفحه باز و برنامه فعال است."
            onDispose {
                try { context.unregisterReceiver(receiver) } catch (_: Exception) { }
            }
        }
    }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("TurboJet Security Engine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Text("مرکز تحلیل محلی مجوزها، بررسی دامنه با DNS امن و هشدارهای زمان‌بندی‌شده.")
        val score = (100 - scanResult.size * 4).coerceIn(20, 100)
        InfoCard("Permission Review Score · $score/100", if (scanResult.isEmpty()) "امتیاز آزمایشی بررسی مجوزها تا پایان اسکن؛ این عدد معیار امنیت کل دستگاه نیست." else "برآورد آزمایشی بر اساس ${scanResult.size} مورد نیازمند بازبینی مجوزها. این امتیاز گواه امن بودن دستگاه نیست.")
        InfoCard("NetShield · وضعیت اتصال", networkStatus)
        OutlinedButton(onClick = { networkStatus = readNetworkSecuritySnapshot(context) }, modifier = Modifier.fillMaxWidth()) { Text("به‌روزرسانی وضعیت شبکه") }
        OutlinedButton(onClick = {
            try { context.startActivity(Intent("android.settings.PRIVATE_DNS_SETTINGS")) }
            catch (_: Exception) { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }, modifier = Modifier.fillMaxWidth()) { Text("تنظیم محافظت DNS برای کل دستگاه") }
        InfoCard("محافظت زنده DNS", "برای مسدودسازی دامنه‌های مخرب در سطح دستگاه، در تنظیمات Private DNS حالت نام میزبان ارائه‌دهنده را انتخاب و dns.quad9.net را وارد کن. این تنظیم متعلق به اندروید و اختیاری است؛ ShieldNova آن را بدون اجازه تغییر نمی‌دهد.")
        Text("حالت اسکن", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = mode == "quick", onClick = { mode = "quick" }, label = { Text("فوری") })
            FilterChip(selected = mode == "deep", onClick = { mode = "deep" }, label = { Text("عمیق") })
            FilterChip(selected = mode == "full", onClick = { mode = "full" }, label = { Text("کلی") })
        }
        Button(
            onClick = {
                scope.launch {
                    scanning = true
                    scanStatus = "TurboJet در حال بررسی مجوزهای برنامه‌های قابل‌مشاهده است…"
                    val result = withContext(Dispatchers.IO) {
                        scanInstalledApps(context.packageManager, context.packageName, mode)
                    }
                    scanResult = result
                    notifySecurityReview(context, result.size)
                    scanStatus = "بررسی تمام شد: ${result.size} برنامه دارای ترکیب مجوز نیازمند بازبینی‌اند. این نتیجه تشخیص قطعی بدافزار نیست."
                    scanning = false
                }
            },
            enabled = !scanning,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (scanning) "در حال اسکن…" else "اجرای اسکن TurboJet") }
        if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        InfoCard("نتیجه اسکن", scanStatus)
        scanResult.take(30).forEach { finding ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(finding.appName, fontWeight = FontWeight.Bold)
                    Text(finding.packageName, style = MaterialTheme.typography.bodySmall)
                    Text("${finding.risk} · ${finding.sensitivePermissionCount} مجوز حساس", color = MaterialTheme.colorScheme.primary)
                    Text(finding.reasons, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Divider()
        Text("Link Hunter · تحلیل نشانه‌های لینک", fontWeight = FontWeight.Bold)
        OutlinedTextField(urlInput, { urlInput = it }, modifier = Modifier.fillMaxWidth(), label = { Text("دامنه یا لینک مشکوک") }, singleLine = true)
        Button(onClick = {
            val localReport = assessUrl(urlInput)
            urlResult = "$localReport\n\nبررسی آنلاین Quad9 در حال انجام است…"
            scope.launch {
                val onlineReport = withContext(Dispatchers.IO) { checkDomainWithQuad9(urlInput) }
                urlResult = "$localReport\n\n$onlineReport"
            }
        }, enabled = urlInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("تحلیل محلی + اعتبارسنجی آنلاین دامنه") }
        urlResult?.let { InfoCard("گزارش لینک", it) }
        Divider()
        Text("آنتی‌اسپم و ضد فیشینگ پیام", fontWeight = FontWeight.Bold)
        OutlinedTextField(message, { message = it }, modifier = Modifier.fillMaxWidth(), minLines = 3, label = { Text("متن پیام یا لینک مشکوک را اینجا وارد کن") })
        Button(onClick = { messageResult = assessMessage(message) }, enabled = message.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("تحلیل محلی پیام")
        }
        messageResult?.let { InfoCard("گزارش پیام", it) }
        Divider()
        Text("پایش لحظه‌ای رویدادهای برنامه", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(checked = monitoring, onCheckedChange = { monitoring = it })
            Text(if (monitoring) "فعال" else "خاموش")
        }
        InfoCard("وضعیت پایش", monitorStatus)
        OutlinedButton(onClick = {
            if (Build.VERSION.SDK_INT >= 33) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else monitorStatus = "اعلان‌های این نسخه به مجوز زمان اجرا نیاز ندارند."
        }, modifier = Modifier.fillMaxWidth()) { Text("فعال‌سازی اعلان هشدارهای امنیتی") }
        if (history.isNotEmpty()) {
            Text("Threat History · آخرین اسکن‌ها", fontWeight = FontWeight.Bold)
            history.take(5).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        }
        Text("محدودیت فنی: پایش این نسخه فقط رویداد نصب و حذف برنامه‌ها را هنگام فعال بودن صفحه دریافت می‌کند؛ اندروید اجازه نظارت نامحدود و مخفی بر همه فعالیت‌ها یا پیامک‌ها را به برنامه عادی نمی‌دهد.", style = MaterialTheme.typography.bodySmall)
        Text("تحلیل APK و برنامه‌ها در این نسخه ایستا و ابتکاری است و جایگزین موتور امضای بدافزار نیست. بررسی آنلاین دامنه از DNS امن Quad9 استفاده می‌کند؛ این بررسی فقط مسدود بودن دامنه در فهرست تهدیدات Quad9 را می‌سنجد و همه حملات یا صفحات فیشینگ را پوشش نمی‌دهد.", style = MaterialTheme.typography.bodySmall)
    }
}

private fun readNetworkSecuritySnapshot(context: Context): String {
    return try {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return "اتصال فعالی شناسایی نشد."
        val caps = manager.getNetworkCapabilities(network) ?: return "جزئیات اتصال در دسترس نیست."
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi‑Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "داده همراه"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "شبکه دیگر"
        }
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val vpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        "نوع اتصال: $transport\nتأیید دسترسی اینترنت توسط اندروید: ${if (validated) "بله" else "خیر/نامشخص"}\nVPN فعال: ${if (vpn) "بله" else "خیر"}\nاین بررسی فقط وضعیت اتصال را می‌خواند؛ امن یا مخرب بودن شبکه و ترافیک را تحلیل نمی‌کند."
    } catch (_: Exception) { "خواندن وضعیت شبکه ممکن نشد." }
}

private fun assessMessage(raw: String): String {
    val text = raw.lowercase(Locale.ROOT)
    val flags = mutableListOf<String>()
    val urgency = listOf("فوری", "همین الان", "مسدود", "تعلیق", "مهلت", "urgent", "suspended", "blocked", "act now")
    val credential = listOf("رمز", "گذرواژه", "password", "رمز پویا", "کد تایید", "otp", "verification code")
    val payment = listOf("جایزه", "برنده", "پرداخت", "واریز", "کارت بانکی", "wallet", "prize", "refund")
    if (urgency.any { it in text }) flags += "عبارت‌های ایجادکننده فوریت یا ترس دیده شد"
    if (credential.any { it in text }) flags += "درخواست یا اشاره به رمز و کد تأیید دیده شد"
    if (payment.any { it in text }) flags += "عبارت‌های مالی یا وعده جایزه دیده شد"
    val urlMatches = Regex("""(?i)\b(?:https?://|www\.)[^\s]+""").findAll(raw).map { it.value }.toList()
    if (urlMatches.isNotEmpty()) flags += "پیام شامل ${urlMatches.size} نشانی وب است؛ دامنه‌ها را جداگانه بررسی کن"
    if (Regex("""(?i)\b\d{4,8}\b""").containsMatchIn(raw) && credential.any { it in text }) flags += "ترکیب عدد کوتاه و عبارت کد تأیید مشاهده شد"
    return if (flags.isEmpty()) {
        "الگوی آشکار اسپم در متن پیدا نشد؛ این پیام تضمین‌شده امن نیست."
    } else {
        "هشدار احتیاطی:\n• " + flags.distinct().joinToString("\n• ") + "\nکد تأیید، رمز یا اطلاعات بانکی را برای فرستنده ارسال نکن و روی لینک ناشناس نزن. این تحلیل محلی است و اعتبار فرستنده را تأیید نمی‌کند."
    }
}

@Composable
private fun ToolsScreen(
    modifier: Modifier, onAppInfo: () -> Unit, onStorage: () -> Unit,
    onWifi: () -> Unit, onSecurity: () -> Unit, onPrivacy: () -> Unit,
    onNotifications: () -> Unit, onApps: () -> Unit, onAllSettings: () -> Unit
) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ابزارهای هوشمند دستگاه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("میان‌برهای واقعی اندروید برای مدیریت تنظیمات؛ هر ابزار در صفحه رسمی سیستم باز می‌شود.")
        ToolCard("اطلاعات و مجوزهای ShieldNova", "مدیریت مجوزها، اعلان‌ها و جزئیات همین برنامه", "◈", onAppInfo)
        ToolCard("مدیریت فضای ذخیره‌سازی", "مشاهده و مدیریت فضای دستگاه در تنظیمات اندروید", "▤", onStorage)
        ToolCard("تنظیمات Wi‑Fi", "بررسی اتصال و انتخاب شبکه بی‌سیم", "⌁", onWifi)
        ToolCard("تنظیمات امنیتی", "دسترسی به گزینه‌های امنیتی ارائه‌شده توسط سازنده گوشی", "⛨", onSecurity)
        ToolCard("حریم خصوصی", "باز کردن داشبورد حریم خصوصی اندروید، در صورت پشتیبانی دستگاه", "◉", onPrivacy)
        ToolCard("مدیریت اعلان‌ها", "تنظیم اعلان‌های ShieldNova", "♧", onNotifications)
        ToolCard("مدیریت برنامه‌ها", "مشاهده فهرست برنامه‌ها در تنظیمات اندروید", "▦", onApps)
        ToolCard("تنظیمات کامل دستگاه", "باز کردن تنظیمات اصلی اندروید", "⚙", onAllSettings)
        InfoCard("مرز قابلیت‌ها", "این ابزارها میان‌بر تنظیمات هستند؛ ShieldNova بدون مجوز و پشتیبانی ویژه اندروید، برنامه‌های دیگر را حذف یا متوقف نمی‌کند و اسکن آن جایگزین آنتی‌ویروس دارای موتور تشخیص معتبر نیست.")
    }
}

@Composable
private fun ToolCard(title: String, description: String, symbol: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(symbol, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
            Text("›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun OrderScreen(
    modifier: Modifier, name: String, onName: (String) -> Unit,
    contact: String, onContact: (String) -> Unit, paymentRef: String, onPaymentRef: (String) -> Unit,
    plan: String, onPlan: (String) -> Unit, status: String, onSubmit: () -> Unit
) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("درخواست اشتراک", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("پس از پرداخت طبق روش اعلام‌شده توسط فروشنده، شناسه پیگیری را ثبت کن. سفارش برای بررسی مدیر ارسال می‌شود.")
        OutlinedTextField(name, onName, modifier = Modifier.fillMaxWidth(), label = { Text("نام مشتری") }, singleLine = true)
        OutlinedTextField(contact, onContact, modifier = Modifier.fillMaxWidth(), label = { Text("راه ارتباطی") }, singleLine = true)
        Text("مدت اشتراک")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("30", "90", "180", "365").forEach { days ->
                FilterChip(selected = plan == days, onClick = { onPlan(days) }, label = { Text("$days روز") })
            }
        }
        OutlinedTextField(paymentRef, onPaymentRef, modifier = Modifier.fillMaxWidth(), label = { Text("شناسه پیگیری پرداخت") }, singleLine = true)
        Button(onClick = onSubmit, enabled = name.trim().length >= 2 && contact.trim().length >= 5 && paymentRef.trim().length >= 4, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("ثبت درخواست برای بررسی مدیر")
        }
        InfoCard("وضعیت سفارش", status)
        Text("این فرم پرداخت انجام نمی‌دهد و اطلاعات کارت بانکی نمی‌گیرد؛ فقط شناسه پیگیری پرداخت را به سرور ارسال می‌کند.", style = MaterialTheme.typography.bodySmall)
    }
}
 
@Composable
private fun LicenseScreen(modifier: Modifier, code: String, onCode: (String) -> Unit, status: String, onActivate: () -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("فعال‌سازی اشتراک", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(code, onCode, modifier = Modifier.fillMaxWidth(), label = { Text("کد لایسنس") }, singleLine = true)
        Button(onClick = onActivate, enabled = code.isNotBlank(), modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("فعال‌سازی روی این دستگاه") }
        InfoCard("وضعیت", status)
        Text("هر کد به شناسه همین دستگاه متصل می‌شود. شناسه دستگاه فقط برای فعال‌سازی لایسنس به سرور ارسال می‌شود.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier, licenseStatus: String, scanMessage: String,
    onScan: () -> Unit, onLink: () -> Unit, onLicense: () -> Unit, onBuy: () -> Unit,
    onTools: () -> Unit, onPerformanceHelp: () -> Unit, performance: String
) {
    var menuOpen by remember { mutableStateOf(false) }
    val neon = androidx.compose.ui.graphics.Color(0xFF45F5E2)
    val violet = androidx.compose.ui.graphics.Color(0xFF9B7BFF)
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("مرکز فرماندهی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("برای نمایش ابزارهای امنیتی، هسته مرکزی را لمس کن", color = MaterialTheme.colorScheme.onBackground.copy(alpha = .7f), style = MaterialTheme.typography.bodySmall)
        Box(Modifier.fillMaxWidth().height(342.dp), contentAlignment = Alignment.Center) {
            // Radial menu actions
            if (menuOpen) {
                NeonMenuItem("اسکن امنیتی", "◉", neon, Modifier.align(Alignment.TopCenter).offset(y = 8.dp), onScan)
                NeonMenuItem("بررسی لینک", "↗", violet, Modifier.align(Alignment.CenterStart).offset(x = 2.dp, y = 8.dp)) { menuOpen = false; onLink() }
                NeonMenuItem("اشتراک", "◇", neon, Modifier.align(Alignment.CenterEnd).offset(x = (-2).dp, y = 8.dp)) { menuOpen = false; onLicense() }
                NeonMenuItem("خرید", "＋", violet, Modifier.align(Alignment.BottomCenter).offset(y = (-8).dp)) { menuOpen = false; onBuy() }
                NeonMenuItem("ابزارها", "⌘", neon, Modifier.align(Alignment.TopStart).offset(x = 4.dp, y = 70.dp)) { menuOpen = false; onTools() }
            }
            Surface(
                onClick = { menuOpen = !menuOpen },
                modifier = Modifier.size(142.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = androidx.compose.ui.graphics.Color(0xFF102B35),
                border = androidx.compose.foundation.BorderStroke(2.dp, neon),
                shadowElevation = 22.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("✦", color = neon, style = MaterialTheme.typography.headlineMedium)
                        Text(if (menuOpen) "بستن منو" else "SHIELD", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Black)
                        Text(if (menuOpen) "لمس برای جمع‌کردن" else "لمس برای شروع", color = neon, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("●", color = neon)
                    Text("مرکز ارزیابی امنیت دستگاه", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("0.5.0", style = MaterialTheme.typography.labelSmall, color = neon)
                }
                Text("وضعیت دستگاه", fontWeight = FontWeight.Bold)
                Text(performance, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onPerformanceHelp, modifier = Modifier.fillMaxWidth()) {
                    Text("⚡ پاک‌سازی حافظه موقت و تازه‌سازی")
                }
            }
        }
        InfoCard("وضعیت اشتراک", licenseStatus)
        InfoCard("آخرین بررسی امنیتی", scanMessage)
        InfoCard("شفافیت امنیتی", "نتایج اسکن، نشانه‌های نیازمند بازبینی هستند و به‌تنهایی اثبات آلودگی یا پاک بودن برنامه نیستند. برای تشخیص قطعی به موتور امضای بدافزار و داده تهدید معتبر نیاز است.")
    }
}

@Composable
private fun NeonMenuItem(
    label: String, symbol: String, glow: androidx.compose.ui.graphics.Color,
    modifier: Modifier, onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(width = 104.dp, height = 78.dp),
        shape = RoundedCornerShape(22.dp),
        color = androidx.compose.ui.graphics.Color(0xFF142833),
        border = androidx.compose.foundation.BorderStroke(1.dp, glow),
        shadowElevation = 12.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(symbol, color = glow, style = MaterialTheme.typography.titleLarge)
            Text(label, color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ScanScreen(modifier: Modifier, scanning: Boolean, done: Boolean, findings: List<ScanFinding>, message: String, history: List<String>, apkResult: String, checkingApk: Boolean, hasSelectedApk: Boolean, cloudResult: String?, cloudScanning: Boolean, onPickApk: () -> Unit, onCloudScan: () -> Unit, onScan: () -> Unit) {
    var showCloudConsent by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اسکن برنامه‌ها", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("مجوزهای حساس برنامه‌های نصب‌شده به‌صورت محلی بررسی می‌شوند.")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("بررسی فایل APK", fontWeight = FontWeight.Bold)
                Text("یک APK را برای تحلیل محلی انتخاب کن. فایل نصب یا اجرا نمی‌شود؛ اسکن ابری ClamAV جداگانه و فقط پس از تأیید ارسال می‌شود.")
                OutlinedButton(onClick = onPickApk, enabled = !checkingApk, modifier = Modifier.fillMaxWidth()) {
                    Text(if (checkingApk) "در حال بررسی…" else "انتخاب فایل APK از گوشی")
                }
                Text(apkResult, style = MaterialTheme.typography.bodySmall)
                if (hasSelectedApk) {
                    OutlinedButton(onClick = { showCloudConsent = true }, enabled = !cloudScanning, modifier = Modifier.fillMaxWidth()) {
                        Text(if (cloudScanning) "در حال اسکن ابری…" else "اسکن با موتور ClamAV ابری")
                    }
                }
                cloudResult?.let { InfoCard("نتیجه موتور ClamAV", it) }
            }
        }
        if (showCloudConsent) {
            AlertDialog(
                onDismissRequest = { showCloudConsent = false },
                title = { Text("رضایت برای ارسال APK") },
                text = { Text("با تأیید، کل فایل APK انتخاب‌شده از طریق اتصال HTTPS به سرور اسکن ShieldNova فرستاده می‌شود تا ClamAV آن را بررسی کند. فایل فقط موقتاً روی سرور نگهداری و پس از اسکن حذف می‌شود. نام اصلی فایل در گزارش ذخیره نمی‌شود. نتیجه ممکن است مثبت یا منفی کاذب داشته باشد و پاک بودن، امنیت قطعی را تضمین نمی‌کند. بدون تأیید تو هیچ فایلی ارسال نمی‌شود.") },
                confirmButton = { TextButton(onClick = { showCloudConsent = false; onCloudScan() }) { Text("تأیید و ارسال فایل") } },
                dismissButton = { TextButton(onClick = { showCloudConsent = false }) { Text("انصراف") } }
            )
        }
        Button(onClick = onScan, enabled = !scanning, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text(if (scanning) "در حال اسکن…" else "اسکن دوباره")
        }
        if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (done) Text("تعداد موارد نیازمند بررسی: ${findings.size}", fontWeight = FontWeight.Bold)
        Text(message, style = MaterialTheme.typography.bodySmall)
        if (history.isNotEmpty()) {
            Text("تاریخچه بررسی‌ها", fontWeight = FontWeight.Bold)
            history.forEach { entry -> Text("• $entry", style = MaterialTheme.typography.bodySmall) }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(findings) { finding ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(finding.appName, fontWeight = FontWeight.Bold)
                        Text(finding.packageName, style = MaterialTheme.typography.bodySmall)
                        Text("سطح بررسی: ${finding.risk} · ${finding.sensitivePermissionCount} مجوز حساس", color = MaterialTheme.colorScheme.primary)
                        Text(finding.reasons, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkScreen(modifier: Modifier, value: String, onValue: (String) -> Unit, result: String?, onCheck: () -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("بررسی لینک", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(value, onValue, modifier = Modifier.fillMaxWidth(), label = { Text("آدرس سایت") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        Button(onClick = onCheck, modifier = Modifier.fillMaxWidth().height(50.dp), enabled = value.isNotBlank()) { Text("بررسی نشانه‌های خطر") }
        result?.let { InfoCard("نتیجه بررسی", it) }
        Text("این بررسی شامل تحلیل محلی و اعتبارسنجی دامنه با Quad9 است؛ مسیر کامل URL یا محتوای صفحه بررسی نمی‌شود و نتیجه، تضمین امنیت نیست.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(body)
        }
    }
}


private fun loadScanHistory(context: android.content.Context): List<String> {
    val raw = context.getSharedPreferences("shieldnova_security", android.content.Context.MODE_PRIVATE)
        .getString("scan_history", "[]") ?: "[]"
    return try {
        val array = org.json.JSONArray(raw)
        (0 until array.length()).mapNotNull { array.optString(it).takeIf { value -> value.isNotBlank() } }
    } catch (_: Exception) { emptyList() }
}

private fun recordScanHistory(context: android.content.Context, flaggedCount: Int): List<String> {
    val timestamp = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.getDefault()).format(Date())
    val entry = "$timestamp — $flaggedCount مورد نیازمند بازبینی"
    val updated = (listOf(entry) + loadScanHistory(context)).take(20)
    val array = org.json.JSONArray()
    updated.forEach { array.put(it) }
    context.getSharedPreferences("shieldnova_security", android.content.Context.MODE_PRIVATE)
        .edit().putString("scan_history", array.toString()).apply()
    return updated
}

private fun cleanAppCacheAndRefresh(context: android.content.Context): String {
    return try {
        val cache = context.cacheDir
        val before = cache.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        cache.listFiles()?.forEach { child -> child.deleteRecursively() }
        System.gc()
        val freedMb = before / (1024L * 1024L)
        val snapshot = readPerformanceSnapshot(context)
        "پاک‌سازی حافظه موقت برنامه انجام شد.\nفضای آزادشده از کش برنامه: ${freedMb} MB\n\n$snapshot"
    } catch (_: Exception) {
        "پاک‌سازی کامل نشد؛ دوباره تلاش کن.\n\n${readPerformanceSnapshot(context)}"
    }
}

private fun readPerformanceSnapshot(context: android.content.Context): String {
    return try {
        val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val totalRam = memory.totalMem / (1024L * 1024L)
        val freeRam = memory.availMem / (1024L * 1024L)
        val usedPercent = if (totalRam > 0) ((totalRam - freeRam) * 100 / totalRam).coerceIn(0, 100) else 0
        val stat = StatFs(android.os.Environment.getDataDirectory().path)
        val freeStorage = stat.availableBytes / (1024L * 1024L * 1024L)
        val ramState = if (memory.lowMemory) "حافظه RAM در سطح پایین سیستم است" else "وضعیت RAM بحرانی گزارش نشده"
        "RAM کل: ${totalRam} MB\nRAM در دسترس: ${freeRam} MB (حدود ${100 - usedPercent}% آزاد)\nفضای ذخیره‌سازی آزاد: ${freeStorage} GB\nوضعیت: $ramState"
    } catch (_: Exception) {
        "اطلاعات عملکرد دستگاه در این نسخه قابل خواندن نیست."
    }
}

private fun scanInstalledApps(pm: PackageManager, ownPackage: String, mode: String = "full"): List<ScanFinding> {
    val dangerous = setOf(
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.READ_CALL_LOG",
        "android.permission.WRITE_CALL_LOG",
        "android.permission.RECORD_AUDIO",
        "android.permission.CAMERA",
        "android.permission.READ_CONTACTS",
        "android.permission.READ_PHONE_STATE",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.BIND_ACCESSIBILITY_SERVICE"
    )
    val packages = try {
        @Suppress("DEPRECATION")
        pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
    } catch (_: Exception) { emptyList() }

    return packages.asSequence()
        .filter { it.packageName != ownPackage }
        .mapNotNull { info ->
            val requested = info.requestedPermissions?.toSet().orEmpty()
            val hits = requested.intersect(dangerous)
            val combinations = mutableListOf<String>()
            if (requested.any { it in setOf("android.permission.READ_SMS", "android.permission.RECEIVE_SMS", "android.permission.SEND_SMS") } &&
                "android.permission.READ_CONTACTS" in requested) combinations += "ترکیب دسترسی پیامک و مخاطبین"
            if ("android.permission.SYSTEM_ALERT_WINDOW" in requested &&
                "android.permission.REQUEST_INSTALL_PACKAGES" in requested) combinations += "ترکیب نمایش پنجره روی برنامه‌ها و درخواست نصب بسته"
            if ("android.permission.CAMERA" in requested && "android.permission.RECORD_AUDIO" in requested &&
                "android.permission.ACCESS_FINE_LOCATION" in requested) combinations += "ترکیب دوربین، میکروفون و موقعیت مکانی"
            val threshold = when (mode) { "quick" -> 3; "deep" -> 1; else -> 2 }
            if (hits.size < threshold && combinations.isEmpty()) return@mapNotNull null
            val label = try { pm.getApplicationLabel(info.applicationInfo!!).toString() } catch (_: Exception) { info.packageName }
            val score = hits.size + combinations.size * 2
            val risk = when { score >= 7 -> "بازبینی اولویت‌دار"; score >= 4 -> "بازبینی پیشنهادی"; else -> "نیازمند بررسی بیشتر" }
            val reasons = buildList {
                if (hits.isNotEmpty()) add("مجوزهای حساس مشاهده‌شده: ${hits.joinToString()}")
                addAll(combinations)
            }.joinToString("؛ ")
            ScanFinding(label, info.packageName, risk, reasons, hits.size)
        }
        .sortedByDescending { it.sensitivePermissionCount }
        .take(100)
        .toList()
}


private fun scanApkOnServer(context: Context, uri: Uri): String {
    val temp = File(context.cacheDir, "shieldnova-cloud-" + java.util.UUID.randomUUID() + ".apk")
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 30L * 1024L * 1024L) throw IllegalArgumentException("حجم فایل برای اسکن ابری نباید بیشتر از ۳۰ مگابایت باشد.")
                    output.write(buffer, 0, count)
                }
            }
        } ?: return "خواندن فایل انتخاب‌شده ممکن نشد."
        if (temp.length() == 0L) return "فایل انتخاب‌شده خالی است."
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "selected.apk", temp.asRequestBody("application/vnd.android.package-archive".toMediaType()))
            .build()
        val request = Request.Builder()
            .url(API_BASE + "/scan/apk")
            .header("X-Scan-Consent", "true")
            .post(requestBody)
            .build()
        val client = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(180, TimeUnit.SECONDS).callTimeout(210, TimeUnit.SECONDS).build()
        client.newCall(request).execute().use { response ->
            val json = JSONObject(response.body?.string() ?: "{}")
            if (!response.isSuccessful || !json.optBoolean("ok")) {
                return json.optString("error", json.optString("detail", "سرویس اسکن ابری در دسترس نیست."))
            }
            val hash = json.optString("sha256")
            when (json.optString("status")) {
                "infected" -> "هشدار: ClamAV یک مورد را شناسایی کرد.\nنام تشخیص: " + json.optString("detection", "نامشخص") + "\nنسخه موتور: " + json.optString("engineVersion") + "\nSHA-256: " + hash + "\nفایل را نصب یا اجرا نکن."
                "clean" -> "در امضاهای فعلی ClamAV مورد شناخته‌شده‌ای شناسایی نشد. این نتیجه تضمین امن بودن APK نیست.\nنسخه موتور: " + json.optString("engineVersion") + "\nحجم بررسی‌شده: " + json.optLong("bytesScanned") + " بایت\nSHA-256: " + hash
                else -> "موتور اسکن نتیجه قطعی برنگرداند؛ فایل را امن فرض نکن."
            }
        }
    } catch (error: Exception) {
        if (error is IllegalArgumentException) error.message ?: "فایل قابل ارسال نیست."
        else "اسکن ابری انجام نشد؛ اتصال یا وضعیت سرویس را بررسی کن. هیچ نتیجه امنی صادر نشده است."
    } finally {
        temp.delete()
    }
}
private fun inspectApk(context: android.content.Context, uri: Uri): String {
    val temp = File(context.cacheDir, "shieldnova-review.apk")
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 200L * 1024L * 1024L) {
                        throw IllegalArgumentException("حجم فایل بیشتر از سقف ۲۰۰ مگابایت است.")
                    }
                    output.write(buffer, 0, count)
                }
            }
        } ?: return "خواندن فایل انتخاب‌شده ممکن نشد."
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = temp.inputStream().use { stream ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
        @Suppress("DEPRECATION")
        val archiveFlags = PackageManager.GET_PERMISSIONS or
            (if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES)
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageArchiveInfo(temp.absolutePath, archiveFlags)
            ?: return "فایل انتخاب‌شده ساختار APK قابل‌شناسایی ندارد."
        @Suppress("DEPRECATION")
        val signerCertificates = if (Build.VERSION.SDK_INT >= 28) {
            info.signingInfo?.apkContentsSigners?.toList().orEmpty()
        } else {
            info.signatures?.toList().orEmpty()
        }
        val signerFingerprints = signerCertificates.map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }
        val appInfo = info.applicationInfo
        appInfo?.sourceDir = temp.absolutePath
        appInfo?.publicSourceDir = temp.absolutePath
        val label = try { appInfo?.let { context.packageManager.getApplicationLabel(it).toString() } ?: "نامشخص" } catch (_: Exception) { "نامشخص" }
        val permissions = info.requestedPermissions?.toSet().orEmpty()
        val sensitive = permissions.intersect(setOf(
            "android.permission.READ_SMS", "android.permission.RECEIVE_SMS", "android.permission.SEND_SMS",
            "android.permission.READ_CONTACTS", "android.permission.RECORD_AUDIO", "android.permission.CAMERA",
            "android.permission.REQUEST_INSTALL_PACKAGES", "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.READ_CALL_LOG", "android.permission.ACCESS_FINE_LOCATION"
        ))
        val signatureSummary = if (signerFingerprints.isEmpty()) {
            "گواهی امضاکننده: در دسترس نیست یا قابل‌خواندن نیست"
        } else {
            "SHA-256 گواهی امضاکننده:\n" + signerFingerprints.joinToString("\n")
        }
        val archiveReport = inspectApkArchive(temp)
        "نام برنامه: $label\nشناسه بسته: ${info.packageName}\nمجوزهای درخواستی: ${permissions.size}\nمجوزهای حساس برای بازبینی: ${sensitive.size}\n${sensitive.joinToString("\n")}\nSHA-256 فایل: $hash\n$signatureSummary\n\nتحلیل ساختار APK:\n$archiveReport\n\nاثر انگشت گواهی فقط اطلاعات هویتی امضاست و به‌تنهایی معتبر یا امن بودن ناشر را تأیید نمی‌کند. تحلیل ساختاری نیز تشخیص قطعی بدافزار نیست."
    } catch (error: Exception) {
        if (error is IllegalArgumentException) error.message ?: "فایل قابل بررسی نیست."
        else "بررسی فایل انجام نشد. مطمئن شو فایل APK معتبر و قابل‌خواندن است."
    } finally {
        temp.delete()
    }
}

private fun inspectApkArchive(file: File): String {
    val suspiciousMarkers = listOf("DexClassLoader", "PathClassLoader", "Runtime.getRuntime", "ProcessBuilder", "AccessibilityService", "REQUEST_INSTALL_PACKAGES", "SYSTEM_ALERT_WINDOW", "getDeviceId", "sendTextMessage", "Cipher.getInstance")
    val findings = mutableListOf<String>()
    var entriesSeen = 0
    var dexFiles = 0
    var nativeLibraries = 0
    var totalExpanded = 0L
    try {
        ZipFile(file).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                entriesSeen++
                if (entriesSeen > 15000) return "ساختار آرشیو غیرعادی است: تعداد ورودی‌ها از سقف بررسی عبور کرد."
                if (entry.name.startsWith("/") || entry.name.split('/').any { it == ".." }) findings += "مسیر غیرعادی در آرشیو: ${entry.name.take(100)}"
                if (entry.name.matches(Regex("classes(\\d*)\\.dex"))) dexFiles++
                if (entry.name.startsWith("lib/") && entry.name.endsWith(".so")) nativeLibraries++
                if (entry.size > 0) {
                    totalExpanded += entry.size
                    if (totalExpanded > 500L * 1024L * 1024L) return "حجم بازشده آرشیو از سقف ایمن بررسی عبور کرد؛ نتیجه ناقص است."
                }
                if (!entry.isDirectory && entry.name.endsWith(".dex", true)) {
                    val bytes = zip.getInputStream(entry).use { input ->
                        val out = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var readTotal = 0
                        while (readTotal < 8 * 1024 * 1024) {
                            val n = input.read(buffer, 0, minOf(buffer.size, 8 * 1024 * 1024 - readTotal))
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            readTotal += n
                        }
                        out.toByteArray()
                    }
                    val text = bytes.toString(Charsets.ISO_8859_1)
                    suspiciousMarkers.forEach { marker -> if (text.contains(marker)) findings += "نشانه فنی قابل بازبینی در DEX: $marker" }
                }
            }
        }
    } catch (_: Exception) {
        return "خواندن ساختار ZIP/APK ناموفق بود."
    }
    val summary = mutableListOf("ورودی‌های آرشیو: $entriesSeen", "فایل‌های DEX: $dexFiles", "کتابخانه‌های بومی: $nativeLibraries", "حجم بازشده ثبت‌شده: ${totalExpanded / 1024} کیلوبایت")
    if (findings.isEmpty()) summary += "الگوی ساختاری برجسته‌ای از فهرست بررسی‌شده پیدا نشد؛ این به معنی امن بودن APK نیست."
    else summary += findings.distinct().take(20).map { "نیازمند بازبینی: $it" }
    summary += "این بررسی ایستا و محدود است؛ فایل اجرا نمی‌شود و هیچ امضای بدافزاری در آن تطبیق داده نمی‌شود."
    return summary.joinToString("\n")
}

private fun checkDomainWithQuad9(raw: String): String {
    val candidate = raw.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://" + it }
    val host = try { URI(candidate).host?.trimEnd('.')?.let { IDN.toASCII(it).lowercase(Locale.ROOT) } } catch (_: Exception) { null }
        ?: return "دامنه برای بررسی آنلاین معتبر نیست."
    if (host.isBlank() || host.length > 253 || host.split('.').any { it.isBlank() || it.length > 63 }) {
        return "نام دامنه برای بررسی آنلاین معتبر نیست."
    }
    return try {
        val id = Random().nextInt(65536)
        val packet = java.io.ByteArrayOutputStream()
        java.io.DataOutputStream(packet).use { out ->
            out.writeShort(id)
            out.writeShort(0x0100)
            out.writeShort(1)
            out.writeShort(0)
            out.writeShort(0)
            out.writeShort(0)
            host.split('.').forEach { label ->
                val bytes = label.toByteArray(Charsets.US_ASCII)
                out.writeByte(bytes.size)
                out.write(bytes)
            }
            out.writeByte(0)
            out.writeShort(1)
            out.writeShort(1)
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
        val request = Request.Builder()
            .url("https://dns.quad9.net/dns-query")
            .header("Accept", "application/dns-message")
            .post(packet.toByteArray().toRequestBody("application/dns-message".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return "سرویس DNS امن پاسخ قابل‌استفاده نداد (HTTP " + response.code + "). نتیجه نامشخص است."
            val body = response.body?.bytes() ?: return "پاسخ DNS خالی بود؛ نتیجه نامشخص است."
            if (body.size < 12) return "پاسخ DNS ناقص بود؛ نتیجه نامشخص است."
            val responseId = ((body[0].toInt() and 0xff) shl 8) or (body[1].toInt() and 0xff)
            if (responseId != id) return "شناسه پاسخ DNS مطابقت ندارد؛ نتیجه نامشخص است."
            val flags = ((body[2].toInt() and 0xff) shl 8) or (body[3].toInt() and 0xff)
            val rcode = flags and 0x0f
            val answerCount = ((body[6].toInt() and 0xff) shl 8) or (body[7].toInt() and 0xff)
            val authorityCount = ((body[8].toInt() and 0xff) shl 8) or (body[9].toInt() and 0xff)
            when {
                rcode == 3 && authorityCount == 0 -> "هشدار جدی: Quad9 این دامنه را در فهرست تهدیدات خود مسدود کرده است. از باز کردن آن خودداری کن."
                rcode == 3 -> "دامنه در DNS پیدا نشد؛ پاسخ Quad9 آن را به‌عنوان دامنه مسدودشده گزارش نکرد. این نتیجه تأیید امنیت نیست."
                rcode == 0 && answerCount > 0 -> "Quad9 پاسخ DNS ارائه کرد و در این پاسخ علامت مسدودسازی دیده نشد. این نتیجه تضمین امن بودن سایت نیست."
                rcode == 0 -> "Quad9 علامت مسدودسازی گزارش نکرد، اما برای این نوع رکورد پاسخ آدرس نداد. نتیجه امنیتی نامشخص است."
                else -> "پاسخ DNS قابل تفسیر نبود (کد " + rcode + "). نتیجه نامشخص است."
            }
        }
    } catch (_: Exception) {
        "بررسی آنلاین Quad9 انجام نشد؛ اتصال یا پشتیبانی شبکه را بررسی کن. نتیجه نامشخص است."
    }
}

private fun assessUrl(raw: String): String {
    val candidate = raw.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
    return try {
        val uri = URI(candidate)
        val host = uri.host?.lowercase(Locale.ROOT) ?: return "آدرس معتبر نیست؛ دامنه قابل تشخیص نیست."
        val flags = mutableListOf<String>()
        if (uri.scheme != "https") flags += "اتصال رمزگذاری‌شده HTTPS ندارد"
        if (host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}"""))) flags += "به‌جای نام دامنه از IP استفاده شده"
        if (host.startsWith("xn--") || host.contains(".xn--")) flags += "دامنه دارای نویسه‌های بین‌المللی/پونی‌کد است"
        if (uri.userInfo != null) flags += "آدرس شامل اطلاعات ورود قبل از دامنه است"
        if (host.count { it == '-' } >= 3) flags += "دامنه دارای خط تیره‌های متعدد است"
        if (listOf("login", "verify", "wallet", "password", "secure", "account").any { it in uri.path.lowercase() }) flags += "مسیر لینک شامل واژه‌های رایج در صفحات ورود حساس است"
        if (flags.isEmpty()) "نشانه آشکار مشکوکی در بررسی محلی پیدا نشد؛ این به معنی امن بودن سایت نیست."
        else "احتیاط: ${flags.joinToString("؛ ")}. تا اطمینان از فرستنده، اطلاعات شخصی وارد نکنید."
    } catch (_: Exception) { "فرمت لینک قابل بررسی نیست." }
}


private fun submitOrder(name: String, contact: String, planDays: Int, paymentReference: String): String {
    if (name.length !in 2..100 || contact.length !in 5..120 || paymentReference.length !in 4..160 || planDays !in listOf(30, 90, 180, 365)) {
        return "اطلاعات سفارش کامل یا معتبر نیست."
    }
    return try {
        val connection = (URL("$API_BASE/orders").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10000
            readTimeout = 10000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        val payload = JSONObject()
            .put("customerName", name)
            .put("contact", contact)
            .put("planDays", planDays)
            .put("paymentReference", paymentReference)
            .toString()
        connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val json = JSONObject(stream.bufferedReader().use { it.readText() })
        if (connection.responseCode in 200..299 && json.optBoolean("ok")) {
            "درخواست ثبت شد. شماره سفارش: ${json.optString("orderId")} — پس از بررسی مدیر، نتیجه اعلام می‌شود."
        } else json.optString("error", "ثبت سفارش انجام نشد.")
    } catch (_: Exception) { "ارتباط با سرور برقرار نشد؛ اتصال اینترنت را بررسی کن." }
}

private fun activateLicense(code: String, deviceId: String): String {
    if (code.length < 10) return "کد لایسنس کوتاه یا نامعتبر است."
    return try {
        val connection = (URL("$API_BASE/licenses/activate").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10000
            readTimeout = 10000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        val payload = JSONObject().put("licenseCode", code).put("deviceId", deviceId).toString()
        connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val response = stream.bufferedReader().use { it.readText() }
        val json = JSONObject(response)
        if (connection.responseCode in 200..299 && json.optBoolean("ok")) {
            "اشتراک با موفقیت روی این دستگاه فعال شد. پایان اعتبار: ${json.optString("expiresAt")}"
        } else {
            json.optString("error", "فعال‌سازی انجام نشد.")
        }
    } catch (_: Exception) { "ارتباط با سرور برقرار نشد؛ اینترنت را بررسی کنید." }
}


private fun notifySecurityReview(context: Context, findingCount: Int) {
    if (findingCount <= 0) return
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("shieldnova_security_alerts", "هشدارهای امنیتی ShieldNova", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "هشدار برای موارد نیازمند بازبینی امنیتی" }
            manager.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(context, "shieldnova_security_alerts")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("ShieldNova · بازبینی امنیتی")
            .setContentText(findingCount.toString() + " مورد نیازمند بررسی بیشتر پیدا شد.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("در بررسی مجوزهای برنامه‌ها " + findingCount + " مورد نیازمند بازبینی پیدا شد. این موارد تشخیص قطعی بدافزار نیستند؛ گزارش را در برنامه بررسی کن."))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(2401, notification)
    } catch (_: SecurityException) {
        // Notifications are optional; scan history is still saved locally.
    } catch (_: Exception) { }
}
class PeriodicSecurityReviewWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result = try {
        val findings = scanInstalledApps(applicationContext.packageManager, applicationContext.packageName, "quick")
        val prefs = applicationContext.getSharedPreferences("shieldnova_security", Context.MODE_PRIVATE)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val line = "${stamp} — بررسی زمان‌بندی‌شده: ${findings.size} مورد نیازمند بازبینی مجوز"
        val old = try { org.json.JSONArray(prefs.getString("scan_history", "[]") ?: "[]") } catch (_: Exception) { org.json.JSONArray() }
        val next = org.json.JSONArray().put(line)
        for (index in 0 until minOf(old.length(), 19)) next.put(old.optString(index))
        prefs.edit().putString("scan_history", next.toString()).apply()
        notifySecurityReview(applicationContext, findings.size)
        Result.success()
    } catch (_: Exception) { Result.retry() }
}

private fun schedulePeriodicSecurityReview(context: Context) {
    val request = PeriodicWorkRequestBuilder<PeriodicSecurityReviewWorker>(24, TimeUnit.HOURS)
        .addTag("shieldnova-periodic-review").build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "shieldnova-daily-security-review", ExistingPeriodicWorkPolicy.KEEP, request
    )
}
