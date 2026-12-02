"""Real Android replacement install, with no uninstall, downgrade, or data clear."""
import argparse
import json
from pathlib import Path
import subprocess
from apk_distribution import metadata, certificate, assert_upgrade


def run(*args):
    return subprocess.check_output(list(map(str, args)), text=True, stderr=subprocess.STDOUT)


def probe(action, version):
    output = run("adb", "shell", "am", "instrument", "-w", "-e", "action", action,
                 "-e", "expectedVersion", version,
                 "com.restaurantpro.android.test/com.restaurantpro.UpdateProbeInstrumentation")
    print(output, flush=True)
    if f"UPDATE_PROBE_OK {action}" not in output or "INSTRUMENTATION_CODE: -1" not in output:
        raise RuntimeError(f"Falló la prueba de actualización: {action}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--baseline", type=Path, required=True)
    parser.add_argument("--current", type=Path, required=True)
    parser.add_argument("--test-apk", type=Path, required=True)
    parser.add_argument("--report", type=Path, required=True)
    args = parser.parse_args()
    previous, current = metadata(args.baseline), metadata(args.current)
    assert_upgrade(previous, current, certificate(args.baseline), certificate(args.current))
    print(run("adb", "install", "-t", args.baseline), flush=True)
    print(run("adb", "install", "-r", "-t", args.test_apk), flush=True)
    probe("seed", previous["versionName"])
    # This is the only replacement installation; never fall back to uninstall or -d.
    print(run("adb", "install", "-r", "-t", args.current), flush=True)
    probe("verify", current["versionName"])
    report = {"passed": True, "from": previous, "to": current,
              "sameCertificate": True, "replacementInstall": "adb install -r -t",
              "preserved": ["Room", "sales", "customers", "catalog", "inventory", "recipes", "images", "settings", "DataStore", "operation_receipts"],
              "scope": "API 30 emulator; baseline rebuilt from a99c903 with this job's test key, not the historical distributed signing key"}
    args.report.parent.mkdir(parents=True, exist_ok=True)
    args.report.write_text(json.dumps(report, indent=2) + "\n")
    print("UPDATE_IN_PLACE_PASSED\n" + json.dumps(report), flush=True)
    # Remove only the test fixture after recording proof, never between installations.
    probe("cleanup", current["versionName"])
