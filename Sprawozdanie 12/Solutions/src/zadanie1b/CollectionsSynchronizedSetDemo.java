package zadanie1b;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CollectionsSynchronizedSetDemo {

    private static final int WRITER_COUNT = 2;
    private static final int READER_COUNT = 2;
    private static final int ITEMS_PER_WRITER = 2000;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Wspolbiezny dostep do Collections.synchronizedSet(new HashSet<>())\n");

        Set<Integer> sharedSet = Collections.synchronizedSet(new HashSet<>());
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
        for (int r = 0; r < READER_COUNT; r++) {
            final int readerId = r + 1;
            Thread reader = new Thread(() -> {
                int iterationsWithElements = 0;
                for (int step = 0; step < 300; step++) {
                    int countSnapshot;
                    synchronized (sharedSet) {
                        countSnapshot = 0;
                        for (Integer value : sharedSet) {
                            if (value > 0) {
                                countSnapshot++;
                            }
                        }
                    }
                    if (countSnapshot > 0) {
                        iterationsWithElements++;
                    }
                    try {
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                System.out.printf("[Czytelnik-%d] bezpieczna iteracja z recznym synchronized (kroki niepuste: %d)%n",
                        readerId, iterationsWithElements);
            }, "Czytelnik-" + readerId);
            readers.add(reader);
            reader.start();
        }

        for (Thread writer : writers) {
            writer.join();
        }
        for (Thread reader : readers) {
            reader.join();
        }

        long actualSum = 0L;
        int actualSize;
        synchronized (sharedSet) {
            actualSize = sharedSet.size();
            for (Integer value : sharedSet) {
                actualSum += value;
            }
        }

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        int expectedSize = WRITER_COUNT * ITEMS_PER_WRITER;
        long expectedSum = (long) expectedSize * (expectedSize + 1) / 2L;

        System.out.println("\nPodsumowanie (Collections.synchronizedSet):");
        System.out.println("Oczekiwany rozmiar zbioru: " + expectedSize + " | Rzeczywisty: " + actualSize);
        System.out.println("Oczekiwana suma elementow: " + expectedSum + " | Rzeczywista: " + actualSum);
        System.out.println("Czas wykonania:            " + elapsedMs + " ms");
    }
}
