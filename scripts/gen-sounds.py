# Generates the six game sounds (original, no third-party audio): python scripts/gen-sounds.py app/src/main/res/raw
import math, struct, sys, wave
out = sys.argv[1]
RATE = 22050

def tone(freq, ms, decay, amp=0.45, harm=0.25):
    n = int(RATE * ms / 1000)
    s = []
    for i in range(n):
        t = i / RATE
        env = math.exp(-decay * t) * min(1.0, i / (RATE * 0.003))
        v = math.sin(2 * math.pi * freq * t) + harm * math.sin(2 * math.pi * freq * 2 * t)
        s.append(amp * env * v / (1 + harm))
    return s

def mix(*parts):
    n = max(len(p) for p in parts)
    return [sum(p[i] for p in parts if i < len(p)) for i in range(n)]

def at(sig, ms):
    return [0.0] * int(RATE * ms / 1000) + sig

def fade(sig, ms=8):
    k = int(RATE * ms / 1000)
    sig = list(sig)
    for i in range(min(k, len(sig))):
        sig[-1 - i] *= i / k
    return sig

sounds = {
    "sound_tick": tone(900, 45, 90, 0.35, 0.1),
    "sound_flag_on": mix(tone(620, 90, 38), at(tone(930, 90, 38), 55)),
    "sound_flag_off": mix(tone(700, 80, 45), at(tone(480, 80, 45), 45)),
    "sound_merge": mix(tone(523, 190, 22, 0.3), tone(784, 190, 22, 0.3), at(tone(1047, 150, 28, 0.2), 40)),
    "sound_confirm": mix(*[at(tone(f, 230, 12, 0.3), i * 95) for i, f in enumerate([523, 659, 784, 1047])]),
    "sound_reject": mix(tone(170, 140, 18, 0.5, 0.6), tone(178, 140, 18, 0.5, 0.6)),
}
for name, sig in sounds.items():
    sig = fade(sig)
    peak = max(abs(x) for x in sig)
    if peak > 0.9:
        sig = [x * 0.9 / peak for x in sig]
    with wave.open(f"{out}/{name}.wav", "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, x)) * 32767)) for x in sig))
