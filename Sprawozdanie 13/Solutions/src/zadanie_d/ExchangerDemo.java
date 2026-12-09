package zadanie_d;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Exchanger;

public class ExchangerDemo {

    private static final int ROUNDS = 4;
    private static final int BUFFER_SIZE = 3;

    static class Producer implements Runnable {
        private final Exchanger<List<Integer>> exchanger;
        private List<Integer> buffer;

        Producer(Exchanger<List<Integer>> exchanger, List<Integer> initialBuffer) {
            this.exchanger = exchanger;
            this.buffer = initialBuffer;
        }

        @Override
        public void run() {
            try {
                int counter = 1;
                for (int round = 1; round <= ROUNDS; round++) {
                    for (int i = 0; i < BUFFER_SIZE; i++) {
                        buffer.add(counter++);
                    }
                    Thread.sleep(150);
                    System.out.printf("[Producent | Runda %d] Napelniono bufor %s -> wymiana...%n",
                            round, buffer);
                    buffer = exchanger.exchange(buffer);
                    System.out.printf("[Producent | Runda %d] Otrzymano pusty bufor %s%n",
                            round, buffer);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    static class Consumer implements Runnable {
        private final Exchanger<List<Integer>> exchanger;
        private List<Integer> buffer;

        Consumer(Exchanger<List<Integer>> exchanger, List<Integer> initialBuffer) {
            this.exchanger = exchanger;
            this.buffer = initialBuffer;
        }

        @Override
        public void run() {
            try {
                for (int round = 1; round <= ROUNDS; round++) {
                    buffer = exchanger.exchange(buffer);
                    int sum = 0;
                    for (int item : buffer) {
                        sum += item;
                    }
                    Thread.sleep(200);
                    System.out.printf("[Konsument | Runda %d] Przetworzono bufor %s (suma=%d), czyszczenie%n",
                            round, buffer, sum);
                    buffer.clear();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator Exchanger: wymiana pelnego i pustego bufora danych\n");

        Exchanger<List<Integer>> exchanger = new Exchanger<>();
        Thread producer = new Thread(new Producer(exchanger, new ArrayList<>()), "Producent");
        Thread consumer = new Thread(new Consumer(exchanger, new ArrayList<>()), "Konsument");

        producer.start();
        consumer.start();

        producer.join();
        consumer.join();

        System.out.println("\nWszystkie " + ROUNDS + " rundy wymiany buforow zakonczone.");
    }
}
