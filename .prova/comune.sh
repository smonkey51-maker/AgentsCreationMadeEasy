# Cattura temporanea delle schermate per il sito: dati inventati.
mkdir -p uscita
adb install -r app/build/outputs/apk/debug/*.apk </dev/null
adb shell wm size 1080x2160 </dev/null; adb shell wm density 420 </dev/null
adb shell settings put global hide_error_dialogs 1 </dev/null
adb shell settings put global sysui_demo_allowed 1 </dev/null
demo(){ adb shell am broadcast -a com.android.systemui.demo -e command "$@" </dev/null; }
demo enter; demo clock -e hhmm 0941; demo notifications -e visible false; demo battery -e level 87 -e plugged false; demo network -e wifi show -e level 4
premi(){ python3 .prova/tocca.py "$1"; }
scatta(){ sleep 4; adb exec-out screencap -p > uscita/$1.png </dev/null; }
chiudi_avvisi(){ adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS </dev/null; premi Wait; }
indietro(){ adb shell input keyevent 4 </dev/null; sleep 2; }
# dati <pacchetto> <file locale> <cartella dentro l'app>
dati(){ adb push $2 /data/local/tmp/ </dev/null; adb shell "run-as $1 mkdir -p $3; run-as $1 cp /data/local/tmp/$2 $3/" </dev/null; }
