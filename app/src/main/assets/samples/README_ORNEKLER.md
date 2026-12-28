# PerdeNota — Gerçek Enstrüman Örnekleri Klasör ve Adlandırma Rehberi

Bu uygulama **sentetik/bip sesi kullanmaz**. Yalnızca `app/src/main/assets/samples/<enstrüman>/` klasörüne eklediğiniz gerçek kayıtları, hassas yeniden örnekleme (4-noktalı kübik/Hermite interpolasyon) ve döngü noktalarıyla çalar.

## 1. Klasör Yapısı

```
app/src/main/assets/samples/
├── samples_manifest.json   ← Tüm kök frekanslar, döngü noktaları ve kazanç ayarları
├── README_ORNEKLER.md      ← Bu rehber
├── piano/                  ← Akustik Piyano (Batı)
├── guitar/                 ← Klasik Gitar (Batı)
├── violin/                 ← Keman (Batı, döngü destekli)
├── cello/                  ← Çello (Batı, döngü destekli)
├── ney/                    ← Ney (Türk, döngü destekli)
├── tanbur/                 ← Tanbur (Türk)
├── ud/                     ← Ud (Türk)
└── kanun/                  ← Kanun (Türk)
```

## 2. Önerilen Ses Formatı

- **En iyi performans (düşük gecikme):** WAV (Uncompressed PCM), **16-bit veya 24-bit**, **44100 Hz veya 48000 Hz**, **mono**.
- Diğer formatlar (`.ogg`, `.flac`): Şu an WAV dosyaları doğrudan sıfır-beklemeli RAM PCM olarak yüklenir; `.ogg`/`.flac` desteği sonraki adımda eklenebilir veya Android `MediaExtractor` ile WAV'a dönüştürülerek konulabilir.
- **Örnek aralığı:** 3–4 yarım seste bir kayıt önerilir (ör. C3, D#3, F#3, A3, C4...). Böylece koma frekansları doğallığını kaybetmeden 1–2 yarım ses esnetilerek tam doğrulukla çalınır.
- **Başlangıç sessizliği:** Kayıtların başındaki boşluğu (silence) kesin; ilk ses dalgası 0–2 ms içinde başlasın.

## 3. Dosya Adlandırma Kuralı

`<enstrüman>_<nota><oktav>[_s veya _f][_v1].wav`

Örnekler:
- `piano_c3.wav`, `piano_eb3.wav`, `piano_fs3.wav`, `piano_a3.wav`, `piano_c4.wav`
- `guitar_e2.wav`, `guitar_a2.wav`, `guitar_d3.wav`, `guitar_g3.wav`, `guitar_b3.wav`, `guitar_e4.wav`
- `violin_g3.wav`, `violin_b3.wav`, `violin_d4.wav`, `violin_f4.wav`, `violin_a4.wav`
- `ney_g4.wav`, `ney_b4.wav`, `ney_d5.wav`, `ney_f5.wav`, `ney_a5.wav`
- `tanbur_d3.wav`, `tanbur_g3.wav`, `tanbur_a3.wav`, `tanbur_c4.wav`, `tanbur_d4.wav`

Türkçe/Arapça veya boşluk karakteri kullanmayın; yalnızca küçük harf, rakam ve alt çizgi (`_`) kullanın.

## 4. `samples_manifest.json` Örneği

Dosyaları klasöre bıraktıktan sonra `samples_manifest.json` içinde ilgili enstrümanın `"samples"` dizisine ekleyin:

```json
{
  "file": "ney_g4.wav",
  "rootHz": 391.995,
  "rootMidi": 67,
  "loopStartFrame": 22050,
  "loopEndFrame": 110250,
  "crossfadeFrames": 4096,
  "gain": 0.95
}
```

### Alan Açıklamaları
- `file`: Klasör içindeki dosya adı (ör. `"piano_c4.wav"`).
- `rootHz`: Kaydın **gerçek ölçülmüş** temel frekansı (Hz). Koma hassasiyeti için akort cihazıyla ölçülen gerçek değeri girmeniz önerilir.
- `rootMidi`: Referans MIDI notası (bilgi amaçlı, opsiyonel).
- `loopStartFrame` / `loopEndFrame`: Ney, keman ve çello gibi sürekli ses veren enstrümanlarda sürdürülebilir bölgenin örnek (frame) indeksleri. Döngüsüz enstrümanlarda `null` bırakın.
- `crossfadeFrames`: Döngü geçişinde tıkırtıyı önleyen yumuşak çapraz geçiş uzunluğu (ör. 44100 Hz için `2048`–`8192` frame ≈ 46–185 ms).
- `gain`: Örnek bazlı ses denge katsayısı (`0.1` – `1.5`).

## 5. Koma Frekans Hesabı

Uygulama 53 komalı Holder/Arel-Ezgi-Uzdilek sisteminde her perdeyi şu formülle hesaplar:

```
hedefHz = referansHz × 2^(komaFarkı / 53)
oynatmaHızı = (hedefHz / sample.rootHz) × (sample.sampleRate / çıkışSampleRate)
```

Mevcut enstrüman örnekleri eksikse uygulama sentetik ses üretmez; ilgili enstrümanda uyarı rozeti ve bu rehbere yönlendirme gösterir.
