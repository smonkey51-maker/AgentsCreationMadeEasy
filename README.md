# Agenti

App Android per tenere a portata di mano i propri agenti AI e inviarli con un tocco all'app AI che preferisci (Claude, ChatGPT, Gemini e altre), anche dal widget sulla home.

L'app non esegue gli agenti e non usa chiavi API. Gli agenti sono file di testo: l'app li gestisce e manda le loro istruzioni all'app AI che scegli, con la condivisione di Android.

## Come funziona

- **Agente**: un file `.md` con nome, ruolo e istruzioni, nello stesso formato di `.claude/agents/`.
- **Contesto**: una cartella con `contesto.md` (nome e regole comuni, aggiunte a ogni agente) e una cartella `agents/`. Per usare gli stessi agenti in un altro ambito si duplica il contesto e si modifica solo `contesto.md`.
- **Flussi**: una sequenza di agenti in cui l'uscita di uno diventa l'ingresso del successivo (per esempio Ricerca, poi Documenti, poi Mail). L'app guida un passo alla volta: invia il passo all'AI, incolli la risposta, passa al successivo. Il risultato di un passo si può correggere prima di mandarlo avanti.
- **Memoria**: ogni agente ha note proprie (preferenze, decisioni) che si aggiungono a ogni invio. Si scrivono a mano o si aggiungono dagli appunti.
- **Documenti**: file di testo allegati all'agente, scelti dal selettore di file di Android, quindi anche da Google Drive. I Documenti Google vengono letti come testo. Limiti: 256 KB per file, 12.000 caratteri per documento e 40.000 in totale per ogni invio.
- **Agenda**: un agente può includere gli eventi dei prossimi 7 giorni dei calendari del telefono (compreso Google Calendar), con il permesso di lettura del calendario. Gmail non è collegato: richiederebbe un accesso Google separato.
- **Nuovo agente dall'app**: si scrive a mano, oppure si descrive l'attività, si invia la richiesta a un'AI e si incolla la risposta con «Incolla agente», anche se l'AI ha aggiunto frasi prima o dopo il file.
- **Widget**: mostra gli agenti del contesto attivo. Un tocco invia l'agente all'app AI predefinita (o apre la scelta delle app), il titolo apre l'app.
- **Destinazione**: in Contesti si sceglie l'app predefinita tra quelle installate (Claude, ChatGPT, Gemini, Copilot, Perplexity, Le Chat, DeepSeek, Grok) oppure «Chiedi ogni volta». «Altre app» apre la condivisione di Android, che raggiunge qualsiasi app che accetti testo. «Copia il testo» lo mette negli appunti, per le AI senza app o senza condivisione.
- **Esporta e importa**: un contesto diventa uno `.zip` (con solo `contesto.md` e `agents/*.md`) da spostare su un altro telefono o da tenere come copia.

Memoria, documenti e flussi stanno nella cartella del contesto (`memoria/`, `allegati/`, `flussi/`) e viaggiano con l'esportazione.

Gli agenti di partenza (Codice, Sito, Ricerca, Documenti, Mail) sono in `app/src/main/assets/seed/` e si copiano nel telefono al primo avvio.

## Installare l'APK

1. Apri la pagina **Releases** di questo repo dal telefono e scarica `agenti.apk`.
2. Consenti l'installazione da questa fonte quando Android lo chiede.
3. Aggiungi il widget «Agenti» dalla home.

Gli APK successivi si installano sopra quello precedente, perché sono firmati con la stessa chiave. Quella chiave (`app/agenti.keystore`) è nel repo e non è segreta: serve solo a mantenere la stessa firma, non a proteggere l'app. Per una pubblicazione su Play Store va sostituita.

## Aggiornare dall'app

In **Impostazioni** l'app può controllare le Release di questo repo, scaricare l'APK nuovo e avviare l'installazione. Il repo è privato, quindi serve un token di GitHub:

1. Su GitHub: Settings, Developer settings, Fine-grained tokens, Generate new token.
2. Accesso solo a questo repo, permesso **Contents: Read-only**.
3. Incolla il token in Impostazioni. Resta sul telefono, cifrato con una chiave del Keystore di Android.

Con il token salvato, all'apertura l'app controlla da sola e mostra «Disponibile la build N» nell'elenco. La prima volta Android chiede di consentire ad Agenti di installare app. Il numero di build è quello dell'esecuzione della Action, scritto nel nome del file (`Agenti-12.apk`): l'app scarica solo APK con numero più alto di quello installato.

## Pubblicare una versione

```
git tag v0.1.0 && git push origin v0.1.0
```

In alternativa, da GitHub: Actions, APK, Run workflow, e scrivi la versione (per esempio `v0.1.0`). Il tag e la Release si creano da soli.

La GitHub Action esegue i test, costruisce l'APK e lo allega alla Release. A ogni push su `main` che cambia il codice (non basta un ritocco al README) pubblica da sola una Release `build-N` con `Agenti-N.apk`, e l'app la propone all'apertura successiva. Le versioni con un nome tuo si fanno con un tag o con Run workflow.

## Sviluppo

Serve JDK 17 e l'Android SDK 37 (`ANDROID_HOME` o `local.properties`).

```
./gradlew testDebugUnitTest assembleDebug
```

Stack: Kotlin, Jetpack Compose, Jetpack Glance per il widget. Minimo Android 8.0 (API 26).

## Da verificare sul telefono

- Gli identificativi delle app AI (per esempio `com.anthropic.claude`) sono quelli noti: se uno non corrisponde, quell'app non compare nell'elenco ma resta raggiungibile da «Altre app».
- Se un'app AI non riempie la chat con il testo condiviso, prova «Altre app» o incolla il testo a mano.
