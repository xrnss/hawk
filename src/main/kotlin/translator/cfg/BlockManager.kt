package club.rnss.translator.cfg

import club.rnss.ir.cfg.BasicBlock
import club.rnss.ir.cfg.ExceptionHandler
import club.rnss.ir.stmt.Statement
import club.rnss.ir.stack.OperandStack
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.AbstractInsnNode
import org.objectweb.asm.tree.FrameNode
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.JumpInsnNode
import org.objectweb.asm.tree.LabelNode
import org.objectweb.asm.tree.LineNumberNode
import org.objectweb.asm.tree.LookupSwitchInsnNode
import org.objectweb.asm.tree.MethodNode
import org.objectweb.asm.tree.TableSwitchInsnNode
import kotlin.collections.plusAssign

class BlockManager(
    val method: MethodNode
) {
    var blocks: List<BasicBlock> = mutableListOf()
    val entryStacks = mutableMapOf<Int, OperandStack>()
    val mergeLocals = mutableMapOf<Int, Int>()
    val labels = mutableMapOf<LabelNode, Int>()
    var nextLabelId = 0
    val catchBlocks = mutableMapOf<Int, String?>()
    val handlerLabelToBlock = mutableMapOf<Int, Int>()
    var blockStatements = mutableMapOf<Int, MutableList<Statement>>()
    val blockToLabel = mutableMapOf<Int, Int>()


    fun buildBlocks() {
        val leaders = mutableSetOf<AbstractInsnNode>()

        method.instructions.firstOrNull()?.let(leaders::add)

        for (insn in method.instructions) {
            when (insn) {
                is JumpInsnNode -> {
                    leaders += insn.label
                    insn.next?.let(leaders::add)
                }

                is TableSwitchInsnNode -> {
                    leaders += insn.dflt
                    leaders += insn.labels
                }

                is LookupSwitchInsnNode -> {
                    leaders += insn.dflt
                    leaders += insn.labels
                }
            }
        }

        for (tc in method.tryCatchBlocks) {
            leaders += tc.start
            leaders += tc.end
            leaders += tc.handler
        }

        var current: BasicBlock? = null

        for (insn in method.instructions) {
            if (insn in leaders) {
                current = BasicBlock(id = blocks.size)
                blocks += current
            }

            current!!.instructions += insn
        }
    }

    fun connectBlocks() {
        val labelToBlock = mutableMapOf<LabelNode, Int>()

        for (block in blocks) {
            val first = block.instructions.firstOrNull()
            if (first is LabelNode) {
                labelToBlock[first] = block.id
                blockToLabel[block.id] = labelToBlock[first]!!
            }
        }

        for ((index, block) in blocks.withIndex()) {
            when (val last = lastExecutableInsn(block)) {
                is JumpInsnNode -> {
                    val target = labelToBlock[last.label]!!

                    block.successors += target
                    blocks[target].predecessors += block.id

                    // Conditional jumps also fall through
                    if (last.opcode != Opcodes.GOTO && index + 1 < blocks.size) {
                        val fallthrough = blocks[index + 1].id
                        block.successors += fallthrough
                        blocks[fallthrough].predecessors += block.id
                    }
                }

                is InsnNode -> {
                    val isReturn = last.opcode in setOf(
                        Opcodes.RETURN,
                        Opcodes.IRETURN,
                        Opcodes.LRETURN,
                        Opcodes.FRETURN,
                        Opcodes.DRETURN,
                        Opcodes.ARETURN,
                        Opcodes.ATHROW
                    )

                    if (!isReturn && index + 1 < blocks.size) {
                        val next = blocks[index + 1].id
                        block.successors += next
                        blocks[next].predecessors += block.id
                    }
                }

                is TableSwitchInsnNode -> {
                    // Default case
                    val defaultBlock = labelToBlock[last.dflt]!!
                    block.successors += defaultBlock
                    blocks[defaultBlock].predecessors += block.id

                    // Every switch case
                    for (label in last.labels) {
                        val target = labelToBlock[label]!!

                        block.successors += target
                        blocks[target].predecessors += block.id
                    }
                }

                is LookupSwitchInsnNode -> {
                    val defaultBlock = labelToBlock[last.dflt]!!
                    block.successors += defaultBlock
                    blocks[defaultBlock].predecessors += block.id

                    for (label in last.labels) {
                        val target = labelToBlock[label]!!
                        block.successors += target
                        blocks[target].predecessors += block.id
                    }
                }

                else -> {
                    if (index + 1 < blocks.size) {
                        val next = blocks[index + 1].id
                        block.successors += next
                        blocks[next].predecessors += block.id
                    }
                }
            }
        }

        for (tc in method.tryCatchBlocks) {
            val startBlock = labelToBlock[tc.start]!!
            val endBlock = labelToBlock[tc.end]!!
            val handlerBlock = labelToBlock[tc.handler]!!
            val handlerLabel = labelId(tc.handler)

            handlerLabelToBlock[handlerLabel] = handlerBlock

            for (blockId in startBlock until endBlock) {
                blocks[blockId].exceptionHandlers += ExceptionHandler(
                    target = handlerLabel,
                    exceptionType = tc.type
                )
            }

            catchBlocks[handlerBlock] = tc.type
            blocks[handlerBlock].predecessors += startBlock
        }
    }

    private fun lastExecutableInsn(block: BasicBlock): AbstractInsnNode {
        return block.instructions
            .asReversed()
            .first {
                it !is LabelNode &&
                        it !is LineNumberNode &&
                        it !is FrameNode
            }
    }

    fun allocateMergeLocals(
        nextLocal: () -> Int
    ) {
        for (block in blocks) {
            if (block.predecessors.size > 1) {
                mergeLocals[block.id] = nextLocal()
            }
        }
    }

    fun labelId(label: LabelNode): Int {
        return labels.getOrPut(label) {
            nextLabelId++
        }
    }
}

