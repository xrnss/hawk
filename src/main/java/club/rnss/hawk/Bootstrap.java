package club.rnss.hawk;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

public class Bootstrap {
    private static boolean loaded;

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;

        String os = System.getProperty("os.name").toLowerCase();
        String arch = System.getProperty("os.arch").toLowerCase();

        String lib = "";

        Boolean arm = arch.contains("aarch64") || arch.contains("arm64");
        if (os.contains("win")) lib = arm ? "hawk-windows-arm64.dll" : "hawk-windows-x64.dll";
        if (os.contains("mac")) lib = arm ? "libhawk-macos-arm64.dylib" : "libhawk-macos-x64.dylib";
        if (os.contains("nux") || os.contains("linux")) lib = arm ? "libhawk-linux-arm64.so" : "libhawk-linux-x64.so";

        if (lib.isEmpty()) throw new UnsupportedOperationException("Unsupported platform: " + os + "#" + arch);

        try {
            InputStream in = Bootstrap.class.getResourceAsStream("/natives/" + lib);
            if (in == null)
                throw new IllegalStateException("Hawk was missing the native lib: " + lib);

            Path temp = Files.createTempFile("hawk", "-" + lib);
            Files.copy(in, temp, REPLACE_EXISTING);
            temp.toFile().deleteOnExit();

            System.load(temp.toAbsolutePath().toString());
        } catch (Exception e) {
            throw new RuntimeException("Failed to load Hawk", e);
        }
    }
}
