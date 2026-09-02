package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.codegen.util.JNI.jniType
import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType

internal fun CEmitter.emitArrayLoad(expr: Expr.ArrayLoad, result: GeneratedExpr, out: StringBuilder): String {
    val array = emitExpr(expr.array, out)
    val index = emitExpr(expr.index, out)

    result.setup += array.setup
    result.setup += index.setup

    val arrayType = expr.array.type as ValueType.Array
    val elementType = arrayType.elementType

    if (elementType is ValueType.Object || elementType is ValueType.Array) {
        result.value =
            "(${elementType.cType()})(*env)->GetObjectArrayElement(env, ${array.value}, ${index.value})"
        return result.value
    }

    val temp = nextTemp()
    val cType = elementType.cType()
    val jniType = elementType.jniType()

    result.setup += """
    $cType $temp;
    (*env)->Get${jniType}ArrayRegion(
        env,
        ${array.value},
        ${index.value},
        1,
        &$temp
    );
    """.trimIndent()

    result.value = temp

    return result.value
}

internal fun CEmitter.emitNewArray(expr: Expr.NewArray, result: GeneratedExpr, out: StringBuilder): String {
    val length = emitExpr(
        expr.length,
        out
    )

    // TODO: This can probably be summarised to `New${type}Array`, not sure why I didn't! --- via ValueType.jniValue()
    return when (val type = expr.elementType) {
        ValueType.Boolean ->
            "(*env)->NewBooleanArray(env, $length)"

        ValueType.Byte ->
            "(*env)->NewByteArray(env, $length)"

        ValueType.Char ->
            "(*env)->NewCharArray(env, $length)"

        ValueType.Short ->
            "(*env)->NewShortArray(env, $length)"

        ValueType.Int ->
            "(*env)->NewIntArray(env, $length)"

        ValueType.Float ->
            "(*env)->NewFloatArray(env, $length)"

        ValueType.Long ->
            "(*env)->NewLongArray(env, $length)"

        ValueType.Double ->
            "(*env)->NewDoubleArray(env, $length)"

        is ValueType.Object ->
            "(*env)->NewObjectArray(env, $length, (*env)->FindClass(env, \"${type.internalName}\"), NULL)"

        else ->
            error(
                "Invalid primitive array element type: ${expr.elementType}"
            )
    }
}

internal fun CEmitter.emitMultiNewArray(expr: Expr.MultiNewArray, result: GeneratedExpr, out: StringBuilder): String {
    require(expr.dimensions.size == 2) { // TODO: Recursion to support greater dimensions
        "Only 2D MULTIANEWARRAY is currently supported"
    }

    fun descriptor(type: ValueType): String =
        when (type) {
            ValueType.Boolean -> "Z"
            ValueType.Byte -> "B"
            ValueType.Char -> "C"
            ValueType.Short -> "S"
            ValueType.Int -> "I"
            ValueType.Float -> "F"
            ValueType.Long -> "J"
            ValueType.Double -> "D"
            is ValueType.Object -> "L${type.internalName};"
            is ValueType.Array -> "[${descriptor(type.elementType)}"
            else -> error("Unsupported type: $type")
        }

    val rows = emitExpr(expr.dimensions[0], out)
    val cols = emitExpr(expr.dimensions[1], out)

    result.setup += rows.setup
    result.setup += cols.setup

    val outerElementType = expr.arrayType.elementType as ValueType.Array
    val innerElementType = outerElementType.elementType
    val arrayDescriptor = descriptor(outerElementType)

    val newInnerArray = when (innerElementType) {
        ValueType.Boolean -> "(*env)->NewBooleanArray(env, ${cols.value})"
        ValueType.Byte -> "(*env)->NewByteArray(env, ${cols.value})"
        ValueType.Char -> "(*env)->NewCharArray(env, ${cols.value})"
        ValueType.Short -> "(*env)->NewShortArray(env, ${cols.value})"
        ValueType.Int -> "(*env)->NewIntArray(env, ${cols.value})"
        ValueType.Float -> "(*env)->NewFloatArray(env, ${cols.value})"
        ValueType.Long -> "(*env)->NewLongArray(env, ${cols.value})"
        ValueType.Double -> "(*env)->NewDoubleArray(env, ${cols.value})"
        is ValueType.Object ->
            "(*env)->NewObjectArray(env, ${cols.value}, (*env)->FindClass(env, \"${innerElementType.internalName}\"), NULL)"
        else -> error("Unsupported inner element type: $innerElementType")
    }

    val outer = nextTemp()

    result.setup += """
jobjectArray $outer = (*env)->NewObjectArray(
    env,
    ${rows.value},
    (*env)->FindClass(env, "$arrayDescriptor"),
    NULL
);

for (jsize i = 0; i < ${rows.value}; i++) {
    jobject inner = (jobject)$newInnerArray;
    (*env)->SetObjectArrayElement(env, $outer, i, inner);
    (*env)->DeleteLocalRef(env, inner);
}
""".trimIndent()

    result.value = outer
    return result.value
}