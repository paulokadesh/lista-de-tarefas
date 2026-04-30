package com.example.app_tarefas.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = Tarefa::class,
            parentColumns = ["id"],
            childColumns = ["tarefaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tarefaId"])
    ]
)
data class ChecklistItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val tarefaId: Int,
    val texto: String,
    val concluido: Boolean = false,
    val ordem: Int = 0,
    val criadoEm: Long = System.currentTimeMillis()
)

