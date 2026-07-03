package servico.servidor;

import servico.comum.ManipuladorRequisicao;
import servico.comum.RepositorioDados;

import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;

/**
 * VERSÃO 1 — Single-threaded.
 *
 * O servidor aceita uma conexão por vez e só volta a chamar accept() depois
 * de terminar de atender a requisição atual. Enquanto uma requisição está
 * sendo processada (inclusive o acesso ao arquivo), todos os outros
 * clientes ficam esperando na fila de conexões do socket.
 */
public class ServidorSingleThread {

    public static void main(String[] args) throws Exception {
        int porta = args.length > 0 ? Integer.parseInt(args[0]) : 5001;
        Path arquivoDados = Path.of(args.length > 1 ? args[1] : "dados/dados.txt");
        long atrasoMs = args.length > 2 ? Long.parseLong(args[2]) : 0;

        try (RepositorioDados repo = new RepositorioDados(arquivoDados, atrasoMs);
             ServerSocket serverSocket = new ServerSocket(porta)) {

            System.out.println("[single-thread] ouvindo na porta " + porta
                    + " | registros=" + repo.quantidadeRegistros()
                    + " | atrasoSimulado=" + atrasoMs + "ms");

            while (true) {
                Socket socket = serverSocket.accept();
                ManipuladorRequisicao.tratar(socket, repo); // processa e só então aceita a próxima
            }
        }
    }
}
