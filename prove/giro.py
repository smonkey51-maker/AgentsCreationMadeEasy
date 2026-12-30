"""Apre la build di debug su un emulatore senza rete, con dati finti, e fotografa le schermate.
Si ferma con un errore se l'app si chiude o se manca un tasto."""
import json, os, re, subprocess, time

P = 'app.agenti'
mancati = []

def adb(*a, dati=None):
    return subprocess.run(['adb', *a], input=dati, capture_output=True, check=False).stdout

def scrivi(dove, testo):
    adb('shell', f"run-as {P} sh -c 'mkdir -p $(dirname {dove}) && cat > {dove}'", dati=testo.encode())

def tocca(nome, forse=False):
    """Tocca l'elemento con quel testo o quella descrizione. `forse`: può anche non esserci."""
    for _ in range(1 if forse else 3):
        adb('shell', 'uiautomator', 'dump', '/sdcard/ui.xml')
        for n in re.findall(r'<node [^>]*>', adb('shell', 'cat', '/sdcard/ui.xml').decode()):
            if f'text="{nome}"' in n or f'content-desc="{nome}"' in n:
                a, b, c, d = map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', n).group(1)))
                adb('shell', 'input', 'tap', str((a + c) // 2), str((b + d) // 2))
                time.sleep(2)
                return
        time.sleep(1)
    if not forse:
        print('NON TROVATO', nome, flush=True)
        mancati.append(nome)

def su():
    adb('shell', 'input', 'swipe', '160', '480', '160', '100', '300'); time.sleep(2)

def indietro():
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

def notte(si):
    adb('shell', 'cmd', 'uimode', 'night', 'yes' if si else 'no'); time.sleep(4)

def foto(nome):
    open(f'schermate/{nome}.png', 'wb').write(adb('exec-out', 'screencap', '-p'))
    vivo = adb('shell', 'pidof', P).strip()
    print(nome, 'ok' if vivo else 'APP CHIUSA', flush=True)
    if not vivo:
        mancati.append(f'{nome}: app chiusa')

def installa():
    print(adb('install', '-r', 'app/build/outputs/apk/debug/app-debug.apk').decode())
    adb('shell', 'pm', 'grant', P, 'android.permission.POST_NOTIFICATIONS')
    # La richiesta di girare in sottofondo coprirebbe le schermate.
    adb('shell', 'dumpsys', 'deviceidle', 'whitelist', '+' + P)

def prepara():
    os.makedirs('schermate', exist_ok=True)
    adb('shell', 'settings', 'put', 'global', 'hide_error_dialogs', '1'); time.sleep(20)
    adb('shell', 'settings', 'put', 'secure', 'show_ime_with_hard_keyboard', '1')
    adb('uninstall', P)
    installa()
    adb('shell', 'svc', 'wifi', 'disable'); adb('shell', 'svc', 'data', 'disable')
    adb('logcat', '-c')

def apri(attivita='.MainActivity'):
    adb('shell', 'am', 'start', '-W', '-n', f'{P}/{attivita}'); time.sleep(8)

def ferma():
    adb('shell', 'am', 'force-stop', P); time.sleep(1)

def finisci():
    chiusure = adb('logcat', '-d', '-b', 'crash').decode()
    print(chiusure)
    if P in chiusure:
        mancati.append('chiusura improvvisa')
    if mancati:
        raise SystemExit('Non va: ' + ', '.join(mancati))

def prova_backup():
    """Copia di sicurezza, disinstallazione e ripristino: la memoria dell'agente deve tornare."""
    memoria = 'files/contesti/personale/memoria/mail.md'
    scrivi(memoria, 'Nota da ritrovare')
    # Android non copia un'app chiusa a forza: va riaperta prima.
    apri()
    adb('shell', 'bmgr', 'enable', 'true')
    adb('shell', 'bmgr', 'transport', 'com.android.localtransport/.LocalTransport')
    adb('shell', 'settings', 'put', 'secure', 'backup_local_transport_parameters', 'is_encrypted=true')
    adb('shell', 'input', 'keyevent', '3'); time.sleep(2)
    print(adb('shell', 'bmgr', 'backupnow', P).decode())
    adb('uninstall', P)
    installa(); time.sleep(5)
    esito = adb('shell', f'run-as {P} cat {memoria}').decode()
    print('ripristino:', esito)
    if 'Nota da ritrovare' not in esito:
        mancati.append('ripristino dal backup')

prepara(); notte(False)
scrivi('shared_prefs/agenti.xml', "<?xml version='1.0' encoding='utf-8'?><map><int name='usi:personale:mail' value='3' /></map>")
apri(); tocca('Più tardi', forse=True); foto('01-home'); su(); su(); foto('02-home-sotto')
tocca('Nuovo flusso'); foto('03-flusso'); tocca('Nome del flusso'); foto('04-flusso-tastiera'); indietro(); indietro()
tocca('Nuovo agente'); foto('05-nuovo'); su(); tocca('Istruzioni'); foto('06-nuovo-tastiera'); indietro(); indietro()
tocca('Impostazioni'); foto('07-impostazioni'); indietro()
tocca('Contesti'); foto('08-contesti'); indietro()
notte(True)
adb('shell', 'input', 'tap', '160', '200'); time.sleep(2); foto('09-agente'); su(); su(); foto('10-agente-sotto')
tocca("Memoria dell'agente"); foto('11-memoria-tastiera')

# Testi molto lunghi, poi un contesto vuoto.
ferma(); notte(False)
lungo = 'Assistente per la corrispondenza amministrativa e condominiale'
scrivi('files/contesti/personale/agents/aaa.md', f'---\nname: {lungo}\nrole: Legge, riassume, classifica e prepara le risposte a lettere, raccomandate, verbali e solleciti di pagamento arretrati\n---\nIstruzioni.\n')
scrivi('files/contesti/personale/flussi/lungo.md', '---\nname: Dalla lettera ricevuta alla risposta firmata e archiviata\n---\n' + '\n'.join(['aaa', 'mail', 'documenti', 'ricerca'] * 2) + '\n')
scrivi('shared_prefs/agenti.xml', "<?xml version='1.0' encoding='utf-8'?><map><int name='usi:personale:aaa' value='9' /></map>")
apri(); foto('12-lunghi'); tocca(lungo); foto('13-agente-lungo'); indietro(); su(); su(); foto('14-flusso-lungo')
ferma()
scrivi('files/contesti/vuoto/contesto.md', '---\nname: Vuoto\n---\n')
scrivi('shared_prefs/agenti.xml', "<?xml version='1.0' encoding='utf-8'?><map><string name='active'>vuoto</string></map>")
apri(); foto('15-vuoto')
prova_backup()
finisci()
