# Hawk
__Hawk - an experimental Java bytecode to native C JNI virtualiser__ 

### Pre-Hawk
```java
public class Example {
    @HawkAnnotation
    public int add(Int x, Int y) {
        return x + y;
    }
}
```

### Post-Hawk
```java
public class Example {
    public native int add(Int x, Int y);
}
```
## Performance
It is well documented that JNI introduces additional call overhead and can weaken performance. It is wise to note that Hawk is for virtualisation/obfuscation and **not** performance optimisation. Hawk's effect on performance-dependent methods should be noted. 

| **Tool**          | **Time** |
|-------------------|----------|
| None              | 79.83ms  |
| JNIC 3.3.1        | 163.57ms |
| **Hawk 1.0.0** 🥇 | **154.81ms** |

<sup><sub>Tested on [Example.java](src/main/java/club/rnss/test/Example.java) with 50 trials per JAR</sub></sup>

## What Hawk does
Hawk is a Java to C native obfuscation tool that aims to prevent decompilation and thwart reverse engineering. The bytecode of Java methods are converted into an intermediary-representation (IR) and translated to C, in which they then use JNI. These are then compiled and loaded, replacing the method definitions and linking to the original methods in the class files.

The bytecode of the class is processed step by step, grouped into Blocks by their leader, whether it be a Label, a Jump target or the first instruction in a method etc. Each block is then converted into an IR, using a stack that parallels the one used in the actual JVM. Each instruction is then converted to the equivalent C representation.  

Using Zig, the natives can be cross-compiled for Windows, MacOS and Linux on multiple architectures, without the need for Visual Studio or GCC. This allows protected software to be cross-platform by default.


### Example
Take this simple method: `check()`

**Java**

```java
@HawkAnnotation
public static int check(int x) {
    if (x == 5) {
        return 1;
    } else {
        return 0;
    }
}
```

***

**Bytecode**
```java
ILOAD 0 // Add argument#0 to the stack
ICONST_5 // Add integer 5 to the stack
IF_ICMPNE L0 // Compare the top two values; jump to Label 0 if not equal
ICONST_1 // Add integer 1 to the top of the stack
IRETURN // Return the top of the stack (1)
L0:
ICONST_0 // Add integer 0 to the stack
IRETURN // Return the top of the stack (0)
```
***
**IR**

`[Label(id=0), JumpIf(condition=(local0 != 5), target=1), Label(id=3), return 1, Label(id=1), return 0, Label(id=2)]`

***
**C**
```c
#include <jni.h>
#include <stdint.h>
JNIEXPORT jint JNICALL
Java_Example_check(
    JNIEnv *env,
    jclass clazz,
    jint arg0
) {
    jthrowable __caughtException = NULL;
    if ((arg0 != 5)) goto label1;
    return 1;
    
    label1:
    return 0;
}
```

## Prerequisites 

| Requirement        | Version                       |
|--------------------|-------------------------------|
| Zig                | 0.15.1+                       |
| JDK                | 17+ (to run Hawk)             |
| Target application | Java 8 (classfile version 52) |


> [!WARNING]
> Only applications compiled with **Java 8** (classfile version 52) and below are supported. Newer versions may refuse to compile.

## Usage 
1. Download [Zig](https://ziglang.org/download/0.15.1/release-notes.html) for your platform and architecture that you will run Hawk on. Make sure it is also correctly added the `PATH` environment variable.
2. Install Hawk through the pre-compiled releases or by cloning the repo and building Hawk.jar
3. Download HawkAnnotation.java and place it in your project in the package `club/rnss/hawk`
4. Mark the methods you wish to obfuscate with @HawkAnnotation. This will be automatically stripped in the output JAR. 

`java -jar Hawk.jar <input.jar> -o=<output.jar>`

> [!CAUTION]
> Additional obfuscation from other tools may be applied but only before using Hawk on your application. Ensure other tools do **not** strip `@HawkAnnotation` and do **not** rename classes/methods/fields etc. **after** Hawk has been applied or the JNI method links will break. Certain control flow obfuscation may be too complex to translate and difficult to debug. 

## Notes
This is an experimental tool that is heavily undertested. Please report any issues where necessary so the tool can be improved. Certain lambda operations (via `INVOKEDYNAMIC`) are also currently unsupported.
### Known issues
***
- Multiple `INVOKEDYNAMIC` calls in one method will likely fail to compile due to variable name redeclaration. 
- Control flow may break on more complicated methods. 