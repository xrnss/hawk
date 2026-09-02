package club.rnss.codegen.statement

import club.rnss.codegen.CEmitter
import club.rnss.ir.stmt.Statement
import java.io.OutputStream
import kotlin.text.appendLine

internal fun CEmitter.emitMonitorEnter(stmt: Statement.MonitorEnter, out: StringBuilder) {
    val expr = emitExpr(stmt.obj, out)
    emitExprSetup(expr, out)
    out.appendLine("    (*env)->MonitorEnter(env, ${expr.value});")
}

internal fun CEmitter.emitMonitorExit(stmt: Statement.MonitorExit, out: StringBuilder) {
    val expr = emitExpr(stmt.obj, out)
    emitExprSetup(expr, out)
    out.appendLine("    (*env)->MonitorExit(env, ${expr.value});")
}