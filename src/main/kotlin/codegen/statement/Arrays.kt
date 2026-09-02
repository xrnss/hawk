package club.rnss.codegen.statement

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.JNI.jniType
import club.rnss.ir.expr.ValueType
import club.rnss.ir.stmt.Statement
import kotlin.text.appendLine

internal fun CEmitter.emitArrayStore(stmt: Statement.ArrayStore, out: StringBuilder) {
    val array = emitExpr(stmt.array, out)
    val index = emitExpr(stmt.index, out)
    val value = emitExpr(stmt.value, out)

    emitExprSetup(array, out)
    emitExprSetup(index, out)
    emitExprSetup(value, out)

    val tempName = "arrayValue${nextTemp()}"

    val arrayType = stmt.array.type as ValueType.Array
    val elementType = arrayType.elementType

    if (elementType is ValueType.Object || elementType is ValueType.Array) {
        out.appendLine(
            "    (*env)->SetObjectArrayElement(env, ${array.value}, ${index.value}, ${value.value});"
        )
    } else {
        val jniType = elementType.jniType()
        val cType = elementType.cType()

        out.appendLine("    $cType $tempName = ${value.value};")
        out.appendLine(
            "    (*env)->Set${jniType}ArrayRegion(env, ${array.value}, ${index.value}, 1, &$tempName);"
        )
    }
}