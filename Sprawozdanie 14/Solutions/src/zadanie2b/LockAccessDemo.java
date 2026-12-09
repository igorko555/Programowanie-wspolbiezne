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
