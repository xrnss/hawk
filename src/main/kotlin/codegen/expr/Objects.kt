package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.ir.expr.Expr

internal fun CEmitter.emitNewInstance(expr: Expr.NewInstance, result: GeneratedExpr, out: StringBuilder): String {
    val generatedArgs = expr.arguments.map { argument ->
        emitExpr(argument, out)
    }

    generatedArgs.forEach { result.setup += it.setup }

    val tmp = nextTemp()
    val className = expr.owner
    val arguments = generatedArgs.joinToString(", ") { it.value }

    result.setup += """
        jobject $tmp = (*env)->NewObject(
            env,
            (*env)->FindClass(env, "$className"),
            (*env)->GetMethodID(
                env,
                (*env)->FindClass(env, "$className"),
                "<init>",
                "${expr.descriptor}"
            )${if (arguments.isNotEmpty()) ", $arguments" else ""}
        );
        """.trimIndent()

    result.value = tmp
    return result.value
}