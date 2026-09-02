package club.rnss.codegen.statement

import club.rnss.codegen.CEmitter
import club.rnss.ir.expr.valueType
import club.rnss.ir.stmt.Statement
import org.objectweb.asm.Type
import kotlin.text.appendLine

internal fun CEmitter.emitThrow(stmt: Statement.Throw, out: StringBuilder) {
    val exception = emitExpr(
        stmt.exception,
        out
    )

    emitExprSetup(exception, out)

    out.appendLine("    (*env)->Throw(env, $exception);")

    // Only return if this throw is leaving the method.
    if (next !is Statement.ExceptionDispatch) {
        out.appendLine("    return ${Type.getReturnType(methodNode.desc).valueType().defaultCValue()};")
    }
}

internal fun CEmitter.emitDispatchException(stmt: Statement.ExceptionDispatch, out: StringBuilder) {
    out.appendLine("    if ((*env)->ExceptionCheck(env)) {")
    out.appendLine("        __caughtException = (*env)->ExceptionOccurred(env);")
    out.appendLine()

    for ((target, exceptionType) in stmt.handlers) {
        val type = exceptionType ?: "java/lang/Throwable"

        out.appendLine("        if ((*env)->IsInstanceOf(")
        out.appendLine("            env,")
        out.appendLine("            __caughtException,")
        out.appendLine("            (*env)->FindClass(env, \"$type\")")
        out.appendLine("        )) {")
        out.appendLine("            (*env)->ExceptionClear(env);")
        out.appendLine("            goto label$target;")
        out.appendLine("        }")
        out.appendLine()
    }

    out.appendLine("    ${Type.getReturnType(methodNode.desc).valueType().defaultJReturn()}")
    out.appendLine("    }")
}