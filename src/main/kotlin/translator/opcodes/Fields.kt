package club.rnss.translator.opcodes

import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType.Boolean.valueType
import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.FieldInsnNode

internal fun MethodTranslator.translateFieldInstructions(insn: FieldInsnNode) {
    when (insn.opcode) {
        Opcodes.GETFIELD -> {
            val obj = stack.pop()

            stack.push(
                Expr.GetField(
                    owner = insn.owner,
                    name = insn.name,
                    descriptor = insn.desc,
                    obj = obj,
                    type = valueType(Type.getType(insn.desc))
                )
            )
        }

        Opcodes.PUTFIELD -> {
            val value = stack.pop()
            val obj = stack.pop()

            statements += Statement.PutField(
                owner = insn.owner,
                name = insn.name,
                descriptor = insn.desc,
                obj = obj,
                value = value,
            )
        }

        Opcodes.GETSTATIC -> {
            stack.push(
                Expr.GetStaticField(
                    owner = insn.owner,
                    name = insn.name,
                    descriptor = insn.desc,
                    type = valueType(Type.getType(insn.desc))
                )
            )
        }

        Opcodes.PUTSTATIC -> {
            val value = stack.pop()

            statements += Statement.PutStaticField(
                owner = insn.owner,
                name = insn.name,
                descriptor = insn.desc,
                value = value
            )
        }

        else -> error(
            "Unsupported field opcode: ${insn.opcode}"
        )
    }
}