# MovieRoulette – III etapas

MovieRoulette – filmų rekomendavimo sistema, padedanti individualiems naudotojams ir jų grupėms išsirinkti filmą pagal pateiktus pageidavimus.

Sistema realizuota naudojant SaaS architektūrą, kurioje skirtingos organizacijos turi atskirus naudotojus, kambarius ir rekomendavimo nustatymus.

## 1. Sistemos funkcionalumas

- Naudotojų prisijungimas ir atsijungimas.
- ADMIN ir MEMBER naudotojų rolės.
- Organizacijų duomenų izoliacija.
- 1000 filmų katalogas su puslapiavimu.
- Individualios TOP 3 filmų rekomendacijos.
- Individuali filmų ruletė.
- Grupinių kambarių kūrimas ir prisijungimas naudojant kambario kodą.
- Dalyvių pasiruošimo būsenos ir filmų pageidavimų pateikimas.
- Grupinės TOP 3 filmų rekomendacijos.
- Bendra grupės ruletė, kurios rezultatas vienodas visiems kambario dalyviams.
- Organizacijos rekomendavimo svorių keitimas.
- Kambarių, pageidavimų ir ruletės rezultatų saugojimas duomenų bazėje.

## 2. Naudojamos technologijos

| Technologija | Paskirtis |
|---|---|
| Java 21 | Pagrindinė programavimo kalba |
| Spring Boot 4 | Serverio aplikacija |
| Spring Security | Autentifikacija ir prieigos kontrolė |
| Spring Data JPA / JDBC | Darbas su duomenų baze |
| MySQL 8 | Duomenų saugojimas |
| HTML, CSS, JavaScript | Web naudotojo sąsaja |
| REST API | Kliento ir serverio komunikacija |
| Docker Compose | Sistemos paleidimas |
| Maven | Projekto kompiliavimas |
| JUnit | Automatiniai Java testai |
| Python 3 | Greitaveikos ir SaaS bandymai |

## 3. Sistemos paleidimas

### Reikalavimai

Sistemos paleidimui reikalinga:

- Docker Desktop su Docker Compose V2.
- Git (jeigu projektas atsisiunčiamas klonuojant repozitoriją).

Papildomai automatiniams testams reikalinga:

- Java 21.
- Python 3.

Maven Wrapper pateikiamas kartu su projektu.

### Projekto atsisiuntimas

```powershell
git clone https://github.com/UgneVenc/MovieRoulette.git
cd MovieRoulette
```

Visos toliau pateiktos komandos vykdomos projekto šakniniame aplanke, kuriame yra `pom.xml` ir `compose.yaml`.

### Aplinkos kintamųjų konfigūravimas

Nukopijuoti `.env.example` į `.env`:

```powershell
Copy-Item .env.example .env
notepad .env
```

Nustatyti savo slaptažodžius:

| Kintamasis | Paskirtis |
|---|---|
| MYSQL_ROOT_PASSWORD | MySQL administratoriaus slaptažodis |
| DB_PASSWORD | Aplikacijos duomenų bazės naudotojo slaptažodis |
| MOVIE_DEMO_PASSWORD | Demonstracinių naudotojų slaptažodis |
| MOVIE_PERF_USERS | Greitaveikos testinių naudotojų sukūrimas |

Greitaveikos bandymams turi būti nustatyta:

```env
MOVIE_PERF_USERS=true
```

Failas `.env` nėra keliamas į GitHub.

### Paleidimas naudojant Docker Compose

Įjungus Docker Desktop, vykdyti:

```powershell
docker compose up --build -d
```

Ši komanda sukuria ir paleidžia Java aplikacijos bei MySQL konteinerius.

Pirmojo paleidimo metu duomenų bazė automatiškai inicializuojama naudojant `docker/db-init/` esančius SQL failus, įskaitant 1000 filmų katalogą.

Papildomas rankinis duomenų bazės importavimas nereikalingas.

### Paleidimo patikrinimas

```powershell
docker compose ps
docker compose logs --tail=80 app
```

Web aplikacija pasiekiama adresu:

http://127.0.0.1:8080/

MySQL duomenų bazė iš kompiuterio pasiekiama naudojant 3307 prievadą.

### Sistemos sustabdymas

```powershell
docker compose down
```

Duomenys išlieka Docker tome.

Komanda `docker compose down -v` pašalina ir duomenų bazės tomą, todėl jos nereikėtų naudoti, jeigu norima išsaugoti duomenis.

## 4. Demonstraciniai naudotojai

Demonstracinės paskyros sukuriamos naudojant `dev` Spring profilį.

| Naudotojas | Organizacija | Rolė |
|---|---|---|
| orgA_admin | A | ADMIN |
| orgA_member | A | MEMBER |
| orgB_admin | B | ADMIN |
| orgB_member | B | MEMBER |

Visų demonstracinių paskyrų slaptažodis nustatomas `.env` faile naudojant `MOVIE_DEMO_PASSWORD` kintamąjį.

ADMIN gali naudotis sistemos funkcionalumu ir keisti savo organizacijos rekomendavimo nustatymus.

MEMBER gali kurti kambarius, prisijungti prie savo organizacijos kambarių, pateikti pageidavimus ir gauti filmų rekomendacijas, tačiau negali keisti organizacijos nustatymų.

Greitaveikos bandymams papildomai sukuriama 10 skirtingų naudotojų:

`orgA_perf01` – `orgA_perf10`.

## 5. Pagrindinis sistemos naudojimo scenarijus

1. Prisijungti naudojant `orgA_admin` paskyrą.
2. Sukurti grupinį kambarį.
3. Kitame naršyklės lange prisijungti naudojant `orgA_member` paskyrą.
4. Prisijungti prie kambario naudojant jo kodą.
5. Abiem dalyviams pažymėti pasiruošimą.
6. Pateikti filmų pageidavimus: žanrus, nuotaiką, maksimalią trukmę ir patikusių filmų ID.
7. Gauti grupines TOP 3 filmų rekomendacijas.
8. Paleisti grupės ruletę.
9. Patikrinti, kad abiem dalyviams pateikiamas tas pats filmas.

Grupės ruletės rezultatas išsaugomas MySQL duomenų bazėje.

## 6. Automatiniai testai

Prieš vykdant testus turi veikti Docker konteineriai:

```powershell
docker compose up -d
```

PowerShell terminale nustatyti aplinkos kintamuosius:

```powershell
$env:MOVIE_API_BASE_URL = "http://127.0.0.1:8080"
$env:MOVIE_DEMO_PASSWORD = (docker compose exec -T app printenv MOVIE_DEMO_PASSWORD).Trim()
$env:SPRING_DATASOURCE_PASSWORD = (docker compose exec -T app printenv SPRING_DATASOURCE_PASSWORD).Trim()
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:3307/movieroulette?allowPublicKeyRetrieval=true"
$env:SPRING_DATASOURCE_USERNAME = "movieroulette"
$env:SPRING_PROFILES_ACTIVE = "saas,dev"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "none"
$env:MOVIE_PERF_USERS = "true"
```

Paleisti visus Java testus:

```powershell
.\mvnw.cmd clean test
```

### Faktiniai testavimo rezultatai

| Testų klasė | Sėkmingi testai |
|---|---:|
| RecommendationServiceTest | 3/3 |
| TenantIdentityServiceTest | 2/2 |
| TenantScoringRulesTest | 5/5 |
| RecommendationPerformanceTest | 2/2 |
| MovieRouletteApplicationTests | 1/1 |
| **Iš viso** | **13/13** |

Visi testai sėkmingai įvykdyti ir pakartoti po nereikalingų konsolinės sąsajos klasių pašalinimo.

Testavimo ataskaitos:

- [Java testų rezultatai](results-local/all-tests.txt)
- [Pakartotiniai testai po kodo sutvarkymo](results-local/all-tests-after-cleanup.txt)

## 7. Pagrindinis kokybės atributas – greitaveika

### Tikslas

Naudojant 1000 filmų katalogą ir 10 skirtingų grupės dalyvių, bent 95 iš 100 rekomendavimo užklausų turi būti įvykdytos ne ilgiau kaip per 1000 ms.

### Realizuotas sprendimas

Greitaveikai pagerinti naudojami filmų požymių spartinančioji atmintis (cache), dalyvių pageidavimų nuskaitymas grupėmis ir optimizuotas atrinktų filmų duomenų nuskaitymas.

### Bandymo pakartojimas

Nustačius 6 skyriuje pateiktus aplinkos kintamuosius, vykdyti:

```powershell
py scripts/perf_100.py --base-url http://127.0.0.1:8080 --require-1000 --out results-local/performance-repeat.json
```

Skriptas:

- Patikrina filmų katalogo dydį.
- Sukuria grupinį kambarį.
- Prijungia 10 skirtingų naudotojų.
- Pateikia dalyvių pageidavimus.
- Atlieka 100 nuoseklių rekomendavimo HTTP užklausų.
- Išmatuoja užklausų trukmę.
- Išsaugo rezultatus JSON faile.

### Faktiniai rezultatai

| Rodiklis | Rezultatas |
|---|---:|
| Filmų skaičius | 1000 |
| Skirtingų naudotojų skaičius | 10 |
| Užklausų skaičius | 100 |
| Užklausos iki 1000 ms | 100/100 |
| P95 trukmė | 84,56 ms |
| Didžiausia užklausos trukmė | 90,17 ms |

**Greitaveikos kriterijus pasiektas.**

Matavimai atlikti vietinėje Docker aplinkoje, naudojant HTTP adresą `127.0.0.1`.

Bandymo įrodymai:

- [Greitaveikos testavimo skriptas](scripts/perf_100.py)
- [Galutiniai greitaveikos rezultatai](results-local/performance-final.json)
- [Greitaveikos diagnostika naudojant IPv4](results-local/diagnostics-ipv4.txt)
- [Greitaveikos diagnostika naudojant localhost](results-local/diagnostics-localhost.txt)

## 8. SaaS architektūros patikrinimas

Sistemoje užtikrinama organizacijų duomenų izoliacija, naudotojų autentifikacija ir prieigos kontrolė.

Nustačius 6 skyriuje pateiktus aplinkos kintamuosius, vykdyti:

```powershell
py scripts/verify_saas.py
```

Bandymo metu patikrinta:

| Scenarijus | Faktinis HTTP rezultatas |
|---|---|
| ADMIN skaito savo organizacijos nustatymus | 200 |
| ADMIN keičia savo organizacijos nustatymus | 200 |
| MEMBER keičia organizacijos nustatymus | 403 |
| MEMBER skaito svetimos organizacijos nustatymus | 403 |
| Naudotojas jungiasi prie savo organizacijos kambario | 200 |
| Naudotojas jungiasi prie svetimos organizacijos kambario | 403 |
| Naudotojas skaito svetimos organizacijos kambarį | 403 |
| Naudotojas gauna svetimos organizacijos rekomendacijas | 403 |
| Naudotojas keičia kito dalyvio pasiruošimo būseną | 403 |
| Naudotojas keičia savo pasiruošimo būseną | 200 |

Papildomai patikrinta, kad naudotojas negali keisti kito dalyvio filmų pageidavimų.

Bandymo įrodymai:

- [SaaS testavimo skriptas](scripts/verify_saas.py)
- [SaaS testavimo rezultatai](results-local/saas-tests.txt)
- [Pageidavimų prieigos kontrolės testas](results-local/preferences-security-test.txt)

## 9. Organizacijos nustatymų poveikis

Kiekviena organizacija turi individualius rekomendavimo parametrus:

- `genrePoints` – žanro atitikimo svoris.
- `moodPoints` – nuotaikos atitikimo svoris.

Šiuos parametrus gali keisti tik tos organizacijos administratorius.

Bandymo pakartojimas:

```powershell
py scripts/verify_weights.py
```

Faktiniai bandymo rezultatai:

| Rodiklis | Prieš pakeitimą | Po pakeitimo |
|---|---:|---:|
| Organizacijos A žanro svoris | 2 | 10 |
| Organizacijos A nuotaikos svoris | 3 | 10 |
| Organizacijos A TOP 3 filmų balai | 5 | 20 |
| Organizacijos B žanro svoris | 5 | 5 |
| Organizacijos B nuotaikos svoris | 6 | 6 |
| Organizacijos B TOP 3 filmų balai | 11 | 11 |

Pakeitus organizacijos A nustatymus, jos rekomendacijų balai pasikeitė, tačiau organizacijos B nustatymai ir rezultatai išliko nepakitę.

Po bandymo organizacijos A pradiniai nustatymai atstatomi.

Bandymo įrodymai:

- [Nustatymų testavimo skriptas](scripts/verify_weights.py)
- [Nustatymų testavimo rezultatai](results-local/weights-tests.txt)

## 10. Stateless API ir duomenų išlikimas

Sistemoje naudojama REST API ir HTTP Basic autentifikacija.

Kiekviena API užklausa pateikia autentifikacijos duomenis. Kambarių būsena, dalyvių pageidavimai, organizacijų nustatymai ir pasirinktas ruletės filmas saugomi MySQL duomenų bazėje, o ne serverio sesijoje.

Bandymo metu:

1. Sukurtas kambarys su dviem dalyviais.
2. Pateikti filmų pageidavimai.
3. Gautos grupinės rekomendacijos.
4. Paleista grupės ruletė.
5. Perkrautas aplikacijos konteineris:

```powershell
docker compose restart app
```

6. Pakartotinai patikrintas kambarys, rekomendacijos ir ruletės rezultatas.

### Faktiniai rezultatai

| Tikrinamas rodiklis | Rezultatas po perkrovimo |
|---|---|
| Kambario būsena | Išliko |
| Dalyvių duomenys | Išliko |
| Rekomendacijos | Nepasikeitė |
| Pasirinkto filmo ID | Nepasikeitė |

Bandymo įrodymai:

- [Stateless bandymo rezultatai](results-local/stateless-test.txt)
- [Duomenys prieš perkrovimą](results-local/stateless-before.json)
- [Duomenys po perkrovimo](results-local/stateless-after.json)

## 11. Projekto struktūra

```text
MovieRoulette/
├── docker/
│   └── db-init/          # DB inicializavimo SQL failai
├── results-local/        # Faktiniai testavimo rezultatai
├── scripts/              # Python testavimo skriptai
├── src/
│   ├── main/
│   │   ├── java/         # Java serverio kodas
│   │   └── resources/
│   │       └── static/   # Web naudotojo sąsaja
│   └── test/             # Automatiniai Java testai
├── .mvn/
├── .env.example
├── .gitignore
├── .dockerignore
├── compose.yaml
├── Dockerfile
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## 12. Projekto dokumentacija

- [I etapo projektavimo dokumentacija](Movie_Roulette_Projektavimo_Dokumentacija.pdf)
- [III etapo architektūros dokumentacija](Movie_Roulette_III_Etapo_Dokumentacija.pdf)

## 13. Dirbtinio intelekto panaudojimas

Projekto vystymo metu naudotas ChatGPT įrankis, kuris padėjo realizuoti ir tobulinti programinį kodą, sugeneravo web naudotojo sąsają, sukūrė bei papildė automatinius testus, padėjo diagnozuoti klaidas ir parengti projekto dokumentaciją.

Sugeneruotas kodas buvo integruotas į projektą ir patikrintas praktiniais bei automatiniais bandymais.

Dirbtinis intelektas nėra integruotas į pagrindinį sistemos funkcionalumą. Filmų rekomendacijos apskaičiuojamos pagal programoje realizuotas vertinimo taisykles ir organizacijos nustatymus.