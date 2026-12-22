# SpesaFissa — cartella di pubblicazione

Aggiornata il 22 dicembre 2026.

## Cosa contiene

- `01-scheda-store.md`: testi Play in inglese (predefinito) e italiano.
- `02-privacy-policy.html`: privacy bilingue; inglese di default, italiano automatico se il browser è in italiano.
- `03-data-safety-e-contenuti.md`: risposte proposte per Data safety, contenuti e permessi.
- `04-checklist-pubblicazione.md`: checklist EN/IT per Play Console.
- `05-guida-tester.md`: note di release e istruzioni per i tester EN/IT.
- `assets/icona-512.png`: icona Play 512 × 512 RGBA.
- `assets/immagine-primo-piano-1024x500-en.png` e `...-it.png`: grafiche localizzate 1024 × 500 RGB.
- `release/SpesaFissa-0.1.0-1.aab`: AAB firmato e verificato, candidato per Play.
- `release/SpesaFissa-0.1.0-1.apk`: APK firmato per installazione Android diretta.
- `release/release-info.txt`: hash, certificato e risultati delle verifiche delle firme.
- `screenshots/`: cartella predisposta per gli screenshot reali.

## File firmati, ma release non ancora definitiva

La chiave di upload è stata creata e l’AAB supera le verifiche di firma. Tuttavia manca ancora il collegamento alla privacy policy dentro l’app. Quando verrà aggiunto, bisogna incrementare `versionCode`, ricompilare e sostituire l’AAB in `release/`.

Non caricare la build attuale se effettuerai quella modifica: Play Console deve ricevere l’ultima build, non questo candidato.

## Passi ancora necessari

1. **Sbloccare il telefono** e rieseguire i tre test Compose bloccati dalla schermata di blocco; catturare poi almeno due screenshot reali in inglese e italiano.
2. **Pubblicare `02-privacy-policy.html`** sullo spazio web dell’utente e annotare l’URL pubblico. L’email di contatto è già inserita.
3. **Aggiungere il collegamento alla privacy policy dentro l’app**, poi incrementare `versionCode` e generare una nuova release firmata. Gradle è già configurato per usare la chiave locale.
4. **Conservare il backup della chiave** in una cartella esterna al repository e copiarlo su un supporto sicuro. Non includere keystore o `signing.properties` nel kit Play.
5. **Attivare Play App Signing** in Play Console e completare tipo account, scheda EN/IT, Data safety, contenuti, classificazione e paesi.
6. **Caricare soltanto l’AAB firmato definitivo** nel canale scelto e inviare la release alla revisione.

## Verifiche già eseguite

- Build debug, release e AAB riuscite; lint vital della release riuscito.
- 15 test JVM verdi.
- Lint debug: 0 errori; restano warning non bloccanti.
- 30 test strumentati avviati: 27 verdi, 3 da rieseguire perché il telefono era bloccato (`MainActivityTest` 2 e `HistoryScreenTest` 1). I 2 nuovi `LocalizationTest` sono verdi.
- AAB: `jar verified`. APK: firma schema v2 valida, un firmatario `CN=Nicola Palo`, RSA 3072.
- Risorse: 263 chiavi inglesi e 262 italiane corrispondenti; `app_name` è volutamente non traducibile. Nessuna divergenza nei segnaposto di formato o nelle quantità plurali tra EN e IT.
- Package invariato: `it.casachiara.app`.
- Nome visibile: `SpesaFissa`; versionName `0.1.0`, versionCode `1`, minSdk 26, targetSdk 37.
- ABIs: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`.
- Header, token, date e ricorrenze del CSV legacy sono invariati per mantenere la compatibilità dei backup.

## Nota sul package e sugli ID interni

Il package e gli identificatori tecnici `casachiara` sono stati conservati intenzionalmente per non staccare l’app dai dati esistenti e non rompere database, preferenze, promemoria e CSV. Il brand visibile ovunque è **SpesaFissa**.
