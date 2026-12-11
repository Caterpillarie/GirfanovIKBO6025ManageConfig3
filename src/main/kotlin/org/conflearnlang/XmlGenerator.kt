package main.kotlin.org.conflearnlang

import java.util.Locale
import kotlin.collections.iterator

private const val FRACTION_ZERO = 0.0
private const val UNIT_DIVISOR = 1.0
private const val INDENT_STEP = 1
private const val ROOT_CHILD_INDENT = 1

/**
 * Фасад для трансляции текста конфигурации в формат XML.
 */
class Translator {
    /**
     * Преобразует исходный текст на учебном языке в строку XML.
     */
    fun translate(source: String): String {
        val tokens = Lexer(source).tokenize()
        val (constants, standaloneValues) = Parser(tokens).parse()
        return XmlGenerator().generate(constants, standaloneValues)
    }
}

/**
 * Генератор XML-представления из разобранных значений конфигурации.
 */
class XmlGenerator {
    /**
     * Формирует отформатированный XML-документ.
     */
    fun generate(
        constants: Map<String, ConfigValue>,
        standaloneValues: List<ConfigValue>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        sb.appendLine("<config>")

        for ((name, value) in constants) {
            appendElement(sb, name, value, ROOT_CHILD_INDENT)
        }
        for (value in standaloneValues) {
            appendElement(sb, "value", value, ROOT_CHILD_INDENT)
        }

        sb.append("</config>")
        return sb.toString()
    }

    private fun appendElement(
        sb: StringBuilder,
        tagName: String,
        value: ConfigValue,
        indent: Int
    ) {
        val pad = "  ".repeat(indent)
        when (value) {
            is ConfigValue.NumberVal -> sb.appendLine(
                "$pad<$tagName>${formatNum(value)}</$tagName>"
            )
            is ConfigValue.StringVal -> sb.appendLine(
                "$pad<$tagName>${escape(value)}</$tagName>"
            )
            is ConfigValue.ListVal -> appendList(sb, tagName, value, indent)
        }
    }

    private fun appendList(
        sb: StringBuilder,
        tagName: String,
        list: ConfigValue.ListVal,
        indent: Int
    ) {
        val pad = "  ".repeat(indent)
        if (list.items.isEmpty()) {
            sb.appendLine("$pad<$tagName/>")
            return
        }
        sb.appendLine("$pad<$tagName>")
        for (item in list.items) {
            appendElement(sb, "item", item, indent + INDENT_STEP)
        }
        sb.appendLine("$pad</$tagName>")
    }

    private fun formatNum(num: ConfigValue.NumberVal): String {
        return if (num.value % UNIT_DIVISOR == FRACTION_ZERO) {
            String.format(Locale.US, "%.1f", num.value)
        } else {
            num.value.toString()
        }
    }

    private fun escape(str: ConfigValue.StringVal): String =
        str.value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}