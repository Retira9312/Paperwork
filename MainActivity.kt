package com.paperworkai.app

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val Ink = Color(0xFF18243B)
private val Blue = Color(0xFF3867E8)
private val Canvas = Color(0xFFF6F7FB)
private val Muted = Color(0xFF778198)
private val Green = Color(0xFF16856B)

 data class PaperDoc(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val kind: String,
    val summary: String,
    val actions: List<String>,
    val dueDate: String,
    val text: String,
    val created: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PaperworkApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaperworkApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("paperwork_ai", 0) }
    val scope = rememberCoroutineScope()
    var docs by remember { mutableStateOf(loadDocs(prefs)) }
    var tab by remember { mutableStateOf(0) }
    var inputText by remember { mutableStateOf("") }
    var inputTitle by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<PaperDoc?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(prefs.getString("language", "Auto") ?: "Auto") }

    fun persist(list: List<PaperDoc>) { docs = list; prefs.edit().putString("docs", JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()).apply() }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val image = InputImage.fromFilePath(context, uri)
                val result = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(image).await()
                inputText = result.text
                if (inputTitle.isBlank()) inputTitle = "Scanned document"
                showAdd = true
                if (result.text.isBlank()) Toast.makeText(context, "No text detected. Try a clearer photo.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) { Toast.makeText(context, "Could not read this image: ${e.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show() }
            finally { busy = false }
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Canvas, surface = Color.White, onBackground = Ink, onSurface = Ink)) {
        Scaffold(containerColor = Canvas, topBar = {
            TopAppBar(title = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(38.dp).background(Blue, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.AutoAwesome, null, tint = Color.White) }
                Column { Text("Paperwork AI", fontWeight = FontWeight.Bold, fontSize = 20.sp); Text("Documents, made clear", color = Muted, fontSize = 11.sp) }
            } }, actions = { IconButton(onClick = { tab = 3 }) { Icon(Icons.Default.Settings, "Settings", tint = Ink) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas))
        }, bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf("Home", "Documents", "Deadlines", "Settings").forEachIndexed { index, label ->
                    val icons = listOf(Icons.Default.Home, Icons.Default.FolderOpen, Icons.Default.Event, Icons.Default.Settings)
                    NavigationBarItem(selected = tab == index, onClick = { tab = index }, icon = { Icon(icons[index], label) }, label = { Text(label, fontSize = 10.sp) })
                }
            }
        }, floatingActionButton = { if (tab == 0 || tab == 1) FloatingActionButton(onClick = { inputTitle = ""; inputText = ""; showAdd = true }, containerColor = Blue, contentColor = Color.White) { Icon(Icons.Default.Add, "Add document") } }) { padding ->
            when (tab) {
                0 -> HomeScreen(Modifier.padding(padding), docs, onScan = { imagePicker.launch("image/*") }, onPaste = { inputTitle = ""; inputText = ""; showAdd = true }, onOpen = { selected = it }, busy = busy)
                1 -> DocumentList(Modifier.padding(padding), docs, onOpen = { selected = it }, onAdd = { showAdd = true })
                2 -> DeadlineScreen(Modifier.padding(padding), docs, onOpen = { selected = it })
                else -> SettingsScreen(Modifier.padding(padding), language, { language = it; prefs.edit().putString("language", it).apply() }, { persist(emptyList()) })
            }
        }
    }

    if (showAdd) AlertDialog(onDismissRequest = { showAdd = false }, title = { Text("Understand a document") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = inputTitle, onValueChange = { inputTitle = it }, label = { Text("Document name (optional)") }, singleLine = true)
            OutlinedTextField(value = inputText, onValueChange = { inputText = it }, label = { Text("Paste document text") }, minLines = 5, maxLines = 9)
            OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PhotoCamera, null); Spacer(Modifier.width(8.dp)); Text("Scan from photo") }
            Text("Text is analysed on your device in this MVP. No document is uploaded to a server.", fontSize = 11.sp, color = Muted)
        }
    }, confirmButton = { Button(enabled = inputText.isNotBlank(), onClick = {
        val doc = analyseDocument(inputTitle.ifBlank { guessTitle(inputText) }, inputText)
        persist(listOf(doc) + docs); showAdd = false; inputText = ""; inputTitle = ""; selected = doc
    }) { Text("Analyse") } }, dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } })

    selected?.let { doc -> DocumentDetail(doc, onClose = { selected = null }, onDelete = { persist(docs.filterNot { it.id == doc.id }); selected = null }, onSaveTitle = { title -> persist(docs.map { if (it.id == doc.id) it.copy(title = title) else it }); selected = doc.copy(title = title) }) }
}

@Composable
private fun HomeScreen(modifier: Modifier, docs: List<PaperDoc>, onScan: () -> Unit, onPaste: () -> Unit, onOpen: (PaperDoc) -> Unit, busy: Boolean) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Text("Your paperwork,", fontSize = 29.sp, fontWeight = FontWeight.Bold, color = Ink); Text("without the headache.", fontSize = 29.sp, fontWeight = FontWeight.Bold, color = Blue); Text("Turn confusing letters into clear next steps.", color = Muted) } }
        item { Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Ink)) { Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF9BB4FF)); Spacer(Modifier.width(8.dp)); Text("START HERE", color = Color(0xFFBFCBEB), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            Text("What does this letter actually mean?", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("Scan a page or paste the text. Get a plain-language summary and an action checklist.", color = Color(0xFFD4DCEE))
            Button(onClick = onScan, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ink), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.CameraAlt, null); Spacer(Modifier.width(8.dp)); Text(if (busy) "Reading image…" else "Scan a document") }
            OutlinedButton(onClick = onPaste, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF59657C)), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.ContentPaste, null); Spacer(Modifier.width(8.dp)); Text("Paste text instead") }
        } } }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Documents", docs.size.toString(), Icons.Default.Description, Modifier.weight(1f))
            MetricCard("Deadlines", docs.count { it.dueDate.isNotBlank() }.toString(), Icons.Default.Event, Modifier.weight(1f))
        } }
        item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text("Recent documents", fontWeight = FontWeight.Bold, fontSize = 18.sp); Spacer(Modifier.weight(1f)); Text("${docs.size} total", color = Muted, fontSize = 12.sp) } }
        if (docs.isEmpty()) item { EmptyState("Your documents will appear here", "Scan a letter to see a summary, key dates and suggested next steps.", Icons.Default.FolderOpen) }
        items(docs.take(3), key = { it.id }) { DocRow(it, { onOpen(it) }) }
        item { Text("Privacy-first MVP · Local analysis · No account required", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp)) }
    }
}

@Composable
private fun MetricCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Icon(icon, null, tint = Blue); Text(value, fontSize = 25.sp, fontWeight = FontWeight.Bold); Text(label, color = Muted, fontSize = 12.sp) } }
}

@Composable
private fun DocumentList(modifier: Modifier, docs: List<PaperDoc>, onOpen: (PaperDoc) -> Unit, onAdd: () -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Your documents", fontSize = 27.sp, fontWeight = FontWeight.Bold); Text("Saved on this device", color = Muted) }
        item { Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Add a document") } }
        if (docs.isEmpty()) item { EmptyState("No documents yet", "Your analysed letters will be saved here.", Icons.Default.Description) }
        items(docs, key = { it.id }) { DocRow(it, { onOpen(it) }) }
    }
}

@Composable
private fun DeadlineScreen(modifier: Modifier, docs: List<PaperDoc>, onOpen: (PaperDoc) -> Unit) {
    val withDates = docs.filter { it.dueDate.isNotBlank() }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Important dates", fontSize = 27.sp, fontWeight = FontWeight.Bold); Text("Dates detected in your documents", color = Muted) }
        item { Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE9F0FF)), shape = RoundedCornerShape(18.dp)) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.EventAvailable, null, tint = Blue, modifier = Modifier.size(32.dp)); Spacer(Modifier.width(12.dp)); Column { Text("Don't miss a deadline", fontWeight = FontWeight.Bold); Text("Always verify dates against the original letter.", color = Muted, fontSize = 12.sp) } } } }
        if (withDates.isEmpty()) item { EmptyState("No dates found yet", "When a document contains a recognisable date, it will appear here for you to verify.", Icons.Default.Event) }
        items(withDates, key = { it.id }) { DocRow(it, { onOpen(it) }) }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier, language: String, onLanguage: (String) -> Unit, onClear: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Language preference", fontWeight = FontWeight.Bold)
            Text("Used as a preference for future AI features. Current MVP summaries are rule-based.", color = Muted, fontSize = 12.sp)
            listOf("Auto", "English", "Suomi", "Svenska", "Русский").forEach { value -> Row(Modifier.fillMaxWidth().clickable { onLanguage(value) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text(value, modifier = Modifier.weight(1f)); RadioButton(selected = language == value, onClick = { onLanguage(value) }) } }
        } }
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Privacy", fontWeight = FontWeight.Bold); Text("Documents and history are stored locally on this device. OCR runs on-device. No account or cloud upload is used in this MVP.", color = Muted); Text("This app provides general explanations, not legal, tax or financial advice.", color = Muted) } }
        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB42318))) { Icon(Icons.Default.DeleteForever, null); Spacer(Modifier.width(8.dp)); Text("Delete all local documents") }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Delete all documents?") }, text = { Text("This action cannot be undone.") }, confirmButton = { TextButton(onClick = { onClear(); confirm = false }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}

@Composable
private fun DocRow(doc: PaperDoc, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).background(Color(0xFFEAF0FF), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(iconFor(doc.kind), null, tint = Blue) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { Text(doc.title, fontWeight = FontWeight.SemiBold, maxLines = 1); Text(doc.kind, color = Blue, fontSize = 11.sp); Text(doc.summary, color = Muted, fontSize = 12.sp, maxLines = 2) }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun EmptyState(title: String, message: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { Icon(icon, null, tint = Blue, modifier = Modifier.size(34.dp)); Text(title, fontWeight = FontWeight.Bold); Text(message, color = Muted, fontSize = 13.sp) } }
}

@Composable
private fun DocumentDetail(doc: PaperDoc, onClose: () -> Unit, onDelete: () -> Unit, onSaveTitle: (String) -> Unit) {
    var title by remember(doc.id) { mutableStateOf(doc.title) }
    AlertDialog(onDismissRequest = onClose, title = { Text("Document summary") }, text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.heightIn(max = 520.dp)) {
            item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document title") }, singleLine = true) }
            item { Label("DOCUMENT TYPE"); Text(doc.kind, color = Blue, fontWeight = FontWeight.Bold) }
            item { Label("IN PLAIN LANGUAGE"); Text(doc.summary) }
            item { Label("SUGGESTED NEXT STEPS") }
            items(doc.actions) { action -> Row(verticalAlignment = Alignment.Top) { Icon(Icons.Default.CheckCircleOutline, null, tint = Green, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(action) } }
            if (doc.dueDate.isNotBlank()) item { Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D9)), shape = RoundedCornerShape(12.dp)) { Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Event, null, tint = Color(0xFF9A6700)); Spacer(Modifier.width(8.dp)); Column { Text("Possible date detected", fontWeight = FontWeight.Bold); Text(doc.dueDate); Text("Verify this date in the original document.", fontSize = 11.sp) } } } }
            item { Label("EXTRACTED TEXT") ; Text(doc.text, fontSize = 12.sp, color = Muted) }
            item { Text("Generated by local rules, not an AI model. Check the original document before acting.", fontSize = 11.sp, color = Muted) }
        }
    }, confirmButton = { TextButton(onClick = { onSaveTitle(title); onClose() }) { Text("Save title") } }, dismissButton = { Row { TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFB42318))) { Text("Delete") }; TextButton(onClick = onClose) { Text("Close") } } })
}

@Composable private fun Label(text: String) { Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Muted, letterSpacing = 1.sp) }
private fun iconFor(kind: String) = when { kind.contains("invoice", true) || kind.contains("bill", true) -> Icons.Default.ReceiptLong; kind.contains("contract", true) -> Icons.Default.Gavel; kind.contains("appointment", true) -> Icons.Default.Event; else -> Icons.Default.Description }

private fun analyseDocument(title: String, text: String): PaperDoc {
    val lower = text.lowercase(Locale.ROOT)
    val kind = when {
        listOf("invoice", "amount due", "payment due", "lasku", "faktura", "eräpäivä", "total due").any { it in lower } -> "Invoice / bill"
        listOf("contract", "agreement", "lease", "sopimus", "avtal", "terms and conditions").any { it in lower } -> "Contract / agreement"
        listOf("appointment", "meeting", "vastaanotto", "appointment date", "bokad tid").any { it in lower } -> "Appointment"
        listOf("decision", "application", "hakemus", "päätös", "beslut", "notice", "official").any { it in lower } -> "Official letter"
        else -> "General document"
    }
    val actions = mutableListOf<String>()
    if (listOf("due", "eräpäivä", "deadline", "by ", "within", "viimeistään", "senast").any { it in lower }) actions += "Check the stated deadline and add it to your calendar."
    if (listOf("pay", "payment", "invoice", "lasku", "faktura", "amount due", "iban", "bank account").any { it in lower }) actions += "Verify the amount, recipient and payment details before paying."
    if (listOf("sign", "signature", "allekirjoit", "underteckna").any { it in lower }) actions += "Check all terms before signing; ask for clarification if anything is unclear."
    if (listOf("reply", "respond", "contact", "vastaa", "kontakta", "appeal", "valitus").any { it in lower }) actions += "Check whether a reply or appeal is required and how it must be submitted."
    if (actions.isEmpty()) actions += "Identify the sender and why this document was sent." 
    actions += "Keep the original document and verify important details with the sender."
    val dateRegex = Regex("\\b(?:0?[1-9]|[12][0-9]|3[01])[./-](?:0?[1-9]|1[0-2])[./-](?:20)?[0-9]{2}\\b|\\b(?:20)?[0-9]{2}[./-](?:0?[1-9]|1[0-2])[./-](?:0?[1-9]|[12][0-9]|3[01])\\b")
    val date = dateRegex.find(text)?.value ?: ""
    val summary = when (kind) {
        "Invoice / bill" -> "This looks like a bill or payment request. Check the amount, payee and due date before taking action."
        "Contract / agreement" -> "This appears to contain terms or an agreement. Review obligations, dates, fees and cancellation conditions before signing."
        "Appointment" -> "This looks like an appointment notice. Confirm the date, time, location and any preparation instructions."
        "Official letter" -> "This appears to be an official notice. Look for required actions, response deadlines and contact details."
        else -> "A document was saved for review. Check the sender, purpose, key dates and any requested action."
    }
    return PaperDoc(title = title.take(90), kind = kind, summary = summary, actions = actions.distinct().take(5), dueDate = date, text = text.take(12000))
}
private fun guessTitle(text: String): String = text.lineSequence().map { it.trim() }.firstOrNull { it.length > 3 }?.take(50) ?: "Untitled document"
private fun PaperDoc.toJson() = JSONObject().put("id", id).put("title", title).put("kind", kind).put("summary", summary).put("actions", JSONArray(actions)).put("dueDate", dueDate).put("text", text).put("created", created)
private fun loadDocs(prefs: android.content.SharedPreferences): List<PaperDoc> = try {
    val arr = JSONArray(prefs.getString("docs", "[]"))
    (0 until arr.length()).map { i -> val o = arr.getJSONObject(i); PaperDoc(o.optString("id", UUID.randomUUID().toString()), o.optString("title", "Document"), o.optString("kind", "General document"), o.optString("summary", ""), o.optJSONArray("actions")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(), o.optString("dueDate", ""), o.optString("text", ""), o.optLong("created", System.currentTimeMillis())) }.sortedByDescending { it.created }
} catch (_: Exception) { emptyList() }
