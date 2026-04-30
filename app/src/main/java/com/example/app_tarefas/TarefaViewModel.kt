package com.example.app_tarefas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.app_tarefas.data.AppDatabase
import com.example.app_tarefas.data.ChecklistItem
import com.example.app_tarefas.data.Tarefa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Ordenacao {
    EMISSAO,
    PRAZO
}

enum class FiltroStatus {
    ABERTAS,
    CONCLUIDAS,
    TODAS
}

class TarefaViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).tarefaDao()
    private val checklistDao = AppDatabase.getDatabase(application).checklistDao()
    private val ordenacao = MutableLiveData(Ordenacao.EMISSAO)

    val tarefas: LiveData<List<Tarefa>> = ordenacao.switchMap { tipo ->
        if (tipo == Ordenacao.PRAZO) {
            dao.getTodasPorPrazo()
        } else {
            dao.getTodasPorCriacao()
        }
    }

    val ordenacaoAtual: LiveData<Ordenacao> = ordenacao
    private val filtroStatus = MutableLiveData(FiltroStatus.ABERTAS)
    val filtroStatusAtual: LiveData<FiltroStatus> = filtroStatus
    private val filtroNome = MutableLiveData("")
    val filtroNomeAtual: LiveData<String> = filtroNome

    fun definirOrdenacao(tipo: Ordenacao) {
        ordenacao.value = tipo
    }

    fun adicionarTarefa(titulo: String, solicitante: String, prazoConclusao: Long?) {
        val texto = titulo.trim()
        if (texto.isBlank()) return
        val solicitanteTxt = solicitante.trim()

        viewModelScope.launch {
            dao.inserir(
                Tarefa(
                    titulo = texto,
                    solicitante = solicitanteTxt,
                    prazoConclusao = prazoConclusao
                )
            )
        }
    }

    fun atualizarConclusao(tarefa: Tarefa, concluida: Boolean) {
        viewModelScope.launch {
            val dataConclusao = if (concluida) System.currentTimeMillis() else null
            dao.atualizarConclusao(tarefa.id, concluida, dataConclusao)
        }
    }

    fun definirFiltroStatus(status: FiltroStatus) {
        filtroStatus.value = status
    }

    fun definirFiltroNome(nome: String) {
        filtroNome.value = nome
    }

    fun deletarTarefa(tarefa: Tarefa) {
        viewModelScope.launch {
            dao.deletarPorId(tarefa.id)
        }
    }

    fun editarTarefa(tarefa: Tarefa, novoTitulo: String, novoSolicitante: String, novoPrazoConclusao: Long?) {
        val titulo = novoTitulo.trim()
        if (titulo.isBlank()) return
        val solicitante = novoSolicitante.trim()

        viewModelScope.launch {
            dao.atualizarTarefa(
                id = tarefa.id,
                titulo = titulo,
                solicitante = solicitante,
                prazoConclusao = novoPrazoConclusao
            )
        }
    }

    suspend fun importarTarefas(tarefas: List<Tarefa>) {
        withContext(Dispatchers.IO) {
            dao.inserirTodas(tarefas)
        }
    }

    fun checklistDaTarefa(tarefaId: Int) = checklistDao.listarPorTarefa(tarefaId)

    fun adicionarChecklistItem(tarefa: Tarefa, texto: String) {
        val t = texto.trim()
        if (t.isBlank()) return

        viewModelScope.launch {
            checklistDao.inserir(
                ChecklistItem(
                    tarefaId = tarefa.id,
                    texto = t
                )
            )
        }
    }

    fun atualizarChecklistConcluido(item: ChecklistItem, concluido: Boolean) {
        viewModelScope.launch {
            checklistDao.atualizarConcluido(item.id, concluido)
        }
    }

    fun deletarChecklistItem(item: ChecklistItem) {
        viewModelScope.launch {
            checklistDao.deletarPorId(item.id)
        }
    }
}
