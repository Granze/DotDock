# DotDock 0.6.4 sul Pixel 3a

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
- **Blocca in orizzontale** fissa l’orientamento di DotDock. ChatGPT decide il proprio orientamento. Disattiva **Schermo acceso in carica** per rispettare il normale timeout di Android.

Se Android segnala che la batteria è surriscaldata o che il telefono ha raggiunto un livello termico grave, sull’orologio compare un avviso anche con **Solo orario**. Se il caricatore è collegato, scollegalo. Lascia raffreddare il telefono in un luogo ventilato. L’avviso scompare quando entrambe le segnalazioni rientrano. DotDock non controlla la ricarica e non registra le temperature. L’assenza di un avviso non garantisce che il guscio sia ventilato a sufficienza.

## 2 · Preparare la chiamata

Accedi a ChatGPT sul telefono. Al primo avvio, se abiliti **DotDock · Comando vocale** in Accessibilità, DotDock apre per pochi secondi la sezione Dot per cercare il nome vicino alla cornetta. La ricerca mantiene visibile l’orologio e non avvia chiamate. Il nome viene salvato in locale per il profilo e appare nella scheda, nei comandi e nelle scorciatoie. Se il titolo non è disponibile, la prima chiamata compatibile può fornire il nome. Controlla che la sezione Dot apra l’assistente desiderato. Il richiamo vocale sceglie il profilo Android. Se hai diversi Dot nello stesso profilo, verrà chiamato quello che ChatGPT apre nella sezione Dot. Ripeti il controllo quando cambi account.

![Chiamata simulata con avatar di prova](images/call-test.png)

La chiamata illustrata è una simulazione. Sul Pixel la schermata usa il nome e l’avatar inviati da ChatGPT durante la chiamata. Se mancano, compaiono il nome della scheda e l’iniziale. Se cambi nome al Dot, la prossima chiamata compatibile aggiorna le etichette. Per insegnare al telefono a riconoscere il nuovo nome scegli **Chiamate → Impostazione vocale → Ripeti la prova vocale**.

1. In **Chiamate → Schermata chiamata** leggi l’avviso. Se accetti, abilita l’accesso alle notifiche. Android concede visibilità anche sulle notifiche di altre app. DotDock filtra le chiamate di ChatGPT e salva nella memoria privata del telefono una miniatura dell’avatar per il profilo corrispondente. La scheda mostra l’iniziale fino alla prima chiamata che fornisce un’immagine.
2. Nella scheda del Dot tocca **Configura chiamate → Apri ChatGPT**. Controlla il nome del Dot, poi tocca la cornetta in ChatGPT. Se Android lo chiede, consenti a **ChatGPT** di usare il microfono mentre usi l’app. Saluta il Dot e torna in DotDock senza valigetta. La scheda mostrerà **Tocca per chiamare**. Ripeti la procedura per ciascun profilo.
3. Per rileggere i passaggi scegli **Guida → Prima chiamata**. Se hai già completato questa prova, puoi scegliere **Già fatto**. Questo pulsante non concede permessi. Se li hai negati, verifica il permesso Microfono nelle impostazioni Android della copia corretta di ChatGPT.
4. In **Comando della cornetta → Accessibilità** leggi i permessi di **DotDock · Comando vocale**. Se accetti, attiva il servizio. Può vedere e controllare lo schermo. Su richiesta cerca i controlli della sezione Dot di ChatGPT e aziona una sola cornetta. Non memorizza i messaggi.
5. Torna al menu e tocca la scheda con la cornetta e la scritta **Tocca per chiamare**. DotDock mantiene visibile l’orologio mentre apre la pagina del Dot in ChatGPT. Alla conferma della chiamata mostra l’avatar. Se tocchi l’orologio durante questo breve passaggio l’attesa si interrompe. Una chiamata già partita resta attiva in ChatGPT. Saluta il Dot. Al termine della chiamata riappare l’orologio.

## 3 · Chiamare a voce

Il permesso di **ChatGPT** serve per parlare durante la chiamata. Il permesso di **DotDock** serve per riconoscere il nome quando vedi l’orologio. Attiva **Comando vocale** nella colonna delle preferenze. La prima volta leggi la spiegazione, tocca **Configura** e concedi il microfono mentre usi l’app. Lascia un momento di silenzio. Pronuncia il nome del Dot tre volte con una pausa dopo ogni ripetizione. Segui il conteggio sullo schermo.

Quando torna l’orologio, attendi due secondi e pronuncia il nome una sola volta, poi fai una pausa. Se DotDock riconosce il suono puoi annullare entro circa un secondo e mezzo. Altrimenti parte la richiesta di chiamata. Il microfono passa a ChatGPT. Quando finisce la chiamata DotDock riprende l’ascolto.

**Privacy e controllo**. Durante la configurazione e con l’orologio in primo piano, il telefono confronta il suono con il modello salvato nell’app. Non conserva registrazioni audio. Anche una parola simile, la TV o un’altra voce possono attivare la chiamata. Il richiamo non verifica l’identità di chi parla. Aprire il menu sospende l’ascolto. Usa l’interruttore **Comando vocale** per spegnere e riattivare l’ascolto senza cancellare il richiamo. Dopo la prima prova trovi **Chiamate → Impostazione vocale**. Qui puoi ripetere la prova o scegliere **Dimentica la voce** per cancellare il modello salvato.

Se il richiamo è troppo corto, prova a insegnare “Ehi” seguito dal nome. Se ChatGPT si apre senza chiamare, prova a toccare la scheda del Dot e controlla che la pagina del Dot mostri la cornetta. Se cambiano le etichette o ci sono più pulsanti compatibili l’automazione si ferma. Puoi sempre chiamare manualmente in ChatGPT e tornare a DotDock dalle app recenti.

## 4 · Secondo account facoltativo

Scegli **Aggiungi un secondo account**. Se hai un profilo di lavoro autorizzato, collegalo. Altrimenti, su un telefono personale puoi scegliere di crearlo. In questo caso Android chiederà il consenso per assegnare a DotDock il ruolo di amministratore del nuovo profilo di lavoro. Se il sistema propone di sostituire un profilo che hai già, annulla.

Torna in DotDock personale e tocca la scheda Lavoro, quindi **Collega**. Apri una volta la copia di DotDock con la valigetta, installa ChatGPT da Google Play e accedi con il secondo account. Per il nuovo profilo segui **Prima chiamata**. Se la scheda mostra ancora «Lavoro», la prima chiamata compatibile può fornire nome e avatar. Le restrizioni del profilo possono bloccare le notifiche o l’automazione.

Attiva il secondo **Comando vocale** lasciando acceso il primo. Insegna il secondo nome ripetendolo tre volte. Quando compare l’orologio, attendi due secondi e pronuncia il secondo nome. Verifica chi ti risponde e saluta il Dot. Al ritorno dell’orologio attendi due secondi, poi pronuncia il primo nome senza cambiare profilo. Se i due nomi si somigliano troppo, insegna un’espressione più distinta per uno dei due.

**Usa un solo account** nasconde la scheda di lavoro e ne disabilita l’avvio da DotDock. **Mostra il secondo account** la ripristina. Scollegare il profilo dimentica l’associazione locale, il nome, la miniatura e il relativo modello vocale. Rimuovere il profilo dalle impostazioni Android cancella tutti i suoi dati locali.

## 5 · Scorciatoie

Puoi aggiungere alla schermata Home di Android un collegamento per aprire ChatGPT nel profilo scelto. Per richiamare il Dot basta il riconoscimento integrato in DotDock. Il telefono deve essere sbloccato.

Usa **Scorciatoie → Apri ChatGPT** per aprire il profilo senza chiamare. Per chiamare il Dot tocca la scheda con il nome oppure, con **Comando vocale** attivo, pronuncia il nome mentre vedi l’orologio.

## 6 · Licenze

© 2027 Maurizio Mangione AKA Granze. Il software e la documentazione sono distribuiti con licenza MIT. I modelli 3D del guscio sono disponibili con licenza CC BY 4.0. I diritti sul logo, sul logotipo e sull’icona di DotDock sono riservati. Nell’app apri **Guida → Licenze** per consultare gli avvisi anche senza connessione.
