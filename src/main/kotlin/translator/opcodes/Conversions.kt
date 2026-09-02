package club.rnss.translator.opcodes

import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.InsnNode

internal fun MethodTranslator.translateConversions(insn: InsnNode)  {
    when (insn.opcode) {
        Opcodes.I2L -> stack.push(Expr.Convert(stack.pop(), ValueType.Long))
        Opcodes.I2F -> stack.push(Expr.Convert(stack.pop(), ValueType.Float))
        Opcodes.I2D -> stack.push(Expr.Convert(stack.pop(), ValueType.Double))

        Opcodes.L2I -> stack.push(Expr.Convert(stack.pop(), ValueType.Int))
        Opcodes.L2F -> stack.push(Expr.Convert(stack.pop(), ValueType.Float))
        Opcodes.L2D -> stack.push(Expr.Convert(stack.pop(), ValueType.Double))

        Opcodes.F2I -> stack.push(Expr.Convert(stack.pop(), ValueType.Int))
    }
}