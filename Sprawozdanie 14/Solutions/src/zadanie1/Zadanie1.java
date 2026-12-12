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
