package club.rnss.translator.opcodes

import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.ValueType
import club.rnss.ir.expr.ValueType.Boolean.valueType
import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.IntInsnNode
import org.objectweb.asm.tree.MultiANewArrayInsnNode
import org.objectweb.asm.tree.VarInsnNode

internal fun MethodTranslator.translateNewArray(insn: IntInsnNode) {
    val length = stack.pop()

    val elementType = when (insn.operand) {
        Opcodes.T_BOOLEAN -> ValueType.Boolean
        Opcodes.T_BYTE -> ValueType.Byte
        Opcodes.T_CHAR -> ValueType.Char
        Opcodes.T_SHORT -> ValueType.Short
        Opcodes.T_INT -> ValueType.Int
        Opcodes.T_FLOAT -> ValueType.Float
        Opcodes.T_LONG -> ValueType.Long
        Opcodes.T_DOUBLE -> ValueType.Double

        else -> error(
            "Unsupported NEWARRAY type: ${insn.operand}"
        )
    }

    stack.push(
        Expr.NewArray(
            elementType = elementType,
            length = length
        )
    )
}

internal fun MethodTranslator.translateMultiNewArray(insn: MultiANewArrayInsnNode) {
    val sizes = (0 until insn.dims)
        .map { stack.pop() }
        .reversed()

    val arrayType = valueType(Type.getType(insn.desc))

    require(arrayType is ValueType.Array) {
        "Expected array type, got $arrayType"
    }

    stack.push(
        Expr.MultiNewArray(
            arrayType = arrayType,
            dimensions = sizes
        )
    )
}

internal fun MethodTranslator.translateArrayLength(insn: InsnNode) {
    val array = stack.pop()

    stack.push(
        Expr.ArrayLength(array)
    )
}

internal fun MethodTranslator.translateArrayLoad(insn: InsnNode) {
    when (insn.opcode) {
        Opcodes.IALOAD,
        Opcodes.LALOAD,
        Opcodes.FALOAD,
        Opcodes.DALOAD,
        Opcodes.BALOAD,
        Opcodes.CALOAD,
        Opcodes.SALOAD,
        Opcodes.AALOAD -> {
            val index = stack.pop()
            val array = stack.pop()

            val arrayType = array.type

            require(arrayType is ValueType.Array) {
                "Expected array type, got $arrayType"
            }

            stack.push(
                Expr.ArrayLoad(
                    array = array,
                    index = index,
                    type = arrayType.elementType
                )
            )
        }
    }
}

internal fun MethodTranslator.translateArrayStore(insn: InsnNode) {
    when (insn.opcode) {
        Opcodes.AASTORE,
        Opcodes.IASTORE,
        Opcodes.LASTORE,
        Opcodes.FASTORE,
        Opcodes.DASTORE,
        Opcodes.BASTORE,
        Opcodes.CASTORE,
        Opcodes.SASTORE -> {
            val value = stack.pop()
            val index = stack.pop()
            val array = stack.pop()

            statements += Statement.ArrayStore(
                array = array,
                index = index,
                value = value
            )
        }
    }
}