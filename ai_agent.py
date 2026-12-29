import os
import glob
import json
import urllib.request
import urllib.error

API_KEY = os.environ.get("GEMINI_API_KEY", "").strip()

def read_file_safe(path, max_chars=4000):
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8", errors="ignore") as f:
            return f.read()[:max_chars]
    return "Dosya bulunamadi."

# 1. Verileri Topla (Kaynak Kod, Surefire Test Raporlari, JaCoCo Kapsama Verisi)
service_code = read_file_safe("src/main/java/com/etutrezarv/service/RezervasyonService.java")
if service_code == "Dosya bulunamadi.":
    java_files = glob.glob("src/main/java/**/*.java", recursive=True)
    service_code = "\n\n".join([read_file_safe(p, 2000) for p in java_files[:3]])

jacoco_csv = read_file_safe("target/site/jacoco/jacoco.csv", 2000)
surefire_files = glob.glob("target/surefire-reports/*.xml")
test_summaries = "\n".join([read_file_safe(f, 1500) for f in surefire_files])

prompt = f"""
Sen bir Yazilim Dogrulama ve CI/CD AI Agent'isin. Asagidaki EtutRezerv Spring Boot projesinin test sonuclarini, JaCoCo kod kapsama verilerini ve kaynak kodunu analiz et:

1. Kaynak Kod:
{service_code}

2. Test Sonuclari (Surefire XML):
{test_summaries}

3. JaCoCo Kod Kapsama (CSV):
{jacoco_csv}

Gorevin:
- Testlerde hata varsa kok nedenini bul ve duzeltme kodu (Self-Healing Fix) oner.
- JaCoCo kapsama oranini degerlendir ve eksik edge-case varsa belirt.
- Raporun en son satirina sadece su kararlardan birini yaz:
  VERDICT: PASS  (eger tum testler basarili ve kod deploy'a uygunsa)
  VERDICT: FAIL  (eger kritik hata veya test basarisizligi varsa)
"""

if not API_KEY:
    print("[HATA] GEMINI_API_KEY ortam degiskeni bulunamadi!")
    exit(1)

url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key={API_KEY}"
payload = json.dumps({"contents": [{"parts": [{"text": prompt}]}]}).encode("utf-8")
req = urllib.request.Request(url, data=payload, headers={"Content-Type": "application/json"})

try:
    with urllib.request.urlopen(req, timeout=45) as resp:
        data = json.loads(resp.read().decode("utf-8"))
        report = data["candidates"][0]["content"]["parts"][0]["text"]
except urllib.error.HTTPError as e:
    print(f"[AI AGENT API HATASI] HTTP {e.code}: {e.read().decode('utf-8', errors='ignore')}")
    exit(1)

with open("ai-agent-report.md", "w", encoding="utf-8") as f:
    f.write("# EtutRezerv CI/CD AI Agent Analiz Raporu\n\n" + report)

print("================ AI AGENT ANALIZ RAPORU ================")
print(report)
print("========================================================")

if "VERDICT: FAIL" in report:
    print("[AI AGENT] Kalite kapisi gecilemedi. Deploy durduruldu!")
    exit(1)

print("[AI AGENT] Kalite kapisi onaylandi (VERDICT: PASS). Deploy asamasina geciliyor...")