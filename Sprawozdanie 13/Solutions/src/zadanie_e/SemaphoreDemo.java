package zadanie_e;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;

class ConnectionPool {
    private final Semaphore permits;
    private final Queue<String> connections = new ArrayDeque<>();

    ConnectionPool(int poolSize) {
        this.permits = new Semaphore(poolSize, true);
        for (int i = 1; i <= poolSize; i++) {
            connections.add("DB-Conn-" + i);
        }
    }

    public String acquireConnection(String clientName) throws InterruptedException {
        permits.acquire();
        synchronized (this) {
            String conn = connections.poll();
            System.out.printf("[%-9s] Pobral %s | wolne pozwolenia: %d%n",
                    clientName, conn, permits.availablePermits());
            return conn;
        }
    }

    public void releaseConnection(String clientName, String conn) {
        if (conn == null) {
            return;
        }
        synchronized (this) {
            connections.offer(conn);
        }
        permits.release();
        System.out.printf("[%-9s] Zwolnil %s | wolne pozwolenia: %d%n",
                clientName, conn, permits.availablePermits());
    }
}

public class SemaphoreDemo {

    private static final int POOL_SIZE = 3;
    private static final int CLIENT_COUNT = 6;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator Semaphore: pula " + POOL_SIZE + " polaczen dla " + CLIENT_COUNT + " klientow\n");

        ConnectionPool pool = new ConnectionPool(POOL_SIZE);
        Thread[] clients = new Thread[CLIENT_COUNT];

        for (int i = 0; i < CLIENT_COUNT; i++) {
            final String clientName = "Klient-" + (i + 1);
            clients[i] = new Thread(() -> {
                String conn = null;
                try {
                    conn = pool.acquireConnection(clientName);
                    int workTime = ThreadLocalRandom.current().nextInt(200, 450);
                    Thread.sleep(workTime);
                    System.out.printf("[%-9s] Wykonal zapytanie na %s w %d ms%n", clientName, conn, workTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    pool.releaseConnection(clientName, conn);
                }
            }, clientName);
            clients[i].start();
        }

        for (Thread client : clients) {
            client.join();
        }

        System.out.println("\nWszyscy klienci obsluzeni.");
    }
}
