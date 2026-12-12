package zadanie3;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Zadanie3 {

    interface RequestHandler {
        String handle(String command);
    }

    static class BankService implements RequestHandler {
        private int konto1 = 1000;
        private int konto2 = 1000;

        @Override
        public synchronized String handle(String cmd) {
            String[] parts = cmd.split(" ");
            if ("DEPOSIT".equals(parts[0])) {
                konto1 += Integer.parseInt(parts[1]);
                return "OK DEPOSIT -> konto1=" + konto1;
            }
            if ("WITHDRAW".equals(parts[0])) {
                int kwota = Integer.parseInt(parts[1]);
                if (konto1 < kwota) return "BRAK SRODKOW";
                konto1 -= kwota;
                return "OK WITHDRAW -> konto1=" + konto1;
            }
            if ("TRANSFER".equals(parts[0])) {
                int kwota = Integer.parseInt(parts[1]);
                if (konto1 < kwota) return "BRAK SRODKOW";
                konto1 -= kwota;
                konto2 += kwota;
                return "OK TRANSFER -> konto1=" + konto1 + ", konto2=" + konto2;
            }
            return "STAN: konto1=" + konto1 + ", konto2=" + konto2;
        }
    }

    static class ShopService implements RequestHandler {
        private int laptop = 4;
        private int mysz = 10;

        @Override
        public synchronized String handle(String cmd) {
            if ("BUY Laptop".equals(cmd)) {
                if (laptop > 0) {
                    laptop--;
                    return "KUPIENO Laptop (zostalo: " + laptop + ")";
                }
                return "BRAK TOWARU Laptop";
            }
            if ("BUY Mysz".equals(cmd)) {
                if (mysz > 0) {
                    mysz--;
                    return "KUPIENO Mysz (zostalo: " + mysz + ")";
                }
                return "BRAK TOWARU Mysz";
            }
            return "OFERTA: Laptop=" + laptop + ", Mysz=" + mysz;
        }
    }

    private static void runVariant(String variantName, Executor executor,
                                   RequestHandler handler, List<String> commands) throws Exception {
        ServerSocket server = new ServerSocket(0);
        int port = server.getLocalPort();
        int clientCount = commands.size();
        CountDownLatch done = new CountDownLatch(clientCount);

        Thread serverThread = new Thread(() -> {
            try {
                for (int i = 0; i < clientCount; i++) {
                    Socket client = server.accept();
                    executor.execute(() -> {
                        try (Socket s = client;
                             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                             PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                            String req = in.readLine();
                            Thread.sleep(100);
                            out.println(handler.handle(req));
                        } catch (Exception ignored) {
                        } finally {
                            done.countDown();
                        }
                    });
                }
                done.await();
                server.close();
            } catch (Exception ignored) {
            }
        });
        serverThread.start();

        long startMs = System.currentTimeMillis();
        Thread[] clients = new Thread[clientCount];
        String[] responses = new String[clientCount];
        for (int i = 0; i < clientCount; i++) {
            final int id = i;
            clients[i] = new Thread(() -> {
                try (Socket s = new Socket("localhost", port);
                     PrintWriter out = new PrintWriter(s.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()))) {
                    out.println(commands.get(id));
                    responses[id] = in.readLine();
                } catch (IOException e) {
                    responses[id] = "ERR";
                }
            });
            clients[i].start();
        }
        for (Thread c : clients) c.join();
        serverThread.join();
        if (executor instanceof ExecutorService) {
            ((ExecutorService) executor).shutdown();
        }

        long elapsedMs = System.currentTimeMillis() - startMs;
        System.out.printf("  %-20s | czas: %4d ms | przyklad: %s | stan koncowy: %s%n",
                variantName, elapsedMs, responses[0], handler.handle("STATUS"));
    }

    private static void compareVariants(String title, java.util.function.Supplier<RequestHandler> factory,
                                        List<String> commands) throws Exception {
        System.out.println("=== " + title + " (" + commands.size() + " klientow) ===");
        runVariant("1. Ten sam watek", Runnable::run, factory.get(), commands);
        runVariant("2. Nowy watek", r -> new Thread(r).start(), factory.get(), commands);
        runVariant("3. SingleThread", Executors.newSingleThreadExecutor(), factory.get(), commands);
        runVariant("4. CachedPool", Executors.newCachedThreadPool(), factory.get(), commands);
        runVariant("5. FixedPool(3)", Executors.newFixedThreadPool(3), factory.get(), commands);
    }

    public static void main(String[] args) throws Exception {
        List<String> bankCommands = List.of(
                "DEPOSIT 100", "WITHDRAW 50", "TRANSFER 200",
                "DEPOSIT 100", "WITHDRAW 50", "TRANSFER 200",
                "DEPOSIT 100", "WITHDRAW 50", "TRANSFER 200"
        );
        compareVariants("a) Klient i Serwer Banku", BankService::new, bankCommands);

        System.out.println();

        List<String> shopCommands = List.of(
                "BUY Laptop", "BUY Mysz", "BUY Laptop",
                "BUY Laptop", "BUY Mysz", "BUY Laptop",
                "BUY Laptop", "BUY Mysz", "BUY Mysz"
        );
        compareVariants("b) Klient i Serwer Sklepu", ShopService::new, shopCommands);
    }
}
