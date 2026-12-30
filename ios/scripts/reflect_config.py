#!/usr/bin/env python3
"""Writes reflect-config.json for the iOS image: the generated rewind metadata plus the fixed
entries the desktop native build adds (tools/native-image/build.py reflection_metadata)."""
import json
import sys

rewind = json.load(open(sys.argv[1], encoding='utf-8'))
entries = [
    {'name': 'sun.net.www.protocol.jar.Handler', 'allDeclaredConstructors': True},
    {'name': 'sun.net.www.protocol.https.Handler', 'methods': [{'name': '<init>', 'parameterTypes': []}]},
]
for name in ('ModCatalogue', 'ModCatalogue$Legacy', 'ModCatalogue$Gallery', 'ModCatalogue$Official',
             'ModCatalogue$Release', 'ModCatalogue$Kind', 'ModCatalogue$Listing', 'ModCatalogue$Screenshot',
             'CatalogueStore$Library', 'CatalogueStore$Copy'):
    entries.append({'name': 'com.openggf.mods.catalogue.' + name, 'allDeclaredConstructors': True,
                    'allDeclaredMethods': True, 'allDeclaredFields': True})
entries.extend(rewind)
with open(sys.argv[2], 'w', encoding='utf-8') as out:
    json.dump(entries, out, separators=(',', ':'))
print(f'reflect-config.json: {len(entries)} entries ({len(rewind)} rewind)')
