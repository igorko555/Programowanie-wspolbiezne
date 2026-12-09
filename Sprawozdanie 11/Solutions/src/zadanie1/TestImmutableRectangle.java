package zadanie1;

import java.util.ArrayList;
import java.util.List;

public class TestImmutableRectangle {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Test niezmiennej klasy geometrycznej ImmutableRectangle\n");

        ImmutableRectangle original = ImmutableRectangle.of(10.0, 20.0, 8.0, 4.0);
        System.out.println("Obiekt poczatkowy:         " + original);

        ImmutableRectangle moved = original.translate(5.0, -3.5);
        ImmutableRectangle rotated90 = moved.rotate(90);
        ImmutableRectangle rotated270 = rotated90.rotate(-270);
        ImmutableRectangle stretched = rotated90.stretch(2.0, 1.5);

        System.out.println("Po przesunieciu (+5, -3.5):" + " " + moved);
        System.out.println("Po obrocie o 90 st.:       " + rotated90);
        System.out.println("Po obrocie o -270 st.:     " + rotated270);
        System.out.println("Po rozciagnieciu (2x,1.5x):" + " " + stretched);
        System.out.println("Oryginal po operacjach:    " + original);

        ImmutableRectangle referenceCopy = ImmutableRectangle.of(10.0, 20.0, 8.0, 4.0);
        System.out.println("\nWeryfikacja niezmiennosci oryginalu (equals): " + original.equals(referenceCopy));
        System.out.println("Porownanie pol (original vs stretched): " + original.compareTo(stretched));

        try {
            original.rotate(45);
        } catch (IllegalArgumentException e) {
            System.out.println("Przechwycono oczekiwany blad obrotu o 45 st.: " + e.getMessage());
        }

        try {
            original.stretch(-2.0, 1.0);
        } catch (IllegalArgumentException e) {
            System.out.println("Przechwycono oczekiwany blad rozciagania: " + e.getMessage());
        }

        final int threadCount = 4;
        final int iterations = 10_000;
        List<Thread> workers = new ArrayList<>();
        ImmutableRectangle[] results = new ImmutableRectangle[threadCount];

        for (int t = 0; t < threadCount; t++) {
            final int workerId = t;
            Thread worker = new Thread(() -> {
                ImmutableRectangle local = original;
                for (int i = 0; i < iterations; i++) {
                    local = original
                            .translate(2.0, 3.0)
                            .rotate(90)
                            .stretch(1.5, 2.0)
                            .rotate(180);
                }
                results[workerId] = local;
            });
            workers.add(worker);
            worker.start();
        }

        for (Thread worker : workers) {
            worker.join();
        }

        boolean allEqual = true;
        for (int t = 1; t < threadCount; t++) {
            if (!results[0].equals(results[t])) {
                allEqual = false;
                break;
            }
        }

        System.out.println("\nTest wielowatkowy (" + threadCount + " watki x " + iterations + " iteracji):");
        System.out.println("Wynik wspolbiezny:         " + results[0]);
        System.out.println("Wszystkie watki zgodne:    " + allEqual);
        System.out.println("Oryginal nadal nienaruszony: " + original.equals(referenceCopy));
    }
}
