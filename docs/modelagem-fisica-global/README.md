## Regras de representação decimal exacta em SQLite

- Não usar `Float` nem `Double` para stock.
- Todas as quantidades devem ser armazenadas em `INTEGER` escalado por unidade-base, com factor de escala `1000`.
- Regra de escala: `quantidade_escala = quantidade_base * 1000` apenas quando a quantidade respeita a precisão permitida de `0` a `3` casas decimais.
- Qualquer cálculo de stock deve operar em inteiros e em escala `1000`; a conversão para apresentação final deve acontecer apenas na leitura, nunca na gravação.
- `quantidade_escala` deve ser sempre inteira e exacta, sem arredondamento silencioso.
- Se a operação gerar valor fora da precisão permitida, a operação falha explicitamente e não é gravada.
