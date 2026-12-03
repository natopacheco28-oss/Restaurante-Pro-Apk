"""Real Android replacement install, with no uninstall, downgrade, or data clear."""
import argparse
import json
from pathlib import Path
import subprocess
from apk_distribution import metadata, certificate, assert_upgrade


def run(*args):
    result = subprocess.run(list(map(str, args)), text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    if result.returncode:
        print(result.stdout, flush=True)
        if args[0] == "adb":
            logs = subprocess.run(["adb", "logcat", "-d", "-t", "100", "-s", "AndroidRuntime:E", "ActivityManager:W"], text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
            print(logs.stdout, flush=True)
        result.check_returncode()
    return result.stdout


def probe(action, version):
    installed = run("adb", "shell", "pm", "list", "instrumentation")
    print(installed, flush=True)
    import re
    components = re.findall(r"instrumentation:([^\s]+/androidx\.test\.runner\.AndroidJUnitRunner)", installed)
    if len(components) != 1:
        raise RuntimeError("No se encontró el runner de actualización en la APK de tests instalada")
    output = run("adb", "shell", "am", "instrument", "-w", "-r", "-e", "action", action,
                 "-e", "expectedVersion", version,
                 "-e", "class", "com.restaurantpro.UpdateProbeInstrumentation",
                 components[0])
    print(output, flush=True)
    if "OK (1 test)" not in output or "INSTRUMENTATION_CODE: -1" not in output:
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
