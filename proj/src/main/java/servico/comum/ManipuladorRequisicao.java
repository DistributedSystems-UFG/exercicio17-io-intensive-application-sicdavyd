package servico.comum;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Implementa o protocolo do serviço (texto simples sobre TCP), reutilizado
 * pelas três implementações de servidor.
 *
 * Protocolo:
 *   Cliente envia uma linha:  "GET <id>"  ou  "PING"
 *   Servidor responde uma linha e fecha a conexão.
 */
public final class ManipuladorRequisicao {

    private ManipuladorRequisicao() {
    }

    public static void tratar(Socket socket, RepositorioDados repo) {
        try (socket;
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             OutputStream saida = socket.getOutputStream()) {

            String linha = entrada.readLine();
            String resposta = processar(linha, repo);
            saida.write((resposta + "\n").getBytes(StandardCharsets.UTF_8));
            saida.flush();
        } catch (IOException e) {
            // conexão encerrada/erro de rede: ignora, servidor continua atendendo outros clientes
        }
    }

    private static String processar(String linha, RepositorioDados repo) {
        if (linha == null || linha.isBlank()) {
            return "ERRO comando vazio";
        }
        String[] partes = linha.trim().split("\\s+", 2);
        String comando = partes[0].toUpperCase();

        try {
            switch (comando) {
                case "PING":
                    return "PONG";
                case "GET":
                    if (partes.length < 2) {
                        return "ERRO GET requer um id";
                    }
                    String registro = repo.buscarPorId(partes[1].trim());
                    return registro != null ? "OK " + registro : "NOT_FOUND";
                default:
                    return "ERRO comando desconhecido: " + comando;
            }
        } catch (IOException e) {
            return "ERRO interno: " + e.getMessage();
        }
    }
}
