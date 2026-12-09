package zadanie_a;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

class MicroserviceModule implements Runnable {
    private final String name;
    private final CountDownLatch startGate;
    private final CountDownLatch readyLatch;

    MicroserviceModule(String name, CountDownLatch startGate, CountDownLatch readyLatch) {
        this.name = name;
        this.startGate = startGate;
        this.readyLatch = readyLatch;
    }

    @Override
    public void run() {
        try {
            System.out.printf("[Modul %-14s] Oczekuje na sygnal startowy...%n", name);
            startGate.await();
            int initTimeMs = ThreadLocalRandom.current().nextInt(150, 450);
            Thread.sleep(initTimeMs);
            System.out.printf("[Modul %-14s] Gotowy po %d ms (pozostalo do startu: %d)%n",
                    name, initTimeMs, readyLatch.getCount() - 1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            readyLatch.countDown();
        }
    }
}

public class CountDownLatchDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator CountDownLatch: sekwencja uruchomienia systemu\n");

        List<String> modules = List.of("BazaDanych", "CachePamieci", "SerwerHTTP", "KolejkaZadan");
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch readyLatch = new CountDownLatch(modules.size());

        for (String module : modules) {
            new Thread(new MicroserviceModule(module, startGate, readyLatch), module).start();
        }

        Thread.sleep(200);
        System.out.println("\n[Koordynator] Konfiguracja zaladowana - otwieram bramke startowa (countDown)!\n");
        startGate.countDown();

        readyLatch.await();
        System.out.println("\n[Koordynator] Wszystkie " + modules.size() + " moduly uruchomione. System gotowy do pracy.");
    }
}
