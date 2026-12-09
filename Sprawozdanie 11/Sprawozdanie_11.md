# Politechnika Świętokrzyska w Kielcach
## Wydział Elektrotechniki, Automatyki i Informatyki
### Katedra Systemów Informatycznych

---

| **Politechnika Świętokrzyska**<br>**Wydział Elektrotechniki Automatyki i Informatyki** |
| :--- |
| **Programowanie Współbieżne – Laboratorium** |
| **Numer grupy:** 3ID11B &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Autor:** Ihor Namachynskyi / Artem Hizhovskyi &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Data wykonania ćwiczenia:** |
| **Sprawozdanie nr 11: Synchronizacja, widoczność, modyfikator volatile oraz obiekty niezmienne** |

---

## 1. Cel ćwiczenia
Celem laboratorium było poznanie fundamentalnych mechanizmów synchronizacji, widoczności pamięci oraz bezpieczeństwa wątkowego w języku Java: projektowania klas niezmiennych (*immutable objects*), gwarantowania widoczności oraz niepodzielności odczytu i zapisu zmiennych 64-bitowych typu `long` za pomocą modyfikatora `volatile`, stosowania bloków i metod `synchronized` oraz koordynacji pracy wątków poprzez metody `wait()` i `notify()` klasy `Object`.

---

## 2. Przebieg ćwiczenia

### 1. Niezmienna klasa figury geometrycznej (ImmutableRectangle)
W pierwszym zadaniu zaimplementowano niezmienną klasę `ImmutableRectangle` opisującą prostokąt o środku w punkcie `(x, y)` oraz dodatnich wymiarach `width` i `height`. Zgodnie z regułami projektowania obiektów niezmiennych klasa została oznaczona jako `final`, wszystkie jej pola zadeklarowano jako `private final`, zablokowano konstruktor bezpośredni na rzecz statycznej metody fabrycznej `of(...)`, a operacje geometryczne (`translate`, `stretch`, `rotate`) zwracają nowe instancje obiektu bez modyfikacji obiektu źródłowego.

Metoda `rotate(int degrees)` wymusza obrót wyłącznie o wielokrotność 90 stopni i rzuca wyjątek `IllegalArgumentException` w przypadku podania innego kąta. W programie testowym `TestImmutableRectangle` zweryfikowano poprawność przesunięć, obrotów, rozciągania, obsługę błędnych argumentów oraz bezpieczeństwo wielowątkowe przy współbieżnym przetwarzaniu jednego obiektu przez 4 wątki po 10 000 iteracji każdy.

*Rysunek 1. Wynik działania programu testującego niezmienną klasę ImmutableRectangle.*

### 2. Współdzielona zmienna typu long – modyfikator volatile
W podpunkcie 2a utworzono program `VolatileLongDemo`, w którym dwa wątki jednocześnie odczytują i zapisują współdzieloną zmienną `volatile long sharedLong`. Zastosowano kodowanie identycznych 32-bitowych połówek w jednym słowie 64-bitowym, co potwierdziło brak zjawiska rozerwania zapisu i odczytu 64-bitowego (*word tearing*) oraz natychmiastową widoczność zmian pomiędzy wątkami (`tornReadCount = 0`).

W drugiej fazie eksperymentu wykazano ograniczenie samego modyfikatora `volatile` dla operacji złożonej `volatileCounter = volatileCounter + 1L` wykonywanej równolegle przez dwa wątki po 200 000 razy. Brak wyłącznego dostępu do sekwencji odczyt-modyfikacja-zapis skutkował utratą części zapisów (zjawisko *lost update*), co uzasadnia stosowanie mechanizmów blokujących.

*Rysunek 2. Badanie widoczności i atomowości zmiennej volatile long oraz utraty zapisów przy operacji złożonej.*

### 3. Współdzielona zmienna typu long – blok synchronizowany
W podpunkcie 2b zaimplementowano program `SynchronizedBlockLongDemo`, w którym trzy wątki wykonują po 100 000 cykli odczytu, inkrementacji oraz zapisu współdzielonej zmiennej `long sharedValue`. Cała operacja odczytu i modyfikacji została umieszczona w sekcji krytycznej `synchronized (LOCK)` z użyciem prywatnego obiektu blokady.

Dzięki wykluczaniu wzajemnemu oraz barierze pamięci przy wejściu i wyjściu z monitora wszystkie wątki uzyskały spójny dostęp do zmiennej, a końcowy wynik dokładnie odpowiadał wartości oczekiwanej (300 000 bez utraconych aktualizacji).

*Rysunek 3. Poprawna synchronizacja dostępu do zmiennej long z wykorzystaniem bloku synchronized.*

### 4. Współdzielona zmienna typu long – metoda synchronizowana
W podpunkcie 2c zaprojektowano klasę `SharedLongContainer` udostępniającą synchronizowane metody `read()`, `write(long)` oraz atomową metodę `readAndIncrement(long)` chronione monitorem instancji `this`. Program `SynchronizedMethodLongDemo` uruchamia trzy wątki robocze wykonujące łącznie 300 000 operacji odczytu i zapisu na wartości początkowej 1000.

Zamknięcie operacji odczytu i zapisu wewnątrz jednej metody `synchronized` wyeliminowało wyścigi danych i zagwarantowało dokładny wynik końcowy równy 301 000.

*Rysunek 4. Synchronizacja odczytu i zapisu zmiennej long poprzez metody synchronized.*

### 5. Współdzielona zmienna typu long – metody wait() oraz notify() klasy Object
W podpunkcie 2d utworzono program `WaitNotifyLongDemo` z klasą bufora `LongMonitorBuffer`, w której dwa wątki (`Watek-A` oraz `Watek-B`) naprzemiennie odczytują i modyfikują wspólną zmienną `long` przez 8 rund. Synchronizacja odbywa się na monitorze obiektu bufora z wykorzystaniem warunku kolejki sprawdzanego w pętli `while` oraz metod `wait()` i `notify()`.

Takie rozwiązanie zapobiega zakleszczeniom oraz fałszywym wybudzeniom (*spurious wakeups*), zapewniając ścisłą naprzemienność odczytu i zapisu obu wątków oraz deterministyczny wynik końcowy równy 88.

*Rysunek 5. Naprzemienna komunikacja i modyfikacja zmiennej long za pomocą wait() oraz notify().*

---

## 3. Kody źródłowe

### 1. zadanie1 - ImmutableRectangle.java
```java
package zadanie1;

import java.util.Locale;
import java.util.Objects;

public final class ImmutableRectangle implements Comparable<ImmutableRectangle> {
    private final double x;
    private final double y;
    private final double width;
    private final double height;

    private ImmutableRectangle(double x, double y, double width, double height) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Wspolrzedne polozenia musza byc liczbami skonczonymi.");
        }
        if (!Double.isFinite(width) || !Double.isFinite(height) || width <= 0.0 || height <= 0.0) {
            throw new IllegalArgumentException("Wymiary prostokata musza byc dodatnie i skonczone.");
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public static ImmutableRectangle of(double x, double y, double width, double height) {
        return new ImmutableRectangle(x, y, width, height);
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getWidth() {
        return width;
    }

    public double getHeight() {
        return height;
    }

    public double getArea() {
        return width * height;
    }

    public double getPerimeter() {
        return 2.0 * (width + height);
    }

    public ImmutableRectangle translate(double dx, double dy) {
        if (!Double.isFinite(dx) || !Double.isFinite(dy)) {
            throw new IllegalArgumentException("Wektor przesuniecia musi zawierac wartosci skonczone.");
        }
        if (dx == 0.0 && dy == 0.0) {
            return this;
        }
        return new ImmutableRectangle(x + dx, y + dy, width, height);
    }

    public ImmutableRectangle stretch(double factorX, double factorY) {
        if (!Double.isFinite(factorX) || !Double.isFinite(factorY) || factorX <= 0.0 || factorY <= 0.0) {
            throw new IllegalArgumentException("Wspolczynniki rozciagania musza byc dodatnie.");
        }
        if (factorX == 1.0 && factorY == 1.0) {
            return this;
        }
        return new ImmutableRectangle(x, y, width * factorX, height * factorY);
    }

    public ImmutableRectangle stretch(double uniformFactor) {
        return stretch(uniformFactor, uniformFactor);
    }

    public ImmutableRectangle rotate(int degrees) {
        if (degrees % 90 != 0) {
            throw new IllegalArgumentException(
                    "Dozwolony jest wylacznie obrot o wielokrotnosc 90 stopni, podano: " + degrees);
        }
        int quarterTurns = Math.floorMod(degrees / 90, 4);
        if (quarterTurns == 0 || quarterTurns == 2) {
            return this;
        }
        return new ImmutableRectangle(x, y, height, width);
    }

    @Override
    public int compareTo(ImmutableRectangle other) {
        return Double.compare(this.getArea(), other.getArea());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ImmutableRectangle)) {
            return false;
        }
        ImmutableRectangle other = (ImmutableRectangle) obj;
        return Double.compare(other.x, x) == 0
                && Double.compare(other.y, y) == 0
                && Double.compare(other.width, width) == 0
                && Double.compare(other.height, height) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, width, height);
    }

    @Override
    public String toString() {
        return String.format(Locale.US,
                "ImmutableRectangle[x=%.2f, y=%.2f, width=%.2f, height=%.2f, pole=%.2f]",
                x, y, width, height, getArea());
    }
}
```

### 2. zadanie1 - TestImmutableRectangle.java
```java
package zadanie1;

import java.util.ArrayList;
import java.util.List;

public class TestImmutableRectangle {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Test niezmiennej klasy geometrycznej ImmutableRectangle\n");

        ImmutableRectangle original = ImmutableRectangle.of(10.0, 20.0, 8.0, 4.0);
        System.out.println("Obiekt poczatkowy:         " + original);

        ImmutableRectangle moved = original.translate(5.0, -3.5);
        ImmutableRectangle rotated90 = moved.rotate(90);
        ImmutableRectangle rotated270 = rotated90.rotate(-270);
        ImmutableRectangle stretched = rotated90.stretch(2.0, 1.5);

        System.out.println("Po przesunieciu (+5, -3.5): " + moved);
        System.out.println("Po obrocie o 90 st.:       " + rotated90);
        System.out.println("Po obrocie o -270 st.:     " + rotated270);
        System.out.println("Po rozciagnieciu (2x,1.5x): " + stretched);
        System.out.println("Oryginal po operacjach:    " + original);

        ImmutableRectangle referenceCopy = ImmutableRectangle.of(10.0, 20.0, 8.0, 4.0);
        System.out.println("\nWeryfikacja niezmiennosci oryginalu (equals): " + original.equals(referenceCopy));
        System.out.println("Porownanie pol (original vs stretched): " + original.compareTo(stretched));

        try {
            original.rotate(45);
        } catch (IllegalArgumentException e) {
            System.out.println("Przechwycono oczekiwany blad obrotu o 45 st.: " + e.getMessage());
        }

        try {
            original.stretch(-2.0, 1.0);
        } catch (IllegalArgumentException e) {
            System.out.println("Przechwycono oczekiwany blad rozciagania: " + e.getMessage());
        }

        final int threadCount = 4;
        final int iterations = 10_000;
        List<Thread> workers = new ArrayList<>();
        ImmutableRectangle[] results = new ImmutableRectangle[threadCount];

        for (int t = 0; t < threadCount; t++) {
            final int workerId = t;
            Thread worker = new Thread(() -> {
                ImmutableRectangle local = original;
                for (int i = 0; i < iterations; i++) {
                    local = original
                            .translate(2.0, 3.0)
                            .rotate(90)
                            .stretch(1.5, 2.0)
                            .rotate(180);
                }
                results[workerId] = local;
            });
            workers.add(worker);
            worker.start();
        }

        for (Thread worker : workers) {
            worker.join();
        }

        boolean allEqual = true;
        for (int t = 1; t < threadCount; t++) {
            if (!results[0].equals(results[t])) {
                allEqual = false;
                break;
            }
        }

        System.out.println("\nTest wielowatkowy (" + threadCount + " watki x " + iterations + " iteracji):");
        System.out.println("Wynik wspolbiezny:         " + results[0]);
        System.out.println("Wszystkie watki zgodne:    " + allEqual);
        System.out.println("Oryginal nadal nienaruszony: " + original.equals(referenceCopy));
    }
}
```

### 3. zadanie2a - VolatileLongDemo.java
```java
package zadanie2a;

public class VolatileLongDemo {

    private static final int ITERATIONS = 200_000;
    private static volatile long sharedLong = 0L;
    private static volatile long volatileCounter = 0L;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Dostep do wspoldzielonej zmiennej typu long: modyfikator volatile\n");

        int[] tornReadsPerThread = new int[2];
        Thread worker1 = new Thread(() -> tornReadsPerThread[0] = runWordTearingCheck(1), "Watek-1");
        Thread worker2 = new Thread(() -> tornReadsPerThread[1] = runWordTearingCheck(2), "Watek-2");

        worker1.start();
        worker2.start();
        worker1.join();
        worker2.join();

        int totalTornReads = tornReadsPerThread[0] + tornReadsPerThread[1];
        long finalLow = sharedLong & 0xFFFFFFFFL;
        long finalHigh = sharedLong >>> 32;
        System.out.printf("Faza 1 (odczyt i zapis volatile long): koncowa wartosc 0x%016X (high=%d, low=%d)%n",
                sharedLong, finalHigh, finalLow);
        System.out.println("Liczba bledow rozerwania 64-bitowego (word tearing): " + totalTornReads);

        Thread inc1 = new Thread(() -> {
            for (int i = 0; i < ITERATIONS; i++) {
                volatileCounter = volatileCounter + 1L;
            }
        });
        Thread inc2 = new Thread(() -> {
            for (int i = 0; i < ITERATIONS; i++) {
                volatileCounter = volatileCounter + 1L;
            }
        });

        inc1.start();
        inc2.start();
        inc1.join();
        inc2.join();

        long expected = 2L * ITERATIONS;
        System.out.println("\nFaza 2 (zlozona operacja odczyt + zapis na volatile bez blokady):");
        System.out.println("Oczekiwana wartosc: " + expected);
        System.out.println("Rzeczywista wartosc: " + volatileCounter);
        System.out.println("Utracone zapisy:     " + (expected - volatileCounter));
    }

    private static int runWordTearingCheck(int threadId) {
        int localTornReads = 0;
        for (int i = 1; i <= ITERATIONS; i++) {
            long current = sharedLong;
            long low = current & 0xFFFFFFFFL;
            long high = current >>> 32;
            if (low != high) {
                localTornReads++;
            }

            long halfWord = ((long) threadId << 24) | i;
            sharedLong = halfWord | (halfWord << 32);

            if (i % 100_000 == 0) {
                System.out.printf("[%s] iteracja %d -> odczytano high=%d, low=%d%n",
                        Thread.currentThread().getName(), i, high, low);
            }
        }
        return localTornReads;
    }
}
```

### 4. zadanie2b - SynchronizedBlockLongDemo.java
```java
package zadanie2b;

public class SynchronizedBlockLongDemo {

    private static final int THREAD_COUNT = 3;
    private static final int ITERATIONS = 100_000;
    private static final Object LOCK = new Object();
    private static long sharedValue = 0L;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Dostep do wspoldzielonej zmiennej typu long: blok synchronized\n");

        Thread[] threads = new Thread[THREAD_COUNT];
        for (int t = 0; t < THREAD_COUNT; t++) {
            final int id = t + 1;
            threads[t] = new Thread(() -> {
                for (int i = 1; i <= ITERATIONS; i++) {
                    long updated;
                    synchronized (LOCK) {
                        long current = sharedValue;
                        updated = current + 1L;
                        sharedValue = updated;
                    }
                    if (i % 50_000 == 0) {
                        System.out.printf("[Watek-%d] iteracja %d -> zapisana wartosc: %d%n", id, i, updated);
                    }
                }
            }, "Watek-" + id);
            threads[t].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        long finalValue;
        synchronized (LOCK) {
            finalValue = sharedValue;
        }

        long expected = (long) THREAD_COUNT * ITERATIONS;
        System.out.println("\nOczekiwana wartosc koncowa: " + expected);
        System.out.println("Odczytana wartosc koncowa:  " + finalValue);
        System.out.println("Zgodnosc danych:            " + (expected == finalValue));
    }
}
```

### 5. zadanie2c - SynchronizedMethodLongDemo.java
```java
package zadanie2c;

class SharedLongContainer {
    private long value = 0L;

    public synchronized long read() {
        return value;
    }

    public synchronized void write(long newValue) {
        this.value = newValue;
    }

    public synchronized long readAndIncrement(long delta) {
        long current = this.value;
        long updated = current + delta;
        this.value = updated;
        return updated;
    }
}

public class SynchronizedMethodLongDemo {

    private static final int THREAD_COUNT = 3;
    private static final int ITERATIONS = 100_000;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Dostep do wspoldzielonej zmiennej typu long: metody synchronized\n");

        SharedLongContainer container = new SharedLongContainer();
        container.write(1000L);
        System.out.println("Wartosc poczatkowa (odczyt metoda synchronized): " + container.read());

        Thread[] threads = new Thread[THREAD_COUNT];
        for (int t = 0; t < THREAD_COUNT; t++) {
            final int id = t + 1;
            threads[t] = new Thread(() -> {
                for (int i = 1; i <= ITERATIONS; i++) {
                    long updated = container.readAndIncrement(1L);
                    if (i % 50_000 == 0) {
                        System.out.printf("[Watek-%d] iteracja %d -> wartosc po zapisie: %d%n", id, i, updated);
                    }
                }
            }, "Watek-" + id);
            threads[t].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        long expected = 1000L + (long) THREAD_COUNT * ITERATIONS;
        long actual = container.read();
        System.out.println("\nOczekiwana wartosc koncowa: " + expected);
        System.out.println("Odczytana wartosc koncowa:  " + actual);
        System.out.println("Zgodnosc danych:            " + (expected == actual));
    }
}
```

### 6. zadanie2d - WaitNotifyLongDemo.java
```java
package zadanie2d;

class LongMonitorBuffer {
    private long value = 0L;
    private boolean firstThreadTurn = true;

    public synchronized void exchangeAndAdd(String name, int round, boolean isFirstThread, long delta)
            throws InterruptedException {
        while (firstThreadTurn != isFirstThread) {
            wait();
        }
        long previous = value;
        value = previous + delta;
        System.out.printf("[%s | Runda %d] odczyt: %3d -> zapis (+%2d): %3d%n",
                name, round, previous, delta, value);
        firstThreadTurn = !isFirstThread;
        notify();
    }

    public synchronized long getValue() {
        return value;
    }
}

public class WaitNotifyLongDemo {

    private static final int ROUNDS = 8;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Dostep do wspoldzielonej zmiennej typu long: wait() oraz notify()\n");

        LongMonitorBuffer buffer = new LongMonitorBuffer();

        Thread threadA = new Thread(() -> {
            try {
                for (int i = 1; i <= ROUNDS; i++) {
                    buffer.exchangeAndAdd("Watek-A", i, true, 10L);
                    Thread.sleep(30);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Watek-A");

        Thread threadB = new Thread(() -> {
            try {
                for (int i = 1; i <= ROUNDS; i++) {
                    buffer.exchangeAndAdd("Watek-B", i, false, 1L);
                    Thread.sleep(30);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Watek-B");

        threadB.start();
        threadA.start();

        threadA.join();
        threadB.join();

        long expected = ROUNDS * (10L + 1L);
        System.out.println("\nOczekiwana wartosc koncowa: " + expected);
        System.out.println("Odczytana wartosc koncowa:  " + buffer.getValue());
    }
}
```
