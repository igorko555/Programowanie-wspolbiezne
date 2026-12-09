package zadanie2b;

public class SynchronizedBlockLongDemo {

    private static final int THREAD_COUNT = 3;
    private static final int ITERATIONS = 100_000;
    private static final Object LOCK = new Object();
    private static long sharedValue = 0L;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Dostep do wspoldzielonej zmiennej typu long: blok synchronized\n");

        Thread[] threads = new Thread[THREAD_COUNT];
        for (int t = 0; t < THREAD_COUNT; t++) {
            final int id = t + 1;
            threads[t] = new Thread(() -> {
                for (int i = 1; i <= ITERATIONS; i++) {
                    long updated;
                    synchronized (LOCK) {
                        long current = sharedValue;
                        updated = current + 1L;
                        sharedValue = updated;
                    }
                    if (i % 50_000 == 0) {
                        System.out.printf("[Watek-%d] iteracja %d -> zapisana wartosc: %d%n", id, i, updated);
                    }
                }
            }, "Watek-" + id);
            threads[t].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        long finalValue;
        synchronized (LOCK) {
            finalValue = sharedValue;
        }

        long expected = (long) THREAD_COUNT * ITERATIONS;
        System.out.println("\nOczekiwana wartosc koncowa: " + expected);
        System.out.println("Odczytana wartosc koncowa:  " + finalValue);
        System.out.println("Zgodnosc danych:            " + (expected == finalValue));
    }
}
