package club.rnss.hawk

import club.rnss.codegen.CGenerator
import club.rnss.codegen.util.JNI
import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Opcodes.ACC_STATIC
import org.objectweb.asm.Opcodes.INVOKESTATIC
import org.objectweb.asm.Opcodes.RETURN
import org.objectweb.asm.Type
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
import org.objectweb.asm.tree.VarInsnNode
import org.objectweb.asm.util.Printer
import org.objectweb.asm.util.TraceClassVisitor
import java.io.File
import java.io.InputStream
import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Paths

object Processor {
    fun processClass(bytes: ByteArray): Pair<String, ByteArray> {
        val reader = ClassReader(bytes)
        val node = ClassNode()

        reader.accept(node, 0)

        val CFile = StringBuilder()
        node.methods.filter { method ->
            method.visibleAnnotations?.any {
                it.desc == "Lclub/rnss/hawk/HawkAnnotation;"
            } == true
        }.forEach {
            println(it.instructions.joinToString("\n") { (if (it.opcode != -1) (Printer.OPCODES[it.opcode]) else "") })
            val statements = MethodTranslator(it, node).translate()
            val CMethod = CGenerator(node, it, statements).generate()

            if (CMethod.isNotEmpty()) {
                CFile.appendLine(CMethod)
                CFile.appendLine()
            }
        }

        val transformed = makeMethodsNative(
            bytes
        )

        return CFile.toString() to transformed
    }
}

fun makeMethodsNative(
    classBytes: ByteArray
): ByteArray {
    val classNode = ClassNode()
    ClassReader(classBytes).accept(classNode, 0)

    classNode.methods.filter { method ->
        method.visibleAnnotations?.any {
            it.desc == "Lclub/rnss/hawk/HawkAnnotation;"
        } == true
    }.forEach { method ->
        // Add native, remove abstract if present
        method.access = (method.access or Opcodes.ACC_NATIVE) and Opcodes.ACC_ABSTRACT.inv()

        // Remove the Code attribute
        method.instructions.clear()
        method.tryCatchBlocks.clear()
        method.localVariables?.clear()
        method.visibleLocalVariableAnnotations?.clear()
        method.invisibleLocalVariableAnnotations?.clear()

        method.maxStack = 0
        method.maxLocals = 0

        // Strip the Hawk annotation
        method.visibleAnnotations?.removeIf { it.desc == "Lclub/rnss/hawk/HawkAnnotation;" }
    }

    val clinit = classNode.methods.find {
        it.name == "<clinit>" && it.desc == "()V"
    }

    if (clinit == null) {
        val m = MethodNode(ACC_STATIC, "<clinit>", "()V", null, null)
        m.instructions.add(
            MethodInsnNode(
                INVOKESTATIC,
                "club/rnss/hawk/Bootstrap",
                "load",
                "()V",
                false
            )
        )
        m.instructions.add(InsnNode(RETURN))
        classNode.methods.add(m)
    } else {
        clinit.instructions.insert(
            MethodInsnNode(
                INVOKESTATIC,
                "club/rnss/hawk/Bootstrap",
                "load",
                "()V",
                false
            )
        )
    }

    val writer = ClassWriter(0)
    classNode.accept(writer)
    return writer.toByteArray()
}