package zadanie_f;

import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadLocalRandom;

public class SynchronousQueueDemo {

    private static final int ORDER_COUNT = 6;
    private static final String STOP_SIGNAL = "STOP";

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator SynchronousQueue: bezposrednie przekazywanie zlecen\n");

        SynchronousQueue<String> handoffQueue = new SynchronousQueue<>(true);

        Thread dispatcher = new Thread(() -> {
            try {
                for (int i = 1; i <= ORDER_COUNT; i++) {
                    String order = "Zlecenie-#" + i;
                    System.out.printf("[Dyspozytor] Czeka na odbior %s (rozmiar kolejki=%d)...%n",
                            order, handoffQueue.size());
                    handoffQueue.put(order);
                    System.out.printf("[Dyspozytor] Przekazano %s bezposrednio kurierowi%n", order);
                    Thread.sleep(80);
                }
                handoffQueue.put(STOP_SIGNAL);
                handoffQueue.put(STOP_SIGNAL);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Dyspozytor");

        Runnable courierTask = () -> {
            String courierName = Thread.currentThread().getName();
            try {
                while (true) {
                    String order = handoffQueue.take();
                    if (STOP_SIGNAL.equals(order)) {
                        System.out.printf("[%s] Odebral sygnal zakonczenia pracy%n", courierName);
                        break;
                    }
                    int deliveryMs = ThreadLocalRandom.current().nextInt(150, 350);
                    System.out.printf("[%s] Odebral %s -> realizacja (%d ms)%n",
                            courierName, order, deliveryMs);
                    Thread.sleep(deliveryMs);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        Thread courier1 = new Thread(courierTask, "Kurier-1");
        Thread courier2 = new Thread(courierTask, "Kurier-2");

        dispatcher.start();
        courier1.start();
        courier2.start();

        dispatcher.join();
        courier1.join();
        courier2.join();

        System.out.println("\nWszystkie zlecenia zrealizowane. Rozmiar SynchronousQueue = " + handoffQueue.size());
    }
}
