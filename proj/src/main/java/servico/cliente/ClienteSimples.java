package servico.cliente;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Cliente de exemplo: conecta no servidor, manda um comando e imprime a
 * resposta. Uso:
 *   java servico.cliente.ClienteSimples <host> <porta> "GET 42"
 */
public class ClienteSimples {
    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.out.println("Uso: ClienteSimples <host> <porta> <comando>");
            System.out.println("Exemplo: ClienteSimples 127.0.0.1 5001 \"GET 42\"");
            return;
        }
        String host = args[0];
        int porta = Integer.parseInt(args[1]);
        String comando = args[2];

        try (Socket socket = new Socket(host, porta)) {
            OutputStream saida = socket.getOutputStream();
            saida.write((comando + "\n").getBytes(StandardCharsets.UTF_8));
            saida.flush();

            BufferedReader entrada = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            System.out.println(entrada.readLine());
        }
    }
}
