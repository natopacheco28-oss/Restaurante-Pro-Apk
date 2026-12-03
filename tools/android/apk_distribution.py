"""Name/version/signature gates. Public certificate digests only, never private keys."""
from __future__ import annotations
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess

PACKAGE = "com.restaurantpro.android"


def properties(path: Path) -> dict[str, str]:
    return dict(line.strip().split("=", 1) for line in path.read_text().splitlines()
                if line.strip() and not line.lstrip().startswith("#"))


def version(path: Path) -> tuple[str, int]:
    config = properties(path)
    name, code = config["versionName"], int(config["versionCode"])
    if not re.fullmatch(r"[1-9][0-9]*\.[0-9]+\.[0-9]+", name) or not 1 < code <= 2100000000:
        raise ValueError("Versión o versionCode inválido")
    return name, code


def sdk_tool(name: str) -> str:
    sdk = Path(os.environ["ANDROID_HOME"])
    candidates = [sdk / "build-tools/35.0.0" / name, *sorted(sdk.glob(f"build-tools/*/{name}"), reverse=True)]
    return str(next(p for p in candidates if p.is_file()))


def metadata(apk: Path) -> dict:
    text = subprocess.check_output([sdk_tool("aapt"), "dump", "badging", str(apk)], text=True)
    first = text.splitlines()[0]
    return {"package": re.search(r"name='([^']+)'", first)[1],
            "versionCode": int(re.search(r"versionCode='([0-9]+)'", first)[1]),
            "versionName": re.search(r"versionName='([^']+)'", first)[1],
            "debuggable": "application-debuggable" in text}


def certificate(apk: Path) -> str:
    text = subprocess.check_output([sdk_tool("apksigner"), "verify", "--print-certs", str(apk)], text=True)
    digests = re.findall(r"Signer #[0-9]+ certificate SHA-256 digest: ([a-fA-F0-9]+)", text)
    if len(digests) != 1:
        raise ValueError("Se requiere exactamente un certificado de firma")
    return digests[0].lower()


def assert_upgrade(old: dict, new: dict, old_cert: str, new_cert: str) -> None:
    if old["package"] != PACKAGE or new["package"] != PACKAGE:
        raise ValueError("No cambiar applicationId: se instalaría otra aplicación")
    if new["versionCode"] <= old["versionCode"]:
        raise ValueError("La actualización debe aumentar versionCode")
    if tuple(map(int, new["versionName"].split('.'))) <= tuple(map(int, old["versionName"].split('.'))):
        raise ValueError("La actualización debe aumentar su versión visible")
    if not old_cert or old_cert != new_cert:
        raise ValueError("Certificados distintos: Android no permite actualizar conservando la instalación")


def pinned_certificate(path: Path) -> str:
    value = ''.join(line.strip() for line in path.read_text().splitlines() if not line.lstrip().startswith('#'))
    value = value.replace(':', '').lower()
    if not re.fullmatch(r"[0-9a-f]{64}", value):
        raise ValueError("Configura una vez android/signing-certificate.sha256 con el certificado público permanente")
    return value


def verify_distribution(root: Path) -> dict:
    name, code = version(root / "version.properties")
    directory = root / "app/build/distributions"
    permanent = bool(os.environ.get("ANDROID_KEYSTORE_PATH"))
    files = []
    for suffix, production in [("-Pruebas", False), ("-Oficial" if permanent else "-SinFirmar", permanent)]:
        apk = directory / f"RestaurantPro-Movil-v{name}{suffix}.apk"
        data = metadata(apk)
        if (data["package"], data["versionName"], data["versionCode"]) != (PACKAGE, name, code):
            raise ValueError("El nombre del archivo no coincide con el manifiesto de la APK")
        digest = certificate(apk) if suffix != "-SinFirmar" else None
        if production and (data["debuggable"] or digest != pinned_certificate(root / "signing-certificate.sha256")):
            raise ValueError("La firma de producción cambió o la APK permite depuración")
        files.append({"file": apk.name, **data, "production": production,
                      "certificateSha256": digest, "sha256": hashlib.sha256(apk.read_bytes()).hexdigest()})
    result = {"versionName": name, "versionCode": code, "apks": files}
    (directory / "delivery.json").write_text(json.dumps(result, indent=2) + '\n')
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[2] / "android")
    args = parser.parse_args()
    print(json.dumps(verify_distribution(args.root), indent=2))
