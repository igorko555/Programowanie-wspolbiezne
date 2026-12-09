package zadanie2d;

class LongMonitorBuffer {
    private long value = 0L;
    private boolean firstThreadTurn = true;

    public synchronized void exchangeAndAdd(String name, int round, boolean isFirstThread, long delta)
            throws InterruptedException {
        while (firstThreadTurn != isFirstThread) {
            wait();
        }
        long previous = value;
        value = previous + delta;
        System.out.printf("[%s | Runda %d] odczyt: %3d -> zapis (+%2d): %3d%n",
                name, round, previous, delta, value);
        firstThreadTurn = !isFirstThread;
        notify();
    }

    public synchronized long getValue() {
        return value;
    }
}

public class WaitNotifyLongDemo {

    private static final int ROUNDS = 8;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Dostep do wspoldzielonej zmiennej typu long: wait() oraz notify()\n");

        LongMonitorBuffer buffer = new LongMonitorBuffer();

        Thread threadA = new Thread(() -> {
            try {
                for (int i = 1; i <= ROUNDS; i++) {
                    buffer.exchangeAndAdd("Watek-A", i, true, 10L);
                    Thread.sleep(30);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Watek-A");

        Thread threadB = new Thread(() -> {
            try {
                for (int i = 1; i <= ROUNDS; i++) {
                    buffer.exchangeAndAdd("Watek-B", i, false, 1L);
                    Thread.sleep(30);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Watek-B");

        threadB.start();
        threadA.start();

        threadA.join();
        threadB.join();

        long expected = ROUNDS * (10L + 1L);
        System.out.println("\nOczekiwana wartosc koncowa: " + expected);
        System.out.println("Odczytana wartosc koncowa:  " + buffer.getValue());
    }
}
