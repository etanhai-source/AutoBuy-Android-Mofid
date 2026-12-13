package ir.autobuy.mofid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AutoBuyApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoBuyApp() {
    var symbol by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1000") }
    var price by remember { mutableStateOf("") }
    var targetTime by remember { mutableStateOf("08:44:59") }
    var status by remember { mutableStateOf("آماده شبیه‌سازی؛ هیچ سفارشی ارسال نمی‌شود.") }
    var runCount by remember { mutableIntStateOf(0) }

    val qty = quantity.toLongOrNull() ?: 0L
    val px = price.toLongOrNull() ?: 0L
    val total = qty * px

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = androidx.compose.ui.graphics.Color(0xFF145A8D),
                secondary = androidx.compose.ui.graphics.Color(0xFF477B66)
            )
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text("اتو‌بای مفید", fontWeight = FontWeight.Bold)
                                Text("نسخه آزمایشی ۰٫۱", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    )
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("حالت شبیه‌سازی", fontWeight = FontWeight.Bold)
                            Text("این نسخه به حساب کارگزاری متصل نیست و سفارش واقعی ثبت نمی‌کند.")
                        }
                    }

                    Text("تنظیم سفارش", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = symbol, onValueChange = { symbol = it },
                        label = { Text("نماد") }, placeholder = { Text("مثلاً آب") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    OutlinedTextField(
                        value = quantity, onValueChange = { quantity = it.filter(Char::isDigit) },
                        label = { Text("تعداد") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = price, onValueChange = { price = it.filter(Char::isDigit) },
                        label = { Text("قیمت هر سهم (ریال)") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = targetTime, onValueChange = { targetTime = it },
                        label = { Text("زمان هدف (ساعت:دقیقه:ثانیه)") },
                        supportingText = { Text("نمونه: 08:44:59") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )

                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("خلاصه سفارش", fontWeight = FontWeight.Bold)
                            SummaryRow("نماد", symbol.ifBlank { "—" })
                            SummaryRow("تعداد", qty.toString())
                            SummaryRow("قیمت", if (px > 0) "%,d".format(px) else "—")
                            Divider()
                            SummaryRow("ارزش تقریبی", if (total > 0) "%,d ریال".format(total) else "—")
                        }
                    }

                    Button(
                        onClick = {
                            val validTime = runCatching {
                                LocalTime.parse(targetTime, DateTimeFormatter.ofPattern("HH:mm:ss"))
                            }.isSuccess
                            status = when {
                                symbol.isBlank() -> "خطا: نماد را وارد کنید."
                                qty <= 0 -> "خطا: تعداد باید بیشتر از صفر باشد."
                                px <= 0 -> "خطا: قیمت باید بیشتر از صفر باشد."
                                !validTime -> "خطا: زمان را با قالب HH:mm:ss وارد کنید."
                                else -> {
                                    runCount++
                                    "شبیه‌سازی شماره $runCount ثبت شد؛ هیچ درخواستی به کارگزاری ارسال نشد."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("اجرای شبیه‌سازی") }

                    OutlinedButton(
                        onClick = {
                            symbol = ""; quantity = "1000"; price = ""; targetTime = "08:44:59"
                            status = "فرم پاک شد."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("پاک‌کردن فرم") }

                    Card {
                        Column(Modifier.padding(14.dp)) {
                            Text("وضعیت", fontWeight = FontWeight.Bold)
                            Text(status, modifier = Modifier.padding(top = 6.dp))
                        }
                    }

                    Text(
                        "توجه: زمان واردشده فعلاً فقط اعتبارسنجی می‌شود؛ زمان‌بندی واقعی، ثبت گزارش میلی‌ثانیه‌ای و اتصال مجاز به کارگزاری در مراحل بعد اضافه خواهند شد.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Start
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}
