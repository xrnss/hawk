package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.CIntrinsics
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.codegen.util.JNI
import club.rnss.codegen.util.JNI.jniType
import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.valueType
import org.objectweb.asm.Type

internal fun CEmitter.emitCall(expr: Expr.Call, result: GeneratedExpr, out: StringBuilder): String {
    val args = expr.arguments.joinToString(", ") {
        emitExpr(it, out).value
    }

    val intrinsic = CIntrinsics.lookup(
        expr.owner,
        expr.name,
        expr.descriptor
    )

    if (intrinsic != null) {
        return "$intrinsic($args)"
    } else {
        return generateJniCall(expr, args)
    }
}

internal fun CEmitter.emitInstanceCall(expr: Expr.InstanceCall, result: GeneratedExpr, out: StringBuilder): String {
    val receiver = emitExpr(expr.obj, out)
    val args = expr.arguments.map {
        emitExpr(it, out)
    }

    result.setup += receiver.setup
    args.forEach { result.setup += it.setup }

    val tmp = nextTemp()

    val argString = args.joinToString(", ") { it.value }

    val returnType = Type.getReturnType(expr.descriptor)

    result.setup += """
                    ${returnType.jniType()} $tmp = (*env)->Call${returnType.valueType().jniType()}Method(
                        env,
                        ${receiver.value},
                        ${JNI.generateMethodId(expr.owner, expr.name, expr.descriptor, receiver.value)}${if (argString.isNotEmpty()) ", $argString" else ""}
                    );
                    
                    """.trimIndent()

    //println(result.setup)

    return tmp
}

internal fun CEmitter.emitSpecialCall(expr: Expr.SpecialCall, result: GeneratedExpr, out: StringBuilder): String {
    val args = expr.arguments.joinToString(", ") {
        emitExpr(it, out).value
    }

    val returnType = Type.getReturnType(expr.descriptor)

    val callFunction = when (returnType.sort) { // TODO: Simplify this via ValueType.jniType()
        Type.VOID -> "CallNonvirtualVoidMethod"
        Type.BOOLEAN -> "CallNonvirtualBooleanMethod"
        Type.BYTE -> "CallNonvirtualByteMethod"
        Type.CHAR -> "CallNonvirtualCharMethod"
        Type.SHORT -> "CallNonvirtualShortMethod"
        Type.INT -> "CallNonvirtualIntMethod"
        Type.LONG -> "CallNonvirtualLongMethod"
        Type.FLOAT -> "CallNonvirtualFloatMethod"
        Type.DOUBLE -> "CallNonvirtualDoubleMethod"
        Type.ARRAY,
        Type.OBJECT -> "CallNonvirtualObjectMethod"

        else -> error(
            "Unsupported JNI return type: $returnType"
        )
    }

    val objectExpression = emitExpr(expr.obj, out)

    val owner = expr.owner

    return buildString {
        appendLine("({")
        appendLine("    jclass specialClass = (*env)->FindClass(env, \"$owner\");")
        appendLine()
        appendLine("    jmethodID specialMethod = (*env)->GetMethodID(")
        appendLine("        env,")
        appendLine("        specialClass,")
        appendLine("        \"${expr.name}\",")
        appendLine("        \"${expr.descriptor}\"")
        appendLine("    );")
        appendLine()
        appendLine("    (*env)->$callFunction(")
        appendLine("        env,")
        appendLine("        $objectExpression,")
        appendLine("        specialClass,")
        appendLine("        specialMethod${if (args.isNotEmpty()) "," else ""}")

        if (args.isNotEmpty()) {
            appendLine("        $args")
        }

        appendLine("    );")
        append("})")
    }
}


fun generateJniCall(
    call: Expr.Call,
    args: String
): String {
    val className = call.owner

    val returnType = Type.getReturnType(call.descriptor)

    val callFunction = when (returnType.sort) {
        Type.VOID -> "CallStaticVoidMethod"
        Type.BOOLEAN -> "CallStaticBooleanMethod"
        Type.BYTE -> "CallStaticByteMethod"
        Type.CHAR -> "CallStaticCharMethod"
        Type.SHORT -> "CallStaticShortMethod"
        Type.INT -> "CallStaticIntMethod"
        Type.LONG -> "CallStaticLongMethod"
        Type.FLOAT -> "CallStaticFloatMethod"
        Type.DOUBLE -> "CallStaticDoubleMethod"
        Type.ARRAY,
        Type.OBJECT -> "CallStaticObjectMethod"

        else -> error("Unsupported JNI return type: $returnType")
    }

    return """
        (*env)->$callFunction(
            env,
            (*env)->FindClass(env, "$className"),
            (*env)->GetStaticMethodID(
                env,
                (*env)->FindClass(env, "$className"),
                "${call.name}",
                "${call.descriptor}"
            )${if (args.isNotEmpty()) ", $args" else ""}
        )
    """.trimIndent()
}