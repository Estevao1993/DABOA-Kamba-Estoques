# Pacote para aprovação da arquitetura — DABOA Kamba Estoques v1.0

**Estado do registo original (19 de outubro de 2026):** preparado para revisão do proprietário — **NÃO APROVADO À DATA**.  
**Atualização de estado:** a arquitetura-base foi aprovada pelo proprietário em 2026-10-25; ver secção 9, que prevalece sobre os estados históricos deste pacote.  
**Âmbito:** registar a arquitetura-base e distinguir a aprovação tecnológica dos gates do modelo físico e das capacidades dependentes.  
**Limite:** a aprovação da base não fecha o esquema físico, não aprova automaticamente todos os contratos funcionais e não autoriza implementação.

## 1. Decisões já registadas

- Aplicação Android nativa.
- Kotlin e Jetpack Compose como linguagem e interface escolhidas.
- Funcionamento essencial offline como requisito central.
- Transferências atómicas; movimentos rastreáveis; contagem física separada da regularização.
- Política diferenciada de saldo negativo: saídas e ocorrências reais de perda, extravio ou desperdício podem produzir saldo negativo com alerta e rastreabilidade; transferências normais exigem saldo suficiente.
- Direções gerais aceites para unidades/precisão, rastreio configurável de lotes, FEFO como sugestão, bloqueio padrão de saída normal de lote vencido, conferência por corte temporal e delta, correções auditáveis e menor privilégio.
- Backup/restauro local/offline e PDF/gráficos básicos fazem parte da direção funcional; detalhes do contrato permanecem por fechar.

Estas direções não equivalem à aprovação de todos os contratos, tabelas, código ou testes.

## 2. Estado da APK experimental 0.1

O registo específico da APK 0.1 documenta SQLite com Room e autenticação local para essa fundação experimental. A implementação observada na branch `feat/apk-01-auth-implementation` inclui estrutura Android, Compose, Room e os fluxos de configuração inicial e login.

Isto **não aprova automaticamente** SQLite com Room como decisão final para todos os módulos da V1.0. A APK permanece experimental; categorias, setores, produtos, movimentos, lotes/validades, inventário, conferência, relatórios e backup/restauro completo não devem ser declarados implementados sem evidência específica.

## 3. Proposta arquitetural para revisão

A proposta separa responsabilidades em:

1. **Apresentação:** Compose, estado dos ecrãs e navegação; sem SQL nem cálculo direto do estoque.
2. **Aplicação:** casos de uso e coordenação das operações.
3. **Domínio:** regras de estoque, validações, permissões e invariantes.
4. **Dados:** repositórios e persistência local, com transações para operações atómicas.

A proposta de camadas é coerente com a complexidade prevista, mas precisa de aprovação explícita. Room, Coroutines, StateFlow, Navigation Compose, migrações e parâmetros finais de SDK devem ser distinguidos da decisão já tomada de Kotlin/Compose.

## 4. Invariantes que a arquitetura deve preservar

- As funções essenciais operam sem internet.
- O saldo esperado deriva de movimentos válidos e registados.
- Transferência debita e credita na mesma transação.
- Inventário e conferência não ajustam automaticamente o saldo.
- A regularização usa o delta validado sobre o saldo corrente, nunca substitui o saldo por uma contagem antiga.
- Se a ordem temporal necessária à conferência não for fiável, a regularização automática é bloqueada e encaminhada para revisão.
- A autorização é verificada no ponto de confirmação da operação protegida.
- Ajustes, correções e reversões preservam auditoria e não apagam silenciosamente o histórico.
- A leitura de código apenas preenche uma captura pendente; não confirma movimento sozinha.
- Erros de persistência ou validação não podem ser apresentados como operações concluídas.

## 5. Decisões pendentes e tratamento seguro

| Área | Pendente | Tratamento até decisão |
|---|---|---|
| Persistência global V1.0 | Confirmar SQLite/Room como decisão arquitetural final | Não desenhar o esquema físico global |
| Permissões | Matriz por ação; submissão, revisão, aprovação, encerramento e reabertura | Menor privilégio; sem poderes críticos implícitos |
| Autoaprovação | Condições, limites e segunda aprovação baseada no risco | Não ativar autoaprovação por omissão |
| Lotes/validade | Produtos obrigados a lote, prazos e exceções autorizadas | Não inventar lista nem prazos |
| Ajustes/reversões | Movimentos dependentes, reversões parciais e autoridade para fechar investigação | Sem cascatas automáticas; revisão dos casos dependentes |
| Relógio offline | Deteção de saltos e ordenação | Se a sequência não for fiável, bloquear regularização automática |
| Backup/restauro | Formato, versão, destino, proteção, retenção, permissões e recuperação | Não implementar até contrato aprovado |
| Relatórios | Campos, filtros, permissões e destino | PDF/gráficos básicos no âmbito preliminar; CSV fora até confirmação |
| Leitura de códigos | Equipamentos prioritários e comportamento de captura | Priorizar leitor físico compatível; câmara opcional |
| Compatibilidade/testes | Dispositivos, ambientes e critérios de aceitação | Não alegar compatibilidade ou testes sem evidência |

Uma pendência pode ser adiada apenas se a capacidade dependente ficar explicitamente fora da modelagem detalhada e da implementação até à decisão.

## 6. Documentos de referência

- `docs/arquitetura-tecnica.md` — responsabilidades, matriz tecnológica, invariantes e recomendações.
- `docs/decisoes-pendentes.md` — decisões e perguntas em aberto.
- `docs/requisitos.md` — âmbito funcional preliminar.
- `docs/fluxos-e-criterios-propostos.md` — fluxos e critérios sujeitos a revisão.
- `docs/modulos.md` — capacidades previstas; não prova de implementação.
- `docs/banco-dados.md` — proposta conceptual, não esquema físico aprovado.
- `docs/roadmap.md` — sequência e gates de desenvolvimento.
- `docs/modelo-minimo-dados-apk-01.md` — modelo conceptual restrito à fundação experimental, distinguindo inspeção histórica e estrutura Android atual.

## 7. Critérios históricos para revisão do pacote completo

**Nota de estado:** esta checklist foi redigida antes da decisão de 2026-10-25. O item de tecnologia-base foi atualizado abaixo; os restantes itens são critérios de revisão dos detalhes e contratos aplicáveis, não uma indicação de que a aprovação já concedida à arquitetura-base foi anulada.

- [x] Kotlin e Jetpack Compose estão corretamente registados como decisões.
- [x] A decisão sobre SQLite/Room como tecnologia-base da V1.0 está explícita e separada da aprovação limitada à APK 0.1 (decisão do proprietário em 2026-10-25).
- [ ] A arquitetura interna e as bibliotecas essenciais foram revistas e aprovadas ou claramente adiadas.
- [ ] Os invariantes de estoque, transferências, conferência e auditoria não apresentam contradições.
- [ ] As pendências por capacidade estão identificadas e bloqueiam a modelagem/implementação dependente.
- [ ] Requisitos, fluxos, políticas, permissões, arquitetura e roadmap estão coerentes.
- [ ] O proprietário reviu o pacote e decidiu expressamente.

## 8. Limites e próxima etapa

**Estado histórico em 19 de outubro de 2026: NÃO APROVADO.** A aprovação posterior da arquitetura-base, em 2026-10-25, está registada na secção 9 e prevalece quanto à base tecnológica. Os restantes gates continuam sujeitos aos limites aí descritos.

A arquitetura-base já foi aprovada. A próxima etapa é preparar a modelagem documental do esquema físico quando os contratos das capacidades dependentes estiverem suficientemente definidos e revistos. Essa etapa não cria automaticamente uma base física. A implementação continuará a exigir autorização própria, revisão, testes e evidências.

Esta revisão não alterou código Kotlin, entidades Room, Gradle, workflows ou APK.


## 9. Reconciliação de estado — aprovação da arquitetura-base (2026-10-26)

Em 2026-10-25, o proprietário aprovou a **arquitetura-base**. Por isso, o cabeçalho e as declarações anteriores de “NÃO APROVADO” devem ser interpretados como estado deste pacote em 19 de outubro de 2026, anterior à decisão posterior, e não como negação da aprovação da base.

Esta atualização não declara aprovado retroativamente cada detalhe listado nas secções anteriores. A base tecnológica Android nativo/Kotlin/Jetpack Compose com persistência local SQLite/Room está adotada. O modelo físico de dados e os detalhes de entidades, tipos, constraints, índices, migrações e operações transacionais continuam a exigir modelagem/revisão próprias; os contratos de capacidades que permanecem pendentes não ficam implicitamente decididos. O fecho documental A–D é referido em [decisoes-operacionais-fecho-a-d.md](decisoes-operacionais-fecho-a-d.md). Nenhuma implementação ou homologação decorre desta reconciliação.


## 10. Reconciliação do pacote e estado actual — 2026-11-01

A aprovação da arquitectura-base de 2026-10-25 e o fecho conceptual A–D de 2026-10-26 são decisões posteriores e prevalecem sobre checklists e estados históricos das secções 1–8. O modelo lógico de unidades/apresentações/conversões foi consolidado e integrado na `main` em 2026-11-01.

**Fechado:** base Android nativa/Kotlin/Jetpack Compose/SQLite/Room; invariantes conceptuais A–D; direcção geral para unidades/conversões, saldo negativo, compensação auditável, conferência por corte/delta, rastreio configurável de lotes/FEFO e backup/restauro local/offline.

**Ainda não fechado:** esquema físico Room/SQLite; matriz operacional detalhada e autoridade de conferências; produtos obrigados a lote/prazos/excepções; relógio offline; reversões com dependências; correcção de produtos; contrato completo de backup/restauro; filtros/permissões de relatórios; critérios finais, testes e homologação.

O próximo gate é a modelagem/revisão do esquema físico global com rastreabilidade de requisito, entidade, relação, constraint, transacção e teste. A aprovação deste pacote-base não autoriza alterações ao código, migrações, APK ou release. Os itens históricos não assinalados nas checklists devem ser interpretados segundo este estado actual, não como anulação da aprovação já concedida à base.


## 11. Fecho operacional E–M e gate do esquema físico — 2026-11-01

Por delegação expressa do Product Owner, o Coordenador Técnico Principal consolidou a baseline operacional E–M em [decisoes-operacionais-fecho-e-m.md](decisoes-operacionais-fecho-e-m.md). Os contratos cobrem lotes/validade/FEFO, conferência e corte, reversões dependentes, ordenação offline, correcção de produtos, backup/restauro, relatórios, precisão e rastreabilidade/testes. Os limites e capacidades bloqueadas estão discriminados no próprio registo; não devem ser inferidos nem activados.

**Estado actual:** arquitectura-base e modelo conceptual A–D fechados nos respectivos limites; baseline operacional E–M fechada documentalmente; esquema físico Room/SQLite ainda **NÃO APROVADO**. Não houve alteração de entidades Room, migrações, código, execução de testes, build, APK ou homologação.

**Próximo trabalho do Coordenador:** produzir o esquema físico candidato e a matriz requisito→entidade→relação/constraint→transacção→teste; reconciliar com o código e as branches existentes; realizar uma revisão integrada única; apresentar o modelo para aprovação formal própria. A autorização de coordenação não equivale à aprovação formal do esquema físico nem autoriza merge ou release.