# Agenti

- Si risponde in italiano.
- Ogni app deve potersi aggiornare da sola: all'apertura cerca la build nuova nelle Release e la propone con la finestra «C’è una versione nuova»; con «Aggiorna» resta solo la barra, la scarica e la installa. In più si aggiorna da sola in sottofondo: ogni ora un lavoro di Android (`AggiornaDaSola.kt`) cerca la build nuova, avvisa con una notifica Android («aggiornamento pronto», `AvvisoVersione.kt`) e la installa senza conferme, se l'app è ferma da mezz'ora; non nelle varianti per il Play Store (vale anche per le app future).

## Aspetto

Agenti è una squadra: ogni agente ha un viso suo, che dipende dal nome, e gli attrezzi del mestiere, riconosciuto dalle parole del nome e poi del compito (`Volti.kt`, enum `Mestiere`). In evidenza il tesserino di chi lavora di più; un flusso è un passaggio di consegne fra visi; sul fondo, tenui, colleghi che si parlano. Di giorno avorio e arancio, di notte legno scuro.

La prima pagina ha in cima una foto (`TestataFoto.kt`): la scrivania col portatile, di giorno e di sera, resa in 3D con modelli CC0 di Poly Haven.

Foto delle schermate con agenti di prova: `./gradlew testDebugUnitTest --tests '*FotoTest' -Pfoto=cartella`.
