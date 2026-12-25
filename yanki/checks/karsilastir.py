"""Reproducible comparison of five local Android dispatch targets, using the original Java routers."""
from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess as sp
from measure import samples, simple, HERE
import yanki_engine as engine
import sys

ROOT=HERE.parents[1]
OLDER='b997f0a9534d7c3b869a155654eed46398fa4dd3'
FIRST='ce0807fbda7d201a8d75901e98da6940ef4beb28'
YANKI='7bf38add8d3c56838fade929fe0d2899dc66d345'
FIX='a45cb2bb57baac87aaaf21b00932ff003870ebe8'
SOURCE='android/app/src/main/java/com/jarvis/ultra/'
TARGETS={'saat kaç':'saat','bugünün tarihi':'tarih','bugün günlerden ne':'tarih',
         'pil durumunu söyle':'pil','ram durumunu söyle':'bellek','depolama alanını söyle':'disk'}

def source(rev, name):
    return sp.check_output(['git','show',rev+':'+SOURCE+name+'.java'],cwd=ROOT).decode('utf8')


def canonical(version, inputs):
    device=source(version, 'DeviceCommands')
    assert all('s.equals("'+key+'")' in device for key in TARGETS)
    with TemporaryDirectory() as temp:
        for name in ('Router','Calculation'):
            (Path(temp)/(name+'.java')).write_text(source(version,name),encoding='utf8')
        (Path(temp)/'Probe.java').write_text('''package com.jarvis.ultra;
import java.io.*;
public class Probe {
    public static void main(String[] args) throws IOException {
        BufferedReader in=new BufferedReader(new InputStreamReader(System.in,"UTF-8"));
        for(String line;(line=in.readLine())!=null;)
            System.out.println(Router.canon(line).toLowerCase(Router.TR));
    }
}''',encoding='utf8')
        sp.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-encoding','UTF-8',
                '-d','.', 'Router.java','Calculation.java','Probe.java'],cwd=temp,check=True)
        lines=sp.check_output(['java','-Dfile.encoding=UTF-8','-cp','.', 'com.jarvis.ultra.Probe'],
                              cwd=temp,input='\n'.join(inputs),encoding='utf8').splitlines()
    assert len(lines)==len(inputs)
    return lines


def dispatch(text):
    result=engine.query('think',text,today='2026-12-21')
    if result['kind']=='pass':
        return TARGETS.get(text)
    if result['kind']=='facts':
        return result['target']
    if result.get('answer','').startswith('21 Aralık 2026') or '21.12.2026' in result.get('answer',''):
        return 'tarih'


def load_revision(sha,root):
    # Use only these three recorded source revisions. They have the same model bytes.
    assert sha in (FIRST,YANKI,FIX)
    files=sp.check_output(['git','ls-tree','--name-only','-r',sha,'--','native/yanki'],cwd=ROOT,text=True)
    out=root/sha
    out.mkdir()
    for file in files.splitlines():
        if not file.endswith(('.cpp','.h')):continue
        (out/Path(file).name).write_bytes(sp.check_output(['git','show',sha+':'+file],cwd=ROOT))
    (out/'yanki.nlp').write_bytes(sp.check_output(['git','show',sha+':android/app/src/main/assets/yanki.nlp'],cwd=ROOT))
    engine.load.cache_clear()
    engine.MODEL=out/'yanki.nlp'
    engine.LIBRARY=out/'libyanki.so'
    sp.run(['g++','-std=c++17','-fPIC','-O1','-shared','-isystem',str(ROOT/'native/vendor/vendor'),
            str(out/'engine.cpp'),'-o',str(engine.LIBRARY)],check=True,cwd=out)
    engine.load()


def compare():
    if not sys.platform.startswith('linux'):
        raise SystemExit('Run in a Linux clone with JDK 17, g++ and the pinned native headers.')
    examples=samples(HERE/'temel.txt')
    exam=samples(HERE/'sinav.txt')
    everyday=samples(HERE/'gunluk.txt')
    sys.path.insert(0,str(HERE.parent/'learning'))
    from train import augment, examples as original_examples
    known=set(map(simple,augment(original_examples())))
    for group in (examples,exam,samples(HERE/'gelistirme.txt')):
        known.update(map(simple,group))
    unique=set(map(simple,everyday))
    if len(unique)!=len(everyday) or unique & known:
        raise ValueError('Duplicate or previously seen everyday command')
    groups=[('examples',examples),
            ('separate set',{q:y for q,y in exam.items() if y in TARGETS.values()}),
            ('unrelated',{q:y for q,y in exam.items() if y=='diger'}),
            ('everyday',{q:y for q,y in everyday.items() if y in TARGETS.values()}),
            ('near misses',{q:y for q,y in everyday.items() if y=='diger'})]
    inputs=[q for _,group in groups for q in group]
    matrix=[[TARGETS.get(x) for x in canonical(OLDER,inputs)]]
    with TemporaryDirectory() as tmp:
        for revision in (FIRST,YANKI,FIX):
            load_revision(revision,Path(tmp))
            matrix.append([dispatch(x) for x in canonical(revision,inputs)])
    print('set,group,n,JARVIS_0.7,Yanki_1.0,Yanki_1.1,Yanki_1.1.1')
    offset=0
    for name,group in groups:
        truth=list(group.values())
        negative=name in {'unrelated','near misses'}
        labels=[None] if negative else ['saat','tarih','pil','bellek','disk',None]
        for label in labels:
            ids=[i for i,target in enumerate(truth) if not label or target==label]
            counts=[sum(out[offset+i] in TARGETS.values() if negative else out[offset+i]==truth[i] for i in ids)
                    for out in matrix]
            print(name,label or ('false positives' if negative else 'all'),len(ids),*counts,sep=',')
        offset+=len(group)


if __name__=='__main__':
    compare()
