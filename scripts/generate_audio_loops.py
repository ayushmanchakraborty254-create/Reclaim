import math
import os
import random
import struct
import wave

OUT_DIR = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")
os.makedirs(OUT_DIR, exist_ok=True)
SR = 22050

# Clean out old harsh noise tracks first
for old in ("music_ocean_waves.wav", "music_fireplace.wav", "music_rain_ambience.wav"):
    p = os.path.join(OUT_DIR, old)
    if os.path.exists(p):
        os.remove(p)

def clamp(x):
    return max(-0.90, min(0.90, x))

def add_stereo_reverb(left, right, delays_ms=(137, 211, 317), decay=0.38):
    n = len(left)
    out_l = left[:]
    out_r = right[:]
    for d_idx, d_ms in enumerate(delays_ms):
        d = int(SR * d_ms / 1000.0)
        g = decay * (0.78 ** d_idx)
        for i in range(d, n):
            out_l[i] += right[i - d] * g
            out_r[i] += left[i - d] * g
    # Normalize softly so zero clipping
    peak = max(max(abs(x) for x in out_l), max(abs(x) for x in out_r), 0.001)
    if peak > 0.85:
        s = 0.85 / peak
        out_l = [x * s for x in out_l]
        out_r = [x * s for x in out_r]
    return out_l, out_r

def save_stereo_wav(filename, left_samples, right_samples, reverb=True):
    if reverb:
        left_samples, right_samples = add_stereo_reverb(left_samples, right_samples)
    path = os.path.join(OUT_DIR, filename)
    n = len(left_samples)
    xfade = min(int(SR * 0.8), n // 5)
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
            frames += struct.pack("<hh", int(clamp(left_samples[i]) * 32767), int(clamp(right_samples[i]) * 32767))
        wf.writeframes(frames)
    print(f"Generated {filename} ({out_n/SR:.1f}s, {os.path.getsize(path)//1024} KB)")

def gen_lofi_beats():
    dur = 16.0
    n = int(SR * dur)
    chords = [
        (174.61, 220.00, 261.63, 329.63),  # Fmaj7
        (164.81, 196.00, 246.94, 293.66),  # Em7
        (146.83, 174.61, 220.00, 261.63),  # Dm7
        (130.81, 164.81, 196.00, 246.94),  # Cmaj7
    ]
    roots = [87.31, 82.41, 73.42, 65.41]
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        c = int(t / 4.0) % 4
        ct = t % 4.0
        env = math.sin((ct / 4.0) * math.pi) ** 0.55 * 0.8 + 0.2
        pl = pr = 0.0
        for k, f in enumerate(chords[c]):
            det = 0.22 if k % 2 == 0 else -0.22
            pl += math.sin(2 * math.pi * (f + det) * t) * 0.09
            pr += math.sin(2 * math.pi * (f - det) * t) * 0.09
            pl += math.sin(2 * math.pi * (f * 2.0) * t) * 0.012
            pr += math.sin(2 * math.pi * (f * 2.0) * t) * 0.012
        # Soft velvety sub bass pulse
        sub = math.sin(2 * math.pi * roots[c] * t) * 0.14 * env
        # Muted warm heartbeat kick on beats 0 & 2
        bt = t % 1.0
        kick = 0.0
        if bt < 0.24:
            kf = 82.0 * math.exp(-bt * 12.0) + 44.0
            kick = math.sin(2 * math.pi * kf * bt) * math.exp(-bt * 10.0) * 0.16
        left[i] = pl * env + sub + kick
        right[i] = pr * env + sub + kick
    save_stereo_wav("music_lofi_beats.wav", left, right)

def gen_deep_focus():
    dur = 14.0
    n = int(SR * dur)
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        b1 = 0.72 + 0.28 * math.sin(2 * math.pi * t / dur)
        b2 = 0.72 + 0.28 * math.sin(2 * math.pi * t / dur + 1.2)
        d_l = (
            math.sin(2 * math.pi * 98.00 * t) * 0.18 +
            math.sin(2 * math.pi * 146.83 * t) * 0.12 +
            math.sin(2 * math.pi * 196.00 * t + 0.2) * 0.07 +
            math.sin(2 * math.pi * 246.94 * t) * 0.04 * b2
        ) * b1
        d_r = (
            math.sin(2 * math.pi * 98.25 * t) * 0.18 +
            math.sin(2 * math.pi * 146.55 * t) * 0.12 +
            math.sin(2 * math.pi * 196.35 * t + 0.5) * 0.07 +
            math.sin(2 * math.pi * 293.66 * t) * 0.03 * b2
        ) * b1
        left[i], right[i] = d_l, d_r
    save_stereo_wav("music_deep_focus.wav", left, right)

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
    for i in range(n):
        t = i / SR
        c = int(t / 3.5) % 4
        ct = t % 3.5
        # Lush warm electric piano (Rhodes) — ZERO hiss!
        env = min(1.0, ct / 0.06) * math.exp(-ct * 0.52)
        trem = 0.88 + 0.12 * math.sin(2 * math.pi * 2.4 * t)
        keys = 0.0
        for f in chords[c]:
            keys += math.sin(2 * math.pi * f * t) * 0.085
            keys += math.sin(2 * math.pi * f * 2.0 * t) * 0.02 * math.exp(-ct * 1.4)
        bt = t % 0.875
        b_env = min(1.0, bt / 0.025) * math.exp(-bt * 2.3)
        b_note = math.sin(2 * math.pi * bass[c] * t) * 0.14 * b_env
        left[i] = keys * env * trem + b_note
        right[i] = keys * env * (1.76 - trem) + b_note
    save_stereo_wav("music_cafe_jazz.wav", left, right)

def gen_midnight_piano():
    dur = 16.0
    n = int(SR * dur)
    # Dreamy Cmaj9 / Am9 / Fmaj7 / G6 pentatonic felt-piano arpeggio
    notes = [
        261.63, 329.63, 392.00, 493.88,
        220.00, 261.63, 329.63, 392.00,
        174.61, 220.00, 261.63, 329.63,
        196.00, 246.94, 293.66, 392.00,
    ]
    left, right = [0.0] * n, [0.0] * n
    step_s = dur / len(notes)
    for k, freq in enumerate(notes):
        start_i = int(k * step_s * SR)
        length = int(min(dur - k * step_s + 2.0, 2.8) * SR)
        pan_l = 0.65 if k % 2 == 0 else 0.42
        pan_r = 0.42 if k % 2 == 0 else 0.65
        for j in range(length):
            idx = (start_i + j) % n
            jt = j / SR
            env = min(1.0, jt / 0.03) * math.exp(-jt * 1.45)
            tone = (
                math.sin(2 * math.pi * freq * jt) * 0.22 +
                math.sin(2 * math.pi * freq * 2.0 * jt) * 0.045 * math.exp(-jt * 2.5) +
                math.sin(2 * math.pi * freq * 0.5 * jt) * 0.06
            ) * env
            left[idx] += tone * pan_l
            right[idx] += tone * pan_r
    save_stereo_wav("music_midnight_piano.wav", left, right, reverb=True)

def gen_zen_bowls():
    dur = 14.0
    n = int(SR * dur)
    bowls = [(196.0, 0.0), (293.66, 3.5), (261.63, 7.0), (392.0, 10.5)]
    left, right = [0.0] * n, [0.0] * n
    for idx_b, (f, start_s) in enumerate(bowls):
        start_i = int(start_s * SR)
        length = int(6.5 * SR)
        for j in range(length):
            idx = (start_i + j) % n
            jt = j / SR
            env = min(1.0, jt / 0.18) * math.exp(-jt * 0.48)
            wob = 1.0 + 0.002 * math.sin(2 * math.pi * 1.5 * jt)
            sig = (
                math.sin(2 * math.pi * f * wob * jt) * 0.18 +
                math.sin(2 * math.pi * f * 2.71 * jt) * 0.055 * math.exp(-jt * 0.9) +
                math.sin(2 * math.pi * f * 4.98 * jt) * 0.02 * math.exp(-jt * 1.6)
            ) * env
            left[idx] += sig * (0.65 if idx_b % 2 == 0 else 0.45)
            right[idx] += sig * (0.45 if idx_b % 2 == 0 else 0.65)
    save_stereo_wav("music_zen_bowls.wav", left, right, reverb=True)

def gen_ambient_pad():
    dur = 16.0
    n = int(SR * dur)
    chords = [
        (130.81, 196.00, 246.94, 293.66),
        (146.83, 220.00, 261.63, 329.63),
    ]
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        c = 0 if t < 8.0 else 1
        local = t if t < 8.0 else t - 8.0
        env = math.sin((local / 8.0) * math.pi) ** 0.8 * 0.78 + 0.22
        l = r = 0.0
        for k, f in enumerate(chords[c]):
            l += math.sin(2 * math.pi * (f + 0.18 * (k + 1)) * t) * 0.08
            r += math.sin(2 * math.pi * (f - 0.18 * (k + 1)) * t) * 0.08
        left[i], right[i] = l * env, r * env
    save_stereo_wav("music_ambient_pad.wav", left, right, reverb=True)

def gen_calm_guitar():
    dur = 16.0
    n = int(SR * dur)
    # Warm plucked acoustic harmonics pattern
    notes = [
        164.81, 246.94, 329.63, 392.00, 329.63, 246.94, 293.66, 392.00,
        146.83, 220.00, 293.66, 369.99, 293.66, 220.00, 246.94, 329.63,
    ]
    left, right = [0.0] * n, [0.0] * n
    step_s = dur / len(notes)
    for k, freq in enumerate(notes):
        start_i = int(k * step_s * SR)
        length = int(2.2 * SR)
        for j in range(length):
            idx = (start_i + j) % n
            jt = j / SR
            env = min(1.0, jt / 0.015) * math.exp(-jt * 1.9)
            sig = (
                math.sin(2 * math.pi * freq * jt) * 0.20 +
                math.sin(2 * math.pi * freq * 2.0 * jt) * 0.07 * math.exp(-jt * 3.0) +
                math.sin(2 * math.pi * freq * 3.0 * jt) * 0.02 * math.exp(-jt * 4.0)
            ) * env
            left[idx] += sig * (0.62 if k % 2 == 0 else 0.44)
            right[idx] += sig * (0.44 if k % 2 == 0 else 0.62)
    save_stereo_wav("music_calm_guitar.wav", left, right, reverb=True)

def gen_soft_breeze():
    # Ultra-gentle low-passed warm drone (NO harsh falling-sand hiss!)
    dur = 12.0
    n = int(SR * dur)
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        swell = 0.45 + 0.55 * ((math.sin(2 * math.pi * t / dur - math.pi / 2) + 1.0) * 0.5)
        sig_l = (math.sin(2 * math.pi * 65.41 * t) * 0.14 + math.sin(2 * math.pi * 130.81 * t) * 0.07) * swell
        sig_r = (math.sin(2 * math.pi * 65.65 * t) * 0.14 + math.sin(2 * math.pi * 131.05 * t) * 0.07) * swell
        left[i], right[i] = sig_l, sig_r
    save_stereo_wav("music_soft_breeze.wav", left, right, reverb=True)

if __name__ == "__main__":
    gen_lofi_beats()
    gen_deep_focus()
    gen_cafe_jazz()
    gen_midnight_piano()
    gen_zen_bowls()
    gen_ambient_pad()
    gen_calm_guitar()
    gen_soft_breeze()
    print("ALL 8 MUSICAL TRACKS READY (ZERO HARSH NOISE!)")
