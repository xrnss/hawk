package club.rnss.ir.expr

sealed interface BootstrapArg

data class BootstrapType(
    val descriptor: String
) : BootstrapArg

data class MethodHandle(
    val tag: Int,
    val owner: String,
    val name: String,
    val descriptor: String,
    val isInterface: Boolean,
) : BootstrapArg