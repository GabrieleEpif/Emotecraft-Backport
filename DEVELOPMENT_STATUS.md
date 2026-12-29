# Compatibilità con le API storiche di Emotecraft

**Sperimentale · Compat2 · 29 dicembre 2026**
Il ramo `dev/legacy-api-compatibility` parte dal commit pubblico `45698bc` di Emotecraft Backport per Fabric 1.19.2 e Java 17. L'obiettivo è consentire a mod già compilate per Emotecraft 2.2.7 build 50 di continuare a usare eventi, arresto e integrazioni server senza ricompilarle. La copertura delle API è parziale.

## Fase 1 · Codice e verifiche di Compat2

Per provare questa variante occorrono **Player Animator 1.0.2** e **Player Animation Library Backport** (PAL). Hanno identificatori distinti. Si installa una sola implementazione di Emotecraft. Il [README](README.md) descrive dipendenze e compilazione. Il codice di produzione e i test di questa fase coincidono con quelli della build locale verificata.

| Classi | Problema e intervento | Comportamento moderno |
|---|---|---|
| `ClientEmoteEvents`, `ServerEmoteEvents`, `ClassicClientEvents`, `ClassicServerEvents` | L'accesso a `EMOTE_PLAY` dal vecchio bytecode generava `NoSuchFieldError`. Le interfacce espongono il campo con il tipo storico e inoltrano ai listener a due argomenti. | Le classi dichiarano ancora l'evento PAL. Il callback riceve `Animation`, tick e UUID. La verifica server rimane separata. |
| `ClientEmoteAPI`, `ServerEmoteAPI`, `ClassicClip` | Ripristinati `playEmote(KeyframeAnimation)` e `setPlayerPlayingEmote(UUID, KeyframeAnimation)`, incluso lo stop con clip nulla. Una vista locale conserva l'identità della clip, il riferimento PAL e il tick. | I metodi con `Animation` e tick restano disponibili. La riproduzione usa PAL. |
| `AbstractServerEmotePlay`, `ClassicLookup`, `EmotecraftFabricMod` | Un mixin con `@Shadow` non trovava `getPlayerNetworkInstance(Object)`. Ripristinate le firme di ricerca di giocatore, connessione e UUID, oltre a `handleStreamEmote`, `streamEmote` e `sendForPlayer`. | Il percorso Fabric risolve la connessione dall'entità e mantiene i controlli server. |
| `NetData`, `ClassicPayload`, `EmotePlayTracker` | Esposti il descrittore storico del campo `emoteData` e il metodo del tracker che accetta `KeyframeAnimation`. La vista viene aggiornata quando il server sostituisce la clip. | Il tracker conserva l'animazione PAL, il tick e lo stato forzato. |
| `ServerCommands`, `EmoteCommands` | Ripristinata la registrazione intercettabile prima che Brigadier installi i comandi. Un mixin può ancora annullarla. | L'installazione dei comandi continua a delegare all'implementazione Fabric. |
| `EmoteDataPacket`, `ClassicBuiltins` | Il lettore v2 rifiutava alcune posizioni di Backflip, Twerk e Club Penguin Dance. Quest'ultima superava anche il limite del pacchetto. Il solo invio v2 limita gli spostamenti e semplifica le tracce lineari della danza. | Le copie locali e il formato PAL conservano i dati originali. Restano attivi validazione e limiti di rete. |

### Compatibilità binaria e dei sorgenti

La JVM risolve un campo usando nome e descrittore. Un client già compilato può quindi trovare il campo ereditato del vecchio tipo. Il codice Java compilato oggi vede direttamente il campo PAL. Un listener legacy riceve `onEmotePlay(KeyframeAnimation, UUID)`. L'interfaccia funzionale moderna mantiene `onEmotePlay(Animation, float, UUID)`.

La ricompilazione di sorgenti 2.2.7 può richiedere modifiche. Un `null` senza tipo può rendere ambigua una chiamata sovraccaricata. Per i sorgenti moderni usare `ClientEmoteAPI.stopEmote()` oppure la firma server con tick esplicito. La vista legacy contiene identità e tempi. Non espone tutte le curve originali. Un oggetto `KeyframeAnimation` arbitrario creato da un'altra mod non è ancora riproducibile tramite questi overload.

### Risultati riproducibili

- JDK 17, Gradle 8.7. `clean :emotecraft:remapJar :emotecraft:test` completato con **49 test superati**, nessun errore e nessun test saltato. La ricompilazione dai sorgenti ha prodotto lo stesso JAR.
- `ClassicLinkTest` controlla campi, metodi, descrittori per i mixin, identità, tick, sostituzione di clip e arresto. Le verifiche con consumer indipendenti compilati separatamente hanno superato i due ordini di registrazione su client e server.
- `ClassicBuiltinsTest` controlla la scrittura v2, la ritrasmissione da un server moderno, i punti di ripresa dei cicli, le altre versioni del formato e le collisioni di UUID. Il pacchetto di Club Penguin Dance passa da 49.375 a 32.086 byte. Il limite di invio calcolato è 32.701 byte.
- Sul percorso v2 il salto di Backflip arriva a un blocco e alcune pose delle danze hanno spostamenti minori. Le emote personalizzate rimangono soggette ai limiti del destinatario.

## Fase 2 · Verifica indipendente dei listener

Il [test di collegamento binario](checks/emote-play/README.md) compila `LegacyListener` con la 2.2.7 e `PlayOrder` con la Legacy.8 originale. Il candidato non compare nei classpath di compilazione. `VerifyEmotePlay` carica poi gli stessi file compilati con una sola implementazione alla volta. Servono JDK 17 e le dipendenze pubbliche indicate nelle istruzioni. Il test usa UUID sintetici.

| Prova | Risultato su client e server |
|---|---|
| Legacy.8 originale | Errore atteso `NoSuchFieldError` su `EMOTE_PLAY` per il listener storico. Il moderno resta attivo. |
| Compat2 con primo accesso legacy | Superata. Una chiamata legacy, poi una moderna. |
| Compat2 con primo accesso moderno | Superata. Una chiamata moderna, poi una legacy. |

Il controllo verifica anche la rimozione dei listener, l'identità di giocatore e clip, il tick frazionario moderno e l'assenza di modifiche ai metadati. Usando volutamente Legacy.8 al posto del candidato la verifica fallisce. Questo distingue una regressione reale dal controllo negativo atteso.

## Prossimi passi

- Verificare in isolamento i punti di iniezione e la cancellazione dei comandi dopo la rimappatura. La presenza dei descrittori da sola non garantisce la compatibilità di ogni mixin.
- Controllare le sottoclassi server compilate con Legacy.8. La fase 1 ha cambiato le firme protette di `handleStreamEmote` e `streamEmote` per riaprire i punti di iniezione storici.
- Estendere i test alle chiamate storiche ancora scoperte e valutare la conversione di clip esterne senza perdere i dati PAL. Mantenere separati i test indipendenti dalle prove che richiedono ambienti privati.
