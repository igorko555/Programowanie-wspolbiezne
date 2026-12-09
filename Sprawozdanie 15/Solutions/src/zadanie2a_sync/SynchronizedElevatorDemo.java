package zadanie2a_sync;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

class SynchronizedElevator {
    private int currentFloor = 0;
    private int totalTrips = 0;

    public synchronized void ride(String passengerName, int fromFloor, int toFloor)
            throws InterruptedException {
        int moveToPickup = Math.abs(currentFloor - fromFloor);
        if (moveToPickup > 0) {
            Thread.sleep(moveToPickup * 15L);
        }
        currentFloor = fromFloor;

        int travelDistance = Math.abs(toFloor - fromFloor);
        if (travelDistance > 0) {
            Thread.sleep(travelDistance * 20L);
        }
        currentFloor = toFloor;
        totalTrips++;

        System.out.printf("[Winda-Sync] %-10s: pietro %2d -> %2d (przejazd #%d zakonczony)%n",
                passengerName, fromFloor, toFloor, totalTrips);
    }

    public synchronized int getCurrentFloor() {
        return currentFloor;
    }

    public synchronized int getTotalTrips() {
        return totalTrips;
    }
}

public class SynchronizedElevatorDemo {

    private static final int USER_COUNT = 5;
    private static final int RIDES_PER_USER = 2;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Symulacja windy: metody synchronizowane (synchronized)\n");

        SynchronizedElevator elevator = new SynchronizedElevator();
        List<Thread> users = new ArrayList<>();

        for (int u = 1; u <= USER_COUNT; u++) {
            final String userName = "Osoba-" + u;
            Thread user = new Thread(() -> {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                try {
                    for (int r = 0; r < RIDES_PER_USER; r++) {
                        int from = rnd.nextInt(0, 10);
                        int to = rnd.nextInt(0, 10);
                        while (to == from) {
                            to = rnd.nextInt(0, 10);
                        }
                        elevator.ride(userName, from, to);
                        Thread.sleep(rnd.nextInt(20, 60));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, userName);
            users.add(user);
            user.start();
        }

        for (Thread user : users) {
            user.join();
        }

        System.out.println("\nPodsumowanie: wykonano lacznie " + elevator.getTotalTrips()
                + " przejazdow | pietro koncowe: " + elevator.getCurrentFloor());
    }
}
