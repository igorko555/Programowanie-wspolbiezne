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
Celem laboratorium było opanowanie bezpiecznych mechanizmów kooperatywnego anulowania zadań w języku Java (współdzielona zmienna volatile, przerwanie wątku, interfejs Future oraz pigułka z trucizną) oraz porównanie trzech metod synchronizacji jednoczesnego dostępu dwóch wątków czytających i jednego modyfikującego (AtomicInteger, ReentrantLock, ReentrantReadWriteLock).

---

## 2. Przebieg ćwiczenia

### 1. Anulowanie zadania za pomocą współdzielonej zmiennej
W podpunkcie 1a utworzono program CancelByVolatileFlagDemo z klasą roboczą VolatileStopWorker posiadającą flagę private volatile boolean canceled. Wątek roboczy sprawdzał stan flagi w warunku pętli przed każdym kolejnym krokiem obliczeń.

Po wywołaniu metody cancel() przez wątek główny modyfikator volatile zapewnił natychmiastową widoczność zmiany w pamięci roboczej wątku roboczego, co doprowadziło do czystego zatrzymania pętli.

*Rysunek 1. Zatrzymanie wątku roboczego za pomocą współdzielonej flagi volatile.*

### 2. Anulowanie zadania za pomocą przerwania wątku
W podpunkcie 1b zaimplementowano aplikację CancelByInterruptDemo wykorzystującą wbudowany mechanizm przerwań klasy Thread. Wątek sprawdzał metodę isInterrupted() w pętli oraz obsługiwał wyjątek InterruptedException podczas uśpienia w metodzie sleep().

Wywołanie worker.interrupt() natychmiast przerwało uśpiony wątek i pozwoliło na poprawne zakończenie pracy z zachowaniem statusu przerwania.

*Rysunek 2. Przerwanie zadania metodą interrupt() i obsługa InterruptedException.*

### 3. Anulowanie zadania za pomocą interfejsu Future
W podpunkcie 1c opracowano program CancelByFutureDemo uruchamiający zadanie Callable w jednowątkowym egzekutorze ExecutorService. Po upływie 520 ms wątek główny wywołał metodę future.cancel(true), wymuszając przerwanie bieżącego wątku wykonującego zadanie.

Weryfikacja właściwości isCancelled() oraz isDone() zwróciła wartość true, a wywołanie future.get() poprawnie zgłosiło oczekiwany wyjątek CancellationException.

*Rysunek 3. Anulowanie zadania asynchronicznego poprzez obiekt Future.*

### 4. Anulowanie zadania przy użyciu pigułki z trucizną
W podpunkcie 1d zrealizowano wzorzec producent-konsument w programie CancelByPoisonPillDemo z wykorzystaniem kolejki blokującej LinkedBlockingQueue oraz specjalnego obiektu kończącego POISON_PILL.

Po wysłaniu wszystkich pięciu zleceń producent umieścił w kolejce obiekt POISON_PILL. Konsument przetworzył wszystkie wcześniejsze zlecenia zgodnie z kolejnością FIFO, a po napotkaniu znacznika bezpiecznie zakończył pętlę.

*Rysunek 4. Zatrzymanie usługi producent-konsument z użyciem pigułki z trucizną.*

### 5. Współbieżny dostęp do danych przez zmienną niepodzielną AtomicInteger
W podpunkcie 2a utworzono program AtomicAccessDemo z klasą AtomicAttributeBox przechowującą współdzielony licznik AtomicInteger. Jeden wątek pisarza wykonywał atomowe przyrosty przez addAndGet(10), podczas gdy dwa wątki czytające równolegle odczytywały bieżący stan metodą get().

Operacje oparte na mechanizmie CAS zapewniły bezblokadową spójność odczytów oraz dokładną wartość końcową równą 100.

*Rysunek 5. Współpraca dwóch czytelników i jednego pisarza na zmiennej AtomicInteger.*

### 6. Współbieżny dostęp za pomocą klasy Lock (ReentrantLock)
W podpunkcie 2b napisano aplikację LockAccessDemo chroniącą wspólny atrybut za pomocą jawnej blokady ReentrantLock zwalnianej zawsze w bloku finally. Zarówno odczyt, jak i zapis wymagały uzyskania tej samej wyłącznej blokady.

Znaczniki czasu w logach wykazały, że czytelnicy musieli wykonywać swoje odczyty sekwencyjnie jeden po drugim, co przełożyło się na łączny czas wykonania około 1.9 s.

*Rysunek 6. Sekwencyjny dostęp czytelników i pisarza przy użyciu blokady ReentrantLock.*

### 7. Współbieżny dostęp za pomocą klasy ReadWriteLock
W podpunkcie 2c zaimplementowano program ReadWriteLockAccessDemo wykorzystujący blokadę ReentrantReadWriteLock rozdzieloną na współdzieloną blokadę odczytu readLock oraz wyłączną blokadę zapisu writeLock.

Pomiary czasowe potwierdziły, że oba wątki czytające rozpoczynały odczyt jednocześnie w tej samej milisekundzie, a blokada writeLock była wyłączna na czas modyfikacji, co skróciło całkowity czas działania programu do około 1.3 s.

*Rysunek 7. Równoległy odczyt dwóch czytelników przy użyciu ReadWriteLock.*

---

## 3. Kody źródłowe

### 1. zadanie1a - CancelByVolatileFlagDemo.java
```java
package zadanie1a;

import java.util.concurrent.TimeUnit;

class VolatileStopWorker implements Runnable {
    private volatile boolean canceled = false;

    public void cancel() {
        System.out.println("[Glowny] Ustawiam flage canceled = true (" + System.nanoTime() + ")");
        canceled = true;
    }

    @Override
    public void run() {
        long step = 0;
        long sum = 0;
        System.out.println("[Zadanie] Rozpoczynam obliczenia...");
        try {
            while (!canceled) {
                step++;
                sum += step;
                System.out.printf("[Zadanie] Krok %d | biezaca suma=%d%n", step, sum);
                TimeUnit.MILLISECONDS.sleep(150);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.printf("[Zadanie] Zatrzymano czysto przez flage volatile po %d krokach (suma=%d)%n", step, sum);
    }
}

public class CancelByVolatileFlagDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Anulowanie zadania za pomoca wspoldzielonej zmiennej volatile\n");

        VolatileStopWorker worker = new VolatileStopWorker();
        Thread thread = new Thread(worker, "Worker-Volatile");
        thread.start();

        TimeUnit.MILLISECONDS.sleep(550);
        worker.cancel();
        thread.join();

        System.out.println("Watek zakonczyl prace.");
    }
}
```

### 2. zadanie1b - CancelByInterruptDemo.java
```java
package zadanie1b;

import java.util.concurrent.TimeUnit;

class InterruptibleWorker extends Thread {
    @Override
    public void run() {
        int step = 0;
        System.out.println("[Zadanie] Start pracy w watku " + getName());
        try {
            while (!isInterrupted()) {
                step++;
                System.out.printf("[Zadanie] Przetwarzanie pakietu #%d%n", step);
                TimeUnit.MILLISECONDS.sleep(150);
            }
        } catch (InterruptedException e) {
            System.out.println("[Zadanie] Wyjatek InterruptedException! Flaga po wyjatku=" + isInterrupted());
            Thread.currentThread().interrupt();
        }
        System.out.println("[Zadanie] Koniec pracy po przerwaniu (przetworzono pakietow: " + step + ")");
    }
}

public class CancelByInterruptDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Anulowanie zadania za pomoca przerwania (interrupt)\n");

        InterruptibleWorker worker = new InterruptibleWorker();
        worker.setName("Worker-Interrupt");
        worker.start();

        TimeUnit.MILLISECONDS.sleep(550);
        System.out.println("[Glowny] Wysylam sygnal przerwania worker.interrupt()");
        worker.interrupt();
        worker.join();

        System.out.println("Watek zakonczyl prace.");
    }
}
```

### 3. zadanie1c - CancelByFutureDemo.java
```java
package zadanie1c;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class CancelByFutureDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Anulowanie zadania za pomoca interfejsu Future\n");

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Callable<Long> longTask = () -> {
            long total = 0;
            System.out.println("[Zadanie Future] Rozpoczecie obliczen...");
            try {
                for (int i = 1; i <= 20; i++) {
                    total += i * 10L;
                    System.out.println("[Zadanie Future] Etap " + i + " zakonczony");
                    TimeUnit.MILLISECONDS.sleep(150);
                }
            } catch (InterruptedException e) {
                System.out.println("[Zadanie Future] Przerwane przez Future.cancel(true) - czyszczenie zasobow");
                Thread.currentThread().interrupt();
            }
            return total;
        };

        Future<Long> future = executor.submit(longTask);
        TimeUnit.MILLISECONDS.sleep(520);

        boolean cancelled = future.cancel(true);
        System.out.println("[Glowny] Wywolano future.cancel(true) -> wynik=" + cancelled);
        System.out.println("[Glowny] isCancelled=" + future.isCancelled() + ", isDone=" + future.isDone());

        try {
            Long result = future.get();
            System.out.println("[Glowny] Wynik zadania: " + result);
        } catch (CancellationException e) {
            System.out.println("[Glowny] Przechwycono CancellationException przy wywolaniu future.get()");
        } catch (ExecutionException e) {
            System.out.println("[Glowny] Blad wykonania: " + e.getCause());
        } finally {
            executor.shutdown();
            executor.awaitTermination(2, TimeUnit.SECONDS);
        }

        System.out.println("Egzekutor zamkniety.");
    }
}
```

### 4. zadanie1d - CancelByPoisonPillDemo.java
```java
package zadanie1d;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class CancelByPoisonPillDemo {

    private static final String POISON_PILL = new String("__POISON_PILL__");

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Anulowanie zadania za pomoca pigulki z trucizna (Poison Pill)\n");

        BlockingQueue<String> queue = new LinkedBlockingQueue<>();

        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) {
                    String msg = "Zlecenie-" + i;
                    queue.put(msg);
                    System.out.println("[Producent] Dodano: " + msg);
                    TimeUnit.MILLISECONDS.sleep(100);
                }
                System.out.println("[Producent] Wysylam pigulke z trucizna (POISON_PILL)...");
                queue.put(POISON_PILL);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Producent");

        Thread consumer = new Thread(() -> {
            int processed = 0;
            try {
                while (true) {
                    String item = queue.take();
                    if (item == POISON_PILL) {
                        System.out.println("[Konsument] Napotkano POISON_PILL -> bezpieczne zakonczenie uslugi!");
                        break;
                    }
                    TimeUnit.MILLISECONDS.sleep(160);
                    processed++;
                    System.out.println("[Konsument] Przetworzono: " + item);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            System.out.println("[Konsument] Zakonczono po przetworzeniu " + processed + " elementow.");
        }, "Konsument");

        producer.start();
        consumer.start();

        producer.join();
        consumer.join();
    }
}
```

### 5. zadanie2a - AtomicAccessDemo.java
```java
package zadanie2a;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

class AtomicAttributeBox {
    private final AtomicInteger sharedCounter = new AtomicInteger(0);

    public int read() {
        return sharedCounter.get();
    }

    public int incrementAndWrite(int delta) {
        return sharedCounter.addAndGet(delta);
    }
}

public class AtomicAccessDemo {

    private static final int WRITER_UPDATES = 10;
    private static final int READER_CHECKS = 10;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep (2 czytelnikow + 1 pisarz): zmienna niepodzielna AtomicInteger\n");

        AtomicAttributeBox box = new AtomicAttributeBox();
        long startNs = System.nanoTime();

        Thread writer = new Thread(() -> {
            try {
                for (int i = 1; i <= WRITER_UPDATES; i++) {
                    int newVal = box.incrementAndWrite(10);
                    System.out.printf("[Pisarz     ] Zmodyfikowano atrybut -> %d%n", newVal);
                    TimeUnit.MILLISECONDS.sleep(100);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Pisarz");

        Runnable readerTask = () -> {
            String name = Thread.currentThread().getName();
            try {
                for (int i = 1; i <= READER_CHECKS; i++) {
                    int val = box.read();
                    System.out.printf("[%-11s] Odczyt #%2d -> wartosc=%d%n", name, i, val);
                    TimeUnit.MILLISECONDS.sleep(90);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        Thread reader1 = new Thread(readerTask, "Czytelnik-1");
        Thread reader2 = new Thread(readerTask, "Czytelnik-2");

        writer.start();
        reader1.start();
        reader2.start();

        writer.join();
        reader1.join();
        reader2.join();

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        System.out.println("\nKoncowa wartosc atrybutu: " + box.read() + " | Czas calkowity: " + elapsedMs + " ms");
    }
}
```

### 6. zadanie2b - LockAccessDemo.java
```java
package zadanie2b;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

class LockedDocument {
    private int versionValue = 0;
    private final Lock lock = new ReentrantLock(true);
    private final long startNs;

    LockedDocument(long startNs) {
        this.startNs = startNs;
    }

    private long elapsedMs() {
        return (System.nanoTime() - startNs) / 1_000_000L;
    }

    public int read(String readerName) throws InterruptedException {
        lock.lock();
        try {
            System.out.printf("[%4d ms][%-11s] START odczytu (wylaczny Lock) -> wartosc=%d%n",
                    elapsedMs(), readerName, versionValue);
            TimeUnit.MILLISECONDS.sleep(150);
            System.out.printf("[%4d ms][%-11s] KONIEC odczytu%n", elapsedMs(), readerName);
            return versionValue;
        } finally {
            lock.unlock();
        }
    }

    public void write(String writerName, int newValue) throws InterruptedException {
        lock.lock();
        try {
            System.out.printf("[%4d ms][%-11s] START zapisu (wylaczny Lock) -> nowa=%d%n",
                    elapsedMs(), writerName, newValue);
            TimeUnit.MILLISECONDS.sleep(200);
            this.versionValue = newValue;
            System.out.printf("[%4d ms][%-11s] KONIEC zapisu%n", elapsedMs(), writerName);
        } finally {
            lock.unlock();
        }
    }

    public int readFinal() {
        lock.lock();
        try {
            return versionValue;
        } finally {
            lock.unlock();
        }
    }
}

public class LockAccessDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep (2 czytelnikow + 1 pisarz): klasa Lock (ReentrantLock)\n");

        long startNs = System.nanoTime();
        LockedDocument doc = new LockedDocument(startNs);

        Thread writer = new Thread(() -> {
            try {
                for (int i = 1; i <= 3; i++) {
                    doc.write("Pisarz", i * 100);
                    TimeUnit.MILLISECONDS.sleep(60);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Pisarz");

        Runnable readerTask = () -> {
            String name = Thread.currentThread().getName();
            try {
                for (int i = 1; i <= 4; i++) {
                    doc.read(name);
                    TimeUnit.MILLISECONDS.sleep(40);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        Thread reader1 = new Thread(readerTask, "Czytelnik-1");
        Thread reader2 = new Thread(readerTask, "Czytelnik-2");

        reader1.start();
        reader2.start();
        TimeUnit.MILLISECONDS.sleep(30);
        writer.start();

        reader1.join();
        reader2.join();
        writer.join();

        long totalMs = (System.nanoTime() - startNs) / 1_000_000L;
        System.out.println("\nKoncowa wartosc: " + doc.readFinal() + " | Czas calkowity (odczyty sekwencyjne): " + totalMs + " ms");
    }
}
```

### 7. zadanie2c - ReadWriteLockAccessDemo.java
```java
package zadanie2c;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

class ReadWriteDocument {
    private int versionValue = 0;
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock(true);
    private final Lock readLock = rwLock.readLock();
    private final Lock writeLock = rwLock.writeLock();
    private final long startNs;

    ReadWriteDocument(long startNs) {
        this.startNs = startNs;
    }

    private long elapsedMs() {
        return (System.nanoTime() - startNs) / 1_000_000L;
    }

    public int read(String readerName) throws InterruptedException {
        readLock.lock();
        try {
            System.out.printf("[%4d ms][%-11s] START wspoldzielonego odczytu (readLock) -> wartosc=%d%n",
                    elapsedMs(), readerName, versionValue);
            TimeUnit.MILLISECONDS.sleep(150);
            System.out.printf("[%4d ms][%-11s] KONIEC odczytu%n", elapsedMs(), readerName);
            return versionValue;
        } finally {
            readLock.unlock();
        }
    }

    public void write(String writerName, int newValue) throws InterruptedException {
        writeLock.lock();
        try {
            System.out.printf("[%4d ms][%-11s] START wylacznego zapisu (writeLock) -> nowa=%d%n",
                    elapsedMs(), writerName, newValue);
            TimeUnit.MILLISECONDS.sleep(200);
            this.versionValue = newValue;
            System.out.printf("[%4d ms][%-11s] KONIEC zapisu%n", elapsedMs(), writerName);
        } finally {
            writeLock.unlock();
        }
    }

    public int readFinal() {
        readLock.lock();
        try {
            return versionValue;
        } finally {
            readLock.unlock();
        }
    }
}

public class ReadWriteLockAccessDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep (2 czytelnikow + 1 pisarz): ReadWriteLock\n");

        long startNs = System.nanoTime();
        ReadWriteDocument doc = new ReadWriteDocument(startNs);

        Thread writer = new Thread(() -> {
            try {
                for (int i = 1; i <= 3; i++) {
                    doc.write("Pisarz", i * 100);
                    TimeUnit.MILLISECONDS.sleep(60);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Pisarz");

        Runnable readerTask = () -> {
            String name = Thread.currentThread().getName();
            try {
                for (int i = 1; i <= 4; i++) {
                    doc.read(name);
                    TimeUnit.MILLISECONDS.sleep(40);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        Thread reader1 = new Thread(readerTask, "Czytelnik-1");
        Thread reader2 = new Thread(readerTask, "Czytelnik-2");

        reader1.start();
        reader2.start();
        TimeUnit.MILLISECONDS.sleep(30);
        writer.start();

        reader1.join();
        reader2.join();
        writer.join();

        long totalMs = (System.nanoTime() - startNs) / 1_000_000L;
        System.out.println("\nKoncowa wartosc: " + doc.readFinal() + " | Czas calkowity (odczyty rownolegle): " + totalMs + " ms");
    }
}
```
