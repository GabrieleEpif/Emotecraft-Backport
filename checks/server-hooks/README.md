# Server hook checks for Fabric 1.19.2

Use JDK 17, ASM 9.6 and ASM Tree 9.6. Run from this directory against the final
remapped mod JAR. Set the three shell variables to the corresponding JAR paths.

```sh
java -cp "$asm:$asmTree" VerifyServerHooks.java "$candidate"
```

On Windows use a semicolon between the two classpath entries.

```powershell
java -cp "$asm;$asmTree" VerifyServerHooks.java "$candidate"
```

The check inspects bytecode without loading Minecraft. It verifies the Fabric command
callback and its method reference, the two unambiguous legacy mixin targets, the
UUID lookup bridge, and the inherited peer methods. It follows the Fabric server
overrides to the entity-based calls and checks the remapped player field.

All three groups must print `PASS`. A failure exits with a nonzero status.
The [Fabric fixture](fixture/README.md) checks actual mixin application and cancellation during prelaunch.
