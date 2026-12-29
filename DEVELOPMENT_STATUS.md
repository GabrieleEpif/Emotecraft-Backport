# Compatibilità con le API storiche di Emotecraft

**Compat4.1 final · Candidata per il collaudo privato · 29 dicembre 2026**

Il ramo `dev/legacy-api-compatibility` parte dal commit pubblico `45698bc` di Emotecraft Backport per Fabric 1.19.2 e Java 17. L'obiettivo è consentire a mod già compilate per Emotecraft 2.2.7 build 50 di continuare a usare eventi, arresto e integrazioni server senza ricompilarle. La copertura delle API è parziale.

**Stato attuale.** Compat4.1 final è pronta per il collaudo privato. Il codice di `d9d8a0c` corregge l’ordine dei listener misti rispetto a `dca81e2`. Verificati in locale un’animazione esterna con il profilo originale in copia, le integrazioni sul dedicato senza utenti e 20 scambi fra due client su rete indipendente. Le fasi 15–18 distinguono questi risultati dai test delle build precedenti. Il collaudo con due utenti autorizzati sul server di prova originale resta aperto.

**Installazione.** Sostituire la sola implementazione di Emotecraft con `emotecraft-backport-3.2.0-b.build.176-legacy.8.compat4.1.final+mc1.19.2.jar`. Usare `player-animation-library-legacy-1.1.13-legacy.8+mc1.19.2.jar` su entrambi i lati e `bendable-cuboids-legacy-2.0.1-legacy.8+mc1.19.2.jar` solo sul client. Mantenere Player Animator 1.0.2 e Fabric API. Le due librerie di animazione hanno identificatori distinti. Evitare duplicati.

SHA-256 di Emotecraft nella consegna locale `4c7166662bec32f19637ba02a8d2fbaf1fa7ff1ddc05a6bdfc23a0df21a77b50`. Le impronte dei moduli PAL e Bendable Cuboids sono invariate rispetto alla fase 13.

[Cronologia del ramo](https://github.com/GabrieleEpif/Emotecraft-Backport/commits/dev/legacy-api-compatibility/) · [Listener](checks/emote-play/README.md) · [Metodi server](checks/server-hooks/README.md) · [Mixin sintetici](checks/server-hooks/fixture/README.md) · [Estensione precompilata](checks/server-hooks/extension/README.md)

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

## Fase 3 · Ripristino delle estensioni server moderne

La revisione di Compat2 ha individuato due firme protette di Legacy.8 che erano state sostituite dalle firme storiche. Una sottoclasse che usava i metodi con `IServerNetworkInstance` poteva perdere la propria ridefinizione o fallire una chiamata a `super`. Aggiungere entrambe le versioni direttamente alla stessa classe avrebbe reso ambigui i selettori dei mixin basati solo sul nome.

- `StreamHooks` ripristina i metodi protetti `handleStreamEmote(NetData, P)` e `streamEmote(NetData, P, boolean, boolean)`. Le sottoclassi che lavorano soltanto con connessioni non devono implementare una nuova conversione a entità.
- `AbstractServerEmotePlay` dichiara un solo metodo per ciascuno dei due nomi storici. Conserva la verifica del mittente e condivide la validazione e la trasmissione con il percorso moderno. `ClassicLookup` conserva il metodo ponte con risultato `Object`.
- `EmotecraftFabricMod.Server` passa l'entità del giocatore ai punti di iniezione storici. Il codice Fabric non trasmette direttamente dalla connessione. I listener e i codec delle fasi precedenti sono invariati.

**Build e test mirati.** `:emotecraft:remapJar` ha prodotto Compat3-dev con JDK 17. I tre casi di `ServerStreamContractTest` hanno verificato che le ridefinizioni moderne siano chiamate una sola volta, che il rifiuto della verifica blocchi la trasmissione e che un mittente diverso dalla connessione corrente venga respinto. Anche i controlli di collegamento di `ClassicLinkTest` sono passati.

La [verifica sul JAR rimappato](checks/server-hooks/README.md) ha superato tre gruppi di controlli. Ha seguito la registrazione del callback Fabric fino a `ServerCommands.register` e `EmoteCommands.install`, verificato i punti di iniezione storici e il ponte UUID, e seguito i metodi moderni fino alle chiamate con il giocatore effettivo. Il controllo negativo su Compat2 ha rilevato le firme moderne mancanti.

I risultati della fase 1 si riferiscono a Compat2. I mixin che cercano un metodo moderno dichiarato direttamente nella classe concreta possono richiedere un adattamento perché i due metodi sono ora ereditati.

## Fase 4 · Iniezioni sintetiche con Fabric

La [prova indipendente](checks/server-hooks/fixture/README.md) usa un modulo di test separato dal JAR di produzione. Fabric Loader 0.16.0 ha applicato i mixin su Minecraft 1.19.2 con Compat3-dev, Fabric API 0.77.0, Player Animator 1.0.2 e PAL Legacy.8. Il processo di preavvio è terminato con codice 0 senza creare un mondo.

| Controllo | Esito |
|---|---|
| Risoluzione di `@Shadow getPlayerNetworkInstance(Object)` | Mixin applicato senza errore di collegamento. |
| `ServerCommands.register` | Un solo intervento. Il dispatcher Brigadier di prova è rimasto vuoto. |
| `handleStreamEmote` e `streamEmote` | Un intervento ciascuno. L'annullamento ha impedito di raggiungere la ricerca dell'entità. |

Il test usa selettori per nome, un'entità sintetica e un dispatcher isolato. Non simula una sessione di gioco. Il modulo di prova è escluso dalla build Gradle e va tenuto fuori dalle installazioni di gioco.

## Fase 5 · Estensione server precompilata

Il [test di una sottoclasse esterna](checks/server-hooks/extension/README.md) compila `PeerExtension` con il JAR originale di Legacy.8 dopo averne controllato l'impronta. Il candidato entra nel classpath solo durante l'esecuzione, al posto della versione originale. I due confronti usano bytecode identico per l'estensione.

| Versione caricata | Risultato |
|---|---|
| Compat2 | La richiesta fallisce con `AbstractMethodError` su `playerEntity`. La vecchia sottoclasse non implementava questo metodo aggiunto in seguito. |
| Compat3-dev | Passano la ricezione del pacchetto, le due ridefinizioni con le chiamate a `super`, un solo evento e un solo invio. Il tracker conserva l'oggetto PAL originale e il listener riceve il tick 3,25. |

La correzione della fase 3 consente alla sottoclasse di continuare a lavorare con la connessione. Il percorso Fabric mantiene i controlli che richiedono l'entità. Questa verifica riguarda il contratto di una sottoclasse Java. Non garantisce l'accesso tramite reflection a metodi ereditati se il chiamante usa `getDeclaredMethod`.

## Fase 6 · Clip esterne, eventi e librerie

- `ClassicClip` accetta animazioni costruite da altre mod con Player Animator 1.0.2. Converte all'ingresso dell'API tramite il formato comune v2. Conserva UUID, tempi, convenzione di loop, curve rappresentabili e metadati compatibili. Un oggetto di ritorno creato dal backport mantiene l'originale PAL e il tick frazionario. Le viste interne di `ClassicPayload` rimangono leggere. La conversione non viene invocata dal renderer.
- `ClassicClientEvents` e `ClassicServerEvents` espongono anche i campi di verifica e arresto con i vecchi descrittori. Gli eventi di arresto locale e remoto restano distinti. Nella verifica storica `FAIL` rifiuta, `CONSUME` accetta e termina la catena, `SUCCESS` lascia continuare gli altri listener. La vista completa viene creata solo se ci sono listener storici.
- `ServerEmoteAPI` ripristina gli overload per playback normale e forzato, ricerca per UUID, lettura da stream e accesso alle raccolte caricate, pubbliche e nascoste. Le raccolte sono copie. Modificarle non altera i permessi o il catalogo del server. I lettori disponibili restano quelli del backport.
- `ServerEmoteAPI` ed `EmotePlayTracker` espongono due descrittori JVM per `getPlayedEmote`. Il codice legacy riceve la propria coppia clip/tick intero. I client moderni conservano la coppia PAL/tick frazionario. Gradle genera due metodi sintetici perché Java non consente overload distinti solo per il tipo di ritorno.
- Il primo tentativo di compilazione rendeva ambiguo `verify(null, id)`. Contrassegnare le due firme di verifica storiche come ponti sintetici ha preservato il comportamento dei sorgenti moderni. `ClassicApiTest` copre le clip esterne, i due tipi di ritorno, le pose, le interpolazioni e i metadati. I 19 casi mirati sono passati su JDK 17 e il JAR rimappato è stato prodotto.

Il formato v2 non rappresenta tutte le caratteristiche PAL. Le espressioni dinamiche, la scala, l'asse secondario di flessione e gli oggetti musicali specifici di una libreria non hanno una conversione generale senza perdita. Non si copiano indicatori di autorizzazione o risultati di validazione dalle mod chiamanti.

## Fase 7 · Catalogo, arresto sincrono e compilazione pulita

- Un programma compilato contro 2.2.7 generava una `ClassCastException` leggendo il catalogo. Entrambe le API espongono `clientEmoteList()Collection` dopo la cancellazione dei generici. `ClassicCatalog` riconosce le classi chiamanti che fanno riferimento al solo tipo storico e memorizza la decisione per classe. La lista è una copia in sola lettura che converte ogni voce al primo accesso. Con entrambe le API nella stessa classe, chiamate indirette o bytecode non disponibile la scelta può risultare ambigua e prevale PAL. I nuovi sorgenti possono usare i metodi espliciti `classicEmoteList()` e `clientAnimations()` di `ClientEmoteAPI`.
- `EmoteMenu`, `AdvancedSearch`, `ExportMenu` ed `EmotecraftClientFabricMod` accedono direttamente al catalogo PAL. Il rilevamento del chiamante è limitato all'API esterna ambigua. `ClassicApiTest` verifica il riuso della stessa vista e dello stesso payload per 10.000 letture, il cambio di tick e la rimozione del riferimento. È un controllo di riuso, senza misure della memoria totale.
- `ClassicClip` ed `EmoteDataPacket` ripristinano nella scrittura storica i tempi di arresto e di ripresa originali, incluso il tick zero, e il flag relativo al contenuto. PAL continua a usare internamente la propria convenzione per i cicli.
- Un listener può interrompere un'emote durante `EMOTE_PLAY`. `ClientEmotePlay` annulla l'avvio locale in sospeso. `AbstractServerEmotePlay` controlla la revisione di `EmotePlayTracker` dopo il callback per evitare un avvio superato. `ServerStreamContractTest` verifica una sola notifica di stop agli osservatori, lo stop al mittente e il tracker vuoto.
- La prima build incrementale aveva il nome corretto ma il descrittore Fabric di Compat3-dev. In `build.gradle` la versione viene ora fissata prima che Gradle registri gli input delle risorse. Verificato il descrittore della nuova build pulita e confrontato ogni elemento dei due archivi. Solo `fabric.mod.json` è cambiato. SHA-256 del JAR di Emotecraft verificato `74bdf3c5670dcb6515fcbcb3d07c22224782d2824b9a92812c58849c06a2cce6`.
- JDK 17 e Gradle offline, rimappatura riuscita. Superati tutti i 27 casi di `ClassicApiTest`, `ClassicLinkTest`, `ClassicBuiltinsTest`, `ListenerContractTest`, `ServerStreamContractTest`, `EmotePlayTrackerTest` ed `EmoteFragmentsTest`, nessun caso saltato. Il vecchio launcher autonomo dei listener richiede anche Netty dopo l'introduzione delle viste complete.

## Fase 8 · Collegamento binario sul JAR rimappato

- [Test indipendente delle API](checks/legacy-api/README.md) con JDK 17 e `-Xverify:all`. `Consumer227` è compilato contro 2.2.7 build 50 e Player Animator 1.0.2. `ModernFixture` usa il backport Legacy.8 originale. L'impronta del programma storico resta invariata e in esecuzione l'unica implementazione di Emotecraft disponibile è Compat4.
- Superati i cinque gruppi di `VerifyConsumer`. Coprono clip esterna e playback forzato, eventi di stop e verifica, librerie e lettura JSON, cataloghi tipizzati e arresto sincrono. Il provider client è sintetico. Il server esegue il codice di streaming del backport con una connessione in memoria.
- Il caricatore isolato di `VerifyEmotePlay` falliva con `NoClassDefFoundError` per `Unpooled`. Aggiunte le due librerie Netty già presenti nel gioco. Confermato l'errore di collegamento atteso sul riferimento Legacy.8 e il successo su Compat4 in entrambi gli ordini di registrazione, con una sola chiamata per listener client e server.
- `VerifyServerHooks` ha verificato la registrazione dei comandi, le firme legacy dichiarate e i metodi moderni ereditati. `VerifyExtension` ha eseguito l'estensione server compilata su Legacy.8, inclusi evento e inoltro. Nessun errore di collegamento nei 34 membri esaminati delle API eventi e del tracker. L'analisi statica non copre richiami costruiti dinamicamente.

## Fase 9 · Partita con server integrato e durata degli oggetti

La prova è stata eseguita sul JAR della fase 7 in una copia privata con le altre mod invariate, configurazioni locali rigenerate, servizi esterni esclusi e una sonda di prova. Il materiale del profilo rimane privato. Minecraft ha raggiunto il menu, creato il mondo, negoziato il protocollo e terminato con codice 0. Nessun crash o errore di collegamento attribuibile al backport nella sessione.

| Prova | Risultato osservato |
|---|---|
| Ruota e libreria | Conflitto su un tasto predefinito. Dopo l'assegnazione di un tasto libero nella copia, apertura della ruota, selezione, stop con clic destro e apertura del catalogo riusciti. |
| Emote personalizzata | Un file JSON sintetico importato tramite la schermata della libreria ha portato il totale da 11 a 12. Identificativo rilevato sul client e sul server integrato. |
| Riproduzione e arresto | Tre emote integrate e una importata, un avvio per richiesta su ciascun lato. Stop da client e da server verificati. Evento di attacco di Better Combat con spada rilevato e riproduzione successiva riuscita. |
| Restrizione temporanea | Nessuna clip locale attiva subito dopo la richiesta, né ai tick 1, 2 e 5. Ricevuto lo stop e nessun evento di avvio server. Alla scadenza naturale, una nuova richiesta produce un solo avvio server. |
| Memoria dell'adattatore | [VerifyLifetime](checks/legacy-api/README.md) su JDK 17, Serial GC e heap da 80 MiB. Dopo 512 cicli sono stati liberati tutti i 2.560 riferimenti deboli osservati, mantenendo vivi tracker e pacchetto. Il risultato è limitato agli oggetti esaminati. |

Il test di riuso e quello di raggiungibilità non misurano il frame rate. Il conteggio degli eventi nella partita e quello degli invii nel test indipendente non costituiscono una misura globale del traffico di rete.

## Fase 10 · Copie modificate e ritrasmissione in Compat4.1

Prima della correzione, cinque dei nuovi casi di `ClassicApiTest` fallivano. Le due copie modificate riutilizzavano la clip non modificata. In tre inoltri storici un arresto al tick 42 veniva letto come 41. Le modifiche restano in Emotecraft Backport.

| Classe | Modifica |
|---|---|
| `ClassicClip` | L'associazione all'originale PAL e al tick vale solo per la vista restituita. Una copia costruita con `mutableCopy()` viene convertita con i propri dati anche se mantiene lo stesso UUID. |
| `EmoteDataPacket` e `ClassicClip` | Dopo la normale lettura e validazione del pacchetto v2 si conservano i tempi validi di stop e ripresa e il flag relativo al contenuto. Verificato l'inoltro al lettore 2.2.7 con punti di ripresa 0, 1 e 6 e un offset nel buffer. |
| `NewAnimPacket` | Dopo la lettura PAL, rende esplicito il valore predefinito dell'interpolazione per clip Player Animator. Il lettore storico conserva l'ultimo fotogramma dopo il passaggio moderno. Verificate entrambe le direzioni di interpolazione e il tick frazionario. |

Il formato PAL v5 non distingue tutti i valori storici di ripresa e non contiene il flag storico o lo stop separato dei loop. Questi metadati possono quindi andare persi se il percorso include il formato moderno. Nessuna estensione del protocollo o pacchetto aggiuntivo. Player Animator, PAL e Bendable Cuboids sono invariati.

Compilazione pulita e rimappatura riuscite. **34 test su 34** superati senza casi saltati. Sul JAR `999ab5391ffbca3a60552a2f38f6299f3cf1208bab51a0fd102cc7b9082cc0d7` sono passati `VerifyConsumer`, `VerifyEmotePlay`, `VerifyServerHooks`, `VerifyExtension` e `VerifyLifetime`. Rilasciati tutti i 2.560 riferimenti deboli del controllo.

### Prova dedicata della revisione precedente

Prima della correzione, un client Compat4 ha avviato tutte le 11 emote integrate con UUID corrispondenti e le ha fermate su un server locale 2.2.7 build 50. Il server di prova richiedeva adattamenti per dipendenze esterne e per l'accesso locale. Una regola di accesso indipendente impediva il secondo utente sulla stessa macchina. Il test misura la comunicazione client-server con un singolo giocatore.

## Fase 11 · Clip esterna in partita e osservatore 2.2.7

- Con il codice di `e59dfe7`, menu e mondo locale raggiunti con le mod di gioco originali e Art Of Motion aggiunta alla copia. Ruota aperta usando il tasto del profilo. Libreria, importazione di un file JSON sintetico, riproduzione, stop, inibizione e successiva ripresa verificati.
- Un chiamante compilato separatamente contro 2.2.7 ha creato una `KeyframeAnimation` assente dal catalogo e ha invocato `playEmote(KeyframeAnimation)`. Confermati lo stesso UUID sul client e sul server integrato, un solo evento di avvio server e arresto su entrambi i lati con la firma storica.
- Art Of Motion risultava attiva. In questa prima sessione non è stato osservato l'evento di attacco di Better Combat. Il processo è terminato con codice 0 ma la prova complessiva è parziale. Sono in corso controlli sull'interazione e sulle risorse attive.
- In un banco di rete indipendente con Fabric e Better Combat, un client Compat4.1 ha inviato le 11 emote integrate e una personalizzata a un server 2.2.7 con un secondo client 2.2.7. L'osservatore ha ricevuto l'UUID corretto, riprodotto e fermato tutte e 12 le clip. Un solo avvio per richiesta su ciascuno dei tre partecipanti. Tre controlli di durata superati. Il banco non comprende le regole del profilo privato.

## Fase 12 · Profilo di gioco, rete e riproducibilità

**Partita locale con Compat4.1**. Sulla copia con gli altri JAR originali, le configurazioni di gioco, gli script, i quattro pacchetti di risorse attivi e i comandi da tastiera originali sono passati 93 controlli della sonda. Sono esclusi dati personali, servizi esterni e connessioni pubbliche. L'importazione personale è abilitata nella copia. Nessun errore di collegamento del backport osservato. Uscita 0.

- Confermati ruota, libreria, file personalizzato, clip esterna creata con le classi 2.2.7, avvio e arresto dai due lati. La registrazione dei comandi risulta annullata sia nel dispatcher del server integrato sia nell'albero del client.
- Inibizione attiva prima della richiesta e durante una danza. Nel primo caso il server non ha pubblicato l'avvio. Nel secondo la danza si è fermata anche sul server. Dopo la scadenza la riproduzione è tornata disponibile.
- Salita a cavallo mediante interazione a mano vuota, stessa cavalcatura confermata da entrambi i lati. La ruota ha rifiutato la richiesta in sella. Dopo la discesa, avvio e stop regolari. Il rifiuto della ruota da solo non prova il filtro di un server dedicato.
- Con la stessa spada e recupero completo, il clic su un blocco ha attivato lo scavo senza attacco. In aria è stato rilevato un evento di attacco di Better Combat. Il confronto spiega perché un clic non è una prova sufficiente dell'evento.

**Rete indipendente**. In ogni riga il mittente usa Compat4.1. Ogni prova di riproduzione ha controllato l'UUID, un singolo avvio per partecipante e lo stop dell'osservatore. I tre controlli temporali includono la riproduzione oltre il primo ciclo di due danze.

| Server | Osservatore | Integrate | Personalizzata | Durata |
|---|---|---|---|---|
| 2.2.7 | 2.2.7 | 11/11 | 1/1 | 3/3 |
| 2.2.7 | Compat4.1 | 11/11 | 1/1 | 3/3 |
| Compat4.1 | 2.2.7 | 11/11 | 1/1 | 3/3 |
| Compat4.1 | Compat4.1 | 11/11 | 1/1 | 3/3 |

**Server dedicato di laboratorio**. Con le integrazioni di gioco, Compat4.1 è arrivata a fine avvio con il comando annullato. Verifica senza giocatori. La distribuzione client completa non si avvia invariata come server. Tre componenti dipendenti dal client o da un servizio esterno sono assenti sul dedicato, che usa dipendenze aggiuntive e un adattamento per un campo mancante di una mod terza. Un errore di introspezione di una classe client nello scripting è presente anche con 2.2.7. Non è stato eseguito il collaudo a due giocatori con i vincoli del profilo privato.

**Ricompilazione da archivio Git**. I tre moduli sono stati ricostruiti separatamente dall'archivio di `77f235f`. Emotecraft è identico byte per byte al JAR di `e59dfe7`. Nelle dipendenze le 223 classi di PAL e le 30 di Bendable Cuboids sono identiche a Legacy.8. Differiscono solo il nome visualizzato e i titoli di tre documenti.

## Fase 13 · Verifica della consegna

- Dal mittente originale 2.2.7 build 50 al server e all'osservatore Compat4.1 sono state riprodotte e fermate tutte le nove emote incluse nel JAR storico. Sommando le cinque combinazioni indipendenti si ottengono 53 prove di serie, quattro personalizzate e 12 controlli di durata superati. Non è stato provato l'invio di una clip personalizzata dal mittente 2.2.7.
- Sul dedicato di laboratorio Compat4.1 sono state verificate in esecuzione quattro iniezioni delle mod di gioco, tre sul percorso server e una sulla registrazione dei comandi. Confermato l'annullamento sia sul dispatcher reale sia su un dispatcher separato. I server dedicati con il profilo hanno salvato i mondi ma sono rimasti processi attivi che il supervisore ha dovuto terminare. Il banco di rete indipendente ha completato la chiusura ordinaria.
- Una riconnessione di Compat4.1 sul dedicato 2.2.7 di laboratorio è stata respinta dal controllo di accesso del profilo. Era stato osservato un rifiuto anche alla riconnessione del client 2.2.7. Il controllo è rimasto attivo. Il risultato con due client indipendenti non convalida due giocatori contemporanei nel profilo privato.

**Sessione con i tre JAR ricompilati e Art Of Motion attiva**. La copia con tutte le mod di gioco originali e l'estensione ha caricato le risorse e raggiunto il mondo locale. Verificati nuovamente importazione, stop, clip esterna e inibizione. Con la stessa spada il clic sul terreno ha avviato lo scavo e quello in aria ha prodotto un solo evento di Better Combat, seguito dalla corretta riproduzione di Backflip. Il controllo si limita alle azioni e agli stati osservati. Non certifica tutte le pose disponibili.

La sonda ha registrato **93 controlli riusciti e uno fallito**, uscita del processo 0. A cavallo la ruota ha rifiutato la richiesta. L'ulteriore chiamata diretta a `playEmote(KeyframeAnimation)` in sella ha invece generato un evento di avvio sul server integrato. Al decimo tick entrambi i lati erano inattivi. La verifica richiedeva che non si generasse nessun evento. La fase 14 confronta questa aspettativa con l'implementazione originale.

### JAR della prova

| Modulo | SHA-256 |
|---|---|
| Emotecraft Backport Compat4.1 | `999ab5391ffbca3a60552a2f38f6299f3cf1208bab51a0fd102cc7b9082cc0d7` |
| Player Animation Library Backport 1.1.13 Legacy.8 | `29d4d5d5e6a1c686d6a947d59579f43e777b40325e8dbbee21f7a675621b08ba` |
| Bendable Cuboids Backport 2.0.1 Legacy.8 | `8a039d838b29085b13a0bcb8d14bff2b368a612cfa063aad312e99f02371d939` |

## Fase 14 · Confronto diretto con 2.2.7 a cavallo

I primi due tentativi con una cavalcatura selvatica sono scaduti in attesa di tre tick di immobilità. Nessuna chiamata misurata in quei due tentativi. Il confronto successivo ha usato due mondi locali con lo stesso seed, le stesse risorse, Art Of Motion attiva, un cavallo domestico sellato e lo stesso bytecode compilato contro 2.2.7. Interazione a mano vuota, stato in sella verificato da entrambi i lati e assenza dell'effetto di inibizione.

| Osservazione | 2.2.7 build 50 | Compat4.1 |
|---|---|---|
| Chiamata diretta a cavallo fermo | Accettata | Accettata |
| Avvii client e server integrato | Uno per lato | Uno per lato |
| Tick 0, 1, 2, 5, 10 e 15 | Stesso UUID attivo sui due lati | Stesso UUID attivo sui due lati |
| Stop esplicito al tick 18 | Entrambi inattivi al tick 21 | Entrambi inattivi al tick 21 |
| Avvio e stop dopo la discesa | Riusciti | Riusciti |

Entrambe le sessioni si sono chiuse con codice 0. L'aspettativa di zero eventi della fase 13 era errata per questa chiamata nel mondo integrato. Il confronto dimostra parità nel caso misurato e conserva il risultato negativo originario. La causa esatta dello stop anticipato nella prima sessione non è stata isolata. La regola specifica del server dedicato richiede una verifica separata con un giocatore connesso.

### Limiti e prossime verifiche

- Servono due postazioni autorizzate e i componenti dedicati originali per convalidare la sincronizzazione con tutte le integrazioni di gioco senza adattamenti del server. Restano da verificare le condizioni legate a ruoli o stati privati non disponibili localmente e la chiusura ordinaria del dedicato completo.
- Il supporto binario copre le chiamate descritte. La ricompilazione di sorgenti storici può richiedere interventi. Restano i vincoli del catalogo a tipo generico cancellato, del protocollo v2 e dei metadati storici non rappresentabili nel formato PAL.
- Nessun collegamento a server pubblici. Nessun rilascio o modifica del ramo principale.

## Fase 15 · Ordine di registrazione e revisione del codice

La lettura di un campo storico registrava tutti gli adattatori, compresi quelli senza listener. I callback storici venivano raggruppati nel punto del primo accesso. Bastava registrare uno stop per dare precedenza a un verificatore storico aggiunto molto più tardi. Un `CONSUME` storico poteva quindi precedere un `FAIL` moderno già registrato. Nella verifica aggiuntiva su `dca81e2` fallivano 27 controlli su 44, sei dei quali cambiavano la decisione finale.

- `ClassicEvent` registra un adattatore sul corrispondente evento PAL per ogni iscrizione e rimuove il primo listener equivalente, come Player Animator. Le iscrizioni multiple esplicite rimangono distinte.
- `ClassicClientEvents` e `ClassicServerEvents` mantengono gli invocatori storici. `ClientEmoteEvents` e `ServerEmoteEvents` creano la vista storica al primo listener che la richiede e la condividono entro la singola emissione, anche con listener moderni interposti. Le verifiche si fermano al primo risultato terminale secondo le convenzioni di ciascuna API.
- [Prove indipendenti](checks/legacy-api/README.md) con `Mixed227` compilato contro 2.2.7 build 50 e `MixedOrder` contro Legacy.8. Sulla nuova build passano 44/44 controlli su sette eventi e tutti e sei i gruppi di `VerifyConsumer`. Confermati anche i due ordini di `VerifyEmotePlay`, i descrittori dei metodi server e l'estensione binaria moderna.
- `VerifyModernSurface` ha ritrovato i 604 metodi e costruttori e i 129 campi pubblici o protetti analizzati nelle 123 classi del modulo Legacy.8. L'analisi considera le firme JVM e i metodi ereditati. Non esclude ambiguità dei sorgenti quando si passa un valore nullo senza tipo.
- Il confronto delle istruzioni nel tick del client, nel tick e nel rendering del menu, nella ricerca e nell'esportazione non rileva elaborazioni aggiuntive. Unica normalizzazione, il titolo del menu già rinominato sulla base pubblica. Il catalogo moderno interno accede direttamente alle clip PAL. Il rilevamento della generazione del chiamante resta confinato alla richiesta ambigua della lista. Una richiesta esplicita della vista storica completa ha un costo di conversione.
- Ricompilazione pulita e rimappatura riuscite con JDK 17. 34 test mirati superati senza casi saltati. `VerifyLifetime` ha rilevato il rilascio di 2.560 riferimenti deboli dopo 512 cicli. Nessun nuovo test di un'ora. Nessuna modifica alle restrizioni delle integrazioni o alla logica di rendering.

## Fase 16 · Chiusura del dedicato

Confronto fra 2.2.7 build 50 e la build di `dca81e2` con configurazione di laboratorio equivalente, nessun accesso di giocatori e salvataggio completato. A circa 5 e 65 secondi dal salvataggio l'unico thread applicativo non daemon residuo era un timer. La correlazione degli identificativi Java nei dump con gli eventi di creazione dei thread di Java Flight Recorder identifica in entrambi i casi un osservatore di configurazione di una dipendenza esterna. Il supervisore ha terminato entrambe le JVM. La diagnosi locale non indica una regressione di Emotecraft. Il backport non interviene sui thread delle altre mod.

## Fase 17 · Prestazioni locali e programma precompilato in gioco

Minecraft 1.19.2 con server integrato, Java 17, G1, heap da 256 a 4.900 MiB, quattro processori logici visibili alla JVM. Finestra 936 × 704, VSync disattivato, frequenza senza limite, distanza grafica 4 chunk e simulazione 5. Ogni versione usa un nuovo processo, una copia dello stesso mondo per profilo, la stessa visuale frontale e un’animazione sintetica di testa e braccio in ciclo di 60 tick.

Dopo il caricamento e 22 secondi di riscaldamento con la clip attiva, due finestre da 12 secondi distanziate di 2 secondi. Gli FPS sono il numero di intervalli diviso il tempo misurato. Mediana e 95° percentile descrivono gli intervalli fra due eventi di fine rendering del mondo. Un p95 più basso indica una durata minore per il 95% dei frame del campione.

Le allocazioni misurate da ThreadMXBean riguardano il thread di rendering nel suo insieme. La colonna heap indica minimo e massimo di quattro letture dell’intera JVM ai bordi delle finestre. Non misura la memoria trattenuta dalla sola mod o il picco assoluto e risente della fase di garbage collection. I due profili sono confrontabili solo al loro interno.

Il profilo ridotto comprende Fabric API, Player Animator 1.0.2, Cloth Config e le dipendenze proprie delle build. Il profilo completo usa la copia delle mod di gioco originali e delle risorse attive, con una sonda client esterna e i servizi di rete esterni esclusi. L'estensione opzionale di movimento non è stata aggiunta. Legacy.8 è stata misurata solo nel profilo ridotto perché mancano le firme storiche richieste da quello completo.

| Profilo | Emotecraft | FPS | Mediana ms | p95 ms | KiB/frame | MiB/s | Heap MiB |
|---|---|---:|---:|---:|---:|---:|---:|
| Ridotto | 2.2.7 b50 | 1109,75 | 0,844 | 1,212 | 333,87 | 361,83 | 1125-2918 |
| Ridotto | Legacy.8 | 1770,02 | 0,533 | 0,699 | 155,79 | 269,29 | 984-2614 |
| Ridotto | Compat4.1 final | 1771,84 | 0,538 | 0,650 | 157,62 | 272,73 | 969-2627 |
| Completo | 2.2.7 b50 | 746,27 | 1,263 | 1,651 | 499,12 | 363,75 | 2729-3497 |
| Completo | Compat4.1 final | 1022,38 | 0,927 | 1,156 | 313,15 | 312,66 | 3054-4169 |

In ambiente ridotto la finestra era in primo piano per Legacy.8 e Compat4.1 final e in secondo piano per 2.2.7. Il confronto più diretto è quindi fra le due versioni del backport. L’andamento dei campioni non evidenzia un calo sistematico degli FPS. Le allocazioni per frame sono aumentate dell’1,17% rispetto a Legacy.8. La mediana è salita di 0,005 ms, il p95 è sceso di 0,049 ms. La durata limitata delle prove non consente di attribuire piccoli scarti alla sola retrocompatibilità.

Sul profilo completo, con la finestra in primo piano per entrambe le versioni, la differenza osservata rispetto a 2.2.7 è stata di +37,0% negli FPS e -37,3% nei KiB allocati per frame. Il p95 è sceso da 1,651 a 1,156 ms. L’heap campionato era invece più alto con Compat4.1 final, fino a 4.169 MiB contro 3.497 MiB nei quattro punti di misura. Queste letture non bastano a dimostrare né una perdita di memoria né un risparmio di memoria residente. Un solo processo per versione e profilo, su una sola macchina. I risultati riguardano la scena misurata e non prevedono le prestazioni sul server originale.

Dopo la misura in partita sul profilo completo, lo stesso codice compilato contro 2.2.7 ha eseguito una seconda clip esterna su entrambe le versioni. Al decimo tick identità coincidenti su client e tracker, un avvio per lato. Dopo lo stop, nessuna clip attiva e un arresto per lato. Le cinque sessioni di misura si sono chiuse con codice 0.

Sono state aggiunte anche quattro verifiche di identità della vista storica per avvio e verifica client e server. Due listener storici separati da uno moderno ricevono lo stesso oggetto entro la singola emissione. Superate sul JAR della revisione `d9d8a0c`.

## Fase 18 · Conferma sul dedicato, rete mista e pacchetto di collaudo

Il JAR finale è quello del commit `d9d8a0c`. Sul dedicato di laboratorio con le integrazioni di gioco, senza utenti collegati, sono presenti tutte e quattro le iniezioni attese. Il comando `/emotes` resta assente sia nella registrazione di prova sia nel dispatcher del server avviato. La prova verifica il caricamento e la cancellazione del comando. Per verificare gli effetti delle restrizioni su giocatori con ruoli differenti occorrono due postazioni autorizzate.

Il mondo è stato salvato. Anche con il JAR finale, a circa 5 e 65 secondi dal salvataggio, l’unico thread applicativo non daemon residuo era il timer dell’osservatore di configurazione di una dipendenza esterna. L’identificativo coincide con l’avvio registrato da Java Flight Recorder. È lo stesso risultato ottenuto con la 2.2.7 build 50 e la precedente Compat4.1. Il supervisore ha terminato il processo residuo dopo la seconda misura. La chiusura spontanea della JVM resta un problema nell’ambiente provato. Non è stato aggiunto alcun meccanismo per forzarla nel backport.

Su un **secondo dedicato indipendente** con Compat4.1 final, due client hanno alternato i ruoli con emote di serie. L’ambiente di rete comprendeva le librerie richieste e l’integrazione di combattimento, senza le restrizioni del profilo privato.

| Mittente | Osservatore | Avvio e arresto |
|---|---|---:|
| Compat4.1 final | 2.2.7 build 50 | 11/11 |
| 2.2.7 build 50 | Compat4.1 final | 9/9 |

Per ciascuno scambio sono stati controllati il mittente, l’identità della clip sul server e sui client, lo stop remoto e lo stato inattivo finale. Gli ascoltatori sul backport erano, nell’ordine, uno moderno, uno compilato contro 2.2.7 e un secondo moderno. In 89 gruppi di eventi si sono osservate 267 chiamate, una per iscrizione e nell’ordine previsto.

- Server, 20 `EMOTE_PLAY` e 20 `EMOTE_STOP_BY_USER`.
- Client, 20 `EMOTE_PLAY`, 11 `LOCAL_EMOTE_STOP`, 9 `EMOTE_VERIFICATION` e 9 `EMOTE_STOP`.

Le verifiche osservate in rete hanno restituito `PASS`. Il percorso di serie non ha invocato `EMOTE_VERIFICATION` sul server. L’ordine dei veti server è coperto dai test indipendenti della fase 15. La prova di rete misura eventi e stato, senza confrontare i fotogrammi. I due client e questo dedicato sono usciti con codice 0. Al termine di entrambe le prove tutte le porte locali coinvolte erano libere.

Una seconda compilazione da un archivio pulito del commit pubblico `d9d8a0c` ha riprodotto byte per byte i tre JAR. Rispetto alla candidata di `dca81e2` le differenze interne al JAR di Emotecraft sono limitate alle classi degli eventi e alla versione nel descrittore Fabric. Nessun cambio di identificatore, protocollo, restrizioni o librerie distribuite.

**Decisione.** Pacchetto pronto per il collaudo privato. Per le interazioni verificate non occorrono modifiche né ricompilazioni del componente preesistente. Restano da verificare sulla distribuzione originale l’accesso e la riconnessione di due utenti indipendenti, i ruoli, le restrizioni in sella e durante la riproduzione, la sincronizzazione delle clip personalizzate e la chiusura del processo sul sistema effettivo.
