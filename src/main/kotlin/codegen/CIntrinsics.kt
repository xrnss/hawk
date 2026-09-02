package club.rnss.codegen

object CIntrinsics {
    private val functions = mapOf(
        "java/lang/Math.abs(I)I" to "abs"
    )

    // This allows faster replacement of C equivalent methods, e.g. Math.abs -> abs, rather than calling Java's Maths.abs, which is slower than just calculating in C etc etc etc.
    fun lookup(
        owner: String,
        name: String,
        descriptor: String
    ): String? {
        return functions["$owner.$name$descriptor"]
    }
}