package club.rnss.codegen.statement

import club.rnss.codegen.CEmitter
import club.rnss.ir.stmt.Statement
import kotlin.text.appendLine

internal fun CEmitter.emitStoreLocal(stmt: Statement.StoreLocal, out: StringBuilder)  {
    val expr = emitExpr(
        stmt.value,
        out
    )

    emitExprSetup(expr, out)

    var slot = if (isStatic) 0 else 1
    val argument = run {
        argumentTypes.forEachIndexed { argIndex, type ->
            if (slot == stmt.index) {
                return@run "arg$argIndex"
            }
            slot += type.size
        }

        return@run null
    }

    if (argument != null) {
        out.appendLine("    $argument = ${expr.value};")
    } else {
        out.appendLine("    local${stmt.index} = ${expr.value};")
    }
}