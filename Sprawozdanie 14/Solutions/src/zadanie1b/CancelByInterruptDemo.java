package zadanie1b;

import java.util.concurrent.TimeUnit;

class InterruptibleWorker extends Thread {
    @Override
    public void run() {
        int step = 0;
        System.out.println("[Zadanie] Start pracy w watku " + getName());
        try {
            while (!isInterrupted()) {
                step++;
                System.out.printf("[Zadanie] Przetwarzanie pakietu #%d%n", step);
                TimeUnit.MILLISECONDS.sleep(150);
            }
        } catch (InterruptedException e) {
            System.out.println("[Zadanie] Wyjatek InterruptedException! Flaga po wyjatku=" + isInterrupted());
            Thread.currentThread().interrupt();
        }
        System.out.println("[Zadanie] Koniec pracy po przerwaniu (przetworzono pakietow: " + step + ")");
    }
}

public class CancelByInterruptDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Anulowanie zadania za pomoca przerwania (interrupt)\n");

        InterruptibleWorker worker = new InterruptibleWorker();
        worker.setName("Worker-Interrupt");
        worker.start();

        TimeUnit.MILLISECONDS.sleep(550);
        System.out.println("[Glowny] Wysylam sygnal przerwania worker.interrupt()");
        worker.interrupt();
        worker.join();

        System.out.println("Watek zakonczyl prace.");
    }
}
