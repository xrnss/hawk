package club.rnss.ir.expr

sealed interface Expr {
    val type: ValueType

    data class Local(
        val index: Int,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "local$index"
    }

    data class IntConstant(
        val value: Int,
    ) : Expr {
        override val type: ValueType = ValueType.Int
        override fun toString(): String =
            value.toString()
    }

    /// ARITHMETIC
    data class Add(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left + $right)"
    }

    data class Sub(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left - $right)"
    }

    data class Mul(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left * $right)"
    }

    data class Div(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left / $right)"
    }

    data class Rem(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left % $right)"
    }

    data class Neg(
        val value: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "-($value)"
    }

    /// BINARY ARITHMETIC
    data class And(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left & $right)"
    }

    data class Or(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left | $right)"
    }

    data class Xor(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left ^ $right)"
    }

    data class Shl(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left << $right)"
    }

    data class Shr(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left >> $right)"
    }

    data class UShr(
        val left: Expr,
        val right: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "($left >>> $right)"
    }

    data class Call(
        val owner: String,
        val name: String,
        val descriptor: String,
        val arguments: List<Expr>,
        override val type: ValueType
    ) : Expr

    data class InstanceCall(
        val obj: Expr,
        val owner: String,
        val name: String,
        val descriptor: String,
        val arguments: List<Expr>,
        override val type: ValueType
    ) : Expr

    data class SpecialCall(
        val obj: Expr,
        val owner: String,
        val name: String,
        val descriptor: String,
        val arguments: List<Expr>,
        override val type: ValueType
    ) : Expr

    data class GetField(
        val owner: String,
        val name: String,
        val descriptor: String,
        val obj: Expr,
        override val type: ValueType
    ) : Expr

    data class GetStaticField(
        val owner: String,
        val name: String,
        val descriptor: String,
        override val type: ValueType
    ) : Expr

    data object NullConstant : Expr {
        override fun toString(): String = "NULL"
        override val type: ValueType = ValueType.Null
    }

    data class NewObject(
        val internalName: String
    ) : Expr {
        override val type: ValueType =
            ValueType.Object(internalName)

        override fun toString(): String =
            "new $internalName"
    }

    data class NewInstance(
        val owner: String,
        val descriptor: String,
        val arguments: List<Expr>
    ) : Expr {
        override val type: ValueType =
            ValueType.Object(owner)

        override fun toString(): String =
            "new $owner(...)"
    }

    data class NewArray(
        val elementType: ValueType,
        val length: Expr
    ) : Expr {
        override val type: ValueType =
            ValueType.Array(elementType)

        override fun toString(): String =
            "new ${elementType}[$length]"
    }

    data class ArrayLength(
        val array: Expr
    ) : Expr {
        override val type: ValueType = ValueType.Int

        override fun toString(): String =
            "$array.length"
    }

    data class ArrayLoad(
        val array: Expr,
        val index: Expr,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            "$array[$index]"
    }

    data class Constant(
        val value: Any,
        override val type: ValueType
    ) : Expr {
        override fun toString(): String =
            value.toString()
    }

    data class MultiNewArray(
        val arrayType: ValueType.Array,
        val dimensions: List<Expr>
    ) : Expr {
        override val type: ValueType = arrayType
    }

    data class Convert(
        val value: Expr,
        override val type: ValueType
    ) : Expr

    data class Cast(
        val value: Expr,
        val targetType: ValueType.Object
    ) : Expr {
        override val type: ValueType = targetType

        override fun toString(): String =
            "($targetType) $value"
    }

    data class InstanceOf(
        val value: Expr,
        val targetType: ValueType.Object
    ) : Expr {
        override val type: ValueType = ValueType.Boolean

        override fun toString(): String =
            "$value instanceof ${targetType.internalName}"
    }

    data class Compare(
        val left: Expr,
        val right: Expr,
        val mode: CompareMode
    ) : Expr {
        override val type: ValueType = ValueType.Int
    }

    data class CaughtException(
        val exceptionType: String?
    ) : Expr {
        override val type: ValueType =
            ValueType.Object(exceptionType ?: "java/lang/Throwable")
    }

    data class StringConstant(
        val value: String
    ) : Expr {
        override val type: ValueType =
            ValueType.Object("java/lang/String")
    }

    data class InvokeDynamic(
        val name: String,
        val descriptor: String,
        val bootstrapOwner: String,
        val bootstrapName: String,
        val bootstrapDesc: String,
        val bootstrapArgs: List<BootstrapArg>,
        val captured: List<Expr>,
        override val type: ValueType
    ) : Expr

    fun Expr.children(): List<Expr> = when (this) {
        is Add -> listOf(left, right)
        is Sub -> listOf(left, right)
        is Mul -> listOf(left, right)
        is Div -> listOf(left, right)
        is Rem -> listOf(left, right)

        is Neg -> listOf(value)
        is Convert -> listOf(value)
        is Cast -> listOf(value)
        is InstanceOf -> listOf(value)

        is ArrayLoad -> listOf(array, index)
        is ArrayLength -> listOf(array)
        is NewArray -> listOf(length)
        is MultiNewArray -> dimensions

        is Call -> arguments
        is InstanceCall -> listOf(obj) + arguments
        is SpecialCall -> listOf(obj) + arguments

        is GetField -> listOf(obj)

        else -> emptyList()
    }
}

enum class CompareMode {
    LONG,
    FLOAT_L,
    FLOAT_G,
    DOUBLE_L,
    DOUBLE_G
}

