package com.example.app_tarefas.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TarefaDao {
    @Query("SELECT * FROM tarefas ORDER BY dataCriacao DESC")
    fun getTodasPorCriacao(): LiveData<List<Tarefa>>

    @Query(
        "SELECT * FROM tarefas " +
            "ORDER BY CASE WHEN prazoConclusao IS NULL THEN 1 ELSE 0 END, prazoConclusao ASC, dataCriacao DESC"
    )
    fun getTodasPorPrazo(): LiveData<List<Tarefa>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(tarefa: Tarefa)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirTodas(tarefas: List<Tarefa>)

    @Query("UPDATE tarefas SET concluida = :concluida, dataConclusao = :dataConclusao WHERE id = :id")
    suspend fun atualizarConclusao(id: Int, concluida: Boolean, dataConclusao: Long?)

    @Query("DELETE FROM tarefas WHERE id = :id")
    suspend fun deletarPorId(id: Int)

    @Query("UPDATE tarefas SET titulo = :titulo, solicitante = :solicitante, prazoConclusao = :prazoConclusao WHERE id = :id")
    suspend fun atualizarTarefa(id: Int, titulo: String, solicitante: String, prazoConclusao: Long?)
}
