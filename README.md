# Лаборатори №12: Загварт суурилсан туршилт ба мини model checker

F.CSA313 — Программ хангамжийн чанарын баталгаа ба туршилт (2026)

- **Овог нэр:** Б.Хишигцогзол
- **Оюутны код:** B222270834

## Орчин

```text
$ java -version
openjdk version "17.0.21.1" 2026-11-17
OpenJDK Runtime Environment (build 17.0.21.1+2-1-26.04.1-Ubuntu)
OpenJDK 64-Bit Server VM (build 17.0.21.1+2-1-26.04.1-Ubuntu, mixed mode, sharing)

$ mvn -version
Apache Maven 3.9.12
Maven home: /usr/share/maven
Java version: 17.0.21.1, vendor: Ubuntu, runtime: /usr/lib/jvm/java-17-openjdk-amd64
Default locale: en, platform encoding: UTF-8
OS name: "linux", version: "6.18.58.1-microsoft-standard-wsl2", arch: "amd64", family: "unix"
```

## Хэсэг A: FSM (Mermaid)

```mermaid
stateDiagram-v2
    [*] --> IDLE : new GumballMachine(n) [n > 0]
    [*] --> SOLD_OUT : new GumballMachine(n) [n == 0]

    IDLE --> READY : insertCoin / hasCoin=true (true)
    IDLE --> IDLE : ejectCoin / үл тоомсорлоно (false)
    IDLE --> IDLE : turnCrank / үл тоомсорлоно (false)
    IDLE --> IDLE : refill(n) [n > 0] / gumballs += n (true)

    READY --> READY : insertCoin / илүү зоос буцаана (false)
    READY --> IDLE : ejectCoin / hasCoin=false, зоос буцаана (true)
    READY --> IDLE : turnCrank [gumballs > 1] / бохь гаргана, hasCoin=false (true)
    READY --> SOLD_OUT : turnCrank [gumballs == 1] / бохь гаргана (true)
    READY --> READY : refill(n) [n > 0] / gumballs += n (true)

    SOLD_OUT --> SOLD_OUT : insertCoin / зоосыг шууд буцаана (false)
    SOLD_OUT --> SOLD_OUT : ejectCoin / үл тоомсорлоно (false)
    SOLD_OUT --> SOLD_OUT : turnCrank / үл тоомсорлоно (false)
    SOLD_OUT --> IDLE : refill(n) [n > 0] / gumballs += n (true)
```

Тайлбар: дурын төлөвт `refill(n)` [n <= 0] нь өөрчлөлтгүй, `false` буцаана (диаграмд оруулаагүй, хүснэгтэд тусад нь тэмдэглэнэ).

Шилжилтийн тоо: IDLE 4 + READY 5 + SOLD_OUT 4 = **13** (+ эхлэлийн 2).

## Хэсэг B: Шилжилтийн 100% хамралттай тестүүд

| № | Эх төлөв | Event | Guard | Очих төлөв | Тестийн нэр |
|---|---|---|---|---|---|
| E1 | [*] | new GumballMachine(n) | n > 0 | IDLE | `init_positive_toIdle` |
| E2 | [*] | new GumballMachine(n) | n == 0 | SOLD_OUT | `init_zero_toSoldOut` |
| 1 | IDLE | insertCoin | — | READY | `t01_idle_insertCoin_toReady` |
| 2 | IDLE | ejectCoin | — | IDLE (false) | `t02_idle_ejectCoin_ignored` |
| 3 | IDLE | turnCrank | — | IDLE (false) | `t03_idle_turnCrank_ignored` |
| 4 | IDLE | refill(n) | n > 0 | IDLE | `t04_idle_refill_staysIdle` |
| 5 | READY | insertCoin | — | READY (false) | `t05_ready_insertCoin_ignored` |
| 6 | READY | ejectCoin | — | IDLE | `t06_ready_ejectCoin_toIdle` |
| 7 | READY | turnCrank | gumballs > 1 | IDLE | `t07_ready_turnCrank_manyLeft_toIdle` |
| 8 | READY | turnCrank | gumballs == 1 | SOLD_OUT | `t08_ready_turnCrank_lastOne_toSoldOut` |
| 9 | READY | refill(n) | n > 0 | READY | `t09_ready_refill_staysReady` |
| 10 | SOLD_OUT | insertCoin | — | SOLD_OUT (false) | `t10_soldOut_insertCoin_rejected` |
| 11 | SOLD_OUT | ejectCoin | — | SOLD_OUT (false) | `t11_soldOut_ejectCoin_ignored` |
| 12 | SOLD_OUT | turnCrank | — | SOLD_OUT (false) | `t12_soldOut_turnCrank_ignored` |
| 13 | SOLD_OUT | refill(n) | n > 0 | IDLE | `t13_soldOut_refill_toIdle` |
| + | дурын | refill(n) | n <= 0 | өөрчлөлтгүй (false) | `t14_any_refillNonPositive_noChange` |

Үр дүн (`results/mvn-test-B.txt`): **Tests run: 16, Failures: 0, Errors: 0, Skipped: 0** — BUILD SUCCESS.

**Юу батлав / юу баталж чадсангүй:** Тестүүд ногоон байгаа нь спецификацийн 13 шилжилт (+ эхлэлийн 2) бүр нэг удаа ажиллаж, тухайн тохиолдолд зөв төлөв рүү очиж, зөв утга буцааж, үлдэгдэл/dispensed-ийг зөв өөрчилж байгааг баталж байна. Гэхдээ тест бүр шинэ машинаас эхэлсэн ганц богино дарааллыг, зөвхөн бидний сонгосон талбаруудаар шалгадаг. Иймээс шилжилтүүдийг дараалуулан хослуулахад үүсэх төлөвүүд болон I1–I3 инвариантууд БҮХ дараалал дээр үнэн эсэхийг баталж чадахгүй — assert хийгээгүй талбарт нуугдсан алдаа үлдэж болно.

## Хэсэг C: Мини bounded model checker

`src/test/java/mn/edu/must/sqat/ExplorerTest.java` — JUnit тест. 4 event (`insertCoin`, `ejectCoin`, `turnCrank`, `refill(2)`), гүн 0..5-ыг ӨСГӨЖ (iterative deepening), эхний бохь {0, 1, 3} бүрээр бүх дарааллыг ажиллуулж, дараалал бүрийн дараа I1–I3-ыг шалгана. Зөрчил олдсон ч хайлтыг зогсоохгүй.

Үр дүн (`results/checker-bug.txt`, BUILD FAILURE):

- Шалгасан нийт гүйцэтгэл: **4095** (хоосон дарааллыг тоолохгүй бол **4092**)
- Зөрчилтэй дараалал: **196** (гүн 2: 1, гүн 3: 7, гүн 4: 35, гүн 5: 153)
- **Хамгийн богино сөрөг жишээ:** эхний бохь = 1, дараалал = `[insertCoin, turnCrank]` (2 алхам) → `state=SOLD_OUT, hasCoin=true, gumballs=0` — **I3 (hasCoin <=> READY)** зөрчигдсөн.

**Хэсэг B яагаад алдсан бэ:** Энэ дараалал нь яг `t08_ready_turnCrank_lastOne_toSoldOut` тестийн бэлтгэл + event юм — тест энэ шилжилтийг ажиллуулсан ч зөвхөн төлөв (SOLD_OUT), буцаах утга, үлдэгдэл, dispensed-ийг assert хийсэн, `hasCoin()`-ийг шалгаагүй. Шилжилтийн хамралт 100% байсан ч assert-ууд бүрэн биш байсан тул алдаа «харагдаагүй». Checker харин шилжилт бүрийн дараа хувьсагчдын хоорондын холбоог (инвариант) шалгадаг тул тест бичигч юуг assert хийхээ мартсан эсэхээс үл хамааран барьсан.

## Хэсэг D: Алдааг засах ба дахин баталгаажуулах

**Алдаа:** `turnCrank()`-д сүүлчийн бохь гарахад (`gumballs` 0 болоход) төлөв `SOLD_OUT` болдог ч `hasCoin = false` болгох мөр зөвхөн `gumballs > 0` салбарт байсан — `SOLD_OUT` салбарт «мартагдсан». Үр дүнд нь зоос машин дотор «үлдэж», I3 (hasCoin <=> READY) зөрчигдсөн.

**Засварын diff** (`git diff Starter HEAD -- src/main`, D2 commit):

```diff
         if (gumballs > 0) {
             hasCoin = false;
             state = State.IDLE;
         } else {
+            hasCoin = false;
             state = State.SOLD_OUT;
         }
```

**Регресс тест** `regression_lastGumball_insertCoin_turnCrank_clearsCoin` (эхний бохь=1, `[insertCoin, turnCrank]`, `assertFalse(m.hasCoin())`):

- Засварын өмнө (D1, `results/mvn-test-regression-red.txt`): **Tests run: 17, Failures: 1** — `expected: <false> but was: <true>` (УЛААН).
- Засварын дараа (`results/mvn-test-final.txt`): GumballMachineTest **Tests run: 17, Failures: 0** (НОГООН).

**Дахин баталгаажуулалт:**

- `results/checker-clean.txt`: шалгасан нийт гүйцэтгэл **4095** (хоосон дарааллыг тоолохгүй бол **4092**), зөрчилтэй дараалал **0** — гүн 5 хүртэл зөрчилгүй, BUILD SUCCESS.
- `results/mvn-test-final.txt`: **Tests run: 18, Failures: 0, Errors: 0, Skipped: 0** (16 шилжилтийн тест + 1 регресс + 1 checker), BUILD SUCCESS.

**«Гүн 5-д зөрчилгүй» = баталгаа мөн үү?** Үгүй. Энэ нь зөвхөн бидний сонгосон хязгаар дотор — 5 хүртэлх урттай дараалал, эхний бохь {0, 1, 3}, `refill`-ийн ганц утга (2), зөвхөн I1–I3 инвариант — зөрчил байхгүйг баталж байна. Урт дараалал (6+), өөр эхний утга, `refill`-ийн өөр аргумент (жишээ нь маш том n-ээр int overflow) эсвэл бидний бичээгүй шинж чанарыг зөрчих алдаа үлдэж болно. Өөрөөр хэлбэл bounded checker нь «тодорхой хязгаарт сөрөг жишээ алга» гэдгийг л хэлдэг; бүрэн баталгаа өгөхийн тулд бүх хүрэх боломжтой төлөвийг (state space) хамарсан эсвэл индукцаар батлах хэрэгтэй.

## Дүгнэлт

Загвараас тест гаргах (Хэсэг B) нь FSM-ийн шилжилт бүрийг нэг удаа ажиллуулж, кодонд бүх шилжилт хэрэгжсэн, зөв төлөв рүү очиж, зөв утга буцааж байгааг хурдан, ойлгомжтой тестүүдээр харуулсан — 16 тест бүгд ногоон гарсан. Гэвч шилжилтийн 100% хамралт нь «тест бүр бүх зүйлийг зөв шалгасан» гэсэн үг биш: `t08` яг алдаатай шилжилтийг ажиллуулсан ч `hasCoin`-ийг assert хийгээгүй тул алдааг алдсан. Инвариант шалгалт (Хэсэг C) харин тест бичигчийн «юуг шалгах вэ» гэсэн сонголтоос хамаарахгүйгээр хувьсагчдын хоорондын холбоог БҮХ богино дараалал дээр шалгаж, 4095 гүйцэтгэлээс 196 зөрчил, хамгийн богино 2 алхамтай сөрөг жишээг автоматаар олсон. Тэгэхээр загварт суурилсан тест нь «зан төлөв спецификацид нийцэж байна уу» гэдгийг, инвариант шалгалт нь «ямар ч дарааллаар буруу төлөвт орох уу» гэдгийг шалгадаг — хоёулаа хэрэгтэй бөгөөд бие биенээ нөхдөг. Олдсон сөрөг жишээг регресс тест болгосноор алдаа дахин гарвал энгийн unit тест шууд барина. TLA+ (TLC model checker) шиг багаж энэ лабын Хэсэг C-г «том» болгодог: бид гараар бичсэн 30 орчим мөр хайлтын оронд системийг тусдаа формал спецификацаар (Хэсэг A-ийн диаграмыг математик хэлбэрээр) бичиж, TLC нь хүрэх боломжтой БҮХ төлөвийг давхардалгүй хайж, инвариант зөрчигдвөл сөрөг жишээний мөрийг (trace) автоматаар гаргана. Ингэснээр гүний хязгаар, эхний утгын сонголт гэх мэт бидний гар хязгаарлалтууд багасч, зэрэгцээ (concurrent) процесс, олон машин зэрэг ийм энгийн хайлтаар хүрэхгүй том төлөвийн орон зайг шалгах боломжтой болдог. Мөн TLA+ нь кодоос өмнө дизайн түвшинд алдааг олдог тул энэ лабын шиг алдаа кодонд орохоос өмнө илэрнэ.
