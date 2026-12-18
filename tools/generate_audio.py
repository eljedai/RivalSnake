#!/usr/bin/env python3

import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
RAW = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")
os.makedirs(RAW, exist_ok=True)

def write_wav(path, stereo, sr=SR):
    stereo = np.clip(stereo, -1.0, 1.0)
    data = (stereo * 32767.0).astype(np.int16)
    with wave.open(path, "wb") as w:
        w.setnchannels(2 if data.ndim == 2 else 1)
        w.setsampwidth(2)
        w.setframerate(sr)
        w.writeframes(data.tobytes())

def encode(name, stereo, sr=SR, bitrate="112k"):
    with tempfile.TemporaryDirectory() as tmp:
        wav_path = os.path.join(tmp, name + ".wav")
        ogg_path = os.path.join(RAW, name + ".ogg")
        write_wav(wav_path, stereo, sr)
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-i", wav_path,
             "-c:a", "libvorbis", "-b:a", bitrate, "-ar", str(sr), ogg_path],
            check=True,
        )
        print("audio:", name, round(os.path.getsize(ogg_path) / 1024), "KB")

def t(duration, sr=SR):
    return np.arange(int(duration * sr)) / sr

def lowpass(x, cutoff, sr=SR):
    if x.ndim == 2:
        return np.stack([lowpass(x[:, c], cutoff, sr) for c in range(x.shape[1])], axis=1)
    alpha = np.exp(-2 * np.pi * cutoff / sr)
    y = np.empty_like(x)
    acc = 0.0
    for i in range(len(x)):
        acc = (1 - alpha) * x[i] + alpha * acc
        y[i] = acc
    return y

def highpass(x, cutoff, sr=SR):
    return x - lowpass(x, cutoff, sr)

def normalize(x, peak=0.85):
    m = np.max(np.abs(x)) or 1.0
    return x / m * peak

def stereo(mono, pan=0.0):
    l = np.sqrt((1 - pan) / 2)
    r = np.sqrt((1 + pan) / 2)
    return np.stack([mono * l, mono * r], axis=1)

def add_at(mix, clip, start_sec, gain=1.0):
    if clip.ndim == 1 and mix.ndim == 2:
        clip = np.stack([clip * 0.7071, clip * 0.7071], axis=1)
    i = int(round(start_sec * SR))
    if i >= len(mix):
        return
    j = min(len(mix), i + len(clip))
    if j > i:
        mix[i:j] += clip[: j - i] * gain

def reverb(stereo_in, seconds=2.2, wet=0.24, seed=1, sr=SR):
    r = np.random.default_rng(seed)
    n = int(seconds * sr)
    out = stereo_in.copy()
    for ch in range(2):
        ir = r.normal(0, 1, n) * np.exp(-np.linspace(0, 6.5, n))
        ir = lowpass(ir, 3800, sr)
        ir[: int(0.025 * sr)] *= np.linspace(0, 1, int(0.025 * sr))
        ir /= np.sqrt(np.sum(ir ** 2)) + 1e-9
        size = 1 << int(np.ceil(np.log2(len(stereo_in) + n)))
        conv = np.fft.irfft(np.fft.rfft(stereo_in[:, ch], size) * np.fft.rfft(ir, size), size)[: len(stereo_in)]
        out[:, ch] += conv * wet
    return out

def note(name):
    names = {"C": 0, "C#": 1, "D": 2, "D#": 3, "E": 4, "F": 5, "F#": 6, "G": 7, "G#": 8, "A": 9, "A#": 10, "B": 11}
    pitch, octave = name[:-1], int(name[-1])
    midi = 12 * (octave + 1) + names[pitch]
    return 440.0 * 2 ** ((midi - 69) / 12)

def epiano(freq, dur, vel=1.0, sr=SR):
    tt = t(dur, sr)
    idx = 1.7 * vel * np.exp(-tt * 5.5) + 0.15
    mod = np.sin(2 * np.pi * freq * 2.0 * tt) * idx
    body = np.sin(2 * np.pi * freq * tt + mod)
    tine = 0.22 * vel * np.sin(2 * np.pi * freq * 4.0 * tt + 0.4) * np.exp(-tt * 16)
    env = (1 - np.exp(-tt * 140)) * np.exp(-tt * 2.1)
    return (body + tine) * env * vel

def bell(freq, dur, vel=1.0, sr=SR):
    tt = t(dur, sr)
    a = np.sin(2 * np.pi * freq * tt) * np.exp(-tt * 3.2)
    b = 0.35 * np.sin(2 * np.pi * freq * 2.76 * tt) * np.exp(-tt * 6.5)
    c = 0.16 * np.sin(2 * np.pi * freq * 5.4 * tt) * np.exp(-tt * 11)
    env = (1 - np.exp(-tt * 300)) * vel
    return (a + b + c) * env

def warm_bass(freq, dur, sr=SR):
    tt = t(dur, sr)
    env = (1 - np.exp(-tt * 55)) * (0.72 + 0.28 * np.exp(-tt * 2.4))
    env *= np.minimum(1, (dur - tt) / 0.08)
    body = np.sin(2 * np.pi * freq * tt + 0.6 * np.sin(2 * np.pi * freq * 2 * tt) * np.exp(-tt * 4))
    sub = 0.35 * np.sin(2 * np.pi * freq * 0.5 * tt)
    return (lowpass(body, 420) + sub) * env

def pad_tone(freq, dur, detune=0.004, sr=SR):
    tt = np.arange(int(dur * sr)) / sr
    l = np.sin(2 * np.pi * freq * (1 - detune) * tt) + 0.25 * np.sin(2 * np.pi * freq * 2 * (1 - detune) * tt + 0.4)
    r = np.sin(2 * np.pi * freq * (1 + detune) * tt + 0.7) + 0.25 * np.sin(2 * np.pi * freq * 2 * (1 + detune) * tt)
    lfo = 0.82 + 0.18 * np.sin(2 * np.pi * 0.09 * tt + 0.3)
    fade = np.minimum(1, tt / 1.4) * np.minimum(1, (dur - tt) / 1.8)
    return np.stack([l * lfo * fade, r * lfo * fade], axis=1)

def soft_kick(dur=0.44, pitch=58.0, sr=SR):
    tt = t(dur, sr)
    f = pitch * (1 + 1.4 * np.exp(-26 * tt))
    phase = 2 * np.pi * np.cumsum(f) / sr
    body = np.sin(phase) * np.exp(-11 * tt)
    click = lowpass(np.random.default_rng(3).normal(0, 1, len(tt)), 1300) * np.exp(-95 * tt) * 0.10
    return body + click

def rim_click(dur=0.085, pitch=1650.0, sr=SR):
    tt = t(dur, sr)
    rng = np.random.default_rng(7)
    tone = np.sin(2 * np.pi * pitch * tt) * np.exp(-85 * tt)
    wood = np.sin(2 * np.pi * pitch * 0.62 * tt) * np.exp(-55 * tt) * 0.6
    noise = highpass(rng.normal(0, 1, len(tt)), 2800) * np.exp(-150 * tt) * 0.35
    return tone + wood + noise

def soft_snare(dur=0.24, sr=SR):
    tt = t(dur, sr)
    rng = np.random.default_rng(11)
    noise = lowpass(highpass(rng.normal(0, 1, len(tt)), 900), 4200) * np.exp(-24 * tt)
    body = np.sin(2 * np.pi * 185 * tt) * np.exp(-34 * tt) * 0.35
    env = np.minimum(1, tt / 0.004)
    return (noise * 0.7 + body) * env

def hat(dur=0.055, open_hat=False, seed=5, sr=SR):
    rng = np.random.default_rng(seed)
    tt = t(dur, sr)
    noise = highpass(rng.normal(0, 1, len(tt)), 6500)
    env = np.exp(-(22 if not open_hat else 12) * tt) * np.minimum(1, tt / 0.0015)
    return lowpass(noise * env, 12000)

def shaker(dur=0.085, seed=9, sr=SR):
    rng = np.random.default_rng(seed)
    tt = t(dur, sr)
    noise = lowpass(highpass(rng.normal(0, 1, len(tt)), 4500), 9000)
    env = np.exp(-np.linspace(0, 8, len(tt))) * np.minimum(1, tt / 0.006)
    return noise * env

def crackle_bed(total, seed=21, level=0.025, sr=SR):
    r = np.random.default_rng(seed)
    n = int(total * sr)
    mix = np.zeros(n)
    count = int(total * 9)
    for _ in range(count):
        pos = r.integers(0, max(1, n - 400))
        amp = r.uniform(0.2, 1.0) * level * r.choice([1, 1, 1, -1])
        width = r.integers(30, 180)
        burst = r.normal(0, 1, width) * np.exp(-np.linspace(0, 6, width)) * amp
        mix[pos:pos + width] += burst
    hiss = lowpass(r.normal(0, 1, n), 3200) * 0.010 * level / 0.025
    l = mix + hiss
    rr = np.roll(mix, 37) + np.roll(hiss, 13)
    return np.stack([l, rr], axis=1)

def swing_beat(beat_pos, swing=0.06):
    frac = beat_pos % 1.0
    return beat_pos + (swing if abs(frac - 0.5) < 0.01 else 0.0)

def make_chill(spec):
    bpm = spec["bpm"]
    beat = 60.0 / bpm
    bars = spec["bars"]
    total = beat * 4 * bars
    rng = np.random.default_rng(spec["seed"])
    mix = np.zeros((int(total * SR), 2))
    swing = spec.get("swing", 0.055)
    drums = spec["drums"]

    kick = soft_kick()
    snare = soft_snare()
    rim = rim_click()
    for b in range(bars):
        base = b * 4 * beat
        for pos in spec["kicks"]:
            add_at(mix, stereo(kick, 0.0), base + (pos + (swing if pos % 1 else 0)) * beat, gain=0.36 * drums)
        for pos in spec["snares"]:
            add_at(mix, stereo(snare, 0.08), base + (pos + (swing if pos % 1 else 0)) * beat, gain=0.16 * drums)
        for pos in spec["rims"]:
            add_at(mix, stereo(rim, -0.18), base + (pos + (swing if abs(pos - round(pos)) > 0.01 else 0)) * beat, gain=0.11 * drums)
        for step in range(8):
            pos = step * 0.5
            if step % 2 == 1:
                pos += swing
            g = (0.045 if step % 2 == 0 else 0.060) * drums
            if spec.get("open_hat") and step == 7 and b % 2 == 1:
                add_at(mix, stereo(hat(0.22, open_hat=True, seed=3 + b), 0.25), base + pos * beat, gain=g * 0.9)
            else:
                add_at(mix, stereo(hat(seed=5 + step), 0.28 if step % 2 else -0.18), base + pos * beat, gain=g)
        if spec.get("shaker"):
            for step in range(16):
                pos = step * 0.25
                if step % 2 == 1:
                    pos += swing
                g = 0.028 if step % 4 else 0.038
                add_at(mix, stereo(shaker(seed=30 + step), -0.32 if step % 2 else 0.32), base + pos * beat, gain=g * drums)

    for b, chord in enumerate(spec["chords"]):
        base = b * 4 * beat
        root, voicing = chord
        pad_len = 4 * beat + 0.4
        for name in voicing:
            add_at(mix, pad_tone(note(name), pad_len, detune=0.0035), base, gain=spec.get("pad", 0.065))
        add_at(mix, warm_bass(note(root), 4 * beat * 0.96), base, gain=0.46)
        if b % 2 == 1:
            add_at(mix, warm_bass(note(root) * 1.5, 1.5 * beat), base + 2.5 * beat, gain=0.22)
        pattern = spec["comp_pattern"][b % len(spec["comp_pattern"])]
        for idx, beat_pos in enumerate(pattern):
            dur = 2.7 if idx == 0 else 1.9
            for j, name in enumerate(voicing):
                vel = (1.0 if j < 2 else 0.82) * (0.92 + 0.08 * rng.random())
                pan = -0.22 + 0.15 * j
                clip = stereo(epiano(note(name), dur, vel=vel), pan)
                start = base + (beat_pos + (0.04 * (idx % 2))) * beat
                add_at(mix, clip, start, gain=0.115)

    melody = spec["melody"]
    for idx, (beat_pos, name, vel) in enumerate(melody):
        dur = min(3.2, beat * 4)
        clip = stereo(bell(note(name), dur, vel=vel), rng.uniform(-0.45, 0.45))
        add_at(mix, clip, beat_pos * beat, gain=spec.get("bell", 0.115))
        if idx % 3 == 0:
            add_at(mix, clip, beat_pos * beat + 0.75 * beat, gain=spec.get("bell", 0.115) * 0.28)

    if spec.get("plucks"):
        for idx, (beat_pos, name) in enumerate(spec["plucks"]):
            dur = 1.2
            tt = t(dur)
            f = note(name)
            tone = (np.sin(2 * np.pi * f * tt) + 0.25 * np.sin(2 * np.pi * 2 * f * tt)) * np.exp(-tt * 5.5) * (1 - np.exp(-tt * 150))
            add_at(mix, stereo(tone, 0.35 if idx % 2 else -0.35), beat_pos * beat, gain=0.075)

    mix += crackle_bed(total, seed=spec["seed"] + 5, level=spec.get("crackle", 0.022))[: len(mix)]
    mix = reverb(mix, seconds=spec.get("reverb", 2.4), wet=spec.get("wet", 0.24), seed=spec["seed"] + 11)
    mix = highpass(mix, 32)
    fade = int(0.03 * SR)
    mix[:fade] *= np.linspace(0, 1, fade)[:, None]
    mix[-fade:] *= np.linspace(1, 0, fade)[:, None]
    return normalize(mix, 0.76)

CHILL_TRACKS = {
    "music_chill_1": {
        "bpm": 76, "bars": 8, "seed": 101, "swing": 0.06, "drums": 0.92, "pad": 0.07, "bell": 0.105, "wet": 0.24,
        "chords": [
            ("A2", ["E3", "G3", "B3", "C4"]), ("F2", ["E3", "A3", "C4", "G4"]),
            ("C2", ["E3", "G3", "B3", "D4"]), ("G2", ["D3", "E3", "B3", "E4"]),
            ("A2", ["E3", "G3", "B3", "C4"]), ("F2", ["E3", "A3", "C4", "G4"]),
            ("D2", ["F3", "A3", "C4", "E4"]), ("E2", ["G3", "B3", "D4", "F#4"]),
        ],
        "comp_pattern": [[0.0, 1.75, 2.5], [0.5, 2.0, 3.0], [0.0, 1.5, 2.75]],
        "kicks": [0.0, 2.5], "snares": [1.0, 3.0], "rims": [1.75, 3.5], "shaker": True, "open_hat": True,
        "melody": [(0.5, "E5", 0.9), (1.75, "D5", 0.7), (2.5, "B4", 0.8), (3.75, "C5", 0.65),
                   (5.25, "A4", 0.8), (6.5, "C5", 0.7), (7.5, "E5", 0.8), (9.0, "D5", 0.7),
                   (10.5, "B4", 0.85), (12.0, "G4", 0.7), (13.5, "A4", 0.75), (15.0, "E5", 0.7),
                   (17.5, "C5", 0.8), (19.0, "B4", 0.7), (20.5, "G4", 0.85), (22.0, "E4", 0.7),
                   (24.0, "A4", 0.75), (25.5, "C5", 0.7), (27.0, "E5", 0.8), (28.5, "D5", 0.7), (30.0, "B4", 0.65)],
    },
    "music_chill_2": {
        "bpm": 70, "bars": 8, "seed": 202, "swing": 0.07, "drums": 0.86, "pad": 0.075, "bell": 0.12, "wet": 0.26, "crackle": 0.026,
        "chords": [
            ("D2", ["F3", "A3", "C4", "E4"]), ("G2", ["F3", "B3", "E4", "A4"]),
            ("C2", ["E3", "G3", "B3", "D4"]), ("A2", ["G3", "B3", "C4", "E4"]),
            ("D2", ["F3", "A3", "C4", "E4"]), ("G2", ["F3", "B3", "E4", "A4"]),
            ("C2", ["E3", "G3", "B3", "D4"]), ("A2", ["E3", "G3", "B3", "D4"]),
        ],
        "comp_pattern": [[0.0, 1.5, 2.75], [0.5, 1.75, 3.0], [0.0, 2.0, 3.25]],
        "kicks": [0.0, 2.25], "snares": [1.0, 3.0], "rims": [1.5, 2.75, 3.5], "shaker": True, "open_hat": False,
        "plucks": [(1.25, "E5"), (3.25, "B4"), (5.25, "A4"), (7.25, "E5"), (9.25, "D5"), (11.25, "A4"), (13.25, "G4"), (15.25, "D5"),
                   (17.25, "E5"), (19.25, "B4"), (21.25, "A4"), (23.25, "E5"), (25.25, "D5"), (27.25, "C5"), (29.25, "A4")],
        "melody": [(1.0, "D5", 0.85), (2.75, "E5", 0.7), (4.25, "F5", 0.8), (6.0, "A5", 0.68),
                   (8.5, "G5", 0.75), (10.25, "E5", 0.7), (12.0, "D5", 0.8), (14.5, "C5", 0.65),
                   (16.5, "A4", 0.8), (18.25, "C5", 0.7), (20.0, "E5", 0.8), (22.25, "D5", 0.7),
                   (24.0, "C5", 0.75), (26.25, "A4", 0.7), (28.0, "G4", 0.65), (30.0, "A4", 0.7)],
    },
    "music_chill_3": {
        "bpm": 82, "bars": 8, "seed": 303, "swing": 0.055, "drums": 0.95, "pad": 0.06, "bell": 0.095, "wet": 0.22, "crackle": 0.02, "open_hat": True,
        "chords": [
            ("F2", ["A3", "C4", "E4", "G4"]), ("E2", ["G3", "B3", "D4", "E4"]),
            ("D2", ["F3", "A3", "C4", "E4"]), ("C2", ["E3", "G3", "B3", "D4"]),
            ("F2", ["A3", "C4", "E4", "G4"]), ("E2", ["G3", "B3", "D4", "F#4"]),
            ("D2", ["F3", "A3", "C4", "E4"]), ("G2", ["D3", "F3", "B3", "E4"]),
        ],
        "comp_pattern": [[0.0, 1.75], [0.0, 2.0, 3.0], [0.5, 1.5, 2.75]],
        "kicks": [0.0, 2.0, 2.75], "snares": [1.0, 3.0], "rims": [1.75, 3.5], "shaker": True,
        "plucks": [(0.75, "C5"), (2.5, "A4"), (4.25, "G4"), (6.25, "B4"), (8.0, "E5"), (9.75, "C5"), (11.5, "A4"), (13.75, "F4"),
                   (16.0, "G4"), (17.75, "C5"), (19.5, "A4"), (21.25, "E5"), (24.0, "F4"), (25.75, "A4"), (27.5, "B4"), (29.25, "D5")],
        "melody": [(2.0, "E5", 0.8), (4.0, "D5", 0.7), (5.5, "C5", 0.75), (7.0, "G4", 0.65),
                   (10.0, "A4", 0.8), (12.0, "B4", 0.72), (13.5, "D5", 0.8), (15.0, "C5", 0.62),
                   (18.0, "G4", 0.78), (19.5, "A4", 0.72), (21.0, "C5", 0.78), (22.5, "E5", 0.68),
                   (26.0, "D5", 0.72), (28.0, "B4", 0.68), (30.0, "G4", 0.62)],
    },
    "music_chill_4": {
        "bpm": 68, "bars": 10, "seed": 404, "swing": 0.075, "drums": 0.72, "pad": 0.085, "bell": 0.12, "wet": 0.3, "crackle": 0.03, "open_hat": False,
        "chords": [
            ("C2", ["E3", "G3", "B3", "D4"]), ("C2", ["E3", "G3", "B3", "D4"]),
            ("A2", ["E3", "G3", "B3", "C4"]), ("A2", ["E3", "G3", "B3", "C4"]),
            ("F2", ["E3", "A3", "C4", "G4"]), ("F2", ["E3", "A3", "C4", "G4"]),
            ("G2", ["D3", "E3", "B3", "E4"]), ("G2", ["D3", "E3", "B3", "D4"]),
            ("C2", ["E3", "G3", "B3", "D4"]), ("A2", ["E3", "G3", "B3", "C4"]),
        ],
        "comp_pattern": [[0.0, 2.25], [0.5, 2.5], [0.0, 1.75, 3.0]],
        "kicks": [0.0, 2.5], "snares": [3.0], "rims": [1.5, 3.5], "shaker": False,
        "plucks": [(1.0, "G4"), (3.5, "E4"), (5.5, "D5"), (7.25, "B4"), (9.5, "C5"), (11.25, "G4"), (13.0, "A4"), (15.5, "E4"),
                   (17.5, "F4"), (19.25, "A4"), (21.0, "C5"), (23.5, "G4"), (25.5, "D4"), (27.25, "G4"), (29.0, "B4"), (31.5, "E4")],
        "melody": [(1.5, "E5", 0.75), (4.0, "D5", 0.65), (6.5, "B4", 0.7), (9.0, "G4", 0.65),
                   (12.0, "A4", 0.72), (15.0, "C5", 0.62), (18.0, "G4", 0.72), (21.0, "E5", 0.62),
                   (24.5, "D5", 0.7), (27.5, "B4", 0.62), (30.5, "G4", 0.68), (33.5, "E4", 0.6),
                   (36.0, "E5", 0.62), (38.0, "C5", 0.55)],
    },
}

def sfx_eat():
    tt = t(0.17)
    f = 540 * np.exp(-9 * tt) + 150
    phase = 2 * np.pi * np.cumsum(f) / SR
    body = np.sin(phase) * np.exp(-22 * tt)
    chomp = lowpass(np.random.default_rng(41).normal(0, 1, len(tt)), 2200) * np.exp(-55 * tt) * 0.55
    click = np.sin(2 * np.pi * 1400 * tt) * np.exp(-70 * tt) * 0.25
    s = (body + chomp + click) * np.minimum(1, tt / 0.003)
    return stereo(normalize(s, 0.8), 0.0)

def sfx_golden():
    tt = t(0.55)
    s = np.zeros_like(tt)
    for i, nt in enumerate(["E5", "G#5", "B5", "E6"]):
        st = int(i * 0.065 * SR)
        d = len(tt) - st
        tl = np.arange(d) / SR
        tone = (np.sin(2 * np.pi * note(nt) * tl) + 0.35 * np.sin(2 * np.pi * note(nt) * 2 * tl)) * np.exp(-8 * tl)
        s[st:] += tone * (0.75 - i * 0.06)
    return stereo(normalize(s, 0.8), 0.08)

def sfx_bot_eat():
    tt = t(0.13)
    f = 250 * np.exp(-8 * tt) + 90
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-24 * tt)
    s += lowpass(np.random.default_rng(43).normal(0, 1, len(tt)), 900) * np.exp(-55 * tt) * 0.4
    return stereo(normalize(s, 0.55), -0.25)

def sfx_spawn():
    tt = t(0.62)
    f = 420 + 900 * (tt / tt[-1]) ** 2
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * tt / tt[-1]) * 0.55
    shimmer = np.zeros_like(tt)
    for i, nt in enumerate(["B5", "E6", "G#6"]):
        st = int(i * 0.11 * SR)
        tl = np.arange(len(tt) - st) / SR
        shimmer[st:] += np.sin(2 * np.pi * note(nt) * tl) * np.exp(-7 * tl) * 0.3
    return stereo(normalize(s + shimmer, 0.65), 0.15)

def sfx_win():
    tt = t(1.35)
    s = np.zeros_like(tt)
    for i, nt in enumerate(["E4", "G#4", "B4", "E5", "B4", "E5", "G#5", "B5", "E6"]):
        st = int(i * 0.085 * SR)
        if st >= len(tt):
            break
        tl = np.arange(len(tt) - st) / SR
        tone = (np.sin(2 * np.pi * note(nt) * tl) + 0.4 * np.sin(2 * np.pi * note(nt) * 2.02 * tl) * np.exp(-10 * tl)) * np.exp(-4.5 * tl)
        s[st:] += tone * (0.55 + i * 0.04)
    last = int(0.68 * SR)
    tl = np.arange(len(tt) - last) / SR
    chord = sum(np.sin(2 * np.pi * note(nt) * tl) for nt in ["E4", "G#4", "B4", "E5"]) * np.exp(-2.8 * tl) * 0.25
    s[last:] += chord
    return stereo(normalize(s, 0.8), 0.0)

def sfx_lose():
    tt = t(1.2)
    s = np.zeros_like(tt)
    for i, nt in enumerate(["E4", "C4", "A3", "E3"]):
        st = int(i * 0.16 * SR)
        tl = np.arange(len(tt) - st) / SR
        f = note(nt)
        tone = (np.sin(2 * np.pi * f * tl) + 0.3 * np.sin(2 * np.pi * f * 2 * tl) + 0.12 * np.sin(2 * np.pi * f * 3 * tl)) * np.exp(-4.2 * tl)
        s[st:] += tone * 0.55
    s *= np.minimum(1, tt / 0.01)
    return stereo(normalize(lowpass(s, 2400), 0.72), -0.05)

def sfx_collide():
    tt = t(0.45)
    rng = np.random.default_rng(47)
    thump = np.sin(2 * np.pi * (95 * np.exp(-11 * tt) + 38) * tt) * np.exp(-14 * tt) * 0.9
    noise = lowpass(rng.normal(0, 1, len(tt)), 1600) * np.exp(-32 * tt) * 0.7
    crunch = highpass(rng.normal(0, 1, len(tt)), 2500) * np.exp(-65 * tt) * 0.3
    s = (thump + noise + crunch) * np.minimum(1, tt / 0.002)
    return stereo(normalize(s, 0.85), 0.0)

def sfx_click():
    tt = t(0.07)
    s = (np.sin(2 * np.pi * 880 * tt) + 0.4 * np.sin(2 * np.pi * 1760 * tt)) * np.exp(-65 * tt)
    s += np.random.default_rng(49).normal(0, 1, len(tt)) * np.exp(-160 * tt) * 0.2
    return stereo(normalize(s, 0.5), 0.0)

def sfx_tick():
    tt = t(0.12)
    s = (np.sin(2 * np.pi * 660 * tt) + 0.3 * np.sin(2 * np.pi * 1320 * tt)) * np.exp(-32 * tt)
    return stereo(normalize(s, 0.65), 0.0)

def sfx_go():
    tt = t(0.42)
    s = np.zeros_like(tt)
    for nt in ["E5", "B5"]:
        s += (np.sin(2 * np.pi * note(nt) * tt) + 0.3 * np.sin(2 * np.pi * note(nt) * 2 * tt)) * np.exp(-7 * tt)
    return stereo(normalize(s, 0.75), 0.05)

def main():
    for name, spec in CHILL_TRACKS.items():
        encode(name, make_chill(spec), bitrate="96k")
    for name, fn in [
        ("sfx_eat", sfx_eat), ("sfx_golden", sfx_golden), ("sfx_bot_eat", sfx_bot_eat),
        ("sfx_golden_spawn", sfx_spawn), ("sfx_round_win", sfx_win), ("sfx_round_lose", sfx_lose),
        ("sfx_collide", sfx_collide), ("sfx_click", sfx_click), ("sfx_tick", sfx_tick), ("sfx_go", sfx_go),
    ]:
        encode(name, fn(), bitrate="96k")

if __name__ == "__main__":
    main()
