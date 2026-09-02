package club.rnss.codegen

import club.rnss.codegen.util.JNI
import club.rnss.ir.stmt.Statement
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodNode

class CGenerator(
    val classNode: ClassNode,
    val methodNode: MethodNode,
    var statements: List<Statement>
) {
    fun generate(): String {
        val emitter = CEmitter(classNode, methodNode, statements)
        emitter.collectUsedLabels()
        emitter.collectLocals()

        return buildString {
            JNI.generateMethodDeclaration(classNode, methodNode, this)

            emitter.emitLocalDeclarations(this)
            emitter.emitStatements(this)
        }
    }
}