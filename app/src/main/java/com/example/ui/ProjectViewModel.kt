package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Project
import com.example.data.ProjectRepository
import com.example.logic.InferenceResult
import com.example.logic.LogicEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ProjectRepository
    val allProjects: StateFlow<List<Project>>

    private val _selectedProject = MutableStateFlow<Project?>(null)
    val selectedProject: StateFlow<Project?> = _selectedProject.asStateFlow()

    private val _editorText = MutableStateFlow("")
    val editorText: StateFlow<String> = _editorText.asStateFlow()

    private val _projectName = MutableStateFlow("")
    val projectName: StateFlow<String> = _projectName.asStateFlow()

    private val _consoleOutput = MutableStateFlow<String>("")
    val consoleOutput: StateFlow<String> = _consoleOutput.asStateFlow()

    private val _inferenceResult = MutableStateFlow<InferenceResult?>(null)
    val inferenceResult: StateFlow<InferenceResult?> = _inferenceResult.asStateFlow()

    private val logicEngine = LogicEngine()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ProjectRepository(database.projectDao())
        allProjects = repository.allProjects.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed default initial classic template if no projects are found
        viewModelScope.launch {
            repository.allProjects.collect { projects ->
                if (projects.isEmpty() && _selectedProject.value == null) {
                    createDefaultProject()
                } else if (projects.isNotEmpty() && _selectedProject.value == null) {
                    selectProject(projects.first())
                }
            }
        }
    }

    private suspend fun createDefaultProject() {
        val defaultContent = """# ==========================================
# CONSTITUTIO LOGICA: КЛАССИЧЕСКАЯ СИСТЕМА
# ==========================================
# Попытайтесь составить собственную аксиоматику,
# используя правила дедуктивного вывода.

# 1. Классическая иерархия понятий (Теория классов)
все Ученый суть Философ
все Философ суть Мыслитель
все Студент суть Ученый

# 2. Сингулярные факты (Посылки / Аксиомы)
Сократ является Философ
Диоген является Философ
Алекс является Студент

# 3. Динамические правила вывода (хорновские дизъюнкты)
# Переменные задаются заглавными латинскими буквами (X, Y, Z, W)
# или предваряются знаком '?' (например, ?X)
если X является Мыслитель и X является Студент то X является Вундеркинд

# 4. Строгие запросы (проверка истинности и построение вывода)
запрос: все Студент суть Мыслитель
запрос: Сократ является Мыслитель
запрос: Алекс является Мыслитель
запрос: Алекс является Вундеркинд
запрос: ?Кто является Мыслитель
"""
        val initialProject = Project(
            name = "Constitutio Logica",
            content = defaultContent,
            updatedAt = System.currentTimeMillis()
        )
        val newId = repository.insertProject(initialProject)
        val created = repository.getProjectById(newId.toInt())
        if (created != null) {
            selectProject(created)
        }
    }

    fun selectProject(project: Project) {
        _selectedProject.value = project
        _editorText.value = project.content
        _projectName.value = project.name
        _consoleOutput.value = "Проект '${project.name}' успешно загружен в рабочую область.\nСистема готова к дедуктивному логическому выводу."
        _inferenceResult.value = null
    }

    fun onEditorTextChange(text: String) {
        _editorText.value = text
        // Auto-save changes onto currently loaded memory block
        val current = _selectedProject.value
        if (current != null) {
            _selectedProject.value = current.copy(content = text)
            viewModelScope.launch {
                repository.updateProject(current.copy(content = text, updatedAt = System.currentTimeMillis()))
            }
        }
    }

    fun updateProjectName(newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        _projectName.value = cleanName
        val current = _selectedProject.value
        if (current != null) {
            _selectedProject.value = current.copy(name = cleanName)
            viewModelScope.launch {
                repository.updateProject(current.copy(name = cleanName, updatedAt = System.currentTimeMillis()))
            }
        }
    }

    fun createNewProject(name: String) {
        viewModelScope.launch {
            val defaultText = "# Новое логическое исследование\n# Задайте аксиоматику, правила вывода и ваши запросы ниже.\n\n"
            val newProject = Project(
                name = name.trim().ifEmpty { "Новое Исследование" },
                content = defaultText,
                updatedAt = System.currentTimeMillis()
            )
            val newId = repository.insertProject(newProject)
            val created = repository.getProjectById(newId.toInt())
            if (created != null) {
                selectProject(created)
            }
        }
    }

    fun deleteCurrentProject() {
        val current = _selectedProject.value ?: return
        viewModelScope.launch {
            repository.deleteProjectById(current.id)
            _selectedProject.value = null
            _editorText.value = ""
            _projectName.value = ""
            _inferenceResult.value = null
            _consoleOutput.value = "Проект удален."
        }
    }

    fun runDeductiveEngine() {
        val textToCompile = _editorText.value
        _consoleOutput.value = "СИСТЕМА: Инициализация построения дедуктивного замыкания..."
        
        viewModelScope.launch {
            try {
                // Parse and compile rules
                val parseResult = logicEngine.parse(textToCompile)
                val inferenceResult = logicEngine.runInference(parseResult)
                
                _inferenceResult.value = inferenceResult
 
                val report = StringBuilder()
                report.append("====================================================\n")
                report.append("          ОТЧЕТ КОМПИЛЯЦИИ И ВЫВОДА LOGICA          \n")
                report.append("====================================================\n\n")

                if (parseResult.errors.isNotEmpty()) {
                    report.append("[ОШИБКА] Обнаружены синтаксические несоответствия:\n")
                    parseResult.errors.forEach { err ->
                        report.append("  • $err\n")
                    }
                    report.append("\nПродолжение вывода на основе корректных предикатов...\n\n")
                }

                report.append("=== ХОД ЛОГИЧЕСКОГО ВЫВОДА ===\n")
                report.append(inferenceResult.traceLog)
                report.append("\n")

                report.append("=== НАСЫЩЕННАЯ БАЗА ЗНАНИЙ (СЛЕДСТВИЯ) ===\n")
                report.append("[КЛАСС] Количество выведенных истинных фактов: ${inferenceResult.derivedFacts.size}\n")
                inferenceResult.derivedFacts.forEach { fact ->
                    report.append("  • $fact ${if (fact.sourceLine != null && fact.derivation?.ruleName == "Axiom/Input") "[Аксиома, Строка ${fact.sourceLine}]" else "[Выведенная лемма]"}\n")
                }
                report.append("\n[КЛАСС] Количество установленных включений множеств: ${inferenceResult.derivedClassRelations.size}\n")
                inferenceResult.derivedClassRelations.forEach { rel ->
                    report.append("  • $rel [Строка ${rel.sourceLine ?: "Вывод"}]\n")
                }
                report.append("\n")

                report.append("====================================================\n")
                report.append("          СТРОГАЯ ПРОВЕРКА ГИПОТЕЗ (ЗАПРОСЫ)         \n")
                report.append("====================================================\n\n")

                if (inferenceResult.queryResults.isEmpty()) {
                    report.append("В коде отсутствуют запросы. Напишите 'запрос: <выражение>' для запуска проверки.\n")
                } else {
                    inferenceResult.queryResults.forEach { res ->
                        report.append("[ЗАПРОС] Оценка достоверности гипотезы: ${res.queryText}\n")
                        val resolution = if (res.isTrue) "✓ МАТЕМАТИЧЕСКИ ДОКАЗАНО (ИСТИНА)" else "✗ НЕ ДОКАЗАНО / ОТСУТСТВУЕТ В БАЗЕ (ЛОЖЬ)"
                        report.append("СТАТУС: $resolution\n")
                        report.append("ЦЕПОЧКА ВЫВОДА (Proof Chain):\n")
                        report.append(res.proofChain)
                        report.append("\n----------------------------------------------------\n\n")
                    }
                }

                _consoleOutput.value = report.toString()
            } catch (e: Exception) {
                _consoleOutput.value = "[СБОЙ] Исключительная ситуация при вычислении дедукции:\n${e.stackTraceToString()}"
            }
        }
    }

    // Set preset treatises
    fun loadPreset(type: Int) {
        val presetText = when (type) {
            1 -> """# ПРЕСЕТ: Классический силлогизм (Сократ)
# Силлогизм Barbara в традиционном аристотелевском понимании.

# 1. Определение понятий (классов)
все Человек суть Смертен
все Философ суть Человек

# 2. Индивиды (простые факты)
Сократ является Философ
Марк является Философ

# 3. Дедуктивные запросы
запрос: Сократ является Смертен
запрос: Марк является Смертен
запрос: все Философ суть Смертен
"""
            2 -> """# ПРЕСЕТ: Пересечение подмножеств и алгебра классов
# Отношения между подмножествами (диаграммы Эйлера-Венна).

# Концептуальная теория
все Музыкант суть ДеятельИскусств
все Пианист суть Музыкант
некоторые Студент суть Пианист
ни один Юрист не есть ДеятельИскусств

# Сингулярные факты
Карл является Пианист
Джульетта является Студент
Джульетта является Пианист

# Проверка лемм
запрос: все Пианист суть ДеятельИскусств
запрос: некоторые Студент суть ДеятельИскусств
запрос: Карл является ДеятельИскусств
запрос: некоторые Студент суть Музыкант
запрос: некоторые Пианист суть Студент
"""
            3 -> """# ПРЕСЕТ: Законодательное право (Право вето)
# Имитация исключений, запретов и гражданских прав.

# Деление по категориям
все Гражданин суть ИзбирательСПравомГолоса
все Осужденный суть ОграниченныйВПравах
ни один ИзбирательСПравомГолоса не есть ОграниченныйВПравах

# Строгие правила вывода
если X является ОграниченныйВПравах то X является не ДопущенКГолосованию
если X является ИзбирательСПравомГолоса то X является ДопущенКГолосованию

# Конкретные лица
Артур является Гражданин
Бейн является Осужденный
Бейн является ОграниченныйВПравах

запрос: Артур является ДопущенКГолосованию
запрос: Бейн является ДопущенКГолосованию
запрос: Артур является ОграниченныйВПравах
"""
            4 -> """# ПРЕСЕТ: Транзитивные отношения (Родственные связи)
# Переменные, унификация Хорна и сопоставление с шаблонами ответов.

# Дедуктивные правила
если родитель(X, Y) и родитель(Y, Z) то дедушка_бабушка(X, Z)
если сиблинг(X, Y) and родитель(Y, Z) то дядя_тетя(X, Z)

# Исходные факты
родитель(Авраам, Исаак)
родитель(Исаак, Иаков)
сиблинг(Нахор, Исаак)

# Запросы с переменными (используйте заглавные буквы или '?')
запрос: дедушка_бабушка(Авраам, Иаков)
запрос: дядя_тетя(Нахор, Иаков)
запрос: дедушка_бабушка(?Кто, Иаков)
запрос: родитель(Исаак, ?Ребенок)
"""
            else -> ""
        }
        if (presetText.isNotEmpty()) {
            _editorText.value = presetText
            onEditorTextChange(presetText)
        }
    }
}
