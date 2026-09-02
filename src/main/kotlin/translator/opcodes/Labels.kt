package club.rnss.translator.opcodes

import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.tree.LabelNode

internal fun MethodTranslator.translateLabel(insn: LabelNode) {
    statements += Statement.Label(blockManager.labelId(insn))
}