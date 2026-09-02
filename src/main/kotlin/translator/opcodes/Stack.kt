package club.rnss.translator.opcodes

import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType
import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.InsnNode

internal fun MethodTranslator.translateStackOperation(insn: InsnNode) {
    when (insn.opcode) {
        Opcodes.POP -> {
            stack.pop()
        }

        Opcodes.POP2 -> {
            val top = stack.pop()

            if (top.type != ValueType.Long && top.type != ValueType.Double) {
                stack.pop()
            }
        }

        Opcodes.DUP -> {
            val value = stack.pop()

            if (value is Expr.NewArray) {
                val slot = nextSyntheticLocal++

                statements += Statement.StoreLocal(slot, value)

                val local = Expr.Local(slot, value.type)
                stack.push(local)
                stack.push(local)
            } else {
                stack.push(value)
                stack.push(value)
            }
        }

        Opcodes.SWAP -> {
            val right = stack.pop()
            val left = stack.pop()

            stack.push(right)
            stack.push(left)
        }

        Opcodes.DUP_X1 -> {
            val value1 = stack.pop()
            val value2 = stack.pop()

            stack.push(value1)
            stack.push(value2)
            stack.push(value1)
        }

        Opcodes.DUP_X2 -> {
            val value1 = stack.pop()
            val value2 = stack.pop()
            val value3 = stack.pop()

            stack.push(value1)
            stack.push(value3)
            stack.push(value2)
            stack.push(value1)
        }

        Opcodes.DUP2 -> {
            val value1 = stack.pop()
            val value2 = stack.pop()

            stack.push(value2)
            stack.push(value1)
            stack.push(value2)
            stack.push(value1)
        }

        Opcodes.DUP2_X1 -> {
            val value1 = stack.pop()
            val value2 = stack.pop()
            val value3 = stack.pop()

            stack.push(value2)
            stack.push(value1)
            stack.push(value3)
            stack.push(value2)
            stack.push(value1)
        }

        Opcodes.DUP2_X2 -> {
            val value1 = stack.pop()
            val value2 = stack.pop()
            val value3 = stack.pop()
            val value4 = stack.pop()

            stack.push(value2)
            stack.push(value1)
            stack.push(value4)
            stack.push(value3)
            stack.push(value2)
            stack.push(value1)
        }
    }
}