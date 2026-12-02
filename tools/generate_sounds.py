#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
DinoCraft - generator dzwiekow (ryki, syczenie, kroki) -> src/main/resources/assets/dinocraft/sounds/entity/*.ogg

Uruchom:  python tools/generate_sounds.py
Wymaga:   Python 3.9+, numpy, scipy oraz ffmpeg (z libvorbis) w PATH do konwersji WAV -> OGG.
Bez ffmpeg skrypt zostawi pliki .wav; skonwertuj je na .ogg (mono) dowolnym narzedziem (np. Audacity).
"""
import math
import os
import shutil
import subprocess
import sys
import tempfile
import wave

import numpy as np
from scipy import signal

SR = 32000
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'dinocraft', 'sounds', 'entity')


def tvec(dur):
    return np.arange(int(SR * dur)) / float(SR)


def noise(n, seed):
    return np.random.RandomState(seed).standard_normal(n)


def bandpass(x, lo, hi, order=3):
    hi = min(hi, SR / 2 - 100)
    sos = signal.butter(order, [lo, hi], btype='band', fs=SR, output='sos')
    return signal.sosfilt(sos, x)


def lowpass(x, fc, order=4):
    sos = signal.butter(order, fc, btype='low', fs=SR, output='sos')
    return signal.sosfilt(sos, x)


def highpass(x, fc, order=3):
    sos = signal.butter(order, fc, btype='high', fs=SR, output='sos')
    return signal.sosfilt(sos, x)


def envelope(t, attack, release, hold_until=None, curve=1.0):
    dur = t[-1] + 1.0 / SR
    env = np.minimum(1.0, t / max(attack, 1e-3))
    end = hold_until if hold_until is not None else dur - release
    rel = np.clip((dur - t) / max(release, 1e-3), 0, 1)
    dec = np.where(t > end, rel, 1.0)
    return (env * dec) ** curve


def harmonic_voice(f_t, nh=14, rolloff=1.0, detune=0.0):
    phase = np.cumsum(2 * np.pi * f_t / SR)
    out = np.zeros_like(f_t)
    for h in range(1, nh + 1):
        out += np.sin(h * phase * (1 + detune * (h % 3) * 0.01)) / (h ** rolloff)
    return out


def reverb(x, seed, length=0.45, wet=0.22):
    n = int(SR * length)
    ir = noise(n, seed + 99) * np.exp(-np.linspace(0, 7, n))
    ir[0] = 0
    wetsig = signal.fftconvolve(x, ir)[:len(x)]
    wetsig = wetsig / (np.max(np.abs(wetsig)) + 1e-9) * np.max(np.abs(x))
    return x * (1 - wet) + wetsig * wet


def finish(x, peak=0.9):
    x = np.tanh(x * 1.1)
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    fade = int(SR * 0.01)
    x[:fade] *= np.linspace(0, 1, fade)
    x[-fade:] *= np.linspace(1, 0, fade)
    return x


def roar(dur, f0, f1, rate, bright, seed, attack=0.12, release=0.5, drive=2.2, metallic=0.0, breath=0.35):
    t = tvec(dur)
    contour = f0 + (f1 - f0) * np.sin(np.pi * np.clip(t / dur, 0, 1)) ** 0.7
    contour = contour * (1 + 0.03 * np.sin(2 * np.pi * 5.2 * t) + 0.015 * np.sin(2 * np.pi * 11 * t))
    v = harmonic_voice(contour, nh=18, rolloff=0.9 - 0.2 * bright, detune=1.0)
    v += 0.7 * harmonic_voice(contour * 1.5, nh=8, rolloff=1.2)
    form = bandpass(v, 350, 700) * 1.2 + bandpass(v, 900, 1800) * 0.8 * bright + bandpass(v, 2200, 4200) * 0.3 * bright
    n = bandpass(noise(len(t), seed), 200, 2500) * breath
    x = form + n
    x *= 1 - 0.55 * (0.5 + 0.5 * np.sin(2 * np.pi * rate * t))
    if metallic > 0:
        x += metallic * x * np.sin(2 * np.pi * 183 * t)
    x *= envelope(t, attack, release)
    x = np.tanh(x * drive * 0.35)
    return reverb(finish(x), seed, 0.5, 0.25)


def death(dur, f0, rate, bright, seed):
    t = tvec(dur)
    contour = f0 * (1.0 - 0.55 * (t / dur) ** 0.8)
    contour = contour * (1 + 0.04 * np.sin(2 * np.pi * 4.0 * t))
    v = harmonic_voice(contour, nh=16, rolloff=1.0 - 0.2 * bright, detune=1.0)
    x = bandpass(v, 300, 800) * 1.2 + bandpass(v, 800, 1600) * 0.6 * bright
    x += bandpass(noise(len(t), seed), 150, 1800) * 0.3
    x *= 1 - 0.5 * (0.5 + 0.5 * np.sin(2 * np.pi * rate * t))
    x *= envelope(t, 0.08, dur * 0.6)
    return reverb(finish(np.tanh(x * 0.8)), seed, 0.5, 0.25)


def call(dur, f0, f1, seed):
    """Niskie, dlugie wolanie zauropoda."""
    t = tvec(dur)
    contour = f0 + (f1 - f0) * np.sin(np.pi * t / dur) ** 1.4
    contour = contour * (1 + 0.025 * np.sin(2 * np.pi * 3.1 * t))
    v = harmonic_voice(contour, nh=7, rolloff=1.3) + 0.6 * harmonic_voice(contour * 1.01, nh=5, rolloff=1.5)
    x = bandpass(v, 80, 900) + 0.15 * bandpass(noise(len(t), seed), 100, 500)
    x *= envelope(t, 0.6, 1.0)
    return reverb(finish(x), seed, 0.8, 0.3)


def hiss(dur, seed, lo=2500, hi=9000, chirps=True):
    t = tvec(dur)
    x = bandpass(noise(len(t), seed), lo, hi) * (0.6 + 0.4 * np.sin(2 * np.pi * 9 * t))
    x *= envelope(t, 0.06, dur * 0.55)
    if chirps:
        for k in range(4):
            start = int(SR * (0.05 + k * 0.11))
            c = tvec(0.045)
            sweep = np.sin(2 * np.pi * np.cumsum(np.linspace(2600, 1500, len(c))) / SR) * np.hanning(len(c))
            x[start:start + len(c)] += 0.35 * sweep[:max(0, len(x) - start)]
    return finish(x)


def squeal(dur, f0, f1, seed):
    t = tvec(dur)
    contour = np.linspace(f0, f1, len(t)) * (1 + 0.05 * np.sin(2 * np.pi * 14 * t))
    x = harmonic_voice(contour, nh=8, rolloff=1.1)
    x = bandpass(x, 500, 5000) + 0.25 * bandpass(noise(len(t), seed), 1500, 6000)
    x *= envelope(t, 0.02, dur * 0.6)
    return finish(x)


def step(f0, dur, noise_amt, seed, click=0.0):
    t = tvec(dur)
    contour = f0 * np.exp(-t * 7.0) + f0 * 0.38
    x = np.sin(np.cumsum(2 * np.pi * contour) / SR) * np.exp(-t * 9.0 / (dur * 2.2))
    burst = lowpass(noise(len(t), seed), 450) * np.exp(-t * 28.0) * noise_amt
    x = x + burst
    if click > 0:
        x += highpass(noise(len(t), seed + 3), 1800) * np.exp(-t * 120.0) * click
    return finish(x, 0.85)


def build():
    S = {}
    # --- T-Rex ---
    S['trex_roar'] = roar(3.2, 62, 98, 22, 1.0, 1, attack=0.15, release=0.9)
    S['trex_ambient'] = roar(1.6, 46, 60, 15, 0.5, 2, attack=0.3, release=0.7, breath=0.5)
    S['trex_hurt'] = roar(0.8, 96, 78, 26, 1.0, 3, attack=0.02, release=0.35)
    S['trex_death'] = death(2.6, 92, 12, 0.8, 4)
    S['trex_step'] = step(78, 0.5, 0.9, 5)
    # --- Brachiosaurus ---
    S['brachio_call'] = call(3.4, 58, 96, 6)
    S['brachio_hurt'] = roar(1.0, 60, 48, 9, 0.3, 7, attack=0.05, release=0.5, breath=0.2)
    S['brachio_death'] = death(3.0, 62, 6, 0.3, 8)
    S['brachio_step'] = step(56, 0.65, 1.0, 9)
    # --- Triceratops ---
    S['triceratops_call'] = roar(1.5, 112, 150, 14, 0.4, 10, attack=0.08, release=0.6)
    S['triceratops_hurt'] = roar(0.7, 140, 110, 18, 0.5, 11, attack=0.02, release=0.3)
    S['triceratops_death'] = death(2.0, 120, 10, 0.4, 12)
    S['triceratops_step'] = step(88, 0.42, 0.9, 13)
    # --- Velociraptor ---
    S['raptor_hiss'] = hiss(0.9, 14)
    S['raptor_hurt'] = squeal(0.45, 2100, 1100, 15)
    S['raptor_death'] = squeal(0.9, 1600, 300, 16)
    S['raptor_step'] = step(230, 0.14, 0.4, 17, click=0.6)
    # --- Utahraptor ---
    S['utahraptor_hiss'] = hiss(1.1, 18, lo=1800, hi=7500)
    S['utahraptor_hurt'] = squeal(0.55, 1500, 800, 19)
    S['utahraptor_death'] = squeal(1.1, 1200, 220, 20)
    S['utahraptor_step'] = step(170, 0.2, 0.5, 21, click=0.5)
    # --- Indominus Rex ---
    S['indominus_roar'] = roar(3.8, 55, 135, 29, 1.4, 22, attack=0.1, release=1.1, metallic=0.5, drive=2.8)
    S['indominus_ambient'] = roar(1.8, 48, 70, 20, 0.7, 23, attack=0.3, release=0.8, breath=0.7)
    S['indominus_hurt'] = roar(1.0, 120, 85, 32, 1.4, 24, attack=0.02, release=0.4, metallic=0.4)
    S['indominus_death'] = death(3.2, 100, 16, 1.2, 25)
    S['indominus_step'] = step(70, 0.55, 1.0, 26)
    return S


def write_wav(path, x):
    pcm = (np.clip(x, -1, 1) * 32767).astype('<i2')
    with wave.open(path, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())


def main():
    os.makedirs(OUT, exist_ok=True)
    sounds = build()
    ffmpeg = shutil.which('ffmpeg')
    tmp = tempfile.mkdtemp()
    converted = 0
    for name, x in sounds.items():
        wav_path = os.path.join(tmp, name + '.wav')
        write_wav(wav_path, x)
        ogg_path = os.path.join(OUT, name + '.ogg')
        if ffmpeg:
            r = subprocess.run([ffmpeg, '-y', '-loglevel', 'error', '-i', wav_path, '-ac', '1', '-c:a', 'libvorbis',
                                '-q:a', '4', ogg_path])
            if r.returncode == 0:
                converted += 1
                continue
        shutil.copy(wav_path, os.path.join(OUT, name + '.wav'))
        print('UWAGA: zostawiono .wav (brak ffmpeg/libvorbis):', name)
    shutil.rmtree(tmp, ignore_errors=True)
    print('Wygenerowano %d dzwiekow, w tym %d w formacie .ogg -> %s' % (len(sounds), converted, OUT))


if __name__ == '__main__':
    main()
