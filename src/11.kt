import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*

enum class Priority { HIGH, MEDIUM, LOW }

data class Task(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val priority: Priority,
    val dueDate: String,
    val isCompleted: Boolean = false,
    val createdAt: String
) {
    fun toFileFormat(): String =
        "$id|$title|$description|$category|$priority|$dueDate|$isCompleted|$createdAt"

    override fun toString(): String {
        val status = if (isCompleted) "✓" else "○"
        return """
        ID: $id [$status]
        Задача: $title
        Описание: $description
        Категория: $category
        Приоритет: ${priority.name}
        Срок: $dueDate
        Создано: $createdAt
        """.trimIndent()
    }
}

class TaskManager {
    private val tasks = mutableListOf<Task>()
    private var nextId = 1
    private val file = File("tasks.txt")

    init {
        loadTasks()
    }

    // Основные операции
    fun addTask(title: String, description: String, category: String, priority: Priority, dueDate: String) {
        val task = Task(
            id = nextId++,
            title = title,
            description = description,
            category = category,
            priority = priority,
            dueDate = dueDate,
            createdAt = LocalDate.now().toString()
        )
        tasks.add(task)
        saveTasks()
        println("Задача добавлена (ID: ${task.id})")
    }

    fun deleteTask(id: Int): Boolean {
        val task = findTaskById(id)
        return if (task != null) {
            tasks.remove(task)
            saveTasks()
            println("Задача ID:$id удалена")
            true
        } else {
            println("Задача с ID:$id не найдена")
            false
        }
    }

    fun markAsCompleted(id: Int) {
        val task = findTaskById(id)
        if (task != null && !task.isCompleted) {
            val updatedTask = task.copy(isCompleted = true)
            tasks[tasks.indexOf(task)] = updatedTask
            saveTasks()
            println("Задача ID:$id отмечена как выполненная")
        }
    }

    // Поиск
    fun searchByTitle(title: String): List<Task> =
        tasks.filter { it.title.contains(title, ignoreCase = true) }

    fun searchByCategory(category: String): List<Task> =
        tasks.filter { it.category.equals(category, ignoreCase = true) }

    fun searchByPriority(priority: Priority): List<Task> =
        tasks.filter { it.priority == priority }

    // Фильтрация
    fun getActiveTasks(): List<Task> = tasks.filter { !it.isCompleted }
    fun getCompletedTasks(): List<Task> = tasks.filter { it.isCompleted }

    fun getOverdueTasks(): List<Task> {
        val today = LocalDate.now()
        return tasks.filter {
            !it.isCompleted && LocalDate.parse(it.dueDate).isBefore(today)
        }
    }

    // Сортировка
    fun sortByCreationDate(): List<Task> = tasks.sortedBy { it.createdAt }
    fun sortByDueDate(): List<Task> = tasks.sortedBy { it.dueDate }

    fun sortByPriority(): List<Task> {
        val order = mapOf(Priority.HIGH to 1, Priority.MEDIUM to 2, Priority.LOW to 3)
        return tasks.sortedBy { order[it.priority] }
    }

    // Статистика
    fun getStatistics() {
        println("\n=== СТАТИСТИКА ===")
        println("Всего задач: ${tasks.size}")
        println("Выполнено: ${tasks.count { it.isCompleted }}")
        println("Активных: ${tasks.count { !it.isCompleted }}")
        println("Просрочено: ${getOverdueTasks().size}")

        println("\nПо приоритетам:")
        Priority.values().forEach { p ->
            val count = tasks.count { it.priority == p }
            println("  ${p.name}: $count")
        }

        println("\nПо категориям:")
        tasks.groupBy { it.category }.forEach { (category, taskList) ->
            val completed = taskList.count { it.isCompleted }
            println("  $category: ${taskList.size} (выполнено: $completed)")
        }
    }

    // Вспомогательные методы
    fun getAllTasks(): List<Task> = tasks.toList()
    fun findTaskById(id: Int): Task? = tasks.find { it.id == id }
    fun getCategories(): List<String> = tasks.map { it.category }.distinct()

    // Работа с файлом
    private fun loadTasks() {
        if (file.exists()) {
            file.readLines().forEach { line ->
                parseTask(line)?.let { task ->
                    tasks.add(task)
                    nextId = maxOf(nextId, task.id + 1)
                }
            }
            println("Загружено ${tasks.size} задач")
        }
    }

    private fun saveTasks() {
        val content = tasks.joinToString("\n") { it.toFileFormat() }
        file.writeText(content)
    }

    private fun parseTask(line: String): Task? {
        val parts = line.split("|")
        if (parts.size == 8) {
            return Task(
                id = parts[0].toInt(),
                title = parts[1],
                description = parts[2],
                category = parts[3],
                priority = Priority.valueOf(parts[4]),
                dueDate = parts[5],
                isCompleted = parts[6].toBoolean(),
                createdAt = parts[7]
            )
        }
        return null
    }
}

fun main() {
    val scanner = Scanner(System.`in`)
    val taskManager = TaskManager()

    while (true) {
        println("\n=== TO-DO LIST ===")
        println("1. Показать все задачи")
        println("2. Добавить задачу")
        println("3. Найти задачу")
        println("4. Отметить как выполненную")
        println("5. Удалить задачу")
        println("6. Статистика")
        println("7. Сортировка")
        println("0. Выход")
        print("Выберите действие: ")

        when (scanner.nextInt()) {
            1 -> showTasks(taskManager, scanner)
            2 -> addTask(taskManager, scanner)
            3 -> searchTask(taskManager, scanner)
            4 -> markComplete(taskManager, scanner)
            5 -> deleteTask(taskManager, scanner)
            6 -> taskManager.getStatistics()
            7 -> sortTasks(taskManager, scanner)
            0 -> {
                println("Выход из программы.")
                return
            }
            else -> println("Неверный выбор")
        }

        scanner.nextLine()
        println("\nНажмите Enter для продолжения...")
        scanner.nextLine()
    }
}

// Функции меню
fun showTasks(manager: TaskManager, scanner: Scanner) {
    println("\n1. Все задачи")
    println("2. Активные задачи")
    println("3. Выполненные задачи")
    println("4. Просроченные задачи")
    print("Выберите: ")

    val tasks = when (scanner.nextInt()) {
        1 -> manager.getAllTasks()
        2 -> manager.getActiveTasks()
        3 -> manager.getCompletedTasks()
        4 -> manager.getOverdueTasks()
        else -> emptyList()
    }

    if (tasks.isEmpty()) {
        println("Задачи не найдены")
    } else {
        tasks.forEach { println(it) }
    }
}

fun addTask(manager: TaskManager, scanner: Scanner) {
    scanner.nextLine()

    print("Название задачи: ")
    val title = scanner.nextLine()

    print("Описание: ")
    val description = scanner.nextLine()

    print("Категория: ")
    val category = scanner.nextLine()

    println("Приоритет (1-HIGH, 2-MEDIUM, 3-LOW): ")
    val priority = when (scanner.nextInt()) {
        1 -> Priority.HIGH
        2 -> Priority.MEDIUM
        3 -> Priority.LOW
        else -> Priority.MEDIUM
    }

    scanner.nextLine()
    print("Срок выполнения (гггг-мм-дд): ")
    val dueDate = scanner.nextLine()

    manager.addTask(title, description, category, priority, dueDate)
}

fun searchTask(manager: TaskManager, scanner: Scanner) {
    println("\n1. По названию")
    println("2. По категории")
    println("3. По приоритету")
    print("Выберите: ")

    scanner.nextLine()
    val tasks = when (scanner.nextInt()) {
        1 -> {
            scanner.nextLine()
            print("Введите название: ")
            val query = scanner.nextLine()
            manager.searchByTitle(query)
        }
        2 -> {
            scanner.nextLine()
            print("Введите категорию: ")
            val category = scanner.nextLine()
            manager.searchByCategory(category)
        }
        3 -> {
            println("Приоритет (1-HIGH, 2-MEDIUM, 3-LOW): ")
            val priority = when (scanner.nextInt()) {
                1 -> Priority.HIGH
                2 -> Priority.MEDIUM
                3 -> Priority.LOW
                else -> Priority.MEDIUM
            }
            manager.searchByPriority(priority)
        }
        else -> emptyList()
    }

    if (tasks.isEmpty()) {
        println("Задачи не найдены")
    } else {
        tasks.forEach { println(it) }
    }
}

fun markComplete(manager: TaskManager, scanner: Scanner) {
    print("Введите ID задачи: ")
    val id = scanner.nextInt()
    manager.markAsCompleted(id)
}

fun deleteTask(manager: TaskManager, scanner: Scanner) {
    print("Введите ID задачи: ")
    val id = scanner.nextInt()
    manager.deleteTask(id)
}

fun sortTasks(manager: TaskManager, scanner: Scanner) {
    println("\n1. По дате создания")
    println("2. По сроку выполнения")
    println("3. По приоритету")
    print("Выберите: ")

    val tasks = when (scanner.nextInt()) {
        1 -> manager.sortByCreationDate()
        2 -> manager.sortByDueDate()
        3 -> manager.sortByPriority()
        else -> emptyList()
    }

    if (tasks.isEmpty()) {
        println("Задачи не найдены")
    } else {
        tasks.forEach { println(it) }
    }
}
