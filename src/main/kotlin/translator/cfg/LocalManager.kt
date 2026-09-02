package club.rnss.translator.cfg

import club.rnss.ir.expr.ValueType
import club.rnss.ir.expr.ValueType.Boolean.valueType
import club.rnss.ir.stack.OperandStack
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodNode
import kotlin.collections.set

class LocalManager(
    val method: MethodNode,
    val classNode: ClassNode
) {
    val localTypes = mutableMapOf<Int, ValueType>()

    fun mergeStacksLocals(
        existing: OperandStack?,
        incoming: OperandStack
    ): Pair<OperandStack, Boolean> {
        if (existing == null) {
            return incoming.copy() to true
        }

        require(existing.size() == incoming.size()) {
            "Stack height mismatch"
        }

        val merged = OperandStack()

        existing.values().zip(incoming.values()).forEach { (a, b) ->
            require(a.type == b.type) {
                "Stack type mismatch: ${a.type} vs ${b.type}"
            }
            merged.push(a)
        }

        val changed = existing.values() != merged.values()

        return merged to changed
    }

     fun initializeLocalTypes() {
        val argumentTypes = Type.getArgumentTypes(method.desc)

        var localIndex = 0

        if ((method.access and Opcodes.ACC_STATIC) == 0) {
            localTypes[0] = ValueType.Object(classNode.name)
            localIndex = 1
        }

        for (type in argumentTypes) {
            localTypes[localIndex] = valueType(type)
            localIndex += type.size
        }
    }

}
