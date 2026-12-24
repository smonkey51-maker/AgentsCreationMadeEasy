import re,subprocess,sys,time
def sh(*a): return subprocess.run(["adb",*a],capture_output=True,text=True,stdin=subprocess.DEVNULL).stdout
sh("shell","uiautomator","dump","/sdcard/u.xml"); x=sh("shell","cat","/sdcard/u.xml")
nodi=re.findall(r"<node [^>]*>",x); q=sys.argv[1]
def val(n,k):
    m=re.search(k+'="([^"]*)"',n); return m.group(1) if m else ""
for prova in (lambda v:v==q, lambda v:v.startswith(q)):
    for n in nodi:
        if prova(val(n,"content-desc")) or prova(val(n,"text")):
            a=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups()))
            sh("shell","input","tap",str((a[0]+a[2])//2),str((a[1]+a[3])//2)); time.sleep(2); sys.exit()
print("non trovato",q)
