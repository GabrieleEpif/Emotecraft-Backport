# Synthetic Fabric prelaunch check

**For a disposable test instance only.** This fixture cancels command registration and emote
requests deliberately. Keep it outside game installations and production builds. Gradle does
not include this directory in Emotecraft.

Use JDK 17 and a fresh Fabric 1.19.2 dedicated server test directory. Use Fabric Loader
0.16.0 and Fabric API 0.77.0 for 1.19.2. Add the remapped Emotecraft candidate,
Player Animator 1.0.2 and Player Animation Library Backport Legacy.8. No third-party
integration mod is needed.

1. From this fixture directory, set the shell variable `cp` to the server's Java classpath
   plus the candidate and library JARs. It must include Fabric Loader, Sponge Mixin and
   Brigadier. Use the same classpath separator as Java on your system.
2. Build the fixture separately. Use an empty directory for the compiled classes.

```sh
javac --release 17 -proc:none -cp "$cp" -d classes Probe.java CommandHook.java ServerHooks.java
jar --create --file fixture.jar -C classes . fabric.mod.json emote-hook-check.mixins.json
```

3. Put only this extra fixture JAR alongside the dependencies in the disposable instance.
   From that instance run the Fabric server launcher with `--help`. The loader invokes
   the prelaunch entrypoint before Minecraft handles the help option. A world and a
   player connection are unnecessary.
4. Require a zero process exit code and the line
   `PASS synthetic command, request and stream cancellations`. An exit code alone
   cannot show that Fabric loaded the fixture.

The test uses name-only injection selectors for the stream methods, checks one callback
per method, and fails if entity lookup happens after cancellation. A fresh Brigadier
dispatcher must still be empty after the registration attempt. The test also requires
Mixin to resolve the historical network lookup shadow.
