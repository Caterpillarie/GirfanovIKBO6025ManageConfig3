package main.kotlin.org.conflearnlang

import kotlin.math.abs

private const val BINARY_OPERANDS_COUNT = 2
private const val EXPECTED_RESULT_STACK_SIZE = 1

/**
 * Узлы абстрактного синтаксического дерева (значения конфигурации).
 */
sealed interface ConfigValue {
    /** Числовое значение с плавающей точкой. */
    data class NumberVal(val value: Double) : ConfigValue

    /** Строковое значение. */
    data class StringVal(val value: String) : ConfigValue

    /** Список значений. */
    data class ListVal(val items: List<ConfigValue>) : ConfigValue
}

/**
 * Синтаксический анализатор и вычислитель константных постфиксных выражений.
 */
class Parser(private val tokens: List<Token>) {
    private var current = 0
    private val constants = linkedMapOf<String, ConfigValue>()
    private val standaloneValues = mutableListOf<ConfigValue>()

    /**
     * Выполняет разбор списка токенов в таблицу констант и список корневых значений.
     */
    fun parse(): Pair<Map<String, ConfigValue>, List<ConfigValue>> {
        while (!isAtEnd()) {
            if (check(TokenType.SET)) {
                parseSetStatement()
            } else {
                standaloneValues.add(parseValue())
            }
        }
        return constants to standaloneValues
    }

    private fun parseSetStatement() {
        advance()
        val nameToken = consume(TokenType.IDENT, "Ожидалось имя константы после 'set'")
        consume(TokenType.EQUALS, "Ожидался '=' после '${nameToken.lexeme}'")
        constants[nameToken.lexeme] = parseValue()
    }

    private fun parseValue(): ConfigValue {
        val token = peek()
        return when (token.type) {
            TokenType.NUMBER -> ConfigValue.NumberVal(advance().lexeme.toDouble())
            TokenType.STRING -> ConfigValue.StringVal(advance().lexeme)
            TokenType.LIST -> parseList()
            TokenType.LBRACE -> evaluatePostfixExpression()
            TokenType.IDENT -> resolveConstant(advance())
            else -> throw ConfigSyntaxException(
                "Неожиданный токен '${token.lexeme}'",
                token.line,
                token.column
            )
        }
    }

    private fun resolveConstant(token: Token): ConfigValue {
        return constants[token.lexeme] ?: throw ConfigSyntaxException(
            "Неизвестная константа '${token.lexeme}'",
            token.line,
            token.column
        )
    }

    private fun parseList(): ConfigValue.ListVal {
        advance()
        consume(TokenType.LPAREN, "Ожидалась '(' после 'list'")
        val items = mutableListOf<ConfigValue>()

        if (!check(TokenType.RPAREN)) {
            items.add(parseValue())
            while (match(TokenType.COMMA)) {
                items.add(parseValue())
            }
        }
        consume(TokenType.RPAREN, "Ожидалась ')' в конце списка")
        return ConfigValue.ListVal(items)
    }

    private fun evaluatePostfixExpression(): ConfigValue {
        val openBrace = advance()
        val stack = ArrayDeque<ConfigValue>()

        while (!isAtEnd() && !check(TokenType.RBRACE)) {
            processPostfixToken(advance(), stack)
        }
        consume(TokenType.RBRACE, "Не закрыто выражение '}'", openBrace)

        if (stack.size != EXPECTED_RESULT_STACK_SIZE) {
            throw ConfigSyntaxException(
                "Некорректное постфиксное выражение",
                openBrace.line,
                openBrace.column
            )
        }
        return stack.removeLast()
    }

    private fun processPostfixToken(token: Token, stack: ArrayDeque<ConfigValue>) {
        when (token.type) {
            TokenType.NUMBER -> stack.addLast(ConfigValue.NumberVal(token.lexeme.toDouble()))
            TokenType.STRING -> stack.addLast(ConfigValue.StringVal(token.lexeme))
            TokenType.IDENT -> stack.addLast(resolveConstant(token))
            TokenType.LIST -> {
                current--
                stack.addLast(parseList())
            }
            TokenType.PLUS -> applyBinaryOp(stack, token, "+") { a, b -> a + b }
            TokenType.MINUS -> applyBinaryOp(stack, token, "-") { a, b -> a - b }
            TokenType.MULT -> applyBinaryOp(stack, token, "*") { a, b -> a * b }
            TokenType.ABS -> applyAbs(stack, token)
            else -> throw ConfigSyntaxException(
                "Недопустимый элемент '${token.lexeme}' в выражении",
                token.line,
                token.column
            )
        }
    }

    private fun applyAbs(stack: ArrayDeque<ConfigValue>, token: Token) {
        if (stack.isEmpty()) {
            throw ConfigSyntaxException(
                "Недостаточно операндов для abs()",
                token.line,
                token.column
            )
        }
        val arg = stack.removeLast() as? ConfigValue.NumberVal
            ?: throw ConfigSyntaxException(
                "Функция abs() требует число",
                token.line,
                token.column
            )
        stack.addLast(ConfigValue.NumberVal(abs(arg.value)))
    }

    private fun applyBinaryOp(
        stack: ArrayDeque<ConfigValue>,
        token: Token,
        opSymbol: String,
        op: (Double, Double) -> Double
    ) {
        if (stack.size < BINARY_OPERANDS_COUNT) {
            throw ConfigSyntaxException(
                "Недостаточно операндов для '$opSymbol'",
                token.line,
                token.column
            )
        }
        val right = popNumber(stack, token, opSymbol)
        val left = popNumber(stack, token, opSymbol)
        stack.addLast(ConfigValue.NumberVal(op(left, right)))
    }

    private fun popNumber(
        stack: ArrayDeque<ConfigValue>,
        token: Token,
        opSymbol: String
    ): Double {
        val item = stack.removeLast() as? ConfigValue.NumberVal
            ?: throw ConfigSyntaxException(
                "Операция '$opSymbol' применима только к числам",
                token.line,
                token.column
            )
        return item.value
    }

    private fun match(type: TokenType): Boolean {
        if (!check(type)) return false
        advance()
        return true
    }

    private fun consume(type: TokenType, message: String, fallback: Token = peek()): Token {
        if (check(type)) return advance()
        throw ConfigSyntaxException(message, fallback.line, fallback.column)
    }

    private fun check(type: TokenType): Boolean = !isAtEnd() && peek().type == type
    private fun advance(): Token = tokens[current++]
    private fun isAtEnd(): Boolean = peek().type == TokenType.EOF
    private fun peek(): Token = tokens[current]
}
