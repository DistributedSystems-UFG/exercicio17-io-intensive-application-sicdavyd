# Comparação de vazão entre as 3 versões do serviço

## Metodologia

As três versões do servidor foram executadas simultaneamente em portas
diferentes (5001, 5002 e 5003), na mesma máquina, servindo o mesmo arquivo
`dados/dados.txt` (50.000 registros). Para tornar visível o efeito da
concorrência, cada requisição executa um atraso artificial de **3 ms**
dentro de `RepositorioDados.buscarPorId`, simulando um custo real de
processamento/E-S (parsing, validação, latência de disco) — sem esse atraso
o SO/cache de arquivo é rápido demais e mascara a diferença entre os
modelos em uma máquina de teste com poucos núcleos.

O gerador de carga (`TestadorCarga`) abre **C** clientes concorrentes, cada
um enviando requisições `GET <id>` sequenciais (uma de cada vez, esperando
a resposta), e mede o tempo total para calcular a vazão (requisições/s).
O pool de threads da versão 3 foi configurado com 50 threads.

## Resultados (requisições por segundo)

| Clientes concorrentes | Single-thread | Thread por requisição | Pool de threads (50) |
|---:|---:|---:|---:|
| 1   | 173,5  | 156,9   | 159,7   |
| 10  | 275,8  | 817,4   | 1005,1  |
| 30  | 295,1  | 1101,1  | 1400,4  |
| 100 | 234,7  | 1018,6  | 1039,4  |

(Latência média por requisição, em ms, para os mesmos testes)

| Clientes concorrentes | Single-thread | Thread por requisição | Pool de threads |
|---:|---:|---:|---:|
| 1   | 5,8   | 6,3  | 6,2  |
| 10  | 35,6  | 11,9 | 9,6  |
| 30  | 99,7  | 26,5 | 20,1 |
| 100 | 290,2 | 67,8 | 58,4 |

## Análise

**Com um único cliente**, as três versões são equivalentes: a vazão fica em
torno de 155–175 req/s, praticamente o inverso do atraso simulado por
requisição (3 ms) somado à latência de rede/conexão TCP local. Não há
concorrência a explorar, então o overhead de criar threads (versão 2) ou
delegar ao pool (versão 3) só acrescenta um custo mínimo de agendamento,
o que explica a versão single-thread ser (marginalmente) até um pouco mais
rápida nesse caso.

**Conforme a concorrência aumenta (10, 30 clientes)**, a versão
single-thread satura rapidamente: como ela só aceita a próxima conexão
depois de terminar de atender a anterior, todos os clientes ficam
enfileirados esperando, e a vazão cresce muito pouco (de 173 para ~295
req/s, no máximo), enquanto a latência média explode (de 5,8 ms para quase
100 ms com 30 clientes). Já as versões multi-threaded conseguem atender
várias requisições em paralelo (aproveitando que o atraso simulado não
usa CPU, apenas "dorme"), e a vazão cresce quase 4x a 5x em relação à
versão single-thread nesses mesmos níveis de carga.

**Thread por requisição x pool de threads:** em baixa/média concorrência
(10–30 clientes) o pool de threads é consistentemente mais rápido que a
versão que cria uma thread nova a cada requisição (1005 x 817 req/s com 10
clientes; 1400 x 1101 req/s com 30 clientes), porque threads já existem e
prontas no pool, evitando o custo de criação/destruição de uma thread do
SO a cada conexão.

**Em concorrência muito alta (100 clientes)**, o pool de threads (fixo em
50) começa a enfileirar requisições porque o número de clientes simultâneos
excede o tamanho do pool, e a versão thread-por-requisição, que pode criar
quantas threads forem necessárias, consegue quase alcançar a mesma vazão do
pool (1018 x 1039 req/s). Em cargas ainda maiores que 100, a expectativa
(não medida aqui para não sobrecarregar a máquina de testes) é que a versão
thread-por-requisição comece a perder desempenho por causa do overhead de
criar/destruir um número muito grande de threads e do consumo de memória
de pilha por thread, enquanto o pool de threads continua estável, apenas
enfileirando as requisições excedentes — esse é justamente o motivo pelo
qual pools de threads são preferidos em servidores de produção.

## Conclusão

1. **Single-thread** tem a menor vazão em qualquer cenário com mais de um
   cliente simultâneo e é a única versão em que a latência cresce de forma
   praticamente linear com o número de clientes, pois não há paralelismo
   nenhum no atendimento.
2. **Thread por requisição** já melhora bastante a vazão em relação à
   versão single-thread, mas paga o custo de criar e destruir uma thread do
   SO a cada requisição, o que a torna ligeiramente inferior ao pool em
   baixa/média carga e potencialmente instável (esgotamento de threads /
   memória) em cargas muito altas ou picos de tráfego.
3. **Pool de threads** apresentou a melhor vazão e a menor latência em quase
   todos os cenários testados, por reutilizar um conjunto fixo de threads
   já criadas, evitando o overhead de criação por requisição, e por
   controlar o grau de paralelismo (útil para não sobrecarregar o servidor
   com um número ilimitado de threads).

De forma geral, os resultados confirmam o comportamento esperado pela
teoria vista em aula: modelos multi-threaded escalam muito melhor que o
modelo single-threaded para servidores com operações bloqueantes (como E-S
de arquivo/rede), e o uso de um pool de threads é a estratégia mais
eficiente e mais previsível dentre as opções concorrentes, equilibrando
paralelismo com controle de recursos.
