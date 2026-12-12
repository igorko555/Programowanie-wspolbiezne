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
