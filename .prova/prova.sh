source .prova/comune.sh
P=app.agenti
adb shell pm grant $P android.permission.POST_NOTIFICATIONS </dev/null
adb shell cmd uimode night yes </dev/null
adb shell am start -W -n $P/.MainActivity </dev/null; sleep 45
chiudi_avvisi; premi "Più tardi"; scatta agenti-elenco
premi Codice; scatta agenti-agente
