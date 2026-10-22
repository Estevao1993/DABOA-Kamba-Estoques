# Preparação da Fase 2 — Cadastro mestre

**Projeto:** NOVO DABOA Kamba Estoques v1.0 (não confundir com o projeto legado).
**Estado:** preparação para revisão e aprovação; não autoriza implementação.
**Branch:** `docs/preparacao-fase-02-cadastro-mestre`.
**Base de referência:** `e61991788a99b76aa3349c0905b7dea3195d6e51` da branch `feat/apk-01-password-change`.
**Dependência:** encerrar a validação da APK 0.1/PIN antes de iniciar implementação operacional. Não alterar `main`, APK, esquema Room ou credenciais nesta preparação.

## 1. Objetivo e limites
Preparar a sequência **categorias → setores → produtos** para cadastro e consulta offline, aproveitando a fundação Android/Compose/Room existente. Cadastro não cria saldo, estoque inicial, entrada, saída, transferência, lote ou inventário. Não implementar preços nem CSV por inferência. Não declarar Fase 1 globalmente concluída: a APK 0.1 é apenas fundação/autenticação, e backup/restauro completo mantém gate próprio.

## 2. Dependências e decisões existentes
- Kotlin/Compose decidido; SQLite/Room já utilizado no âmbito da APK 0.1, sem aprovação automática do esquema operacional completo.
- Unidade-base explícita por produto; inteiros para itens contáveis e até três casas decimais para mensuráveis; sem arredondamento silencioso; conversão somente configurada por produto. Direção funcional aceite, implementação física por aprovar.
- Código interno e código de barras, nome, categoria, unidade, estoque mínimo e observações constam dos requisitos; preços ainda carecem de confirmação.
- A rastreabilidade por lote é configurável por produto, mas a implementação de lotes/validades é de fase posterior.
- Correções de cadastro devem preservar identidade/histórico; alteração de unidade com movimentos exige procedimento controlado, não edição comum.
- Matriz de permissões por ação permanece proposta; não conceder poderes por suposição.

## 3. Fluxos candidatos para aprovação
### 3.1 Categorias
Listar/pesquisar; criar com nome obrigatório e único após normalização definida; editar nome com rastreabilidade; impedir duplicado; desativar sem apagar referências históricas. Definir se categorias podem ser hierárquicas (recomendação para a primeira entrega: não).

### 3.2 Setores
Listar/pesquisar; criar com nome e identificador estável; editar e desativar de modo controlado; não apagar setores referenciados. Confirmar se setor significa local físico de estoque (armazém, bar, cozinha etc.) e se há hierarquia (recomendação inicial: não).

### 3.3 Produtos
Criar e consultar com código interno único, nome, categoria ativa, unidade-base, natureza contável/mensurável, estoque mínimo e observações; código de barras opcional sujeito a regra de unicidade; editar campos permitidos com auditoria; desativar sem perder histórico. Cadastro não atribui quantidade inicial automaticamente. Unidade-base, identificadores e rastreabilidade não podem ser alterados de forma a reinterpretar movimentos antigos.

## 4. Proposta de modelo conceptual — NÃO é esquema Room/SQL
- **Categoria:** ID estável, nome, estado, datas de criação/alteração.
- **Setor:** ID estável, nome, estado, datas de criação/alteração.
- **Produto:** ID estável, código interno, código de barras opcional, nome, referência de categoria, unidade-base, natureza de medida, estoque mínimo, observações, indicador de controlo por lote, estado, datas de criação/alteração.
- **Auditoria de cadastro:** ator, ação, alvo, instante, resultado e campos alterados sem segredos. Definir política de retenção e consulta antes de finalizar.
- Integridade referencial; sem exclusão em cascata que apague referências; migração versionada e não destrutiva da base de autenticação. Tipos de coluna, índices, precisão física, valores padrão e migração exigem revisão específica.

## 5. Estrutura técnica candidata
Reutilizar o módulo `app` e separar `presentation/catalog`, `domain/catalog`, `data/catalog` e casos de uso conforme estrutura efetiva; não duplicar AppDatabase. Ecrãs não escrevem SQL diretamente. Repositórios fazem validação e transações; erros não devem ser mostrados como sucesso. Evolução do Room exige migração explícita e teste de preservação dos utilizadores/PIN/auditoria existentes.

## 6. Critérios de aceitação candidatos
- CAT-01: categoria válida é criada, persiste após reinício e aparece na pesquisa.
- CAT-02: duplicado normalizado é recusado; desativação não apaga referências.
- SET-01: setor válido persiste e duplicados são recusados.
- SET-02: desativação de setor referenciado não elimina histórico.
- PRO-01: produto com identificadores válidos, categoria e unidade-base é criado e persiste offline.
- PRO-02: códigos internos duplicados são recusados; política de código de barras é aplicada.
- PRO-03: produto contável rejeita mínimo fracionário; mensurável respeita até três casas decimais, sem arredondamento silencioso.
- PRO-04: editar nome/observações não altera saldos nem movimentos; alteração sensível é bloqueada até política aprovada.
- PRO-05: cadastro não cria movimentação nem estoque inicial implícito.
- MIG-01: atualização da base preserva administrador, hash/salt, autenticação e auditoria.
- SEC-01: operações exigem sessão e permissões aprovadas; tentativas negadas não alteram dados.
- OFF-01: criação, edição e pesquisa funcionam sem rede.
Cada critério exige teste, ambiente, commit e evidência; esta lista não afirma execução.

## 7. Decisões mínimas a submeter ao proprietário antes do código
1. **Preço/custo na V1.0:** incluir no cadastro agora ou deixar fora da Fase 2? Recomendação: fora até definir fluxo monetário.
2. **Categoria e setor:** estruturas simples sem hierarquia nesta entrega? Recomendação: sim.
3. **Código de barras:** opcional e único quando informado? Recomendação: sim; decidir como tratar códigos partilhados por embalagem.
4. **Desativação:** manter registo e histórico, sem eliminação física de itens referenciados? Recomendação: sim.
5. **Permissões:** quem pode criar, editar e desativar cada cadastro? Não inferir da existência de login.
6. **Correções sensíveis:** política para unidade-base, código interno, categoria, controlo de lote e registos já movimentados.
7. **Modelo físico:** aprovar campos definitivos, normalização/unicidade, representação decimal exata, migração Room não destrutiva e auditoria antes de código.

## 8. Sequência e gates
1. Proprietário revê este documento e resolve decisões mínimas.
2. Coordenador consolida fluxos, maquetes e critérios; submete modelo de dados e migração para aprovação.
3. Só com autorização explícita, criar branch de implementação e executar categorias, depois setores, depois produtos, com commits pequenos.
4. Em cada subetapa: revisão, testes unitários/instrumentados, persistência, migração, offline e validação no dispositivo.
5. Homologação e integração são decisões separadas; não fundir automaticamente com `main`.

## 9. Estado da capacidade anterior no momento da preparação
A execução #39 do GitHub Actions do commit-base estava ainda em curso na última verificação. Os testes instrumentados de autenticação inspecionados ainda continham a política antiga de palavras-passe, incompatível com o PIN de seis dígitos. É obrigatório corrigir e validar isso, além de definir compatibilidade de credenciais anteriores, antes de encerrar a APK 0.1. Esta preparação não altera essa capacidade.
