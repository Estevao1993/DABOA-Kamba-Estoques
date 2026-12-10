# Matriz Final de Decisões Operacionais e Técnicas — v1.0

**Estado:** aprovada explicitamente pelo proprietário em 10 de dezembro de 2026.  
**Âmbito:** regras operacionais e princípios técnicos do núcleo de stock.  
**Limite:** aprovação documental; não significa que o modelo físico Room, migrações, código, testes ou homologação estejam concluídos.

## 1. Princípios do núcleo de stock

1. O histórico de movimentações confirmadas é a fonte oficial da verdade. Saldos são projeções/cache derivados e reconstruíveis; produto não armazena saldo.
2. A identidade do stock é Produto + Localização + Lote, quando aplicável.
3. Cada produto tem uma unidade-base. Conversões são determinísticas; o fator efetivamente usado e o respetivo snapshot histórico ficam registados em cada movimento.
4. Movimentos confirmados são imutáveis. Correções ocorrem por reversões/eventos compensatórios rastreáveis.
5. Stock negativo é proibido por padrão.
6. O saldo inicial é registado por movimento do tipo SALDO_INICIAL.
7. Inventário segue contagem → divergência → revisão → aprovação → ajuste. Contagem nunca altera stock automaticamente.
8. Ajustes exigem autorização, motivo e auditoria.
9. Transferências seguem duas fases: confirmação da expedição na origem retira a quantidade do disponível e cria stock em trânsito; confirmação da receção adiciona ao disponível do destino.
10. Stock em trânsito não é disponível na origem nem no destino. Quarentena também não é disponível.
11. Receções parciais são permitidas. Faltas, excessos, danos, produto/lote/validade divergentes e receções incompletas criam ocorrências rastreáveis.
12. Divergência não significa perda automaticamente. Quantidade não reconciliada mantém-se identificada em trânsito/sob investigação até regularização autorizada.
13. Produtos danificados recebidos ficam em quarentena. Lotes acompanham transferências.
14. FEFO é configurável por produto. Lotes são obrigatórios apenas para produtos sujeitos a controlo de lote/validade.
15. Perfis funcionais: Administrador, Gerente, Operador e Auditor, com matriz de permissões por ação.

## 2. Decisões técnicas aprovadas

- Plataforma: Android nativo, Kotlin, Jetpack Compose, Room sobre SQLite; funcionamento offline-first.
- Separação entre apresentação, aplicação, domínio e dados.
- Quantidades críticas usam representação decimal exata; não usar Float/Double para cálculos de stock.
- Conversões usam numerador/denominador ou representação decimal exata, regra de arredondamento explícita e fator gravado no movimento.
- Operações críticas usam transações Room/SQLite; validações ocorrem dentro da transação.
- Concorrência deve impedir operações parciais e saldos obsoletos; idempotência é aplicada por operação/fase.
- A mesma chave de idempotência com os mesmos dados devolve o resultado anterior; com dados diferentes é conflito.
- Auditoria é gravada na mesma transação das operações críticas.
- Projeções agregadas e por lote são derivadas e reconstruíveis a partir do ledger.
- Backup/restauro inclui todas as entidades e metadados necessários, com validação, versionamento e testes; projeções devem ser reconstruídas ou validadas.
- Preservar a fundação atual de autenticação, cadastros e persistência; não reescrever sem necessidade.

## 3. Entidades e responsabilidades de domínio

- Localização é entidade independente de Setor, com hierarquia opcional.
- Trânsito é bucket contabilístico independente, não uma localização normal.
- Disponível = stock físico elegível − reservado; trânsito e quarentena ficam fora do disponível.
- Transferências suportam vários produtos/lotes e várias receções parciais.
- Ocorrências obrigatórias cobrem faltas, excessos, produto/lote/validade diferentes, danos e receções incompletas.
- Cancelamento depende do estado: após expedição não existe cancelamento simples; usar reversão compensatória e regularização controlada.
- Perfis não substituem permissões específicas. A validação de autorização ocorre no serviço/repositório, não apenas na interface.
- Aprovação independente é exigida sempre que possível, conforme a matriz de permissões.

## 4. Fora do âmbito desta fase

Sincronização cloud, ERP externo, BI avançado, CSV como módulo de exportação, preços/moeda como módulo independente e automações não essenciais. Não introduzir estas capacidades durante a limpeza.

## 5. Funcionalidades de produto preservadas no âmbito

Autenticação e gestão de utilizadores; dashboard; categorias, setores, localizações e produtos; stock inicial, entradas, saídas e transferências; lotes e validade; inventário e regularizações; consultas e pesquisa; leitura de código de barras; relatórios exportáveis em PDF, preferencialmente offline; auditoria; backup/restauro local; configurações.

A conferência diária é uma capacidade integrada no fluxo de Inventário, não um módulo autónomo concorrente. Mantêm-se corte temporal, esperado, físico, diferença, revisão, histórico e encaminhamento de divergências.

## 6. Próximo gate técnico

Preparar a **Especificação Física do Modelo Room v5.0**, incluindo entidades, campos, relações, chaves estrangeiras, constraints, índices, migração v4→v5, cobertura do backup/restauro e plano de testes. A migração não pode inventar saldo inicial: o esquema v4 não contém histórico de movimentos que permita reconstruí-lo.

**Regra de governação:** não declarar capacidade implementada, testada ou homologada apenas por existir nesta matriz.