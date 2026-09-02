package club.rnss.codegen.statement

import club.rnss.codegen.CEmitter
import club.rnss.ir.stmt.Statement
import kotlin.text.appendLine

internal fun CEmitter.emitSwitch(stmt: Statement.Switch, out: StringBuilder) {
    val value = emitExpr(
        stmt.value,
        out
    )

    out.appendLine("    switch ($value) {")

    for ((i, target) in stmt.targets.withIndex()) {
        out.appendLine("        case ${stmt.min + i}:")
        out.appendLine("            goto label$target;")
    }

    out.appendLine("        default:")
    out.appendLine("            goto label${stmt.defaultTarget};")
    out.appendLine("    }")
}

internal fun CEmitter.emitLookupSwitch(stmt: Statement.LookupSwitch, out: StringBuilder) {
    val value = emitExpr(
        stmt.value,
        out
    )

    out.appendLine("    switch ($value) {")

    for ((i, key) in stmt.keys.withIndex()) {
        out.appendLine("        case $key:")
        out.appendLine("            goto label${stmt.targets[i]};")
    }

    out.appendLine("        default:")
    out.appendLine("            goto label${stmt.defaultTarget};")
    out.appendLine("    }")
}