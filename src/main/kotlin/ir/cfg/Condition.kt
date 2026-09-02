package club.rnss.ir.cfg

import club.rnss.ir.expr.Expr

sealed interface Condition {
    data class IsEqualToZero(
        val value: Expr
    ) : Condition {
        override fun toString(): String =
            "($value == 0)"
    }

    data class IsNotEqualToZero(
        val value: Expr
    ) : Condition {
        override fun toString(): String =
            "($value != 0)"
    }

    data class IsLessThanZero(
        val value: Expr
    ) : Condition {
        override fun toString(): String =
            "($value < 0)"
    }

    data class IsGreaterThanOrEqualToZero(
        val value: Expr
    ) : Condition {
        override fun toString(): String =
            "($value >= 0)"
    }

    data class IsGreaterThanZero(
        val value: Expr
    ) : Condition {
        override fun toString(): String =
            "($value > 0)"
    }

    data class IsLessThanOrEqualToZero(
        val value: Expr
    ) : Condition {
        override fun toString(): String =
            "($value <= 0)"
    }

    data class IsEqual(
        val left: Expr,
        val right: Expr
    ) : Condition {
        override fun toString(): String =
            "($left == $right)"
    }

    data class IsNotEqual(
        val left: Expr,
        val right: Expr
    ) : Condition {
        override fun toString(): String =
            "($left != $right)"
    }

    data class IsLessThan(
        val left: Expr,
        val right: Expr
    ) : Condition {
        override fun toString(): String =
            "($left < $right)"
    }

    data class IsGreaterThanOrEqual(
        val left: Expr,
        val right: Expr
    ) : Condition {
        override fun toString(): String =
            "($left >= $right)"
    }

    data class IsGreaterThan(
        val left: Expr,
        val right: Expr
    ) : Condition {
        override fun toString(): String =
            "($left > $right)"
    }

    data class IsLessThanOrEqual(
        val left: Expr,
        val right: Expr
    ) : Condition {
        override fun toString(): String =
            "($left <= $right)"
    }

    data class IsNull(
        val value: Expr
    ) : Condition {
        override fun toString(): String =
            "($value == NULL)"
    }

    data class IsNotNull(
        val value: Expr
    ) : Condition {
        override fun toString(): String =
            "($value != NULL)"
    }

    data class IsReferenceEqual(
        val left: Expr,
        val right: Expr
    ) : Condition {
        override fun toString(): String =
            "($left == $right)"
    }

    data class IsReferenceNotEqual(
        val left: Expr,
        val right: Expr
    ) : Condition {
        override fun toString(): String =
            "($left != $right)"
    }
}