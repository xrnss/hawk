package club.rnss.translator.opcodes

import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.TypeInsnNode

internal fun MethodTranslator.translateTypeInsn(insn: TypeInsnNode) {
    when (insn.opcode) {
        Opcodes.NEW -> {
            stack.push(
                Expr.NewObject(
                    internalName = insn.desc
                )
            )
        }

        Opcodes.ANEWARRAY -> {
            val length = stack.pop()

            stack.push(
                Expr.NewArray(
                    elementType = ValueType.Object(insn.desc),
                    length = length
                )
            )
        }

        Opcodes.CHECKCAST -> {
            val value = stack.pop()

            stack.push(
                Expr.Cast(
                    value = value,
                    targetType = ValueType.Object(insn.desc)
                )
            )
        }

        Opcodes.INSTANCEOF -> {
            val value = stack.pop()

            stack.push(
                Expr.InstanceOf(
                    value = value,
                    targetType = ValueType.Object(insn.desc)
                )
            )
        }

        else -> error(
            "Unsupported type opcode: ${insn.opcode}"
        )
    }
}