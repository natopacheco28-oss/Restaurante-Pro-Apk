#!/usr/bin/env python3
"""Inventario estático reproducible; NO equivale a cobertura ni revisión manual.

Genera símbolos, validaciones explícitas, llamadas y enlaces QML. Ejecuta SOLO
las migraciones originales en una SQLite temporal para inspeccionar el esquema.
"""
from __future__ import annotations

import argparse
import ast
from collections import Counter
import json
from pathlib import Path
import re
import sys
import tempfile

from fetch_windows_source import ROOT, LOCK, DEST, verify

OUT = ROOT / 'docs/auditoria'


def expression(node):
    return ast.unparse(node)


def symbols(tree):
    def walk(body, prefix=''):
        for node in body:
            if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)):
                yield prefix + node.name, node
            elif isinstance(node, ast.ClassDef):
                yield from walk(node.body, prefix + node.name + '.')
    yield from walk(tree.body)


def generate(source: Path):
    lock = json.loads(LOCK.read_text())
    verify(source, lock)
    entries, tests, qml = [], [], []
    for name in lock['files']:
        if name.endswith('.py'):
            tree = ast.parse((source / name).read_text(encoding='utf-8-sig'))
            for symbol, node in symbols(tree):
                row = {
                    'path': name, 'symbol': symbol, 'line': node.lineno,
                    'end_line': node.end_lineno, 'signature': expression(node.args),
                    'doc': ast.get_docstring(node),
                    'raises': [expression(n.exc) for n in ast.walk(node)
                               if isinstance(n, ast.Raise) and n.exc],
                    'calls': sorted(set(expression(n.func) for n in ast.walk(node)
                                        if isinstance(n, ast.Call))),
                    'decorators': [expression(n) for n in node.decorator_list],
                }
                entries.append(row)
                if name.startswith('tests/') and symbol.split('.')[-1].startswith('test_'):
                    tests.append(row)
        elif name.endswith(('.qml', '.js')):
            for line, text in enumerate((source / name).read_text().splitlines(), 1):
                if re.search(r'\b(on\w+\s*:|function\s+|(?:Pos|Catalog|Inventory|Stats|SettingsCtl|Security|Alerts|Business|Comandas|Customers|Waiters|Shopping|T)\.)', text):
                    qml.append({'path': name, 'line': line, 'text': text.strip()})

    # Base TEMPORAL independiente, nunca la base Windows del usuario.
    sys.path.insert(0, str(source))
    from app.core.database import Database
    from app.core.migrations import run_migrations, MIGRATIONS
    with tempfile.TemporaryDirectory() as tmp:
        db = Database(Path(tmp) / 'schema.db').connect()
        try:
            version = run_migrations(db, log=lambda _: None)
            schema = {'version': version, 'migrations': sorted(MIGRATIONS), 'tables': {}}
            for row in db.query("SELECT name, sql FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name"):
                name = row['name']
                schema['tables'][name] = {
                    'sql': row['sql'], 'columns': db.query(f'PRAGMA table_info("{name}")'),
                    'foreign_keys': db.query(f'PRAGMA foreign_key_list("{name}")'),
                    'indices': db.query(f'PRAGMA index_list("{name}")'),
                }
            schema['integrity_check'] = db.query('PRAGMA integrity_check')
            schema['foreign_key_check'] = db.query('PRAGMA foreign_key_check')
        finally:
            db.close()
    for filename, data in [('symbols.json', entries), ('qml-bindings.json', qml), ('schema-v10.json', schema)]:
        (OUT / filename).write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n')
    url = f"https://github.com/{lock['repository']}/blob/{lock['commit']}/"
    lines = ['# Inventario mecánico de la referencia Windows', '',
             '> Generado por `tools/audit_windows.py`. Una llamada detectada no demuestra cobertura.',
             '> Este inventario no certifica revisión semántica de cada pantalla ni de cada rama.', '',
             f"Referencia: `{lock['commit']}`. {len(lock['files'])} archivos originales verificados con SHA-256.", '',
             f'{len(entries)} funciones/métodos; {len(tests)} funciones de prueba detectadas; {len(schema["tables"])} tablas; {len(qml)} líneas QML/JS seleccionadas.', '',
             '## Servicios: operaciones reales', '']
    for path in sorted(set(r['path'] for r in entries if r['path'].startswith('app/core/services/'))):
        lines.extend([f'### `{path}`', '', '| Operación | Evidencia | Validaciones explícitas (raise) | Pruebas candidatas por nombre de llamada |', '|---|---|---|---|'])
        for row in (r for r in entries if r['path'] == path):
            method = row['symbol'].split('.')[-1]
            if method.startswith('_'):
                continue
            hits = sorted(set(t['path'] for t in tests if any(c.split('.')[-1] == method for c in t['calls'])))
            validations = '; '.join(row['raises']).replace('|', '\\|').replace('\n', ' ')
            lines.append(f"| `{row['symbol']}` | [L{row['line']}]({url}{path}#L{row['line']}-L{row['end_line']}) | {validations or 'Ver implementación y helpers'} | {', '.join('`'+h+'`' for h in hits) or 'No detectadas por esta heurística'} |")
        lines.append('')
    lines.extend(['## Mapa completo por archivo Python', '', '| Archivo | Funciones/métodos |', '|---|---|'])
    for path, count in sorted(Counter(r['path'] for r in entries).items()):
        lines.append(f'| [{path}]({url}{path}) | {count} |')
    lines.extend(['', '## Pantallas y enlaces QML/JS', '', 'Ver `qml-bindings.json` para líneas de handlers y llamadas. Se conservan en el inventario las pantallas legadas en Python; no se asume que todas estén accesibles en QML.', ''])
    (OUT / 'INVENTARIO_GENERADO.md').write_text('\n'.join(lines))
    print(f"Inventario: {len(lock['files'])} archivos, {len(entries)} símbolos, {len(tests)} pruebas, {len(schema['tables'])} tablas")


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, default=DEST)
    generate(parser.parse_args().source.resolve())
