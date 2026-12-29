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

Expect six `PASS` lines. The tests exercise external clips, forced playback, both old
pair descriptors, local and remote stop callbacks, verifier results and listener order,
server library visibility, JSON loading, and typed client collections.
In the 2.2.7 API `SUCCESS` continues verification and `CONSUME` ends it.
The fifth check registers 2.2.7 play listeners that immediately call the stop APIs.
The client fixture checks delivery of the callback and its null stop request.
The server fixture runs the candidate's actual stream handling with a local peer.
It must clear its tracker, send a stop to other players and a forced stop to the
source, and never publish a stale start. The launcher extracts the nested
NoteBlockLib dependency temporarily. No Minecraft classes are loaded.
An SLF4J warning about the missing logger provider is harmless.

The two collection readers are separate, strongly typed callers. This check does
not cover reflection or a single caller that references both animation APIs.

## Mixed event listeners

The sixth check uses a fresh class loader to isolate its event registries.
It compiles Mixed227 against 2.2.7 and MixedOrder against Legacy.8.
For play, stop and verification events on both sides, plus local stop, it
registers a legacy, a modern and another legacy listener and checks dispatch
order. It also checks duplicate subscriptions, removal of only the first
equal listener, and removal of an absent listener.

An earlier subscription to a different legacy event must leave verifier
priority unchanged. In particular, a modern FAIL must run before a later
legacy CONSUME. A legacy SUCCESS continues to the next verifier, while
a modern SUCCESS ends verification.
Two old listeners separated by a modern listener must receive the very same
converted clip for each play or verification event, on both sides.

## Optional object lifetime check

Run in a separate JDK 17 process with Serial GC and explicit collection enabled.
On Windows, use semicolons as class path separators.

```sh
java -Xmx80m -XX:+UseSerialGC -Xverify:all -cp "$candidate:$animator:$pal:$fastutil:$gson:$nettyBuffer:$nettyCommon:$slf4j" VerifyLifetime.java
```

The test holds a tracker and a packet across 512 cycles. Each cycle creates a new
external clip, its PAL animation, a catalog, a catalog view and a packet view,
then clears both owners. Expect 2,560 cleared weak references. A nonzero count
requires investigation because JVMs may ignore explicit GC requests. This test
covers reachability in the adapter and does not measure total game memory or FPS.

## Legacy.8 binary surface and hot methods

Use the two remapped Emotecraft JARs, JDK 17, ASM 9.6 and ASM Tree 9.6.
On Windows, separate class path entries with a semicolon.

```sh
java -cp "$asm:$asmTree" VerifyModernSurface.java "$baseline" "$candidate"
```

The check looks for public and protected field and method descriptors, including
constructors, and compares access flags. It allows methods inherited from the
new server superclass. It re-encodes five methods in isolation to compare their
instructions without constant pool indexes, debug information and stack maps.
The only accepted string change is the published title rename in the menu.
It covers the client playback tick, the menu tick and render methods, search
rendering and export rendering. It does not evaluate generic source signatures,
reflection, indirect callees or the behavior of third-party mixins.
