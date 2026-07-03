package servico.servidor;

import servico.comum.ManipuladorRequisicao;
import servico.comum.RepositorioDados;

import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;

/**
 * VERSÃO 2 — Multi-threaded com uma thread nova por requisição.
 *
 * A cada conexão aceita, uma nova Thread é criada (Thread::start) só para
 * atender aquele cliente e depois morre. Isso permite atender várias
 * requisições em paralelo, mas paga o custo de criação/destruição de uma
 * thread do SO a cada requisição.
 */
public class ServidorThreadPorRequisicao {

    public static void main(String[] args) throws Exception {
        int porta = args.length > 0 ? Integer.parseInt(args[0]) : 5002;
        Path arquivoDados = Path.of(args.length > 1 ? args[1] : "dados/dados.txt");
        long atrasoMs = args.length > 2 ? Long.parseLong(args[2]) : 0;

        try (RepositorioDados repo = new RepositorioDados(arquivoDados, atrasoMs);
             ServerSocket serverSocket = new ServerSocket(porta)) {

            System.out.println("[thread-por-requisicao] ouvindo na porta " + porta
                    + " | registros=" + repo.quantidadeRegistros()
                    + " | atrasoSimulado=" + atrasoMs + "ms");

            while (true) {
                Socket socket = serverSocket.accept();
                Thread t = new Thread(() -> ManipuladorRequisicao.tratar(socket, repo));
                t.start();
            }
        }
    }
}
