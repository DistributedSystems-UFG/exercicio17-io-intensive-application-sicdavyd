#!/bin/bash
# Gera o arquivo dados.txt que o serviço vai ler.
# Cada linha: id;nome;valor
OUT="$(dirname "$0")/dados.txt"
N=${1:-50000}
: > "$OUT"
for ((i=1; i<=N; i++)); do
  echo "$i;produto-$i;$((RANDOM % 100000))" >> "$OUT"
done
echo "Gerado $OUT com $N linhas"
