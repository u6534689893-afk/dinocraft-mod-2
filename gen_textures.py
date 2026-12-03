import os
import struct
import zlib

os.makedirs("src/main/resources/assets/dinocraft/textures/item", exist_ok=True)
os.makedirs("src/main/resources/assets/dinocraft/textures/block", exist_ok=True)

def save_png(path, w, h, fn):
    rows = []
    for y in range(h):
        row = bytearray([0])
        for x in range(w):
            row.extend(fn(x, y))
        rows.append(bytes(row))
    raw = b"".join(rows)
    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)

def syringe(x, y):
    if x == y and 1 <= x <= 4:
        return (210, 220, 230, 255)
    if 5 <= x <= 10 and 5 <= y <= 10 and abs(x - y) <= 2:
        return (220, 35, 35, 255) if x >= 7 else (215, 245, 255, 255)
    if x == y and 11 <= x <= 14:
        return (130, 140, 150, 255)
    return (0, 0, 0, 0)

def monitor_front(x, y):
    if x in (0, 15) or y in (0, 15):
        return (35, 40, 48, 255)
    if y in (4, 8, 11) and 3 <= x <= 12:
        return (60, 245, 130, 255)
    return (12, 34, 22, 255)

def monitor_side(x, y):
    if x in (0, 15) or y in (0, 15):
        return (35, 40, 48, 255)
    return (75, 82, 92, 255)

def inc_tex(x, y):
    if 4 <= x <= 11 and 4 <= y <= 11:
        return (255, 190, 60, 255)
    return (60, 75, 85, 255)

def splicer_tex(x, y):
    if (x + y) % 4 == 0 and 3 <= x <= 12:
        return (190, 70, 240, 255)
    return (45, 55, 65, 255)

save_png("src/main/resources/assets/dinocraft/textures/item/dna_syringe.png", 16, 16, syringe)
save_png("src/main/resources/assets/dinocraft/textures/block/cage_monitor_front.png", 16, 16, monitor_front)
save_png("src/main/resources/assets/dinocraft/textures/block/cage_monitor_side.png", 16, 16, monitor_side)
save_png("src/main/resources/assets/dinocraft/textures/block/incubator_block.png", 16, 16, inc_tex)
save_png("src/main/resources/assets/dinocraft/textures/block/dna_splicer.png", 16, 16, splicer_tex)
save_png("src/main/resources/assets/dinocraft/textures/block/electric_fence.png", 16, 16, lambda x, y: (80, 220, 255, 255) if y in (3, 8, 13) else ((50, 55, 65, 255) if x in (0, 7, 15) else (20, 24, 30, 180)))
save_png("src/main/resources/assets/dinocraft/textures/block/park_gate.png", 16, 16, lambda x, y: (230, 180, 20, 255) if (x + y) % 6 < 2 and y > 11 else (55, 60, 68, 255))
save_png("src/main/resources/assets/dinocraft/textures/block/park_gate_open.png", 16, 16, lambda x, y: (60, 220, 90, 255) if y > 13 else (30, 35, 40, 80))
save_png("src/main/resources/assets/dinocraft/textures/block/dino_laser_repeller.png", 16, 16, lambda x, y: (240, 30, 30, 255) if 6 <= x <= 9 and 6 <= y <= 9 else (65, 70, 80, 255))
save_png("src/main/resources/assets/dinocraft/textures/item/laser_pointer_tool.png", 16, 16, lambda x, y: (255, 30, 30, 255) if x == y and 2 <= x <= 5 else ((70, 75, 85, 255) if x == y and 6 <= x <= 13 else (0, 0, 0, 0)))
save_png("src/main/resources/assets/dinocraft/textures/item/red_flare.png", 16, 16, lambda x, y: (255, 45, 45, 255) if x == y and 2 <= x <= 6 else ((210, 30, 30, 255) if x == y and 7 <= x <= 13 else (0, 0, 0, 0)))
save_png("src/main/resources/assets/dinocraft/textures/item/tranq_rifle.png", 16, 16, lambda x, y: (40, 190, 230, 255) if x == y and 2 <= x <= 5 else ((50, 58, 68, 255) if abs(x - y) <= 1 and 6 <= x <= 14 else (0, 0, 0, 0)))
save_png("src/main/resources/assets/dinocraft/textures/item/shock_prod.png", 16, 16, lambda x, y: (255, 220, 40, 255) if x == y and 2 <= x <= 5 else ((70, 75, 85, 255) if x == y and 6 <= x <= 14 else (0, 0, 0, 0)))
save_png("src/main/resources/assets/dinocraft/textures/block/containment_alarm.png", 16, 16, lambda x, y: (255, 25, 25, 255) if 4 <= x <= 11 and 4 <= y <= 11 else (45, 50, 58, 255))
save_png("src/main/resources/assets/dinocraft/textures/block/dino_feeder.png", 16, 16, lambda x, y: (190, 60, 50, 255) if 4 <= x <= 11 and 5 <= y <= 12 else (85, 92, 100, 255))
print("Wszystkie tekstury wygenerowane!")
