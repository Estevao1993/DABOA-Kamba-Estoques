# Registo de pendências técnicas — DABOA Kamba Estoques v1.0

**Estado:** decisões operacionais e técnicas de base consolidadas e aprovadas em 10 de dezembro de 2026. Este documento lista apenas trabalho ainda por especificar, implementar, testar ou homologar. Não reabre decisões já aprovadas.

## 1. Decisões já fechadas

As regras aprovadas estão na [Matriz Final de Decisões Operacionais e Técnicas v1.0](decisoes-operacionais-tecnicas-v1.0.md). Incluem: ledger como fonte da verdade; saldos derivados; stock negativo proibido por padrão; saldo inicial por movimento; unidade-base e fator de conversão histórico; movimentos confirmados imutáveis; inventário com ajuste autorizado; transferências em duas fases e stock em trânsito; ocorrências e regularização controlada; FEFO configurável; lotes obrigatórios apenas quando aplicável; perfis e permissões; transações, idempotência, auditoria e backup/restauro integral.

Não voltar a apresentar estes temas como decisões em aberto. Detalhes de implementação devem respeitar a matriz.

## 2. Próximo trabalho obrigatório: especificação física Room v5.0

- Definir entidades, campos, tipos, relações e cardinalidades.
- Definir chaves primárias/estrangeiras, constraints e índices.
- Definir representação decimal exata para quantidades e conversões.
- Definir ledger, projeções de saldo e reconstrução.
- Definir localizações, bucket de trânsito e quarentena.
- Definir transferências, linhas, receções parciais e ocorrências.
- Definir inventário, ajustes, auditoria e idempotência.
- Definir migração v4→v5. Não criar movimento SALDO_INICIAL fictício: a versão 4 não contém histórico para inferir saldos.
- Definir estratégia de backup/restauro para todas as novas entidades.
- Definir testes de migração, integridade, concorrência, idempotência, reversão e reconstrução.

## 3. Pendências de detalhe que não alteram as decisões aprovadas

- Matriz de permissões por ação, incluindo segregação de funções e aprovação independente sempre que possível.
- Campos e estados operacionais finais de ocorrências e investigações.
- Critérios de configuração FEFO e exceções de produto/lote.
- Política de reserva, se vier a existir necessidade concreta no fluxo operacional.
- Formatos, filtros e permissões dos relatórios PDF.
- Fluxos de interface e navegação para os módulos aprovados.
- Política final de proteção, destino e retenção dos backups, respeitando funcionamento offline.
- Testes e aceitação por dispositivo/versão Android.

## 4. Trabalho de qualidade

- Fechar a limpeza de dependências e documentação.
- Executar CI integral na branch de limpeza.
- Medir APK release equivalente antes/depois; não alegar redução sem valores comparáveis.
- Avaliar minificação R8 e shrink de recursos apenas com regras de keep, testes release e comparação de artefactos.
- Verificar comportamento em API 26 e versões Android alvo e em dispositivos físicos.
- Rever acessibilidade, desempenho e recuperação de falhas.

## 5. Fora do âmbito atual

Cloud sync, ERP externo, BI avançado, CSV como módulo independente, preços/moeda como módulo independente e automações não essenciais.

## 6. Regra de estado

“Decidido”, “especificado”, “implementado”, “testado” e “homologado” são estados diferentes. Uma decisão aprovada não prova implementação. Um teste escrito não prova execução. Cada conclusão deve apontar para commit, workflow e resultado verificáveis.


## Convenção de estados documentais

- **Aprovado/decidido:** direção explicitamente aceite pelo proprietário; não prova implementação.
- **Especificado:** contrato ou modelo detalhado e revisto; não prova código.
- **Implementado:** existe código identificável no commit indicado.
- **Testado:** existe execução verificável, com ambiente, versão e resultado.
- **Homologado:** capacidade aceite formalmente após validação funcional.
- **Pendente:** detalhe ainda não fechado ou atividade ainda não executada.

Em caso de conflito, prevalece a Matriz Final de Decisões Operacionais e Técnicas v1.0 para regras já aprovadas. Documentos antigos preservam contexto histórico, mas não reabrem decisões fechadas.
