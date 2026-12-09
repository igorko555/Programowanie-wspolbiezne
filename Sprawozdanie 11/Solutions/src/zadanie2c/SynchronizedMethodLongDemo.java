package zadanie2c;

class SharedLongContainer {
    private long value = 0L;

    public synchronized long read() {
        return value;
    }

    public synchronized void write(long newValue) {
        this.value = newValue;
    }

    public synchronized long readAndIncrement(long delta) {
        long current = this.value;
        long updated = current + delta;
        this.value = updated;
        return updated;
    }
}

public class SynchronizedMethodLongDemo {

    private static final int THREAD_COUNT = 3;
    private static final int ITERATIONS = 100_000;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Dostep do wspoldzielonej zmiennej typu long: metody synchronized\n");

        SharedLongContainer container = new SharedLongContainer();
        container.write(1000L);
        System.out.println("Wartosc poczatkowa (odczyt metoda synchronized): " + container.read());

        Thread[] threads = new Thread[THREAD_COUNT];
        for (int t = 0; t < THREAD_COUNT; t++) {
            final int id = t + 1;
            threads[t] = new Thread(() -> {
                for (int i = 1; i <= ITERATIONS; i++) {
                    long updated = container.readAndIncrement(1L);
                    if (i % 50_000 == 0) {
                        System.out.printf("[Watek-%d] iteracja %d -> wartosc po zapisie: %d%n", id, i, updated);
                    }
                }
            }, "Watek-" + id);
            threads[t].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        long expected = 1000L + (long) THREAD_COUNT * ITERATIONS;
        long actual = container.read();
        System.out.println("\nOczekiwana wartosc koncowa: " + expected);
        System.out.println("Odczytana wartosc koncowa:  " + actual);
        System.out.println("Zgodnosc danych:            " + (expected == actual));
    }
}
