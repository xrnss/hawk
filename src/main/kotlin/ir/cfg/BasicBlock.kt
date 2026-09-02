package club.rnss.ir.cfg

import org.objectweb.asm.tree.AbstractInsnNode

data class BasicBlock(
    val id: Int,
    val instructions: MutableList<AbstractInsnNode> = mutableListOf(),
    val successors: MutableList<Int> = mutableListOf(),
    val predecessors: MutableList<Int> = mutableListOf(),
    val exceptionHandlers: MutableList<ExceptionHandler> = mutableListOf()
)

data class ExceptionHandler(
    val target: Int,
    val exceptionType: String?
)