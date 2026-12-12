# Agenti

App Android per tenere a portata di mano i propri agenti AI e inviarli con un tocco all'app AI che preferisci (Claude, ChatGPT, Gemini e altre), anche dal widget sulla home.

L'app non esegue gli agenti e non usa chiavi API. Gli agenti sono file di testo: l'app li gestisce e manda le loro istruzioni all'app AI che scegli, con la condivisione di Android.

## Come funziona

- **Agente**: un file `.md` con nome, ruolo e istruzioni, nello stesso formato di `.claude/agents/`.
- **Contesto**: una cartella con `contesto.md` (nome e regole comuni, aggiunte a ogni agente) e una cartella `agents/`. Per usare gli stessi agenti in un altro ambito si duplica il contesto e si modifica solo `contesto.md`.
- **Nuovo agente dall'app**: si scrive a mano, oppure si descrive l'attività, si invia la richiesta a un'AI e si incolla la risposta con «Incolla agente», anche se l'AI ha aggiunto frasi prima o dopo il file.
- **Widget**: mostra gli agenti del contesto attivo. Un tocco invia l'agente all'app AI predefinita (o apre la scelta delle app), il titolo apre l'app.
- **Destinazione**: in Contesti si sceglie l'app predefinita tra quelle installate (Claude, ChatGPT, Gemini, Copilot, Perplexity, Le Chat, DeepSeek, Grok) oppure «Chiedi ogni volta». «Altre app» apre la condivisione di Android, che raggiunge qualsiasi app che accetti testo. «Copia il testo» lo mette negli appunti, per le AI senza app o senza condivisione.
- **Esporta e importa**: un contesto diventa uno `.zip` (con solo `contesto.md` e `agents/*.md`) da spostare su un altro telefono o da tenere come copia.

Gli agenti di partenza (Codice, Sito, Ricerca, Documenti, Mail) sono in `app/src/main/assets/seed/` e si copiano nel telefono al primo avvio.

## Installare l'APK

1. Apri la pagina **Releases** di questo repo dal telefono e scarica `agenti.apk`.
2. Consenti l'installazione da questa fonte quando Android lo chiede.
3. Aggiungi il widget «Agenti» dalla home.

Gli APK successivi si installano sopra quello precedente, perché sono firmati con la stessa chiave. Quella chiave (`app/agenti.keystore`) è nel repo e non è segreta: serve solo a mantenere la stessa firma, non a proteggere l'app. Per una pubblicazione su Play Store va sostituita.

## Pubblicare una versione

```
git tag v0.1.0 && git push origin v0.1.0
```

In alternativa, da GitHub: Actions, APK, Run workflow, e scrivi la versione (per esempio `v0.1.0`). Il tag e la Release si creano da soli.

La GitHub Action esegue i test, costruisce l'APK e lo allega alla Release. A ogni push su `main` l'APK è anche negli artefatti dell'esecuzione.

## Sviluppo

Serve JDK 17 e l'Android SDK 35 (`ANDROID_HOME` o `local.properties`).

```
./gradlew testDebugUnitTest assembleDebug
```

Stack: Kotlin, Jetpack Compose, Jetpack Glance per il widget. Minimo Android 8.0 (API 26).

## Da verificare sul telefono

- Gli identificativi delle app AI (per esempio `com.anthropic.claude`) sono quelli noti: se uno non corrisponde, quell'app non compare nell'elenco ma resta raggiungibile da «Altre app».
- Se un'app AI non riempie la chat con il testo condiviso, prova «Altre app» o incolla il testo a mano.
