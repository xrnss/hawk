package club.rnss.codegen.statement

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.JNI.jniType
import club.rnss.ir.expr.valueType
import club.rnss.ir.stmt.Statement
import org.objectweb.asm.Type

internal fun CEmitter.emitPutField(statement: Statement.PutField, out: StringBuilder) {
    val type = Type.getType(statement.descriptor).valueType().jniType()

    val objectExpression = emitExpr(statement.obj, out)
    val valueExpression = emitExpr(statement.value, out)

    out.appendLine("""
        (*env)->Set${type}Field(
            env,
            $objectExpression,
            (*env)->GetFieldID(
                env,
                (*env)->FindClass(env, "${statement.owner}"),
                "${statement.name}",
                "${statement.descriptor}"
            ),
            $valueExpression
        );
    """.trimIndent())
}

internal fun CEmitter.emitPutStaticField(statement: Statement.PutStaticField, out: StringBuilder) {
    val type = Type.getType(statement.descriptor).valueType().jniType()

    val valueExpression = emitExpr(statement.value, out)
    emitExprSetup(valueExpression, out)

    out.appendLine("""
        (*env)->SetStatic${type}Field(
            env,
            (*env)->FindClass(env, "${statement.owner}"),
            (*env)->GetStaticFieldID(
                env,
                (*env)->FindClass(env, "${statement.owner}"),
                "${statement.name}",
                "${statement.descriptor}"
            ),
            $valueExpression
        );
    """.trimIndent())
}