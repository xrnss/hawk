package club.rnss.translator.opcodes

import club.rnss.ir.stmt.Statement
import club.rnss.translator.MethodTranslator
import org.objectweb.asm.tree.LookupSwitchInsnNode
import org.objectweb.asm.tree.TableSwitchInsnNode

internal fun MethodTranslator.translateTableSwitch(
    insn: TableSwitchInsnNode
) {
    val value = stack.pop()

    statements += Statement.Switch(
        value = value,
        min = insn.min,
        max = insn.max,
        targets = insn.labels.map(blockManager::labelId),
        defaultTarget = blockManager.labelId(insn.dflt)
    )
}

internal fun MethodTranslator.translateLookupSwitch(
    insn: LookupSwitchInsnNode
) {
    val value = stack.pop()

    statements += Statement.LookupSwitch(
        value = value,
        keys = insn.keys,
        targets = insn.labels.map(blockManager::labelId),
        defaultTarget = blockManager.labelId(insn.dflt)
    )
}