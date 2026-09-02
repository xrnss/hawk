package club.rnss.ir.stmt

import club.rnss.ir.cfg.Condition
import club.rnss.ir.cfg.ExceptionHandler
import club.rnss.ir.expr.Expr

sealed interface Statement {
    data class StoreLocal(
        val index: Int,
        val value: Expr
    ) : Statement {
        override fun toString(): String =
            "local$index = $value"
    }

    data class Expression(
        val expression: Expr
    ) : Statement {
        override fun toString(): String =
            expression.toString()
    }

    data class Return(
        val value: Expr?
    ) : Statement {
        override fun toString(): String =
            if (value == null) {
                "return"
            } else {
                "return $value"
            }
    }

    data class JumpIf(
        val condition: Condition,
        val target: Int
    ) : Statement

    data class Label(
        val id: Int
    ) : Statement

    data class Goto(
        val target: Int
    ) : Statement

    data class PutField(
        val owner: String,
        val name: String,
        val descriptor: String,
        val obj: Expr,
        val value: Expr
    ) : Statement

    data class PutStaticField(
        val owner: String,
        val name: String,
        val descriptor: String,
        val value: Expr
    ) : Statement

    data class ArrayStore(
        val array: Expr,
        val index: Expr,
        val value: Expr
    ) : Statement

    data class Switch(
        val value: Expr,
        val min: Int,
        val max: Int,
        val targets: List<Int>,
        val defaultTarget: Int
    ) : Statement

    data class LookupSwitch(
        val value: Expr,
        val keys: List<Int>,
        val targets: List<Int>,
        val defaultTarget: Int
    ) : Statement

    data class Throw(
        val exception: Expr
    ) : Statement

    data class ExceptionDispatch(
        val handlers: List<ExceptionHandler>
    ) : Statement

    data class MonitorEnter(
        val obj: Expr
    ) : Statement

    data class MonitorExit(
        val obj: Expr
    ) : Statement
}

fun Statement.expressions(): List<Expr> = buildList {
    when (this@expressions) {
        is Statement.StoreLocal -> add(value)
        is Statement.Return -> value?.let(::add)
        is Statement.Throw -> add(exception)
        is Statement.Switch -> add(value)
        is Statement.LookupSwitch -> add(value)
        is Statement.ArrayStore -> {
            add(array)
            add(index)
            add(value)
        }
        is Statement.PutField -> {
            add(obj)
            add(value)
        }
        is Statement.PutStaticField -> add(value)
        is Statement.MonitorEnter -> add(obj)
        is Statement.MonitorExit -> add(obj)
        is Statement.Expression -> add(expression)

        is Statement.Goto,
        is Statement.Label,
        is Statement.JumpIf,
        is Statement.ExceptionDispatch -> {}
    }
}