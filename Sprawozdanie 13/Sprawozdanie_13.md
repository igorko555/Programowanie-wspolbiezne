# Politechnika Świętokrzyska w Kielcach
## Wydział Elektrotechniki, Automatyki i Informatyki
### Katedra Systemów Informatycznych

---

| **Politechnika Świętokrzyska**<br>**Wydział Elektrotechniki Automatyki i Informatyki** |
| :--- |
| **Programowanie Współbieżne – Laboratorium** |
| **Numer grupy:** 3ID11B &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Autor:** Ihor Namachynskyi / Artem Hizhovskyi &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Data wykonania ćwiczenia:** |
| **Sprawozdanie nr 13: Synchronizatory pakietu java.util.concurrent** |

---

## 1. Cel ćwiczenia
Celem laboratorium było praktyczne poznanie oraz implementacja przykładowych aplikacji demonstrujących działanie sześciu kluczowych synchronizatorów z pakietu java.util.concurrent: CountDownLatch, CyclicBarrier, Phaser, Exchanger, Semaphore oraz SynchronousQueue.

---

## 2. Przebieg ćwiczenia

### 1. Zatrzask jednorazowy – CountDownLatch
W podpunkcie a zaimplementowano aplikację CountDownLatchDemo modelującą równoległe uruchamianie czterech modułów systemowych (BazaDanych, CachePamieci, SerwerHTTP, KolejkaZadan). Zastosowano dwa zatrzaski: startGate o wartości początkowej 1 wstrzymujący start modułów do chwili załadowania konfiguracji oraz readyLatch o wartości 4 sygnalizujący gotowość wszystkich komponentów.

Po wywołaniu startGate.countDown() wszystkie wątki rozpoczęły inicjalizację jednocześnie, a wątek główny oczekiwał na zakończenie pracy każdego z nich za pomocą readyLatch.await().

*Rysunek 1. Sekwencja równoległego startu modułów z wykorzystaniem CountDownLatch.*

### 2. Bariera wielokrotnego użytku – CyclicBarrier
W podpunkcie b utworzono program CyclicBarrierDemo realizujący trzyetapowe obliczenia cykliczne wykonywane przez cztery wątki robocze. Na końcu każdej fazy wątki wywoływały metodę barrier.await(), przekazując swoje wyniki cząstkowe do tablicy roboczej.

Ostatni wątek docierający do bariery każdorazowo uruchamiał zdefiniowaną akcję bariery (barrierAction), która sumowała wyniki z danej fazy przed automatycznym otwarciem przejścia do kolejnego etapu.

*Rysunek 2. Trzy fazy zsynchronizowanych obliczeń w programie CyclicBarrierDemo.*

### 3. Elastyczna bariera fazowa – Phaser
W podpunkcie c opracowano aplikację PhaserDemo demonstrującą zalety klasy Phaser w porównaniu do CyclicBarrier, w szczególności dynamiczną zmianę liczby uczestników w czasie wykonywania programu. Zadanie Kompilator wyrejestrowało się po fazie 0 metodą arriveAndDeregister(), natomiast w fazie 1 dynamicznie zarejestrowano nowe zadanie AudytBezp.

Przesłonięta metoda onAdvance(int phase, int registeredParties) rejestrowała zakończenie każdej kolejnej fazy aż do momentu wyrejestrowania wszystkich uczestników i przejścia synchronizatora w stan zakończenia (isTerminated=true).

*Rysunek 3. Dynamiczna rejestracja i wyrejestrowanie zadań przy użyciu synchronizatora Phaser.*

### 4. Bariera wymiany obiektów – Exchanger
W podpunkcie d napisano program ExchangerDemo ilustrujący wzorzec podwójnego buforowania pomiędzy wątkiem producenta a wątkiem konsumenta. W każdej z czterech rund producent zapełniał listę liczbami i wywoływał exchanger.exchange(buffer), przekazując pełny bufor konsumentowi i odbierając w zamian pusty bufor do ponownego użycia.

Synchronizator wymusił spotkanie obu wątków w punkcie wymiany bez potrzeby ręcznego tworzenia kolejek pośrednich ani dodatkowych blokad.

*Rysunek 4. Dwukierunkowa wymiana buforów danych za pomocą klasy Exchanger.*

### 5. Kontrola liczby zezwoleń – Semaphore
W podpunkcie e zrealizowano aplikację SemaphoreDemo symulującą pulę trzech połączeń bazodanowych współdzielonych przez sześć równoległych wątków klientów. Zastosowano sprawiedliwy semafor new Semaphore(3, true), który ograniczył jednoczesny dostęp do maksymalnie trzech klientów i przydzielał zezwolenia w kolejności zgłoszeń.

Każdy klient zwalniał pobrane połączenie oraz zezwolenie semafora w bloku finally, gwarantując bezpieczną obsługę całej puli żądań.

*Rysunek 5. Zarządzanie pulą zasobów za pomocą sprawiedliwego semafora.*

### 6. Kolejka bezpośredniego przekazania – SynchronousQueue
W podpunkcie f utworzono program SynchronousQueueDemo modelujący przekazywanie zleceń przez dyspozytora bezpośrednio do dwóch wątków kurierów. Kolejka SynchronousQueue nie przechowuje żadnych elementów (metoda size() zawsze zwraca 0), przez co metoda put() blokuje nadawcę aż do wywołania take() przez odbiorcę.

Wszystkie sześć zleceń zostało przekazanych bezpośrednio w trybie jeden-do-jednego, po czym kurierzy zakończyli pracę po otrzymaniu sygnału zakończenia.

*Rysunek 6. Bezpośrednie przekazywanie zleceń przez kolejkę SynchronousQueue.*

---

## 3. Kody źródłowe

### 1. zadanie_a - CountDownLatchDemo.java
```java
package zadanie_a;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

class MicroserviceModule implements Runnable {
    private final String name;
    private final CountDownLatch startGate;
    private final CountDownLatch readyLatch;

    MicroserviceModule(String name, CountDownLatch startGate, CountDownLatch readyLatch) {
        this.name = name;
        this.startGate = startGate;
        this.readyLatch = readyLatch;
    }

    @Override
    public void run() {
        try {
            System.out.printf("[Modul %-14s] Oczekuje na sygnal startowy...%n", name);
            startGate.await();
            int initTimeMs = ThreadLocalRandom.current().nextInt(150, 450);
            Thread.sleep(initTimeMs);
            System.out.printf("[Modul %-14s] Gotowy po %d ms (pozostalo do startu: %d)%n",
                    name, initTimeMs, readyLatch.getCount() - 1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            readyLatch.countDown();
        }
    }
}

public class CountDownLatchDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator CountDownLatch: sekwencja uruchomienia systemu\n");

        List<String> modules = List.of("BazaDanych", "CachePamieci", "SerwerHTTP", "KolejkaZadan");
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch readyLatch = new CountDownLatch(modules.size());

        for (String module : modules) {
            new Thread(new MicroserviceModule(module, startGate, readyLatch), module).start();
        }

        Thread.sleep(200);
        System.out.println("\n[Koordynator] Konfiguracja zaladowana - otwieram bramke startowa (countDown)!\n");
        startGate.countDown();

        readyLatch.await();
        System.out.println("\n[Koordynator] Wszystkie " + modules.size() + " moduly uruchomione. System gotowy do pracy.");
    }
}
```

### 2. zadanie_b - CyclicBarrierDemo.java
```java
package zadanie_b;

import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ThreadLocalRandom;

class WorkerNode implements Runnable {
    private final int workerId;
    private final int phases;
    private final int[] phaseResults;
    private final CyclicBarrier barrier;

    WorkerNode(int workerId, int phases, int[] phaseResults, CyclicBarrier barrier) {
        this.workerId = workerId;
        this.phases = phases;
        this.phaseResults = phaseResults;
        this.barrier = barrier;
    }

    @Override
    public void run() {
        try {
            for (int phase = 1; phase <= phases; phase++) {
                int workMs = ThreadLocalRandom.current().nextInt(100, 350);
                Thread.sleep(workMs);
                int partialValue = phase * 10 + workerId;
                phaseResults[workerId] = partialValue;
                System.out.printf("[Watek-%d | Faza %d] Obliczona wartosc czastkowa=%d (czas=%d ms) -> czeka na barierze%n",
                        workerId + 1, phase, partialValue, workMs);
                barrier.await();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (BrokenBarrierException e) {
            System.err.println("[Watek-" + (workerId + 1) + "] Bariera przerwana.");
        }
    }
}

public class CyclicBarrierDemo {

    private static final int WORKER_COUNT = 4;
    private static final int PHASES = 3;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator CyclicBarrier: wieloetapowe obliczenia cykliczne\n");

        int[] phaseResults = new int[WORKER_COUNT];
        int[] phaseCounter = { 1 };

        CyclicBarrier barrier = new CyclicBarrier(WORKER_COUNT, () -> {
            int sum = 0;
            for (int val : phaseResults) {
                sum += val;
            }
            System.out.printf("--- [Akcja Bariery | Faza %d zakonczona] Suma wynikow czastkowych = %d ---%n%n",
                    phaseCounter[0]++, sum);
        });

        Thread[] workers = new Thread[WORKER_COUNT];
        for (int i = 0; i < WORKER_COUNT; i++) {
            workers[i] = new Thread(new WorkerNode(i, PHASES, phaseResults, barrier), "Worker-" + (i + 1));
            workers[i].start();
        }

        for (Thread worker : workers) {
            worker.join();
        }

        System.out.println("Wszystkie " + PHASES + " fazy obliczen zakonczone pomyslnie.");
    }
}
```

### 3. zadanie_c - PhaserDemo.java
```java
package zadanie_c;

import java.util.concurrent.Phaser;
import java.util.concurrent.ThreadLocalRandom;

class PipelineTask implements Runnable {
    private final String name;
    private final Phaser phaser;
    private final int phasesToRun;

    PipelineTask(String name, Phaser phaser, int phasesToRun) {
        this.name = name;
        this.phaser = phaser;
        this.phasesToRun = phasesToRun;
        this.phaser.register();
    }

    @Override
    public void run() {
        try {
            for (int step = 0; step < phasesToRun; step++) {
                int currentPhase = phaser.getPhase();
                Thread.sleep(ThreadLocalRandom.current().nextInt(100, 300));
                System.out.printf("[%-12s | Faza %d] Zakonczyl swoja czesc pracy (zarejestrowanych: %d)%n",
                        name, currentPhase, phaser.getRegisteredParties());

                if (step == phasesToRun - 1) {
                    System.out.printf("[%-12s | Faza %d] Wyrejestrowuje sie z Phasera (arriveAndDeregister)%n",
                            name, currentPhase);
                    phaser.arriveAndDeregister();
                } else {
                    phaser.arriveAndAwaitAdvance();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            phaser.arriveAndDeregister();
        }
    }
}

public class PhaserDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator Phaser: dynamiczna rejestracja i fazy potoku\n");

        Phaser phaser = new Phaser(1) {
            @Override
            protected boolean onAdvance(int phase, int registeredParties) {
                System.out.printf("--- [Phaser onAdvance] Faza %d zakonczona (aktywni uczestnicy: %d) ---%n%n",
                        phase, registeredParties);
                return registeredParties == 0;
            }
        };

        Thread t1 = new Thread(new PipelineTask("Kompilator", phaser, 1));
        Thread t2 = new Thread(new PipelineTask("TestyJedn", phaser, 3));
        Thread t3 = new Thread(new PipelineTask("AnalizaKodu", phaser, 3));

        t1.start();
        t2.start();
        t3.start();

        phaser.arriveAndAwaitAdvance();

        System.out.println("[Koordynator] Dolaczam dynamicznie nowe zadanie: AudytBezpiecz do fazy 1 i 2");
        Thread t4 = new Thread(new PipelineTask("AudytBezp", phaser, 2));
        t4.start();

        phaser.arriveAndAwaitAdvance();
        phaser.arriveAndAwaitAdvance();

        System.out.println("[Koordynator] Koordynator opuszcza Phaser (arriveAndDeregister)");
        phaser.arriveAndDeregister();

        t1.join();
        t2.join();
        t3.join();
        t4.join();

        System.out.println("Phaser zakonczyl prace. isTerminated=" + phaser.isTerminated());
    }
}
```

### 4. zadanie_d - ExchangerDemo.java
```java
package zadanie_d;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Exchanger;

public class ExchangerDemo {

    private static final int ROUNDS = 4;
    private static final int BUFFER_SIZE = 3;

    static class Producer implements Runnable {
        private final Exchanger<List<Integer>> exchanger;
        private List<Integer> buffer;

        Producer(Exchanger<List<Integer>> exchanger, List<Integer> initialBuffer) {
            this.exchanger = exchanger;
            this.buffer = initialBuffer;
        }

        @Override
        public void run() {
            try {
                int counter = 1;
                for (int round = 1; round <= ROUNDS; round++) {
                    for (int i = 0; i < BUFFER_SIZE; i++) {
                        buffer.add(counter++);
                    }
                    Thread.sleep(150);
                    System.out.printf("[Producent | Runda %d] Napelniono bufor %s -> wymiana...%n",
                            round, buffer);
                    buffer = exchanger.exchange(buffer);
                    System.out.printf("[Producent | Runda %d] Otrzymano pusty bufor %s%n",
                            round, buffer);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    static class Consumer implements Runnable {
        private final Exchanger<List<Integer>> exchanger;
        private List<Integer> buffer;

        Consumer(Exchanger<List<Integer>> exchanger, List<Integer> initialBuffer) {
            this.exchanger = exchanger;
            this.buffer = initialBuffer;
        }

        @Override
        public void run() {
            try {
                for (int round = 1; round <= ROUNDS; round++) {
                    buffer = exchanger.exchange(buffer);
                    int sum = 0;
                    for (int item : buffer) {
                        sum += item;
                    }
                    Thread.sleep(200);
                    System.out.printf("[Konsument | Runda %d] Przetworzono bufor %s (suma=%d), czyszczenie%n",
                            round, buffer, sum);
                    buffer.clear();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator Exchanger: wymiana pelnego i pustego bufora danych\n");

        Exchanger<List<Integer>> exchanger = new Exchanger<>();
        Thread producer = new Thread(new Producer(exchanger, new ArrayList<>()), "Producent");
        Thread consumer = new Thread(new Consumer(exchanger, new ArrayList<>()), "Konsument");

        producer.start();
        consumer.start();

        producer.join();
        consumer.join();

        System.out.println("\nWszystkie " + ROUNDS + " rundy wymiany buforow zakonczone.");
    }
}
```

### 5. zadanie_e - SemaphoreDemo.java
```java
package zadanie_e;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;

class ConnectionPool {
    private final Semaphore permits;
    private final Queue<String> connections = new ArrayDeque<>();

    ConnectionPool(int poolSize) {
        this.permits = new Semaphore(poolSize, true);
        for (int i = 1; i <= poolSize; i++) {
            connections.add("DB-Conn-" + i);
        }
    }

    public String acquireConnection(String clientName) throws InterruptedException {
        permits.acquire();
        synchronized (this) {
            String conn = connections.poll();
            System.out.printf("[%-9s] Pobral %s | wolne pozwolenia: %d%n",
                    clientName, conn, permits.availablePermits());
            return conn;
        }
    }

    public void releaseConnection(String clientName, String conn) {
        if (conn == null) {
            return;
        }
        synchronized (this) {
            connections.offer(conn);
        }
        permits.release();
        System.out.printf("[%-9s] Zwolnil %s | wolne pozwolenia: %d%n",
                clientName, conn, permits.availablePermits());
    }
}

public class SemaphoreDemo {

    private static final int POOL_SIZE = 3;
    private static final int CLIENT_COUNT = 6;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator Semaphore: pula " + POOL_SIZE + " polaczen dla " + CLIENT_COUNT + " klientow\n");

        ConnectionPool pool = new ConnectionPool(POOL_SIZE);
        Thread[] clients = new Thread[CLIENT_COUNT];

        for (int i = 0; i < CLIENT_COUNT; i++) {
            final String clientName = "Klient-" + (i + 1);
            clients[i] = new Thread(() -> {
                String conn = null;
                try {
                    conn = pool.acquireConnection(clientName);
                    int workTime = ThreadLocalRandom.current().nextInt(200, 450);
                    Thread.sleep(workTime);
                    System.out.printf("[%-9s] Wykonal zapytanie na %s w %d ms%n", clientName, conn, workTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    pool.releaseConnection(clientName, conn);
                }
            }, clientName);
            clients[i].start();
        }

        for (Thread client : clients) {
            client.join();
        }

        System.out.println("\nWszyscy klienci obsluzeni.");
    }
}
```

### 6. zadanie_f - SynchronousQueueDemo.java
```java
package zadanie_f;

import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadLocalRandom;

public class SynchronousQueueDemo {

    private static final int ORDER_COUNT = 6;
    private static final String STOP_SIGNAL = "STOP";

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator SynchronousQueue: bezposrednie przekazywanie zlecen\n");

        SynchronousQueue<String> handoffQueue = new SynchronousQueue<>(true);

        Thread dispatcher = new Thread(() -> {
            try {
                for (int i = 1; i <= ORDER_COUNT; i++) {
                    String order = "Zlecenie-#" + i;
                    System.out.printf("[Dyspozytor] Czeka na odbior %s (rozmiar kolejki=%d)...%n",
                            order, handoffQueue.size());
                    handoffQueue.put(order);
                    System.out.printf("[Dyspozytor] Przekazano %s bezposrednio kurierowi%n", order);
                    Thread.sleep(80);
                }
                handoffQueue.put(STOP_SIGNAL);
                handoffQueue.put(STOP_SIGNAL);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Dyspozytor");

        Runnable courierTask = () -> {
            String courierName = Thread.currentThread().getName();
            try {
                while (true) {
                    String order = handoffQueue.take();
                    if (STOP_SIGNAL.equals(order)) {
                        System.out.printf("[%s] Odebral sygnal zakonczenia pracy%n", courierName);
                        break;
                    }
                    int deliveryMs = ThreadLocalRandom.current().nextInt(150, 350);
                    System.out.printf("[%s] Odebral %s -> realizacja (%d ms)%n",
                            courierName, order, deliveryMs);
                    Thread.sleep(deliveryMs);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        Thread courier1 = new Thread(courierTask, "Kurier-1");
        Thread courier2 = new Thread(courierTask, "Kurier-2");

        dispatcher.start();
        courier1.start();
        courier2.start();

        dispatcher.join();
        courier1.join();
        courier2.join();

        System.out.println("\nWszystkie zlecenia zrealizowane. Rozmiar SynchronousQueue = " + handoffQueue.size());
    }
}
```
