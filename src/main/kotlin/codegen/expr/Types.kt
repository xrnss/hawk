package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.ir.expr.Expr

internal fun CEmitter.emitInstanceOf(expr: Expr.InstanceOf, result: GeneratedExpr, out: StringBuilder): String {
    val value = emitExpr(expr.value, out)

    return """
                (*env)->IsInstanceOf(
                    env,
                    $value,
                    (*env)->FindClass(env, "${expr.targetType.internalName}")
                )
                """.trimIndent()
}

internal fun CEmitter.emitCast(expr: Expr.Cast, result: GeneratedExpr, out: StringBuilder): String {
    val value = emitExpr(expr.value, out)
    val target = expr.targetType.cType()

    return "(($target)$value)"
}