"""
Gerador de áudios neurais para o Celta Launcher utilizando a API Fish Audio.
Modelo: a5b93aeddcc948c19ea04f0afe9d178c
Saída: celta-launcher/app/src/main/assets/fish_jarvis/<nome>.wav
"""

import os
import sys
import time
import requests

API_KEY = os.getenv("FISH_API_KEY")
MODEL_ID = os.getenv("FISH_MODEL_ID", "a5b93aeddcc948c19ea04f0afe9d178c")
API_URL = "https://api.fish.audio/v1/tts"

ROOT = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.abspath(os.path.join(ROOT, "..", "..", "celta-launcher", "app", "src", "main", "assets", "fish_jarvis"))

# Mapeamento semântico dos textos fornecidos para os arquivos do Celta Launcher
PHRASES = [
    {
        "filename": "boot",
        "text": "Sistema iniciado. Estou à disposição."
    },
    {
        "filename": "abrindo_painel",
        "text": "Abrindo o painel de instrumentos."
    },
    {
        "filename": "abrindo_diagnostico",
        "text": "Abrindo a central de diagnóstico."
    },
    {
        "filename": "abrindo_waze",
        "text": "Abrindo o Waze."
    },
    {
        "filename": "app_indisponivel",
        "text": "O aplicativo solicitado não está instalado."
    },
    {
        "filename": "musica_tocar",
        "text": "Reproduzindo música local."
    },
    {
        "filename": "musica_pausar",
        "text": "Música pausada."
    },
    {
        "filename": "proxima_faixa",
        "text": "Avançando para a próxima faixa."
    },
    {
        "filename": "faixa_anterior",
        "text": "Retornando à faixa anterior."
    },
    {
        "filename": "volume_aumentado",
        "text": "Volume aumentado."
    },
    {
        "filename": "volume_reduzido",
        "text": "Volume reduzido."
    },
    {
        "filename": "aguardando_scanner",
        "text": "Aguardando conexão com o scanner."
    },
    {
        "filename": "leitura_desatualizada",
        "text": "Leitura do veículo desatualizada."
    },
    {
        "filename": "sem_resposta_veiculo",
        "text": "Não há resposta da central do veículo."
    },
    {
        "filename": "mode_sim",
        "text": "Modo de demonstração ativado."
    },
    {
        "filename": "mode_usb",
        "text": "Telemetria USB selecionada."
    },
    {
        "filename": "confirmar_trip_reset",
        "text": "Confirma zerar os dados da viagem? Diga sim ou não."
    },
    {
        "filename": "trip_reset",
        "text": "Dados da viagem zerados."
    },
    {
        "filename": "maint_updated",
        "text": "Registro de manutenção atualizado."
    },
    {
        "filename": "temp_warning",
        "text": "A temperatura do motor está elevada. Verifique o sistema de arrefecimento."
    }
]

def synthesize_phrase(text: str, filename: str, retries: int = 3) -> bool:
    headers = {
        "Authorization": f"Bearer {API_KEY}",
        "Content-Type": "application/json"
    }
    payload = {
        "text": text,
        "reference_id": MODEL_ID,
        "format": "wav"
    }
    
    out_path = os.path.join(OUT_DIR, f"{filename}.wav")
    
    for attempt in range(1, retries + 1):
        try:
            print(f"[{filename}] Gerando ({attempt}/{retries}): '{text}'...")
            resp = requests.post(API_URL, headers=headers, json=payload, timeout=30)
            
            if resp.status_code == 200 and len(resp.content) > 1000:
                with open(out_path, "wb") as f:
                    f.write(resp.content)
                size_kb = len(resp.content) / 1024.0
                print(f"  -> OK: {filename}.wav salvo com sucesso ({size_kb:.1f} KB)")
                return True
            else:
                print(f"  -> Erro HTTP {resp.status_code}: {resp.text[:200]}")
        except Exception as e:
            print(f"  -> Falha na tentativa {attempt}: {e}")
        time.sleep(2)
        
    return False

def main():
    if not API_KEY:
        print("Erro: defina FISH_API_KEY no ambiente antes de gerar os áudios.", file=sys.stderr)
        print("Exemplo PowerShell: $env:FISH_API_KEY = \"<sua-chave>\"", file=sys.stderr)
        return 2

    os.makedirs(OUT_DIR, exist_ok=True)
    print("=" * 60)
    print(f"Iniciando síntese Fish Audio TTS ({len(PHRASES)} frases)")
    print(f"Destino: {OUT_DIR}")
    print("=" * 60)
    
    success_count = 0
    for idx, item in enumerate(PHRASES, 1):
        print(f"\n({idx}/{len(PHRASES)})")
        if synthesize_phrase(item["text"], item["filename"]):
            success_count += 1
        time.sleep(1) # Intervalo respeitoso entre requisições
        
    print("\n" + "=" * 60)
    print(f"Concluído! {success_count}/{len(PHRASES)} arquivos WAV gerados.")
    print("=" * 60)

if __name__ == "__main__":
    raise SystemExit(main())
