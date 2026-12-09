# Politechnika Świętokrzyska w Kielcach
## Wydział Elektrotechniki, Automatyki i Informatyki
### Katedra Systemów Informatycznych

---

| **Politechnika Świętokrzyska**<br>**Wydział Elektrotechniki Automatyki i Informatyki** |
| :--- |
| **Programowanie Współbieżne – Laboratorium** |
| **Numer grupy:** 3ID11B &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Autor:** Ihor Namachynskyi / Artem Hizhovskyi &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Data wykonania ćwiczenia:** |
| **Sprawozdanie nr 12: Kolekcje bezpieczne wątkowo oraz kolejki blokujące w języku Java** |

---

## 1. Cel ćwiczenia
Celem laboratorium było zbadanie mechanizmów bezpiecznego dostępu wielowątkowego do zbiorów danych w języku Java (własna synchronizacja zbioru HashSet, opakowanie Collections.synchronizedSet, zbiór bezblokadowy ConcurrentSkipListSet oraz zbiór kopiowany przy zapisie CopyOnWriteArraySet) oraz implementacja wielowątkowej symulacji konserwatora budynku z wykorzystaniem kolejki blokującej BlockingQueue dla różnych parametrów pracy systemu.

---

## 2. Przebieg ćwiczenia

### 1. Wielowątkowy dostęp do HashSet z własną synchronizacją
W podpunkcie 1a zaimplementowano klasę opakowującą SynchronizedIntegerSet zabezpieczającą dostęp do zbioru HashSet poprzez metody oznaczone modyfikatorem synchronized. Aby uniknąć błędów współbieżnej iteracji, zastosowano metodę snapshot(), tworzącą bezpieczną kopię danych wewnątrz sekcji krytycznej.

Program SynchronizedHashSetDemo uruchomił równolegle dwa wątki zapisujące łącznie 4000 unikalnych elementów oraz dwa wątki czytające. Po zakończeniu pracy wątków potwierdzono zgodność liczby elementów oraz sumy kontrolnej równej 8 002 000.

*Rysunek 1. Wynik działania programu z własną synchronizacją zbioru HashSet.*

### 2. Zbiór synchronizowany Collections.synchronizedSet
W podpunkcie 1b utworzono aplikację CollectionsSynchronizedSetDemo wykorzystującą dekorator Collections.synchronizedSet(new HashSet<>()). Ponieważ sama iteracja po kolekcji synchronizowanej nie jest automatycznie zabezpieczona, wszystkie pętle przeglądające zbiór w wątkach czytających objęto jawnymi blokami synchronized (sharedSet).

Przeprowadzony eksperyment wielowątkowy zakończył się poprawnym odczytem wszystkich 4000 elementów bez wystąpienia wyjątku ConcurrentModificationException.

*Rysunek 2. Test kolekcji Collections.synchronizedSet z ręczną synchronizacją iteracji.*

### 3. Zbiór posortowany ConcurrentSkipListSet
W podpunkcie 1c zastosowano bezpieczną wątkowo kolekcję ConcurrentSkipListSet opartą na strukturze listy z przeskokami. Zbiór utrzymuje elementy w porządku rosnącym pomimo zapisu wartości w kolejności malejącej oraz udostępnia iteratory słabo spójne, niewymagające dodatkowych blokad po stronie klienta.

Wątki czytające wykonywały ciągłą iterację bez blokowania pisarzy, a końcowa weryfikacja potwierdziła prawidłowy zakres elementów od 1 do 4000 oraz oczekiwaną sumę kontrolną.

*Rysunek 3. Praca wielowątkowa na zbiorze ConcurrentSkipListSet.*

### 4. Zbiór kopiowany przy zapisie CopyOnWriteArraySet
W podpunkcie 1d zrealizowano program CopyOnWriteArraySetDemo z użyciem klasy CopyOnWriteArraySet, w której każda operacja modyfikująca tworzy nową kopię wewnętrznej tablicy. Dzięki temu wątki czytające iterują po niezmiennej migawce danych bez rywalizacji o blokady.

Test potwierdził pełną spójność danych przy jednoczesnej pracy dwóch wątków zapisujących 800 liczb oraz trzech wątków czytających.

*Rysunek 4. Wielowątkowe odczyty i zapisy na zbiorze CopyOnWriteArraySet.*

### 5. Symulacja konserwatora budynku z wykorzystaniem BlockingQueue
W drugim zadaniu opracowano program MaintenanceSimulationDemo modelujący mieszkańców zgłaszających awarie oraz konserwatora pobierającego zgłoszenia z ograniczonej kolejki blokującej LinkedBlockingQueue. Gdy kolejka jest pusta, konserwator zostaje automatycznie wstrzymany w metodzie take(), a po zapełnieniu bufora mieszkańcy oczekują w metodzie put().

Przetestowano trzy warianty obciążenia różniące się liczbą mieszkańców (3, 5, 7), odstępem pomiędzy kontrolami (300 ms, 220 ms, 150 ms), prawdopodobieństwem awarii (0.25, 0.50, 0.75), czasem naprawy oraz pojemnością kolejki (10 i 4). Wszystkie zgłoszenia zostały obsłużone przed zamknięciem symulacji za pomocą obiektu kończącego SHUTDOWN_PILL.

*Rysunek 5. Wyniki testów symulacji konserwatora budynku dla trzech zestawów parametrów.*

---

## 3. Kody źródłowe

### 1. zadanie1a - SynchronizedHashSetDemo.java
```java
package zadanie1a;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

class SynchronizedIntegerSet {
    private final Set<Integer> storage = new HashSet<>();

    public synchronized boolean add(Integer value) {
        return storage.add(value);
    }

    public synchronized boolean contains(Integer value) {
        return storage.contains(value);
    }

    public synchronized int size() {
        return storage.size();
    }

    public synchronized long sumElements() {
        long sum = 0L;
        for (Integer value : storage) {
            sum += value;
        }
        return sum;
    }

    public synchronized List<Integer> snapshot() {
        return new ArrayList<>(storage);
    }
}

public class SynchronizedHashSetDemo {

    private static final int WRITER_COUNT = 2;
    private static final int READER_COUNT = 2;
    private static final int ITEMS_PER_WRITER = 2000;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep do HashSet z wlasna synchronizacja (synchronized)\n");

        SynchronizedIntegerSet sharedSet = new SynchronizedIntegerSet();
        long startNs = System.nanoTime();

        List<Thread> writers = new ArrayList<>();
        for (int w = 0; w < WRITER_COUNT; w++) {
            final int writerId = w;
            Thread writer = new Thread(() -> {
                int start = writerId * ITEMS_PER_WRITER + 1;
                int end = start + ITEMS_PER_WRITER;
                for (int i = start; i < end; i++) {
                    sharedSet.add(i);
                }
                System.out.printf("[Pisarz-%d] zakonczyl zapis zakresu [%d..%d]%n",
                        writerId + 1, start, end - 1);
            }, "Pisarz-" + (w + 1));
            writers.add(writer);
            writer.start();
        }

        List<Thread> readers = new ArrayList<>();
        int[] readerFoundCounts = new int[READER_COUNT];
        for (int r = 0; r < READER_COUNT; r++) {
            final int readerIdx = r;
            Thread reader = new Thread(() -> {
                int hits = 0;
                for (int step = 0; step < 300; step++) {
                    List<Integer> copy = sharedSet.snapshot();
                    for (Integer val : copy) {
                        if (val % 1000 == 0 && sharedSet.contains(val)) {
                            hits++;
                        }
                    }
                    try {
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                readerFoundCounts[readerIdx] = hits;
                System.out.printf("[Czytelnik-%d] zakonczyl odczyty (trafienia kontrolne: %d, ostatni rozmiar: %d)%n",
                        readerIdx + 1, hits, sharedSet.size());
            }, "Czytelnik-" + (r + 1));
            readers.add(reader);
            reader.start();
        }

        for (Thread writer : writers) {
            writer.join();
        }
        for (Thread reader : readers) {
            reader.join();
        }

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        int expectedSize = WRITER_COUNT * ITEMS_PER_WRITER;
        long expectedSum = (long) expectedSize * (expectedSize + 1) / 2L;

        System.out.println("\nPodsumowanie (HashSet + metody synchronized):");
        System.out.println("Oczekiwany rozmiar zbioru: " + expectedSize + " | Rzeczywisty: " + sharedSet.size());
        System.out.println("Oczekiwana suma elementow: " + expectedSum + " | Rzeczywista: " + sharedSet.sumElements());
        System.out.println("Czas wykonania:            " + elapsedMs + " ms");
    }
}
```

### 2. zadanie1b - CollectionsSynchronizedSetDemo.java
```java
package zadanie1b;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CollectionsSynchronizedSetDemo {

    private static final int WRITER_COUNT = 2;
    private static final int READER_COUNT = 2;
    private static final int ITEMS_PER_WRITER = 2000;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep do Collections.synchronizedSet(new HashSet<>())\n");

        Set<Integer> sharedSet = Collections.synchronizedSet(new HashSet<>());
        long startNs = System.nanoTime();

        List<Thread> writers = new ArrayList<>();
        for (int w = 0; w < WRITER_COUNT; w++) {
            final int writerId = w;
            Thread writer = new Thread(() -> {
                int start = writerId * ITEMS_PER_WRITER + 1;
                int end = start + ITEMS_PER_WRITER;
                for (int i = start; i < end; i++) {
                    sharedSet.add(i);
                }
                System.out.printf("[Pisarz-%d] zakonczyl zapis zakresu [%d..%d]%n",
                        writerId + 1, start, end - 1);
            }, "Pisarz-" + (w + 1));
            writers.add(writer);
            writer.start();
        }

        List<Thread> readers = new ArrayList<>();
        for (int r = 0; r < READER_COUNT; r++) {
            final int readerId = r + 1;
            Thread reader = new Thread(() -> {
                int iterationsWithElements = 0;
                for (int step = 0; step < 300; step++) {
                    int countSnapshot;
                    synchronized (sharedSet) {
                        countSnapshot = 0;
                        for (Integer value : sharedSet) {
                            if (value > 0) {
                                countSnapshot++;
                            }
                        }
                    }
                    if (countSnapshot > 0) {
                        iterationsWithElements++;
                    }
                    try {
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                System.out.printf("[Czytelnik-%d] bezpieczna iteracja z recznym synchronized (kroki niepuste: %d)%n",
                        readerId, iterationsWithElements);
            }, "Czytelnik-" + readerId);
            readers.add(reader);
            reader.start();
        }

        for (Thread writer : writers) {
            writer.join();
        }
        for (Thread reader : readers) {
            reader.join();
        }

        long actualSum = 0L;
        int actualSize;
        synchronized (sharedSet) {
            actualSize = sharedSet.size();
            for (Integer value : sharedSet) {
                actualSum += value;
            }
        }

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        int expectedSize = WRITER_COUNT * ITEMS_PER_WRITER;
        long expectedSum = (long) expectedSize * (expectedSize + 1) / 2L;

        System.out.println("\nPodsumowanie (Collections.synchronizedSet):");
        System.out.println("Oczekiwany rozmiar zbioru: " + expectedSize + " | Rzeczywisty: " + actualSize);
        System.out.println("Oczekiwana suma elementow: " + expectedSum + " | Rzeczywista: " + actualSum);
        System.out.println("Czas wykonania:            " + elapsedMs + " ms");
    }
}
```

### 3. zadanie1c - ConcurrentSkipListSetDemo.java
```java
package zadanie1c;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableSet;
import java.util.concurrent.ConcurrentSkipListSet;

public class ConcurrentSkipListSetDemo {

    private static final int WRITER_COUNT = 2;
    private static final int READER_COUNT = 2;
    private static final int ITEMS_PER_WRITER = 2000;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep do ConcurrentSkipListSet (iteratory slabo spojne)\n");

        NavigableSet<Integer> sharedSet = new ConcurrentSkipListSet<>();
        long startNs = System.nanoTime();

        List<Thread> writers = new ArrayList<>();
        for (int w = 0; w < WRITER_COUNT; w++) {
            final int writerId = w;
            Thread writer = new Thread(() -> {
                int start = writerId * ITEMS_PER_WRITER + 1;
                int end = start + ITEMS_PER_WRITER;
                for (int i = end - 1; i >= start; i--) {
                    sharedSet.add(i);
                }
                System.out.printf("[Pisarz-%d] zapisal w odwrotnej kolejnosci zakres [%d..%d]%n",
                        writerId + 1, start, end - 1);
            }, "Pisarz-" + (w + 1));
            writers.add(writer);
            writer.start();
        }

        List<Thread> readers = new ArrayList<>();
        for (int r = 0; r < READER_COUNT; r++) {
            final int readerId = r + 1;
            Thread reader = new Thread(() -> {
                int maxObserved = 0;
                for (int step = 0; step < 300; step++) {
                    for (Integer value : sharedSet) {
                        if (value > maxObserved) {
                            maxObserved = value;
                        }
                    }
                    try {
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                System.out.printf("[Czytelnik-%d] iterowal bez blokad (maksymalna zaobserwowana wartosc: %d)%n",
                        readerId, maxObserved);
            }, "Czytelnik-" + readerId);
            readers.add(reader);
            reader.start();
        }

        for (Thread writer : writers) {
            writer.join();
        }
        for (Thread reader : readers) {
            reader.join();
        }

        long actualSum = 0L;
        for (Integer value : sharedSet) {
            actualSum += value;
        }

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        int expectedSize = WRITER_COUNT * ITEMS_PER_WRITER;
        long expectedSum = (long) expectedSize * (expectedSize + 1) / 2L;

        System.out.println("\nPodsumowanie (ConcurrentSkipListSet):");
        System.out.println("Pierwszy / ostatni element: " + sharedSet.first() + " / " + sharedSet.last());
        System.out.println("Oczekiwany rozmiar zbioru:  " + expectedSize + " | Rzeczywisty: " + sharedSet.size());
        System.out.println("Oczekiwana suma elementow:  " + expectedSum + " | Rzeczywista: " + actualSum);
        System.out.println("Czas wykonania:             " + elapsedMs + " ms");
    }
}
```

### 4. zadanie1d - CopyOnWriteArraySetDemo.java
```java
package zadanie1d;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public class CopyOnWriteArraySetDemo {

    private static final int WRITER_COUNT = 2;
    private static final int READER_COUNT = 3;
    private static final int ITEMS_PER_WRITER = 400;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep do CopyOnWriteArraySet (kopiowanie przy zapisie)\n");

        Set<Integer> sharedSet = new CopyOnWriteArraySet<>();
        long startNs = System.nanoTime();

        List<Thread> writers = new ArrayList<>();
        for (int w = 0; w < WRITER_COUNT; w++) {
            final int writerId = w;
            Thread writer = new Thread(() -> {
                int start = writerId * ITEMS_PER_WRITER + 1;
                int end = start + ITEMS_PER_WRITER;
                for (int i = start; i < end; i++) {
                    sharedSet.add(i);
                }
                System.out.printf("[Pisarz-%d] zakonczyl zapis zakresu [%d..%d]%n",
                        writerId + 1, start, end - 1);
            }, "Pisarz-" + (w + 1));
            writers.add(writer);
            writer.start();
        }

        List<Thread> readers = new ArrayList<>();
        for (int r = 0; r < READER_COUNT; r++) {
            final int readerId = r + 1;
            Thread reader = new Thread(() -> {
                int lastSnapshotSize = 0;
                for (int step = 0; step < 150; step++) {
                    int count = 0;
                    for (Integer ignored : sharedSet) {
                        count++;
                    }
                    lastSnapshotSize = count;
                    try {
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                System.out.printf("[Czytelnik-%d] iterowal po migawce bez blokad (ostatnia migawka: %d elem.)%n",
                        readerId, lastSnapshotSize);
            }, "Czytelnik-" + readerId);
            readers.add(reader);
            reader.start();
        }

        for (Thread writer : writers) {
            writer.join();
        }
        for (Thread reader : readers) {
            reader.join();
        }

        long actualSum = 0L;
        for (Integer value : sharedSet) {
            actualSum += value;
        }

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        int expectedSize = WRITER_COUNT * ITEMS_PER_WRITER;
        long expectedSum = (long) expectedSize * (expectedSize + 1) / 2L;

        System.out.println("\nPodsumowanie (CopyOnWriteArraySet):");
        System.out.println("Oczekiwany rozmiar zbioru: " + expectedSize + " | Rzeczywisty: " + sharedSet.size());
        System.out.println("Oczekiwana suma elementow: " + expectedSum + " | Rzeczywista: " + actualSum);
        System.out.println("Czas wykonania:            " + elapsedMs + " ms");
    }
}
```

### 5. zadanie2 - MaintenanceSimulationDemo.java
```java
package zadanie2;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public class MaintenanceSimulationDemo {

    static final class FailureReport {
        static final FailureReport SHUTDOWN_PILL = new FailureReport(-1, -1, "KONIEC");

        private final int reportId;
        private final int residentId;
        private final String issue;

        FailureReport(int reportId, int residentId, String issue) {
            this.reportId = reportId;
            this.residentId = residentId;
            this.issue = issue;
        }

        @Override
        public String toString() {
            return String.format("#%d (Mieszkanie %d: %s)", reportId, residentId, issue);
        }
    }

    static final class SimulationConfig {
        final String name;
        final int residentCount;
        final int checkIntervalMs;
        final double failureProbability;
        final int minRepairMs;
        final int maxRepairMs;
        final int queueCapacity;
        final long durationMs;

        SimulationConfig(String name, int residentCount, int checkIntervalMs, double failureProbability,
                         int minRepairMs, int maxRepairMs, int queueCapacity, long durationMs) {
            this.name = name;
            this.residentCount = residentCount;
            this.checkIntervalMs = checkIntervalMs;
            this.failureProbability = failureProbability;
            this.minRepairMs = minRepairMs;
            this.maxRepairMs = maxRepairMs;
            this.queueCapacity = queueCapacity;
            this.durationMs = durationMs;
        }
    }

    static final class Resident implements Runnable {
        private static final String[] ISSUES = {
                "wyciek wody", "brak napiecia", "nieszczelne okno", "awaria domofonu", "niedrozny odplyw"
        };

        private final int id;
        private final SimulationConfig config;
        private final BlockingQueue<FailureReport> queue;
        private final AtomicInteger reportCounter;
        private final AtomicInteger submittedCount;

        Resident(int id, SimulationConfig config, BlockingQueue<FailureReport> queue,
                 AtomicInteger reportCounter, AtomicInteger submittedCount) {
            this.id = id;
            this.config = config;
            this.queue = queue;
            this.reportCounter = reportCounter;
            this.submittedCount = submittedCount;
        }

        @Override
        public void run() {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(config.checkIntervalMs);
                    if (rnd.nextDouble() < config.failureProbability) {
                        int num = reportCounter.incrementAndGet();
                        String desc = ISSUES[rnd.nextInt(ISSUES.length)];
                        FailureReport report = new FailureReport(num, id, desc);
                        boolean fullBeforePut = queue.remainingCapacity() == 0;
                        if (fullBeforePut) {
                            System.out.printf("[Mieszkaniec %d] Kolejka pelna (%d) - oczekiwanie na zgloszenie %s%n",
                                    id, config.queueCapacity, report);
                        }
                        queue.put(report);
                        submittedCount.incrementAndGet();
                        System.out.printf("[Mieszkaniec %d] Zgloszono awarie: %s | w kolejce: %d%n",
                                id, report, queue.size());
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    static final class MaintenanceWorker implements Runnable {
        private final SimulationConfig config;
        private final BlockingQueue<FailureReport> queue;
        private final AtomicInteger repairedCount;

        MaintenanceWorker(SimulationConfig config, BlockingQueue<FailureReport> queue,
                          AtomicInteger repairedCount) {
            this.config = config;
            this.queue = queue;
            this.repairedCount = repairedCount;
        }

        @Override
        public void run() {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            try {
                while (true) {
                    if (queue.isEmpty()) {
                        System.out.println("[Konserwator] Brak zgloszen - oczekiwanie na kolejce...");
                    }
                    FailureReport report = queue.take();
                    if (report == FailureReport.SHUTDOWN_PILL) {
                        break;
                    }
                    int repairTime = config.minRepairMs == config.maxRepairMs
                            ? config.minRepairMs
                            : rnd.nextInt(config.minRepairMs, config.maxRepairMs + 1);
                    System.out.printf("[Konserwator] Rozpoczeto naprawe %s (czas: %d ms)%n",
                            report, repairTime);
                    Thread.sleep(repairTime);
                    repairedCount.incrementAndGet();
                    System.out.printf("[Konserwator] Naprawiono %s | pozostalo w kolejce: %d%n",
                            report, queue.size());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Symulacja konserwatora budynku z wykorzystaniem BlockingQueue\n");

        List<SimulationConfig> scenarios = List.of(
                new SimulationConfig("Scenariusz 1: Niska czestotliwosc awarii",
                        3, 300, 0.25, 100, 300, 10, 1800),
                new SimulationConfig("Scenariusz 2: Srednie obciazenie budynku",
                        5, 220, 0.50, 150, 400, 10, 2000),
                new SimulationConfig("Scenariusz 3: Wysokie obciazenie i maly bufor",
                        7, 150, 0.75, 300, 600, 4, 2000)
        );

        for (SimulationConfig cfg : scenarios) {
            runScenario(cfg);
        }
    }

    private static void runScenario(SimulationConfig cfg) throws InterruptedException {
        System.out.printf("=== %s ===%n", cfg.name);
        System.out.printf("Parametry: osoby=%d, odstep=%d ms, p=%.2f, naprawa=%d-%d ms, bufor=%d%n",
                cfg.residentCount, cfg.checkIntervalMs, cfg.failureProbability,
                cfg.minRepairMs, cfg.maxRepairMs, cfg.queueCapacity);

        BlockingQueue<FailureReport> queue = new LinkedBlockingQueue<>(cfg.queueCapacity);
        AtomicInteger reportCounter = new AtomicInteger(0);
        AtomicInteger submittedCount = new AtomicInteger(0);
        AtomicInteger repairedCount = new AtomicInteger(0);

        Thread maintainer = new Thread(
                new MaintenanceWorker(cfg, queue, repairedCount), "Konserwator");
        maintainer.start();

        List<Thread> residents = new ArrayList<>();
        for (int i = 1; i <= cfg.residentCount; i++) {
            Thread resident = new Thread(
                    new Resident(i, cfg, queue, reportCounter, submittedCount), "Mieszkaniec-" + i);
            residents.add(resident);
            resident.start();
        }

        Thread.sleep(cfg.durationMs);

        for (Thread resident : residents) {
            resident.interrupt();
        }
        for (Thread resident : residents) {
            resident.join();
        }

        queue.put(FailureReport.SHUTDOWN_PILL);
        maintainer.join();

        System.out.printf("Podsumowanie [%s]: zgloszono=%d, naprawiono=%d, w kolejce=%d%n%n",
                cfg.name, submittedCount.get(), repairedCount.get(), queue.size());
    }
}
```
