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

# 1. Karabin Usypiajacy ACU (32x32) - ciemna stal, niebieska ampulka usypiajaca i luneta
def rifle_32(x, y):
    d = x - y
    if 3 <= x <= 8 and 3 <= y <= 8 and abs(d) <= 1:
        return (60, 225, 255, 255) # Swiecaca niebieska strzalka z przodu lufy
    if 8 <= x <= 24 and 8 <= y <= 24 and abs(d) <= 2:
        return (42, 48, 56, 255) if d != 0 else (75, 85, 98, 255) # Lufa karabinu
    if 14 <= x <= 20 and 10 <= y <= 16 and d == 4:
        return (25, 30, 35, 255) # Luneta celownicza
    if 22 <= x <= 29 and 22 <= y <= 29 and abs(d) <= 3:
        return (95, 65, 40, 255) # Kolba taktyczna
    return (0, 0, 0, 0)

# 2. Czerwona Flara Jurassic Park (32x32) - bialo-czerwony korpus i metalowa nakretka
def flare_32(x, y):
    d = x - y
    if 6 <= x <= 9 and 6 <= y <= 9 and abs(d) <= 2:
        return (210, 215, 220, 255) # Metalowa glowica zaplonowa
    if 10 <= x <= 25 and 10 <= y <= 25 and abs(d) <= 2:
        if (x + y) % 6 == 0:
            return (245, 245, 245, 255) # Bialy pasek ostrzegawczy
        return (220, 30, 30, 255) if d <= 0 else (165, 20, 20, 255)
    return (0, 0, 0, 0)

# 3. Reczny Laser Kontrolny (32x32) - czarny chwyt, srebrny korpus, czerwona soczewka
def laser_32(x, y):
    d = x - y
    if 6 <= x <= 8 and 6 <= y <= 8 and abs(d) <= 1:
        return (255, 25, 25, 255) # Czerwona soczewka lasera
    if 9 <= x <= 24 and 9 <= y <= 24 and abs(d) <= 2:
        if x == 15 and y == 15:
            return (255, 50, 50, 255) # Czerwony przycisk
        return (55, 60, 68, 255) if d <= 0 else (35, 38, 45, 255)
    return (0, 0, 0, 0)

# 4. Strzykawka DNA (32x32)
def syringe_32(x, y):
    d = x - y
    if 3 <= x <= 9 and 3 <= y <= 9 and d == 0:
        return (210, 225, 235, 255) # Igla
    if 10 <= x <= 21 and 10 <= y <= 21 and abs(d) <= 3:
        return (225, 35, 45, 255) if x >= 15 else (200, 235, 255, 220) # Probka krwi w cylindrze
    if 22 <= x <= 28 and 22 <= y <= 28 and abs(d) <= 1:
        return (130, 140, 150, 255) # Tlok
    return (0, 0, 0, 0)

# 5. Paralizator Straznikow (32x32)
def prod_32(x, y):
    d = x - y
    if 4 <= x <= 9 and 4 <= y <= 9 and abs(d) <= 2:
        return (255, 225, 40, 255) # Elektrodowa koncowka
    if 10 <= x <= 27 and 10 <= y <= 27 and abs(d) <= 1:
        return (50, 55, 65, 255)
    return (0, 0, 0, 0)

save_png("src/main/resources/assets/dinocraft/textures/item/tranq_rifle.png", 32, 32, rifle_32)
save_png("src/main/resources/assets/dinocraft/textures/item/red_flare.png", 32, 32, flare_32)
save_png("src/main/resources/assets/dinocraft/textures/item/laser_pointer_tool.png", 32, 32, laser_32)
save_png("src/main/resources/assets/dinocraft/textures/item/dna_syringe.png", 32, 32, syringe_32)
save_png("src/main/resources/assets/dinocraft/textures/item/shock_prod.png", 32, 32, prod_32)

# Tekstury wszystkich blokow (16x16)
save_png("src/main/resources/assets/dinocraft/textures/block/cage_monitor_front.png", 16, 16, lambda x, y: (35, 40, 48, 255) if x in (0, 15) or y in (0, 15) else ((60, 245, 130, 255) if y in (4, 8, 11) and 3 <= x <= 12 else (12, 34, 22, 255)))
save_png("src/main/resources/assets/dinocraft/textures/block/cage_monitor_side.png", 16, 16, lambda x, y: (35, 40, 48, 255) if x in (0, 15) or y in (0, 15) else (75, 82, 92, 255))
save_png("src/main/resources/assets/dinocraft/textures/block/incubator_block.png", 16, 16, lambda x, y: (255, 190, 60, 255) if 4 <= x <= 11 and 4 <= y <= 11 else (60, 75, 85, 255))
save_png("src/main/resources/assets/dinocraft/textures/block/dna_splicer.png", 16, 16, lambda x, y: (190, 70, 240, 255) if (x + y) % 4 == 0 and 3 <= x <= 12 else (45, 55, 65, 255))
save_png("src/main/resources/assets/dinocraft/textures/block/electric_fence.png", 16, 16, lambda x, y: (80, 220, 255, 255) if y in (3, 8, 13) else ((50, 55, 65, 255) if x in (0, 7, 15) else (20, 24, 30, 180)))
save_png("src/main/resources/assets/dinocraft/textures/block/park_gate.png", 16, 16, lambda x, y: (230, 180, 20, 255) if (x + y) % 6 < 2 and y > 11 else (55, 60, 68, 255))
save_png("src/main/resources/assets/dinocraft/textures/block/park_gate_open.png", 16, 16, lambda x, y: (60, 220, 90, 255) if y > 13 else (30, 35, 40, 80))
save_png("src/main/resources/assets/dinocraft/textures/block/dino_laser_repeller.png", 16, 16, lambda x, y: (240, 30, 30, 255) if 6 <= x <= 9 and 6 <= y <= 9 else (65, 70, 80, 255))
save_png("src/main/resources/assets/dinocraft/textures/block/containment_alarm.png", 16, 16, lambda x, y: (255, 25, 25, 255) if 4 <= x <= 11 and 4 <= y <= 11 else (45, 50, 58, 255))
save_png("src/main/resources/assets/dinocraft/textures/block/dino_feeder.png", 16, 16, lambda x, y: (190, 60, 50, 255) if 4 <= x <= 11 and 5 <= y <= 12 else (85, 92, 100, 255))
save_png("src/main/resources/assets/dinocraft/textures/item/jp_jeep_item.png", 16, 16, lambda x, y: (210, 35, 35, 255) if y in (7, 8) and 2 <= x <= 13 else ((220, 205, 165, 255) if 5 <= y <= 10 and 2 <= x <= 13 else ((30, 30, 35, 255) if y in (11, 12) and x in (3, 4, 11, 12) else (0, 0, 0, 0))))
save_png("src/main/resources/assets/dinocraft/textures/item/gyrosphere_item.png", 16, 16, lambda x, y: (150, 225, 255, 220) if (x - 7.5)**2 + (y - 7.5)**2 <= 36 else (0, 0, 0, 0))
save_png("src/main/resources/assets/dinocraft/textures/item/acu_helmet.png", 16, 16, lambda x, y: (45, 65, 110, 255) if 3 <= x <= 12 and 3 <= y <= 10 else (0, 0, 0, 0))
save_png("src/main/resources/assets/dinocraft/textures/item/acu_chestplate.png", 16, 16, lambda x, y: (45, 65, 110, 255) if 3 <= x <= 12 and 3 <= y <= 13 else (0, 0, 0, 0))
print("Wszystkie tekstury 32x32 i 16x16 wygenerowane!")
