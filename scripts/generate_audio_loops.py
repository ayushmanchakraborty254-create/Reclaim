import math
import os
import random
import struct
import wave

OUT_DIR = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")
os.makedirs(OUT_DIR, exist_ok=True)
SR = 22050

def clamp(x):
    return max(-0.92, min(0.92, x))

def save_stereo_wav(filename, left_samples, right_samples):
    path = os.path.join(OUT_DIR, filename)
    n = len(left_samples)
    # Crossfade last 0.6s into first 0.6s for seamless looping
    xfade = min(int(SR * 0.6), n // 6)
    for i in range(xfade):
        w = i / xfade
        left_samples[i] = left_samples[i] * w + left_samples[n - xfade + i] * (1.0 - w)
        right_samples[i] = right_samples[i] * w + right_samples[n - xfade + i] * (1.0 - w)
    out_n = n - xfade
    with wave.open(path, "wb") as wf:
        wf.setnchannels(2)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        frames = bytearray()
        for i in range(out_n):
            l = int(clamp(left_samples[i]) * 32767)
            r = int(clamp(right_samples[i]) * 32767)
            frames += struct.pack("<hh", l, r)
        wf.writeframes(frames)
    size_kb = os.path.getsize(path) // 1024
    print(f"Generated {filename} ({out_n/SR:.1f}s, {size_kb} KB)")

def gen_lofi_beats():
    dur = 16.0  # 4 chords x 4s each
    n = int(SR * dur)
    chords = [
        (174.61, 220.00, 261.63, 329.63),  # Fmaj7
        (164.81, 196.00, 246.94, 293.66),  # Em7
        (146.83, 174.61, 220.00, 261.63),  # Dm7
        (130.81, 164.81, 196.00, 246.94),  # Cmaj7
    ]
    left, right = [0.0] * n, [0.0] * n
    lp_l = lp_r = brown = 0.0
    pop = 0.0
    rng = random.Random(11)
    for i in range(n):
        t = i / SR
        c_idx = int(t / 4.0) % 4
        c_pos = (t % 4.0) / 4.0
        env = math.sin(c_pos * math.pi) ** 0.65 * 0.8 + 0.2
        pad_l = pad_r = 0.0
        for k, f in enumerate(chords[c_idx]):
            detune = 0.25 if k % 2 == 0 else -0.25
            pad_l += math.sin(2 * math.pi * (f + detune) * t) * 0.08
            pad_r += math.sin(2 * math.pi * (f - detune) * t) * 0.08
            pad_l += math.sin(2 * math.pi * (f * 2.0) * t) * 0.015
            pad_r += math.sin(2 * math.pi * (f * 2.0) * t) * 0.015
        # Soft lo-fi kick on beats 0 and 2 (BPM 60)
        beat_t = t % 1.0
        kick = 0.0
        if beat_t < 0.22:
            kf = 95.0 * math.exp(-beat_t * 14.0) + 42.0
            kick = math.sin(2 * math.pi * kf * beat_t) * math.exp(-beat_t * 11.0) * 0.20
        # Gentle brushed snare on odd seconds
        snare = 0.0
        if int(t) % 2 == 1 and beat_t < 0.14:
            snare = rng.uniform(-1, 1) * math.exp(-beat_t * 28.0) * 0.055
        # Warm vinyl dust
        w = rng.uniform(-1, 1)
        brown = (brown + 0.02 * w) / 1.02
        if rng.random() < 0.00055:
            pop = rng.uniform(0.05, 0.14)
        pop *= 0.90
        raw_l = pad_l * env + kick + snare + brown * 0.22 + pop * w
        raw_r = pad_r * env + kick + snare * 0.9 + brown * 0.22 + pop * rng.uniform(-1, 1)
        # Gentle warm low-pass
        lp_l = lp_l * 0.72 + raw_l * 0.28
        lp_r = lp_r * 0.72 + raw_r * 0.28
        left[i], right[i] = lp_l, lp_r
    save_stereo_wav("music_lofi_beats.wav", left, right)

def gen_cafe_jazz():
    dur = 14.0
    n = int(SR * dur)
    chords = [
        (196.00, 246.94, 293.66, 369.99),  # Gmaj7
        (164.81, 196.00, 246.94, 329.63),  # Em9
        (174.61, 207.65, 261.63, 311.13),  # Fm7
        (130.81, 164.81, 196.00, 246.94),  # Cmaj7
    ]
    bass = [98.00, 82.41, 87.31, 65.41]
    left, right = [0.0] * n, [0.0] * n
    b_l = b_r = lp_l = lp_r = 0.0
    rng = random.Random(22)
    for i in range(n):
        t = i / SR
        c_idx = int(t / 3.5) % 4
        c_t = t % 3.5
        # Soft Rhodes attack/decay
        env = min(1.0, c_t / 0.08) * math.exp(-c_t * 0.55)
        keys = 0.0
        for f in chords[c_idx]:
            keys += math.sin(2 * math.pi * f * t) * 0.075
            keys += math.sin(2 * math.pi * f * 2.0 * t) * 0.018 * math.exp(-c_t * 1.4)
        # Warm walking upright bass hint
        bt = t % 0.875
        b_env = min(1.0, bt / 0.03) * math.exp(-bt * 2.6)
        b_note = math.sin(2 * math.pi * bass[c_idx] * t) * 0.14 * b_env
        # Cozy room murmur
        w1, w2 = rng.uniform(-1, 1), rng.uniform(-1, 1)
        b_l = b_l * 0.96 + w1 * 0.04
        b_r = b_r * 0.96 + w2 * 0.04
        raw_l = keys * env + b_note + b_l * 0.32
        raw_r = keys * env * 0.92 + b_note + b_r * 0.32
        lp_l = lp_l * 0.70 + raw_l * 0.30
        lp_r = lp_r * 0.70 + raw_r * 0.30
        left[i], right[i] = lp_l, lp_r
    save_stereo_wav("music_cafe_jazz.wav", left, right)

def gen_deep_focus():
    dur = 12.0
    n = int(SR * dur)
    left, right = [0.0] * n, [0.0] * n
    brown = 0.0
    rng = random.Random(33)
    for i in range(n):
        t = i / SR
        breath = 0.72 + 0.28 * math.sin(2 * math.pi * t / dur)
        d1 = math.sin(2 * math.pi * 98.0 * t) * 0.18
        d2 = math.sin(2 * math.pi * 146.83 * t) * 0.12
        d3 = math.sin(2 * math.pi * 196.0 * t + 0.3) * 0.06
        d4 = math.sin(2 * math.pi * 246.94 * t) * 0.035 * (0.5 + 0.5 * math.sin(2 * math.pi * t / 6.0))
        brown = (brown + 0.015 * rng.uniform(-1, 1)) / 1.015
        left[i] = (d1 + d2 + d3 + d4) * breath + brown * 0.65
        right[i] = (d1 + d2 * 0.96 + d3 * 1.04 + d4) * breath + brown * 0.65
    save_stereo_wav("music_deep_focus.wav", left, right)

def gen_rain():
    dur = 10.0
    n = int(SR * dur)
    left, right = [0.0] * n, [0.0] * n
    b_l = b_r = drop_l = drop_r = 0.0
    rng = random.Random(44)
    for i in range(n):
        t = i / SR
        w1, w2 = rng.uniform(-1, 1), rng.uniform(-1, 1)
        b_l = b_l * 0.90 + w1 * 0.10
        b_r = b_r * 0.90 + w2 * 0.10
        swell = 0.58 + 0.18 * math.sin(2 * math.pi * t / dur)
        if rng.random() < 0.0028:
            drop_l = rng.uniform(0.08, 0.22)
        if rng.random() < 0.0028:
            drop_r = rng.uniform(0.08, 0.22)
        drop_l *= 0.86
        drop_r *= 0.86
        left[i] = (b_l * 0.42 + w1 * 0.09) * swell + drop_l * w1 * 0.45
        right[i] = (b_r * 0.42 + w2 * 0.09) * swell + drop_r * w2 * 0.45
    save_stereo_wav("music_rain_ambience.wav", left, right)

def gen_ocean():
    dur = 12.0
    n = int(SR * dur)
    left, right = [0.0] * n, [0.0] * n
    bl = br = 0.0
    rng = random.Random(55)
    for i in range(n):
        t = i / SR
        wave_l = 0.20 + 0.72 * ((math.sin(2 * math.pi * t / dur - math.pi / 2) + 1.0) * 0.5)
        wave_r = 0.20 + 0.72 * ((math.sin(2 * math.pi * (t - 0.35) / dur - math.pi / 2) + 1.0) * 0.5)
        w1, w2 = rng.uniform(-1, 1), rng.uniform(-1, 1)
        bl = (bl + 0.03 * w1) / 1.03
        br = (br + 0.03 * w2) / 1.03
        left[i] = (bl * 2.2 + w1 * 0.04) * wave_l
        right[i] = (br * 2.2 + w2 * 0.04) * wave_r
    save_stereo_wav("music_ocean_waves.wav", left, right)

def gen_fireplace():
    dur = 10.0
    n = int(SR * dur)
    left, right = [0.0] * n, [0.0] * n
    bl = br = crackle_l = crackle_r = 0.0
    rng = random.Random(66)
    for i in range(n):
        w1, w2 = rng.uniform(-1, 1), rng.uniform(-1, 1)
        bl = (bl + 0.018 * w1) / 1.018
        br = (br + 0.018 * w2) / 1.018
        if rng.random() < 0.0022:
            crackle_l = rng.uniform(0.25, 0.55)
        if rng.random() < 0.0022:
            crackle_r = rng.uniform(0.25, 0.55)
        crackle_l *= 0.85
        crackle_r *= 0.85
        left[i] = bl * 1.9 + crackle_l * w1 * 0.55
        right[i] = br * 1.9 + crackle_r * w2 * 0.55
    save_stereo_wav("music_fireplace.wav", left, right)

if __name__ == "__main__":
    gen_lofi_beats()
    gen_cafe_jazz()
    gen_deep_focus()
    gen_rain()
    gen_ocean()
    gen_fireplace()
    print("ALL AUDIO LOOPS READY")
