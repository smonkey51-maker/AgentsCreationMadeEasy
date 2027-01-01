"""Prova l'aggiornamento in sottofondo: installa la build 1 di rilascio, fa partire il controllo senza aprire
l'app e aspetta che Android la sostituisca con l'ultima pubblicata. Se si rompe, le app già installate
non riceverebbero più niente da sole."""
import re, subprocess, sys, time

P = 'app.agenti'

def adb(*a):
    return subprocess.run(['adb', *a], capture_output=True, text=True, check=False).stdout

def build():
    m = re.search(r'versionCode=(\d+)', adb('shell', 'dumpsys', 'package', P))
    return int(m.group(1)) if m else 0

adb('shell', 'svc', 'wifi', 'enable'); adb('shell', 'svc', 'data', 'enable')
adb('uninstall', P)
print(adb('install', 'prova.apk'))
adb('shell', 'appops', 'set', P, 'REQUEST_INSTALL_PACKAGES', 'allow')
adb('logcat', '-c')
# Una prima apertura mette in programma il controllo; con l'app appena usata non deve installare.
adb('shell', 'am', 'start', '-W', '-n', f'{P}/.MainActivity'); time.sleep(10)
adb('shell', 'input', 'keyevent', '3'); time.sleep(3)
print(adb('shell', 'cmd', 'jobscheduler', 'run', '-f', P, '1917001')); time.sleep(20)
registro = adb('logcat', '-d', '-s', 'AggiornaDaSola')
if 'app in uso' not in registro or build() != 1:
    print(registro); sys.exit("Doveva aspettare: l'app era appena stata usata")
# Un'ora dopo l'ultima uscita: l'orologio avanti vale come l'attesa.
adb('root'); time.sleep(5)
adb('shell', 'settings', 'put', 'global', 'auto_time', '0')
print(adb('shell', 'date', '@' + str(int(time.time()) + 3600)))
# Dalle macchine di GitHub le richieste senza token a volte sono limitate: si riprova qualche volta.
for giro in range(6):
    print(adb('shell', 'cmd', 'jobscheduler', 'run', '-f', P, '1917001'))
    for _ in range(12):
        time.sleep(5)
        if build() > 1: break
    if build() > 1: break
print(adb('logcat', '-d', '-s', 'AggiornaDaSola'))
print('build installata', build())
if build() <= 1: sys.exit("L'aggiornamento in sottofondo non è arrivato")
if '1917001' not in adb('shell', 'dumpsys', 'jobscheduler', P): print('nota: la versione pubblicata non ha ancora il controllo in programma')
