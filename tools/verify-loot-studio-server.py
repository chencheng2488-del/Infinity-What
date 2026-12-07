#!/usr/bin/env python3
"""Automated 2.3.1 Loot Studio smoke test for one 1.20.1 Forge project."""
import argparse, json, os, re, socket, struct, subprocess, sys, time
from pathlib import Path

def pkt(i,t,b):
    d=struct.pack('<ii',i,t)+b.encode()+b'\0\0'
    return struct.pack('<i',len(d))+d

def recv(s):
    raw=s.recv(4)
    if len(raw)!=4: raise RuntimeError('RCON closed')
    n=struct.unpack('<i',raw)[0]; data=b''
    while len(data)<n:
        c=s.recv(n-len(data))
        if not c: raise RuntimeError('RCON closed')
        data+=c
    return data[8:-2].decode('utf-8','replace')

def rcon(port,password,command):
    with socket.create_connection(('127.0.0.1',port),timeout=10) as s:
        s.sendall(pkt(1,3,password)); recv(s)
        s.sendall(pkt(2,2,command)); return recv(s)

def wait_done(log,timeout):
    end=time.time()+timeout
    while time.time()<end:
        if log.is_file():
            text=log.read_text(encoding='utf-8',errors='replace')
            if 'Done (' in text: return True
            if 'Exception in server tick loop' in text or 'Failed to start the minecraft server' in text: return False
        time.sleep(2)
    return False

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument('--project',required=True)
    ap.add_argument('--port',type=int,required=True)
    ap.add_argument('--rcon-port',type=int,required=True)
    ap.add_argument('--rcon-password',default='topolibtest')
    ap.add_argument('--java-home',required=True)
    ap.add_argument('--timeout',type=int,default=180)
    a=ap.parse_args()
    project=Path(a.project).resolve()
    config=project/'run'/'config'/'infwhat.toml'
    if not config.is_file():
        print('FAIL: missing config; run the server once first'); return 2
    props=project/'run'/'server.properties'
    text=props.read_text(encoding='utf-8',errors='replace')
    text=re.sub(r'^server-port=.*$',f'server-port={a.port}',text,flags=re.M)
    text=re.sub(r'^rcon.port=.*$',f'rcon.port={a.rcon_port}',text,flags=re.M)
    text=re.sub(r'^enable-rcon=.*$','enable-rcon=true',text,flags=re.M)
    text=re.sub(r'^enforce-secure-profile=.*$','enforce-secure-profile=false',text,flags=re.M)
    props.write_text(text,encoding='ascii')
    log_path=project/'run-server-lootverify.log'
    if log_path.exists(): log_path.unlink()
    log=log_path.open('w',encoding='utf-8',errors='replace')
    env=dict(os.environ); env['JAVA_HOME']=a.java_home
    env['GRADLE_OPTS']='-Dnet.minecraftforge.gradle.check.certs=false'
    proc=subprocess.Popen([str(project/'gradlew.bat'),'--no-daemon','runServer','--console=plain'],
                          cwd=str(project),stdout=log,stderr=subprocess.STDOUT,env=env)
    failures=[]
    try:
        if not wait_done(log_path,a.timeout):
            print('FAIL: server did not reach Done'); return 1
        time.sleep(2)
        base=project/'run'/'world'/'datapacks'/'infwhat_loot_studio'
        zombie=base/'data'/'minecraft'/'loot_tables'/'entities'/'zombie.json'
        checks=[
            ('set','infwhat loot set minecraft:zombie minecraft:diamond 5 1 2','wrote loot override'),
            ('datapack','datapack list','infwhat_loot_studio'),
            ('export','infwhat loot export minecraft:zombie verify','exported'),
            ('export-file','', ''),
            ('import','infwhat loot import minecraft:zombie verify','imported'),
            ('clear','infwhat loot clear minecraft:zombie','cleared'),
            ('reset','infwhat loot reset minecraft:zombie','override removed'),
        ]
        for name,cmd,expected in checks:
            if name=='export-file':
                path=project/'run'/'config'/'infwhat-loot-studio'/'verify.json'
                ok=path.is_file()
                print(f"{'PASS' if ok else 'FAIL'} export-file: {path}")
                if not ok: failures.append(name)
                continue
            response=rcon(a.rcon_port,a.rcon_password,cmd)
            ok=expected in response
            print(f"{'PASS' if ok else 'FAIL'} {name}: {response.strip()}")
            if not ok: failures.append(name)
            if name=='set':
                time.sleep(1)
                try:
                    body=zombie.read_text(encoding='utf-8')
                    exists='minecraft:diamond' in body
                except OSError:
                    exists=False
                print(f"{'PASS' if exists else 'FAIL'} set-file: {zombie}")
                if not exists: failures.append('set-file')
            if name=='clear':
                time.sleep(1)
                try:
                    cleared=zombie.is_file() and len(json.loads(zombie.read_text(encoding='utf-8')).get('pools', [])) == 0
                except OSError:
                    cleared=False
                print(f"{'PASS' if cleared else 'FAIL'} clear-file")
                if not cleared: failures.append('clear-file')
            if name=='reset':
                time.sleep(1)
                print(f"{'PASS' if not zombie.exists() else 'FAIL'} reset-file")
                if zombie.exists(): failures.append('reset-file')
        rcon(a.rcon_port,a.rcon_password,'stop')
    finally:
        try: proc.wait(timeout=30)
        except subprocess.TimeoutExpired: proc.kill()
        log.close()
    if failures:
        print('RESULT: FAIL '+', '.join(sorted(set(failures)))); return 1
    print('RESULT: PASS'); return 0

if __name__=='__main__': sys.exit(main())