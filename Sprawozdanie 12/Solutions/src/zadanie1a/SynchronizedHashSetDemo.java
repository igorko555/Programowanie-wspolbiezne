package zadanie1a;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

class SynchronizedIntegerSet {
    private final Set<Integer> storage = new HashSet<>();

    public synchronized boolean add(Integer value) {
        return storage.add(value);
    }

    public synchronized boolean contains(Integer value) {
        return storage.contains(value);
    }

    public synchronized int size() {
        return storage.size();
    }

    public synchronized long sumElements() {
        long sum = 0L;
        for (Integer value : storage) {
            sum += value;
        }
        return sum;
    }

    public synchronized List<Integer> snapshot() {
        return new ArrayList<>(storage);
    }
}

public class SynchronizedHashSetDemo {

    private static final int WRITER_COUNT = 2;
    private static final int READER_COUNT = 2;
    private static final int ITEMS_PER_WRITER = 2000;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep do HashSet z wlasna synchronizacja (synchronized)\n");

        SynchronizedIntegerSet sharedSet = new SynchronizedIntegerSet();
        long startNs = System.nanoTime();

        List<Thread> writers = new ArrayList<>();
        for (int w = 0; w < WRITER_COUNT; w++) {
            final int writerId = w;
            Thread writer = new Thread(() -> {
                int start = writerId * ITEMS_PER_WRITER + 1;
                int end = start + ITEMS_PER_WRITER;
                for (int i = start; i < end; i++) {
                    sharedSet.add(i);
                }
                System.out.printf("[Pisarz-%d] zakonczyl zapis zakresu [%d..%d]%n",
                        writerId + 1, start, end - 1);
            }, "Pisarz-" + (w + 1));
            writers.add(writer);
            writer.start();
        }

        List<Thread> readers = new ArrayList<>();
        int[] readerFoundCounts = new int[READER_COUNT];
        for (int r = 0; r < READER_COUNT; r++) {
            final int readerIdx = r;
            Thread reader = new Thread(() -> {
                int hits = 0;
                for (int step = 0; step < 300; step++) {
                    List<Integer> copy = sharedSet.snapshot();
                    for (Integer val : copy) {
                        if (val % 1000 == 0 && sharedSet.contains(val)) {
                            hits++;
                        }
                    }
                    try {
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                readerFoundCounts[readerIdx] = hits;
                System.out.printf("[Czytelnik-%d] zakonczyl odczyty (trafienia kontrolne: %d, ostatni rozmiar: %d)%n",
                        readerIdx + 1, hits, sharedSet.size());
            }, "Czytelnik-" + (r + 1));
            readers.add(reader);
            reader.start();
        }

        for (Thread writer : writers) {
            writer.join();
        }
        for (Thread reader : readers) {
            reader.join();
        }

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        int expectedSize = WRITER_COUNT * ITEMS_PER_WRITER;
        long expectedSum = (long) expectedSize * (expectedSize + 1) / 2L;

        System.out.println("\nPodsumowanie (HashSet + metody synchronized):");
        System.out.println("Oczekiwany rozmiar zbioru: " + expectedSize + " | Rzeczywisty: " + sharedSet.size());
        System.out.println("Oczekiwana suma elementow: " + expectedSum + " | Rzeczywista: " + sharedSet.sumElements());
        System.out.println("Czas wykonania:            " + elapsedMs + " ms");
    }
}
