package zadanie2a_active;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

enum RidePriority {
    HIGH(3), NORMAL(2), LOW(1);

    final int level;

    RidePriority(int level) {
        this.level = level;
    }
}

class ElevatorServant {
    private int currentFloor = 0;
    private int completedTrips = 0;

    public String executeRide(String passenger, int fromFloor, int toFloor, RidePriority priority)
            throws InterruptedException {
        int moveToPickup = Math.abs(currentFloor - fromFloor);
        if (moveToPickup > 0) {
            Thread.sleep(moveToPickup * 12L);
        }
        currentFloor = fromFloor;

        int travelFloors = Math.abs(toFloor - fromFloor);
        if (travelFloors > 0) {
            Thread.sleep(travelFloors * 15L);
        }
        currentFloor = toFloor;
        completedTrips++;

        return String.format("Przejazd #%02d [%-6s] %-10s: %2d -> %2d",
                completedTrips, priority, passenger, fromFloor, toFloor);
    }

    public int getCompletedTrips() {
        return completedTrips;
    }
}

class RideRequest implements Comparable<RideRequest> {
    private static final AtomicLong SEQUENCE = new AtomicLong(0);

    private final long seqNum;
    private final String passenger;
    private final int fromFloor;
    private final int toFloor;
    private final RidePriority priority;
    private final CompletableFuture<String> future;
    private final boolean poisonPill;

    RideRequest(String passenger, int fromFloor, int toFloor, RidePriority priority,
                CompletableFuture<String> future, boolean poisonPill) {
        this.seqNum = SEQUENCE.incrementAndGet();
        this.passenger = passenger;
        this.fromFloor = fromFloor;
        this.toFloor = toFloor;
        this.priority = priority;
        this.future = future;
        this.poisonPill = poisonPill;
    }

    boolean isPoisonPill() {
        return poisonPill;
    }

    void executeOn(ElevatorServant servant) {
        try {
            String result = servant.executeRide(passenger, fromFloor, toFloor, priority);
            System.out.println("[Winda-AO] " + result);
            future.complete(result);
        } catch (Exception e) {
            future.completeExceptionally(e);
        }
    }

    @Override
    public int compareTo(RideRequest other) {
        if (this.poisonPill != other.poisonPill) {
            return this.poisonPill ? 1 : -1;
        }
        int cmp = Integer.compare(other.priority.level, this.priority.level);
        if (cmp != 0) {
            return cmp;
        }
        return Long.compare(this.seqNum, other.seqNum);
    }
}

class ActiveElevator {
    private final PriorityBlockingQueue<RideRequest> activationQueue = new PriorityBlockingQueue<>();
    private final ElevatorServant servant = new ElevatorServant();
    private final Thread schedulerThread;

    ActiveElevator() {
        schedulerThread = new Thread(() -> {
            try {
                while (true) {
                    RideRequest req = activationQueue.take();
                    if (req.isPoisonPill()) {
                        break;
                    }
                    req.executeOn(servant);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Elevator-Scheduler");
        schedulerThread.start();
    }

    public Future<String> requestRide(String passenger, int fromFloor, int toFloor, RidePriority priority) {
        CompletableFuture<String> future = new CompletableFuture<>();
        activationQueue.put(new RideRequest(passenger, fromFloor, toFloor, priority, future, false));
        return future;
    }

    public int shutdownAndAwait() throws InterruptedException {
        activationQueue.put(new RideRequest("STOP", 0, 0, RidePriority.LOW, new CompletableFuture<>(), true));
        schedulerThread.join();
        return servant.getCompletedTrips();
    }
}

public class ActiveObjectElevatorDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("Symulacja windy: wzorzec Aktywny Obiekt z priorytetami zadan\n");

        ActiveElevator elevator = new ActiveElevator();
        List<Future<String>> futures = new ArrayList<>();

        futures.add(elevator.requestRide("Piotr", 0, 8, RidePriority.NORMAL));
        futures.add(elevator.requestRide("Marek", 1, 5, RidePriority.LOW));
        futures.add(elevator.requestRide("Serwis-1", 9, 0, RidePriority.HIGH));
        futures.add(elevator.requestRide("Anna", 2, 7, RidePriority.NORMAL));
        futures.add(elevator.requestRide("VIP-2", 0, 10, RidePriority.HIGH));
        futures.add(elevator.requestRide("Kasia", 3, 1, RidePriority.LOW));
        futures.add(elevator.requestRide("Tomek", 4, 9, RidePriority.NORMAL));

        System.out.println("[Klienci] Wyslano asynchronicznie " + futures.size() + " zadan do kolejki aktywacji.\n");

        for (Future<String> f : futures) {
            f.get();
        }

        int total = elevator.shutdownAndAwait();
        System.out.println("\nPodsumowanie: Aktywny Obiekt zrealizowal " + total + " przejazdow z uwzglednieniem priorytetow.");
    }
}
