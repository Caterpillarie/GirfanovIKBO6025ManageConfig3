package main.kotlin.org.conflearnlang

private val SINGLE_CHAR_TOKENS = mapOf(
    '=' to TokenType.EQUALS,
    ',' to TokenType.COMMA,
    '(' to TokenType.LPAREN,
    ')' to TokenType.RPAREN,
    '{' to TokenType.LBRACE,
    '}' to TokenType.RBRACE,
    '+' to TokenType.PLUS,
    '*' to TokenType.MULT
)

private val KEYWORDS = mapOf(
    "set" to TokenType.SET,
    "list" to TokenType.LIST
)

/**
 * Типы лексем учебного конфигурационного языка.
 */
enum class TokenType {
    SET, LIST, ABS, IDENT, NUMBER, STRING,
    EQUALS, COMMA, LPAREN, RPAREN, LBRACE, RBRACE,
    PLUS, MINUS, MULT, EOF
}

/**
 * Представление лексемы с координатами в исходном тексте.
 */
data class Token(
    val type: TokenType,
    val lexeme: String,
    val line: Int,
    val column: Int
)

/**
 * Исключение, выбрасываемое при обнаружении синтаксической или лексической ошибки.
 */
class ConfigSyntaxException(
    message: String,
    val line: Int,
    val column: Int
) : RuntimeException(message)

/**
 * Лексический анализатор входного текста конфигурации.
 */
class Lexer(private val input: String) {
    private var pos = 0
    private var line = 1
    private var column = 1

    /**
     * Разбивает входную строку на последовательность токенов.
     */
    fun tokenize(): List<Token> {
        val tokens = mutableListOf<Token>()
        while (pos < input.length) {
            val token = nextToken()
            if (token != null) {
                tokens.add(token)
            }
        }
        tokens.add(Token(TokenType.EOF, "", line, column))
        return tokens
    }

    private fun nextToken(): Token? {
        val ch = input[pos]
        if (ch.isWhitespace()) {
            skipWhitespace()
            return null
        }
        SINGLE_CHAR_TOKENS[ch]?.let { return singleChar(it) }
        return when {
            ch == '-' -> readMinusOrNegative()
            ch == '\'' -> readString()
            ch.isDigit() -> readNumber(isNegative = false)
            ch.isLetter() -> readWord()
            else -> throw ConfigSyntaxException("Недопустимый символ '$ch'", line, column)
        }
    }

    private fun skipWhitespace() {
        if (input[pos] == '\n') {
            line++
            column = 1
        } else {
            column++
        }
        pos++
    }

    private fun readMinusOrNegative(): Token {
        val nextIndex = pos + 1
        val isNegativeNumber = nextIndex < input.length && input[nextIndex].isDigit()
        return if (isNegativeNumber) {
            readNumber(isNegative = true)
        } else {
            singleChar(TokenType.MINUS)
        }
    }

    private fun singleChar(type: TokenType): Token {
        val token = Token(type, input[pos].toString(), line, column)
        pos++
        column++
        return token
    }

    private fun readString(): Token {
        val startLine = line
        val startCol = column
        advanceChar()
        val sb = StringBuilder()
        while (pos < input.length && input[pos] != '\'') {
            if (input[pos] == '\n') {
                throw ConfigSyntaxException("Незакрытая строка", startLine, startCol)
            }
            sb.append(advanceChar())
        }
        if (pos >= input.length) {
            throw ConfigSyntaxException("Незакрытая строковая константа", startLine, startCol)
        }
        advanceChar()
        return Token(TokenType.STRING, sb.toString(), startLine, startCol)
    }

    private fun readNumber(isNegative: Boolean): Token {
        val startLine = line
        val startCol = column
        val sb = StringBuilder()
        if (isNegative) {
            sb.append(advanceChar())
        }
        appendDigits(sb)
        if (pos >= input.length || input[pos] != '.') {
            throw ConfigSyntaxException(
                "Ожидалась точка в числе '$sb' (формат \\d+\\.\\d*)",
                startLine,
                startCol
            )
        }
        sb.append(advanceChar())
        appendDigits(sb)
        return Token(TokenType.NUMBER, sb.toString(), startLine, startCol)
    }

    private fun appendDigits(sb: StringBuilder) {
        while (pos < input.length && input[pos].isDigit()) {
            sb.append(advanceChar())
        }
    }

    private fun readWord(): Token {
        val startLine = line
        val startCol = column
        val sb = StringBuilder()
        while (pos < input.length && input[pos].isLetterOrDigit()) {
            validateAsciiAlphaNum(input[pos])
            sb.append(advanceChar())
        }
        val word = sb.toString()
        if (word == "abs") {
            return readAbsCall(startLine, startCol)
        }
        val type = KEYWORDS[word] ?: TokenType.IDENT
        return Token(type, word, startLine, startCol)
    }

    private fun readAbsCall(startLine: Int, startCol: Int): Token {
        val nextIndex = pos + 1
        val hasParens = nextIndex < input.length && input[pos] == '(' && input[nextIndex] == ')'
        if (!hasParens) {
            throw ConfigSyntaxException("Ожидался вызов функции 'abs()'", startLine, startCol)
        }
        advanceChar()
        advanceChar()
        return Token(TokenType.ABS, "abs()", startLine, startCol)
    }

    private fun validateAsciiAlphaNum(ch: Char) {
        val isAscii = ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9'
        if (!isAscii) {
            throw ConfigSyntaxException("Недопустимый символ '$ch' в имени", line, column)
        }
    }

    private fun advanceChar(): Char {
        val ch = input[pos]
        pos++
        column++
        return ch
    }
}
