package club.rnss.translator

import club.rnss.ir.expr.Expr
import club.rnss.ir.stack.OperandStack
import club.rnss.ir.stmt.Statement
import club.rnss.translator.cfg.BlockManager
import club.rnss.translator.cfg.LocalManager
import club.rnss.translator.opcodes.translateArithmetic
import club.rnss.translator.opcodes.translateArrayLength
import club.rnss.translator.opcodes.translateArrayLoad
import club.rnss.translator.opcodes.translateArrayStore
import club.rnss.translator.opcodes.translateComparison
import club.rnss.translator.opcodes.translateConversions
import club.rnss.translator.opcodes.translateFieldInstructions
import club.rnss.translator.opcodes.translateIncrementNode
import club.rnss.translator.opcodes.translateInsn
import club.rnss.translator.opcodes.translateIntConstants
import club.rnss.translator.opcodes.translateInvoke
import club.rnss.translator.opcodes.translateInvokeDynamic
import club.rnss.translator.opcodes.translateStackOperation
import club.rnss.translator.opcodes.translateJumpInsn
import club.rnss.translator.opcodes.translateLabel
import club.rnss.translator.opcodes.translateLdcInsn
import club.rnss.translator.opcodes.translateLookupSwitch
import club.rnss.translator.opcodes.translateMultiNewArray
import club.rnss.translator.opcodes.translateNewArray
import club.rnss.translator.opcodes.translateNullConstant
import club.rnss.translator.opcodes.translatePushConstant
import club.rnss.translator.opcodes.translateTableSwitch
import club.rnss.translator.opcodes.translateTypeInsn
import club.rnss.translator.opcodes.translateLocalInstruction
import club.rnss.translator.opcodes.translateReturns

import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.AbstractInsnNode
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.FieldInsnNode
import org.objectweb.asm.tree.IincInsnNode
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.IntInsnNode
import org.objectweb.asm.tree.InvokeDynamicInsnNode
import org.objectweb.asm.tree.JumpInsnNode
import org.objectweb.asm.tree.LabelNode
import org.objectweb.asm.tree.LdcInsnNode
import org.objectweb.asm.tree.LookupSwitchInsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
import org.objectweb.asm.tree.MultiANewArrayInsnNode
import org.objectweb.asm.tree.TableSwitchInsnNode
import org.objectweb.asm.tree.TypeInsnNode
import org.objectweb.asm.tree.VarInsnNode

class MethodTranslator(
    method: MethodNode,
    classNode: ClassNode
) {
    // Managers
    val blockManager = BlockManager(method)
    val localManager = LocalManager(method, classNode)

    // The live translation state
    var stack = OperandStack()
    var statements = mutableListOf<Statement>()

    // Synthetic locals during translation
    var nextSyntheticLocal = method.maxLocals

    fun translate(): List<Statement> {
        localManager.initializeLocalTypes()

        blockManager.buildBlocks()
        blockManager.connectBlocks()

        blockManager.allocateMergeLocals { nextSyntheticLocal++ }

        blockManager.entryStacks[0] = OperandStack()

        val queue = ArrayDeque<Int>()
        queue += 0

        val translated = mutableSetOf<Int>()

        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            val block = blockManager.blocks[id]

            stack = blockManager.entryStacks[id]!!.copy()

            val previousStatements = statements
            statements = mutableListOf()

            // Translate the block
            try {
                for (insn in block.instructions) {
                    translateInstruction(insn)
                }
            } catch (e: Exception) {
                println("=== PARTIAL IR ===")
                statements.forEach(::println)
                throw e
            }

            translated += id

            if (block.exceptionHandlers.isNotEmpty() &&
                id !in blockManager.catchBlocks) {
                statements += Statement.ExceptionDispatch(
                    block.exceptionHandlers.toList()
                )
            }

            // Propagate to successors
            for (successor in block.successors) {
                val outgoing = stack.copy()
                stack = outgoing

                spillIntoMerge(successor)

                val (merged, changed) =
                    localManager.mergeStacksLocals(blockManager.entryStacks[successor], stack)

                if (changed || successor !in translated) {
                    blockManager.entryStacks[successor] = merged
                    queue += successor
                }
            }

            for (handler in block.exceptionHandlers) {
                val handlerBlock = blockManager.handlerLabelToBlock[handler.target]!!

                val handlerStack = OperandStack()
                handlerStack.push(Expr.CaughtException(handler.exceptionType))

                val (merged, changed) =
                    localManager.mergeStacksLocals(blockManager.entryStacks[handlerBlock], handlerStack)

                if (changed || handlerBlock !in translated) {
                    blockManager.entryStacks[handlerBlock] = merged
                    queue += handlerBlock
                }
            }

            // Save the COMPLETE block IR (including spills)
            blockManager.blockStatements[id] = statements

            // Restore the outer buffer
            statements = previousStatements
        }

        val result = mutableListOf<Statement>()

        for (block in blockManager.blocks) {
            result += blockManager.blockStatements[block.id].orEmpty()

//            println("BLOCK ${block.id}")
//            block.instructions.forEach { println("  ${it.javaClass.simpleName} ${it.opcode}") }
//            println("  succ=${block.successors}")
//            println()
        }

        return result
    }

    fun translateInstruction(insn: AbstractInsnNode) {
        when (insn) {
            // Switches
            is TableSwitchInsnNode -> translateTableSwitch(insn)
            is LookupSwitchInsnNode -> translateLookupSwitch(insn)

            // Locals
            is VarInsnNode -> translateLocalInstruction(insn)
            is IincInsnNode -> translateIncrementNode(insn)

            // Constants
            is IntInsnNode -> {
                when (insn.opcode) {
                    Opcodes.BIPUSH,
                    Opcodes.SIPUSH -> translatePushConstant(insn)

                    Opcodes.NEWARRAY -> translateNewArray(insn)
                }
            }
            is LdcInsnNode -> translateLdcInsn(insn)

            // Labels
            is LabelNode -> translateLabel(insn)

            // Jumps
            is JumpInsnNode -> translateJumpInsn(insn)
            is TypeInsnNode -> translateTypeInsn(insn)

            // Arrays
            is MultiANewArrayInsnNode -> translateMultiNewArray(insn)

            // InvokeDynamic
            is InvokeDynamicInsnNode -> translateInvokeDynamic(insn)

            is InsnNode -> {
                when (insn.opcode) {
                    // Exception-based
                    Opcodes.ATHROW, Opcodes.MONITORENTER, Opcodes.MONITOREXIT -> translateInsn(insn)

                    // Comparison family
                    in Opcodes.LCMP..Opcodes.DCMPG -> translateComparison(insn)

                    // Numeric conversions
                    in Opcodes.I2L..Opcodes.F2I -> translateConversions(insn)

                    // Arrays
                    Opcodes.ARRAYLENGTH -> translateArrayLength(insn)
                    in Opcodes.IALOAD..Opcodes.SALOAD -> translateArrayLoad(insn)
                    in Opcodes.IASTORE..Opcodes.SASTORE -> translateArrayStore(insn)

                    // Null constant
                    Opcodes.ACONST_NULL -> translateNullConstant(insn)

                    // Stack operators
                    in Opcodes.POP..Opcodes.SWAP -> translateStackOperation(insn)

                    in Opcodes.ICONST_M1..Opcodes.ICONST_5 -> translateIntConstants(insn)

                    // Arithmetic
                    in Opcodes.IADD..Opcodes.LXOR -> translateArithmetic(insn)

                    // Returns
                    in Opcodes.IRETURN..Opcodes.RETURN -> translateReturns(insn)
                }
            }

            // INVOKE* (not INVOKEDYNAMIC)
            is MethodInsnNode -> translateInvoke(insn)

            // Fields
            is FieldInsnNode -> translateFieldInstructions(insn)

            else -> {
                if (!ignoredOpcodes.contains(insn.opcode)) {
                    error("Invalid opcode ${insn.opcode}")
                }
            }
        }
    }

    val ignoredOpcodes = arrayOf(-1)

    private fun spillIntoMerge(successorId: Int) {
        val local = blockManager.mergeLocals[successorId] ?: return

        if (stack.size() != 1) return

        val value = stack.pop()

        localManager.localTypes[local] = value.type

        val store = Statement.StoreLocal(
            index = local,
            value = value
        )

        if (statements.lastOrNull() is Statement.Goto) {
            statements.add(statements.lastIndex, store)
        } else {
            statements += store
        }

        stack.push(
            Expr.Local(
                index = local,
                type = value.type
            )
        )
    }
}