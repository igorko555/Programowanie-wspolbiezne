package zadanie3a_bank;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

interface SimpleExecutorService extends ExecutorService {
    @Override
    default List<Runnable> shutdownNow() { throw new UnsupportedOperationException(); }
    @Override
    default boolean isShutdown() { throw new UnsupportedOperationException(); }
    @Override
    default boolean isTerminated() { throw new UnsupportedOperationException(); }
    @Override
    default boolean awaitTermination(long timeout, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override
    default <T> Future<T> submit(Callable<T> task) { throw new UnsupportedOperationException(); }
    @Override
    default <T> Future<T> submit(Runnable task, T result) { throw new UnsupportedOperationException(); }
    @Override
    default Future<?> submit(Runnable task) { throw new UnsupportedOperationException(); }
    @Override
    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) { throw new UnsupportedOperationException(); }
    @Override
    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override
    default <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws ExecutionException { throw new UnsupportedOperationException(); }
    @Override
    default <T> T invokeAny(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) throws TimeoutException { throw new UnsupportedOperationException(); }
}

class SameThreadExecutor implements SimpleExecutorService {
    @Override
    public void execute(Runnable command) {
        command.run();
    }

    @Override
    public void shutdown() {
    }
}

class OtherThreadExecutor implements SimpleExecutorService {
    private final Set<Thread> threads = new HashSet<>();

    @Override
    public synchronized void execute(Runnable command) {
        Thread t = new Thread(command);
        threads.add(t);
        t.start();
    }

    @Override
    public synchronized void shutdown() {
        for (Thread t : threads) {
            if (t.isAlive()) {
                t.interrupt();
            }
        }
    }
}

class BankAccount {
    final String id;
    private long balance;

    BankAccount(String id, long initialBalance) {
        this.id = id;
        this.balance = initialBalance;
    }

    synchronized long getBalance() {
        return balance;
    }

    synchronized void deposit(long amount) {
        balance += amount;
    }

    synchronized boolean withdraw(long amount) {
        if (balance < amount) {
            return false;
        }
        balance -= amount;
        return true;
    }
}

class BankLedger {
    private final Map<String, BankAccount> accounts = new ConcurrentHashMap<>();

    BankLedger(int accountCount, long initialBalance) {
        for (int i = 1; i <= accountCount; i++) {
            String id = "ACC-" + i;
            accounts.put(id, new BankAccount(id, initialBalance));
        }
    }

    public String processCommand(String request) {
        String[] parts = request.trim().split("\\s+");
        if (parts.length < 2) {
            return "ERR INVALID_REQUEST";
        }
        String cmd = parts[0].toUpperCase(Locale.ROOT);
        BankAccount acc = accounts.get(parts[1]);
        if (acc == null) {
            return "ERR UNKNOWN_ACCOUNT";
        }

        switch (cmd) {
            case "BALANCE":
                return "OK BALANCE " + acc.getBalance();
            case "DEPOSIT": {
                long amount = Long.parseLong(parts[2]);
                acc.deposit(amount);
                return "OK DEPOSIT " + acc.getBalance();
            }
            case "WITHDRAW": {
                long amount = Long.parseLong(parts[2]);
                return acc.withdraw(amount)
                        ? "OK WITHDRAW " + acc.getBalance()
                        : "ERR INSUFFICIENT_FUNDS " + acc.getBalance();
            }
            case "TRANSFER": {
                BankAccount target = accounts.get(parts[2]);
                long amount = Long.parseLong(parts[3]);
                if (target == null) {
                    return "ERR UNKNOWN_TARGET";
                }
                BankAccount first = acc.id.compareTo(target.id) <= 0 ? acc : target;
                BankAccount second = first == acc ? target : acc;
                synchronized (first) {
                    synchronized (second) {
                        if (!acc.withdraw(amount)) {
                            return "ERR INSUFFICIENT_FUNDS";
                        }
                        target.deposit(amount);
                        return String.format("OK TRANSFER %s->%s (%d)", acc.id, target.id, amount);
                    }
                }
            }
            default:
                return "ERR UNKNOWN_CMD";
        }
    }

    public long totalBankFunds() {
        long sum = 0L;
        for (BankAccount acc : accounts.values()) {
            sum += acc.getBalance();
        }
        return sum;
    }
}

class BankRequestTask implements Runnable {
    private final Socket socket;
    private final BankLedger ledger;
    private final CountDownLatch completedLatch;

    BankRequestTask(Socket socket, BankLedger ledger, CountDownLatch completedLatch) {
        this.socket = socket;
        this.ledger = ledger;
        this.completedLatch = completedLatch;
    }

    @Override
    public void run() {
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
            String line = in.readLine();
            TimeUnit.MILLISECONDS.sleep(100);
            String response = line != null ? ledger.processCommand(line) : "ERR EMPTY";
            out.println(response);
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            completedLatch.countDown();
        }
    }
}

class BankServer implements Runnable {
    private final ServerSocket serverSocket;
    private final ExecutorService executor;
    private final BankLedger ledger;
    private final int expectedClients;
    private final CountDownLatch completedLatch;

    BankServer(ExecutorService executor, BankLedger ledger, int expectedClients) throws IOException {
        this.serverSocket = new ServerSocket(0);
        this.executor = executor;
        this.ledger = ledger;
        this.expectedClients = expectedClients;
        this.completedLatch = new CountDownLatch(expectedClients);
    }

    int getPort() {
        return serverSocket.getLocalPort();
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < expectedClients; i++) {
                Socket client = serverSocket.accept();
                executor.execute(new BankRequestTask(client, ledger, completedLatch));
            }
            completedLatch.await();
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
    }
}

public class BankComparisonDemo {

    private static final int CLIENT_COUNT = 12;
    private static final int ACCOUNT_COUNT = 4;
    private static final long INITIAL_BALANCE = 1000L;

    interface ExecutorFactory {
        ExecutorService create();
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Porownanie wariantow serwera bankowego (klient-serwer TCP, " + CLIENT_COUNT + " klientow)\n");

        List<Map.Entry<String, ExecutorFactory>> variants = List.of(
                Map.entry("1. TheSameThread", SameThreadExecutor::new),
                Map.entry("2. OtherThread", OtherThreadExecutor::new),
                Map.entry("3. SingleThreadPool", Executors::newSingleThreadExecutor),
                Map.entry("4. CachedThreadPool", Executors::newCachedThreadPool),
                Map.entry("5. FixedThreadPool(3)", () -> Executors.newFixedThreadPool(3))
        );

        List<String> summaryLines = new ArrayList<>();
        for (Map.Entry<String, ExecutorFactory> entry : variants) {
            String result = runVariant(entry.getKey(), entry.getValue().create());
            summaryLines.add(result);
        }

        System.out.println("=== TABELA POROWNAWCZA SERWERA BANKU ===");
        for (String line : summaryLines) {
            System.out.println(line);
        }
    }

    private static String runVariant(String label, ExecutorService serverExecutor) throws Exception {
        BankLedger ledger = new BankLedger(ACCOUNT_COUNT, INITIAL_BALANCE);
        BankServer server = new BankServer(serverExecutor, ledger, CLIENT_COUNT);
        int port = server.getPort();
        Thread serverThread = new Thread(server, "BankServer-" + label);
        serverThread.start();

        ExecutorService clientPool = Executors.newCachedThreadPool();
        AtomicInteger okResponses = new AtomicInteger(0);
        Instant start = Instant.now();

        for (int i = 0; i < CLIENT_COUNT; i++) {
            final int id = i;
            clientPool.execute(() -> {
                String cmd;
                if (id % 3 == 0) {
                    cmd = "DEPOSIT ACC-1 100";
                } else if (id % 3 == 1) {
                    cmd = "TRANSFER ACC-1 ACC-2 50";
                } else {
                    cmd = "WITHDRAW ACC-3 25";
                }
                try (Socket socket = new Socket("localhost", port);
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                    out.println(cmd);
                    String resp = in.readLine();
                    if (resp != null && resp.startsWith("OK")) {
                        okResponses.incrementAndGet();
                    }
                    if (id < 3) {
                        System.out.printf("  [%s | Klient-%d] %s => %s%n", label, id + 1, cmd, resp);
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
        }

        clientPool.shutdown();
        clientPool.awaitTermination(10, TimeUnit.SECONDS);
        serverThread.join();

        long elapsedMs = Duration.between(start, Instant.now()).toMillis();
        long expectedFunds = ACCOUNT_COUNT * INITIAL_BALANCE + (4L * 100L) - (4L * 25L);
        long actualFunds = ledger.totalBankFunds();

        return String.format("%-24s | Czas: %4d ms | OK: %2d/%d | Suma w banku: %d (oczekiwana: %d)",
                label, elapsedMs, okResponses.get(), CLIENT_COUNT, actualFunds, expectedFunds);
    }
}
