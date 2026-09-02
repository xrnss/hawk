package club.rnss.codegen.statement

import club.rnss.codegen.CEmitter
import club.rnss.ir.cfg.Condition
import club.rnss.ir.stmt.Statement
import kotlin.text.appendLine

internal fun CEmitter.emitJumpIf(statement: Statement.JumpIf, out: StringBuilder) {
    val condition = when (statement.condition) {
        is Condition.IsReferenceEqual ->
            "(${emitExpr(statement.condition.left, out)} == ${emitExpr(statement.condition.right, out)})"

        is Condition.IsReferenceNotEqual ->
            "(${emitExpr(statement.condition.left, out)} != ${emitExpr(statement.condition.right, out)})"

        is Condition.IsEqualToZero ->
            "(${emitExpr(statement.condition.value, out)} == 0)"

        is Condition.IsNotEqualToZero ->
            "(${emitExpr(statement.condition.value, out)} != 0)"

        is Condition.IsLessThanZero ->
            "(${emitExpr(statement.condition.value, out)} < 0)"

        is Condition.IsGreaterThanOrEqualToZero ->
            "(${emitExpr(statement.condition.value, out)} >= 0)"

        is Condition.IsGreaterThanZero ->
            "(${emitExpr(statement.condition.value, out)} > 0)"

        is Condition.IsLessThanOrEqualToZero ->
            "(${emitExpr(statement.condition.value, out)} <= 0)"

        is Condition.IsEqual ->
            "(${emitExpr(statement.condition.left, out)} == " +
                    "${emitExpr(statement.condition.right, out)})"

        is Condition.IsNotEqual ->
            "(${emitExpr(statement.condition.left, out)} != " +
                    "${emitExpr(statement.condition.right, out)})"

        is Condition.IsLessThan ->
            "(${emitExpr(statement.condition.left, out)} < " +
                    "${emitExpr(statement.condition.right, out)})"

        is Condition.IsGreaterThanOrEqual ->
            "(${emitExpr(statement.condition.left, out)} >= " +
                    "${emitExpr(statement.condition.right, out)})"

        is Condition.IsGreaterThan ->
            "(${emitExpr(statement.condition.left, out)} > " +
                    "${emitExpr(statement.condition.right, out)})"

        is Condition.IsLessThanOrEqual ->
            "(${emitExpr(statement.condition.left, out)} <= " +
                    "${emitExpr(statement.condition.right, out)})"

        is Condition.IsNull ->
            "(${emitExpr(statement.condition.value, out)} == NULL)"

        is Condition.IsNotNull ->
            "(${emitExpr(statement.condition.value, out)} != NULL)"
    }
    
    out.appendLine(
        "    if (${condition}) goto label${statement.target};"
    )
}