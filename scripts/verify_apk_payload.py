#!/usr/bin/env python3
"""Verify the signed candidate contains exactly the rebuilt code/resources."""
import hashlib,sys,zipfile

def payload(path):
    with zipfile.ZipFile(path) as z:
        return {n:hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist()
                if not n.startswith('META-INF/') and not n.endswith('/')}

a,b=map(payload,sys.argv[1:3])
if a!=b:
    for n in sorted(a.keys()|b.keys()):
        if a.get(n)!=b.get(n):print('DIFFERENT:',n)
    sys.exit('Signed candidate does not match the rebuilt release payload')
print(f'PASS: {len(a)} code/resource entries match the rebuilt release (signing/provenance metadata excluded).')
