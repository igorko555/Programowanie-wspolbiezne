package zadanie2a;

public class VolatileLongDemo {

    private static final int ITERATIONS = 200_000;
    private static volatile long sharedLong = 0L;
    private static volatile long volatileCounter = 0L;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Dostep do wspoldzielonej zmiennej typu long: modyfikator volatile\n");

        int[] tornReadsPerThread = new int[2];
        Thread worker1 = new Thread(() -> tornReadsPerThread[0] = runWordTearingCheck(1), "Watek-1");
        Thread worker2 = new Thread(() -> tornReadsPerThread[1] = runWordTearingCheck(2), "Watek-2");

        worker1.start();
        worker2.start();
        worker1.join();
        worker2.join();

        int totalTornReads = tornReadsPerThread[0] + tornReadsPerThread[1];
        long finalLow = sharedLong & 0xFFFFFFFFL;
        long finalHigh = sharedLong >>> 32;
        System.out.printf("Faza 1 (odczyt i zapis volatile long): koncowa wartosc 0x%016X (high=%d, low=%d)%n",
                sharedLong, finalHigh, finalLow);
        System.out.println("Liczba bledow rozerwania 64-bitowego (word tearing): " + totalTornReads);

        Thread inc1 = new Thread(() -> {
            for (int i = 0; i < ITERATIONS; i++) {
                volatileCounter = volatileCounter + 1L;
            }
        });
        Thread inc2 = new Thread(() -> {
            for (int i = 0; i < ITERATIONS; i++) {
                volatileCounter = volatileCounter + 1L;
            }
        });

        inc1.start();
        inc2.start();
        inc1.join();
        inc2.join();

        long expected = 2L * ITERATIONS;
        System.out.println("\nFaza 2 (zlozona operacja odczyt + zapis na volatile bez blokady):");
        System.out.println("Oczekiwana wartosc: " + expected);
        System.out.println("Rzeczywista wartosc: " + volatileCounter);
        System.out.println("Utracone zapisy:     " + (expected - volatileCounter));
    }

    private static int runWordTearingCheck(int threadId) {
        int localTornReads = 0;
        for (int i = 1; i <= ITERATIONS; i++) {
            long current = sharedLong;
            long low = current & 0xFFFFFFFFL;
            long high = current >>> 32;
            if (low != high) {
                localTornReads++;
            }

            long halfWord = ((long) threadId << 24) | i;
            sharedLong = halfWord | (halfWord << 32);

            if (i % 100_000 == 0) {
                System.out.printf("[%s] iteracja %d -> odczytano high=%d, low=%d%n",
                        Thread.currentThread().getName(), i, high, low);
            }
        }
        return localTornReads;
    }
}
