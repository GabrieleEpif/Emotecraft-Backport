# EMOTE_PLAY binary compatibility check

Run this standalone check with JDK 17 from the directory containing the three Java files.
Supply nine JARs in the following order. The check runs offline with no game or mod loader.

| Argument | Artifact |
| --- | --- |
| 1 | Emotecraft 2.2.7-b.build.50 Fabric for 1.19.2 |
| 2 | Emotecraft Legacy.8 for 1.19.2, original release |
| 3 | Emotecraft compatibility build under test |
| 4 | Player Animator 1.0.2 Fabric |
| 5 | Player Animation Library 1.1.13 Legacy.8 |
| 6 | fastutil 8.5.6 |
| 7 | Gson 2.8.9 |
| 8 | Netty buffer 4.1.77.Final |
| 9 | Netty common 4.1.77.Final |

Substitute the file names or set the corresponding shell variables.

```sh
java -Xverify:all VerifyEmotePlay.java "$classic" "$baseline" "$candidate" "$animator" "$pal" "$fastutil" "$gson" "$nettyBuffer" "$nettyCommon"
```

The launcher compiles the two-argument listener against 2.2.7 and the three-argument listener
against the original Legacy.8 API. It reuses both compiled consumers in three isolated runs.
The baseline must raise `NoSuchFieldError` on both legacy field accesses while modern callbacks work.
The candidate must deliver both callbacks exactly once in registration order for each side,
preserve player and clip IDs, pass the fractional tick to the modern listener, and honor removal.

A successful run prints `PASS baseline`, `PASS legacy-first` and `PASS modern-first`.
The check covers JVM linkage and event dispatch. In-game rendering and networking need separate tests.
