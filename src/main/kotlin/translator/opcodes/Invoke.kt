package club.rnss.translator.opcodes

import club.rnss.ir.expr.BootstrapType
import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.MethodHandle
import club.rnss.ir.expr.ValueType.Boolean.valueType
import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Handle
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.InvokeDynamicInsnNode
import org.objectweb.asm.tree.MethodInsnNode

internal fun MethodTranslator.translateInvokeDynamic(insn: InvokeDynamicInsnNode) {
    val captured = Type.getArgumentTypes(insn.desc)
        .indices
        .map { stack.pop() }
        .reversed()

    val bootstrapArgs = insn.bsmArgs.map { arg ->
        when (arg) {
            is Type -> BootstrapType(arg.descriptor)

            is Handle -> MethodHandle(
                tag = arg.tag,
                owner = arg.owner,
                name = arg.name,
                descriptor = arg.desc,
                isInterface = arg.isInterface
            )

            else -> error("Unsupported bootstrap argument: $arg")
        }
    }

    val invoke = Expr.InvokeDynamic(
        name = insn.name,
        descriptor = insn.desc,
        bootstrapOwner = insn.bsm.owner,
        bootstrapName = insn.bsm.name,
        bootstrapDesc = insn.bsm.desc,
        bootstrapArgs = bootstrapArgs,
        captured = captured,
        type = valueType(Type.getReturnType(insn.desc))
    )

    stack.push(
        invoke
    )
}

internal fun MethodTranslator.translateInvoke(insn: MethodInsnNode) {
    when (insn.opcode) {
        Opcodes.INVOKESTATIC -> {
            val argumentTypes = Type.getArgumentTypes(insn.desc)
            val arguments = argumentTypes
                .indices
                .map {
                    stack.pop()
                }
                .reversed()

            val returnType = Type.getReturnType(insn.desc)

            val call = Expr.Call(
                owner = insn.owner,
                name = insn.name,
                descriptor = insn.desc,
                arguments = arguments,
                type = valueType(Type.getReturnType(insn.desc))
            )

            if (returnType.sort == Type.VOID) {
                statements += Statement.Expression(call)
            } else {
                stack.push(call)
            }
        }

        Opcodes.INVOKEINTERFACE,
        Opcodes.INVOKEVIRTUAL -> {
            val argumentTypes = Type.getArgumentTypes(insn.desc)

            val arguments = argumentTypes
                .indices
                .map {
                    stack.pop()
                }
                .reversed()

            val obj = stack.pop()

            val returnType = Type.getReturnType(insn.desc)

            val call = Expr.InstanceCall(
                obj = obj,
                owner = insn.owner,
                name = insn.name,
                descriptor = insn.desc,
                arguments = arguments,
                type = valueType(Type.getReturnType(insn.desc))
            )

            if (returnType.sort == Type.VOID) {
                statements += Statement.Expression(call)
            } else {
                stack.push(call)
            }
        }

        Opcodes.INVOKESPECIAL -> {
            val argumentTypes = Type.getArgumentTypes(insn.desc)

            val arguments = argumentTypes
                .indices
                .map {
                    stack.pop()
                }
                .reversed()

            if (insn.name == "<init>") {
                val obj = stack.pop()

                require(obj is Expr.NewObject) {
                    "Constructor called on non-new object: $obj"
                }

                val instance = Expr.NewInstance(
                    owner = insn.owner,
                    descriptor = insn.desc,
                    arguments = arguments
                )

                require(stack.peek() is Expr.NewObject) {
                    "Expected duplicated new object on stack"
                }

                stack.replace(
                    indexFromTop = 0,
                    value = instance
                )
            } else {
                val obj = stack.pop()

                val returnType = Type.getReturnType(insn.desc)

                val call = Expr.SpecialCall(
                    obj = obj,
                    owner = insn.owner,
                    name = insn.name,
                    descriptor = insn.desc,
                    arguments = arguments,
                    type = valueType(returnType)
                )

                if (returnType.sort == Type.VOID) {
                    statements += Statement.Expression(call)
                } else {
                    stack.push(call)
                }
            }
        }

        else -> error(
            "Unsupported method invocation opcode: ${insn.opcode}"
        )
    }
}