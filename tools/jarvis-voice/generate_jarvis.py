"""
Gerador de falas do J.A.R.V.I.S. para o Celta Launcher.

Referências (GitHub):
  - rhasspy/piper  -> motor TTS neural offline (ONNX)
  - rhasspy/piper-voices (HF) -> voz masculina pt_BR "faber" (medium)
  - Projetos de assistentes "Jarvis" open-source usam a mesma estratégia:
    falas pré-renderizadas com voz neural + pós-processamento (EQ grave,
    leve sala/reverb e "duplicação" metálica sutil) para o timbre de IA.

Saída: celta-launcher/app/src/main/assets/jarvis/<chave>.wav
"""
import io
import os
import wave

import numpy as np
from scipy import signal
from piper import PiperVoice

try:
    from piper import SynthesisConfig
except ImportError:  # versões antigas
    SynthesisConfig = None

ROOT = os.path.dirname(os.path.abspath(__file__))
MODEL = os.path.join(ROOT, "models", "pt_BR-faber-medium.onnx")
OUT = os.path.abspath(os.path.join(ROOT, "..", "..", "celta-launcher", "app", "src", "main", "assets", "jarvis"))

PHRASES = {
    "boot": "Ao seu dispor, senhor. Telemetria do Celta online. Todos os sistemas operando nos parâmetros nominais.",
    "test": "Protocolo Jarvis ativo, senhor. Sensores calibrados e alertas de voz operacionais.",
    "temp_warning": "Senhor, detecto elevação térmica no motor. Noventa e cinco graus. Estou monitorando o arrefecimento.",
    "temp_critical": "Alerta crítico, senhor. Temperatura do motor em noventa e oito graus. Recomendo parar o veículo imediatamente para preservar o cabeçote.",
    "fuel_bad": "Senhor, a análise da injeção indica combustível com padrão anômalo. Possível gasolina adulterada no tanque.",
    "alternator": "Senhor, detecto falha na carga do alternador. A bateria está sendo drenada.",
    "dtc_cleared": "Códigos de falha apagados da memória da central de injeção, senhor.",
    "trip_reset": "Dados da viagem zerados, senhor.",
    "maint_updated": "Registro de manutenção atualizado, senhor.",
    "mode_usb": "Comutando para telemetria direta via USB, senhor.",
    "mode_sim": "Comutando para o modo simulador, senhor.",
}

# ---------------- Síntese ----------------

def synth(voice: PiperVoice, text: str) -> tuple[np.ndarray, int]:
    buf = io.BytesIO()
    with wave.open(buf, "wb") as wf:
        if SynthesisConfig is not None:
            # length_scale < 1 compensa a desaceleração causada pelo pitch_down mais forte
            cfg = SynthesisConfig(length_scale=0.94, noise_scale=0.55, noise_w_scale=0.7)
            voice.synthesize_wav(text, wf, syn_config=cfg)
        else:
            voice.synthesize(text, wf, length_scale=0.94)
    buf.seek(0)
    with wave.open(buf, "rb") as rf:
        sr = rf.getframerate()
        data = np.frombuffer(rf.readframes(rf.getnframes()), dtype=np.int16).astype(np.float32) / 32768.0
    return data, sr

# ---------------- DSP "Jarvis" ----------------

def pitch_down(x: np.ndarray, factor: float = 1.16) -> np.ndarray:
    """Reamostragem: abaixa ~2.6 semitons (voz mais grossa / formantes mais 'peito')."""
    n = int(len(x) * factor)
    return signal.resample(x, n).astype(np.float32)


def eq_warm(x: np.ndarray, sr: int) -> np.ndarray:
    # Corte de agudos estridentes (> 6 kHz)
    b, a = signal.butter(4, 6000 / (sr / 2), btype="low")
    x = signal.lfilter(b, a, x)
    # Remove ronco sub-grave (< 60 Hz)
    b, a = signal.butter(2, 60 / (sr / 2), btype="high")
    x = signal.lfilter(b, a, x)
    # Peito / grave profundo (80-180 Hz)
    b, a = signal.butter(2, [80 / (sr / 2), 180 / (sr / 2)], btype="band")
    chest = signal.lfilter(b, a, x)
    # Corpo (180-400 Hz) para voz encorpada
    b, a = signal.butter(2, [180 / (sr / 2), 400 / (sr / 2)], btype="band")
    body = signal.lfilter(b, a, x)
    # Atenua presença áspera (2.5-4.5 kHz)
    b, a = signal.butter(2, [2500 / (sr / 2), 4500 / (sr / 2)], btype="band")
    harsh = signal.lfilter(b, a, x)
    return (x + 0.9 * chest + 0.6 * body - 0.4 * harsh).astype(np.float32)


def ai_doubling(x: np.ndarray, sr: int) -> np.ndarray:
    """Cópia atrasada ~11 ms com leve modulação: brilho metálico sutil de IA."""
    d = int(0.011 * sr)
    y = np.zeros_like(x)
    y[d:] = x[:-d]
    t = np.arange(len(x)) / sr
    mod = 0.85 + 0.15 * np.sin(2 * np.pi * 0.6 * t)
    return (x + 0.22 * y * mod).astype(np.float32)


def room(x: np.ndarray, sr: int) -> np.ndarray:
    """Reverb curto (Schroeder) simulando o 'ambiente' do laboratório Stark."""
    out = np.zeros(len(x) + int(0.35 * sr), dtype=np.float32)
    out[: len(x)] = x
    wet = np.zeros_like(out)
    for ms, g in ((29.7, 0.70), (37.1, 0.68), (41.1, 0.66), (43.7, 0.64)):
        d = int(ms / 1000 * sr)
        b = np.zeros(d + 1); b[0] = 1
        a = np.zeros(d + 1); a[0] = 1; a[d] = -g
        wet += signal.lfilter(b, a, out).astype(np.float32)
    wet /= 4
    for ms, g in ((5.0, 0.7), (1.7, 0.7)):
        d = int(ms / 1000 * sr)
        b = np.zeros(d + 1); b[0] = -g; b[d] = 1
        a = np.zeros(d + 1); a[0] = 1; a[d] = -g
        wet = signal.lfilter(b, a, wet).astype(np.float32)
    return out + 0.12 * wet


def finalize(x: np.ndarray, sr: int) -> np.ndarray:
    # Compressão suave + normalização a -1 dBFS
    x = np.tanh(1.4 * x) / np.tanh(1.4)
    peak = np.max(np.abs(x)) or 1.0
    x = x / peak * 0.89
    # fade-in/out de 10 ms
    f = int(0.01 * sr)
    x[:f] *= np.linspace(0, 1, f)
    x[-f:] *= np.linspace(1, 0, f)
    return x


def save(path: str, x: np.ndarray, sr: int):
    pcm = (np.clip(x, -1, 1) * 32767).astype(np.int16)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sr)
        wf.writeframes(pcm.tobytes())


def main():
    os.makedirs(OUT, exist_ok=True)
    voice = PiperVoice.load(MODEL)
    for key, text in PHRASES.items():
        x, sr = synth(voice, text)
        x = pitch_down(x)
        x = eq_warm(x, sr)
        x = ai_doubling(x, sr)
        x = room(x, sr)
        x = finalize(x, sr)
        p = os.path.join(OUT, f"{key}.wav")
        save(p, x, sr)
        print(f"[ok] {key}.wav  ({len(x)/sr:.1f}s)")


if __name__ == "__main__":
    main()
