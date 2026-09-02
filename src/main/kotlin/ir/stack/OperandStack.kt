package club.rnss.ir.stack

import club.rnss.ir.expr.Expr

class OperandStack {
    private val values = ArrayDeque<Expr>()

    fun push(value: Expr) {
        values.addLast(value)
    }

    fun clear() {
        values.clear()
    }

    fun values(): List<Expr> =
        values.toList()

    fun copy(): OperandStack {
        val copy = OperandStack()

        values.forEach(copy::push)

        return copy
    }

    fun pop(): Expr {
        check(values.isNotEmpty()) {
            "Stack is empty"
        }

        return values.removeLast()
    }

    fun size(): Int = values.size

    fun peek(): Expr {
        return values.lastOrNull()
            ?: error("Stack is empty")
    }

    fun replace(indexFromTop: Int, value: Expr) {
        val index = values.lastIndex - indexFromTop

        require(index in values.indices) {
            "Stack is too small to replace index $indexFromTop from top"
        }

        values[index] = value
    }
}