# Лабораторна робота №5

**Тема:** Двосторонній бінарний та синтаксичний інтероп між мовами Java 25 LTS та Kotlin.

**Варіант 0:** Мультивалютний банківський агрегатор та оцінка ризиків.

## Опис проєкту

Проєкт демонструє взаємодію Java 25 та Kotlin у двошаровому модулі. Java-репозиторій зберігає демонстраційні валютні курси та імітує блокуючі запити до бази даних із затримкою 150–250 мс. Якщо курс відсутній, репозиторій повертає `null`. Java records містять моделі даних та валідацію, а JSpecify задає контракт null-safety (`@NullMarked`, `@Nullable`).

Kotlin-сервіс паралельно обробляє запити через `coroutineScope`, `async` та `awaitAll` на диспатчері, створеному з `Executors.newVirtualThreadPerTaskExecutor()`. За відсутності курсу використовується `fallbackRate` (за замовчуванням — 1). Результат розраховується за формулою з методичних вказівок:

`result = amount × rate × (1 + feePercent)`.

Комісія становить 1% для обох категорій клієнтів, як у заданому `getFeePolicy`. Курси є фіксованими тестовими даними, а не актуальними банківськими котируваннями. Додаткового алгоритму ризик-скорингу методичка для цього варіанта не задає.

Java-клієнт викликає Kotlin extension-функцію через `RepositoryExtensionsKt` та асинхронний фасад `convertBatchAsync` з результатом `CompletableFuture<List<BigDecimal>>`. Для ABI використано `@JvmName`, `@JvmStatic`, `@JvmOverloads`, `@Throws`. Статичний фасад приймає екземпляр сервісу першим параметром; звичайний метод екземпляра також доступний із Java з параметрами за замовчуванням. Сервіс закриває свій диспатчер через `AutoCloseable` після завершення роботи.

## Розрахунок варіанта

Варіант лабораторної роботи визначається за формулою `V = N mod 3`, де `N` — номер залікової книжки, а `V` — номер варіанта.

Мій номер залікової книжки — 3.

`V = 3 mod 3 = 0`.

Отже, мій варіант №0 — «Мультивалютний банківський агрегатор та оцінка ризиків».

## Необхідне програмне забезпечення

- JDK 25 (JAVA_HOME має вказувати на JDK 25).
- Gradle 9.3.0 (обрана сумісна версія).
- Kotlin 2.3.20 та залежності завантажуються Gradle автоматично.

## Інструкція із запуску тестів

Відкрити термінал у корені репозиторію (папка з `build.gradle.kts`). Перевірити версії:

```bash
java -version
gradle --version
```

У разі відсутності Gradle Wrapper згенерувати його встановленим Gradle:

```bash
gradle wrapper --gradle-version 9.3.0
```

Далі на macOS/Linux:

```bash
./gradlew clean test
```

На Windows:

```powershell
.\gradlew.bat clean test
```

Або без Wrapper: `gradle clean test`.

HTML-звіт: `build/reports/tests/test/index.html`.

Тести перевіряють валідацію records, відомі й невідомі валютні курси, fallback, комісію, Java ABI, extension-функцію, паралельність на віртуальних потоках і поширення винятків через CompletableFuture.

## Запуск додатка

```bash
./gradlew run
```

Або `gradle run`. Очікуваний приклад виводу (залежно від масштабу BigDecimal можуть бути додаткові нулі):

```text
=== Java 25 - Kotlin Polyglot Interop Application ===
Extension Result: [PROVIDER: FX-RISK-25]
Processed result: [92.9200, 2282.6000, 20.20]
Static facade result: [92.9200, 2282.6000, 20.20]
```

Це розрахований приклад, а не фактичний лог виконання.

## Верифікація байткоду Java 25

```bash
./gradlew clean build
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep 'major version'
javap -v build/classes/java/main/ua/kpi/comsys/java/HybridApp.class | grep 'major version'
```

Очікуване значення для Java та Kotlin: `major version: 69`.

Для перевірки null-safety можна тимчасово видалити `?: fallbackRate` у `CurrencyRiskProcessor.kt`, запустити `./gradlew compileKotlin` та переконатися, що Kotlin не дозволяє викликати операцію з nullable-курсом без обробки. Після перевірки відновити рядок.

## Структура

```text
src/main/java/ua/kpi/comsys/polyglot/java/   — Java records, репозиторій, JSpecify
src/main/java/ua/kpi/comsys/java/           — HybridApp
src/main/kotlin/ua/kpi/comsys/polyglot/kotlin/ — Kotlin-сервіс та extension
src/test/java/                             — JUnit-тести
gradle/libs.versions.toml                  — каталог версій
```

## Статус перевірки та здача

У середовищі підготовки доступні Java 21 і Kotlin 1.9.0, Gradle та доступ до Maven Central відсутні. Тому повну збірку, JUnit-тести та перевірку major version 69 на JDK 25 потрібно виконати локально або в GitHub Actions. Wrapper необхідно згенерувати наведеною командою. Після успішних перевірок завантажити файли у відкритий репозиторій GitHub і прикріпити посилання в Classroom.
