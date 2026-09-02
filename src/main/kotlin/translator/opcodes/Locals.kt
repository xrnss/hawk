package club.rnss.translator.opcodes

import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType
import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.IincInsnNode
import org.objectweb.asm.tree.VarInsnNode
import kotlin.collections.set

internal fun MethodTranslator.translateLocalInstruction(
    insn: VarInsnNode
) {
    when (insn.opcode) {
        Opcodes.ILOAD,
        Opcodes.LLOAD,
        Opcodes.FLOAD,
        Opcodes.DLOAD,
        Opcodes.ALOAD -> loadLocal(insn.`var`)

        Opcodes.ISTORE,
        Opcodes.LSTORE,
        Opcodes.FSTORE,
        Opcodes.DSTORE,
        Opcodes.ASTORE -> storeLocal(insn.`var`)

        else -> error("Unsupported opcode: ${insn.opcode}")
    }
}

internal fun MethodTranslator.loadLocal(index: Int) {
    val type = localManager.localTypes[index]
        ?: error("Unknown local type: $index")

    stack.push(
        Expr.Local(
            index = index,
            type = type
        )
    )
}

internal fun MethodTranslator.storeLocal(index: Int) {
    val value = stack.pop()

    localManager.localTypes[index] = value.type

    statements += Statement.StoreLocal(
        index = index,
        value = value
    )
}

internal fun MethodTranslator.translateIncrementNode(insn: IincInsnNode) {
    val type = localManager.localTypes[insn.`var`]
        ?: error("Unknown local type: ${insn.`var`}")

    require(type == ValueType.Int) {
        "IINC only supports int locals"
    }

    val updated = Expr.Add(
        Expr.Local(insn.`var`, ValueType.Int),
        Expr.IntConstant(insn.incr),
        ValueType.Int
    )

    localManager.localTypes[insn.`var`] = ValueType.Int

    statements += Statement.StoreLocal(
        index = insn.`var`,
        value = updated
    )
}