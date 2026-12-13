package ir.autobuy.mofid

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField
import java.util.Locale
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AutoBuyApp() }
    }
}

private val displayTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss.SSS", Locale.US)

private val inputTimeFormatter: DateTimeFormatter = DateTimeFormatterBuilder()
    .appendPattern("HH:mm:ss")
    .optionalStart()
    .appendFraction(ChronoField.NANO_OF_SECOND, 1, 3, true)
    .optionalEnd()
    .toFormatter(Locale.US)

private fun parseTargetTime(value: String): LocalTime? = try {
    LocalTime.parse(value.trim(), inputTimeFormatter)
} catch (_: Exception) {
    null
}

private fun formatSignedMillis(value: Long): String {
    val sign = if (value > 0) "+" else if (value < 0) "−" else ""
    return "$sign${abs(value)} ms"
}

@Composable
fun AutoBuyApp() {
    var symbol by remember { mutableStateOf("آب") }
    var quantityText by remember { mutableStateOf("10000") }
    var priceText by remember { mutableStateOf("10000") }
    var targetText by remember { mutableStateOf("08:44:59.000") }
    var status by remember { mutableStateOf("آماده؛ هنوز شبیه‌سازی اجرا نشده است.") }
    var scheduled by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var targetShown by remember { mutableStateOf("—") }
    var actualShown by remember { mutableStateOf("—") }
    var differenceShown by remember { mutableStateOf("—") }
    var orderValueShown by remember { mutableStateOf("—") }
    val logs = remember { mutableStateListOf<String>() }
    val handler = remember { Handler(Looper.getMainLooper()) }
    var pendingRunnable by remember { mutableStateOf<Runnable?>(null) }

    fun addLog(message: String) {
        val stamp = LocalDateTime.now().format(displayTimeFormatter)
        logs.add(0, "$stamp  |  $message")
        while (logs.size > 20) logs.removeAt(logs.lastIndex)
    }

    fun cancelSchedule() {
        pendingRunnable?.let(handler::removeCallbacks)
        pendingRunnable = null
        scheduled = false
        status = "زمان‌بندی لغو شد."
        addLog("زمان‌بندی لغو شد")
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingRunnable?.let(handler::removeCallbacks)
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "AutoBuy مفید — نسخه ۰٫۲",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "این نسخه فقط زمان‌بندی و شبیه‌سازی را آزمایش می‌کند؛ هیچ ارتباطی با کارگزاری برقرار نمی‌کند و هیچ سفارشی ارسال نمی‌شود.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("مشخصات آزمایشی", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = symbol,
                            onValueChange = { symbol = it },
                            label = { Text("نماد") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !scheduled
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = quantityText,
                                onValueChange = { quantityText = it.filter(Char::isDigit) },
                                label = { Text("تعداد") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                enabled = !scheduled
                            )
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it.filter(Char::isDigit) },
                                label = { Text("قیمت") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                enabled = !scheduled
                            )
                        }
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { targetText = it },
                            label = { Text("زمان هدف (HH:mm:ss یا HH:mm:ss.SSS)") },
                            supportingText = { Text("مثال: 08:44:59.250 — بر اساس ساعت محلی گوشی") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !scheduled
                        )
                        val quantity = quantityText.toLongOrNull() ?: 0L
                        val price = priceText.toLongOrNull() ?: 0L
                        val total = if (quantity > 0L && price > 0L && quantity <= Long.MAX_VALUE / price) {
                            quantity * price
                        } else 0L
                        Text("ارزش محاسباتی: ${if (total > 0L) String.format(Locale.US, "%,d", total) else "—"}")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val parsedTime = parseTargetTime(targetText)
                            val qty = quantityText.toLongOrNull() ?: 0L
                            val price = priceText.toLongOrNull() ?: 0L
                            if (symbol.isBlank() || qty <= 0L || price <= 0L) {
                                status = "نماد، تعداد و قیمت را بررسی کنید."
                                addLog("خطا: اطلاعات آزمایشی نامعتبر است")
                            } else if (qty > Long.MAX_VALUE / price) {
                                status = "خطا: حاصل‌ضرب تعداد و قیمت بیش از ظرفیت عددی است."
                                addLog("خطا: سرریز محاسبه ارزش سفارش")
                            } else if (parsedTime == null) {
                                status = "قالب زمان معتبر نیست؛ نمونه: 08:44:59.250"
                                addLog("خطا: قالب زمان نامعتبر")
                            } else {
                                val now = LocalDateTime.now()
                                val target = LocalDateTime.of(LocalDate.now(), parsedTime)
                                val delayMillis = java.time.Duration.between(now, target).toMillis()
                                if (delayMillis <= 0L) {
                                    status = "زمان هدف باید از ساعت فعلی گوشی جلوتر باشد."
                                    addLog("خطا: زمان هدف گذشته است")
                                } else {
                                    pendingRunnable?.let(handler::removeCallbacks)
                                    completed = false
                                    scheduled = true
                                    targetShown = target.format(displayTimeFormatter)
                                    actualShown = "—"
                                    differenceShown = "—"
                                    orderValueShown = String.format(Locale.US, "%,d", qty * price)
                                    status = "زمان‌بندی شد؛ برنامه باید باز و صفحه روشن بماند."
                                    addLog("زمان‌بندی شبیه‌سازی برای ${targetShown}")
                                    val task = Runnable {
                                        val actual = LocalDateTime.now()
                                        val difference = java.time.Duration.between(target, actual).toMillis()
                                        actualShown = actual.format(displayTimeFormatter)
                                        differenceShown = formatSignedMillis(difference)
                                        scheduled = false
                                        completed = true
                                        pendingRunnable = null
                                        status = "شبیه‌سازی اجرا شد؛ هیچ سفارشی ارسال نشد."
                                        addLog("اجرای شبیه‌سازی؛ اختلاف با هدف: ${formatSignedMillis(difference)}")
                                    }
                                    pendingRunnable = task
                                    handler.postDelayed(task, delayMillis)
                                }
                            }
                        },
                        enabled = !scheduled,
                        modifier = Modifier.weight(1f)
                    ) { Text("زمان‌بندی شبیه‌سازی") }
                    OutlinedButton(
                        onClick = { cancelSchedule() },
                        enabled = scheduled,
                        modifier = Modifier.weight(1f)
                    ) { Text("لغو زمان‌بندی") }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("گزارش اجرا", style = MaterialTheme.typography.titleMedium)
                        ReportRow("وضعیت", status)
                        ReportRow("زمان هدف", targetShown)
                        ReportRow("زمان واقعی اجرا", actualShown)
                        ReportRow("اختلاف زمانی", differenceShown)
                        ReportRow("ارزش محاسباتی", orderValueShown)
                        if (completed) {
                            Text("اختلاف مثبت یعنی اجرا پس از زمان هدف و اختلاف منفی یعنی اجرا پیش از زمان هدف.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("رویدادهای اخیر", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = {
                                logs.clear()
                                addLog("گزارش پاک شد")
                            }) { Text("پاک‌کردن") }
                        }
                        if (logs.isEmpty()) {
                            Text("هنوز رویدادی ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            logs.forEach { entry ->
                                Text(entry, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.9f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.5f))
    }
}
