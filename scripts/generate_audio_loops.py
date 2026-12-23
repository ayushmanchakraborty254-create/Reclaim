import math
import os
import struct
import wave

OUT_DIR = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")
os.makedirs(OUT_DIR, exist_ok=True)
SR = 22050

def clamp(x):
    return max(-0.85, min(0.85, x))

def add_stereo_reverb(left, right, delays_ms=(173, 277, 419), decay=0.40):
    n = len(left)
    out_l = left[:]
    out_r = right[:]
    for d_idx, d_ms in enumerate(delays_ms):
        d = int(SR * d_ms / 1000.0)
        g = decay * (0.76 ** d_idx)
        for i in range(d, n):
            out_l[i] += right[i - d] * g
            out_r[i] += left[i - d] * g
    peak = max(max(abs(x) for x in out_l), max(abs(x) for x in out_r), 0.001)
    if peak > 0.78:
        s = 0.78 / peak
        out_l = [x * s for x in out_l]
        out_r = [x * s for x in out_r]
    return out_l, out_r

def save_stereo_wav(filename, left_samples, right_samples):
    left_samples, right_samples = add_stereo_reverb(left_samples, right_samples)
    path = os.path.join(OUT_DIR, filename)
    n = len(left_samples)
    xfade = min(int(SR * 1.2), n // 5)
    for i in range(xfade):
        w = 0.5 - 0.5 * math.cos(math.pi * i / xfade)  # smooth cosine crossfade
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
    print(f"Soothing WAV ready: {filename} ({out_n/SR:.1f}s, {os.path.getsize(path)//1024} KB)")

def gen_lofi_beats():
    # Pure soothing Rhodes chords (zero sub-bass kick vibration, zero crackle!)
    dur = 16.0
    n = int(SR * dur)
    chords = [
        (261.63, 329.63, 392.00, 493.88),  # Cmaj7
        (220.00, 261.63, 329.63, 392.00),  # Am7
        (174.61, 220.00, 261.63, 329.63),  # Fmaj7
        (196.00, 246.94, 293.66, 392.00),  # G6
    ]
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        c = int(t / 4.0) % 4
        ct = t % 4.0
        env = math.sin((ct / 4.0) * math.pi) ** 0.7 * 0.85 + 0.15
        sig = 0.0
        for f in chords[c]:
            sig += math.sin(2 * math.pi * f * t) * 0.09
            sig += math.sin(2 * math.pi * (f * 2.0) * t) * 0.012
        left[i] = sig * env
        right[i] = sig * env * 0.96
    save_stereo_wav("music_lofi_beats.wav", left, right)

def gen_deep_focus():
    # Velvet mid-register ambient fifths pad (no 65Hz/98Hz phone-speaker rattle!)
    dur = 16.0
    n = int(SR * dur)
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        swell = 0.65 + 0.35 * (0.5 + 0.5 * math.sin(2 * math.pi * t / dur - math.pi / 2))
        s = (
            math.sin(2 * math.pi * 196.00 * t) * 0.14 +
            math.sin(2 * math.pi * 293.66 * t) * 0.10 +
            math.sin(2 * math.pi * 392.00 * t) * 0.06 +
            math.sin(2 * math.pi * 493.88 * t) * 0.03
        ) * swell
        left[i] = s
        right[i] = s * 0.97
    save_stereo_wav("music_deep_focus.wav", left, right)

def gen_cafe_jazz():
    # Smooth warm electric piano voicings (no buzzing bass vibration!)
    dur = 16.0
    n = int(SR * dur)
    chords = [
        (293.66, 349.23, 440.00, 523.25),  # Dm7
        (196.00, 293.66, 349.23, 440.00),  # G9
        (261.63, 329.63, 392.00, 493.88),  # Cmaj7
        (220.00, 261.63, 329.63, 392.00),  # Am7
    ]
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        c = int(t / 4.0) % 4
        ct = t % 4.0
        env = min(1.0, ct / 0.12) * math.exp(-ct * 0.42)
        sig = 0.0
        for f in chords[c]:
            sig += math.sin(2 * math.pi * f * t) * 0.085
            sig += math.sin(2 * math.pi * (f * 2.0) * t) * 0.015 * math.exp(-ct * 1.4)
        left[i] = sig * env
        right[i] = sig * env * 0.94
    save_stereo_wav("music_cafe_jazz.wav", left, right)

def gen_midnight_piano():
    # Soft felt-piano pentatonic arpeggio with airy stereo echo
    dur = 16.0
    n = int(SR * dur)
    notes = [
        261.63, 329.63, 392.00, 523.25,
        293.66, 349.23, 440.00, 523.25,
        220.00, 261.63, 329.63, 440.00,
        246.94, 293.66, 392.00, 493.88,
    ]
    left, right = [0.0] * n, [0.0] * n
    step_s = dur / len(notes)
    for k, freq in enumerate(notes):
        start_i = int(k * step_s * SR)
        length = int(2.6 * SR)
        pl = 0.65 if k % 2 == 0 else 0.45
        pr = 0.45 if k % 2 == 0 else 0.65
        for j in range(length):
            idx = (start_i + j) % n
            jt = j / SR
            env = min(1.0, jt / 0.05) * math.exp(-jt * 1.35)
            tone = (
                math.sin(2 * math.pi * freq * jt) * 0.22 +
                math.sin(2 * math.pi * freq * 2.0 * jt) * 0.03 * math.exp(-jt * 2.5)
            ) * env
            left[idx] += tone * pl
            right[idx] += tone * pr
    save_stereo_wav("music_midnight_piano.wav", left, right)

def gen_zen_bowls():
    # Pure calm harmonic bell bowls (no gritty inharmonic wobble)
    dur = 16.0
    n = int(SR * dur)
    bowls = [(261.63, 0.0), (392.00, 4.0), (329.63, 8.0), (440.00, 12.0)]
    left, right = [0.0] * n, [0.0] * n
    for bi, (f, start_s) in enumerate(bowls):
        start_i = int(start_s * SR)
        length = int(6.0 * SR)
        for j in range(length):
            idx = (start_i + j) % n
            jt = j / SR
            env = min(1.0, jt / 0.28) * math.exp(-jt * 0.52)
            sig = (
                math.sin(2 * math.pi * f * jt) * 0.18 +
                math.sin(2 * math.pi * f * 2.0 * jt) * 0.04 * math.exp(-jt * 1.1)
            ) * env
            left[idx] += sig * (0.65 if bi % 2 == 0 else 0.48)
            right[idx] += sig * (0.48 if bi % 2 == 0 else 0.65)
    save_stereo_wav("music_zen_bowls.wav", left, right)

def gen_ambient_pad():
    # Warm floating ethereal pad (zero wobble/vibration!)
    dur = 16.0
    n = int(SR * dur)
    chords = [
        (220.00, 261.63, 329.63, 392.00),
        (196.00, 246.94, 293.66, 392.00),
    ]
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        c = 0 if t < 8.0 else 1
        local = t if t < 8.0 else t - 8.0
        env = math.sin((local / 8.0) * math.pi) ** 0.85 * 0.82 + 0.18
        sig = sum(math.sin(2 * math.pi * f * t) * 0.085 for f in chords[c])
        left[i] = sig * env
        right[i] = sig * env * 0.96
    save_stereo_wav("music_ambient_pad.wav", left, right)

def gen_calm_guitar():
    # Soft gentle plucked melody (warm nylon-like decay)
    dur = 16.0
    n = int(SR * dur)
    notes = [
        261.63, 329.63, 392.00, 440.00, 392.00, 329.63, 293.66, 392.00,
        246.94, 293.66, 392.00, 493.88, 392.00, 293.66, 261.63, 329.63,
    ]
    left, right = [0.0] * n, [0.0] * n
    step_s = dur / len(notes)
    for k, freq in enumerate(notes):
        start_i = int(k * step_s * SR)
        length = int(2.2 * SR)
        for j in range(length):
            idx = (start_i + j) % n
            jt = j / SR
            env = min(1.0, jt / 0.025) * math.exp(-jt * 1.8)
            sig = (
                math.sin(2 * math.pi * freq * jt) * 0.20 +
                math.sin(2 * math.pi * freq * 2.0 * jt) * 0.035 * math.exp(-jt * 3.0)
            ) * env
            left[idx] += sig * (0.62 if k % 2 == 0 else 0.45)
            right[idx] += sig * (0.45 if k % 2 == 0 else 0.62)
    save_stereo_wav("music_calm_guitar.wav", left, right)

def gen_soft_breeze():
    # Replaced low 65Hz rattle with warm serene 220Hz/330Hz harmonic calm breath!
    dur = 16.0
    n = int(SR * dur)
    left, right = [0.0] * n, [0.0] * n
    for i in range(n):
        t = i / SR
        swell = 0.50 + 0.50 * (0.5 + 0.5 * math.sin(2 * math.pi * t / dur - math.pi / 2))
        sig = (
            math.sin(2 * math.pi * 220.00 * t) * 0.14 +
            math.sin(2 * math.pi * 329.63 * t) * 0.09 +
            math.sin(2 * math.pi * 440.00 * t) * 0.04
        ) * swell
        left[i] = sig
        right[i] = sig * 0.96
    save_stereo_wav("music_soft_breeze.wav", left, right)

if __name__ == "__main__":
    gen_lofi_beats()
    gen_deep_focus()
    gen_cafe_jazz()
    gen_midnight_piano()
    gen_zen_bowls()
    gen_ambient_pad()
    gen_calm_guitar()
    gen_soft_breeze()
    print("ALL 8 SOOTHING ZERO-VIBRATION TRACKS READY!")
