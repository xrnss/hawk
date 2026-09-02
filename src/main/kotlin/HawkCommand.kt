package club.rnss.hawk

import club.rnss.codegen.util.JNI
import org.tinylog.Logger
import picocli.CommandLine
import picocli.CommandLine.Command
import java.io.File
import java.util.concurrent.Callable
import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.jar.JarOutputStream
import kotlin.system.exitProcess

@Command(name = "Hawk", mixinStandardHelpOptions = true, description = ["Processes a .JAR file to virtualise annotated methods into native C"])
class HawkCommand : Callable<Int> {
    @CommandLine.Parameters(
        index = "0",
        description = ["Input JAR file"]
    )
    lateinit var input: File

    @CommandLine.Option(
        names = ["-o", "--output"],
        required = true,
        description = ["Output JAR path"]
    )
    lateinit var output: File

    override fun call(): Int {
        require(input.exists()) { "Input JAR does not exist: $input" }

        Logger.info { "Processing input JAR..." }

        var CFile = StringBuilder()
        JNI.generateHeader(CFile)

        Logger.debug { "Generated JNI header..." }

        JarFile(input).use { jar ->
            JarOutputStream(output.outputStream()).use { out ->
                var progress = 0
                var total = jar.entries().toList().size

                jar.entries().asSequence().forEach { entry ->
                    Logger.info { "Processing... ${"%.1f".format((progress.toDouble() / total) * 100) }%" }
                    progress++

                    out.putNextEntry(JarEntry(entry.name))

                    val bytes = if (entry.name.endsWith(".class")) {
                        Logger.debug { "Translating ${entry.name}" }
                        val x = Processor.processClass(jar.getInputStream(entry).readBytes())
                        if (x.first.isNotBlank()) CFile.append(x.first)
                        Logger.debug { "Processed!" }
                        x.second
                    } else {
                        jar.getInputStream(entry).readBytes()
                    }

                    out.write(bytes)
                    out.closeEntry()
                }

                if (jar.entries().toList().find { it.name == "club/rnss/hawk/Bootstrap.class" } == null) {
                    Logger.info { "Inserting bootstrap..." }
                    out.putNextEntry(JarEntry("club/rnss/hawk/Bootstrap.class"))
                    out.write(Command::class.java.getResourceAsStream("/Bootstrap.class")?.readBytes()?: error("Bootstrap.class was not found!"))
                    out.closeEntry()
                    Logger.info { "Bootstrap inserted!" }
                }

                // Write hawk.c
                Logger.info { "Writing hawk.c to file..." }
                File(output.parentFile, ".hawk/").mkdirs()
                File(output.parentFile, ".hawk/hawk.c").apply {
                    writeText(CFile.toString())
                }
                Logger.info { "hawk.c written to file!" }

                // Compile hawk.c via zig
                Logger.info { "Building natives..." }
                val natives = compileNative(File(output.parentFile, ".hawk/hawk.c"), output.parentFile)

                // Add natives to JAR
                Logger.info { "Attaching natives..." }
                for (native in natives) {
                    out.putNextEntry(JarEntry("natives/" + native.name))
                    out.write(native.readBytes())
                    out.closeEntry()
                }

                Logger.info { "Project successfully compiled!" }
            }
        }

        return 0
    }
}

fun compileNative(cFile: File, outDir: File): List<File> {
    val targets = listOf(
        Triple("x86_64-windows-msvc", "win32", "hawk-windows-x64.dll"),
        Triple("aarch64-windows-gnu", "win32", "hawk-windows-arm64.dll"),

        Triple("x86_64-linux-gnu", "linux", "libhawk-linux-x64.so"),
        Triple("aarch64-linux-gnu", "linux", "libhawk-linux-arm64.so"),

        Triple("x86_64-macos", "darwin", "libhawk-macos-x64.dylib"),
        Triple("aarch64-macos", "darwin", "libhawk-macos-arm64.dylib")
    )

    val includeDir = File(outDir, ".hawk/include").apply { mkdirs() }

    Command::class.java.getResourceAsStream("/include/jni.h")!!.use { input ->
        File(includeDir, "jni.h").outputStream().use(input::copyTo)
    }

    for ((target, _, outputName) in targets) {
        val outputLib = File(cFile.parentFile, outputName)

        val process = ProcessBuilder(
            "zig", "cc",
            "-target", target,
            "-shared",
            cFile.absolutePath,
            "-I${includeDir.absolutePath}",
            "-o", outputLib.absolutePath
        ).directory(outDir) .let {
            it.redirectErrorStream(true)
            it.redirectOutput(ProcessBuilder.Redirect.INHERIT)

            it.start()
        }

        process.inputStream.bufferedReader().useLines { lines ->
            lines.forEach { Logger.info { it } }
        }

        val exit = process.waitFor()
        check(exit == 0) { "Failed compiling $target" }
    }

    val result = mutableListOf<File>()
    for ((target, _, outputName) in targets) {
        result.add(File(outDir, "/.hawk/$outputName"))
    }

    return result
}

fun main(args: Array<String>) {
    println("\n" +
            "██╗░░██╗░█████╗░░██╗░░░░░░░██╗██╗░░██╗\n" +
            "██║░░██║██╔══██╗░██║░░██╗░░██║██║░██╔╝\n" +
            "███████║███████║░╚██╗████╗██╔╝█████═╝░\n" +
            "██╔══██║██╔══██║░░████╔═████║░██╔═██╗░\n" +
            "██║░░██║██║░░██║░░╚██╔╝░╚██╔╝░██║░╚██╗\n" +
            "╚═╝░░╚═╝╚═╝░░╚═╝░░░╚═╝░░░╚═╝░░╚═╝░░╚═╝")
    val cli = CommandLine(HawkCommand())
    cli.commandSpec.version("Hawk CLI 0.1")

    exitProcess(cli.execute(*args))
}