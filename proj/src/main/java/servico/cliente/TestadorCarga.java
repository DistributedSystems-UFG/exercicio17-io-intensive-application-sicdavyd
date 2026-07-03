package servico.cliente;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Gerador de carga usado para comparar as três versões do servidor.
 *
 * Sobe N "clientes virtuais" (threads), cada um enviando várias requisições
 * GET sequenciais (uma de cada vez, esperando a resposta antes de mandar a
 * próxima — como um cliente real faria). Mede o tempo total e calcula a
 * vazão em requisições por segundo.
 *
 * Uso:
 *   java servico.cliente.TestadorCarga <host> <porta> <clientesConcorrentes> <requisicoesPorCliente> <maiorId>
 */
public class TestadorCarga {

    public static void main(String[] args) throws Exception {
        if (args.length < 5) {
            System.out.println("Uso: TestadorCarga <host> <porta> <clientesConcorrentes> <requisicoesPorCliente> <maiorId>");
            return;
        }
        String host = args[0];
        int porta = Integer.parseInt(args[1]);
        int concorrencia = Integer.parseInt(args[2]);
        int requisicoesPorCliente = Integer.parseInt(args[3]);
        int maiorId = Integer.parseInt(args[4]);

        CountDownLatch partida = new CountDownLatch(1);
        CountDownLatch chegada = new CountDownLatch(concorrencia);
        AtomicLong sucesso = new AtomicLong();
        AtomicLong falha = new AtomicLong();
        AtomicLong somaLatenciaNanos = new AtomicLong();

        Thread[] clientes = new Thread[concorrencia];
        for (int i = 0; i < concorrencia; i++) {
            clientes[i] = new Thread(() -> {
                try {
                    partida.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                for (int r = 0; r < requisicoesPorCliente; r++) {
                    int id = rnd.nextInt(1, maiorId + 1);
                    long t0 = System.nanoTime();
                    if (fazerRequisicao(host, porta, "GET " + id)) {
                        sucesso.incrementAndGet();
                        somaLatenciaNanos.addAndGet(System.nanoTime() - t0);
                    } else {
                        falha.incrementAndGet();
                    }
                }
                chegada.countDown();
            });
            clientes[i].start();
        }

        long inicio = System.nanoTime();
        partida.countDown(); // libera todos os clientes de uma vez
        chegada.await();
        long fim = System.nanoTime();

        double segundos = (fim - inicio) / 1_000_000_000.0;
        long total = sucesso.get() + falha.get();
        double vazao = sucesso.get() / segundos;
        double latenciaMediaMs = sucesso.get() > 0
                ? (somaLatenciaNanos.get() / (double) sucesso.get()) / 1_000_000.0
                : -1;

        System.out.printf(
                "clientesConcorrentes=%d requisicoesTotais=%d sucesso=%d falha=%d tempoTotal=%.3fs vazao=%.2f req/s latenciaMedia=%.2fms%n",
                concorrencia, total, sucesso.get(), falha.get(), segundos, vazao, latenciaMediaMs);
    }

    private static boolean fazerRequisicao(String host, int porta, String comando) {
        try (Socket socket = new Socket(host, porta)) {
            OutputStream saida = socket.getOutputStream();
            saida.write((comando + "\n").getBytes(StandardCharsets.UTF_8));
            saida.flush();
            BufferedReader entrada = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String resposta = entrada.readLine();
            return resposta != null && resposta.startsWith("OK");
        } catch (Exception e) {
            return false;
        }
    }
}
