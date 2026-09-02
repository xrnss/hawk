package club.rnss.codegen.util

data class GeneratedExpr(
    var setup: MutableList<String> = mutableListOf(),
    var value: String
){
    override fun toString() = value
    fun include(other: GeneratedExpr) {
        setup += other.setup
    }
}