#!/usr/bin/env python3
"""Run native Instrumentation on the exact signed APK; preserve actual evidence."""
import argparse,hashlib,json,pathlib,subprocess,sys,threading
p=argparse.ArgumentParser();p.add_argument('--apk',required=True);p.add_argument('--qa',required=True);p.add_argument('--ifood',required=True);p.add_argument('--ninety',required=True);p.add_argument('--out',default='evidence/ui');a=p.parse_args()
out=pathlib.Path(a.out);out.mkdir(parents=True,exist_ok=True)
def adb(*args,check=True):return subprocess.run(['adb',*args],text=True,capture_output=True,check=check,timeout=600)
apk=pathlib.Path(a.apk);sha=hashlib.sha256(apk.read_bytes()).hexdigest()
for f in (str(apk),a.qa,a.ifood,a.ninety):print(adb('install','-r',f).stdout,flush=True)
adb('shell','rm','-rf','/sdcard/Android/data/com.motoganancias.qa/files/evidence')
command=['adb','shell','am','instrument','-w','-e','apk_sha256',sha,'com.motoganancias.qa/.RadarInstrumentation']
proc=subprocess.Popen(command,text=True,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,bufsize=1)
lines=[]
def forward():
    for line in proc.stdout:
        lines.append(line)
        print(line,end='',flush=True)
thread=threading.Thread(target=forward,daemon=True);thread.start()
try:
    proc.wait(timeout=600)
except subprocess.TimeoutExpired:
    proc.kill();proc.wait()
thread.join(timeout=10)
r=subprocess.CompletedProcess(command,proc.returncode,''.join(lines),'')
(out/'instrumentation.txt').write_text(r.stdout+r.stderr);print('Instrumentation completed.',flush=True)
pull=adb('pull','/sdcard/Android/data/com.motoganancias.qa/files/evidence/.',str(out),check=False);print(pull.stdout+pull.stderr,flush=True)
(out/'apk.sha256').write_text(sha+'  '+apk.name+'\n');(out/'device.txt').write_text(adb('shell','getprop').stdout)
report=out/'result.json'
if r.returncode or 'MOTO_RADAR_PASSED' not in r.stdout or not report.exists():sys.exit('FAILED: UI tests did not finish successfully. See evidence.')
d=json.loads(report.read_text())
if d['status']!='passed' or d['apk_sha256']!=sha or not all(x['passed'] for x in d['checks']):sys.exit('FAILED: UI evidence or APK checksum mismatch')
print(f"PASS: {d['count']} UI checks, Android {d['android']} API {d['api']}; APK SHA-256 {sha}",flush=True)
