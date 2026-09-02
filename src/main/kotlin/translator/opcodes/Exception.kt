package club.rnss.translator.opcodes

import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.InsnNode

internal fun MethodTranslator.translateInsn(insn: InsnNode) {
    when (insn.opcode) {
        // Monitor
        Opcodes.MONITORENTER -> {
            val obj = stack.pop()

            statements += Statement.MonitorEnter(obj)
        }

        Opcodes.MONITOREXIT -> {
            val obj = stack.pop()

            statements += Statement.MonitorExit(obj)
        }

        // Throw error
        Opcodes.ATHROW -> {
            val exception = stack.pop()

            statements += Statement.Throw(exception)
        }
    }
}