# 13. Relatório de revisão integrada — modelo físico candidato

**Data:** 2026-11-02  
**Branch:** `docs/modelagem-fisica-global-2026-11-01`  
**Âmbito:** revisão documental integrada dos documentos 01–12  
**Estado:** revisão documental concluída com pendências técnicas explícitas — modelo físico global **NÃO APROVADO**  
**Baseline de código observada:** `feat/fase-02-categorias@6b3e09e93baae00dad7c509f338121ff754ac1dc` (Room v4)

## 13.1 Resultado executivo

A revisão integrada encontrou e corrigiu inconsistências entre dicionário, constraints, fluxos e plano de testes. O modelo candidato foi consolidado no documento 12. A estrutura documental está suficientemente coerente para passar a uma revisão final de arquitectura, mas ainda não pode ser declarada aprovada nem convertida em implementação Room sem fechar os gates indicados neste relatório.

Não foram alterados ficheiros Kotlin, schemas Room executáveis ou workflows. Não foi feito merge, PR, build, APK ou release nesta ronda.

## 13.2 Correcções efectuadas nesta revisão

1. **Aprovações operacionais:** o ERD e a auditoria referenciavam `aprovacoes_operacao`, mas o dicionário não tinha uma definição física única e coerente. Foi consolidada uma única entidade, com actor solicitante/aprovador distintos, escopo, payload/hash/versionamento, ciclo de vida, correlação, imutabilidade e atomicidade.
2. **Separação de funções em ajustes:** removida a afirmação obsoleta de que a política continuava por decidir. Ajustes críticos seguem PO-05 e a aprovação independente.
3. **Abertura inicial:** corrigidas referências antigas que admitiam `localizacao_id` NULL em itens de abertura. PO-03 exige localização para toda quantidade positiva; quantidade zero não cria linha contabilística.
4. **Unicidade NULL-safe:** corrigido o texto que dizia que `localizacao_id` podia ser NULL em `estoque_inicial_item`. Só `lote_id` é anulável nessa identidade; localização é obrigatória.
5. **Plano de testes:** removido o teste que mantinha a decisão de localização em aberto e especificado o uso de `MigrationTestHelper` com schemas exportados reais, partindo do Room v4.
6. **Estado da fase:** actualizado o gate documental para reconhecer que o candidato já existe no documento 12 e que o trabalho actual é a revisão integrada, não a produção inicial do candidato.
7. **Transferências:** especificada a máquina de estados documental para divergência, recontagem integral, devolução/rejeição e reversão pós-recepção, com custódia preservada e sem recepção parcial (DEC-FIS-TRANSIT-04).
8. **Pendências:** actualizada a matriz consolidada para separar decisões PO-01 a PO-13 já fechadas de pendências de engenharia que ainda bloqueiam implementação.

## 13.3 Verificações estáticas documentais

Foram relidos os documentos 01–12 e executadas verificações automáticas simples sobre o dicionário. O documento 01 foi actualizado para identificar as secções iniciais como retrato histórico da main e remeter para as decisões PO-01 a PO-13 e para o estado candidato vigente:

- 34 entidades físicas/conceptuais identificadas no dicionário.
- Nenhum nome de tabela referenciado por FK ficou sem entidade correspondente.
- Nenhuma entidade duplicada no inventário de headings.
- Uma única definição física de `aprovacoes_operacao`.
- Nenhuma PK/FK de identidade declarada como INTEGER no padrão de campos inspeccionado; identidades de domínio são TEXT UUID.
- As referências de abertura inicial estão alinhadas com localização obrigatória e vínculo 1:1 ao livro.
- O plano de testes contém MigrationTestHelper e testes para aprovação, auditoria, abertura, backup e transferência.

**Limite destas verificações:** são verificações estáticas de documentação e consistência nominal. Não provam que todas as FKs compostas tenham uma chave candidata válida, que todos os triggers estejam correctamente implementados, nem que o SQL seja aceite pelo SQLite/Room. Isso exige DDL executável e testes reais.

## 13.4 Baseline técnica e migração

A baseline de referência continua a ser Room v4 na branch de categorias. As branches de categorias e produtos têm histórico divergente; a branch de sectores permanece numa versão anterior. A selecção de categorias como baseline de leitura não constitui autorização de merge nem elimina as outras branches.

O plano 4→5→6→7 é candidato. Os números finais, schemas exportados e migrações só podem ser fixados depois da aprovação formal do modelo. A migração deve preservar IDs e dados existentes, sem inventar stock, movimentos ou histórico que Room v4 não possui.

## 13.5 Pendências que continuam a bloquear implementação

1. **Transferências:** a máquina de estados documental está definida em DEC-FIS-TRANSIT-04 e detalhada nos documentos 03–09; falta implementar e testar divergência, recontagem, devolução e reversão atómica, preservando a custódia no trânsito.
2. **Backup/restauro:** política criptográfica aprovada em DEC-FIS-BACKUP-01; investigação inicial de APIs, envelope e perfil candidato registada em `14-validacao-tecnica-criptografia-backup.md`; antes da implementação, concluir benchmark em hardware API 26+, codificação Unicode, bytes canónicos/AAD/vectores, limites/streaming e testes Keystore.
3. **Parâmetros de risco:** definir valores/limites operacionais para automações de segunda aprovação e alertas. Até configuração, automações dependentes ficam desactivadas.
4. **Reconciliação Git:** comparar e resolver diferenças funcionais/documentais remanescentes entre categorias e produtos; avaliar a branch de sectores como histórico. Nenhuma integração automática.
5. **Implementação e prova:** após aprovação do modelo, produzir DDL/Room, entidades, DAOs, triggers, índices, migrações e testes instrumentados. Executar MigrationTestHelper, integridade, concorrência, movimentos, inventário, permissões, auditoria e backup/restauro.
6. **Revisão final de arquitectura:** verificar em conjunto todas as chaves compostas, ciclos de FK, transições de estado, idempotência, atomicidade e correspondência entre entidades, fluxos e testes antes de submeter a aprovação.

## 13.6 Decisão de coordenação

- **Fechado:** auditoria documental integrada desta ronda e correcções acima.
- **Candidato produzido:** documento 12.
- **Não fechado:** implementação Room global, migrações reais, testes instrumentados, reconciliação/integração das branches e gates técnicos da secção 13.5.
- **Estado de aprovação:** o modelo físico global permanece **NÃO APROVADO**. A aprovação formal da arquitectura/modelo continua reservada ao Product Owner.
- **Regra de segurança:** não iniciar implementação física global nem fazer merge enquanto os gates de arquitectura e integração não estiverem resolvidos e aprovados.

