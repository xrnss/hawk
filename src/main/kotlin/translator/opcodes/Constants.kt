package club.rnss.translator.opcodes

import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.IntInsnNode
import org.objectweb.asm.tree.LdcInsnNode

internal fun MethodTranslator.translatePushConstant(
    insn: IntInsnNode
) {
    stack.push(Expr.IntConstant(insn.operand))
}

internal fun MethodTranslator.translateLdcInsn(
    insn: LdcInsnNode
) {
    stack.push(when (insn.cst) {
        is Int ->
            Expr.Constant(insn.cst, ValueType.Int)

        is Float ->
            Expr.Constant(insn.cst, ValueType.Float)

        is Long ->
            Expr.Constant(insn.cst, ValueType.Long)

        is Double ->
            Expr.Constant(insn.cst, ValueType.Double)

        is String -> Expr.StringConstant(insn.cst as String)

        else ->
            error("Unsupported LDC constant: $insn.cst")
    })
}

internal fun MethodTranslator.translateIntConstants(insn: InsnNode) {
    when (insn.opcode) {
        Opcodes.ICONST_M1 ->
            stack.push(Expr.IntConstant(-1))

        Opcodes.ICONST_0 ->
            stack.push(Expr.IntConstant(0))

        Opcodes.ICONST_1 ->
            stack.push(Expr.IntConstant(1))

        Opcodes.ICONST_2 ->
            stack.push(Expr.IntConstant(2))

        Opcodes.ICONST_3 ->
            stack.push(Expr.IntConstant(3))

        Opcodes.ICONST_4 ->
            stack.push(Expr.IntConstant(4))

        Opcodes.ICONST_5 ->
            stack.push(Expr.IntConstant(5))
    }
}

internal fun MethodTranslator.translateNullConstant(insn: InsnNode) {
    stack.push(Expr.NullConstant)
}