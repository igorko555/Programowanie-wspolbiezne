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
Celem laboratorium było praktyczne poznanie działania sześciu synchronizatorów z pakietu java.util.concurrent w jednym wspólnym programie demonstracyjnym: CountDownLatch, CyclicBarrier, Phaser, Exchanger, Semaphore oraz SynchronousQueue.

---

## 2. Przebieg ćwiczenia

### 1. Demonstracja synchronizatorów pakietu java.util.concurrent
W zadaniu utworzono jeden program Zadanie1 demonstrujący kolejno sześć mechanizmów synchronizacji wątków: jednorazowy zatrzask CountDownLatch(3) wstrzymujący wątek główny do zakończenia trzech wątków roboczych, wielokrotną barierę CyclicBarrier(3) realizującą dwa zsynchronizowane etapy z akcją bariery oraz elastyczny Phaser pozwalający na wyrejestrowanie uczestnika po fazie 0.

W dalszej części programu pokazano dwukierunkową wymianę komunikatów między dwoma wątkami za pomocą klasy Exchanger, ograniczenie jednoczesnego dostępu do sekcji dla maksymalnie dwóch wątków przez Semaphore(2) oraz bezpośrednie przekazywanie elementów w kolejce o zerowej pojemności SynchronousQueue.

*Rysunek 1. Wynik działania programu prezentującego sześć synchronizatorów z pakietu java.util.concurrent.*

---

## 3. Kody źródłowe

### 1. zadanie1 - Zadanie1.java
```java
package zadanie1;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Exchanger;
import java.util.concurrent.Phaser;
import java.util.concurrent.Semaphore;
import java.util.concurrent.SynchronousQueue;

public class Zadanie1 {

    public static void main(String[] args) throws Exception {
        System.out.println("a) CountDownLatch");
        testCountDownLatch();

        System.out.println("\nb) CyclicBarrier");
        testCyclicBarrier();

        System.out.println("\nc) Phaser");
        testPhaser();

        System.out.println("\nd) Exchanger");
        testExchanger();

        System.out.println("\ne) Semaphore");
        testSemaphore();

        System.out.println("\nf) SynchronousQueue");
        testSynchronousQueue();
    }

    private static void testCountDownLatch() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(3);
        for (int i = 1; i <= 3; i++) {
            final int id = i;
            new Thread(() -> {
                try {
                    Thread.sleep(100L * id);
                    System.out.println("Watek-" + id + " zakonczyl przygotowanie.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    latch.countDown();
                }
            }).start();
        }
        latch.await();
        System.out.println("Wszystkie 3 watki gotowe -> start glowny!");
    }

    private static void testCyclicBarrier() throws InterruptedException {
        CyclicBarrier barrier = new CyclicBarrier(3, () ->
                System.out.println("--- Wszyscy dotarli do bariery (etap zakonczony) ---"));

        Thread[] threads = new Thread[3];
        for (int i = 0; i < 3; i++) {
            final int id = i + 1;
            threads[i] = new Thread(() -> {
                try {
                    for (int round = 1; round <= 2; round++) {
                        Thread.sleep(80L * id);
                        System.out.println("Watek-" + id + " dotarl do etapu " + round);
                        barrier.await();
                    }
                } catch (Exception e) {
                    Thread.currentThread().interrupt();
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
    }

    private static void testPhaser() throws InterruptedException {
        Phaser phaser = new Phaser(3);

        Thread t1 = new Thread(() -> {
            System.out.println("Watek-1 konczy faze 0 i wyrejestrowuje sie");
            phaser.arriveAndDeregister();
        });

        Thread t2 = new Thread(() -> {
            System.out.println("Watek-2 wykonuje faze 0");
            phaser.arriveAndAwaitAdvance();
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            System.out.println("Watek-2 wykonuje faze 1 i konczy");
            phaser.arriveAndDeregister();
        });

        t1.start();
        t2.start();

        phaser.arriveAndAwaitAdvance();
        System.out.println("Faza 0 zakonczona. Zarejestrowanych: " + phaser.getRegisteredParties());
        phaser.arriveAndAwaitAdvance();
        System.out.println("Faza 1 zakonczona.");
        phaser.arriveAndDeregister();

        t1.join();
        t2.join();
    }

    private static void testExchanger() throws InterruptedException {
        Exchanger<String> exchanger = new Exchanger<>();

        Thread t1 = new Thread(() -> {
            try {
                String received = exchanger.exchange("Pakiet z Watku A");
                System.out.println("Watek A otrzymal: " + received);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        Thread t2 = new Thread(() -> {
            try {
                String received = exchanger.exchange("Pakiet z Watku B");
                System.out.println("Watek B otrzymal: " + received);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }

    private static void testSemaphore() throws InterruptedException {
        Semaphore semaphore = new Semaphore(2);
        Thread[] threads = new Thread[4];

        for (int i = 0; i < 4; i++) {
            final int id = i + 1;
            threads[i] = new Thread(() -> {
                try {
                    semaphore.acquire();
                    System.out.println("Watek-" + id + " wszedl (wolne pozwolenia: " + semaphore.availablePermits() + ")");
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    System.out.println("Watek-" + id + " zwolnil pozwolenie");
                    semaphore.release();
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
    }

    private static void testSynchronousQueue() throws InterruptedException {
        SynchronousQueue<String> queue = new SynchronousQueue<>();

        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 3; i++) {
                    String msg = "Element-" + i;
                    System.out.println("Producent wysyla: " + msg);
                    queue.put(msg);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        Thread consumer = new Thread(() -> {
            try {
                for (int i = 1; i <= 3; i++) {
                    Thread.sleep(100);
                    System.out.println("Konsument odebral: " + queue.take());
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
