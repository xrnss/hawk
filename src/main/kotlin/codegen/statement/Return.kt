package club.rnss.codegen.statement

import club.rnss.codegen.CEmitter
import club.rnss.ir.stmt.Statement
import kotlin.text.appendLine

internal fun CEmitter.emitReturn(statement: Statement.Return, out: StringBuilder) {
    if (statement.value == null) {
        out.appendLine("    return;")
    } else {
        val result = emitExpr(statement.value, out)
        emitExprSetup(result, out)
        out.appendLine("    return ${result.value};")
    }
}