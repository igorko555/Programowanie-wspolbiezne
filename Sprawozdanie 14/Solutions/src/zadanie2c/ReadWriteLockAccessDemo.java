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
