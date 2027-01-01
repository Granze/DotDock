# DotDock sul Pixel 3a

Guida per DotDock 0.6.7.

## 1 · Orologio e menu

Installa il pacchetto come aggiornamento di DotDock sul telefono. Tocca un punto qualsiasi dell’orologio per aprire le preferenze. Durante la chiamata usa il puntino verde salvia in alto a destra. La × e il tasto Indietro tornano all’orologio. Dopo la configurazione puoi usare il telefono senza computer.

DotDock segue la lingua del telefono. Menu, messaggi e data sono disponibili in italiano e inglese. Se nessuna delle lingue preferite è supportata, usa l’inglese. Il Fuzzy Clock resta in inglese.

In orizzontale trovi la scheda del Dot a sinistra e gli interruttori a destra. Dopo la configurazione tocca la scheda in qualsiasi punto per chiamare. Per entrare in ChatGPT senza chiamare scegli **Scorciatoie → Apri ChatGPT**.

- **Stile orologio** offre Semplice, Grassetto, Flip Clock e Fuzzy Clock. Le cifre digitali hanno posizioni fisse. Il Flip Clock gira solo le palette delle cifre che cambiano. Alla selezione mostra un’anteprima del movimento se Android consente le animazioni.
- **Fuzzy Clock** scrive l’ora in inglese, arrotondata ai cinque minuti più vicini. Alle 12:32 leggi “It’s half past twelve”. Alle 12:33 leggi “It’s twenty-five to one”.
- **Solo orario** nasconde data e batteria, ingrandisce e centra l’orologio. Tutta la superficie rimane sensibile al tocco.
- **Temperatura batteria** si trova in alto nelle preferenze, accanto al termometro. Il valore in °C si aggiorna quando Android invia una nuova lettura. Se manca la lettura, compare «Non disponibile».
- **Luminosità automatica** adatta il display alla luce della stanza. Al buio le cifre assumono un colore più caldo. Per provarla, copri per cinque secondi la zona della fotocamera frontale e poi lasciala libera. La risposta è graduale.
- **Luminosità fissa** compare se disattivi la regolazione automatica o se manca il sensore. Sposta il cursore dal 3% al 100%. La scelta vale solo per DotDock. Se avevi attivato la vecchia modalità notte, dopo l’aggiornamento trovi il livello fisso al 4%.
- **Blocca in orizzontale** fissa l’orientamento di DotDock. ChatGPT decide il proprio orientamento. Disattiva **Schermo acceso in carica** per rispettare il normale timeout di Android quando il caricatore è collegato.
- Puoi attivare **Schermo acceso a batteria** per tenere visibile DotDock anche senza caricatore. Se il telefono è scollegato e la batteria scende al 10% o meno, ricompare la percentuale anche con **Solo orario**.

Se Android segnala che la batteria è surriscaldata o che il telefono ha raggiunto un livello termico grave, sull’orologio compare un avviso anche con **Solo orario**. Se il caricatore è collegato, scollegalo. Lascia raffreddare il telefono in un luogo ventilato. L’avviso scompare quando entrambe le segnalazioni rientrano. DotDock non controlla la ricarica e non registra le temperature. L’assenza di un avviso non garantisce che il guscio sia ventilato a sufficienza.

## 2 · Preparare la chiamata

Accedi a ChatGPT sul telefono. Al primo avvio, se abiliti **DotDock · Comando vocale** in Accessibilità, DotDock apre per pochi secondi la sezione Dot per cercare il nome vicino alla cornetta. La ricerca mantiene visibile l’orologio e non avvia chiamate. Il nome viene salvato in locale per il profilo e appare nella scheda, nei comandi e nelle scorciatoie. Se il titolo non è disponibile, la prima chiamata compatibile può fornire il nome. Controlla che la sezione Dot apra l’assistente desiderato. Il richiamo vocale sceglie il profilo Android. Se hai diversi Dot nello stesso profilo, verrà chiamato quello che ChatGPT apre nella sezione Dot. Ripeti il controllo quando cambi account.

![Chiamata simulata con avatar di prova](images/call-test.png)

La chiamata illustrata è una simulazione. Quando chiami da DotDock, all’avvio della chiamata vedi la foto già salvata per quel nome e quel profilo. Se ChatGPT invia prima l’immagine generica, DotDock mantiene la foto salvata in attesa di un’immagine diversa. Alla prima chiamata usa l’immagine disponibile nella notifica oppure l’iniziale del nome. Se cambi nome al Dot, la prossima chiamata compatibile aggiorna le etichette. Per insegnare al telefono a riconoscere il nuovo nome apri **Chiamate → Impostazione vocale** e scegli **Registra di nuovo il comando**.

1. Controlla [le notifiche di ChatGPT](#quali-notifiche-lasciare-attive). In **Chiamate → Schermata chiamata** leggi l’avviso. Se accetti, abilita l’accesso alle notifiche. Android concede visibilità anche sulle notifiche di altre app. DotDock filtra le chiamate di ChatGPT e salva nella memoria privata del telefono una miniatura dell’avatar per il profilo corrispondente. La scheda mostra l’iniziale fino alla prima chiamata che fornisce un’immagine.
2. Nella scheda del Dot tocca **Configura chiamate → Apri ChatGPT**. Controlla il nome del Dot, poi tocca la cornetta in ChatGPT. Se Android lo chiede, consenti a **ChatGPT** di usare il microfono mentre usi l’app. Saluta il Dot e torna in DotDock senza valigetta. La scheda mostrerà **Tocca per chiamare**. Ripeti la procedura per ciascun profilo.
3. Per rileggere i passaggi scegli **Guida → Prima chiamata**. Se hai già completato questa prova, puoi scegliere **Già fatto**. Questo pulsante non concede permessi. Se li hai negati, verifica il permesso Microfono nelle impostazioni Android della copia corretta di ChatGPT.
4. In **Comando della cornetta → Accessibilità** leggi i permessi di **DotDock · Comando vocale**. Se accetti, attiva il servizio. Può vedere e controllare lo schermo. Su richiesta cerca i controlli della sezione Dot di ChatGPT e aziona una sola cornetta. Non memorizza i messaggi.
5. Torna al menu e tocca la scheda con la cornetta e la scritta **Tocca per chiamare**. DotDock mantiene visibile l’orologio mentre apre la pagina del Dot in ChatGPT. Alla conferma della chiamata mostra l’avatar. Se tocchi l’orologio durante questo breve passaggio l’attesa si interrompe. Una chiamata già partita resta attiva in ChatGPT. Saluta il Dot. Al termine della chiamata riappare l’orologio.

### Quali notifiche lasciare attive

In **Impostazioni Android → App → ChatGPT → Notifiche** lascia acceso l’interruttore generale e abilita le due categorie nella tabella. Se usi due account, ripeti il controllo nella copia di ChatGPT con la valigetta.

| Categoria | A cosa serve |
| --- | --- |
| **Codex Voce** | Permette a DotDock di rilevare la chiamata in corso e mostrare avatar e timer anche quando sei tu a chiamare. |
| **Chiamate in arrivo** | Ti avvisa quando ricevi una chiamata. Da sola non basta per vedere l’avatar quando chiami tu. |

Puoi disattivare le altre categorie, comprese **Risposte** e **Messaggi**, per evitare avvisi doppi. I nomi possono cambiare con la versione di ChatGPT.

Se senti il Dot ma resta l’orologio, verifica **Codex Voce** nel profilo corretto e **Chiamate → Schermata chiamata** in DotDock. Se invece il nome non avvia nulla, prova la scheda del Dot per verificare la chiamata separatamente dal riconoscimento vocale.

Se intravedi ChatGPT e poi compare l’avatar, controlla l’orientamento. Sul Pixel 3a, con la rotazione automatica di Android attiva, appoggia il telefono in orizzontale con lo schermo rivolto verso di te e la porta USB-C a destra. Se Android prepara ChatGPT in verticale, può rendere trasparente l’orologio per un istante anche con **Blocca in orizzontale** attivo in DotDock.

## 3 · Chiamare a voce

Il microfono di **ChatGPT** serve per parlare durante la chiamata. Il microfono di **DotDock** serve per riconoscere il comando mentre vedi l’orologio. Attiva **Comando vocale** nelle preferenze e consenti a DotDock di usare il microfono.

Il comando è **«Hei» seguito dal nome del Dot**. Per esempio, «Hei Huginn» e «Hei Muninn» chiamano due Dot diversi. Pronuncia le parole di seguito, senza pause. L’app confronta il suono della frase e non trascrive le parole.

1. Dalla versione 0.6.6, i comandi salvati in modalità «Solo nome» sono disattivati. Le frasi già registrate nelle beta.7 e beta.8 rimangono valide. Alla richiesta di aggiornamento scegli **Registra frase**. Se rimandi, tocca **Comando vocale** per il Dot interessato nelle preferenze.
2. Dalla distanza d’uso abituale ripeti la frase mostrata tre volte. Segui il conteggio e fai una pausa tra le ripetizioni. Se vuoi rifare la registrazione, scegli **Chiamate → Impostazione vocale → Registra di nuovo il comando**. La nuova registrazione sostituisce la precedente solo quando è completa.
3. Se una chiamata non parte, conserva la registrazione e prova prima la frase alla velocità abituale. Apri **Impostazione vocale → Prova senza chiamare**. Ripetila tre volte con un secondo di pausa tra i tentativi. Per verificare che una conversazione in cui nomini il Dot non lo attivi, tocca **Riprova** e pronuncia solo il nome. Il risultato atteso è zero riconoscimenti. La prova non avvia chiamate e non modifica il modello.
4. Per chiamare, attendi due secondi dopo il ritorno all’orologio. Pronuncia una volta «Hei» seguito dal nome del Dot e fai una pausa. Hai un secondo per toccare **Annulla**. Se chiami toccando la scheda del Dot, la chiamata parte subito. Se lasci partire la chiamata il microfono passa a ChatGPT. Quando finisce la chiamata DotDock riprende l’ascolto.

**Privacy e controllo**. Durante la configurazione e con l’orologio in primo piano, il telefono confronta il suono con il modello salvato nell’app. Non conserva registrazioni audio. Anche una parola simile, la TV o un’altra voce possono attivare la chiamata. Il richiamo non verifica l’identità di chi parla. Aprire il menu sospende l’ascolto. Usa l’interruttore **Comando vocale** per spegnere e riattivare l’ascolto senza cancellare il richiamo. Dopo la prima prova trovi **Chiamate → Impostazione vocale**. Qui puoi ripetere la prova o scegliere **Dimentica la voce** per cancellare il modello salvato.

Se ChatGPT si apre senza chiamare, prova a toccare la scheda del Dot e controlla che la pagina del Dot mostri la cornetta. Se cambiano le etichette o ci sono più pulsanti compatibili l’automazione si ferma. Puoi sempre chiamare manualmente in ChatGPT e tornare a DotDock dalle app recenti.

## 4 · Secondo account facoltativo

Scegli **Aggiungi un secondo account**. Se hai un profilo di lavoro autorizzato, collegalo. Altrimenti, su un telefono personale puoi scegliere di crearlo. In questo caso Android chiederà il consenso per assegnare a DotDock il ruolo di amministratore del nuovo profilo di lavoro. Se il sistema propone di sostituire un profilo che hai già, annulla.

Torna in DotDock personale e tocca la scheda Lavoro, quindi **Collega**. Apri una volta la copia di DotDock con la valigetta, installa ChatGPT da Google Play e accedi con il secondo account. Per il nuovo profilo segui **Prima chiamata**. Se la scheda mostra ancora «Lavoro», la prima chiamata compatibile può fornire nome e avatar. Le restrizioni del profilo possono bloccare le notifiche o l’automazione.

Attiva il secondo **Comando vocale** lasciando acceso il primo. Ripeti tre volte il comando per il secondo Dot. Quando compare l’orologio, attendi due secondi e pronuncia il secondo comando. Verifica chi ti risponde e saluta il Dot. Al ritorno dell’orologio attendi due secondi, poi pronuncia il primo comando senza cambiare profilo. Se i due nomi si somigliano, scandisci bene il nome dopo «Hei» e verifica entrambi i comandi con la prova senza chiamata.

**Usa un solo account** nasconde la scheda di lavoro e ne disabilita l’avvio da DotDock. **Mostra il secondo account** la ripristina. Scollegare il profilo dimentica l’associazione locale, il nome, la miniatura e il relativo modello vocale. Rimuovere il profilo dalle impostazioni Android cancella tutti i suoi dati locali.

## 5 · Scorciatoie

Puoi aggiungere alla schermata Home di Android un collegamento per aprire ChatGPT nel profilo scelto. Per richiamare il Dot basta il riconoscimento integrato in DotDock. Il telefono deve essere sbloccato.

Usa **Scorciatoie → Apri ChatGPT** per aprire il profilo senza chiamare. Per chiamare il Dot tocca la scheda con il nome oppure, con **Comando vocale** attivo, pronuncia il comando registrato mentre vedi l’orologio.

## 6 · Licenze

© 2027 Maurizio Mangione AKA Granze. Il software e la documentazione sono distribuiti con licenza MIT. I modelli 3D del guscio sono disponibili con licenza CC BY 4.0. I diritti sul logo, sul logotipo e sull’icona di DotDock sono riservati. Nell’app apri **Guida → Licenze** per consultare gli avvisi anche senza connessione.
