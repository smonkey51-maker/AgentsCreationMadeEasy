package app.agenti

import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Cosa dire a chi usa l'app: senza rete Android risponde con un testo tecnico in inglese. */
internal fun Throwable.motivo(altrimenti: String): String = when (this) {
    is UnknownHostException, is SocketException -> "Non c'è connessione. Riprova tra poco."
    is SocketTimeoutException, is SSLException -> "Il server non risponde. Riprova tra poco."
    else -> message ?: altrimenti
}
