package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.ir.expr.Expr
import org.objectweb.asm.Type

internal fun CEmitter.emitStringConstant(expr: Expr.StringConstant, result: GeneratedExpr, out: StringBuilder): String {
    val escaped = expr.value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t")

    return "(*env)->NewStringUTF(env, \"$escaped\")"
}

internal fun CEmitter.emitLocal(expr: Expr.Local, result: GeneratedExpr, out: StringBuilder): String {
    return localName(expr.index, argumentTypes, isStatic)
}

private fun localName(
    index: Int,
    argumentTypes: Array<Type>,
    isStatic: Boolean
): String {
    if (!isStatic && index == 0) return "self"

    var slot = if (isStatic) 0 else 1

    argumentTypes.forEachIndexed { argIndex, type ->
        if (slot == index) {
            return "arg$argIndex"
        }

        slot += type.size   // int=1, long/double=2
    }

    return "local$index"
}