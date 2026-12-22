# Google Play publication checklist — SpesaFissa
# Checklist pubblicazione Google Play — SpesaFissa

Developer / Sviluppatore: **Nicola Palo** — Package: `it.casachiara.app` (unchanged / invariato) — Kit date / Data kit: **22 December 2026 / 22 dicembre 2026**

Bilingual checklist: English first (default language), Italian translation below.
Checklist bilingue: prima l'inglese (lingua predefinita), sotto la traduzione italiana.

Confirmed decisions / Decisioni confermate:
- **Free** app, distribution in **Italy** / app **gratuita**, distribuzione in **Italia**.
- Privacy policy hosted on the **user's web space** / privacy policy sullo **spazio web dell'utente**.
- Default language **English (en-US)**, translation **Italian (it-IT)** / lingua predefinita **inglese (en-US)**, traduzione **italiano (it-IT)**.
- Package unchanged: `it.casachiara.app` / package invariato: `it.casachiara.app`.
- Account created **before 2023**: the 12 testers / 14 days requirement **does not apply** / account creato **prima del 2023**: il requisito 12 tester / 14 giorni **non si applica**.

---

## Part 1 — English (default language)

### 1. Play Console account

- [ ] Complete registration, identity verification and the required tax data.
- [ ] Set the public developer name as **Nicola Palo**, if it matches the account data.
- [ ] Enter a valid contact email and decide whether it must be public.
- [ ] Check whether the account is **personal** or **organization**.

Note on closed testing (conditional): the requirement of a closed test with at least **12 testers active continuously for 14 days** before production access applies **only to new personal accounts created after 13 November 2023**. This account was created before 2023, so the requirement **does not apply**. For accounts subject to it, the following review can take up to seven days or more.

Source: https://support.google.com/googleplay/android-developer/answer/14151465?hl=en

### 2. App creation

- [ ] Create the app with name **SpesaFissa**.
- [ ] Default language: **English (en-US)**; add the **Italian (it-IT)** translation.
- [ ] Proposed category: **Finance**.
- [ ] Price: **Free** — confirmed for Italy.
- [ ] Upload the AAB: the package `it.casachiara.app` is read from the file.

### 3. Store listing

Use `01-scheda-store.md` (English part for en-US, Italian part for it-IT):

- [ ] App name: SpesaFissa (same in both languages).
- [ ] Short description: max 80 characters per language (EN 65, IT 77).
- [ ] Full description: max 4000 characters per language (EN 947, IT 1026).
- [x] Support email configured: nk.plo026@gmail.com.
- [ ] Public privacy policy URL.
- [ ] Icon: 32-bit PNG with alpha (RGBA), 512 × 512 px, max 1024 kB, no text: `assets/icona-512.png`.
- [ ] Feature graphic: 24-bit PNG, 1024 × 500 px — EN variant `assets/immagine-primo-piano-1024x500-en.png` and IT variant `assets/immagine-primo-piano-1024x500-it.png`. Graphic assets can be localized per language: upload the EN variant in the English listing and the IT variant in the Italian one; users who use other languages see the default language (English) assets.
- [ ] At least two real phone screenshots: `screenshots/` folder.

Official requirements: https://support.google.com/googleplay/android-developer/answer/9866151?hl=en
Localization: https://support.google.com/googleplay/android-developer/answer/9844778?hl=en

### 4. Privacy and content

- [x] Contact email inserted in `02-privacy-policy.html` (bilingual page: English visible by default, Italian automatic when the browser language is Italian).
- [ ] Publish the file on your web space: public, stable page, not editable by visitors; do not use a PDF.
- [ ] Enter the URL in Play Console.
- [ ] Add a privacy policy link inside the app: currently missing.
- [ ] Fill in Data safety using `03-data-safety-e-contenuti.md`.
- [ ] Declare no ads and no in-app purchases.
- [ ] Complete audience, content rating questionnaire and reviewer access.

User data rules: https://support.google.com/googleplay/android-developer/answer/10144311?hl=en

### 5. Signing and release artifact

Current state:
- Signed candidate `release/SpesaFissa-0.1.0-1.aab` and signed APK are built and verified.
- versionName `0.1.0`, versionCode `1`.
- minSdk 26, targetSdk 37: above the minimum API 36 required for new apps in December 2026.
- `arm64-v8a`, `armeabi-v7a`, `x86` and `x86_64` are present.

Completed:
- [x] Create an upload key and configure Gradle without putting passwords or keystores in the project.
- [x] Generate and verify a signed candidate AAB and APK.

To do:

- [ ] Keep a secure backup of the upload key and its password.
- [ ] Activate Play App Signing during the first release.
- [ ] Add the in-app privacy policy link, increment versionCode and rebuild the final signed AAB.
- [ ] Do not change versionName without incrementing versionCode.

Target API requirements: https://developer.android.com/google/play/requirements/target-sdk

Play App Signing: https://support.google.com/googleplay/android-developer/answer/9842756

### 6. Closed test

- [ ] Upload the signed AAB to the **Closed testing** track.
- [ ] Fill in the release notes with `05-guida-tester.md` (EN + IT versions).
- [ ] Create a tester list with valid email addresses.
- [ ] Send the participation link and the instructions.
- [ ] Collect feedback on installation, reminders, advance payments and CSV.
- [ ] Fix any issues and upload a new version with a higher versionCode.

Conditional note (new personal accounts only): for personal accounts created after 13 November 2023, Google requires at least 12 testers active without interruption for 14 days before production access. This account predates 2023, so this step is **not required** here.

### 7. Production

- [ ] Complete all the configuration required by the Dashboard.
- [ ] If **Production** is available, create and review the production release: this pre-2023 account is not subject to the 12 testers / 14 days requirement.
- [ ] If Console instead shows **Request production access**, answer the questions about testers, feedback, app readiness and expected behavior.
- [ ] Submit the release for Google review only when the signed AAB, store listing, privacy policy and declarations are complete.

### Information needed from you

1. Account type: personal or organization.
2. Public privacy policy URL, after publishing the file on your web space.
3. Secure backup of the upload key and Play App Signing activation.
4. Optional website.

Already confirmed: free app in Italy; privacy policy on your web space; package `it.casachiara.app` unchanged; developer name Nicola Palo; English default + Italian translation; account predates 2023 (12/14 requirement not applicable).

---

## Parte 2 — Italiano (traduzione)

### 1. Account Play Console

- [ ] Completare registrazione, verifica dell'identità e dati fiscali richiesti.
- [ ] Impostare il nome sviluppatore pubblico come **Nicola Palo**, se corrisponde ai dati dell'account.
- [ ] Inserire un'email di contatto valida e decidere se deve essere pubblica.
- [ ] Verificare se l'account è **personale** o **organizzazione**.

Nota sul test chiuso (condizionata): il requisito di un test chiuso con almeno **12 tester attivi ininterrottamente per 14 giorni** prima dell'accesso in produzione si applica **solo ai nuovi account personali creati dopo il 13 novembre 2023**. Questo account è stato creato prima del 2023, quindi il requisito **non si applica**. Per gli account soggetti al requisito, la successiva revisione può richiedere fino a sette giorni o più.

Fonte: https://support.google.com/googleplay/android-developer/answer/14151465?hl=it

### 2. Creazione dell'app

- [ ] Creare l'app con nome **SpesaFissa**.
- [ ] Lingua predefinita: **Inglese (en-US)**; aggiungere la traduzione **Italiano (it-IT)**.
- [ ] Categoria proposta: **Finanza**.
- [ ] Prezzo: **Gratuita** — confermata per l'Italia.
- [ ] Caricare l'AAB: il package `it.casachiara.app` viene letto dal file.

### 3. Scheda dello Store

Usare `01-scheda-store.md` (parte inglese per en-US, parte italiana per it-IT):

- [ ] Nome app: SpesaFissa (uguale in entrambe le lingue).
- [ ] Descrizione breve: massimo 80 caratteri per lingua (EN 65, IT 77).
- [ ] Descrizione completa: massimo 4000 caratteri per lingua (EN 947, IT 1026).
- [x] Email di supporto configurata: nk.plo026@gmail.com.
- [ ] URL pubblico della privacy policy.
- [ ] Icona: PNG 32 bit con alfa (RGBA), 512 × 512 px, massimo 1024 kB, senza testo: `assets/icona-512.png`.
- [ ] Immagine in primo piano: PNG 24 bit, 1024 × 500 px — variante EN `assets/immagine-primo-piano-1024x500-en.png` e variante IT `assets/immagine-primo-piano-1024x500-it.png`. Le risorse grafiche possono essere localizzate per lingua: caricare la variante EN nella scheda inglese e la variante IT in quella italiana; chi usa altre lingue vede le risorse della lingua predefinita (inglese).
- [ ] Almeno due screenshot telefono reali: cartella `screenshots/`.

Requisiti ufficiali: https://support.google.com/googleplay/android-developer/answer/9866151?hl=it
Localizzazione: https://support.google.com/googleplay/android-developer/answer/9844778?hl=it

### 4. Privacy e contenuti

- [x] Email di contatto inserita in `02-privacy-policy.html` (pagina bilingue: inglese visibile di default, italiano automatico quando la lingua del browser è l'italiano).
- [ ] Pubblicare il file sullo spazio web dell'utente: pagina pubblica, stabile e non modificabile dai visitatori; non usare un PDF.
- [ ] Inserire l'URL in Play Console.
- [ ] Aggiungere nell'app un collegamento alla privacy policy: attualmente manca.
- [ ] Compilare Data safety usando `03-data-safety-e-contenuti.md`.
- [ ] Dichiarare assenza di annunci e acquisti in-app.
- [ ] Completare pubblico, questionario di classificazione dei contenuti e accesso per i revisori.

Norme sui dati utente: https://support.google.com/googleplay/android-developer/answer/10144311?hl=it

### 5. Firma e artefatto di release

Stato attuale:
- Sono compilati e verificati il candidato firmato `release/SpesaFissa-0.1.0-1.aab` e l’APK firmato.
- versionName `0.1.0`, versionCode `1`.
- minSdk 26, targetSdk 37: superiore al minimo API 36 richiesto per le nuove app a dicembre 2026.
- Sono presenti `arm64-v8a`, `armeabi-v7a`, `x86` e `x86_64`.

Completato:
- [x] Creare una chiave di upload e configurare Gradle senza inserire password o keystore nel progetto.
- [x] Generare e verificare un AAB e un APK candidati firmati.

Da fare:

- [ ] Conservare una copia di backup sicura della chiave di upload e della password.
- [ ] Attivare Play App Signing durante la prima release.
- [ ] Aggiungere il collegamento alla privacy policy dentro l’app, incrementare versionCode e ricompilare l’AAB firmato definitivo.
- [ ] Non cambiare versionName senza incrementare versionCode.

Requisiti target API: https://developer.android.com/google/play/requirements/target-sdk

Play App Signing: https://support.google.com/googleplay/android-developer/answer/9842756

### 6. Test chiuso

- [ ] Caricare l'AAB firmato nel canale **Test chiuso**.
- [ ] Compilare le note di release con `05-guida-tester.md` (versioni EN + IT).
- [ ] Creare una lista di tester con indirizzi email validi.
- [ ] Inviare il link di partecipazione e le istruzioni.
- [ ] Raccogliere feedback su installazione, promemoria, pagamenti anticipati e CSV.
- [ ] Correggere eventuali problemi e caricare una nuova versione con versionCode maggiore.

Nota condizionata (solo nuovi account personali): per gli account personali creati dopo il 13 novembre 2023 Google richiede almeno 12 tester attivi senza interruzioni per 14 giorni prima dell'accesso in produzione. Questo account è precedente al 2023, quindi questo passaggio **non è richiesto** qui.

### 7. Produzione

- [ ] Completare tutta la configurazione richiesta dalla Dashboard.
- [ ] Se **Produzione** è disponibile, creare e controllare la release di produzione: per questo account precedente al 2023 non vale il requisito di 12 tester / 14 giorni.
- [ ] Se la Console mostra invece **Richiedi accesso alla produzione**, rispondere alle domande su tester, feedback, prontezza dell'app e comportamento previsto.
- [ ] Inviare la release alla revisione Google solo quando AAB firmato, scheda store, privacy policy e dichiarazioni sono completi.

### Dati che servono da te

1. Tipo di account: personale o organizzazione.
2. URL pubblico della privacy policy, dopo la pubblicazione del file sul tuo spazio web.
3. Backup sicuro della chiave di upload e attivazione di Play App Signing.
4. Eventuale sito web.

Già confermati: app gratuita in Italia; privacy policy sul tuo spazio web; package `it.casachiara.app` invariato; nome sviluppatore Nicola Palo; inglese predefinito + traduzione italiana; account precedente al 2023 (requisito 12/14 non applicabile).
