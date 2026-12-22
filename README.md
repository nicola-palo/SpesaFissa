# SpesaFissa

App Android offline per gestire pagamenti ricorrenti e scadenze di casa. I dati restano sul dispositivo; export e import CSV avvengono solo su richiesta dell’utente.

## Funzionalità

- Pagamenti ricorrenti con importo, categoria, frequenza e promemoria.
- Pagamenti segnati come pagati, anche in anticipo.
- Home, agenda, storico mensile e totale delle spese.
- Export e import CSV compatibili con i backup precedenti.
- Tema chiaro e scuro.
- Interfaccia in italiano o inglese in base alla lingua del dispositivo; per le altre lingue viene usato l’inglese.

## Struttura

- `android/`: app Kotlin e Jetpack Compose.
- `play-store/`: testi, privacy policy e risorse per Google Play.
- `mock.html`, `mock.css`, `mock.js`: prototipo iniziale dell’interfaccia.

## Compilazione

Servono Android Studio, JDK 17 e Android SDK 37.

```bash
cd android
./gradlew assembleDebug
```

La firma della release usa una configurazione locale non inclusa nel repository. Keystore, password e file `local.properties` non devono essere pubblicati.

## Privacy

La privacy policy bilingue è in `play-store/02-privacy-policy.html`.

## Licenza

Il progetto è distribuito con **MIT + NO CLAUDE License (MITNC-1.0)**. Il testo completo è in `LICENSE.md`; il riferimento ufficiale è <https://github.com/the-shop/mitnc>.

Questa licenza è **source-available**, non open source secondo OSI/FSF, perché contiene un’esclusione specifica per Anthropic PBC.
