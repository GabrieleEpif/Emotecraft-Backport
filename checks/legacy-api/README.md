# Legacy playback, event and library checks

Run from this directory with JDK 17. Supply paths to these JARs in order.

1. Emotecraft 2.2.7 build 50 Fabric for 1.19.2
2. Original Emotecraft Legacy.8 release
3. Remapped compatibility build under test
4. Player Animator 1.0.2
5. Player Animation Library 1.1.13 Legacy.8
6. fastutil 8.5.6
7. Gson 2.8.9
8. Netty buffer 4.1.77.Final
9. Netty common 4.1.77.Final
10. SLF4J API 1.8.0-beta4

```sh
java -Xverify:all VerifyConsumer.java "$old" "$baseline" "$candidate" "$animator" "$pal" "$fastutil" "$gson" "$nettyBuffer" "$nettyCommon" "$slf4j"
```

The launcher checks the two reference hashes, compiles the consumer against 2.2.7 and the
test providers against Legacy.8, then checks the consumer bytecode is unchanged.
At runtime only the candidate supplies Emotecraft. The API providers and server
configuration live in memory. The test reads the candidate's bundled library.

Expect five `PASS` lines. The tests exercise external clips, forced playback, both old
pair descriptors, local and remote stop callbacks, verifier results and listener order,
server library visibility, JSON loading, and typed client collections.
In the 2.2.7 API `SUCCESS` continues verification and `CONSUME` ends it.
The last check registers 2.2.7 play listeners that immediately call the stop APIs.
The client fixture checks delivery of the callback and its null stop request.
The server fixture runs the candidate's actual stream handling with a local peer.
It must clear its tracker, send a stop to other players and a forced stop to the
source, and never publish a stale start. The launcher extracts the nested
NoteBlockLib dependency temporarily. No Minecraft classes are loaded.
An SLF4J warning about the missing logger provider is harmless.

The two collection readers are separate, strongly typed callers. This check does
not cover reflection or a single caller that references both animation APIs.
