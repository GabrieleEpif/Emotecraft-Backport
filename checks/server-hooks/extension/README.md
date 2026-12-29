# Legacy.8 server extension check

Use JDK 17 from this directory. Set the variables to individual JAR paths.
Supply the original Legacy.8 release, the remapped candidate, Player Animation
Library 1.1.13 Legacy.8, fastutil 8.5.6, Gson 2.8.9, Netty buffer and common
4.1.77.Final, SLF4J API 1.8.0-beta4, and Player Animator 1.0.2 Fabric.

```sh
java -Xverify:all VerifyExtension.java "$legacy8" "$candidate" "$pal" "$fastutil" "$gson" "$nettyBuffer" "$nettyCommon" "$slf4j" "$animator"
```

The launcher checks the original release hash and compiles `PeerExtension.java`
against that release. It prints the compiled class hash and loads that same
class with the candidate in an isolated class loader. The baseline is absent
at runtime. Only the server service provider and configuration are local test
fixtures. The launcher extracts the nested NoteBlockLib dependency temporarily.

An incoming stream packet must dispatch through both subclass overrides and
both `super` calls, deliver one play event, update the tracker, and broadcast once.
Expect `PASS [handle, stream, event, broadcast, streamed, handled]`.
An SLF4J warning about a missing log provider is harmless. No game launch is needed.
