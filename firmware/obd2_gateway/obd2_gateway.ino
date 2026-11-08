/*
 * OBD2 Gateway - ESP32 BLE (Bluetooth Low Energy -> OBDBLE / ELM327 BLE -> USB Serial)
 * Projeto: Car Launcher 3D & Telemetria (Celta 2010 Flex)
 * Versao: 1.0 BLE
 *
 * Como funciona:
 *  - O ESP32 conecta ao leitor BLE ("OBDBLE") usando BLE Client (GATT SPP).
 *  - Suporta automaticamente os serviços BLE seriais mais comuns em clones OBD (FFE0/FFE1, FFF0/FFF1, etc).
 *  - Envia comandos AT e PIDs para a ECU e cospe JSON pela Serial USB a 115200 baud.
 */

#include <Arduino.h>
#include <BLEDevice.h>
#include <BLEUtils.h>
#include <BLEScan.h>
#include <BLEAdvertisedDevice.h>
#include <BLEClient.h>

#define FW_VERSION "1.0-BLE"
const uint8_t LED_PIN = 2;

// Alvo: dispositivo BLE com nome "OBDBLE" ou que contenha "OBD"
const char *TARGET_NAME = "OBDBLE";
// Configure o endereco BLE real do scanner antes de gravar.
const char *TARGET_ADDRESS = "";
const size_t MAX_BLE_RESPONSE = 512;
const char *OBD_PROTOCOL = "ATSP0"; // ATSP0 = automatico (ou ATSP5 para ISO 14230-4 KWP)

// UUIDs padrão de adaptadores OBD2 BLE (FFE0/FFE1, FFF0/FFF1, etc)
static BLEUUID serviceUUIDs[] = {
  BLEUUID("0000ffe0-0000-1000-8000-00805f9b34fb"),
  BLEUUID("0000fff0-0000-1000-8000-00805f9b34fb"),
  BLEUUID("e7810a71-73ae-499d-8c15-faa9aef0c3f2") // iCar/Vgate
};

static BLEUUID charUUIDs[] = {
  BLEUUID("0000ffe1-0000-1000-8000-00805f9b34fb"),
  BLEUUID("0000fff1-0000-1000-8000-00805f9b34fb"),
  BLEUUID("bef8d6c9-9c21-4c9e-b632-bd58c1009f9f")
};

static BLEAdvertisedDevice* targetDevice = nullptr;
static BLEClient* pClient = nullptr;
static BLERemoteCharacteristic* pTxRxChar = nullptr;
static BLERemoteCharacteristic* pRxChar = nullptr;

static bool doConnect = false;
static bool connected = false;
static bool bleScanning = false;

static String bleBuffer = "";
static bool promptReceived = false;
static bool responseOverflow = false;

enum State { S_SCAN, S_CONNECT, S_INIT, S_PROBE, S_RUN };
State state = S_SCAN;

struct Telemetry {
  bool hasRpm = false, hasSpeed = false, hasTps = false, hasCoolant = false;
  bool hasIat = false, hasTiming = false, hasVolt = false;
  float rpm = 0, speed = 0, tps = 0, coolant = 0, iat = 0, timing = 0, volt = 0;
} tel;

const char *statusStr = "starting";
uint8_t linkFailures = 0;
uint8_t emptyCycles = 0;
uint32_t cycleCount = 0;

#define LOG(...) do { Serial.print("# "); Serial.printf(__VA_ARGS__); Serial.println(); } while (0)

void setStatus(const char *s) {
  statusStr = s;
  Serial.print("{\"status\":\"");
  Serial.print(s);
  Serial.println("\"}");
}

// Callback de recepção de dados via BLE Notify
static void notifyCallback(
  BLERemoteCharacteristic* pBLERemoteCharacteristic,
  uint8_t* pData,
  size_t length,
  bool isNotify) {
  for (size_t i = 0; i < length; i++) {
    char c = (char)pData[i];
    if (bleBuffer.length() >= MAX_BLE_RESPONSE) {
      responseOverflow = true;
      if (c == '>') promptReceived = true;
      continue;
    }
    bleBuffer += c;
    if (c == '>') {
      promptReceived = true;
    }
  }
}

class MyClientCallback : public BLEClientCallbacks {
  void onConnect(BLEClient* pclient) {
    connected = true;
    LOG("BLE Conectado ao servidor!");
  }

  void onDisconnect(BLEClient* pclient) {
    connected = false;
    LOG("BLE Desconectado!");
  }
};

class MyAdvertisedDeviceCallbacks: public BLEAdvertisedDeviceCallbacks {
  void onResult(BLEAdvertisedDevice advertisedDevice) {
    String devName = advertisedDevice.getName().c_str();
    if (devName.length() > 0) {
      Serial.printf("# BLE Encontrado: %s [%s]\n", devName.c_str(), advertisedDevice.getAddress().toString().c_str());
    }

    if (strlen(TARGET_ADDRESS) > 0 &&
        advertisedDevice.getAddress().toString().equalsIgnoreCase(TARGET_ADDRESS)) {
      LOG("Dispositivo OBD2 BLE correspondente encontrado!");
      BLEDevice::getScan()->stop();
      if (targetDevice != nullptr) delete targetDevice;
      targetDevice = new BLEAdvertisedDevice(advertisedDevice);
      doConnect = true;
      bleScanning = false;
    }
  }
};

String cleanResp(const String &in) {
  String out;
  for (unsigned int i = 0; i < in.length(); i++) {
    char c = in[i];
    if (c == ' ' || c == '\r' || c == '\n' || c == '\t') continue;
    out += (char)toupper(c);
  }
  return out;
}

String elmSend(const String &cmd, uint32_t timeoutMs) {
  if (!connected || (!pTxRxChar && !pRxChar)) return "";
  bleBuffer = "";
  promptReceived = false;
  responseOverflow = false;

  String fullCmd = cmd + "\r";
  if (pRxChar) {
    pRxChar->writeValue((uint8_t*)fullCmd.c_str(), fullCmd.length());
  } else {
    pTxRxChar->writeValue((uint8_t*)fullCmd.c_str(), fullCmd.length());
  }

  uint32_t t0 = millis();
  while (millis() - t0 < timeoutMs) {
    if (promptReceived) {
      return responseOverflow ? "" : bleBuffer;
    }
    delay(5);
  }
  return responseOverflow ? "" : bleBuffer;
}

bool connectToServer() {
  setStatus("connecting");
  LOG("Conectando ao endereco BLE: %s...", targetDevice->getAddress().toString().c_str());

  if (pClient == nullptr) {
    pClient = BLEDevice::createClient();
    pClient->setClientCallbacks(new MyClientCallback());
  }

  if (!pClient->connect(targetDevice)) {
    LOG("Falha ao conectar via BLE.");
    return false;
  }

  pTxRxChar = nullptr;
  pRxChar = nullptr;

  // Busca características conhecidas
  for (int i = 0; i < 3; i++) {
    BLERemoteService* pRemoteService = pClient->getService(serviceUUIDs[i]);
    if (pRemoteService != nullptr) {
      BLERemoteCharacteristic* pChar = pRemoteService->getCharacteristic(charUUIDs[i]);
      if (pChar != nullptr) {
        LOG("Servico e Caracteristica BLE localizados!");
        pTxRxChar = pChar;
        if (pChar->canNotify()) {
          pChar->registerForNotify(notifyCallback);
        }
        break;
      }
    }
  }

  // Se nao achou pelas conhecidas, faz varredura generica nos servicos do dispositivo
  if (pTxRxChar == nullptr) {
    LOG("Buscando servicos genericos do OBD...");
    auto services = pClient->getServices();
    if (services) {
      for (auto &entry : *services) {
        auto chars = entry.second->getCharacteristics();
        if (chars) {
          for (auto &cEntry : *chars) {
            BLERemoteCharacteristic* ch = cEntry.second;
            if (ch->canNotify() || ch->canIndicate()) {
              ch->registerForNotify(notifyCallback);
              pTxRxChar = ch;
              LOG("Caracteristica para Notify/TX encontrada: %s", ch->getUUID().toString().c_str());
            }
            if (ch->canWrite() || ch->canWriteNoResponse()) {
              pRxChar = ch;
              LOG("Caracteristica para Write/RX encontrada: %s", ch->getUUID().toString().c_str());
            }
          }
        }
      }
    }
  }

  if (pTxRxChar == nullptr && pRxChar == nullptr) {
    LOG("Nao foi possivel encontrar caracteristicas compativeis de SPP BLE.");
    pClient->disconnect();
    return false;
  }

  LOG("BLE pareado e pronto para comandos!");
  return true;
}

bool initElm() {
  setStatus("initializing");
  delay(500);
  String r = elmSend("ATZ", 3000);
  LOG("ATZ -> %s", cleanResp(r).c_str());
  delay(300);

  const char *cmds[] = {"ATE0", "ATL0", "ATS0", "ATH0", OBD_PROTOCOL};
  for (uint8_t i = 0; i < 5; i++) {
    r = elmSend(cmds[i], 2000);
    LOG("%s -> %s", cmds[i], cleanResp(r).c_str());
    delay(50);
  }
  return true;
}

bool probeEcu() {
  LOG("Procurando a ECU (chave ligada)...");
  String r = cleanResp(elmSend("0100", 15000));
  LOG("0100 -> %s", r.c_str());
  return r.indexOf("4100") >= 0;
}

bool queryPid(uint8_t pid, uint8_t nBytes, uint8_t *data) {
  char cmd[5];
  snprintf(cmd, sizeof(cmd), "01%02X", pid);
  String r = cleanResp(elmSend(cmd, 2000));

  char hdr[5];
  snprintf(hdr, sizeof(hdr), "41%02X", pid);
  int idx = r.indexOf(hdr);
  if (idx < 0) return false;
  idx += 4;
  if ((int)r.length() < idx + nBytes * 2) return false;
  for (uint8_t i = 0; i < nBytes; i++) {
    data[i] = (uint8_t)strtol(r.substring(idx + 2 * i, idx + 2 * i + 2).c_str(), NULL, 16);
  }
  return true;
}

bool queryVoltage(float &v) {
  String r = cleanResp(elmSend("ATRV", 2000));
  int vi = r.indexOf('V');
  if (vi <= 0) return false;
  v = r.substring(0, vi).toFloat();
  return v > 0;
}

void addNum(String &s, const char *key, bool valid, float v, uint8_t decimals) {
  s += ",\"";
  s += key;
  s += "\":";
  if (valid) s += String(v, (unsigned int)decimals);
  else s += "null";
}

void emitJson() {
  String s = "{\"status\":\"";
  s += statusStr;
  s += "\"";
  addNum(s, "rpm", tel.hasRpm, tel.rpm, 0);
  addNum(s, "speed", tel.hasSpeed, tel.speed, 0);
  addNum(s, "coolant", tel.hasCoolant, tel.coolant, 0);
  addNum(s, "tps", tel.hasTps, tel.tps, 1);
  addNum(s, "timing", tel.hasTiming, tel.timing, 1);
  addNum(s, "iat", tel.hasIat, tel.iat, 0);
  addNum(s, "volt", tel.hasVolt, tel.volt, 1);
  s += ",\"ts\":";
  s += millis();
  s += "}";
  Serial.println(s);
}

void runCycle() {
  if (!connected) {
    state = S_SCAN;
    return;
  }

  uint8_t d[2];
  bool any = false;

  if (queryPid(0x0C, 2, d)) { tel.rpm = ((d[0] * 256) + d[1]) / 4.0f; tel.hasRpm = true; any = true; }
  else tel.hasRpm = false;

  if (queryPid(0x0D, 1, d)) { tel.speed = d[0]; tel.hasSpeed = true; any = true; }
  else tel.hasSpeed = false;

  if (queryPid(0x11, 1, d)) { tel.tps = d[0] * 100.0f / 255.0f; tel.hasTps = true; any = true; }
  else tel.hasTps = false;

  switch (cycleCount % 4) {
    case 0:
      if (queryPid(0x05, 1, d)) { tel.coolant = d[0] - 40; tel.hasCoolant = true; any = true; }
      else tel.hasCoolant = false;
      break;
    case 1:
      if (queryPid(0x0F, 1, d)) { tel.iat = d[0] - 40; tel.hasIat = true; any = true; }
      else tel.hasIat = false;
      break;
    case 2:
      if (queryPid(0x0E, 1, d)) { tel.timing = d[0] / 2.0f - 64.0f; tel.hasTiming = true; any = true; }
      else tel.hasTiming = false;
      break;
    case 3: {
      float v;
      if (queryVoltage(v)) { tel.volt = v; tel.hasVolt = true; any = true; }
      else tel.hasVolt = false;
      break;
    }
  }
  cycleCount++;

  if (!any) {
    emptyCycles++;
    if (emptyCycles >= 4) {
      emptyCycles = 0;
      setStatus("no_ecu");
      state = S_PROBE;
      return;
    }
  } else {
    emptyCycles = 0;
  }

  emitJson();
}

void startScan() {
  LOG("Iniciando escaneamento BLE por 'OBDBLE'...");
  bleScanning = true;
  BLEScan* pBLEScan = BLEDevice::getScan();
  pBLEScan->setAdvertisedDeviceCallbacks(new MyAdvertisedDeviceCallbacks());
  pBLEScan->setInterval(1349);
  pBLEScan->setWindow(449);
  pBLEScan->setActiveScan(true);
  pBLEScan->start(5, false);
}

void setup() {
  pinMode(LED_PIN, OUTPUT);
  Serial.begin(115200);
  delay(500);
  LOG("ESP32 OBD2 Gateway v%s (BLE Edition)", FW_VERSION);

  BLEDevice::init("ESP32_OBD_GW");
  startScan();
}

void loop() {
  digitalWrite(LED_PIN, state == S_RUN ? HIGH : LOW);

  switch (state) {
    case S_SCAN:
      if (doConnect) {
        state = S_CONNECT;
      } else if (!bleScanning) {
        startScan();
        delay(2000);
      }
      break;

    case S_CONNECT:
      if (connectToServer()) {
        state = S_INIT;
      } else {
        doConnect = false;
        state = S_SCAN;
        delay(2000);
      }
      break;

    case S_INIT:
      if (initElm()) {
        state = S_PROBE;
      } else {
        pClient->disconnect();
        state = S_SCAN;
        delay(2000);
      }
      break;

    case S_PROBE:
      setStatus("searching_ecu");
      if (probeEcu()) {
        LOG("ECU conectada com sucesso!");
        setStatus("ok");
        state = S_RUN;
      } else {
        LOG("ECU nao respondeu (verifique se a chave do carro esta ligada). Tentando em 3s...");
        delay(3000);
      }
      break;

    case S_RUN:
      runCycle();
      break;
  }
}
