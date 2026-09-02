package club.rnss.codegen

import club.rnss.codegen.expr.emitArithmetic
import club.rnss.codegen.expr.emitArrayLoad
import club.rnss.codegen.expr.emitCall
import club.rnss.codegen.expr.emitCast
import club.rnss.codegen.expr.emitComparison
import club.rnss.codegen.expr.emitGetField
import club.rnss.codegen.expr.emitGetStaticField
import club.rnss.codegen.expr.emitInstanceCall
import club.rnss.codegen.expr.emitInstanceOf
import club.rnss.codegen.expr.emitInvokeDynamic
import club.rnss.codegen.expr.emitLocal
import club.rnss.codegen.expr.emitMultiNewArray
import club.rnss.codegen.expr.emitNewArray
import club.rnss.codegen.expr.emitNewInstance
import club.rnss.codegen.expr.emitSpecialCall
import club.rnss.codegen.expr.emitStringConstant
import club.rnss.codegen.statement.emitDispatchException
import club.rnss.codegen.statement.emitArrayStore
import club.rnss.codegen.statement.emitJumpIf
import club.rnss.codegen.statement.emitLookupSwitch
import club.rnss.codegen.statement.emitMonitorEnter
import club.rnss.codegen.statement.emitMonitorExit
import club.rnss.codegen.statement.emitPutField
import club.rnss.codegen.statement.emitPutStaticField
import club.rnss.codegen.statement.emitReturn
import club.rnss.codegen.statement.emitStoreLocal
import club.rnss.codegen.statement.emitSwitch
import club.rnss.codegen.statement.emitThrow
import club.rnss.codegen.util.GeneratedExpr
import club.rnss.ir.expr.CompareMode
import club.rnss.ir.expr.Expr
import club.rnss.ir.expr.Expr.NullConstant.children
import club.rnss.ir.expr.ValueType
import club.rnss.ir.stmt.Statement
import club.rnss.ir.stmt.expressions
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodNode
import kotlin.text.appendLine

class CEmitter(
    val classNode: ClassNode,
    val methodNode: MethodNode,
    val statements: List<Statement>
) {
    val isStatic = (methodNode.access and Opcodes.ACC_STATIC) != 0
    val usedLabels = mutableSetOf<Int>()
    val localTypes = linkedMapOf<Int, ValueType>()
    val argumentTypes = Type.getArgumentTypes(methodNode.desc)

    private var tempCounter = 0
    fun nextTemp(): String = "tmp${tempCounter++}"

    internal var next: Statement? = null

    fun collectUsedLabels() {
        for (statement in statements) {
            when (statement) {
                is Statement.Goto ->
                    usedLabels += statement.target

                is Statement.JumpIf ->
                    usedLabels += statement.target

                is Statement.Switch -> {
                    usedLabels += statement.defaultTarget
                    usedLabels += statement.targets
                }

                is Statement.LookupSwitch -> {
                    usedLabels += statement.defaultTarget
                    usedLabels += statement.targets
                }

                is Statement.ExceptionDispatch ->
                    usedLabels += statement.handlers.map { it.target }

                else -> {}
            }
        }
    }

    fun collectLocals() {
        for (stmt in statements) {
            if (stmt is Statement.StoreLocal) {
                localTypes.putIfAbsent(stmt.index, stmt.value.type)
            }
        }
    }

    private fun collectUsedLocals(statements: List<Statement>): Set<Int> {
        val used = mutableSetOf<Int>()

        fun visit(expr: Expr) {
            if (expr is Expr.Local) {
                used += expr.index
            }

            expr.children().forEach(::visit)
        }

        statements.forEach { stmt ->
            stmt.expressions().forEach(::visit)
        }

        return used
    }

    fun emitLocalDeclarations(out: StringBuilder) {
        val usedLocals = collectUsedLocals(statements)

        for ((index, type) in localTypes) {
            if (index !in usedLocals) continue

            out.appendLine("    ${type.cType()} local$index = ${type.defaultCValue()};")
        }

        if (localTypes.isNotEmpty()) {
            out.appendLine()
        }
    }

    fun emitExpr(expr: Expr, out: StringBuilder): GeneratedExpr {
        val result = GeneratedExpr(value = "")

        result.value = when (expr) {
            // Constants
            is Expr.StringConstant -> emitStringConstant(expr, result, out)
            is Expr.IntConstant -> expr.value.toString()
            is Expr.NullConstant -> "NULL"
            is Expr.Constant -> expr.value.toString()
            is Expr.CaughtException -> "__caughtException"
            is Expr.NewObject -> "NEW_OBJECT"

            // Lambda
            is Expr.InvokeDynamic -> emitInvokeDynamic(expr, result, out)

            // Compare
            is Expr.Compare -> emitComparison(expr, result, out)

            // Types
            is Expr.InstanceOf -> emitInstanceOf(expr, result, out)
            is Expr.Cast -> emitCast(expr, result, out)

            // Conversions
            is Expr.Convert -> "(${expr.type.cType()})(${emitExpr(expr.value, out)})"

            // Arrays
            is Expr.ArrayLoad -> emitArrayLoad(expr, result, out)
            is Expr.ArrayLength ->
                "(*env)->GetArrayLength(env, ${
                    emitExpr(
                        expr.array,
                        out
                    )
                })"
            is Expr.NewArray -> emitNewArray(expr, result, out)
            is Expr.MultiNewArray -> emitMultiNewArray(expr, result, out)

            // Locals
            is Expr.Local -> emitLocal(expr, result, out)

            // Arithmetic
            is Expr.Add,
            is Expr.Sub,
            is Expr.Mul,
            is Expr.Div,
            is Expr.Rem,
            is Expr.Neg,
            is Expr.And,
            is Expr.Or,
            is Expr.Xor,
            is Expr.Shl,
            is Expr.Shr,
            is Expr.UShr -> emitArithmetic(expr, result, out)

            // Invoke
            is Expr.Call -> emitCall(expr, result, out)
            is Expr.InstanceCall -> emitInstanceCall(expr, result, out)
            is Expr.SpecialCall -> emitSpecialCall(expr, result, out)

            // Fields
            is Expr.GetField -> emitGetField(expr, result, out)
            is Expr.GetStaticField -> emitGetStaticField(expr, result, out)

            // Objects
            is Expr.NewInstance -> emitNewInstance(expr, result, out)
        }

        return result
    }

    fun emitExprSetup(expr: GeneratedExpr, out: StringBuilder) {
        expr.setup.forEach(out::appendLine)
    }

    fun emitStatements(out: StringBuilder) {
        for (i in statements.indices) {
            val statement = statements[i]
            next = statements.getOrNull(i + 1)

            when (statement) {
                // Monitor
                is Statement.MonitorEnter -> emitMonitorEnter(statement, out)
                is Statement.MonitorExit -> emitMonitorExit(statement, out)

                // Switch
                is Statement.Switch -> emitSwitch(statement, out)
                is Statement.LookupSwitch -> emitLookupSwitch(statement, out)

                // Exception
                is Statement.Throw -> emitThrow(statement, out)
                is Statement.ExceptionDispatch -> emitDispatchException(statement, out)

                // Arrays
                is Statement.ArrayStore -> emitArrayStore(statement, out)

                // Locals
                is Statement.StoreLocal -> emitStoreLocal(statement, out)

                // Return
                is Statement.Return -> emitReturn(statement, out)

                // Jump
                is Statement.JumpIf -> emitJumpIf(statement, out)
                is Statement.Goto -> {
                    if (next !is Statement.Label || (next as Statement.Label).id != statement.target) {
                        out.appendLine(
                            "    goto label${statement.target};"
                        )
                    }
                }
                is Statement.Label -> {
                    if (statement.id in usedLabels) {
                        out.appendLine("label${statement.id}:")
                        out.appendLine("    ;")
                    }
                }

                // Expressions (these are not translated - except their setups - but instead used for state management)
                is Statement.Expression -> {
                    val expr = emitExpr(statement.expression, out)
                    emitExprSetup(expr, out)
                }

                // Fields
                is Statement.PutField -> emitPutField(statement, out)
                is Statement.PutStaticField -> emitPutStaticField(statement, out)
            }
        }

        out.appendLine("}")
    }

}

