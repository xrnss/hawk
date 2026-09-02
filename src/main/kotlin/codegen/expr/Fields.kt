package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.codegen.util.JNI.jniType
import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.valueType
import org.objectweb.asm.Type

internal fun CEmitter.emitGetField(expr: Expr.GetField, result: GeneratedExpr, out: StringBuilder): String {
    val type = Type.getType(expr.descriptor).valueType().jniType()

    val objectExpression = emitExpr(
        expr.obj,
        out
    )

    return """
        (*env)->Get${type}Field(
            env,
            $objectExpression,
            (*env)->GetFieldID(
                env,
                (*env)->FindClass(env, "${expr.owner}"),
                "${expr.name}",
                "${expr.descriptor}"
            )
        )
    """.trimIndent()
}

internal fun CEmitter.emitGetStaticField(expr: Expr.GetStaticField, result: GeneratedExpr, out: StringBuilder): String {
    val type = Type.getType(expr.descriptor).valueType().jniType()

    return """
        (*env)->GetStatic${type}Field(
            env,
            (*env)->FindClass(env, "${expr.owner}"),
            (*env)->GetStaticFieldID(
                env,
                (*env)->FindClass(env, "${expr.owner}"),
                "${expr.name}",
                "${expr.descriptor}"
            )
        )
    """.trimIndent()
}