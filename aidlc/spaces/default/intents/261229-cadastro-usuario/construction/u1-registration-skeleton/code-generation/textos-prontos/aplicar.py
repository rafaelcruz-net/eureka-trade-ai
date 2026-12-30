"""Applies the ready texts of this folder to ci.yml and verify.sh. Run by the owner of the project, from the repository root.

Every change is checked before anything is written: each text to find must appear exactly once. Running it again is
harmless. An optional argument is another root, to try it on a copy.
"""

import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
TARGETS = {"ci.yml.md": ".github/workflows/ci.yml", "verify.sh.md": "scripts/verify.sh"}
CHANGE = re.compile(r"^Procure:\n\n```\w+\n(.*?)\n```\n\nTroque por:\n\n```\w+\n(.*?)\n```$", re.S | re.M)


def main() -> int:
    root = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
    results = {}
    for source, target in TARGETS.items():
        changes = CHANGE.findall((HERE / source).read_bytes().decode("utf-8").replace("\r\n", "\n"))
        text = (root / target).read_bytes().decode("utf-8")
        applied = 0
        for old, new in changes:
            if new in text:
                continue
            if text.count(old) != 1:
                print(f"PAROU: um trecho de {target} nao foi achado uma vez so. Nada foi mudado.")
                return 1
            text = text.replace(old, new)
            applied += 1
        results[target] = (text, applied, len(changes))
    for target, (text, applied, total) in results.items():
        if applied:
            (root / target).write_bytes(text.encode("utf-8"))
        print(f"{target}: {applied} aplicadas agora, {total} no total")
    return 0


sys.exit(main())
