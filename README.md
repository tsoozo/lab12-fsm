# Лаборатори №12: Загварт суурилсан тест ба мини model checker

F.CSA313 — Программ хангамжийн чанарын баталгаа ба тест (2026)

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
