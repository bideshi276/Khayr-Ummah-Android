
package com.khayrummah.fund

import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private val Ink = Color(0xFF14231D)
private val Green = Color(0xFF16845B)
private val Mint = Color(0xFFEAF5EF)
private val Muted = Color(0xFF7A8981)
private val Canvas = Color(0xFFF6F8F6)
private val White = Color.White

data class FundData(
    val totalCollection: Double = 0.0,
    val totalExpense: Double = 0.0,
    val monthly: List<MonthData> = emptyList(),
    val updatedAt: String = "Not synced yet",
    val currency: String = "BDT",
    val adImageUrl: String = "",
    val adClickUrl: String = "",
    val aboutText: String = "সৎ কাজে একসাথে, মানবতার পাশে",
    val contactUrl: String = ""
) {
    val balance: Double
        get() = totalCollection - totalExpense
}

data class MonthData(
    val month: String,
    val collection: Double,
    val expense: Double
) {
    val balance: Double
        get() = collection - expense
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            KhayrApp(this)
        }
    }
}

@Composable
fun KhayrApp(activity: FragmentActivity) {
    val prefs = remember {
        activity.getSharedPreferences("khayr_fund_cache", 0)
    }

    var selected by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf(readCachedData(prefs)) }

    var syncState by remember {
        mutableStateOf(
            if (prefs.contains("payload")) "Offline data loaded"
            else "Connecting to Google Sheets…"
        )
    }

    var lastSync by remember {
        mutableStateOf(
            prefs.getString("last_sync", "Not synced yet") ?: "Not synced yet"
        )
    }

    var locked by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var darkMode by remember {
        mutableStateOf(prefs.getBoolean("dark_mode", false))
    }

    LaunchedEffect(Unit) {
        while (true) {
            loading = true
            try {
                val fresh = withContext(Dispatchers.IO) {
                    fetchFundData()
                }

                data = fresh
                lastSync = fresh.updatedAt
                syncState = "Synced successfully"

                prefs.edit()
                    .putString("payload", encodeFundData(fresh))
                    .putString("last_sync", fresh.updatedAt)
                    .apply()

            } catch (_: Exception) {
                syncState =
                    if (prefs.contains("payload"))
                        "Sync failed · showing saved data"
                    else
                        "Connection failed · no saved data yet"
            } finally {
                loading = false
            }

            delay(60_000)
        }
    }

    val scheme = if (darkMode) {
        darkColorScheme(
            primary = Color(0xFF54C995),
            background = Color(0xFF101713),
            surface = Color(0xFF1B2520),
            onSurface = Color(0xFFEAF4EE)
        )
    } else {
        lightColorScheme(
            primary = Green,
            background = Canvas,
            surface = White,
            onSurface = Ink
        )
    }

    MaterialTheme(colorScheme = scheme) {
        if (locked) {
            LockScreen(onUnlock = {
                val executor = ContextCompat.getMainExecutor(activity)

                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(
                            result: BiometricPrompt.AuthenticationResult
                        ) {
                            locked = false
                        }
                    }
                )

                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Unlock Khayr Ummah")
                    .setSubtitle("Use fingerprint or device screen lock")
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                    .build()

                prompt.authenticate(info)
            })
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected == 0,
                            { selected = 0 },
                            icon = { Icon(Icons.Rounded.Home, null) },
                            label = { Text("Home") }
                        )

                        NavigationBarItem(
                            selected == 1,
                            { selected = 1 },
                            icon = { Icon(Icons.Rounded.InsertChart, null) },
                            label = { Text("Reports") }
                        )

                        NavigationBarItem(
                            selected == 2,
                            { selected = 2 },
                            icon = { Icon(Icons.Rounded.Info, null) },
                            label = { Text("About") }
                        )
                    }
                }
            ) { padding ->

                AnimatedVisibility(
                    true,
                    enter = fadeIn() + slideInVertically { it / 24 }
                ) {
                    when (selected) {
                        0 -> HomeScreen(
                            Modifier.padding(padding),
                            data,
                            syncState,
                            lastSync,
                            loading,
                            { locked = true },
                            {
                                darkMode = !darkMode
                                prefs.edit()
                                    .putBoolean("dark_mode", darkMode)
                                    .apply()
                            }
                        )

                        1 -> ReportsScreen(
                            Modifier.padding(padding),
                            data
                        ) {
                            sharePdfReport(activity, data)
                        }

                        else -> AboutScreen(
                            Modifier.padding(padding),
                            data,
                            { locked = true },
                            {
                                darkMode = !darkMode
                                prefs.edit()
                                    .putBoolean("dark_mode", darkMode)
                                    .apply()
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun fetchFundData(): FundData {
    val connection =
        (URL(BuildConfig.SHEETS_API_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
        }

    try {
        val body = connection.inputStream.bufferedReader().use {
            it.readText()
        }

        val json = JSONObject(body)

        if (!json.optBoolean("ok", false)) {
            error(json.optString("error", "API returned an error"))
        }

        val monthsJson = json.optJSONArray("monthly")

        val months = buildList {
            if (monthsJson != null) {
                for (i in 0 until monthsJson.length()) {
                    val m = monthsJson.getJSONObject(i)

                    add(
                        MonthData(
                            m.optString("month"),
                            m.optDouble("collection"),
                            m.optDouble("expense")
                        )
                    )
                }
            }
        }

        return FundData(
            json.optDouble("totalCollection"),
            json.optDouble("totalExpense"),
            months,
            json.optString("updatedAt", "Just now"),
            json.optString("currency", "BDT"),
            json.optString("adImageUrl"),
            json.optString("adClickUrl"),
            json.optString("aboutText"),
            json.optString("contactUrl")
        )

    } finally {
        connection.disconnect()
    }
}

private fun encodeFundData(d: FundData): String =
    JSONObject().apply {
        put("totalCollection", d.totalCollection)
        put("totalExpense", d.totalExpense)
        put("updatedAt", d.updatedAt)
        put("currency", d.currency)
        put("adImageUrl", d.adImageUrl)
        put("adClickUrl", d.adClickUrl)
        put("aboutText", d.aboutText)
        put("contactUrl", d.contactUrl)

        val arr = org.json.JSONArray()

        d.monthly.forEach { m ->
            arr.put(
                JSONObject()
                    .put("month", m.month)
                    .put("collection", m.collection)
                    .put("expense", m.expense)
            )
        }

        put("monthly", arr)
    }.toString()

private fun readCachedData(
    prefs: android.content.SharedPreferences
): FundData {
    val raw = prefs.getString("payload", null) ?: return FundData()

    return try {
        val j = JSONObject(raw)
        val a = j.optJSONArray("monthly")

        val months = buildList {
            if (a != null) {
                for (i in 0 until a.length()) {
                    val m = a.getJSONObject(i)

                    add(
                        MonthData(
                            m.optString("month"),
                            m.optDouble("collection"),
                            m.optDouble("expense")
                        )
                    )
                }
            }
        }

        FundData(
            j.optDouble("totalCollection"),
            j.optDouble("totalExpense"),
            months,
            j.optString("updatedAt"),
            j.optString("currency", "BDT"),
            j.optString("adImageUrl"),
            j.optString("adClickUrl"),
            j.optString("aboutText"),
            j.optString("contactUrl")
        )

    } catch (_: Exception) {
        FundData()
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    data: FundData,
    syncState: String,
    lastSync: String,
    loading: Boolean,
    onLock: () -> Unit,
    onTheme: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "KHAYR UMMAH",
                        color = Green,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    Text(
                        "Fund Overview",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        data.aboutText,
                        color = Muted,
                        fontSize = 12.sp
                    )
                }

                IconButton(onClick = onTheme) {
                    Icon(Icons.Rounded.DarkMode, "Toggle dark mode", tint = Green)
                }

                IconButton(onClick = onLock) {
                    Icon(Icons.Rounded.Fingerprint, "App lock", tint = Green)
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Green,
                shadowElevation = 4.dp
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Text(
                        "CURRENT BALANCE",
                        color = White.copy(alpha = .78f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        money(data.balance),
                        color = White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Available fund balance",
                        color = White.copy(alpha = .75f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    "TOTAL COLLECTION",
                    money(data.totalCollection),
                    Icons.Rounded.TrendingUp,
                    Modifier.weight(1f)
                )

                MetricCard(
                    "TOTAL EXPENSE",
                    money(data.totalExpense),
                    Icons.Rounded.TrendingDown,
                    Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                "Monthly summary",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (data.monthly.isEmpty()) {
            item {
                EmptyCard(
                    "Verified monthly totals will appear here when transactions are added."
                )
            }
        } else {
            items(data.monthly.size) { i ->
                val m = data.monthly[i]

                MonthRow(
                    m.month,
                    money(m.collection),
                    money(m.expense),
                    money(m.balance)
                )
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.Rounded.CloudSync,
                            tint = Green,
                            contentDescription = null
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Column {
                        Text(
                            syncState,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            "Last updated: $lastSync · Auto-check every 60 sec",
                            color = Muted,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        if (data.adImageUrl.startsWith("https://")) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (
                                data.adClickUrl.startsWith("https://") ||
                                data.adClickUrl.startsWith("http://")
                            ) {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(data.adClickUrl)
                                    )
                                )
                            }
                        }
                ) {
                    Column {
                        AsyncImage(
                            model = data.adImageUrl,
                            contentDescription = "Khayr Ummah advertisement",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 100.dp, max = 190.dp)
                        )

                        Text(
                            "Sponsored · Khayr Ummah",
                            Modifier.padding(12.dp),
                            color = Muted,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier
) {
    Surface(
        modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(19.dp),
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(15.dp)) {
            Icon(icon, null, tint = Green, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(10.dp))

            Text(
                title,
                color = Muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                amount,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MonthRow(
    month: String,
    collection: String,
    expense: String,
    balance: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    month,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )

                Text(
                    "Collection  $collection",
                    color = Green,
                    fontSize = 11.sp
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "Expense  $expense",
                    color = Muted,
                    fontSize = 10.sp
                )

                Text(
                    "Balance  $balance",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EmptyCard(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            message,
            Modifier.padding(16.dp),
            color = Muted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ReportsScreen(
    modifier: Modifier,
    data: FundData,
    onShare: () -> Unit
) {
    Column(
        modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Monthly Reports",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Month-by-month fund summary",
            color = Muted
        )

        data.monthly.forEach {
            MonthRow(
                it.month,
                money(it.collection),
                money(it.expense),
                money(it.balance)
            )
        }

        if (data.monthly.isEmpty()) {
            EmptyCard(
                "Monthly reports will appear after verified transactions are added."
            )
        }

        Button(
            onClick = onShare,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.PictureAsPdf, null)
            Spacer(Modifier.width(8.dp))
            Text("Export monthly PDF")
        }
    }
}

@Composable
private fun AboutScreen(
    modifier: Modifier,
    data: FundData,
    onLock: () -> Unit,
    onTheme: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier
            .fillMaxSize()
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "About Khayr Ummah",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            data.aboutText,
            color = Green,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            "A simple and transparent view of fund collection, expenses and remaining balance.",
            color = Muted
        )

        if (data.contactUrl.isNotBlank()) {
            OutlinedButton(
                onClick = {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(data.contactUrl)
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ContactSupport, null)
                Spacer(Modifier.width(8.dp))
                Text("Contact Khayr Ummah")
            }
        }

        OutlinedButton(
            onClick = onTheme,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.DarkMode, null)
            Spacer(Modifier.width(8.dp))
            Text("Toggle dark mode")
        }

        OutlinedButton(
            onClick = onLock,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Fingerprint, null)
            Spacer(Modifier.width(8.dp))
            Text("Lock app")
        }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Rounded.Lock,
            null,
            tint = Green,
            modifier = Modifier.size(48.dp)
        )

        Spacer(Modifier.height(16.dp))

        Text(
            "Khayr Ummah is locked",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Unlock with fingerprint or device screen lock",
            color = Muted
        )

        Spacer(Modifier.height(20.dp))

        Button(onClick = onUnlock) {
            Text("Unlock")
        }
    }
}

private fun money(value: Double): String =
    "৳ " + String.format("%,.2f", value)

private fun sharePdfReport(
    activity: FragmentActivity,
    data: FundData
) {
    val document = PdfDocument()

    val pageInfo = PdfDocument.PageInfo.Builder(
        595,
        842,
        1
    ).create()

    val page = document.startPage(pageInfo)
    val canvas = page.canvas

    val paint = Paint().apply {
        color = android.graphics.Color.rgb(20, 35, 29)
        textSize = 18f
        isAntiAlias = true
    }

    canvas.drawText(
        "KHAYR UMMAH FUND REPORT",
        40f,
        55f,
        paint
    )

    paint.textSize = 12f

    var y = 95f

    listOf(
        "Total collection: ${money(data.totalCollection)}",
        "Total expense: ${money(data.totalExpense)}",
        "Remaining balance: ${money(data.balance)}",
        "Last updated: ${data.updatedAt}"
    ).forEach {
        canvas.drawText(it, 40f, y, paint)
        y += 24f
    }

    y += 18f
    paint.textSize = 14f
    paint.isFakeBoldText = true

    canvas.drawText(
        "Monthly summary",
        40f,
        y,
        paint
    )

    paint.isFakeBoldText = false
    y += 28f
    paint.textSize = 10f

    data.monthly.forEach { m ->
        if (y > 790f) return@forEach

        canvas.drawText(
            "${m.month} | Collection ${money(m.collection)} | Expense ${money(m.expense)} | Balance ${money(m.balance)}",
            40f,
            y,
            paint
        )

        y += 19f
    }

    document.finishPage(page)

    val file = File(
        activity.cacheDir,
        "Khayr-Ummah-Monthly-Report.pdf"
    )

    file.outputStream().use {
        document.writeTo(it)
    }

    document.close()

    val uri = FileProvider.getUriForFile(
        activity,
        activity.packageName + ".fileprovider",
        file
    )

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    activity.startActivity(
        Intent.createChooser(
            intent,
            "Share Khayr Ummah PDF report"
        )
    )
}
