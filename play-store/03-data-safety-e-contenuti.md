# Data safety, app content and permissions — SpesaFissa
# Data safety, contenuti app e permessi — SpesaFissa

Bilingual document: English first (default language), Italian translation below.
Documento bilingue: prima l'inglese (lingua predefinita), sotto la traduzione italiana.

Package: `it.casachiara.app` (unchanged / invariato) — Developer / Sviluppatore: **Nicola Palo**.

---

## Part 1 — English (default language)

This is a proposal of answers for Play Console, prepared on the release code and manifest reviewed on 22 December 2026. The form must still be re-read in the Console before submission.

### Data safety

#### Data collection

Proposed answer: **No, the app does not collect user data.**

Reason: for Google Play "collecting" means transmitting data off the device. SpesaFissa saves payments, notes and preferences only locally with Room/DataStore and is not configured to send them to external servers.

Official reference: https://support.google.com/googleplay/android-developer/answer/10787469?hl=en — sections "Data collection" and "On-device access/processing".

#### Data sharing

Proposed answer: **No, the app does not share user data with third parties.**

CSV export and import only happen after a specific user action: the user chooses the file and the destination through Android. The same Play guide excludes from sharing the transfers initiated by the user when the user reasonably expects that transfer.

#### Libraries and SDKs

- No analytics, advertising, profiling or crash reporting library is configured.
- Dependencies are AndroidX, Kotlin, Compose, Room, DataStore and WorkManager.
- Before submitting, also check any warnings in the Play SDK Index: the responsibility for the declaration includes libraries.

#### Security practices

- Encryption in transit: not applicable, because the app does not transmit user data to servers.
- Deletion: the user can delete individual payments and uninstall the app; there is no account to delete.
- App cloud backup: disabled.
- Cleartext traffic: disabled.

#### Privacy policy

The public URL of the `02-privacy-policy.html` page must be entered after replacing the email. The page is bilingual: English by default, Italian automatically for browsers with an Italian language. Play rules require a valid privacy policy both in the store listing and inside the app: the in-app link is not present yet and must be added before release. Hosting on the user's web space is confirmed.

### App content

- Ads: **The app does not contain ads**.
- In-app purchases: **No**; Play Billing is not integrated.
- News app: **No**.
- Account and account deletion: **No**, the app does not allow account creation; the account deletion requirement does not apply.
- Target audience: **18 years and over**, to avoid declaring a child audience and the Families obligations. Evaluate the choice in the Console.
- Content rating: complete the questionnaire; for the current content a general audience rating is expected, but the result must be the one returned by Play Console.
- User-generated content and social features: **No**. Names and notes are local and there is no publishing or social sharing feature.
- Financial services: the app **does not grant credit, does not make payments and does not connect to bank accounts**. It only records manually entered reminders and expenses.

### Reviewer access

No login needed. Proposed instructions:

"No account required. To try the app, add a payment from the Add section, enter amount and recurrence, then open it to mark it as paid. Optional reminders can be enabled in Settings. To try data transfer, export a CSV and import it from the Settings section."

If the app interface is in Italian, the section labels are: Aggiungi (Add), Impostazioni (Settings), Segna come pagato (Mark as paid).

### Permissions

Permission requested directly by the app:
- `POST_NOTIFICATIONS`: only for optional local reminders; on Android 13+ the user can deny it.

Permissions added to the final manifest by AndroidX/WorkManager libraries:
- `WAKE_LOCK` and `RECEIVE_BOOT_COMPLETED`: support for scheduled reminders.
- `FOREGROUND_SERVICE`: component included by WorkManager; the app does not start a foreground service for the user.
- `ACCESS_NETWORK_STATE`: included by the libraries; the app does not request `INTERNET` and does not send user data.

No permissions for location, contacts, phone, SMS, camera or microphone.

---

## Parte 2 — Italiano (traduzione)

Questa è una proposta di risposte per Play Console, preparata sul codice e sul manifest di release controllati il 22 dicembre 2026. Il modulo va comunque riletto nella Console prima dell'invio.

### Sicurezza dei dati (Data safety)

#### Raccolta dei dati

Risposta proposta: **No, l'app non raccoglie dati utente.**

Motivo: per Google Play «raccogliere» significa trasmettere dati fuori dal dispositivo. SpesaFissa salva pagamenti, note e preferenze soltanto localmente con Room/DataStore e non è configurata per inviarli a server esterni.

Riferimento ufficiale: https://support.google.com/googleplay/android-developer/answer/10787469?hl=it — sezioni «Raccolta dei dati» e «Accesso/trattamento sul dispositivo».

#### Condivisione dei dati

Risposta proposta: **No, l'app non condivide dati utente con terze parti.**

L'esportazione e l'importazione CSV avvengono solo dopo una specifica azione dell'utente, che sceglie il file e la destinazione tramite Android. La stessa guida Play esclude dalla condivisione i trasferimenti basati su un'azione avviata dall'utente quando l'utente si aspetta ragionevolmente quel trasferimento.

#### Librerie e SDK

- Nessuna libreria di analitica, pubblicità, profilazione o crash reporting è configurata.
- Le dipendenze sono AndroidX, Kotlin, Compose, Room, DataStore e WorkManager.
- Prima dell'invio, controllare anche gli eventuali avvisi nel Play SDK Index: la responsabilità della dichiarazione include le librerie.

#### Pratiche di sicurezza

- Crittografia in transito: non applicabile, perché l'app non trasmette dati utente a server.
- Eliminazione: l'utente può eliminare i singoli pagamenti e disinstallare l'app; non esiste un account da cancellare.
- Backup cloud dell'app: disattivato.
- Traffico in chiaro: disattivato.

#### Privacy policy

Obbligatorio inserire l'URL pubblico della pagina `02-privacy-policy.html` dopo aver sostituito l'email. La pagina è bilingue: inglese di default, italiano automatico per i browser con lingua italiana. Le norme Play richiedono una privacy policy valida sia nella scheda dello Store sia all'interno dell'app: al momento il collegamento in-app non è ancora presente e va aggiunto prima della release. L'hosting sullo spazio web dell'utente è confermato.

### Contenuti dell'app

- Annunci: **L'app non contiene annunci**.
- Acquisti in-app: **No**; non è integrata Play Billing.
- News app: **No**.
- Account e cancellazione account: **No**, l'app non consente la creazione di account; il requisito della cancellazione account non è quindi applicabile.
- Pubblico proposto: **18 anni e oltre**, per evitare di dichiarare un pubblico minorile e gli obblighi Families. Valutare la scelta nella Console.
- Classificazione dei contenuti: completare il questionario; per i contenuti attuali è attesa una classificazione adatta a un pubblico generale, ma il risultato deve essere quello restituito da Play Console.
- Contenuti generati dagli utenti e condivisioni sociali: **No**. Nomi e note sono locali e non esiste una funzione di pubblicazione o condivisione sociale.
- Servizi finanziari: l'app **non concede crediti, non esegue pagamenti e non si collega a conti bancari**. Registra soltanto promemoria e spese inserite manualmente.

### Accesso per i revisori

Non serve effettuare il login. Istruzioni proposte:

"Nessun account richiesto. Per provare l'app, aggiungi un pagamento dalla sezione Aggiungi, indica importo e ricorrenza, poi aprilo per segnarlo come pagato. I promemoria facoltativi si attivano in Impostazioni. Per provare il trasferimento dati, esporta un CSV e importalo dalla sezione Impostazioni."

### Permessi

Permesso richiesto direttamente dall'app:
- `POST_NOTIFICATIONS`: solo per i promemoria locali facoltativi; su Android 13+ l'utente può negarlo.

Permessi aggiunti nel manifest finale dalle librerie AndroidX/WorkManager:
- `WAKE_LOCK` e `RECEIVE_BOOT_COMPLETED`: supporto all'esecuzione dei promemoria pianificati.
- `FOREGROUND_SERVICE`: componente incluso da WorkManager; l'app non avvia un servizio in primo piano per l'utente.
- `ACCESS_NETWORK_STATE`: incluso dalle librerie; l'app non richiede `INTERNET` e non invia i dati dell'utente.

Non sono presenti permessi per posizione, contatti, telefono, SMS, fotocamera o microfono.
