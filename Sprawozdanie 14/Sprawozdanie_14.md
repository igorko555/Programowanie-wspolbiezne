# Politechnika Świętokrzyska w Kielcach
## Wydział Elektrotechniki, Automatyki i Informatyki
### Katedra Systemów Informatycznych

---

| **Politechnika Świętokrzyska**<br>**Wydział Elektrotechniki Automatyki i Informatyki** |
| :--- |
| **Programowanie Współbieżne – Laboratorium** |
| **Numer grupy:** 3ID11B &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Autor:** Ihor Namachynskyi / Artem Hizhovskyi &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Data wykonania ćwiczenia:** |
| **Sprawozdanie nr 14: Anulowanie zadań, blokady jawne Lock i ReadWriteLock oraz zmienne atomowe** |

---

## 1. Cel ćwiczenia
Celem laboratorium było zaprezentowanie w jednym programie czterech sposobów bezpiecznego anulowania zadań (zmienna volatile, przerwanie wątku, interfejs Future oraz pigułka z trucizną) oraz porównanie trzech mechanizmów synchronizacji wspólnych danych przy dwóch wątkach czytających i jednym modyfikującym (AtomicInteger, Lock oraz ReadWriteLock).

---

## 2. Przebieg ćwiczenia

### 1. Kooperatywne anulowanie zadań wielowątkowych
W pierwszym zadaniu opracowano program Zadanie1 demonstrujący cztery metody zatrzymywania pracy wątku: sprawdzanie współdzielonej flagi volatile boolean canceled, wywołanie metody interrupt() wraz z obsługą wyjątku InterruptedException, anulowanie zadania w egzekutorze poprzez future.cancel(true) oraz wysłanie specjalnego komunikatu kończącego STOP (tzw. pigułka z trucizną) przez kolejkę BlockingQueue.

Wszystkie cztery warianty zakończyły wykonywanie zadań w sposób bezpieczny i przewidywalny po przetworzeniu zaplanowanych kroków.

*Rysunek 1. Działanie czterech mechanizmów anulowania zadań w programie Zadanie1.*

### 2. Współbieżny dostęp dwóch wątków czytających i jednego pisarza
W drugim zadaniu utworzono program Zadanie2, w którym dwa wątki czytające oraz jeden wątek modyfikujący współdzielą atrybut klasy na trzy sposoby: za pomocą klasy atomowej AtomicInteger bez użycia blokad, przy użyciu wyłącznej blokady ReentrantLock zwalnianej w bloku finally oraz poprzez blokadę ReentrantReadWriteLock rozdzieloną na readLock i writeLock.

W każdym z wariantów pisarz zaktualizował wspólny licznik trzy razy o 10, uzyskując końcową spójną wartość równą 30.

*Rysunek 2. Wyniki współpracy dwóch czytelników i pisarza dla AtomicInteger, Lock oraz ReadWriteLock.*

---

## 3. Kody źródłowe

### 1. zadanie1 - Zadanie1.java
```java
package zadanie1;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;

public class Zadanie1 {

    private static volatile boolean canceled = false;

    public static void main(String[] args) throws Exception {
        System.out.println("a) Anulowanie przez wspoldzielona zmienna (volatile)");
        testVolatileFlag();

        System.out.println("\nb) Anulowanie przez przerwanie (interrupt)");
        testInterrupt();

        System.out.println("\nc) Anulowanie przez interfejs Future");
        testFuture();

        System.out.println("\nd) Anulowanie przez pigulke z trucizna");
        testPoisonPill();
    }

    private static void testVolatileFlag() throws InterruptedException {
        canceled = false;
        Thread worker = new Thread(() -> {
            int step = 0;
            while (!canceled) {
                step++;
                System.out.println("  [Volatile] Krok " + step);
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            System.out.println("  [Volatile] Zatrzymano po kroku " + step);
        });

        worker.start();
        Thread.sleep(320);
        canceled = true;
        worker.join();
    }

    private static void testInterrupt() throws InterruptedException {
        Thread worker = new Thread(() -> {
            int step = 0;
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    step++;
                    System.out.println("  [Interrupt] Krok " + step);
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                System.out.println("  [Interrupt] Przerwano podczas sleep() po kroku " + step);
            }
        });

        worker.start();
        Thread.sleep(320);
        worker.interrupt();
        worker.join();
    }

    private static void testFuture() throws InterruptedException {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<?> future = executor.submit(() -> {
            int step = 0;
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    step++;
                    System.out.println("  [Future] Krok " + step);
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                System.out.println("  [Future] Zadanie przerwane po kroku " + step);
            }
        });

        Thread.sleep(320);
        boolean result = future.cancel(true);
        System.out.println("  [Future] future.cancel(true) = " + result + ", isCancelled = " + future.isCancelled());
        executor.shutdown();
    }

    private static void testPoisonPill() throws InterruptedException {
        BlockingQueue<String> queue = new LinkedBlockingQueue<>();
        String poisonPill = "STOP";

        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 3; i++) {
                    queue.put("Zlecenie-" + i);
                    Thread.sleep(80);
                }
                System.out.println("  [PoisonPill] Producent wysyla STOP");
                queue.put(poisonPill);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        Thread consumer = new Thread(() -> {
            try {
                while (true) {
                    String item = queue.take();
                    if (poisonPill.equals(item)) {
                        System.out.println("  [PoisonPill] Konsument odebral STOP i konczy prace");
                        break;
                    }
                    System.out.println("  [PoisonPill] Przetworzono: " + item);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
    }
}
```

### 2. zadanie2 - Zadanie2.java
```java
package zadanie2;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class Zadanie2 {

    static class SharedData {
        int value = 0;
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("a) Zmienna niepodzielna (AtomicInteger)");
        testAtomic();

        System.out.println("\nb) Obiekt klasy Lock (ReentrantLock)");
        testLock();

        System.out.println("\nc) Obiekt klasy ReadWriteLock (ReentrantReadWriteLock)");
        testReadWriteLock();
    }

    private static void testAtomic() throws InterruptedException {
        AtomicInteger sharedValue = new AtomicInteger(0);

        Thread writer = new Thread(() -> {
            for (int i = 1; i <= 3; i++) {
                int newVal = sharedValue.addAndGet(10);
                System.out.println("  [Pisarz] Zapisano: " + newVal);
                sleepQuietly(100);
            }
        });

        Runnable readerTask = () -> {
            for (int i = 1; i <= 3; i++) {
                System.out.println("  [" + Thread.currentThread().getName() + "] Odczyt: " + sharedValue.get());
                sleepQuietly(90);
            }
        };

        Thread r1 = new Thread(readerTask, "Czytelnik-1");
        Thread r2 = new Thread(readerTask, "Czytelnik-2");
        writer.start(); r1.start(); r2.start();
        writer.join(); r1.join(); r2.join();
        System.out.println("  Koncowa wartosc AtomicInteger: " + sharedValue.get());
    }

    private static void testLock() throws InterruptedException {
        SharedData data = new SharedData();
        Lock lock = new ReentrantLock();

        Thread writer = new Thread(() -> {
            for (int i = 1; i <= 3; i++) {
                lock.lock();
                try {
                    data.value += 10;
                    System.out.println("  [Pisarz] Zapisano: " + data.value);
                    sleepQuietly(80);
                } finally {
                    lock.unlock();
                }
                sleepQuietly(50);
            }
        });

        Runnable readerTask = () -> {
            for (int i = 1; i <= 3; i++) {
                lock.lock();
                try {
                    System.out.println("  [" + Thread.currentThread().getName() + "] Odczyt (wylaczny): " + data.value);
                    sleepQuietly(60);
                } finally {
                    lock.unlock();
                }
                sleepQuietly(40);
            }
        };

        Thread r1 = new Thread(readerTask, "Czytelnik-1");
        Thread r2 = new Thread(readerTask, "Czytelnik-2");
        writer.start(); r1.start(); r2.start();
        writer.join(); r1.join(); r2.join();
        System.out.println("  Koncowa wartosc Lock: " + data.value);
    }

    private static void testReadWriteLock() throws InterruptedException {
        SharedData data = new SharedData();
        ReadWriteLock rwLock = new ReentrantReadWriteLock();
        Lock readLock = rwLock.readLock();
        Lock writeLock = rwLock.writeLock();

        Thread writer = new Thread(() -> {
            for (int i = 1; i <= 3; i++) {
                writeLock.lock();
                try {
                    data.value += 10;
                    System.out.println("  [Pisarz] Zapisano (writeLock): " + data.value);
                    sleepQuietly(80);
                } finally {
                    writeLock.unlock();
                }
                sleepQuietly(50);
            }
        });

        Runnable readerTask = () -> {
            for (int i = 1; i <= 3; i++) {
                readLock.lock();
                try {
                    System.out.println("  [" + Thread.currentThread().getName() + "] Odczyt (readLock): " + data.value);
                    sleepQuietly(60);
                } finally {
                    readLock.unlock();
                }
                sleepQuietly(40);
            }
        };

        Thread r1 = new Thread(readerTask, "Czytelnik-1");
        Thread r2 = new Thread(readerTask, "Czytelnik-2");
        writer.start(); r1.start(); r2.start();
        writer.join(); r1.join(); r2.join();
        System.out.println("  Koncowa wartosc ReadWriteLock: " + data.value);
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```
