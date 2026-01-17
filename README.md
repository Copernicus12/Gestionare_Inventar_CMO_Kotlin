# Stock Pulse

Aplicatia "Stock Pulse" te ajuta sa monitorizezi stocul unui magazin de haine intr-un mod intuitiv si organizat. Totul porneste de la autentificare, iar fiecare utilizator vede doar optiunile relevante pentru rolul sau. Odata intrat in aplicatie, ai in fata lista completa de produse pe care o poti cauta, sorta sau filtra rapid. In plus, aplicatia semnaleaza instant produsele cu stoc scazut si iti pune la dispozitie actiuni directe: adaugare cantitati, scadere din inventar, stergere sau plasare comenzi de restock.

Pe langa monitorizarea clasica, aplicatia include un sistem de audit RFID, astfel incat poti verifica rapid daca stocul real corespunde cu evidenta. Fiecare audit ramane in istoric pentru verificari ulterioare si trasabilitate.

Aplicatia ofera si module dedicate pentru restock si urmarirea livrarilor, cu notificari despre progres si actualizari automate ale cantitatilor cand o comanda ajunge la destinatie. Exista o zona separata de vanzari si istoric, unde se vad toate iesirile din stoc (vanzari, transferuri), pentru o imagine clara asupra evolutiei produselor.

Pentru analiza, sectiunea de analytics arata distributia stocurilor si evolutia din ultimele sapte zile. Rapoartele pot fi generate rapid in CSV sau PDF si pot fi programate zilnic, saptamanal sau lunar. Administratorii au acces la un ecran dedicat pentru managementul utilizatorilor, unde pot crea conturi de manager sau angajat, fiecare cu restrictiile sale.

Din punct de vedere tehnic, aplicatia foloseste Firebase Firestore pentru conturi, stocuri, istorice si comenzi, dar poate functiona si offline cu SharedPreferences si stocare locala. Exista actualizari in fundal pentru alerte de stoc mic si rapoarte programate, iar comenzile sunt urmarite printr-un serviciu in prim-plan cu notificari persistente. Un detaliu util este detectia scuturarii prin accelerometru pentru refresh rapid al datelor.

## Tehnologii si biblioteci

- Android nativ cu Kotlin
- AndroidX (Activity, RecyclerView, ConstraintLayout, Lifecycle)
- Material Components pentru interfata
- Coroutines pentru operatii asincrone
- WorkManager pentru taskuri programate
- Firebase Firestore + Firebase Analytics
- MPAndroidChart pentru grafice
- Gson pentru serializare JSON
- Export rapoarte CSV/PDF
- Notification Channels pentru notificari
- Retrofit + OkHttp (client HTTP, logging, conversie JSON)
