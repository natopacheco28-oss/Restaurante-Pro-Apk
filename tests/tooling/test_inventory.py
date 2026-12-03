"""Valida entregables de auditoría, no funcionalidad del POS Android."""
import ast
import hashlib
import json
from pathlib import Path
import sys

import pytest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
from fetch_windows_source import DEST, LOCK, verify


def load(name):
    return json.loads((ROOT / 'docs/auditoria' / name).read_text())


def test_source_matches_lock():
    verify(DEST, json.loads(LOCK.read_text()))


def test_verification_rejects_modified_file(tmp_path):
    file = tmp_path / 'file.py'
    file.write_bytes(b'original')
    lock = {'files': {'file.py': hashlib.sha256(b'original').hexdigest()}}
    verify(tmp_path, lock)
    file.write_bytes(b'modified')
    with pytest.raises(ValueError, match='modificada'):
        verify(tmp_path, lock)


def test_corpus_covers_every_dispatch_action():
    tree = ast.parse((DEST / 'app/core/network/comanda_server.py').read_text())
    actions = {
        other.value for node in ast.walk(tree) if isinstance(node, ast.Compare)
        and isinstance(node.left, ast.Name) and node.left.id == 'action'
        and any(isinstance(op, ast.Eq) for op in node.ops)
        for other in node.comparators if isinstance(other, ast.Constant) and isinstance(other.value, str)
    }
    corpus = json.loads((ROOT / 'tests/audit/protocol-corpus.json').read_text())
    assert len(corpus) == len(actions) == 19
    assert {c['request']['action'] for c in corpus} == actions


def test_all_top_level_functions_and_methods_in_inventory():
    symbols = load('symbols.json')
    actual = {(s['path'], s['symbol'], s['line']) for s in symbols}
    expected = set()
    for path in json.loads(LOCK.read_text())['files']:
        if not path.endswith('.py'):
            continue
        tree = ast.parse((DEST / path).read_text(encoding='utf-8-sig'))
        for node in tree.body:
            if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)):
                expected.add((path, node.name, node.lineno))
            elif isinstance(node, ast.ClassDef):
                for method in node.body:
                    if isinstance(method, (ast.FunctionDef, ast.AsyncFunctionDef)):
                        expected.add((path, node.name + '.' + method.name, method.lineno))
    assert actual == expected


def test_schema_complete_and_foreign_keys_resolved():
    schema = load('schema-v10.json')
    assert schema['version'] == 10
    assert schema['migrations'] == list(range(1, 11))
    tables = schema['tables']
    assert len(tables) == 19
    assert schema['foreign_key_check'] == []
    for table in tables.values():
        assert table['sql']
        for foreign_key in table['foreign_keys']:
            assert foreign_key['table'] in tables
            assert foreign_key['to'] in {c['name'] for c in tables[foreign_key['table']]['columns']}
