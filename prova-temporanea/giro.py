P = 'app.agenti'
# Prova temporanea: fotografa le schermate della build di debug, senza rete e con dati finti.
import json, re, subprocess, time, os
def adb(*a, dati=None): return subprocess.run(['adb', *a], input=dati, capture_output=True, check=False).stdout
def scrivi(dove, testo): adb('shell', f"run-as {P} sh -c 'mkdir -p $(dirname {dove}) && cat > {dove}'", dati=testo.encode())
def nodi():
    adb('shell', 'uiautomator', 'dump', '/sdcard/ui.xml')
    return adb('shell', 'cat', '/sdcard/ui.xml').decode()
def tocca(nome):
    for n in re.findall(r'<node [^>]*>', nodi()):
        if f'text="{nome}"' in n or f'content-desc="{nome}"' in n:
            a, b, c, d = map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', n).group(1)))
            adb('shell', 'input', 'tap', str((a + c) // 2), str((b + d) // 2)); time.sleep(2); return True
    print('NON TROVATO', nome); return False
def su(): adb('shell', 'input', 'swipe', '160', '480', '160', '100', '300'); time.sleep(2)
def indietro(): adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
def foto(nome):
    open(f'schermate/{nome}.png', 'wb').write(adb('exec-out', 'screencap', '-p'))
    print(nome, 'ok' if adb('shell', 'pidof', P).strip() else 'APP CHIUSA', flush=True)
def prepara(notte):
    os.makedirs('schermate', exist_ok=True)
    adb('shell', 'settings', 'put', 'global', 'hide_error_dialogs', '1'); time.sleep(20)
    adb('shell', 'settings', 'put', 'secure', 'show_ime_with_hard_keyboard', '1')
    adb('shell', 'cmd', 'uimode', 'night', 'yes' if notte else 'no')
    print(adb('install', 'app/build/outputs/apk/debug/app-debug.apk'))
    adb('shell', 'pm', 'grant', P, 'android.permission.POST_NOTIFICATIONS')
    adb('shell', 'svc', 'wifi', 'disable'); adb('shell', 'svc', 'data', 'disable'); adb('logcat', '-c')
def apri(attivita): adb('shell', 'am', 'start', '-W', '-n', f'{P}/{attivita}'); time.sleep(8)
prepara(False); adb('shell', 'dumpsys', 'deviceidle', 'whitelist', '+' + P)
scrivi('shared_prefs/agenti.xml', "<?xml version='1.0' encoding='utf-8'?><map><int name='usi:personale:mail' value='3' /></map>")
apri('.MainActivity'); foto('01-avvio'); tocca('Più tardi'); foto('02-home'); su(); su(); foto('03-home-sotto'); su()
tocca('Nuovo flusso'); foto('04-flusso'); tocca('Nome del flusso'); foto('05-flusso-tastiera'); indietro(); indietro()
tocca('Nuovo agente'); foto('06-nuovo'); su(); tocca('Istruzioni'); foto('07-nuovo-tastiera'); indietro(); indietro()
tocca('Impostazioni'); foto('08-impostazioni'); su(); foto('09-impostazioni-sotto'); indietro()
tocca('Contesti'); foto('10-contesti'); indietro()
adb('shell', 'cmd', 'uimode', 'night', 'yes'); time.sleep(4)
adb('shell', 'input', 'tap', '160', '200'); time.sleep(2); foto('11-agente'); su(); su(); foto('12-agente-sotto')
tocca("Memoria dell'agente"); foto('13-memoria-tastiera')
print(adb('logcat', '-d', '-b', 'crash').decode())
