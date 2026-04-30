package com.example.app_tarefas.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM checklist_items WHERE tarefaId = :tarefaId ORDER BY concluido ASC, ordem ASC, id ASC")
    fun listarPorTarefa(tarefaId: Int): LiveData<List<ChecklistItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(item: ChecklistItem)

    @Query("UPDATE checklist_items SET concluido = :concluido WHERE id = :id")
    suspend fun atualizarConcluido(id: Int, concluido: Boolean)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun deletarPorId(id: Int)
}

