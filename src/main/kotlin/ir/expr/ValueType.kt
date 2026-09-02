package club.rnss.ir.expr

import org.objectweb.asm.Type
import org.objectweb.asm.tree.MethodNode

sealed interface ValueType {
    data object Int : ValueType
    data object Boolean : ValueType
    data object Byte : ValueType
    data object Char : ValueType
    data object Short : ValueType
    data object Long : ValueType
    data object Float : ValueType
    data object Double : ValueType

    data class Object(
        val internalName: String
    ) : ValueType

    data class Array(
        val elementType: ValueType
    ) : ValueType

    data object Null : ValueType
    data object Void : ValueType

    fun valueType(type: Type): ValueType =
        when (type.sort) {
            Type.BOOLEAN -> Boolean
            Type.BYTE -> Byte
            Type.CHAR -> Char
            Type.SHORT -> Short
            Type.INT -> Int
            Type.LONG -> Long
            Type.FLOAT -> Float
            Type.DOUBLE -> Double

            Type.OBJECT ->
                Object(type.internalName)

            Type.ARRAY -> {
                val nested = Type.getType(type.descriptor.substring(1))
                Array(valueType(nested))
            }

                Type.VOID ->
                    Void

            else ->
                error("Unsupported type: $type")
        }

    fun defaultCValue(): String =
        when (this) {
            Int,
            Boolean,
            Byte,
            Char,
            Short -> "0"

            Long -> "0L"
            Float -> "0.0f"
            Double -> "0.0"

            is Object,
            is Array,
            Null -> "NULL"

            Void -> error("Void local")
        }

    fun defaultJReturn(): String =
         when (this) {
            Void -> "return;"
            Boolean -> "return JNI_FALSE;"
            Byte, Char, Short, Int -> "return 0;"
            Long -> "return 0L;"
            Float -> "return 0.0f;"
            Double -> "return 0.0;"
            is Array, is Object, Null -> "return null;"
         }


    fun cType(): String =
        when (this) {
            Int -> "jint"
            Boolean -> "jboolean"
            Byte -> "jbyte"
            Char -> "jchar"
            Short -> "jshort"
            Long -> "jlong"
            Float -> "jfloat"
            Double -> "jdouble"

            is Array -> cArrayType()

            is Object,
            Null -> "jobject"

            Void -> "void"
        }

    fun cArrayType(): String =
        if (this is Array) {
            when (this.elementType) {
                Boolean -> "jbooleanArray"
                Byte -> "jbyteArray"
                Char -> "jcharArray"
                Short -> "jshortArray"
                Int -> "jintArray"
                Float -> "jfloatArray"
                Long -> "jlongArray"
                Double -> "jdoubleArray"

                is Object,
                is Array ->
                    "jobjectArray"

                else ->
                    error("Invalid array element type: ${this.elementType}")
            }
        } else {
            error("Invalid element type for cArrayType: ${this}")
        }
}

internal fun Type.valueType(): ValueType = ValueType.Int.valueType(this)