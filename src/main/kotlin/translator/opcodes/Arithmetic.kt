package club.rnss.translator.opcodes

import club.rnss.ir.expr.CompareMode
import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.InsnNode

internal fun MethodTranslator.translateComparison(insn: InsnNode) {
    when (insn.opcode) {
        Opcodes.LCMP -> {
            binaryOperation { left, right ->
                Expr.Compare(left, right, CompareMode.LONG)
            }
        }

        Opcodes.FCMPL -> {
            binaryOperation { left, right ->
                Expr.Compare(left, right, CompareMode.FLOAT_L)
            }
        }

        Opcodes.FCMPG -> {
            binaryOperation { left, right ->
                Expr.Compare(left, right, CompareMode.FLOAT_G)
            }
        }

        Opcodes.DCMPL -> {
            binaryOperation { left, right ->
                Expr.Compare(left, right, CompareMode.DOUBLE_L)
            }
        }

        Opcodes.DCMPG -> {
            binaryOperation { left, right ->
                Expr.Compare(left, right, CompareMode.DOUBLE_G)
            }
        }
    }
}

internal fun MethodTranslator.translateArithmetic(insn: InsnNode) {
    when (insn.opcode) {
        // Long arithmetic
        Opcodes.LADD ->
            binaryOperation { left, right ->
                Expr.Add(left, right, ValueType.Long)
            }

        Opcodes.LSUB ->
            binaryOperation { left, right ->
                Expr.Sub(left, right, ValueType.Long)
            }

        Opcodes.LMUL ->
            binaryOperation { left, right ->
                Expr.Mul(left, right, ValueType.Long)
            }

        Opcodes.LDIV ->
            binaryOperation { left, right ->
                Expr.Div(left, right, ValueType.Long)
            }

        Opcodes.LREM ->
            binaryOperation { left, right ->
                Expr.Rem(left, right, ValueType.Long)
            }

        Opcodes.LNEG ->
            stack.push(Expr.Neg(stack.pop(), ValueType.Long))

        // Float arithmetic
        Opcodes.FADD ->
            binaryOperation { left, right ->
                Expr.Add(left, right, ValueType.Float)
            }

        Opcodes.FSUB ->
            binaryOperation { left, right ->
                Expr.Sub(left, right, ValueType.Float)
            }

        Opcodes.FMUL ->
            binaryOperation { left, right ->
                Expr.Mul(left, right, ValueType.Float)
            }

        Opcodes.FDIV ->
            binaryOperation { left, right ->
                Expr.Div(left, right, ValueType.Float)
            }

        Opcodes.FREM ->
            binaryOperation { left, right ->
                Expr.Rem(left, right, ValueType.Float)
            }

        Opcodes.FNEG ->
            stack.push(Expr.Neg(stack.pop(), ValueType.Float))

        // Double arithmetic
        Opcodes.DADD ->
            binaryOperation { left, right ->
                Expr.Add(left, right, ValueType.Double)
            }

        Opcodes.DSUB ->
            binaryOperation { left, right ->
                Expr.Sub(left, right, ValueType.Double)
            }

        Opcodes.DMUL ->
            binaryOperation { left, right ->
                Expr.Mul(left, right, ValueType.Double)
            }

        Opcodes.DDIV ->
            binaryOperation { left, right ->
                Expr.Div(left, right, ValueType.Double)
            }

        Opcodes.DREM ->
            binaryOperation { left, right ->
                Expr.Rem(left, right, ValueType.Double)
            }

        Opcodes.DNEG ->
            stack.push(Expr.Neg(stack.pop(), ValueType.Double))

        // Integer arithmetic
        Opcodes.IADD -> {
            binaryOperation { left, right ->
                Expr.Add(left, right, ValueType.Int)
            }
        }

        Opcodes.ISUB ->
            binaryOperation { left, right ->
                Expr.Sub(left, right, ValueType.Int)
            }

        Opcodes.IMUL ->
            binaryOperation { left, right ->
                Expr.Mul(left, right, ValueType.Int)
            }

        Opcodes.IDIV ->
            binaryOperation { left, right ->
                Expr.Div(left, right, ValueType.Int)
            }

        Opcodes.IREM ->
            binaryOperation { left, right ->
                Expr.Rem(left, right, ValueType.Int)
            }

        Opcodes.IAND ->
            binaryOperation { left, right ->
                Expr.And(left, right, ValueType.Int)
            }

        Opcodes.IOR ->
            binaryOperation { left, right ->
                Expr.Or(left, right, ValueType.Int)
            }

        Opcodes.IXOR ->
            binaryOperation { left, right ->
                Expr.Xor(left, right, ValueType.Int)
            }

        Opcodes.ISHL ->
            binaryOperation { left, right ->
                Expr.Shl(left, right, ValueType.Int)
            }

        Opcodes.ISHR ->
            binaryOperation { left, right ->
                Expr.Shr(left, right, ValueType.Int)
            }

        Opcodes.IUSHR ->
            binaryOperation { left, right ->
                Expr.UShr(left, right, ValueType.Int)
            }

        Opcodes.INEG ->
            stack.push(Expr.Neg(stack.pop(), ValueType.Int))
    }
}

internal fun MethodTranslator.binaryOperation(
    operation: (Expr, Expr) -> Expr
) {
    val right = stack.pop()
    val left = stack.pop()

    stack.push(
        operation(left, right)
    )
}