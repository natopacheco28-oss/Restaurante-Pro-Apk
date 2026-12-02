#!/usr/bin/env python3
"""Descarga referencia inmutable, verifica cada archivo y nunca modifica Windows.

Solo biblioteca estándar. No extrae enlaces ni acepta rutas fuera del destino.
"""
from __future__ import annotations

import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import tarfile
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
LOCK = ROOT / "docs/auditoria/source-lock.json"
DEST = ROOT / ".audit-source/windows"


def verify(source: Path, lock: dict) -> None:
    for name, digest in lock["files"].items():
        path = source / name
        if not path.is_file() or hashlib.sha256(path.read_bytes()).hexdigest() != digest:
            raise ValueError(f"Fuente ausente o modificada: {name}")


def fetch() -> Path:
    lock = json.loads(LOCK.read_text())
    if DEST.exists():
        verify(DEST, lock)
        return DEST
    url = f"https://codeload.github.com/{lock['repository']}/tar.gz/{lock['commit']}"
    with urllib.request.urlopen(url, timeout=60) as response:
        archive = response.read(32 * 1024 * 1024 + 1)
    if len(archive) > 32 * 1024 * 1024:
        raise ValueError("Archivo comprimido demasiado grande")
    with tarfile.open(fileobj=io.BytesIO(archive), mode="r:gz") as tar:
        contents = {}
        total = 0
        for member in tar.getmembers():
            if member.isdir():
                continue
            if not member.isfile():
                raise ValueError(f"Entrada no regular: {member.name}")
            parts = PurePosixPath(member.name).parts
            if len(parts) < 2 or '..' in parts or parts[0] == '/':
                raise ValueError(f"Ruta inválida: {member.name}")
            name = '/'.join(parts[1:])
            if name in contents or name not in lock['files']:
                raise ValueError(f"Archivo duplicado o no inventariado: {name}")
            total += member.size
            if total > 128 * 1024 * 1024:
                raise ValueError("Contenido descomprimido demasiado grande")
            data = tar.extractfile(member).read()
            if hashlib.sha256(data).hexdigest() != lock['files'][name]:
                raise ValueError(f"SHA-256 incorrecto: {name}")
            contents[name] = data
        if contents.keys() != lock['files'].keys():
            raise ValueError("El archivo no contiene la referencia completa")
    # Validar TODO antes de escribir. Si se interrumpe, no reutilizar a ciegas.
    DEST.mkdir(parents=True)
    for name, data in contents.items():
        path = DEST / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
    verify(DEST, lock)
    return DEST


if __name__ == '__main__':
    print(fetch())
