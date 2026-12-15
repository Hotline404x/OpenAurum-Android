"""Extract catalog facts from a local the-via/keyboards tarball (GPL-3.0)."""
import json
import sys
import tarfile
from pathlib import Path

rows = set()
with tarfile.open(sys.argv[1]) as source:
    for member in source:
        parts = member.name.split("/")
        if len(parts) < 4 or parts[1] not in {"src", "v3"} or not member.name.endswith(".json"):
            continue
        if not member.isfile() or member.size > 1_000_000:
            continue
        try:
            record = json.load(source.extractfile(member))
            vendor = record["vendorId"]
            product = record["productId"]
            vid = int(vendor, 0) if isinstance(vendor, str) else int(vendor)
            pid = int(product, 0) if isinstance(product, str) else int(product)
            name = " ".join(record["name"].split())
            if not name or not (1 <= vid <= 65535 and 0 <= pid <= 65535):
                continue
            rows.add((parts[2], name, f"{vid:04X}", f"{pid:04X}"))
        except (KeyError, ValueError, AttributeError, TypeError):
            continue
destination = Path(sys.argv[2])
destination.write_text("".join("\t".join(row) + "\n" for row in sorted(rows)), encoding="utf-8")
print(f"{len(rows)} definitions, {len({row[0] for row in rows})} upstream groups")
