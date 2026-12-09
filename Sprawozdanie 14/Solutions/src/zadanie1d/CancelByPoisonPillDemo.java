package zadanie1d;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class CancelByPoisonPillDemo {

    private static final String POISON_PILL = new String("__POISON_PILL__");

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Anulowanie zadania za pomoca pigulki z trucizna (Poison Pill)\n");

        BlockingQueue<String> queue = new LinkedBlockingQueue<>();

        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) {
                    String msg = "Zlecenie-" + i;
                    queue.put(msg);
                    System.out.println("[Producent] Dodano: " + msg);
                    TimeUnit.MILLISECONDS.sleep(100);
                }
                System.out.println("[Producent] Wysylam pigulke z trucizna (POISON_PILL)...");
                queue.put(POISON_PILL);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Producent");

        Thread consumer = new Thread(() -> {
            int processed = 0;
            try {
                while (true) {
                    String item = queue.take();
                    if (item == POISON_PILL) {
                        System.out.println("[Konsument] Napotkano POISON_PILL -> bezpieczne zakonczenie uslugi!");
                        break;
                    }
                    TimeUnit.MILLISECONDS.sleep(160);
                    processed++;
                    System.out.println("[Konsument] Przetworzono: " + item);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            System.out.println("[Konsument] Zakonczono po przetworzeniu " + processed + " elementow.");
        }, "Konsument");

        producer.start();
        consumer.start();

        producer.join();
        consumer.join();
    }
}
