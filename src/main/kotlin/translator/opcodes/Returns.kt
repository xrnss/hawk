package club.rnss.translator.opcodes

import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.InsnNode

internal fun MethodTranslator.translateReturns(insn: InsnNode) {
    when (insn.opcode) {
        Opcodes.IRETURN,
        Opcodes.LRETURN,
        Opcodes.FRETURN,
        Opcodes.DRETURN,
        Opcodes.ARETURN -> {
            statements += Statement.Return(stack.pop())
        }

        Opcodes.RETURN -> {
            statements += Statement.Return(null)
        }
    }
}