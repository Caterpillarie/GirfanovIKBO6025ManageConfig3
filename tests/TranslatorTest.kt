import main.kotlin.org.conflearnlang.ConfigSyntaxException
import main.kotlin.org.conflearnlang.Translator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/**
 * Модульные тесты для проверки всех конструкций учебного языка и обработки ошибок.
 */
class TranslatorTest {
    private val translator = Translator()

    /**
     * Проверяет трансляцию чисел, строк и объявлений констант.
     */
    @Test
    fun testNumbersStringsAndConstants() {
        val input = """
            set port = 8080.
            set ratio = 0.75
            set host = 'localhost'
        """.trimIndent()

        val expected = """
            <?xml version="1.0" encoding="UTF-8"?>
            <config>
              <port>8080.0</port>
              <ratio>0.75</ratio>
              <host>localhost</host>
            </config>
        """.trimIndent()

        assertEquals(expected, translator.translate(input))
    }

    /**
     * Проверяет вложенные массивы list(...) со смешанными типами значений.
     */
    @Test
    fun testNestedListsAndMixedTypes() {
        val input = """
            set matrix = list(
                list(1.0, 2.0),
                list('text', list(3.5, 4.))
            )
        """.trimIndent()

        val expected = """
            <?xml version="1.0" encoding="UTF-8"?>
            <config>
              <matrix>
                <item>
                  <item>1.0</item>
                  <item>2.0</item>
                </item>
                <item>
                  <item>text</item>
                  <item>
                    <item>3.5</item>
                    <item>4.0</item>
                  </item>
                </item>
              </matrix>
            </config>
        """.trimIndent()

        assertEquals(expected, translator.translate(input))
    }

    /**
     * Проверяет постфиксные выражения (+, -, *, abs()) и их вложенность в массивы.
     */
    @Test
    fun testPostfixExpressionsAndFunctions() {
        val input = """
            set base = 10.0
            set offset = -25.0
            set sumVal = {base 5.0 +}
            set calcVal = {base 3.0 - 2.0 *}
            set absVal = {offset abs()}
            set nested = list({base 2.0 *}, list({-7.5 abs()}))
        """.trimIndent()

        val expected = """
            <?xml version="1.0" encoding="UTF-8"?>
            <config>
              <base>10.0</base>
              <offset>-25.0</offset>
              <sumVal>15.0</sumVal>
              <calcVal>14.0</calcVal>
              <absVal>25.0</absVal>
              <nested>
                <item>20.0</item>
                <item>
                  <item>7.5</item>
                </item>
              </nested>
            </config>
        """.trimIndent()

        assertEquals(expected, translator.translate(input))
    }

    /**
     * Проверяет экранирование XML-спецсимволов и пустые списки.
     */
    @Test
    fun testEmptyListAndXmlEscaping() {
        val input = """
            set empty = list()
            set special = 'a < b & c > d'
        """.trimIndent()

        val expected = """
            <?xml version="1.0" encoding="UTF-8"?>
            <config>
              <empty/>
              <special>a &lt; b &amp; c &gt; d</special>
            </config>
        """.trimIndent()

        assertEquals(expected, translator.translate(input))
    }

    /**
     * Проверяет генерацию исключений при лексических и синтаксических ошибках.
     */
    @Test
    fun testSyntaxErrors() {
        assertSyntaxError("set a = 42")
        assertSyntaxError("set s = 'unclosed")
        assertSyntaxError("set x = {unknown 1.0 +}")
        assertSyntaxError("set x = {1.0 +}")
        assertSyntaxError("set 1badName = 1.0")
        assertSyntaxError("set x = {'str' 1.0 +}")
    }

    private fun assertSyntaxError(invalidSource: String) {
        assertThrows(ConfigSyntaxException::class.java) {
            translator.translate(invalidSource)
        }
    }
}
