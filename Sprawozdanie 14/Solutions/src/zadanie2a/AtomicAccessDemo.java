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
