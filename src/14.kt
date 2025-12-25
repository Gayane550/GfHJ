import java.io.File

fun main() {
    val file = File("C:\\Users\\10230941\\Documents\\test14.txt") // Оригинальный путь

    // Фаза добавления строк
    val linesList = mutableListOf<String>()

    // Проверяем, существует ли файл и читаем существующие строки
    if (file.exists()) {
        linesList.addAll(file.readLines().filter { it.isNotBlank() })
    }

    // Цикл добавления новых строк
    while (true) {
        println("Желаете добавить строку в файл? (да/нет)")
        val answer = readln().lowercase()

        if (answer == "да") {
            println("Введите строку:")
            val strr = readln().trim()

            // Проверяем, что строка не пустая
            if (strr.isNotEmpty()) {
                linesList.add(strr)
                println("Строка добавлена.")
            } else {
                println("Строка не может быть пустой.")
            }
        } else if (answer == "нет") {
            break
        } else {
            println("Пожалуйста, ответьте 'да' или 'нет'.")
        }
    }

    // Записываем все строки в файл (без пустых строк в начале и конце)
    if (linesList.isNotEmpty()) {
        file.writeText(linesList.joinToString("\n"))
    } else {
        file.writeText("")
    }

    // Выводим статистику и содержимое файла
    if (linesList.isNotEmpty()) {
        println("\n=== Содержимое файла ===")
        linesList.forEachIndexed { index, line ->
            println("${index + 1}: $line")
        }

        val totalLines = linesList.size
        println("\nОбщее количество строк в файле: $totalLines")

        // Считаем количество слов в каждой строке
        val wordCounts = linesList.map { line ->
            line.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
        }

        val minWords = wordCounts.minOrNull() ?: 0
        val maxWords = wordCounts.maxOrNull() ?: 0

        println("Минимальное количество слов в строке: $minWords")
        println("Максимальное количество слов в строке: $maxWords")

        // Фаза замены строки
        println("\nЖелаете изменить строку? (да/нет)")
        val changeAnswer = readln().lowercase()

        if (changeAnswer == "да") {
            println("Введите номер строки (1 - $totalLines):")
            val lineNumber = readln().toIntOrNull()

            if (lineNumber != null && lineNumber in 1..totalLines) {
                println("Введите новую строку:")
                val newLine = readln().trim()

                if (newLine.isNotEmpty()) {
                    // Заменяем строку
                    linesList[lineNumber - 1] = newLine

                    // Записываем обновленные данные в файл
                    file.writeText(linesList.joinToString("\n"))

                    println("\n=== Файл после изменения ===")

                    // Выводим обновленный файл с количеством слов
                    linesList.forEachIndexed { index, line ->
                        val wordsCount = line.trim().split("\\s+".toRegex())
                            .filter { it.isNotEmpty() }.size
                        println("${index + 1}: $line (слов: $wordsCount)")
                    }
                } else {
                    println("Ошибка: строка не может быть пустой.")
                }
            } else {
                println("Ошибка: некорректный номер строки.")
            }
        } else if (changeAnswer != "нет") {
            println("Некорректный ответ.")
        }

        // Финальный вывод информации о количестве слов в каждой строке
        println("\n=== Количество слов в каждой строке ===")
        linesList.forEachIndexed { index, line ->
            val wordsCount = line.trim().split("\\s+".toRegex())
                .filter { it.isNotEmpty() }.size
            println("Строка ${index + 1}: $wordsCount слов")
        }
    } else {
        println("Файл пуст.")
    }
}