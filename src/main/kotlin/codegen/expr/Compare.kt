package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.ir.expr.CompareMode
import club.rnss.ir.expr.Expr

internal fun CEmitter.emitComparison(expr: Expr.Compare, result: GeneratedExpr,out: StringBuilder): String {
    val left = emitExpr(expr.left, out)
    val right = emitExpr(expr.right, out)

    return when (expr.mode) {
        CompareMode.LONG ->
            "(($left < $right) ? -1 : (($left > $right) ? 1 : 0))"

        CompareMode.FLOAT_L,
        CompareMode.DOUBLE_L ->
            "(($left != $left || $right != $right) ? -1 : (($left < $right) ? -1 : (($left > $right) ? 1 : 0)))"

        CompareMode.FLOAT_G,
        CompareMode.DOUBLE_G ->
            "(($left != $left || $right != $right) ? 1 : (($left < $right) ? -1 : (($left > $right) ? 1 : 0)))"
    }
}