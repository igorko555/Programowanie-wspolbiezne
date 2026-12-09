package zadanie1a;

import java.util.concurrent.TimeUnit;

class VolatileStopWorker implements Runnable {
    private volatile boolean canceled = false;

    public void cancel() {
        System.out.println("[Glowny] Ustawiam flage canceled = true (" + System.nanoTime() + ")");
        canceled = true;
    }

    @Override
    public void run() {
        long step = 0;
        long sum = 0;
        System.out.println("[Zadanie] Rozpoczynam obliczenia...");
        try {
            while (!canceled) {
                step++;
                sum += step;
                System.out.printf("[Zadanie] Krok %d | biezaca suma=%d%n", step, sum);
                TimeUnit.MILLISECONDS.sleep(150);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.printf("[Zadanie] Zatrzymano czysto przez flage volatile po %d krokach (suma=%d)%n", step, sum);
    }
}

public class CancelByVolatileFlagDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Anulowanie zadania za pomoca wspoldzielonej zmiennej volatile\n");

        VolatileStopWorker worker = new VolatileStopWorker();
        Thread thread = new Thread(worker, "Worker-Volatile");
        thread.start();

        TimeUnit.MILLISECONDS.sleep(550);
        worker.cancel();
        thread.join();

        System.out.println("Watek zakonczyl prace.");
    }
}
