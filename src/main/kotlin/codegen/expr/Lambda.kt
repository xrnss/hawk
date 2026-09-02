package club.rnss.codegen.expr

import club.rnss.codegen.CEmitter
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.ir.expr.BootstrapType
import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.MethodHandle
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type

internal fun CEmitter.emitInvokeDynamic(expr: Expr.InvokeDynamic, result: GeneratedExpr, out: StringBuilder): String {
    // Generate captured values first
    val captured = expr.captured.map {
        emitExpr(it, out)
    }
    captured.forEach { result.setup += it.setup }

    // Target method handle
    val handle = expr.bootstrapArgs[1] as MethodHandle
    val mh = generateLambdaMethodHandle(handle, ::nextTemp)
    result.setup += mh.setup

    // MethodTypes
    val invokedType = generateLambdaMethodType(
        expr.descriptor,
        ::nextTemp
    )
    val samType = generateLambdaMethodType(
        (expr.bootstrapArgs[0] as BootstrapType).descriptor,
        ::nextTemp
    )
    val instantiatedType = generateLambdaMethodType(
        (expr.bootstrapArgs[2] as BootstrapType).descriptor,
        ::nextTemp
    )

    result.setup += invokedType.setup
    result.setup += samType.setup
    result.setup += instantiatedType.setup

    val callSite = nextTemp()
    val target = nextTemp()
    val argArray = nextTemp()
    val argList = nextTemp()
    val lambda = nextTemp()
    val methodHandleClass = nextTemp()

    result.setup += """
jclass lmfCls = (*env)->FindClass(env, "java/lang/invoke/LambdaMetafactory");
jmethodID metaMID = (*env)->GetStaticMethodID(
    env,
    lmfCls,
    "metafactory",
    "(Ljava/lang/invoke/MethodHandles${'$'}Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;"
);

jstring lambdaName = (*env)->NewStringUTF(env, "${expr.name}");

jobject $callSite = (*env)->CallStaticObjectMethod(
    env,
    lmfCls,
    metaMID,
    ${mh.lookup},
    lambdaName,
    ${invokedType.value},
    ${samType.value},
    ${mh.value},
    ${instantiatedType.value}
);


jclass csCls = (*env)->FindClass(env, "java/lang/invoke/CallSite");
jmethodID getTargetMID = (*env)->GetMethodID(
    env,
    csCls,
    "getTarget",
    "()Ljava/lang/invoke/MethodHandle;"
);

jobject $target = (*env)->CallObjectMethod(
    env,
    $callSite,
    getTargetMID
);


jclass objCls = (*env)->FindClass(env, "java/lang/Object");
jobjectArray $argArray = (*env)->NewObjectArray(
    env,
    ${captured.size},
    objCls,
    NULL
);
""".trimIndent()

    captured.forEachIndexed { index, value ->
        result.setup += """
(*env)->SetObjectArrayElement(
    env,
    $argArray,
    $index,
    ${value.value}
);
""".trimIndent()
    }

    result.setup += """
jclass arraysCls = (*env)->FindClass(env, "java/util/Arrays");
jmethodID asListMID = (*env)->GetStaticMethodID(
    env,
    arraysCls,
    "asList",
    "([Ljava/lang/Object;)Ljava/util/List;"
);

jobject $argList = (*env)->CallStaticObjectMethod(
    env,
    arraysCls,
    asListMID,
    $argArray
);


jclass $methodHandleClass = (*env)->FindClass(env, "java/lang/invoke/MethodHandle");
jmethodID invokeMID = (*env)->GetMethodID(
    env,
    $methodHandleClass,
    "invokeWithArguments",
    "(Ljava/util/List;)Ljava/lang/Object;"
);

jobject $lambda = (*env)->CallObjectMethod(
    env,
    $target,
    invokeMID,
    $argList
);

""".trimIndent()

    return lambda
}

private fun generateLambdaMethodType(
    descriptor: String,
    tempCounter: () -> String
): GeneratedExpr {
    val result = GeneratedExpr(value = "")

    val cls = tempCounter()
    val mid = tempCounter()
    val str = tempCounter()
    val out = tempCounter()

    result.setup += """
            jclass $cls = (*env)->FindClass(env, "java/lang/invoke/MethodType");
            jmethodID $mid = (*env)->GetStaticMethodID(
                env,
                $cls,
                "fromMethodDescriptorString",
                "(Ljava/lang/String;Ljava/lang/ClassLoader;)Ljava/lang/invoke/MethodType;"
            );
            jstring $str = (*env)->NewStringUTF(env, "$descriptor");
            jobject $out = (*env)->CallStaticObjectMethod(
                env,
                $cls,
                $mid,
                $str,
                NULL
            );
            
            """.trimIndent()

    result.value = out
    return result
}

data class GeneratedMethodHandle(
    val setup: MutableList<String> = mutableListOf(),
    var value: String = "",
    var lookup: String = ""
)

private fun generateLambdaMethodHandle(
    handle: MethodHandle,
    tempCounter: () -> String
): GeneratedMethodHandle {
//        require(handle.tag == Opcodes.H_INVOKESTATIC) {
//            "Only H_INVOKESTATIC is supported (tag=${handle.tag})"
//        }

    val lookupMethod = when (handle.tag) {
        Opcodes.H_INVOKESTATIC -> "findStatic"
        Opcodes.H_INVOKEVIRTUAL,
        Opcodes.H_INVOKEINTERFACE -> "findVirtual"
        else -> error("Unsupported handle tag ${handle.tag}")
    }

    val result = GeneratedMethodHandle()

    val methodType = generateLambdaMethodType(handle.descriptor, tempCounter)
    result.setup += methodType.setup

    val lookup = tempCounter()
    val ownerCls = tempCounter()
    val methodName = tempCounter()
    val out = tempCounter()

    result.setup += """
jclass mhCls = (*env)->FindClass(env, "java/lang/invoke/MethodHandles");

jmethodID lookupMID = (*env)->GetStaticMethodID(
    env,
    mhCls,
    "lookup",
    "()Ljava/lang/invoke/MethodHandles${'$'}Lookup;"
);

jobject baseLookup = (*env)->CallStaticObjectMethod(
    env,
    mhCls,
    lookupMID
);


jclass $ownerCls = (*env)->FindClass(env, "${handle.owner}");

jmethodID privateLookupMID = (*env)->GetStaticMethodID(
    env,
    mhCls,
    "lookup",
    "()Ljava/lang/invoke/MethodHandles${'$'}Lookup;"
);

jobject $lookup = (*env)->CallStaticObjectMethod(
    env,
    mhCls,
    privateLookupMID,
    $ownerCls,
    baseLookup
);


jclass lookupType = (*env)->FindClass(env, "java/lang/invoke/MethodHandles${'$'}Lookup");

jmethodID findStaticMID = (*env)->GetMethodID(
    env,
    lookupType,
    "$lookupMethod",
    "(Ljava/lang/Class;Ljava/lang/String;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/MethodHandle;"
);

jstring $methodName = (*env)->NewStringUTF(env, "${handle.name}");

jobject $out = (*env)->CallObjectMethod(
    env,
    $lookup,
    findStaticMID,
    $ownerCls,
    $methodName,
    ${methodType.value}
);

""".trimIndent()

    result.value = out
    result.lookup = lookup
    return result
}