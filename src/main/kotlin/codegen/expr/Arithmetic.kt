package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.ir.expr.Expr

internal fun CEmitter.emitArithmetic(
    expr: Expr,
    result: GeneratedExpr,
    out: StringBuilder
): String {
    fun binary(leftExpr: Expr, rightExpr: Expr, op: String): String {
        val left = emitExpr(leftExpr, out)
        val right = emitExpr(rightExpr, out)

        result.setup += left.setup
        result.setup += right.setup

        return "(${left.value} $op ${right.value})"
    }

    return when (expr) {
        is Expr.Add -> binary(expr.left, expr.right, "+")
        is Expr.Sub -> binary(expr.left, expr.right, "-")
        is Expr.Mul -> binary(expr.left, expr.right, "*")
        is Expr.Div -> binary(expr.left, expr.right, "/")
        is Expr.Rem -> binary(expr.left, expr.right, "%")
        is Expr.And -> binary(expr.left, expr.right, "&")
        is Expr.Or  -> binary(expr.left, expr.right, "|")
        is Expr.Xor -> binary(expr.left, expr.right, "^")
        is Expr.Shl -> binary(expr.left, expr.right, "<<")
        is Expr.Shr -> binary(expr.left, expr.right, ">>")
        is Expr.UShr -> binary(expr.left, expr.right, ">>")

        is Expr.Neg -> {
            val value = emitExpr(expr.value, out)
            result.setup += value.setup
            "(-${value.value})"
        }

        else -> error("Not an arithmetic expression")
    }
}