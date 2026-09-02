package club.rnss.translator.opcodes

import club.rnss.ir.cfg.Condition
import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.JumpInsnNode

internal fun MethodTranslator.translateJumpInsn(insn: JumpInsnNode) {
    when (insn.opcode) {
        // Reference check
        Opcodes.IF_ACMPEQ -> {
            val right = stack.pop()
            val left = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsReferenceEqual(left, right),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IF_ACMPNE -> {
            val right = stack.pop()
            val left = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsReferenceNotEqual(left, right),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.GOTO -> {
            statements += Statement.Goto(blockManager.labelId(insn.label))
        }

        // Null checker
        Opcodes.IFNULL -> {
            val value = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsNull(value),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IFNONNULL -> {
            val value = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsNotNull(value),
                target = blockManager.labelId(insn.label)
            )
        }

        // Compared to zero
        Opcodes.IFEQ -> {
            val value = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsEqualToZero(
                    value = value,
                ),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IFNE -> {
            val value = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsNotEqualToZero(
                    value = value,
                ),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IFLT -> {
            val value = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsLessThanZero(
                    value = value
                ),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IFGE -> {
            val value = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsGreaterThanOrEqualToZero(value),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IFGT -> {
            val value = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsGreaterThanZero(
                    value = value
                ),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IFLE -> {
            val value = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsLessThanOrEqualToZero(
                    value = value
                ),
                target = blockManager.labelId(insn.label)
            )
        }

        // Two-value comparisons
        Opcodes.IF_ICMPEQ -> {
            val right = stack.pop()
            val left = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsEqual(left, right),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IF_ICMPNE -> {
            val right = stack.pop()
            val left = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsNotEqual(left, right),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IF_ICMPLT -> {
            val right = stack.pop()
            val left = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsLessThan(left, right),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IF_ICMPGE -> {
            val right = stack.pop()
            val left = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsGreaterThanOrEqual(left, right),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IF_ICMPGT -> {
            val right = stack.pop()
            val left = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsGreaterThan(left, right),
                target = blockManager.labelId(insn.label)
            )
        }

        Opcodes.IF_ICMPLE -> {
            val right = stack.pop()
            val left = stack.pop()

            statements += Statement.JumpIf(
                condition = Condition.IsLessThanOrEqual(left, right),
                target = blockManager.labelId(insn.label)
            )
        }

        else -> error(
            "Unsupported jump opcode: ${insn.opcode}"
        )
    }
}