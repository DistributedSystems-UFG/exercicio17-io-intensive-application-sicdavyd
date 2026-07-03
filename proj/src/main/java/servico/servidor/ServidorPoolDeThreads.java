package servico.servidor;

import servico.comum.ManipuladorRequisicao;
import servico.comum.RepositorioDados;

import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * VERSÃO 3 — Multi-threaded com pool de threads (baseado no exemplo do
 * Slide 35 — Slides 05.2).
 *
 * Um número fixo de threads é criado uma única vez, na inicialização do
 * servidor (Executors.newFixedThreadPool). A cada conexão aceita, a tarefa
 * de atendimento é apenas submetida (pool.submit) para uma das threads já
 * existentes no pool, evitando o custo de criar/destruir threads a cada
 * requisição.
 */
public class ServidorPoolDeThreads {

    public static void main(String[] args) throws Exception {
        int porta = args.length > 0 ? Integer.parseInt(args[0]) : 5003;
        Path arquivoDados = Path.of(args.length > 1 ? args[1] : "dados/dados.txt");
        long atrasoMs = args.length > 2 ? Long.parseLong(args[2]) : 0;
        int tamanhoPool = args.length > 3 ? Integer.parseInt(args[3]) : 50;

        ExecutorService pool = Executors.newFixedThreadPool(tamanhoPool);

        try (RepositorioDados repo = new RepositorioDados(arquivoDados, atrasoMs);
             ServerSocket serverSocket = new ServerSocket(porta)) {

            System.out.println("[pool-de-threads] ouvindo na porta " + porta
                    + " | registros=" + repo.quantidadeRegistros()
                    + " | atrasoSimulado=" + atrasoMs + "ms"
                    + " | tamanhoPool=" + tamanhoPool);

            while (true) {
                Socket socket = serverSocket.accept();
                pool.submit(() -> ManipuladorRequisicao.tratar(socket, repo));
            }
        } finally {
            pool.shutdown();
        }
    }
}
