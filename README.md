# penki

Android programėlė mokytojams: po kiekvienos pamokos įvertinamas **klasės elgesys (mikroklimatas) nuo 1 iki 5**,
neprivalomai pridedamas komentaras. Duomenys saugomi **Supabase** (Postgres + prisijungimas + RLS),
administratorius mato visų mokytojų vertinimus ir **tik jis gali pakviesti mokytojus**.

Sąsaja – lietuvių kalba, dizainas – **Material You (Material 3)** su tamsiai žalios ir smėlio palete.

## Aprašymas

Trumpai: **penki – mokytojo dienoraštis klasei. Viena pamoka, vienas balas, viena pastaba.**

- **Dizainas** – Material You tonaliniai paviršiai: tamsiai žalia (miško) pagrindinė spalva,
  smėlio (beige) fonas ir kortelės, žalvaris – smulkiems akcentams. Šviesi ir tamsi tema
  naudoja tuos pačius spalvų tonus, todėl abu režimai atrodo vienodai.
- **Tikslas** – per kelias sekundes po pamokos užfiksuoti klasės elgesį, kol įspūdis šviežias.
- **Kam** – mokyklos mokytojams (vertina) ir administratoriui (kviečia, tvarko tvarkaraštį, mato statistiką).
- **Kur saugomi duomenys** – Supabase (Postgres), prieiga ribojama RLS taisyklėmis; telefone lieka tik sesija
  ir pamokų laikai priminimams.

## Atsisiuntimas

Naujausią APK rasite puslapyje [Releases](https://github.com/er1-cc/penki/releases):

- [penki-2.5.apk](https://github.com/er1-cc/penki/releases/latest) – naujausia versija: darbas be interneto,
  klasių tendencijos, CSV eksportas, supažindinimas, planšetės išdėstymas. Pasirašyta **release raktu**.
- [penki-2.4.apk](https://github.com/er1-cc/penki/releases) – admin panelėje pridėtas demo režimas.
- [penki-2.3.apk](https://github.com/er1-cc/penki/releases) – pataisytas tamsios temos tekstas ir kontrastas.
- Senesnės versijos (`1.0`–`2.2`) taip pat paskelbtos to paties puslapio archyve.

> **Svarbu diegiant 2.5:** ji pasirašyta nauju release raktu. Android neleis jos uždėti ant
> senesnės (debug) versijos. Pirmiausia pašalinkite seną „penki“ programą, tada įdiekite 2.5.
> Duomenys saugomi serveryje, todėl po prisijungimo jie vėl matomi.

Programėlė pati pasitikrina `version.json` ir pasiūlo atsisiųsti naujinį – pranešimas viršuje
dingsta pats po 10 sekundžių. Patikra atliekama atidarius programą, bet ne dažniau kaip kartą
per valandą. Administratorius gali priversti patikrinti iškart: **Admin → Debug → „Tikrinti
naujinimų dabar“**.

## Funkcijos

- **Mokytojas**
  - pamokų sąrašas šiandien (1–7 pamokos, standartiniai laikai),
  - vertinimas 1–5 (1 – labai blogas, 5 – labai geras) + neprivalomas komentaras –
    Material You lange, kuriame klasė pasiūloma pagal tvarkaraštį,
  - dienos suvestinė su progreso žiedu ir pamokų kortelėmis,
  - pastabos: 5 balams laukas lieka sulenktas, 4 ir mažiau – atsiveria automatiškai,
  - klasės pasirinkimas, tos pačios pamokos vertinimo keitimas,
  - savo vertinimų istorija.
- **Administratorius**
  - mokytojų sąrašas: patvirtinimas, aktyvavimas / išjungimas, administratoriaus teisių suteikimas,
  - **mokytojo klasės**: kiekvienam mokytojui pažymima, kurias klases jis vertina
    (nepažymėjus – rodomos visos klasės),
  - **pamokų laikai**: kiekvieno mokytojo pamokų pabaigos laikai keičiami atskirai
    (pamokų skaičių galima padidinti iki 10), pakeitimai iškart perplanuoja jo priminimus,
  - **Tvarkaraštis**: vienu mygtuku „Atsiųsti iš naujo“ nuskaitoma paskelbta Google Sheets lentelė –
    sukuriami mokytojai, jų pamokos ir klasės, o administratorius kiekvieną lentelės mokytoją priskiria paskyrai
    (arba tai padaroma automatiškai pagal vardą ir pavardę),
  - **Google Sheets**: nustatomas dokumento ID, lapo vardas ir pasirenkama, ar kiekvienam mokytojui kurti atskirą lapą; vertinimas eksportuojamas serverio funkcija,
  - **kvietimai**: sukuriamas vienkartinis 6 simbolių kodas konkrečiam el. paštui (galioja 14 d.),
  - klasių sąrašo valdymas,
  - statistika: bendras vidurkis, vidurkiai pagal klases ir mokytojus, naujausi komentarai,
  - **demo režimas**: vienu jungikliu rodomi pavyzdiniai mokytojai, klasės, vertinimai ir
    atsiliepimai – be serverio pakeitimų (žr. 7 skyrių),
  - **debug meniu**: eksperimentinės paskyros, atsitiktinių vertinimų generavimas, diagnostika,
    bandomieji pranešimai, testinių duomenų trynimas (žr. 7 skyrių),
  - **tendencijos**: kiekvienos klasės keturių savaičių stulpeliai ir rodyklė, ar vidurkis kilo,
  - **CSV eksportas**: pasirenkamas laikotarpis ir failas nusiunčiamas per „Android“ dalijimosi langą.
- **Be interneto**
  - vertinimas išsaugomas telefone ir išsiunčiamas automatiškai, kai atsiranda ryšys,
  - viršuje rodomas skaičius „N laukia“,
  - priminime nurodoma klasė pagal tvarkaraštį, o pamokos, kurios tvarkaraštyje nėra, praleidžiamos.
- **Pranešimai**
  - priminimas „Baigėsi N-a pamoka – įvertink klasės elgesį“ iškart pasibaigus pamokai,
  - veikia telefone esant užrakintam ir be interneto (AlarmManager, ne FCM),
  - priminimai atkuriami įjungus telefoną, siunčiami tik darbo dienomis,
  - galima išjungti Nustatymuose.
- **Pirmas paleidimas**
  - trys trumpi supažindinimo ekranai (vertinimas, duomenys, privatumas); tekstą galima
    peržiūrėti vėliau: **Nustatymai → Pagalba**,
  - **Nustatymai → Privatumas** trumpai nurodo, kas saugoma serveryje ir kas telefone.
- **Planšetė**: admin panelėje skirtukai persikelia į kairę, turinys lieka dešinėje.

## Struktūra

```
android/                 Android programa (Kotlin + Jetpack Compose)
  app/src/main/java/lt/penki/
    data/                Supabase REST klientas, modeliai, sesija, pamokų laikai
    notify/              pranešimai (AlarmManager, boot receiver)
    ui/                  ekranai: prisijungimas, vertinimas, admin panelė, nustatymai
supabase/schema.sql      duomenų bazės schema, RLS taisyklės, kvietimo funkcija
artifacts/penki-2.5.apk  naujausias APK (release parašas), Supabase reikšmės jau įrašytos
```

## 1. Supabase paruošimas

1. Susikurk projektą [supabase.com](https://supabase.com/dashboard) (rekomenduojama ES regionas).
2. **SQL Editor → New query** → įklijuok visą `supabase/schema.sql` → **Run**.
   Sukuriamos lentelės `profiles`, `classes`, `invites`, `ratings`, RLS taisyklės ir funkcija `redeem_invite`.
3. **Authentication → Sign In / Providers → Email**: išjunk **Confirm email**
   (kad mokytojas galėtų iš karto prisijungti po registracijos).
4. **Authentication → Users → Add user**: sukurk savo (administratoriaus) paskyrą su el. paštu ir slaptažodžiu.
5. SQL Editor paleisk (pakeisk el. paštą):

   ```sql
   update public.profiles set role = 'admin', active = true
   where email = 'admin@mokykla.lt';
   ```

6. **Settings → API**: nusikopijuok **Project URL** ir **anon public** raktą.
7. (Neprivaloma) SQL Editor paleisk `supabase/stats.sql` – tada tendencijas skaičiuoja
   serveris. Nepaleidus programa skaičiuoja telefone, todėl viskas veikia ir be šio žingsnio.

> Naudok tik `anon` (public) raktą. `service_role` (secret) rakto į programėlę niekada neįrašyk –
> jis apeina visas RLS taisykles, o iš APK jį gali ištraukti bet kas. Jei `service_role` raktas
> kada nors buvo išsiųstas ar įrašytas ne saugioje vietoje, pakeisk jį Supabase:
> **Settings → API → JWT Settings → Generate new keys**.

## 2. Programos prijungimas prie Supabase

**Šiame APK (`artifacts/penki-2.5.apk`) reikšmės jau įrašytos** – projektas
`https://ypnulvhcrhxcfpfbwath.supabase.co` ir `anon` raktas. Paleidus programą iškart rodomas
prisijungimo ekranas, nieko vesti nereikia.

Jei nori naudoti kitą Supabase projektą, pakeisk `android/gradle.properties`:

```properties
penki.supabaseUrl=https://tavo-projektas.supabase.co
penki.supabaseAnonKey=eyJhbGciOi...
```

ir perkompiliuok APK (žr. žemiau). Jei reikšmės tuščios, programa parodys ekraną, kuriame jas
galima įvesti ranka telefone (jos lieka tik tame telefone).

## 3. APK kompiliavimas

Reikia JDK 17 ir Android SDK (platform 34, build-tools 34.0.0).

**Android Studio:** atsidaryk `android/` katalogą ir rinkis *Build → Build Bundle(s)/APK(s) → Build APK(s)*.

**Komandinė eilutė:**

```bash
cd android
./gradlew :app:assembleDebug
# rezultatas: app/build/outputs/apk/debug/app-debug.apk
```

Release versija pasirašoma atskiru raktu (nuo 2.5). Raktas ir jo slaptažodis **niekada
neįtraukiami į git** – `.gitignore` turi `android/keystore/`.

```bash
export PENKI_KEYSTORE_PATH=keystore/penki-release.jks
export PENKI_KEYSTORE_PASSWORD=<slaptažodis>
./gradlew :app:assembleRelease
# rezultatas: app/build/outputs/apk/release/app-release.apk
```

Raktą galima susikurti iš naujo (tik jei jo dar nėra):

```bash
keytool -genkeypair -v -keystore android/keystore/penki-release.jks \
  -alias penki -keyalg RSA -keysize 2048 -validity 10000
```

> **Saugokite `penki-release.jks` ir jo slaptažodį.** Be jų negalėsite išleisti
> atnaujinimo tai pačiai programai – tektų kurti naują programą su kitu ID.

Jei rakto nėra, `assembleRelease` vis tiek veikia, bet pasirašo debug raktu.
Toks APK tinka bandymams, ne „Google Play“.

### Testai ir patikros

```bash
./gradlew :app:testDebugUnitTest   # vienetų testai (analitika, CSV, kontrastas, eilė)
./gradlew :app:assembleDebug       # ar programa susikompiliuoja
```

Tą patį atlieka `.github/workflows/ci.yml` kiekvieną kartą įkeliant į `main`.

## 4. Diegimas telefone

1. Nukopijuok `artifacts/penki-2.5.apk` į telefoną (arba atsiųsk per „Drive“ / el. paštą).
2. Atidaryk failą → Android paprašys leisti diegti iš šio šaltinio → **Leisti**.
3. Pirmą kartą paleidus: įvesk Supabase URL ir anon raktą (jei neįrašei į APK),
   tada prisijunk su administratoriaus paskyra.

APK yra su **debug parašu** – tinka diegti į telefoną ir testuoti, bet ne į „Google Play“.
„Play“ parduotuvei reikia release parašo (`signingConfigs`).

## 5. Darbo eiga mokykloje

1. Administratorius prisijungia → **Admin → Tvarkaraštis**: paspaudžia **Atsiųsti iš naujo** –
   programa nuskaito paskelbtą Google Sheets lentelę, sukuria mokytojus, pamokas ir klases
   (žr. 9 skyrių).
2. **Admin → Tvarkaraštis**: kiekvienam lentelės mokytojui priskiriama paskyra (arba
   **Priskirti pagal vardą**), tada **Taikyti klases** – mokytojams surašomos jų dėstomos klasės.
3. **Admin → Laikai**: pasirenka mokytoją ir nustato tik jo pamokų pabaigos laikus (numatyti 8:45–14:15).
4. **Admin → Kvietimai**: įveda mokytojo el. paštą → gauna 6 simbolių kodą → nusiunčia mokytojui.
5. Mokytojas telefone: **Registruotis su kvietimo kodu** → įveda vardą, el. paštą, slaptažodį ir kodą.
   Paskyra iškart aktyvuojama (kodas vienkartinis, galioja 14 dienų).
6. **Admin → Mokytojai → Klasės (n)**: prireikus klasės tikslinamos ranka.
   Mokytojas mato tik tas klases; jei nieko nepažymėta – visą sąrašą.
7. Po kiekvienos pamokos ateina pranešimas. Paspaudus jį atsidaro vertinimo langas:
   pamoka, klasė, balas 1–5, neprivalomas komentaras.
8. Administratorius **Admin → Statistika** mato visų mokytojų vertinimus ir komentarus.

Jei mokytojas užsiregistravo be kvietimo kodo, paskyra lieka neaktyvi –
ją gali patvirtinti administratorius **Admin → Mokytojai → Patvirtinti mokytoju**.

## 6. Pranešimai ir baterijos taupymas

Pranešimai planuojami telefone, todėl:

- reikia leidimo „Pranešimai“ (Android 13+ programėlė paprašo pati);
- kai kurie gamintojai (Xiaomi, Huawei, Samsung) agresyviai stabdo fonines programas –
  programėlę verta įtraukti į „Neribotas baterijos naudojimas“;
- jei telefonas išjungtas / perkrautas, priminimai atstatomi automatiškai;
- pamokų laikai keičiami **Admin → Laikai** ir saugomi serveryje; telefone jie podėliuojami,
  todėl priminimai veikia ir be interneto (numatytosios reikšmės – `data/Lessons.kt`).

## 7. Demo režimas ir debug meniu (tik administratoriui)

**Admin → Demo** – jungiklis „Demo režimas“. Įjungus rodomi pavyzdiniai duomenys:
4 mokytojai (vienas laukia patvirtinimo), 4 klasės, 12 vertinimų per paskutines 7 dienas,
2 kvietimai ir 2 atsiliepimai. Duomenys laikomi tik telefone – į serverį nieko nesiunčiama,
todėl panelę galima rodyti mokytojams ar mokymuose. Kol režimas įjungtas, visi pakeitimai
(užrašai, trynimai, kvietimai) yra užblokuoti ir parodo pranešimą. Išjungus režimą programa
iškart įkelia tikrus duomenis.

**Admin → Debug** – įrankiai testavimui ir demonstracijai. Visi veiksmai daromi su administratoriaus
sesija per RLS, jokių slaptų raktų programoje nėra.

- **Eksperimentinė paskyra** – sukuriama iškart aktyvi paskyra (vardas, el. paštas, slaptažodis),
  pasirinktinai su administratoriaus teisėmis ir nurodytu kiekiu sugeneruotų vertinimų.
  Jei el. pašto laukas tuščias, sugeneruojamas `testXXXXX@example.com`. Sukūrimas laikinai
  perjungia sesiją, bet administratoriaus sesija automatiškai atstatoma.
- **Generuoti vertinimus** – atsitiktiniai 1–5 balai su komentarais per paskutines 14 dienų
  pasirinktam mokytojui; „Ištrinti jo“ pašalina to mokytojo vertinimus.
- **Pranešimai** – bandomasis pranešimas iškart arba po 5 s, priminimų perplanavimas / atšaukimas.
- **Diagnostika** – serverio adresas, vartotojo ID ir rolė, sesijos galiojimas, pamokų laikai,
  įrašų skaičiai, pranešimų leidimas, programos versija.
- **Pavojingos operacijos** – „Ištrinti visus vertinimus“ ir „Ištrinti visus kvietimus“
  (prašo patvirtinimo, negrįžtama).

## 8. Google Sheets eksportas

1. Google Cloud Console sukurk projektą, įjunk **Google Sheets API** ir sukurk **Service Account**.
2. Service Account skiltyje sukurk JSON raktą. Neįtrauk jo į repo ir niekada neįrašyk į APK.
3. Iš JSON nukopijuok `client_email` reikšmę ir pasidalyk skaičiuokle su tuo adresu, suteikdamas **Editor** teises.
4. Supabase Dashboard → **Project Settings → Edge Functions → Secrets** pridėk paslaptį `GOOGLE_SERVICE_ACCOUNT_JSON`, kaip jos reikšmę įklijuok visą JSON failo turinį. Nesiųsk rakto pokalbyje.
5. Programoje atsidaryk **Admin → Sheets**: įrašyk dokumento ID (šiam projektui jis jau nustatytas), lapo pavadinimą, pasirink bendrą arba atskirą lapą mokytojui, įjunk eksportą ir išsaugok.
6. Po sėkmingo mikroklimato vertinimo serveris įrašys klasę, balą, komentarą, mokytojo vardą, datą ir pamoką į skaičiuoklę. Jei siuntimas nepavyksta, patikrink service-account prieigą ir Supabase funkcijos paslaptį.

> Google raktą saugo tik Supabase Edge Function. Prieš įjungiant eksportą įsitikink, kad `GOOGLE_SERVICE_ACCOUNT_JSON` nustatytas ir skaičiuoklė pasidalyta su service account.

## 9. Tvarkaraštis iš Google Sheets

**Admin → Tvarkaraštis** turi mygtuką **Atsiųsti iš naujo** (refetch). Jis:

1. nuskaito paskelbtą lentelę CSV formatu (numatytoji nuoroda įrašyta, ją galima pakeisti laukelyje);
2. perskaito mokytojus (`Mokytojo pavardė, v.`, `Dalykas`, `Aukl. klasė`, `Kab.`) ir penkių dienų
   pamokų blokus – iš ląstelių išskaitomi klasių kodai (`7b`, `6c1`, `5abcd`, `6bd6c3` ir pan.);
3. serveryje pakeičia mokytojų ir pamokų sąrašą bei sukuria trūkstamas klases;
4. paskyrų priskyrimai išlieka pagal mokytojo vardą ir pavardę, nesikeičiantys per naują atsiuntimą.

Po atsiuntimo:

- **Priskirti paskyrą** – kiekvienam mokytojui pasirenkama paskyra (arba **Priskirti pagal vardą**,
  kai sutampa vardas ir pavardė);
- **Taikyti klases** – pagal tvarkaraštį mokytojo paskyrai surašomos dėstomos klasės;
- mokytojo ekrane prie kiekvienos pamokos atsiranda eilutė **Tvarkaraštis:** su tos dienos klasėmis,
  o vertinimo lange klasė pasiūloma automatiškai.

Lentelė turi būti paskelbta („File → Share → Publish to web“) – tik tada ją galima nuskaityti be prisijungimo.

## 10. Kas nauja 2.5

- **Darbas be interneto.** Jei vertinimo nepavyksta išsiųsti (nėra ryšio), jis lieka telefone,
  rodomas sąraše ir siunčiamas automatiškai paleidus ar atnaujinus programą. Viršuje matomas
  skaičius „N laukia“. Diagnostika rodo „Nesiųsti vertinimai“.
- **Tendencijos.** Admin → Statistika ir mokytojo ekranas rodo keturių savaičių stulpelius ir
  rodyklę, ar klasės vidurkis kilo (▲), krito (▼) ar liko toks pat.
- **CSV eksportas.** Admin → Statistika → pasirenkamas laikotarpis → „Atsisiųsti CSV“.
  Failas (`penki-vertinimai-NUO_IKI.csv`, skirtukas `;`, UTF-8 su BOM) nusiunčiamas per
  „Android“ dalijimosi langą.
- **Supažindinimas ir privatumas.** Pirmą kartą prisijungus rodomi trys trumpi ekranai;
  vėliau juos galima atidaryti per Nustatymai → Pagalba. Nustatymuose yra ir privatumo kortelė.
- **Planšetė.** Kai ekranas platesnis nei 600 dp, admin panelės skirtukai persikelia į kairę.
- **Priminimai pagal tvarkaraštį.** Pranešime nurodoma klasė („3-a pamoka · 7b“), o pamokos,
  kurių tą dieną tvarkaraštyje nėra, nepriminamos.
- **Statistika serveryje.** `supabase/stats.sql` prideda rodinį `class_averages` ir funkciją
  `class_trends`. Jei jos įdiegtos, adminas tendencijas gauna iš serverio; jei ne – skaičiuoja
  telefonas.
- **Release parašas ir testai.** APK pasirašytas release raktu, yra 16 vienetų testų ir CI darbas
  (`.github/workflows/ci.yml`), kuris tikrina testus ir debug APK.

## Apribojimai

- Savaitgaliais priminimai nesiunčiami; priminimų laikai imami iš **Admin → Laikai**, o ne iš tvarkaraščio.
- Tvarkaraštis importuojamas tik mokytojo eilutėms – lentelės eilutės be mokytojo vardo (papildomi dalykai) praleidžiamos.
- Nėra mokyklos prisijungimo per SSO.
- Vertinimas – vienas balsas vienai klasei vienai pamokai per dieną (pakartotinis įrašas atnaujina balą).
- Statistika pagal nutylėjimą skaičiuojama telefone; įkeliama iki 10 000 naujausių vertinimų
  (puslapiais po 1000). Paleidus `supabase/stats.sql`, tendencijas skaičiuoja serveris.
- CSV eksportas ima tuos pačius telefone įkeltus vertinimus (iki 10 000).
- Be interneto vertinimas laukia telefone; jis išsiunčiamas tik atidarius ar atnaujinus programą.
