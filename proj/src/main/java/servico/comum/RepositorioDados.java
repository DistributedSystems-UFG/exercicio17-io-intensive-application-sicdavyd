package servico.comum;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Responsável por ler os dados do arquivo em disco.
 *
 * Na inicialização é construído um índice em memória (id -> offset/tamanho
 * da linha no arquivo), mas a LEITURA do conteúdo em si é sempre feita no
 * arquivo em disco através de um FileChannel, usando leitura posicional
 * (read(ByteBuffer, position)). Leitura posicional em um FileChannel é
 * thread-safe e não usa um cursor compartilhado, então pode ser chamada
 * concorrentemente por várias threads sem sincronização explícita — o que é
 * justamente o cenário que este trabalho quer comparar (single-thread x
 * thread-por-requisição x pool de threads).
 */
public class RepositorioDados implements AutoCloseable {

    private final FileChannel canal;
    private final Map<String, long[]> indice = new HashMap<>(); // id -> {offset, tamanho}

    /** Atraso artificial (ms) para simular custo de processamento por requisição. */
    private final long atrasoSimuladoMs;

    public RepositorioDados(Path arquivoDados, long atrasoSimuladoMs) throws IOException {
        this.atrasoSimuladoMs = atrasoSimuladoMs;
        RandomAccessFile raf = new RandomAccessFile(arquivoDados.toFile(), "r");
        this.canal = raf.getChannel();
        construirIndice(arquivoDados);
    }

    private void construirIndice(Path arquivoDados) throws IOException {
        long offset = 0;
        try (RandomAccessFile raf = new RandomAccessFile(arquivoDados.toFile(), "r")) {
            String linha;
            while ((linha = raf.readLine()) != null) {
                long tamanho = raf.getFilePointer() - offset;
                int fim = linha.indexOf(';');
                String id = fim >= 0 ? linha.substring(0, fim) : linha;
                indice.put(id, new long[]{offset, tamanho});
                offset = raf.getFilePointer();
            }
        }
    }

    public int quantidadeRegistros() {
        return indice.size();
    }

    /**
     * Busca um registro pelo id, lendo diretamente do arquivo em disco.
     * Retorna null se não encontrado.
     */
    public String buscarPorId(String id) throws IOException {
        long[] pos = indice.get(id);
        if (pos == null) {
            return null;
        }
        simularProcessamento();

        long offset = pos[0];
        int tamanho = (int) pos[1];
        ByteBuffer buffer = ByteBuffer.allocate(tamanho);

        int lidos = 0;
        while (lidos < tamanho) {
            int n = canal.read(buffer, offset + lidos); // leitura posicional real no arquivo
            if (n < 0) break;
            lidos += n;
        }
        String linha = new String(buffer.array(), 0, lidos, StandardCharsets.UTF_8);
        // remove quebras de linha residuais
        return linha.replace("\r", "").replace("\n", "");
    }

    private void simularProcessamento() {
        if (atrasoSimuladoMs > 0) {
            try {
                Thread.sleep(atrasoSimuladoMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void close() throws IOException {
        canal.close();
    }
}
