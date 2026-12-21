"""Compare B42.23 room and building records, including repeated IDs within a cell."""
from collections import Counter
from pathlib import Path
import struct
import sys


def cells(data):
    magic, version, left, top, right, bottom = struct.unpack_from(">4s5i", data)
    if magic != b"META" or version != 253:
        raise ValueError("Expected map_meta.bin version 253")
    offset = 24
    for x in range(left, right + 1):
        for y in range(top, bottom + 1):
            for kind, width in (("rooms", 10), ("buildings", 23)):
                count, = struct.unpack_from(">i", data, offset)
                offset += 4
                end = offset + count * width
                if count < 0 or end > len(data):
                    raise ValueError(f"Invalid record count at {x},{y}")
                yield (x, y, kind), width, data[offset:end]
                offset = end
    print("Non-grid tail bytes", len(data) - offset)


def compare(original, saved):
    if original[:24] != saved[:24]:
        raise ValueError("Map bounds or version changed")
    result = {"rooms": Counter(), "buildings": Counter()}
    for (cell, size, a), (other, _, b) in zip(cells(original), cells(saved), strict=True):
        if cell != other:
            raise ValueError("Cell mismatch")
        stats = result[cell[2]]
        stats["initial"] += len(a) // size
        stats["saved"] += len(b) // size
        if a == b:
            continue
        old = Counter(a[i:i+size] for i in range(0, len(a), size))
        new = Counter(b[i:i+size] for i in range(0, len(b), size))
        # The leading long is the metadata ID. The remaining bytes are game state.
        before = Counter(record[:8] for record in old.elements())
        after = Counter(record[:8] for record in new.elements())
        stats["missing"] += (before - after).total()
        stats["extra"] += (after - before).total()
        stats["changed"] += (old - new).total() - (before - after).total()
    for kind, stats in result.items():
        print(kind, " ".join(f"{key}={stats[key]}" for key in ("initial","saved","missing","extra","changed")))
    return all(not any(s[k] for k in ("missing","extra","changed")) for s in result.values())


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit("Usage: compare_meta.py baseline.bin restart.bin [restart2.bin ...]")
    original = Path(sys.argv[1]).read_bytes()
    ok = True
    for name in sys.argv[2:]:
        print(Path(name).name)
        ok &= compare(original, Path(name).read_bytes())
    sys.exit(0 if ok else 1)
