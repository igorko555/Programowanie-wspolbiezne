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
Celem laboratorium było zbadanie mechanizmów bezpiecznego dostępu wielowątkowego do zbiorów danych (HashSet z własną synchronizacją, Collections.synchronizedSet, ConcurrentSkipListSet oraz CopyOnWriteArraySet) oraz stworzenie symulacji konserwatora budynku z kolejką blokującą BlockingQueue dla różnych parametrów.

---

## 2. Przebieg ćwiczenia

### 1. Wielowątkowy zapis i odczyt danych w zbiorach
W pierwszym zadaniu utworzono program Zadanie1 porównujący cztery sposoby bezpiecznego dostępu wielowątkowego do zbioru liczb całkowitych przez dwa wątki zapisujące i dwa czytające: klasę opakowującą SyncHashSetWrapper z metodami synchronized, dekorator Collections.synchronizedSet wymagający ręcznego bloku synchronized podczas iteracji, posortowany zbiór ConcurrentSkipListSet oraz zbiór CopyOnWriteArraySet tworzący kopię tablicy przy zapisie.

Wszystkie cztery warianty zakończyły się bez wyjątku ConcurrentModificationException, uzyskując oczekiwaną liczbę 1000 unikalnych elementów oraz sumę kontrolną równą 500 500.

*Rysunek 1. Wyniki wielowątkowego zapisu i odczytu dla czterech rodzajów zbiorów.*

### 2. Symulacja konserwatora budynku z wykorzystaniem BlockingQueue
W drugim zadaniu zaimplementowano aplikację Zadanie2, w której wątki mieszkańców (Resident) okresowo sprawdzają mieszkania i zgłaszają wykryte awarie do kolejki blokującej LinkedBlockingQueue, natomiast wątek konserwatora (Maintainer) pobiera je za pomocą metody take() i usuwa usterki w losowym czasie.

Gdy kolejka jest pusta, konserwator automatycznie oczekuje na nowe zgłoszenie. Przetestowano trzy zestawy parametrów różniące się liczbą osób (3, 5, 7), odstępem pomiędzy kontrolami (300 ms, 220 ms, 150 ms), prawdopodobieństwem awarii (0.30, 0.55, 0.80) oraz zakresem czasu naprawy.

*Rysunek 2. Przebieg trzech testów symulacji konserwatora budynku dla różnych parametrów.*

---

## 3. Kody źródłowe

### 1. zadanie1 - Zadanie1.java
```java
package zadanie1;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CopyOnWriteArraySet;

public class Zadanie1 {

    private static final int ITEMS_PER_WRITER = 500;

    static class SyncHashSetWrapper {
        private final Set<Integer> set = new HashSet<>();

        public synchronized void add(int value) {
            set.add(value);
        }

        public synchronized int size() {
            return set.size();
        }

        public synchronized long sum() {
            long total = 0;
            for (int v : set) {
                total += v;
            }
            return total;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("a) HashSet z wlasna synchronizacja (metody synchronized)");
        testCustomHashSet();

        System.out.println("\nb) Collections.synchronizedSet(new HashSet<>())");
        testSet("synchronizedSet", Collections.synchronizedSet(new HashSet<>()), true);

        System.out.println("\nc) ConcurrentSkipListSet");
        testSet("ConcurrentSkipListSet", new ConcurrentSkipListSet<>(), false);

        System.out.println("\nd) CopyOnWriteArraySet");
        testSet("CopyOnWriteArraySet", new CopyOnWriteArraySet<>(), false);
    }

    private static void testCustomHashSet() throws InterruptedException {
        SyncHashSetWrapper wrapper = new SyncHashSetWrapper();
        Thread w1 = new Thread(() -> {
            for (int i = 1; i <= ITEMS_PER_WRITER; i++) wrapper.add(i);
        });
        Thread w2 = new Thread(() -> {
            for (int i = ITEMS_PER_WRITER + 1; i <= 2 * ITEMS_PER_WRITER; i++) wrapper.add(i);
        });
        Thread r1 = new Thread(() -> {
            for (int i = 0; i < 20; i++) wrapper.sum();
        });
        Thread r2 = new Thread(() -> {
            for (int i = 0; i < 20; i++) wrapper.size();
        });

        w1.start(); w2.start(); r1.start(); r2.start();
        w1.join(); w2.join(); r1.join(); r2.join();

        System.out.println("Rozmiar koncowy: " + wrapper.size() + ", suma: " + wrapper.sum());
    }

    private static void testSet(String label, Set<Integer> set, boolean lockOnIterate) throws InterruptedException {
        Thread w1 = new Thread(() -> {
            for (int i = 1; i <= ITEMS_PER_WRITER; i++) set.add(i);
        });
        Thread w2 = new Thread(() -> {
            for (int i = ITEMS_PER_WRITER + 1; i <= 2 * ITEMS_PER_WRITER; i++) set.add(i);
        });

        Runnable readerTask = () -> {
            for (int i = 0; i < 20; i++) {
                long tempSum = 0;
                if (lockOnIterate) {
                    synchronized (set) {
                        for (Integer v : set) tempSum += v;
                    }
                } else {
                    for (Integer v : set) tempSum += v;
                }
                if (tempSum < 0) System.out.println(tempSum);
            }
        };

        Thread r1 = new Thread(readerTask);
        Thread r2 = new Thread(readerTask);

        w1.start(); w2.start(); r1.start(); r2.start();
        w1.join(); w2.join(); r1.join(); r2.join();

        long sum = 0;
        for (Integer v : set) sum += v;
        System.out.println(label + " -> rozmiar koncowy: " + set.size() + ", suma: " + sum);
    }
}
```

### 2. zadanie2 - Zadanie2.java
```java
package zadanie2;

import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class Zadanie2 {

    static class Resident extends Thread {
        private final int id;
        private final BlockingQueue<String> queue;
        private final int checkIntervalMs;
        private final double failureProb;
        private final Random random = new Random();

        Resident(int id, BlockingQueue<String> queue, int checkIntervalMs, double failureProb) {
            this.id = id;
            this.queue = queue;
            this.checkIntervalMs = checkIntervalMs;
            this.failureProb = failureProb;
        }

        @Override
        public void run() {
            try {
                while (!isInterrupted()) {
                    Thread.sleep(checkIntervalMs);
                    if (random.nextDouble() < failureProb) {
                        String report = "Awaria z mieszkania #" + id;
                        queue.put(report);
                        System.out.println("[Mieszkaniec " + id + "] Zgloszono: " + report
                                + " (kolejka=" + queue.size() + ")");
                    }
                }
            } catch (InterruptedException e) {
                interrupt();
            }
        }
    }

    static class Maintainer extends Thread {
        private final BlockingQueue<String> queue;
        private final int minRepairMs;
        private final int maxRepairMs;
        private final Random random = new Random();
        int repairedCount = 0;

        Maintainer(BlockingQueue<String> queue, int minRepairMs, int maxRepairMs) {
            this.queue = queue;
            this.minRepairMs = minRepairMs;
            this.maxRepairMs = maxRepairMs;
        }

        @Override
        public void run() {
            try {
                while (true) {
                    if (queue.isEmpty()) {
                        System.out.println("[Konserwator] Brak zgloszen - czeka...");
                    }
                    String report = queue.take();
                    if ("STOP".equals(report)) {
                        break;
                    }
                    int repairTime = minRepairMs + random.nextInt(maxRepairMs - minRepairMs + 1);
                    System.out.println("[Konserwator] Naprawia: " + report + " (" + repairTime + " ms)");
                    Thread.sleep(repairTime);
                    repairedCount++;
                }
            } catch (InterruptedException e) {
                interrupt();
            }
        }
    }

    private static void runTest(String name, int residentsCount, int checkMs, double prob,
                                int minRepairMs, int maxRepairMs) throws InterruptedException {
        System.out.println("=== " + name + " ===");
        System.out.printf("Osoby=%d, odstep=%d ms, p=%.2f, naprawa=%d-%d ms%n",
                residentsCount, checkMs, prob, minRepairMs, maxRepairMs);

        BlockingQueue<String> queue = new LinkedBlockingQueue<>(5);
        Maintainer maintainer = new Maintainer(queue, minRepairMs, maxRepairMs);
        maintainer.start();

        Resident[] residents = new Resident[residentsCount];
        for (int i = 0; i < residentsCount; i++) {
            residents[i] = new Resident(i + 1, queue, checkMs, prob);
            residents[i].start();
        }

        Thread.sleep(1800);

        for (Resident r : residents) {
            r.interrupt();
        }
        for (Resident r : residents) {
            r.join();
        }

        queue.put("STOP");
        maintainer.join();
        System.out.println("Naprawiono lacznie: " + maintainer.repairedCount + "\n");
    }

    public static void main(String[] args) throws InterruptedException {
        runTest("Test 1 (malo awarii)", 3, 300, 0.30, 100, 300);
        runTest("Test 2 (srednie obciazenie)", 5, 220, 0.55, 150, 350);
        runTest("Test 3 (duzo awarii)", 7, 150, 0.80, 250, 450);
    }
}
```
