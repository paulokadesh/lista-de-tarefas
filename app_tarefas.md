# App de Tarefas Android (Kotlin + Room)

## 1. Criar Projeto
- Android Studio
- Empty Activity
- Language: Kotlin
- Minimum SDK: API 24

## 2. Dependências (build.gradle.kts)
```kotlin
dependencies {
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
}
```

## 3. Criar Entity (Tarefa.kt)
```kotlin
@Entity(tableName = "tarefas")
data class Tarefa(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titulo: String,
    val concluida: Boolean = false
)
```

## 4. Criar DAO
```kotlin
@Dao
interface TarefaDao {
    @Query("SELECT * FROM tarefas")
    fun getTodas(): LiveData<List<Tarefa>>

    @Insert
    suspend fun inserir(tarefa: Tarefa)
}
```

## 5. Criar Database
```kotlin
@Database(entities = [Tarefa::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tarefaDao(): TarefaDao
}
```

## 6. ViewModel
```kotlin
class TarefaViewModel(application: Application) : AndroidViewModel(application) {
    val dao = AppDatabase.getDatabase(application).tarefaDao()
    val tarefas = dao.getTodas()
}
```

## 7. Rodar App
- Conectar celular ou usar emulador
- Clicar em Run ▶️

