package club.rnss.codegen.util

import club.rnss.ir.expr.ValueType
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodNode
import kotlin.text.appendLine

object JNI {
    fun generateHeader(out: StringBuilder) {
        out.appendLine("#include <jni.h>")
        out.appendLine("#include <stdint.h>")
    }

    fun generateMethodDeclaration(
        classNode: ClassNode,
        method: MethodNode,
        out: StringBuilder
    ) {
        require(method.name !in setOf("<init>", "<clinit>")) {
            error("Constructors are not supported")
        }

        val params = buildList {
            add("JNIEnv *env")
            add(if ((method.access and Opcodes.ACC_STATIC) != 0) "jclass clazz" else "jobject self")

            Type.getArgumentTypes(method.desc)
                .forEachIndexed { i, type ->
                    add("${type.jniType()} arg$i")
                }
        }

        out.append(buildString {
            appendLine("JNIEXPORT ${Type.getReturnType(method.desc).jniType()} JNICALL")
            appendLine("${classNode.jniMethodName(method)}(")

            params.forEachIndexed { index, parameter ->
                val comma = if (index < params.lastIndex) "," else ""
                appendLine("    $parameter$comma")
            }

            appendLine(") {")
            appendLine("    jthrowable __caughtException = NULL;")
        })
    }

    internal fun String.jniEncoded(): String = buildString {
            for (c in this@jniEncoded) {
                when (c) {
                    '/' -> append('_')   // package separator
                    '_' -> append("_1")  // literal underscore
                    ';' -> append("_2")
                    '[' -> append("_3")
                    else -> append(c)
                }
            }
        }

    internal fun ClassNode.jniMethodName(
        method: MethodNode
    ): String {
        val overloaded = methods.count {
            it.name == method.name &&
                    it.name != "<init>" &&
                    it.name != "<clinit>"
        } > 1

        return buildString {
            append("Java_")
            append(name.jniEncoded())
            append("_")
            append(method.name.jniEncoded())

            if (overloaded) {
                append("__")
                Type.getArgumentTypes(method.desc)
                    .forEach { append(it.jniEncoded()) }
            }
        }
    }

    internal fun Type.jniType(): String =
        when (sort) {
            Type.VOID -> "void"
            Type.BOOLEAN -> "jboolean"
            Type.BYTE -> "jbyte"
            Type.CHAR -> "jchar"
            Type.SHORT -> "jshort"
            Type.INT -> "jint"
            Type.FLOAT -> "jfloat"
            Type.LONG -> "jlong"
            Type.DOUBLE -> "jdouble"

            Type.ARRAY -> when (elementType.sort) {
                Type.BOOLEAN -> "jbooleanArray"
                Type.BYTE -> "jbyteArray"
                Type.CHAR -> "jcharArray"
                Type.SHORT -> "jshortArray"
                Type.INT -> "jintArray"
                Type.FLOAT -> "jfloatArray"
                Type.LONG -> "jlongArray"
                Type.DOUBLE -> "jdoubleArray"
                Type.OBJECT, Type.ARRAY -> "jobjectArray"
                else -> error("Invalid array type: $elementType")
            }

            Type.OBJECT -> "jobject"

            else -> error("Unsupported type: $sort")
        }

    internal fun Type.jniEncoded(): String =
        when (sort) {
            Type.BOOLEAN -> "Z"
            Type.BYTE -> "B"
            Type.CHAR -> "C"
            Type.SHORT -> "S"
            Type.INT -> "I"
            Type.FLOAT -> "F"
            Type.LONG -> "J"
            Type.DOUBLE -> "D"

            Type.ARRAY -> {
                "_3${elementType.jniEncoded()}"
            }

            Type.OBJECT -> {
                "L${internalName.jniEncoded()}_2"
            }

            else -> error("Invalid JNI parameter type: $sort")
        }

    internal fun ValueType.jniType(): String {
        return when (this) {
            ValueType.Boolean -> "Boolean"
            ValueType.Byte -> "Byte"
            ValueType.Char -> "Char"
            ValueType.Short -> "Short"
            ValueType.Int -> "Int"
            ValueType.Long -> "Long"
            ValueType.Float -> "Float"
            ValueType.Double -> "Double"
            is ValueType.Array, is ValueType.Object -> "Object"
            ValueType.Void -> "Void"

            else -> error(
                "Invalid primitive element type: $this"
            )
        }
    }

    fun generateMethodId(
        owner: String,
        name: String,
        descriptor: String,
        receiver: String?
    ): String {
        val clazz = if (receiver == null) {
            "(*env)->FindClass(env, \"$owner\")"
        } else {
            "(*env)->GetObjectClass(env, $receiver)"
        }

        return """
            (*env)->GetMethodID(
                env,
                $clazz,
                "$name",
                "$descriptor"
            )
            """.trimIndent()
    }

}