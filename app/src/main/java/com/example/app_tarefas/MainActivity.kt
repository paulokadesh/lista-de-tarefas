package com.example.app_tarefas

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.app_tarefas.data.Tarefa
import com.example.app_tarefas.data.ChecklistItem
import com.example.app_tarefas.ui.theme.App_tarefasTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private val viewModel: TarefaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            App_tarefasTheme {
                TelaTarefas(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaTarefas(viewModel: TarefaViewModel, modifier: Modifier = Modifier) {
    val tarefas by viewModel.tarefas.observeAsState(emptyList())
    val ordenacaoAtual by viewModel.ordenacaoAtual.observeAsState(Ordenacao.EMISSAO)
    val filtroStatusAtual by viewModel.filtroStatusAtual.observeAsState(FiltroStatus.ABERTAS)
    val filtroNomeAtual by viewModel.filtroNomeAtual.observeAsState("")
    var novoTitulo by remember { mutableStateOf("") }
    var novoSolicitante by remember { mutableStateOf("") }
    var prazoSelecionado by remember { mutableStateOf<Long?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")) }
    val dateTimeFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("pt-BR")) }
    val stampFormat = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US) }
    val todayStart = inicioDoDia(System.currentTimeMillis())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportDialogOpen by remember { mutableStateOf(false) }
    var tarefaEmEdicao by remember { mutableStateOf<Tarefa?>(null) }
    var tarefaChecklistAberto by remember { mutableStateOf<Tarefa?>(null) }

    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val resultado = importarCsvParaBanco(context, viewModel, uri, dateFormat, dateTimeFormat)
                Toast.makeText(context, resultado, Toast.LENGTH_LONG).show()
            }
        }
    )
    val tarefasFiltradas = tarefas.filter { tarefa ->
        val matchStatus = when (filtroStatusAtual) {
            FiltroStatus.ABERTAS -> !tarefa.concluida
            FiltroStatus.CONCLUIDAS -> tarefa.concluida
            FiltroStatus.TODAS -> true
        }
        val termo = filtroNomeAtual.trim()
        val matchNome = termo.isBlank() || tarefa.titulo.contains(termo, ignoreCase = true)
        matchStatus && matchNome
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Minhas Tarefas") },
                actions = {
                    TextButton(onClick = { importLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) }) {
                        Text("Importar")
                    }
                    IconButton(onClick = { exportDialogOpen = true }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Exportar"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        OutlinedTextField(
                            value = novoTitulo,
                            onValueChange = { novoTitulo = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Nova tarefa") }
                        )

                        OutlinedTextField(
                            value = novoSolicitante,
                            onValueChange = { novoSolicitante = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Solicitante (opcional)") }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(onClick = {
                                val cal = Calendar.getInstance()
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val selected = Calendar.getInstance().apply {
                                            set(Calendar.YEAR, year)
                                            set(Calendar.MONTH, month)
                                            set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                        }
                                        prazoSelecionado = inicioDoDia(selected.timeInMillis)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }) {
                                Text("Definir prazo")
                            }

                            Text(
                                text = prazoSelecionado?.let { "Prazo: ${dateFormat.format(it)}" } ?: "Sem prazo",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { prazoSelecionado = null }) {
                                Text("Limpar prazo")
                            }
                            Button(
                                onClick = {
                                    viewModel.adicionarTarefa(novoTitulo, novoSolicitante, prazoSelecionado)
                                    novoTitulo = ""
                                    novoSolicitante = ""
                                    prazoSelecionado = null
                                }
                            ) {
                                Text("Adicionar")
                            }
                        }
                    }
                }
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = ordenacaoAtual == Ordenacao.EMISSAO,
                            onClick = { viewModel.definirOrdenacao(Ordenacao.EMISSAO) },
                            label = { Text("Por emissão") }
                        )
                        FilterChip(
                            selected = ordenacaoAtual == Ordenacao.PRAZO,
                            onClick = { viewModel.definirOrdenacao(Ordenacao.PRAZO) },
                            label = { Text("Por prazo") }
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = filtroNomeAtual,
                        onValueChange = { viewModel.definirFiltroNome(it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Filtrar por nome da tarefa") }
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filtroStatusAtual == FiltroStatus.ABERTAS,
                            onClick = { viewModel.definirFiltroStatus(FiltroStatus.ABERTAS) },
                            label = { Text("Em aberto") }
                        )
                        FilterChip(
                            selected = filtroStatusAtual == FiltroStatus.CONCLUIDAS,
                            onClick = { viewModel.definirFiltroStatus(FiltroStatus.CONCLUIDAS) },
                            label = { Text("Concluídas") }
                        )
                        FilterChip(
                            selected = filtroStatusAtual == FiltroStatus.TODAS,
                            onClick = { viewModel.definirFiltroStatus(FiltroStatus.TODAS) },
                            label = { Text("Todas") }
                        )
                    }
                }

                items(tarefasFiltradas) { tarefa ->
                    TarefaCard(
                        tarefa = tarefa,
                        dateFormat = dateFormat,
                        dateTimeFormat = dateTimeFormat,
                        todayStart = todayStart,
                        onToggleConclusao = { marcado -> viewModel.atualizarConclusao(tarefa, marcado) },
                        onEdit = { tarefaEmEdicao = tarefa },
                        onChecklist = { tarefaChecklistAberto = tarefa },
                        onDelete = { viewModel.deletarTarefa(tarefa) }
                    )
                }
            }

            tarefaEmEdicao?.let { tarefa ->
                EditTarefaDialog(
                    tarefa = tarefa,
                    dateFormat = dateFormat,
                    onDismiss = { tarefaEmEdicao = null },
                    onSalvar = { titulo, solicitante, prazo ->
                        viewModel.editarTarefa(tarefa, titulo, solicitante, prazo)
                        tarefaEmEdicao = null
                    }
                )
            }

            tarefaChecklistAberto?.let { tarefa ->
                ChecklistDialog(
                    tarefa = tarefa,
                    viewModel = viewModel,
                    onDismiss = { tarefaChecklistAberto = null }
                )
            }

            if (exportDialogOpen) {
                ExportDialog(
                    dateFormat = dateFormat,
                    onDismiss = { exportDialogOpen = false },
                    onExport = { config ->
                        exportDialogOpen = false
                        val filtradas = filtrarParaExportacao(tarefas, config)
                        val csv = gerarCsv(filtradas, dateFormat, dateTimeFormat, todayStart)
                        val file = salvarCsvNoCache(context.cacheDir, stampFormat, csv)
                        compartilharCsv(context, file)
                    }
                )
            }
        }
    }
}

private suspend fun importarCsvParaBanco(
    context: Context,
    viewModel: TarefaViewModel,
    uri: android.net.Uri,
    dateFormat: SimpleDateFormat,
    dateTimeFormat: SimpleDateFormat
): String {
    return withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val input = resolver.openInputStream(uri) ?: return@withContext "Não foi possível abrir o arquivo."
            val texto = input.use { stream ->
                InputStreamReader(stream, Charset.forName("UTF-8")).readText()
            }

            val tarefas = parseCsvParaTarefas(texto, dateFormat, dateTimeFormat)
            if (tarefas.isEmpty()) return@withContext "CSV sem tarefas válidas."

            viewModel.importarTarefas(tarefas)
            "Importação concluída: ${tarefas.size} tarefa(s)."
        } catch (e: Exception) {
            "Falha ao importar: ${e.message ?: "erro desconhecido"}"
        }
    }
}

private fun parseCsvParaTarefas(
    csv: String,
    dateFormat: SimpleDateFormat,
    dateTimeFormat: SimpleDateFormat
): List<Tarefa> {
    val linhas = csv
        .split('\n')
        .map { it.trimEnd('\r') }
        .filter { it.isNotBlank() }

    if (linhas.isEmpty()) return emptyList()

    val startIndex = if (linhas.first().lowercase().contains("id;")) 1 else 0

    return linhas.drop(startIndex).mapNotNull { linha ->
        val parts = linha.split(';')
        // Formato atual exportado:
        // id;titulo;solicitante;status;dataCriacao;prazo;dataConclusao;diasAtraso
        // Formato antigo (sem solicitante):
        // id;titulo;status;dataCriacao;prazo;dataConclusao;diasAtraso

        try {
            if (parts.size < 7) return@mapNotNull null

            val hasSolicitante = parts.size >= 8

            val id = parts[0].toIntOrNull() ?: 0
            val titulo = parts[1].trim()
            if (titulo.isBlank()) return@mapNotNull null

            val solicitante = if (hasSolicitante) parts[2].trim() else ""
            val statusIndex = if (hasSolicitante) 3 else 2
            val criacaoIndex = if (hasSolicitante) 4 else 3
            val prazoIndex = if (hasSolicitante) 5 else 4
            val conclusaoIndex = if (hasSolicitante) 6 else 5

            val statusTxt = parts.getOrNull(statusIndex)?.trim()?.uppercase() ?: "ABERTA"
            val concluida = statusTxt == "CONCLUIDA"

            val dataCriacao = parts.getOrNull(criacaoIndex)?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.let { dateTimeFormat.parse(it)?.time }
                ?: System.currentTimeMillis()

            val prazoConclusao = parts.getOrNull(prazoIndex)?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.let { dateFormat.parse(it)?.time }

            val dataConclusao = parts.getOrNull(conclusaoIndex)?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.let { dateTimeFormat.parse(it)?.time }

            Tarefa(
                id = id,
                titulo = titulo,
                solicitante = solicitante,
                concluida = concluida,
                dataCriacao = dataCriacao,
                prazoConclusao = prazoConclusao,
                dataConclusao = dataConclusao
            )
        } catch (_: Exception) {
            null
        }
    }
}

private data class ExportConfig(
    val incluirAbertas: Boolean,
    val incluirConcluidas: Boolean,
    val todosPeriodos: Boolean,
    val inicio: Long?,
    val fim: Long?
)

@Composable
private fun ExportDialog(
    dateFormat: SimpleDateFormat,
    onDismiss: () -> Unit,
    onExport: (ExportConfig) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var incluirAbertas by remember { mutableStateOf(true) }
    var incluirConcluidas by remember { mutableStateOf(true) }
    var todosPeriodos by remember { mutableStateOf(true) }
    var inicio by remember { mutableStateOf<Long?>(null) }
    var fim by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = { Text("Exportar tarefas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = incluirAbertas, onCheckedChange = { incluirAbertas = it })
                    Text("Incluir em aberto")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = incluirConcluidas, onCheckedChange = { incluirConcluidas = it })
                    Text("Incluir concluídas")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = todosPeriodos, onCheckedChange = { todosPeriodos = it })
                    Text("Todos os períodos")
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        enabled = !todosPeriodos,
                        onClick = {
                            val cal = Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val selected = Calendar.getInstance().apply {
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    }
                                    inicio = inicioDoDia(selected.timeInMillis)
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                    ) { Text("Início") }

                    Text(text = inicio?.let { dateFormat.format(it) } ?: "—")

                    Button(
                        enabled = !todosPeriodos,
                        onClick = {
                            val cal = Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val selected = Calendar.getInstance().apply {
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    }
                                    fim = inicioDoDia(selected.timeInMillis) + TimeUnit.DAYS.toMillis(1) - 1
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                    ) { Text("Fim") }

                    Text(text = fim?.let { dateFormat.format(it) } ?: "—")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onExport(
                        ExportConfig(
                            incluirAbertas = incluirAbertas,
                            incluirConcluidas = incluirConcluidas,
                            todosPeriodos = todosPeriodos,
                            inicio = inicio,
                            fim = fim
                        )
                    )
                }
            ) { Text("Exportar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun filtrarParaExportacao(tarefas: List<Tarefa>, config: ExportConfig): List<Tarefa> {
    return tarefas.filter { t ->
        val statusOk = (config.incluirAbertas && !t.concluida) || (config.incluirConcluidas && t.concluida)
        if (!statusOk) return@filter false
        if (config.todosPeriodos) return@filter true
        val ini = config.inicio
        val fim = config.fim
        if (ini == null || fim == null) return@filter true
        t.dataCriacao in ini..fim
    }
}

private fun gerarCsv(
    tarefas: List<Tarefa>,
    dateFormat: SimpleDateFormat,
    dateTimeFormat: SimpleDateFormat,
    todayStart: Long
): String {
    val header = "id;titulo;solicitante;status;dataCriacao;prazo;dataConclusao;diasAtraso\n"
    val linhas = tarefas.joinToString(separator = "\n") { t ->
        val status = if (t.concluida) "CONCLUIDA" else "ABERTA"
        val criacao = dateTimeFormat.format(t.dataCriacao)
        val prazo = t.prazoConclusao?.let { dateFormat.format(it) } ?: ""
        val conclusao = t.dataConclusao?.let { dateTimeFormat.format(it) } ?: ""
        val atraso = if (!t.concluida && t.prazoConclusao != null) {
            val diff = inicioDoDia(todayStart) - inicioDoDia(t.prazoConclusao)
            if (diff > 0) TimeUnit.MILLISECONDS.toDays(diff).toString() else "0"
        } else {
            "0"
        }
        val tituloSeguro = t.titulo
            .replace("\n", " ")
            .replace("\r", " ")
            .replace(";", ",")
        val solicitanteSeguro = t.solicitante
            .replace("\n", " ")
            .replace("\r", " ")
            .replace(";", ",")
        "${t.id};$tituloSeguro;$solicitanteSeguro;$status;$criacao;$prazo;$conclusao;$atraso"
    }
    return header + linhas + "\n"
}

private fun salvarCsvNoCache(cacheDir: File, stampFormat: SimpleDateFormat, csv: String): File {
    val dir = File(cacheDir, "exports").apply { mkdirs() }
    val nome = "tarefas_${stampFormat.format(System.currentTimeMillis())}.csv"
    return File(dir, nome).apply { writeText(csv, Charsets.UTF_8) }
}

private fun compartilharCsv(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        intent.setPackage("com.whatsapp")
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent.createChooser(intent, "Enviar exportação"))
    }
}

@Composable
private fun TarefaCard(
    tarefa: Tarefa,
    dateFormat: SimpleDateFormat,
    dateTimeFormat: SimpleDateFormat,
    todayStart: Long,
    onToggleConclusao: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onChecklist: () -> Unit,
    onDelete: () -> Unit
) {
    val diasAtraso = tarefa.prazoConclusao?.let { prazo ->
        val diff = inicioDoDia(todayStart) - inicioDoDia(prazo)
        if (diff > 0) TimeUnit.MILLISECONDS.toDays(diff).toInt() else 0
    } ?: 0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tarefa.titulo,
                    style = MaterialTheme.typography.titleMedium
                )
                Checkbox(
                    checked = tarefa.concluida,
                    onCheckedChange = onToggleConclusao
                )
            }

            Text(
                text = "Criada em: ${dateFormat.format(tarefa.dataCriacao)}",
                style = MaterialTheme.typography.bodySmall
            )

            if (tarefa.solicitante.isNotBlank()) {
                Text(
                    text = "Solicitante: ${tarefa.solicitante}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            val prazoTexto = tarefa.prazoConclusao?.let { "Prazo: ${dateFormat.format(it)}" } ?: "Prazo: sem prazo"
            Text(text = prazoTexto, style = MaterialTheme.typography.bodySmall)

            val conclusaoTexto = tarefa.dataConclusao?.let {
                "Conclusão: ${dateTimeFormat.format(it)}"
            } ?: "Conclusão: pendente"
            Text(text = conclusaoTexto, style = MaterialTheme.typography.bodySmall)

            if (!tarefa.concluida && diasAtraso > 0) {
                Text(
                    text = "Atrasada há $diasAtraso dia(s)",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onChecklist) {
                    Text("Checklist")
                }
                TextButton(onClick = onEdit) {
                    Text("Editar")
                }
                TextButton(onClick = onDelete) {
                    Text("Excluir")
                }
            }
        }
    }
}

@Composable
private fun ChecklistDialog(
    tarefa: Tarefa,
    viewModel: TarefaViewModel,
    onDismiss: () -> Unit
) {
    val itens by viewModel.checklistDaTarefa(tarefa.id).observeAsState(emptyList())
    var novoItem by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = { Text("Checklist — ${tarefa.titulo}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = novoItem,
                        onValueChange = { novoItem = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Novo item") }
                    )
                    Button(
                        onClick = {
                            viewModel.adicionarChecklistItem(tarefa, novoItem)
                            novoItem = ""
                        }
                    ) { Text("Adicionar") }
                }

                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(itens, key = { it.id }) { item ->
                        ChecklistRow(
                            item = item,
                            onToggle = { marcado -> viewModel.atualizarChecklistConcluido(item, marcado) },
                            onDelete = { viewModel.deletarChecklistItem(item) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
private fun ChecklistRow(
    item: ChecklistItem,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = item.concluido, onCheckedChange = onToggle)
            Text(text = item.texto)
        }
        TextButton(onClick = onDelete) { Text("Excluir") }
    }
}

@Composable
private fun EditTarefaDialog(
    tarefa: Tarefa,
    dateFormat: SimpleDateFormat,
    onDismiss: () -> Unit,
    onSalvar: (titulo: String, solicitante: String, prazoConclusao: Long?) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var titulo by remember { mutableStateOf(tarefa.titulo) }
    var solicitante by remember { mutableStateOf(tarefa.solicitante) }
    var prazo by remember { mutableStateOf<Long?>(tarefa.prazoConclusao) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = { Text("Editar tarefa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Título") }
                )
                OutlinedTextField(
                    value = solicitante,
                    onValueChange = { solicitante = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Solicitante (opcional)") }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = {
                        val cal = Calendar.getInstance()
                        DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                val selected = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, year)
                                    set(Calendar.MONTH, month)
                                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                }
                                prazo = inicioDoDia(selected.timeInMillis)
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) {
                        Text("Definir prazo")
                    }

                    Text(text = prazo?.let { dateFormat.format(it) } ?: "Sem prazo")

                    TextButton(onClick = { prazo = null }) {
                        Text("Limpar")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSalvar(titulo, solicitante, prazo) }) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

private fun inicioDoDia(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}