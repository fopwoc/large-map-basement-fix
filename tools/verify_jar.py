"""Reject unexpected JAR payloads before reusing a tested binary."""
from pathlib import Path
import sys
import zipfile

root = Path(sys.argv[2])
expected = {p.relative_to(root).as_posix(): p.read_bytes()
            for p in (root / "fopwoc/basements").glob("*.class")
            if p.name != "Geometry.class"}
with zipfile.ZipFile(sys.argv[1]) as archive:
    entries = [e for e in archive.infolist() if not e.is_dir()]
    if len(entries) != len(expected) + 1:
        raise SystemExit("Unexpected number of JAR entries")
    if any(line and not line.startswith((b"Manifest-Version:", b"Created-By:"))
           for line in archive.read("META-INF/MANIFEST.MF").splitlines()):
        raise SystemExit("Unexpected manifest attribute")
    actual = {e.filename: archive.read(e) for e in entries if e.filename != "META-INF/MANIFEST.MF"}
    if actual != expected:
        raise SystemExit("Tested JAR differs from the compiled patch")
