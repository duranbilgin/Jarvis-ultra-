"""Evaluate fixed Turkish requests on the exported, quantized model via its production ABI."""
import time
import unicodedata
import argparse
import collections
from pathlib import Path
import statistics
import sys
HERE=Path(__file__).resolve().parent
sys.path.insert(0,str(HERE.parents[1]/'windows'))
from yanki_engine import query

def samples(path):
    records={}
    for row in path.read_text(encoding='utf8').splitlines():
        if not row or row.startswith('#'): continue
        label,*utterances=row.split('|')
        for utterance in utterances:
            assert utterance not in records
            records[utterance]=label
    return records

def simple(t):
    s=unicodedata.normalize('NFKD',t.casefold().replace('ı','i'))
    return ''.join(c for c in s if c.isalnum())

def evaluate(verbose=False, exam=False):
    train=samples(HERE.parent/'learning/ornekler.txt')
    test=samples(HERE/('sinav.txt' if exam else 'gelistirme.txt'))
    if exam:
        train.update(samples(HERE/'gelistirme.txt'))
        if len(set(map(simple,test)))!=len(test):raise ValueError('duplicate')
    common=set(map(simple,train)) & set(map(simple,test))
    if common: raise ValueError(common)
    totals=collections.Counter()
    errors=collections.Counter()
    handled=collections.Counter()
    latencies=[]
    query('intent','Merhaba')
    for text,label in test.items():
        start=time.perf_counter_ns()
        pred=query('intent',text)
        latencies.append((time.perf_counter_ns()-start)/1e6)
        actual=pred['intent']
        guarded=actual if pred['accepted'] else 'diger'
        totals[label]+=1
        errors[label]+=actual!=label
        handled[label]+=guarded==label
        if verbose and (actual!=label or guarded!=label):
            print(f"{label:10} {actual:10} {pred['score']:.2f} {pred['coverage']:.2f} {text}")
    n=len(test)
    good=n-sum(errors.values())
    print(f"Raw {good}/{n} = {100*good/n:.2f}% | after abstaining {sum(handled.values())}/{n} | other correctly rejected {handled['diger']}/{totals['diger']}")
    print(f"CPU binding (ms) median {statistics.median(latencies):.3f}, p95 {sorted(latencies)[int(n*.95)]:.3f}")
    return good,n

if __name__=='__main__':
    flags=argparse.ArgumentParser()
    flags.add_argument('--verbose',action='store_true')
    flags.add_argument('--exam', action='store_true',help='Evaluate the frozen synthetic test set.')
    args=flags.parse_args()
    good,n=evaluate(args.verbose,args.exam)
    if not args.exam and good<.78*n: raise SystemExit(1)
