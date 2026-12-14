"""Generate fixtures without opening a keyboard. Run with the trusted upstream checkout."""
import sys
from pathlib import Path
from types import SimpleNamespace

sys.path.insert(0, str(Path(sys.argv[1]).resolve()))
from openaurum import protocol as ref

# Capture the real bytes from Keyboard.cmd. Supply synthetic replies and disable files.
frames = []
def write(fd, data):
    assert len(data) == 65 and data[0] == 0
    frames.append(data[1:])
    return len(data)

def read(fd, size):
    reply = bytearray(frames[-1])
    reply[0] = 0xaa
    if reply[1] == 0x16:
        reply[8:16] = bytes([4, 2, 3, 1, 255, 85, 255, 255])
    return bytes(reply)

ref.os = SimpleNamespace(read=read, write=write)
ref.select = SimpleNamespace(select=lambda *args: ([1], [], []))
ref._levels_load = dict
ref.count_writes = lambda n: None
kb = ref.Keyboard.__new__(ref.Keyboard)
kb.fd = 1
kb.info()
kb.current_mode()
print("read", *(f.hex() for f in frames))
for mode in range(17):
    for color in (["ff0000", "00ff00", "0000ff", "ffffff", "ff61b2"] if mode == 1 else ["ff0000"]):
        frames.clear()
        args = {}
        if mode not in (0, 16):
            args = dict(speed=1, rgb=True, brightness=4) if mode in (3, 4) else dict(
                speed=1, color="#" + color, brightness=10)
        kb.apply(mode=mode, remember=False, **args)
        print(mode, color, *(f.hex() for f in frames))
frames.clear()
kb.set_key("SPCE", "#123456")
print("space", frames[0].hex())
