# Banco de dados — modelo global proposto e estado da APK 0.1

**Estado do modelo global:** proposta documental; arquitetura e esquema global da V1.0 **NÃO APROVADOS**.  
**Estado de implementação parcial:** na branch `feat/fase-02-categorias`, a reconciliação de código regista Room/SQLite v2, migração 1→2 e persistência para autenticação/categorias. Isto não significa que todas as entidades listadas abaixo existam no código.  
**Nome de ficheiro:** não inferir o nome físico a partir desta proposta sem inspeção direta da configuração atual.  
**Âmbito:** as entidades e invariantes seguintes são propostas para o modelo global, não um inventário exaustivo do esquema físico atual.

## Entidades candidatas
- `usuarios`, `papeis` / permissões e sessões (definir política).
- `categorias`, `setores`, `produtos`.
- `lotes` e informações de fabricação/validade por produto.
- `estoques_iniciais` com produto, setor, quantidade, data e responsável.
- `movimentacoes` com tipo, produto, setor, quantidade, instante, motivo, responsável e referência.
- `transferencias` com origem, destino, produto, quantidade e ligação às movimentações.
- `inventarios`, `inventario_itens`.
- `conferencias`, `conferencia_itens`.
- `ajustes` autorizados e rastreáveis.
- `auditoria` com ator, ação, entidade/referência e instante.
- Metadados de versão, configurações e backup conforme desenho final.

## Invariantes
1. Quantidade nunca deve ser interpretada sem produto, unidade e setor; lote quando aplicável.
2. Transferência é uma única operação transacional: subtrai na origem e soma no destino; o total global mantém-se.
3. Movimentações não devem ser apagadas silenciosamente; reversões/correções exigem trilho de auditoria.
4. Conferência/inventário comparam quantidades, não executam ajuste automático.
5. Evitar dupla contagem entre saídas, perdas, extravios e desperdícios.
6. Integridade referencial, validação de quantidades e versionamento de esquema.
7. Operações de backup e restauração devem considerar transações pendentes e integridade.

## Questões a decidir antes de criar tabelas
- UI/ponte nativa e biblioteca de acesso SQLite.
- Tipos e precisão de quantidades e unidades de medida.
- **Preços:** decidir primeiro se pertencem ao âmbito funcional da V1.0; só depois definir tipos e precisão, caso sejam aprovados.
- Saldos por setor e por lote; critérios de FEFO e expiração.
- Política base de saldo negativo já selecionada; alinhar permissões, alerta e regras de cancelamentos/reversões/ajustes ainda pendentes.
- Papéis, autorização e política de recuperação de credenciais.
- Aplicação no modelo do corte temporal, movimentos posteriores, versões submetidas e fecho/reabertura da conferência, conforme a política funcional que vier a ser aprovada.
- Estrutura de índices, migrações e estratégia de backup.

**Não guardar a base de dados operacional no repositório.** O documento não autoriza a criação física do esquema.

## Nota de modelagem pendente — unidades e precisão
A modelagem futura deverá representar quantidade e unidade de forma inequívoca e suportar cálculo decimal exato. A política funcional proposta aceita inteiros para itens contáveis e até três casas decimais para unidades mensuráveis; precisão superior deve ser rejeitada sem arredondamento silencioso. Conversões exigem configuração explícita por produto. **Esta nota não seleciona tipo SQL, tipo de coluna, estratégia de armazenamento, Room, SQLite ou migração.** Essas decisões permanecem para a etapa de arquitetura/modelagem aprovada. Ver [política de unidades e precisão](politica-unidades-e-precisao.md).


## Reconciliação com o código atual — 2026-10-24

**Regra de leitura:** este documento separa (1) a proposta de modelo global, ainda não aprovada; (2) a implementação parcial identificada na branch de categorias; e (3) funcionalidades não confirmadas no código. Qualquer afirmação sobre uma tabela, coluna ou migração física deve ser verificada contra o código da branch relevante.

- **APK 0.1:** existe base Room sobre SQLite chamada `daboa_kamba_estoques.db`; `AppDatabase` está na versão 2, exporta esquema e define migração 1→2 para `stock_categories` e índice único em `name_normalized`. A base declara também entidades de autenticação.
- **Fase 2 — categorias:** `CategoryEntity`, DAO e repositório existem na branch `feat/fase-02-categorias`; há criação, renomeação e desativação lógica com validação e prevenção de nomes normalizados duplicados.
- **Modelo global V1.0:** continua por definir/aprovar. Não inferir que setores, produtos, movimentos, lotes, inventário ou conferência estejam implementados.
- **Testes:** ficheiros versionados não provam execução bem-sucedida. É necessária evidência verificável de execução.
- Não incluir bases operacionais reais no repositório.

Este documento deve ser lido como **proposta para o modelo global V1.0, com persistência parcial já implementada na APK 0.1/Fase 2**. As entidades futuras permanecem conceptuais. Esta reconciliação não aprova arquitetura global nem autoriza novas implementações.

