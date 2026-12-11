package main.kotlin.org.conflearnlang

import java.io.File
import kotlin.system.exitProcess

private const val EXIT_ERROR = 1

/**
 * Точка входа в утилиту командной строки для трансляции конфигурационного языка в XML.
 */
fun main(args: Array<String>) {
    val (inputPath, outputPath) = parseCliArgs(args)
    val inputFile = File(inputPath)
    if (!inputFile.exists() || !inputFile.isFile) {
        fail("Входной файл не найден: $inputPath")
    }

    try {
        val source = inputFile.readText(Charsets.UTF_8)
        val xml = Translator().translate(source)
        File(outputPath).writeText(xml, Charsets.UTF_8)
        println("Трансляция успешно завершена: $outputPath")
    } catch (e: ConfigSyntaxException) {
        fail("Синтаксическая ошибка [строка ${e.line}, позиция ${e.column}]: ${e.message}")
    } catch (e: Exception) {
        fail("Ошибка выполнения: ${e.message}")
    }
}

private fun parseCliArgs(args: Array<String>): Pair<String, String> {
    var inputPath: String? = null
    var outputPath: String? = null
    var index = 0

    while (index < args.size) {
        when (args[index]) {
            "-i", "--input" -> inputPath = readArgValue(args, ++index, "-i")
            "-o", "--output" -> outputPath = readArgValue(args, ++index, "-o")
            else -> fail("Неизвестный ключ командной строки: ${args[index]}")
        }
        index++
    }

    if (inputPath == null || outputPath == null) {
        fail("Использование: run -i <входной_файл> -o <выходной_файл.xml>")
    }
    return inputPath to outputPath
}

private fun readArgValue(args: Array<String>, index: Int, flag: String): String {
    if (index >= args.size) {
        fail("Не указан путь после ключа $flag")
    }
    return args[index]
}

private fun fail(message: String): Nothing {
    System.err.println(message)
    exitProcess(EXIT_ERROR)
}
