package com.example.logic

import java.util.Locale

// Структуры данных классической логики предикатов и классов
data class Fact(
    val name: String,             // Например, "Человек", "любит", "Смертен"
    val args: List<String>,       // Например, ["Сократ"] или ["Иван", "Мария"]
    val isNegative: Boolean = false,
    val sourceLine: Int? = null,
    val derivation: DerivationTrace? = null
) {
    override fun toString(): String {
        val prefix = if (isNegative) "не " else ""
        return if (args.size == 1) {
            "${args[0]} ${if (isNegative) "не является" else "является"} $name"
        } else {
            "$prefix$name(${args.joinToString(", ")})"
        }
    }

    fun toNormalizedString(): String {
        return "${if (isNegative) "NOT_" else ""}${name.lowercase()}(${args.joinToString(",") { it.lowercase() }})"
    }
}

sealed class ClassRelation {
    abstract val sourceLine: Int?
    abstract val derivation: DerivationTrace?

    data class All(
        val subclass: String,
        val superclass: String,
        override val sourceLine: Int? = null,
        override val derivation: DerivationTrace? = null
    ) : ClassRelation() {
        override fun toString() = "все $subclass суть $superclass"
    }

    data class Some(
        val classA: String,
        val classB: String,
        override val sourceLine: Int? = null,
        override val derivation: DerivationTrace? = null
    ) : ClassRelation() {
        override fun toString() = "некоторые $classA суть $classB"
    }

    data class No(
        val classA: String,
        val classB: String,
        override val sourceLine: Int? = null,
        override val derivation: DerivationTrace? = null
    ) : ClassRelation() {
        override fun toString() = "ни один $classA не есть $classB"
    }

    data class SomeNot(
        val classA: String,
        val classB: String,
        override val sourceLine: Int? = null,
        override val derivation: DerivationTrace? = null
    ) : ClassRelation() {
        override fun toString() = "некоторые $classA не суть $classB"
    }

    data class Equal(
        val classA: String,
        val classB: String,
        override val sourceLine: Int? = null,
        override val derivation: DerivationTrace? = null
    ) : ClassRelation() {
        override fun toString() = "класс $classA = $classB"
    }

    fun toNormalizedKey(): String {
        return when (this) {
            is All -> "all:${subclass.lowercase()}:${superclass.lowercase()}"
            is Some -> "some:${minOf(classA.lowercase(), classB.lowercase())}:${maxOf(classA.lowercase(), classB.lowercase())}"
            is No -> "no:${minOf(classA.lowercase(), classB.lowercase())}:${maxOf(classA.lowercase(), classB.lowercase())}"
            is SomeNot -> "somenot:${classA.lowercase()}:${classB.lowercase()}"
            is Equal -> "equal:${minOf(classA.lowercase(), classB.lowercase())}:${maxOf(classA.lowercase(), classB.lowercase())}"
        }
    }
}

data class Rule(
    val conditions: List<Fact>,
    val consequence: Fact,
    val sourceLine: Int? = null
) {
    override fun toString(): String {
        return "если ${conditions.joinToString(" и ")} то $consequence"
    }
}

data class Query(
    val text: String,
    val sourceLine: Int? = null
)

// Трассировка вывода утверждения / леммы
data class DerivationTrace(
    val ruleName: String,             // "Аксиома/Ввод", "Силлогизм: Barbara", "Пользовательское правило", "Инстанциация"
    val parentLines: List<Int> = emptyList(),
    val parentDetails: List<String> = emptyList(),
    val verboseExplanation: String
)

class LogicEngine {

    companion object {
        fun isVariable(s: String): Boolean {
            return s.startsWith("?") || (s.length == 1 && s[0].isUpperCase() && s[0] != 'I')
        }
    }

    // Синтаксический анализатор (парсер)
    fun parse(text: String): ParseResult {
        val facts = mutableListOf<Fact>()
        val classRelations = mutableListOf<ClassRelation>()
        val rules = mutableListOf<Rule>()
        val queries = mutableListOf<Query>()
        val errors = mutableListOf<String>()

        val lines = text.split("\n")
        for (i in lines.indices) {
            val lineNum = i + 1
            val rawLine = lines[i].trim()
            if (rawLine.isEmpty() || rawLine.startsWith("#") || rawLine.startsWith("//")) {
                continue
            }

            try {
                val lowerLine = rawLine.lowercase(Locale.ROOT)
                if (lowerLine.startsWith("query:") || lowerLine.startsWith("запрос:") || lowerLine.startsWith("вопрос:")) {
                    val prefixLen = if (lowerLine.startsWith("query:")) "query:".length 
                                    else if (lowerLine.startsWith("запрос:")) "запрос:".length 
                                    else "вопрос:".length
                    val queryText = rawLine.substring(prefixLen).trim()
                    queries.add(Query(queryText, lineNum))
                } else if ((lowerLine.startsWith("if ") && lowerLine.contains(" then ")) || 
                           (lowerLine.startsWith("если ") && lowerLine.contains(" то "))) {
                    
                    val isEnglish = lowerLine.startsWith("if ")
                    val ruleBody = if (isEnglish) rawLine.substring(3) else rawLine.substring(5)
                    val splitWord = if (isEnglish) " then " else " то "
                    val splitIdx = ruleBody.indexOf(splitWord, ignoreCase = true)
                    
                    if (splitIdx == -1) {
                        errors.add("Строка $lineNum: Неверный синтаксис правила вывода. Пропущено ключевое слово 'then' / 'то'.")
                        continue
                    }
                    val condPart = ruleBody.substring(0, splitIdx).trim()
                    val consPart = ruleBody.substring(splitIdx + splitWord.length).trim()

                    val splitAndWord = if (isEnglish) " and " else " и "
                    val condStrings = condPart.split(splitAndWord, ignoreCase = true)
                    val conditions = condStrings.map { parseFactString(it.trim(), lineNum) }
                    val consequence = parseFactString(consPart, lineNum)
                    rules.add(Rule(conditions, consequence, lineNum))
                } else if ((lowerLine.startsWith("all ") && lowerLine.contains(" are ")) ||
                           (lowerLine.startsWith("все ") && (lowerLine.contains(" суть ") || lowerLine.contains(" являются ")))) {
                    
                    val isEnglish = lowerLine.startsWith("all ")
                    val sep = if (isEnglish) " are " else if (lowerLine.contains(" суть ")) " суть " else " являются "
                    val startOffset = if (isEnglish) 4 else 4
                    val pair = rawLine.substring(startOffset).split(sep, ignoreCase = true)
                    classRelations.add(ClassRelation.All(pair[0].trim(), pair[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if ((lowerLine.startsWith("some ") && lowerLine.contains(" are not ")) ||
                           (lowerLine.startsWith("некоторые ") && (lowerLine.contains(" не суть ") || lowerLine.contains(" не являются ")))) {
                    
                    val isEnglish = lowerLine.startsWith("some ")
                    val sep = if (isEnglish) " are not " else if (lowerLine.contains(" не суть ")) " не суть " else " не являются "
                    val startOffset = if (isEnglish) 5 else 9
                    val parts = rawLine.substring(startOffset).split(sep, ignoreCase = true)
                    classRelations.add(ClassRelation.SomeNot(parts[0].trim(), parts[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if ((lowerLine.startsWith("some ") && lowerLine.contains(" are ")) ||
                           (lowerLine.startsWith("некоторые ") && (lowerLine.contains(" суть ") || lowerLine.contains(" являются ")))) {
                    
                    val isEnglish = lowerLine.startsWith("some ")
                    val sep = if (isEnglish) " are " else if (lowerLine.contains(" суть ")) " суть " else " являются "
                    val startOffset = if (isEnglish) 5 else 9
                    val pair = rawLine.substring(startOffset).split(sep, ignoreCase = true)
                    classRelations.add(ClassRelation.Some(pair[0].trim(), pair[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if ((lowerLine.startsWith("no ") && (lowerLine.contains(" are ") || lowerLine.contains(" is "))) ||
                           ((lowerLine.startsWith("ни один ") || lowerLine.startsWith("ни одна ") || lowerLine.startsWith("ни одно ")) && 
                            (lowerLine.contains(" не суть ") || lowerLine.contains(" не является ") || lowerLine.contains(" не есть ")))) {
                    
                    val isEnglish = lowerLine.startsWith("no ")
                    val sep = if (isEnglish) {
                        if (lowerLine.contains(" are ")) " are " else " is "
                    } else {
                        if (lowerLine.contains(" не суть ")) " не суть " else if (lowerLine.contains(" не является ")) " не является " else " не есть "
                    }
                    val startOffset = if (isEnglish) 3 else if (lowerLine.startsWith("ни один ")) 8 else 7
                    val pair = rawLine.substring(startOffset).split(sep, ignoreCase = true)
                    classRelations.add(ClassRelation.No(pair[0].trim(), pair[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if (lowerLine.startsWith("class ") && lowerLine.contains(" = ")) {
                    val pair = rawLine.substring(6).split(" = ")
                    classRelations.add(ClassRelation.Equal(pair[0].trim(), pair[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if (lowerLine.startsWith("класс ") && lowerLine.contains(" = ")) {
                    val pair = rawLine.substring(6).split(" = ")
                    classRelations.add(ClassRelation.Equal(pair[0].trim(), pair[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if (lowerLine.startsWith("class ") && lowerLine.contains(" : ")) {
                    val pair = rawLine.substring(6).split(" : ")
                    classRelations.add(ClassRelation.All(pair[0].trim(), pair[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if (lowerLine.startsWith("класс ") && lowerLine.contains(" : ")) {
                    val pair = rawLine.substring(6).split(" : ")
                    classRelations.add(ClassRelation.All(pair[0].trim(), pair[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if (rawLine.contains(" is not ") || rawLine.contains(" not in ") || 
                           rawLine.contains(" не есть ") || rawLine.contains(" не является ")) {
                    val separator = if (rawLine.contains(" is not ")) " is not " 
                                    else if (rawLine.contains(" not in ")) " not in " 
                                    else if (rawLine.contains(" не есть ")) " не есть "
                                    else " не является "
                    val parts = rawLine.split(separator, ignoreCase = true)
                    val individual = parts[0].trim()
                    val className = parts[1].trim()
                    facts.add(Fact(className, listOf(individual), isNegative = true, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if (rawLine.contains(" is ") || rawLine.contains(" in ") || 
                           rawLine.contains(" есть ") || rawLine.contains(" является ")) {
                    val separator = if (rawLine.contains(" is ")) " is " 
                                    else if (rawLine.contains(" in ")) " in " 
                                    else if (rawLine.contains(" есть ")) " есть "
                                    else " является "
                    val parts = rawLine.split(separator, ignoreCase = true)
                    val individual = parts[0].trim()
                    val className = parts[1].trim()
                    facts.add(Fact(className, listOf(individual), isNegative = false, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if (rawLine.contains("=")) {
                    val pair = rawLine.split("=")
                    classRelations.add(ClassRelation.Equal(pair[0].trim(), pair[1].trim(), lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum")))
                } else if (rawLine.contains("(") && rawLine.endsWith(")")) {
                    val parsedFact = parseFactString(rawLine, lineNum)
                    facts.add(parsedFact)
                } else {
                    errors.add("Строка $lineNum: Синтаксически неопределенное выражение. Используйте связку 'является', 'все ... суть ...', или логические правила.")
                }
            } catch (e: Exception) {
                errors.add("Строка $lineNum: Ошибка синтаксического анализа: '${e.message}'")
            }
        }

        return ParseResult(facts, classRelations, rules, queries, errors)
    }

    private fun parseFactString(s: String, lineNum: Int): Fact {
        val trimmed = s.trim()
        val isEnNegated = trimmed.lowercase(Locale.ROOT).startsWith("not ")
        val isRuNegated = trimmed.lowercase(Locale.ROOT).startsWith("не ")
        val isNegated = isEnNegated || isRuNegated
        val content = if (isEnNegated) trimmed.substring(4).trim() else if (isRuNegated) trimmed.substring(3).trim() else trimmed

        if (content.contains("(") && content.endsWith(")")) {
            val openIdx = content.indexOf('(')
            val name = content.substring(0, openIdx).trim()
            val argsPart = content.substring(openIdx + 1, content.length - 1)
            val args = argsPart.split(",").map { it.trim() }
            return Fact(name, args, isNegated, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum"))
        }

        if (content.contains(" is not ")) {
            val parts = content.split(" is not ", ignoreCase = true)
            return Fact(parts[1].trim(), listOf(parts[0].trim()), !isNegated, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum"))
        } else if (content.contains(" не является ")) {
            val parts = content.split(" не является ", ignoreCase = true)
            return Fact(parts[1].trim(), listOf(parts[0].trim()), !isNegated, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum"))
        } else if (content.contains(" не есть ")) {
            val parts = content.split(" не есть ", ignoreCase = true)
            return Fact(parts[1].trim(), listOf(parts[0].trim()), !isNegated, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum"))
        } else if (content.contains(" is ")) {
            val parts = content.split(" is ", ignoreCase = true)
            return Fact(parts[1].trim(), listOf(parts[0].trim()), isNegated, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum"))
        } else if (content.contains(" является ")) {
            val parts = content.split(" является ", ignoreCase = true)
            return Fact(parts[1].trim(), listOf(parts[0].trim()), isNegated, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum"))
        } else if (content.contains(" есть ")) {
            val parts = content.split(" есть ", ignoreCase = true)
            return Fact(parts[1].trim(), listOf(parts[0].trim()), isNegated, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum"))
        }

        return Fact(content, listOf("субъект"), isNegated, lineNum, DerivationTrace("Аксиомы/Дескрипторы", listOf(lineNum), emptyList(), "Объявлено на строке $lineNum"))
    }

    data class ParseResult(
        val initialFacts: List<Fact>,
        val initialClassRelations: List<ClassRelation>,
        val rules: List<Rule>,
        val queries: List<Query>,
        val errors: List<String>
    )

    // ВЫВОД ЗАКЛЮЧЕНИЙ И ДЕДУКТИВНОЕ ЗАКРЫТИЕ
    fun runInference(parsed: ParseResult): InferenceResult {
        val factsMap = parsed.initialFacts.associateBy { it.toNormalizedString() }.toMutableMap()
        val classMap = parsed.initialClassRelations.associateBy { it.toNormalizedKey() }.toMutableMap()

        val logs = java.lang.StringBuilder()
        logs.append("=== ИНИЦИАЛИЗАЦИЯ ЛОГИЧЕСКОГО ВЫВОДА ===\n")
        logs.append("Считано истинных фактов из базы: ${parsed.initialFacts.size}\n")
        logs.append("Считано категориальных связей классов: ${parsed.initialClassRelations.size}\n")
        logs.append("Считано дедуктивных правил: ${parsed.rules.size}\n\n")

        if (parsed.errors.isNotEmpty()) {
            logs.append("--- ПРЕДУПРЕЖДЕНИЯ СИНТАКСИСА ---\n")
            parsed.errors.forEach { logs.append("! $it\n") }
            logs.append("\n")
        }

        var iteration = 1
        var changed = true
        val maxIterations = 10 

        while (changed && iteration <= maxIterations) {
            changed = false
            logs.append("--- ЭТАП ДЕДУКЦИИ (ИТЕРАЦИЯ $iteration) ---\n")
            val factsBefore = factsMap.size
            val classesBefore = classMap.size

            // 1. Классическая дедукция и транзитивность подмножеств
            val currentRelations = classMap.values.toList()
            for (r1 in currentRelations) {
                for (r2 in currentRelations) {
                    if (r1 is ClassRelation.All && r2 is ClassRelation.All) {
                        if (r1.superclass.lowercase() == r2.subclass.lowercase() && r1.subclass.lowercase() != r2.superclass.lowercase()) {
                            val derived = ClassRelation.All(
                                r1.subclass,
                                r2.superclass,
                                derivation = DerivationTrace(
                                    ruleName = "Силлогизм: Barbara (Транзитивность)",
                                    parentLines = listOfNotNull(r1.sourceLine, r2.sourceLine),
                                    verboseExplanation = "Так как (все ${r1.subclass} суть ${r1.superclass}) и (все ${r2.subclass} суть ${r2.superclass}), мы выводим транзитивно (все ${r1.subclass} суть ${r2.superclass})."
                                )
                            )
                            val key = derived.toNormalizedKey()
                            if (!classMap.containsKey(key)) {
                                classMap[key] = derived
                                changed = true
                                logs.append("⊢ Выведена транзитивность классов: $derived\n")
                            }
                        }
                    }

                    // Симметрия равенства классов
                    if (r1 is ClassRelation.Equal) {
                        val sym = ClassRelation.Equal(
                            r1.classB, r1.classA, r1.sourceLine,
                            DerivationTrace("Симметрия эквивалентности классов", listOfNotNull(r1.sourceLine), emptyList(), "Равенство множеств симметрично")
                        )
                        if (!classMap.containsKey(sym.toNormalizedKey())) {
                            classMap[sym.toNormalizedKey()] = sym
                            changed = true
                        }

                        val sub1 = ClassRelation.All(
                            r1.classA, r1.classB, r1.sourceLine,
                            DerivationTrace("Эквивалентность -> Подмножество", listOfNotNull(r1.sourceLine), emptyList(), "Так как класс ${r1.classA} = ${r1.classB}")
                        )
                        val sub2 = ClassRelation.All(
                            r1.classB, r1.classA, r1.sourceLine,
                            DerivationTrace("Эквивалентность -> Подмножество", listOfNotNull(r1.sourceLine), emptyList(), "Так как класс ${r1.classA} = ${r1.classB}")
                        )
                        if (!classMap.containsKey(sub1.toNormalizedKey())) { classMap[sub1.toNormalizedKey()] = sub1; changed = true }
                        if (!classMap.containsKey(sub2.toNormalizedKey())) { classMap[sub2.toNormalizedKey()] = sub2; changed = true }
                    }

                    // Симметрия несовместимости классов
                    if (r1 is ClassRelation.No) {
                        val symNo = ClassRelation.No(
                            r1.classB, r1.classA, r1.sourceLine,
                            DerivationTrace("Симметричное непересечение множеств", listOfNotNull(r1.sourceLine), emptyList(), "Ни один A не есть B => ни один B не есть A")
                        )
                        if (!classMap.containsKey(symNo.toNormalizedKey())) {
                            classMap[symNo.toNormalizedKey()] = symNo
                            changed = true
                        }
                    }

                    // Силлогизм Celarent: если ни один B не есть C, и все A суть B => ни один A не есть C
                    if (r1 is ClassRelation.No && r2 is ClassRelation.All) {
                        if (r2.superclass.lowercase() == r1.classA.lowercase()) {
                            val derived = ClassRelation.No(
                                r2.subclass,
                                r1.classB,
                                derivation = DerivationTrace(
                                    "Силлогизм: Celarent",
                                    listOfNotNull(r1.sourceLine, r2.sourceLine),
                                    emptyList(),
                                    "Учитывая (все ${r2.subclass} суть ${r2.superclass}) и (ни один ${r1.classA} не есть ${r1.classB}), следует умозаключение (ни один ${r2.subclass} не есть ${r1.classB})."
                                )
                            )
                            if (!classMap.containsKey(derived.toNormalizedKey())) {
                                classMap[derived.toNormalizedKey()] = derived
                                changed = true
                                logs.append("⊢ Выведен силлогизм Celarent: $derived\n")
                            }
                        }
                    }

                    // Силлогизм Darii: если все B суть C, и некоторые A суть B => некоторые A суть C
                    if (r1 is ClassRelation.All && r2 is ClassRelation.Some) {
                        if (r1.subclass.lowercase() == r2.classB.lowercase()) {
                            val derived = ClassRelation.Some(
                                r2.classA,
                                r1.superclass,
                                derivation = DerivationTrace(
                                    "Силлогизм: Darii",
                                    listOfNotNull(r1.sourceLine, r2.sourceLine),
                                    emptyList(),
                                    "Учитывая (все ${r1.subclass} суть ${r1.superclass}) и (некоторые ${r2.classA} суть ${r2.classB}), выводится (некоторые ${r2.classA} суть ${r1.superclass})."
                                )
                            )
                            if (!classMap.containsKey(derived.toNormalizedKey())) {
                                classMap[derived.toNormalizedKey()] = derived
                                changed = true
                                logs.append("⊢ Выведен силлогизм Darii: $derived\n")
                            }
                        } else if (r1.subclass.lowercase() == r2.classA.lowercase()) {
                            val derived = ClassRelation.Some(
                                r2.classB,
                                r1.superclass,
                                derivation = DerivationTrace(
                                    "Силлогизм: Darii",
                                    listOfNotNull(r1.sourceLine, r2.sourceLine),
                                    emptyList(),
                                    "Учитывая (все ${r1.subclass} суть ${r1.superclass}) и (некоторые ${r2.classA} суть ${r2.classB}), выводится (некоторые ${r2.classB} суть ${r1.superclass})."
                                )
                            )
                            if (!classMap.containsKey(derived.toNormalizedKey())) {
                                classMap[derived.toNormalizedKey()] = derived
                                changed = true
                                logs.append("⊢ Выведен силлогизм Darii: $derived\n")
                            }
                        }
                    }
                }
            }

            // 2. Дедукция принадлежности индивидов к классам
            val currentFacts = factsMap.values.toList()
            for (f in currentFacts) {
                if (f.args.size == 1 && !f.isNegative) {
                    val individual = f.args[0]
                    val currentClass = f.name

                    // Универсальная спецификация (подмножества): x ∈ A, все A суть B => x ∈ B
                    for (rel in classMap.values) {
                        if (rel is ClassRelation.All && rel.subclass.lowercase() == currentClass.lowercase()) {
                            val derivedFact = Fact(
                                rel.superclass,
                                listOf(individual),
                                isNegative = false,
                                derivation = DerivationTrace(
                                    "Универсальная спецификация",
                                    listOfNotNull(f.sourceLine, rel.sourceLine),
                                    listOf("Факт: $f", "Подкласс: $rel"),
                                    "Так как $individual является $currentClass и все $currentClass суть ${rel.superclass}, то $individual является ${rel.superclass}."
                                )
                            )
                            val key = derivedFact.toNormalizedString()
                            if (!factsMap.containsKey(key)) {
                                factsMap[key] = derivedFact
                                changed = true
                                logs.append("⊢ Выведено членство класса: $derivedFact\n")
                            }
                        }

                        // Исключение по несовместимости классов: x ∈ B, ни один A не есть B => x ∉ A
                        if (rel is ClassRelation.No) {
                            if (rel.classB.lowercase() == currentClass.lowercase()) {
                                val derivedFact = Fact(
                                    rel.classA,
                                    listOf(individual),
                                    isNegative = true,
                                    derivation = DerivationTrace(
                                        "Исключение по несовместимости классов",
                                        listOfNotNull(f.sourceLine, rel.sourceLine),
                                        listOf("Факт: $f", "Связь: $rel"),
                                        "Так как $individual является $currentClass и ни один ${rel.classA} не есть $currentClass, то $individual не является ${rel.classA}."
                                    )
                                )
                                val key = derivedFact.toNormalizedString()
                                if (!factsMap.containsKey(key)) {
                                    factsMap[key] = derivedFact
                                    changed = true
                                    logs.append("⊢ Выведено отрицание членства: $derivedFact\n")
                                }
                            } else if (rel.classA.lowercase() == currentClass.lowercase()) {
                                val derivedFact = Fact(
                                    rel.classB,
                                    listOf(individual),
                                    isNegative = true,
                                    derivation = DerivationTrace(
                                        "Исключение по несовместимости классов",
                                        listOfNotNull(f.sourceLine, rel.sourceLine),
                                        listOf("Факт: $f", "Связь: $rel"),
                                        "Так как $individual является $currentClass и ни один $currentClass не есть ${rel.classB}, то $individual не является ${rel.classB}."
                                    )
                                )
                                val key = derivedFact.toNormalizedString()
                                if (!factsMap.containsKey(key)) {
                                    factsMap[key] = derivedFact
                                    changed = true
                                    logs.append("⊢ Выведено отрицание членства: $derivedFact\n")
                                }
                            }
                        }
                    }

                    // Экзистенциальное обобщение:
                    // Если Сократ является А и Сократ является Б => некоторые А суть Б
                    for (f2 in currentFacts) {
                        if (f2.args.size == 1 && !f2.isNegative && f2.args[0] == individual && f2.name != currentClass) {
                            val derived = ClassRelation.Some(
                                currentClass, f2.name,
                                derivation = DerivationTrace(
                                    "Индукция пересечения (экзистенциальная)",
                                    listOfNotNull(f.sourceLine, f2.sourceLine),
                                    listOf("Утверждение 1: $f", "Утверждение 2: $f2"),
                                    "Индивид '$individual' принадлежит как '$currentClass', так и '${f2.name}', что доказывает непустоту их пересечения."
                                )
                            )
                            val key = derived.toNormalizedKey()
                            if (!classMap.containsKey(key)) {
                                classMap[key] = derived
                                changed = true
                                logs.append("⊢ Доказана теорема пересечения классов: $derived\n")
                            }
                        }
                    }
                }
            }

            // 3. Абстрактная дедукция по правилам вывода (унификация правил Хорна)
            for (rule in parsed.rules) {
                val unifiedBindings = matchConditions(rule.conditions, factsMap.values.toList(), emptyMap())
                for (binding in unifiedBindings) {
                    val instantiatedConsequence = substitute(rule.consequence, binding)
                    val key = instantiatedConsequence.toNormalizedString()
                    if (!factsMap.containsKey(key)) {
                        val details = rule.conditions.map { cond ->
                            val substCond = substitute(cond, binding)
                            factsMap[substCond.toNormalizedString()]?.toString() ?: substCond.toString()
                        }
                        val matchedLines = rule.conditions.mapNotNull { cond ->
                            val substCond = substitute(cond, binding)
                            factsMap[substCond.toNormalizedString()]?.sourceLine
                        }

                        val derivedFact = instantiatedConsequence.copy(
                            derivation = DerivationTrace(
                                ruleName = "Правило логики вывода (Строка ${rule.sourceLine})",
                                parentLines = listOfNotNull(rule.sourceLine) + matchedLines,
                                parentDetails = details,
                                verboseExplanation = "Применено дедуктивное правило Хорна '${rule}' с подстановкой: $binding на посылках { ${details.joinToString(", ")} }."
                            )
                        )
                        factsMap[key] = derivedFact
                        changed = true
                        logs.append("⊢ По дедуктивному правилу на строке ${rule.sourceLine}: $derivedFact\n")
                    }
                }
            }

            if (factsMap.size == factsBefore && classMap.size == classesBefore) {
                changed = false
            } else {
                iteration++
            }
        }

        logs.append("\n=== ЗАТЯЖКА/НАСЫЩЕНИЕ БАЗЫ ЗАВЕРШЕНО ЗА $iteration ИТЕРАЦИЙ ===\n")
        logs.append("Итоговый объем знаний базы: доказанных фактов — ${factsMap.size}, утверждений классов — ${classMap.size}.\n\n")

        // 4. Решение запросов
        val queryResults = mutableListOf<QueryResult>()
        for (q in parsed.queries) {
            val qText = q.text.trim()
            val lowerQ = qText.lowercase()

            if ((lowerQ.startsWith("all ") && lowerQ.contains(" are ")) ||
                (lowerQ.startsWith("все ") && (lowerQ.contains(" суть ") || lowerQ.contains(" являются ")))) {
                
                val isEn = lowerQ.startsWith("all ")
                val sep = if (isEn) " are " else if (lowerQ.contains(" суть ")) " суть " else " являются "
                val startOffset = if (isEn) 4 else 4
                val pair = qText.substring(startOffset).split(sep, ignoreCase = true)
                val s = pair[0].trim()
                val p = pair[1].trim()
                val dummyRelation = ClassRelation.All(s, p)
                val resolvedRel = classMap[dummyRelation.toNormalizedKey()]
                if (resolvedRel != null) {
                    queryResults.add(QueryResult(qText, true, formatProofChain(resolvedRel.derivation, factsMap, classMap)))
                } else {
                    queryResults.add(QueryResult(qText, false, "Лемма (все $s суть $p) не выводима из текущих посылок."))
                }
            } else if ((lowerQ.startsWith("some ") && lowerQ.contains(" are ")) ||
                       (lowerQ.startsWith("некоторые ") && (lowerQ.contains(" суть ") || lowerQ.contains(" являются ")))) {
                
                val isEn = lowerQ.startsWith("some ")
                val sep = if (isEn) " are " else if (lowerQ.contains(" суть ")) " суть " else " являются "
                val startOffset = if (isEn) 5 else 9
                val pair = qText.substring(startOffset).split(sep, ignoreCase = true)
                val s = pair[0].trim()
                val p = pair[1].trim()
                val dummyRelation = ClassRelation.Some(s, p)
                val resolvedRel = classMap[dummyRelation.toNormalizedKey()]
                if (resolvedRel != null) {
                    queryResults.add(QueryResult(qText, true, formatProofChain(resolvedRel.derivation, factsMap, classMap)))
                } else {
                    queryResults.add(QueryResult(qText, false, "Лемма (некоторые $s суть $p) не доказана."))
                }
            } else if ((lowerQ.startsWith("no ") && lowerQ.contains(" are ")) ||
                       ((lowerQ.startsWith("ни один ") || lowerQ.startsWith("ни одна ") || lowerQ.startsWith("ни одно ")) && 
                        (lowerQ.contains(" не суть ") || lowerQ.contains(" не является ") || lowerQ.contains(" не есть ")))) {
                
                val isEn = lowerQ.startsWith("no ")
                val sep = if (isEn) " are " else if (lowerQ.contains(" не суть ")) " не суть " else if (lowerQ.contains(" не является ")) " не является " else " не есть "
                val startOffset = if (isEn) 3 else if (lowerQ.startsWith("ни один ")) 8 else 7
                val pair = qText.substring(startOffset).split(sep, ignoreCase = true)
                val s = pair[0].trim()
                val p = pair[1].trim()
                val dummyRelation = ClassRelation.No(s, p)
                val resolvedRel = classMap[dummyRelation.toNormalizedKey()]
                if (resolvedRel != null) {
                    queryResults.add(QueryResult(qText, true, formatProofChain(resolvedRel.derivation, factsMap, classMap)))
                } else {
                    queryResults.add(QueryResult(qText, false, "Гипотеза (ни один $s не есть $p) опровергнута или недоказуема."))
                }
            } else if (qText.contains("?") || qText.split(" ").any { isVariable(it) }) {
                // Запрос с переменными (например, ?Кто является Мыслителем)
                val templateFact = parseFactString(qText, q.sourceLine ?: 0)
                val bindingsFound = mutableListOf<Map<String, String>>()
                val proofStrings = mutableListOf<String>()

                for (potentialGroundFact in factsMap.values) {
                    val matchingBinding = unify(templateFact, potentialGroundFact, emptyMap())
                    if (matchingBinding != null) {
                        bindingsFound.add(matchingBinding)
                        proofStrings.add("--- Найденная подстановка: $matchingBinding ---\n" + formatProofChain(potentialGroundFact.derivation, factsMap, classMap))
                    }
                }

                if (bindingsFound.isNotEmpty()) {
                    queryResults.add(QueryResult(qText, true, proofStrings.joinToString("\n\n")))
                } else {
                    queryResults.add(QueryResult(qText, false, "Отсутствуют истинные замены, удовлетворяющие логическому шаблону: $qText"))
                }
            } else {
                // Сингулярный атомарный запрос
                val queryFact = parseFactString(qText, q.sourceLine ?: 0)
                val resolvedFact = factsMap[queryFact.toNormalizedString()]
                if (resolvedFact != null && resolvedFact.isNegative == queryFact.isNegative) {
                    queryResults.add(QueryResult(qText, true, formatProofChain(resolvedFact.derivation, factsMap, classMap)))
                } else {
                    queryResults.add(QueryResult(qText, false, "Утверждение ($qText) не доказано на основе текущих аксиом."))
                }
            }
        }

        return InferenceResult(factsMap.values.toList(), classMap.values.toList(), queryResults, logs.toString())
    }

    private fun unify(template: Fact, ground: Fact, bindings: Map<String, String>): Map<String, String>? {
        if (template.name.lowercase() != ground.name.lowercase()) return null
        if (template.args.size != ground.args.size) return null
        if (template.isNegative != ground.isNegative) return null

        val newBindings = bindings.toMutableMap()
        for (i in template.args.indices) {
            val tArg = template.args[i]
            val gArg = ground.args[i]

            if (isVariable(tArg)) {
                val existing = newBindings[tArg]
                if (existing != null) {
                    if (existing != gArg) return null
                } else {
                    newBindings[tArg] = gArg
                }
            } else {
                if (tArg.lowercase() != gArg.lowercase()) return null
            }
        }
        return newBindings
    }

    private fun matchConditions(
        conditions: List<Fact>,
        allFacts: List<Fact>,
        currentBindings: Map<String, String>
    ): List<Map<String, String>> {
        if (conditions.isEmpty()) return listOf(currentBindings)

        val firstCond = conditions.first()
        val remainingConds = conditions.drop(1)
        val matches = mutableListOf<Map<String, String>>()

        val substitutedFirst = substitute(firstCond, currentBindings)

        for (fact in allFacts) {
            val binding = unify(substitutedFirst, fact, currentBindings)
            if (binding != null) {
                matches.addAll(matchConditions(remainingConds, allFacts, binding))
            }
        }
        return matches
    }

    private fun substitute(fact: Fact, bindings: Map<String, String>): Fact {
        val newArgs = fact.args.map { arg ->
            bindings[arg] ?: arg
        }
        return fact.copy(args = newArgs)
    }

    private fun formatProofChain(
        trace: DerivationTrace?,
        factsMap: Map<String, Fact>,
        classMap: Map<String, ClassRelation>,
        visited: MutableSet<String> = mutableSetOf(),
        depth: Int = 0
    ): String {
        if (trace == null) return "  Индуктивно заложено в аксиоматический базис."
        val indent = "  ".repeat(depth)

        val sb = java.lang.StringBuilder()
        sb.append("${indent}↳ [ДОКАЗАНО по правилу: ${trace.ruleName}]\n")
        sb.append("${indent}  Логическое толкование: ${trace.verboseExplanation}\n")

        if (trace.parentDetails.isNotEmpty()) {
            sb.append("${indent}  Использованные посылки:\n")
            trace.parentDetails.forEach { sb.append("${indent}    • $it\n") }
        }

        for (parentLine in trace.parentLines) {
            val matchingFact = factsMap.values.find { it.sourceLine == parentLine && it.derivation != null }
            if (matchingFact != null) {
                val valStr = matchingFact.toNormalizedString()
                if (!visited.contains(valStr)) {
                    visited.add(valStr)
                    sb.append("\n${indent}  Прослеживаем посылку [Строка $parentLine]: $matchingFact\n")
                    sb.append(formatProofChain(matchingFact.derivation, factsMap, classMap, visited, depth + 1))
                }
            } else {
                val matchingClass = classMap.values.find { it.sourceLine == parentLine && it.derivation != null }
                if (matchingClass != null) {
                    val valStr = matchingClass.toNormalizedKey()
                    if (!visited.contains(valStr)) {
                        visited.add(valStr)
                        sb.append("\n${indent}  Прослеживаем посылку [Строка $parentLine]: $matchingClass\n")
                        sb.append(formatProofChain(matchingClass.derivation, factsMap, classMap, visited, depth + 1))
                    }
                }
            }
        }

        return sb.toString()
    }
}

data class QueryResult(
    val queryText: String,
    val isTrue: Boolean,
    val proofChain: String
)

data class InferenceResult(
    val derivedFacts: List<Fact>,
    val derivedClassRelations: List<ClassRelation>,
    val queryResults: List<QueryResult>,
    val traceLog: String
)

