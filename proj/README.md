# Serviço de acesso a arquivo — 3 versões (Single-thread / Thread por requisição / Pool de threads)

Trabalho da disciplina de **Software Concorrente e Distribuído**: um serviço
acessível via rede (sockets TCP) que lê registros de um arquivo em disco e
devolve a resposta ao cliente, implementado em três versões diferentes de
modelo de concorrência:

1. **Single-threaded** — `ServidorSingleThread`
2. **Multi-threaded com thread por requisição** — `ServidorThreadPorRequisicao`
3. **Multi-threaded com pool de threads** — `ServidorPoolDeThreads`

---

## Pré-requisitos

- **JDK 17 ou superior** instalado (testado com JDK 21).
- Verifique com:
  ```bash
  javac -version
  java -version
  ```
- Nenhuma biblioteca externa é necessária — o projeto usa apenas a
  biblioteca padrão do Java (`java.net`, `java.nio`, `java.util.concurrent`).

---

## Início rápido (resumo)

```bash
# 1. Gerar o arquivo de dados que o serviço vai ler
bash dados/gerar_dados.sh 50000

# 2. Compilar
find src -name "*.java" > sources.txt
javac -d out @sources.txt

# 3. Rodar uma das três versões do servidor (escolha uma)
java -cp out servico.servidor.ServidorSingleThread 5001 dados/dados.txt 0
# ou
java -cp out servico.servidor.ServidorThreadPorRequisicao 5002 dados/dados.txt 0
# ou
java -cp out servico.servidor.ServidorPoolDeThreads 5003 dados/dados.txt 0 50

# 4. Em outro terminal, testar com o cliente
java -cp out servico.cliente.ClienteSimples 127.0.0.1 5001 "GET 42"
```

Os passos detalhados de cada etapa estão abaixo.

---

## 1. Gerar o arquivo de dados

O serviço lê registros de um arquivo texto no formato `id;nome;valor`
(um registro por linha). Use o script para gerar esse arquivo:

```bash
bash dados/gerar_dados.sh 50000
```

O parâmetro (`50000` no exemplo) é o número de registros a gerar. O arquivo
é criado em `dados/dados.txt`. O repositório já vem com um `dados.txt` de
exemplo pronto (50.000 registros), então esse passo é opcional caso você
queira apenas testar rapidamente.

---

## 2. Compilar o projeto

```bash
find src -name "*.java" > sources.txt
javac -d out @sources.txt
```

Isso compila todas as classes para a pasta `out/`. Se quiser recompilar do
zero, apague a pasta `out` antes (`rm -rf out`).

---

## 3. Executar o servidor

Cada versão é uma classe `main` independente. Todas aceitam os mesmos
primeiros parâmetros:

```
java -cp out <classe-do-servidor> <porta> <caminho-do-arquivo-de-dados> <atrasoMs> [tamanhoPool]
```

| Parâmetro | Significado | Obrigatório? |
|---|---|---|
| `<porta>` | Porta TCP onde o servidor escuta | Não (padrão: 5001/5002/5003) |
| `<caminho-do-arquivo-de-dados>` | Caminho do arquivo gerado no passo 1 | Não (padrão: `dados/dados.txt`) |
| `<atrasoMs>` | Atraso artificial (ms) por requisição, simulando custo de processamento/E-S real. Use `0` para não simular nenhum atraso | Não (padrão: `0`) |
| `[tamanhoPool]` | Tamanho do pool de threads — **só existe na versão 3** | Não (padrão: `50`) |

### Versão 1 — Single-threaded

```bash
java -cp out servico.servidor.ServidorSingleThread 5001 dados/dados.txt 0
```

### Versão 2 — Thread por requisição

```bash
java -cp out servico.servidor.ServidorThreadPorRequisicao 5002 dados/dados.txt 0
```

### Versão 3 — Pool de threads

```bash
java -cp out servico.servidor.ServidorPoolDeThreads 5003 dados/dados.txt 0 50
```

O servidor fica bloqueado esperando conexões (roda para sempre) e imprime
uma linha de log ao iniciar, por exemplo:

```
[pool-de-threads] ouvindo na porta 5003 | registros=50000 | atrasoSimulado=0ms | tamanhoPool=50
```

Para parar o servidor, use `Ctrl+C` no terminal onde ele está rodando.

> **Dica:** como cada versão usa uma porta diferente por padrão (5001,
> 5002, 5003), você pode rodar as três ao mesmo tempo, cada uma em um
> terminal, para comparar o comportamento delas lado a lado.

---

## 4. Testar com o cliente (uma requisição manual)

Em outro terminal (com o servidor já rodando), use o cliente de exemplo:

```bash
java -cp out servico.cliente.ClienteSimples <host> <porta> "<comando>"
```

Exemplos:

```bash
java -cp out servico.cliente.ClienteSimples 127.0.0.1 5001 "GET 42"
# -> OK 42;produto-42;20117

java -cp out servico.cliente.ClienteSimples 127.0.0.1 5001 "GET 999999"
# -> NOT_FOUND

java -cp out servico.cliente.ClienteSimples 127.0.0.1 5001 "PING"
# -> PONG
```

### Protocolo do serviço

Texto simples sobre TCP; o cliente envia uma linha de comando e o servidor
responde uma linha e fecha a conexão:

```
Cliente -> Servidor:  GET <id>
Servidor -> Cliente:  OK <id>;<nome>;<valor>     (se encontrado)
                      NOT_FOUND                   (se não encontrado)

Cliente -> Servidor:  PING
Servidor -> Cliente:  PONG
```

A operação **GET** é a operação de leitura de dados exigida pelo enunciado:
o servidor busca o registro do `id` pedido e **lê o conteúdo diretamente do
arquivo em disco** a cada requisição (veja `RepositorioDados.java`), não de
uma cópia totalmente carregada em memória.

---

## 5. Medir a vazão (teste de carga)

Use o gerador de carga para simular vários clientes concorrentes e medir a
vazão (requisições por segundo):

```bash
java -cp out servico.cliente.TestadorCarga <host> <porta> <clientesConcorrentes> <requisicoesPorCliente> <maiorId>
```

Exemplo — 30 clientes concorrentes, 30 requisições cada, ids sorteados entre
1 e 50000:

```bash
java -cp out servico.cliente.TestadorCarga 127.0.0.1 5001 30 30 50000
```

Saída esperada (exemplo):

```
clientesConcorrentes=30 requisicoesTotais=900 sucesso=900 falha=0 tempoTotal=3.050s vazao=295.05 req/s latenciaMedia=99.72ms
```

Para comparar as três versões, repita o mesmo comando trocando apenas a
`<porta>` (5001, 5002, 5003), com os três servidores rodando ao mesmo
tempo. Os resultados completos dessa comparação estão em `resultados/` e
a análise em `COMPARACAO.md`.

---

## Resolução de problemas

- **`Address already in use` / porta ocupada:** outra instância do
  servidor (ou outro processo) já está usando a porta. Escolha outra porta
  ao iniciar (ex.: `5011` em vez de `5001`) ou finalize o processo anterior.
- **`NoSuchFileException` ao iniciar o servidor:** confira se o caminho do
  arquivo de dados passado está correto e se você já rodou o passo 1
  (gerar o arquivo) ou se o `dados/dados.txt` de exemplo existe.
- **Cliente não conecta:** confirme que o servidor está rodando (veja a
  linha de log `... ouvindo na porta ...`) e que host/porta usados pelo
  cliente batem com os do servidor.

---

## Estrutura do projeto

```
dados/
  gerar_dados.sh                      # gera o arquivo de dados usado pelo serviço
  dados.txt                           # arquivo de dados (id;nome;valor)
src/main/java/servico/
  comum/
    RepositorioDados.java             # acesso real ao arquivo em disco (leitura posicional)
    ManipuladorRequisicao.java        # protocolo do serviço, compartilhado pelas 3 versões
  servidor/
    ServidorSingleThread.java         # VERSÃO 1
    ServidorThreadPorRequisicao.java  # VERSÃO 2
    ServidorPoolDeThreads.java        # VERSÃO 3
  cliente/
    ClienteSimples.java               # cliente de exemplo (uma requisição)
    TestadorCarga.java                # gerador de carga / medidor de vazão
resultados/                           # logs e saídas dos testes de carga já executados
COMPARACAO.md                         # texto da comparação de vazão entre as 3 versões
```

## Resumo das 3 versões

| Versão | Classe | Modelo de concorrência |
|---|---|---|
| 1 | `ServidorSingleThread` | Atende uma conexão por vez, sequencialmente, na thread principal |
| 2 | `ServidorThreadPorRequisicao` | Cria uma `Thread` nova para cada conexão aceita |
| 3 | `ServidorPoolDeThreads` | Usa `ExecutorService` com pool fixo de threads criado na inicialização (baseado no Slide 35 — Slides 05.2) |

Veja `COMPARACAO.md` para a análise completa de vazão entre as três versões.
