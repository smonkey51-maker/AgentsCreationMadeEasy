# Agenti

App Android per tenere a portata di mano i propri agenti AI e inviarli a Claude con un tocco, anche dal widget sulla home.

L'app non esegue gli agenti e non usa chiavi API. Gli agenti sono file di testo: l'app li gestisce e manda le loro istruzioni all'app Claude del telefono con la condivisione di Android.

## Come funziona

- **Agente**: un file `.md` con nome, ruolo e istruzioni, nello stesso formato di `.claude/agents/`.
- **Contesto**: una cartella con `contesto.md` (nome e regole comuni, aggiunte a ogni agente) e una cartella `agents/`. Per usare gli stessi agenti in un altro ambito si duplica il contesto e si modifica solo `contesto.md`.
- **Nuovo agente dall'app**: si scrive a mano, oppure si descrive l'attività, si invia la richiesta a Claude e si incolla la risposta con «Incolla da Claude».
- **Widget**: mostra gli agenti del contesto attivo. Un tocco invia l'agente a Claude, il titolo apre l'app.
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

- L'identificativo dell'app Claude usato per l'invio diretto è `com.anthropic.claude`. Se non viene trovato, l'app mostra la scelta delle app di Android.
- Se l'app Claude non riempie la chat con il testo condiviso, resta la scelta delle app o il testo negli appunti.
