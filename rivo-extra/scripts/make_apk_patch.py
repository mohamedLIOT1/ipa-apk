#!/usr/bin/env python3
"""
Generate an RPATCH1 binary delta patch between old_apk and new_apk.

Format (GZIP-compressed):
  - 7 bytes: b"RPATCH1"
  - 8 bytes: uint64 BE target size
  - Sequence of ops:
      0x01 (COPY): uint64 BE old_offset, uint32 BE length
      0x02 (ADD):  uint32 BE length, <length> raw bytes
"""

import gzip
import hashlib
import struct
import sys
from pathlib import Path

MAGIC = b"RPATCH1"
OP_COPY = 1
OP_ADD = 2
BLOCK_SIZE = 4096
MIN_MATCH = 64


def index_old_blocks(old_data: bytes) -> dict[bytes, list[int]]:
    index: dict[bytes, list[int]] = {}
    limit = len(old_data) - BLOCK_SIZE + 1
    for off in range(0, max(0, limit), BLOCK_SIZE):
        digest = hashlib.blake2b(old_data[off : off + BLOCK_SIZE], digest_size=8).digest()
        bucket = index.get(digest)
        if bucket is None:
            index[digest] = [off]
        elif len(bucket) < 8:
            bucket.append(off)
    return index


def generate_patch(old_data: bytes, new_data: bytes, out_path: Path) -> None:
    index = index_old_blocks(old_data)
    old_len = len(old_data)
    new_len = len(new_data)

    ops: list[tuple] = []
    pos = 0
    pending_add_start = 0

    def flush_add(end_pos: int) -> None:
        nonlocal pending_add_start
        if end_pos > pending_add_start:
            ops.append((OP_ADD, new_data[pending_add_start:end_pos]))
        pending_add_start = end_pos

    while pos + BLOCK_SIZE <= new_len:
        digest = hashlib.blake2b(new_data[pos : pos + BLOCK_SIZE], digest_size=8).digest()
        candidates = index.get(digest)
        best_old = -1
        best_len = 0

        if candidates:
            for cand in candidates:
                if old_data[cand : cand + BLOCK_SIZE] != new_data[pos : pos + BLOCK_SIZE]:
                    continue
                # Extend forward in 4KB chunks then byte-by-byte
                match_len = BLOCK_SIZE
                while (
                    cand + match_len + BLOCK_SIZE <= old_len
                    and pos + match_len + BLOCK_SIZE <= new_len
                    and old_data[cand + match_len : cand + match_len + BLOCK_SIZE]
                    == new_data[pos + match_len : pos + match_len + BLOCK_SIZE]
                ):
                    match_len += BLOCK_SIZE
                while (
                    cand + match_len < old_len
                    and pos + match_len < new_len
                    and old_data[cand + match_len] == new_data[pos + match_len]
                ):
                    match_len += 1
                if match_len > best_len:
                    best_len = match_len
                    best_old = cand

        if best_len >= MIN_MATCH:
            # Extend backward into pending ADD bytes if possible
            back = 0
            while (
                pos - back > pending_add_start
                and best_old - back > 0
                and old_data[best_old - back - 1] == new_data[pos - back - 1]
            ):
                back += 1
            if back > 0:
                best_old -= back
                pos -= back
                best_len += back

            flush_add(pos)
            ops.append((OP_COPY, best_old, best_len))
            pos += best_len
            pending_add_start = pos
        else:
            pos += 512

    flush_add(new_len)

    with gzip.open(out_path, "wb", compresslevel=6) as gz:
        gz.write(MAGIC)
        gz.write(struct.pack(">Q", new_len))
        for op in ops:
            if op[0] == OP_COPY:
                _, off, length = op
                gz.write(struct.pack(">BQI", OP_COPY, off, length))
            else:
                _, payload = op
                gz.write(struct.pack(">BI", OP_ADD, len(payload)))
                gz.write(payload)


def main() -> int:
    if len(sys.argv) != 4:
        print("Usage: make_apk_patch.py <old.apk> <new.apk> <out.rpatch>", file=sys.stderr)
        return 2
    old_path = Path(sys.argv[1])
    new_path = Path(sys.argv[2])
    out_path = Path(sys.argv[3])

    old_data = old_path.read_bytes()
    new_data = new_path.read_bytes()
    generate_patch(old_data, new_data, out_path)
    ratio = (out_path.stat().st_size / max(1, len(new_data))) * 100.0
    print(f"Generated {out_path.name}: {out_path.stat().st_size} bytes ({ratio:.1f}% of {len(new_data)} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
