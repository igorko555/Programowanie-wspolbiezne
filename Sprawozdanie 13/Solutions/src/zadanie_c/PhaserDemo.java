package zadanie_c;

import java.util.concurrent.Phaser;
import java.util.concurrent.ThreadLocalRandom;

class PipelineTask implements Runnable {
    private final String name;
    private final Phaser phaser;
    private final int phasesToRun;

    PipelineTask(String name, Phaser phaser, int phasesToRun) {
        this.name = name;
        this.phaser = phaser;
        this.phasesToRun = phasesToRun;
        this.phaser.register();
    }

    @Override
    public void run() {
        try {
            for (int step = 0; step < phasesToRun; step++) {
                int currentPhase = phaser.getPhase();
                Thread.sleep(ThreadLocalRandom.current().nextInt(100, 300));
                System.out.printf("[%-12s | Faza %d] Zakonczyl swoja czesc pracy (zarejestrowanych: %d)%n",
                        name, currentPhase, phaser.getRegisteredParties());

                if (step == phasesToRun - 1) {
                    System.out.printf("[%-12s | Faza %d] Wyrejestrowuje sie z Phasera (arriveAndDeregister)%n",
                            name, currentPhase);
                    phaser.arriveAndDeregister();
                } else {
                    phaser.arriveAndAwaitAdvance();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            phaser.arriveAndDeregister();
        }
    }
}

public class PhaserDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator Phaser: dynamiczna rejestracja i fazy potoku\n");

        Phaser phaser = new Phaser(1) {
            @Override
            protected boolean onAdvance(int phase, int registeredParties) {
                System.out.printf("--- [Phaser onAdvance] Faza %d zakonczona (aktywni uczestnicy: %d) ---%n%n",
                        phase, registeredParties);
                return registeredParties == 0;
            }
        };

        Thread t1 = new Thread(new PipelineTask("Kompilator", phaser, 1));
        Thread t2 = new Thread(new PipelineTask("TestyJedn", phaser, 3));
        Thread t3 = new Thread(new PipelineTask("AnalizaKodu", phaser, 3));

        t1.start();
        t2.start();
        t3.start();

        phaser.arriveAndAwaitAdvance();

        System.out.println("[Koordynator] Dolaczam dynamicznie nowe zadanie: AudytBezpiecz do fazy 1 i 2");
        Thread t4 = new Thread(new PipelineTask("AudytBezp", phaser, 2));
        t4.start();

        phaser.arriveAndAwaitAdvance();
        phaser.arriveAndAwaitAdvance();

        System.out.println("[Koordynator] Koordynator opuszcza Phaser (arriveAndDeregister)");
        phaser.arriveAndDeregister();

        t1.join();
        t2.join();
        t3.join();
        t4.join();

        System.out.println("Phaser zakonczyl prace. isTerminated=" + phaser.isTerminated());
    }
}
