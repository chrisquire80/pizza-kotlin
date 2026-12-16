# Pizza Kotlin — pilota nativo

Conversione nativa Android dell'app Pizza (PWA v1.7.3, repo `chrisquire80/pizza`).
La PWA resta viva finché la nativa non la eguaglia.

## Stato (16 dicembre 2026)

- **`:engine`** — motore di calcolo Kotlin puro (JVM, nessuna dipendenza Android),
  porting 1:1 di `assets/pizza-math.js` della PWA: impasto (idratazione, sale, olio,
  lievito fresco/LSA/LSI con modello PizzApp), blend due farine e W medio, Biga/Poolish
  con split prefermento/chiusura, temperatura acqua con ghiaccio, peso teglia e
  Pala Romana, catalogo farine con Fioreglut/Royalfibra senza glutine e controllo
  compatibilità, timeline a ritroso con passi specifici senza glutine, nutrizione per
  pizza con condimenti scalati sul peso del panetto, confronto A vs B con preset
  riscalato, salva-impasto, avvisi.
  **21 test JUnit verdi** con casi golden generati eseguendo la PWA in Node:
  preset STG/contemporanea/veloce/Biga/Poolish/Fioreglut, Royalfibra, teglia,
  Pala Romana, nutrizione GF e scalata, timeline GF, clamp identici alla PWA.
- **`:app`** — scheletro Compose Material 3 (tema chiaro/scuro automatico),
  navigazione Calcolatore/Diario/Timer, schermata calcolatore collegata all'engine
  con preset, panetti, idratazione, ingredienti, prefermento, avvisi farina e
  valori nutrizionali. Diario e Timer sono segnaposto dichiarati.
  **Build APK non verificata**: su questa VM non c'è Android SDK e Java non
  attraversa il proxy per scaricare i plugin Gradle; l'engine è stato compilato
  e testato con kotlinc 2.0.21 + JUnit 4.13.2 (JDK 17 Temurin).

## Manca (fasi successive)

1. Diario con foto + import backup JSON della PWA (Room)
2. Timer multipli con servizio in foreground, promemoria lievitazione e impasto
   del venerdì (WorkManager)
3. Widget home (Glance), registro temperature, preset personali, lista spesa
4. Confronto A vs B in UI, condivisione ricetta, changelog in app

## Build in Android Studio

Apri questa cartella in Android Studio (JDK 17, SDK 36), lascia sincronizzare
Gradle e lancia `:app`. Test engine: `./gradlew :engine:test`.
