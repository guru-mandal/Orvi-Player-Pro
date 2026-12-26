package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.utils.media.EpgStore
import kotlinx.coroutines.launch
import java.util.Date

@Composable
internal fun EpgGuideDialog(onDismiss: () -> Unit) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val programmes by EpgStore.programmes.collectAsState()
  var query by remember { mutableStateOf("") }
  var url by remember { mutableStateOf("") }
  var result by remember { mutableStateOf<String?>(null) }
  var busy by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { EpgStore.initialize(context) }
  val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) scope.launch {
      busy = true
      result = EpgStore.importFile(context, uri).fold({ "Loaded $it programmes" }, { it.message ?: "Import failed" })
      busy = false
    }
  }
  val now = System.currentTimeMillis()
  val visible = remember(programmes, query) {
    programmes.asSequence().filter { it.stopEpochMs > now && (it.channelId.contains(query, true) || it.title.contains(query, true)) }
      .sortedBy { it.startEpochMs }.take(250).toList()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("IPTV programme guide") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("XMLTV URL") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(enabled = !busy && url.isNotBlank(), onClick = {
            scope.launch {
              busy = true
              result = EpgStore.importUrl(context, url.trim()).fold({ "Loaded $it programmes" }, { it.message ?: "Import failed" })
              busy = false
            }
          }) { Text("Load URL") }
          TextButton(enabled = !busy, onClick = { picker.launch(arrayOf("*/*")) }) { Text("Import file") }
        }
        if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        result?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search channel or programme") }, singleLine = true)
        LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (visible.isEmpty()) item { Text("No programmes available. Import an XMLTV guide.") }
          items(visible) { programme ->
            Column {
              Text(programme.title, style = MaterialTheme.typography.titleSmall)
              val time = android.text.format.DateFormat.getTimeFormat(context)
              Text("${programme.channelId} · ${time.format(Date(programme.startEpochMs))} – ${time.format(Date(programme.stopEpochMs))}",
                style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
  )
}
