package com.example.vesilaskut

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.vesilaskut.ui.theme.VesilaskutTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Screen {
    Home,
    MeterEntry,
    EstimateBill,
    SettlementBill
}

data class MeterReadings(
    val date: String,
    val mainA: Double,
    val b: Double,
    val c: Double,
    val d: Double
)

data class Consumption(
    val a: Double,
    val b: Double,
    val c: Double,
    val d: Double,
    val total: Double
)

data class SettlementInputs(
    val baseWater: Double,
    val baseWasteWater: Double,
    val adjustmentWater: Double,
    val estimatedBilledWater: Double,
    val adjustmentWasteWater: Double,
    val estimatedBilledWasteWater: Double,
    val estimateWater: Double,
    val estimateWasteWater: Double
)

data class SettlementResult(
    val equalShareTotal: Double,
    val equalPerHouse: Double,
    val consumptionShareTotal: Double,
    val invoiceTotal: Double,
    val consumption: Consumption,
    val houseA: Double,
    val houseB: Double,
    val houseC: Double,
    val houseD: Double
)

private const val PREFS = "vesilasku_prefs"
private const val KEY_READINGS = "meter_readings"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VesilaskutTheme {
                WaterBillApp()
            }
        }
    }
}

@Composable
fun WaterBillApp() {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(Screen.Home) }
    var readings by remember { mutableStateOf(loadMeterReadings(context)) }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Vesilasku", style = MaterialTheme.typography.headlineSmall)

            when (screen) {
                Screen.Home -> HomeScreen(
                    onMeterEntry = { screen = Screen.MeterEntry },
                    onEstimateBill = { screen = Screen.EstimateBill },
                    onSettlementBill = { screen = Screen.SettlementBill },
                    readings = readings
                )

                Screen.MeterEntry -> MeterEntryScreen(
                    onBack = { screen = Screen.Home },
                    onSaved = { updated ->
                        readings = updated
                        saveMeterReadings(context, updated)
                    },
                    readings = readings
                )

                Screen.EstimateBill -> EstimateBillScreen(onBack = { screen = Screen.Home })

                Screen.SettlementBill -> SettlementBillScreen(
                    onBack = { screen = Screen.Home },
                    readings = readings
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    onMeterEntry: () -> Unit,
    onEstimateBill: () -> Unit,
    onSettlementBill: () -> Unit,
    readings: List<MeterReadings>
) {
    Button(onClick = onMeterEntry, modifier = Modifier.fillMaxWidth()) {
        Text("Syota vesimittarilukemat")
    }
    Button(onClick = onEstimateBill, modifier = Modifier.fillMaxWidth()) {
        Text("Arviolasku")
    }
    Button(onClick = onSettlementBill, modifier = Modifier.fillMaxWidth()) {
        Text("Tasauslasku")
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Viimeisimmat lukemat", style = MaterialTheme.typography.titleMedium)
            val latest = readings.takeLast(2).reversed()
            if (latest.isEmpty()) {
                Text("Ei tallennettuja lukemia")
            } else {
                latest.forEach { r ->
                    Text("${r.date}: A ${formatM3(r.mainA)}, B ${formatM3(r.b)}, C ${formatM3(r.c)}, D ${formatM3(r.d)}")
                }
            }
        }
    }
}

@Composable
fun MeterEntryScreen(
    onBack: () -> Unit,
    onSaved: (List<MeterReadings>) -> Unit,
    readings: List<MeterReadings>
) {
    var date by remember { mutableStateOf(todayIsoDate()) }
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    var c by remember { mutableStateOf("") }
    var d by remember { mutableStateOf("") }

    Text("Syota vesimittarilukemat", style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(
        value = date,
        onValueChange = { date = sanitizeDateInput(it) },
        label = { Text("Paivamaara (yyyy-MM-dd)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    MeterRow(a = a, b = b, c = c, d = d, onA = { a = it }, onB = { b = it }, onC = { c = it }, onD = { d = it })

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onBack) { Text("Takaisin") }
        Button(onClick = {
            val reading = MeterReadings(
                date = date,
                mainA = a.toDoubleOrNull() ?: return@Button,
                b = b.toDoubleOrNull() ?: return@Button,
                c = c.toDoubleOrNull() ?: return@Button,
                d = d.toDoubleOrNull() ?: return@Button
            )
            onSaved((readings + reading).sortedBy { it.date })
            onBack()
        }) { Text("Tallenna") }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Tallennetut lukemat", style = MaterialTheme.typography.titleMedium)
            if (readings.isEmpty()) {
                Text("Ei lukemia")
            } else {
                readings.sortedByDescending { it.date }.forEach {
                    Text("${it.date}: A ${it.mainA}, B ${it.b}, C ${it.c}, D ${it.d}")
                }
            }
        }
    }
}

@Composable
fun EstimateBillScreen(onBack: () -> Unit) {
    var total by remember { mutableStateOf("") }
    val value = total.toDoubleOrNull()
    val perHouse = value?.div(4.0)

    Text("Arviolasku", style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(
        value = total,
        onValueChange = { total = sanitizeDecimalInput(it) },
        label = { Text("Laskun kokonaissumma (EUR)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    if (perHouse != null) {
        Text("A: ${formatEur(perHouse)}")
        Text("B: ${formatEur(perHouse)}")
        Text("C: ${formatEur(perHouse)}")
        Text("D: ${formatEur(perHouse)}")
    }

    Button(onClick = onBack) { Text("Takaisin") }
}

@Composable
fun SettlementBillScreen(onBack: () -> Unit, readings: List<MeterReadings>) {
    var baseWater by remember { mutableStateOf("") }
    var baseWaste by remember { mutableStateOf("") }
    var adjustmentWater by remember { mutableStateOf("") }
    var estimatedBilledWater by remember { mutableStateOf("") }
    var adjustmentWaste by remember { mutableStateOf("") }
    var estimatedBilledWaste by remember { mutableStateOf("") }
    var estimateWater by remember { mutableStateOf("") }
    var estimateWaste by remember { mutableStateOf("") }

    Text("Tasauslasku", style = MaterialTheme.typography.titleLarge)

    MoneyField("Perusmaksu vesi", baseWater) { baseWater = it }
    MoneyField("Perusmaksu jatevesi", baseWaste) { baseWaste = it }
    MoneyField("Tasausmaksu vesi", adjustmentWater) { adjustmentWater = it }
    MoneyField("Arviolaskuilla laskutettu vesi", estimatedBilledWater) { estimatedBilledWater = it }
    MoneyField("Tasausmaksu jatevesi", adjustmentWaste) { adjustmentWaste = it }
    MoneyField("Arviolaskuilla laskutettu jatevesi", estimatedBilledWaste) { estimatedBilledWaste = it }
    MoneyField("Arviomaksu vesi", estimateWater) { estimateWater = it }
    MoneyField("Arviomaksu jatevesi", estimateWaste) { estimateWaste = it }

    val enoughReadings = readings.size >= 2
    val result = if (enoughReadings) {
        val lastTwo = readings.sortedBy { it.date }.takeLast(2)
        val first = lastTwo[0]
        val second = lastTwo[1]

        val inputValid = listOf(
            baseWater, baseWaste, adjustmentWater, estimatedBilledWater,
            adjustmentWaste, estimatedBilledWaste, estimateWater, estimateWaste
        ).all { it.toDoubleOrNull() != null }

        if (inputValid) {
            calculateSettlement(
                previous = first,
                current = second,
                inputs = SettlementInputs(
                    baseWater = baseWater.toDouble(),
                    baseWasteWater = baseWaste.toDouble(),
                    adjustmentWater = adjustmentWater.toDouble(),
                    estimatedBilledWater = estimatedBilledWater.toDouble(),
                    adjustmentWasteWater = adjustmentWaste.toDouble(),
                    estimatedBilledWasteWater = estimatedBilledWaste.toDouble(),
                    estimateWater = estimateWater.toDouble(),
                    estimateWasteWater = estimateWaste.toDouble()
                )
            )
        } else {
            null
        }
    } else {
        null
    }

    if (!enoughReadings) {
        Text("Syota ensin vahintaan kaksi vesimittarilukemaa")
    } else {
        val lastTwo = readings.sortedBy { it.date }.takeLast(2)
        Text("Laskenta valista ${lastTwo[0].date} - ${lastTwo[1].date}")
    }

    if (result != null) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Kulutus yhteensa: ${formatM3(result.consumption.total)}")
                Text("Tasan jaettava yhteensa: ${formatEur(result.equalShareTotal)}")
                Text("Tasan per talous: ${formatEur(result.equalPerHouse)}")
                Text("Kulutusperusteinen yhteensa: ${formatEur(result.consumptionShareTotal)}")
                Text("Laskun kokonaissumma: ${formatEur(result.invoiceTotal)}")
                Text("A: kulutus ${formatM3(result.consumption.a)}, maksettava ${formatEur(result.houseA)}")
                Text("B: kulutus ${formatM3(result.consumption.b)}, maksettava ${formatEur(result.houseB)}")
                Text("C: kulutus ${formatM3(result.consumption.c)}, maksettava ${formatEur(result.houseC)}")
                Text("D: kulutus ${formatM3(result.consumption.d)}, maksettava ${formatEur(result.houseD)}")
            }
        }
    }

    Button(onClick = onBack) { Text("Takaisin") }
}

@Composable
fun MoneyField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(sanitizeDecimalInput(it)) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun MeterRow(
    a: String,
    b: String,
    c: String,
    d: String,
    onA: (String) -> Unit,
    onB: (String) -> Unit,
    onC: (String) -> Unit,
    onD: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MeterInput("A (paamittari)", a, onA, Modifier.weight(1f))
            MeterInput("B", b, onB, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MeterInput("C", c, onC, Modifier.weight(1f))
            MeterInput("D", d, onD, Modifier.weight(1f))
        }
    }
}

@Composable
fun MeterInput(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(sanitizeDecimalInput(it)) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier
    )
}

fun calculateConsumption(previous: MeterReadings, current: MeterReadings): Consumption {
    val total = current.mainA - previous.mainA
    val b = current.b - previous.b
    val c = current.c - previous.c
    val d = current.d - previous.d
    val a = total - b - c - d
    return Consumption(a = a, b = b, c = c, d = d, total = total)
}

fun calculateSettlement(previous: MeterReadings, current: MeterReadings, inputs: SettlementInputs): SettlementResult {
    val consumption = calculateConsumption(previous, current)

    val equalShareTotal =
        inputs.baseWater +
            inputs.baseWasteWater +
            inputs.estimateWater +
            inputs.estimateWasteWater -
            inputs.estimatedBilledWater -
            inputs.estimatedBilledWasteWater

    val consumptionShareTotal = inputs.adjustmentWater + inputs.adjustmentWasteWater
    val equalPerHouse = equalShareTotal / 4.0
    val invoiceTotal = equalShareTotal + consumptionShareTotal

    if (consumption.total <= 0.0) {
        return SettlementResult(
            equalShareTotal = equalShareTotal,
            equalPerHouse = equalPerHouse,
            consumptionShareTotal = consumptionShareTotal,
            invoiceTotal = invoiceTotal,
            consumption = consumption,
            houseA = equalPerHouse,
            houseB = equalPerHouse,
            houseC = equalPerHouse,
            houseD = equalPerHouse
        )
    }

    val shareA = consumptionShareTotal * (consumption.a / consumption.total)
    val shareB = consumptionShareTotal * (consumption.b / consumption.total)
    val shareC = consumptionShareTotal * (consumption.c / consumption.total)
    val shareD = consumptionShareTotal * (consumption.d / consumption.total)

    return SettlementResult(
        equalShareTotal = equalShareTotal,
        equalPerHouse = equalPerHouse,
        consumptionShareTotal = consumptionShareTotal,
        invoiceTotal = invoiceTotal,
        consumption = consumption,
        houseA = equalPerHouse + shareA,
        houseB = equalPerHouse + shareB,
        houseC = equalPerHouse + shareC,
        houseD = equalPerHouse + shareD
    )
}

fun sanitizeDecimalInput(input: String): String {
    val normalized = input.replace(',', '.')
    val sign = if (normalized.trimStart().startsWith("-")) "-" else ""
    val body = normalized.filter { it.isDigit() || it == '.' }
    return (sign + body).let {
        val firstDot = it.indexOf('.')
        if (firstDot == -1) it else it.take(firstDot + 1) + it.drop(firstDot + 1).replace(".", "")
    }
}

fun sanitizeDateInput(input: String): String {
    return input.filter { it.isDigit() || it == '-' }.take(10)
}

fun formatEur(value: Double): String = String.format(Locale("fi", "FI"), "%.2f EUR", value)
fun formatM3(value: Double): String = String.format(Locale("fi", "FI"), "%.1f", value)

fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun loadMeterReadings(context: Context): List<MeterReadings> {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_READINGS, "") ?: ""
    if (raw.isBlank()) return emptyList()

    return raw.lines()
        .mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != 5) return@mapNotNull null
            val a = parts[1].toDoubleOrNull() ?: return@mapNotNull null
            val b = parts[2].toDoubleOrNull() ?: return@mapNotNull null
            val c = parts[3].toDoubleOrNull() ?: return@mapNotNull null
            val d = parts[4].toDoubleOrNull() ?: return@mapNotNull null
            MeterReadings(parts[0], a, b, c, d)
        }
        .sortedBy { it.date }
}

fun saveMeterReadings(context: Context, readings: List<MeterReadings>) {
    val payload = readings
        .sortedBy { it.date }
        .joinToString("\n") { "${it.date}|${it.mainA}|${it.b}|${it.c}|${it.d}" }

    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_READINGS, payload)
        .apply()
}

@Preview(showBackground = true)
@Composable
fun WaterBillPreview() {
    VesilaskutTheme {
        WaterBillApp()
    }
}
