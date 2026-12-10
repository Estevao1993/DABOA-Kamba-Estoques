# Pacote de revisão e aprovação da arquitetura — DABOA Kamba Estoques v1.0\n\n> **Estado atualizado em 10-12-2026:** a arquitetura-base foi aprovada em 25-10-2026 e a Matriz Final de Decisões Operacionais e Técnicas v1.0 foi aprovada em 10-12-2026. As secções abaixo preservam o histórico da revisão anterior; qualquer referência a decisões ainda pendentes deve ser lida à luz da matriz atual, que prevalece. O próximo gate é a especificação física Room v5.0, não uma nova ronda para reabrir decisões já aprovadas.

**Estado:** arquitetura-base aprovada explicitamente pelo proprietário em 2026-10-25; detalhes operacionais específicos continuam pendentes.  
**Origem histórica:** consolidação documental iniciada na branch `docs/consolidacao-regras-criticas-2026-10-14`, a partir de `docs/reconciliacao-identidade-e-sequencia`; o estado de implementação foi atualizado pela adenda de 2026-10-24.  
**Finalidade:** permitir uma decisão explícita sobre a arquitetura antes de iniciar o modelo de dados documental.  
**Limite:** este pacote não autoriza código, base física, telas finais, testes executados, APK ou homologação.

## Estado da implementação atual

Na branch `feat/fase-02-categorias`, o código contém uma fundação Android/Kotlin com Jetpack Compose, autenticação local e persistência Room/SQLite. `AppDatabase` está na versão 3 e declara `MIGRATION_1_2` e `MIGRATION_2_3`, bem como entidades para autenticação, categorias e setores.

Esta implementação parcial descreve o estado do código; não constitui aprovação da arquitetura global da V1.0.

**Estado da arquitetura-base: APROVADA pelo proprietário em 2026-10-25.** Esta aprovação não fecha decisões operacionais específicas nem declara módulos futuros implementados ou homologados.

## 1. Decisões e direções registadas

| Tema | Estado documental | Limite que deve ser preservado |
|---|---|---|
| Produto | Aplicação Android nativa; Kotlin e Jetpack Compose registados como escolhidos | Não é PWA nem WebView como interface principal. A existência do documento não prova aplicação funcional. |
| Operação | Offline-first, dados operacionais locais, sem dependência obrigatória de internet, servidor ou nuvem | A base técnica SQLite local com Room foi aprovada pelo proprietário em 2026-10-25; o esquema global continua sujeito à modelagem. |
| Integridade do estoque | Movimentos rastreáveis; transferência atómica entre origem e destino; conferência não ajusta saldo automaticamente | São invariantes-alvo do produto; a implementação integral e os testes destas regras não estão comprovados neste pacote. A implementação parcial da APK 0.1/Fase 2 não deve ser confundida com estes módulos operacionais. |
| Unidades | Unidade-base explícita; inteiros para artigos contáveis; até três casas decimais para mensuráveis; sem arredondamento silencioso | Necessidades reais de precisão superior e conversões específicas continuam por confirmar. |
| Lotes e validade | Rastreio configurável por produto; FEFO como sugestão; bloqueio padrão de saída/venda normal de lote vencido; alerta configurável | Produtos obrigados a lote, prazos, validade desconhecida e exceções continuam pendentes. |
| Conferência diária | Corte temporal explícito; histórico esperado preservado; ajuste separado por delta, revalidado contra saldo corrente; possibilidade de **Encerrada com pendências** aceite documentalmente | A direção de ciclo de vida/encerramento está registada, mas a arquitetura global não está aprovada. Permanecem por definir matriz final de permissões, escopo por setor/produto/lote, condições de segunda aprovação, reabertura detalhada e tratamento temporal offline. |
| Saldo negativo | Política base diferenciada registada: ocorrências reais podem produzir saldo negativo com rastreabilidade/alerta; transferência normal exige saldo suficiente | Experiência final do alerta, permissões e critérios de aceitação ainda por fechar. |
| Cancelamento e reversão | Antes da confirmação, cancelar; após persistência, evento compensatório auditável; reversão parcial desativada por omissão; operações relacionadas atómicas | Permissões, movimentos dependentes e exceções ainda precisam de regra aprovada. |
| Perfis | Menor privilégio; cargo de administrador não concede automaticamente permissões críticas; autoaprovação não presumida | Matriz final de permissões e recuperação de acesso continuam pendentes. |
| Relatórios | PDF e gráficos básicos no âmbito preliminar; preços/moeda e CSV adiados | Campos, filtros, permissões de exportação e destino ainda por definir. |
| Backup/restauro | Local e offline, utilizador autorizado, validação de integridade/compatibilidade e sem restauro parcial | Formato, versão, destino, proteção/cifragem, retenção e recuperação ainda pendentes. |
| Scanner | Leitor físico como caminho inicial; câmara opcional/futura; leitura não confirma movimentos | Equipamento-alvo e testes reais ainda por definir. |
| Distribuição | APK direto previsto; minSdk 26 e targetSdk 36 são referências provisórias | Compatibilidade e SDK devem ser validados com dependências, build e dispositivos reais. |

## 2. Recomendações técnicas para decisão explícita

O proprietário confirmou explicitamente a arquitetura-base em 2026-10-25. Para o desenho técnico de referência, ficam aceites Kotlin + Jetpack Compose, Android nativo offline-first, SQLite local com Room, separação por camadas e operações críticas transacionais. As decisões operacionais específicas listadas abaixo permanecem pendentes e devem ser resolvidas antes dos módulos que delas dependem.

1. **Persistência:** SQLite local com Room como camada Android de acesso à base.
2. **Separação interna:** apresentação, aplicação/casos de uso, domínio e dados; a interface não calcula saldos nem executa SQL.
3. **Estado e concorrência:** Coroutines e StateFlow onde adequados, com operações críticas coordenadas na camada de aplicação/domínio.
4. **Navegação:** Navigation Compose, sujeito à revisão final das dependências.
5. **Consistência:** transferências e reversões que envolvam vários registos executadas atomicamente; movimentos e auditoria não apagados silenciosamente.
6. **Leitura:** avaliar primeiro leitor físico que introduza o código como entrada de teclado; não confirmar operações apenas por leitura.
7. **Entrega incremental:** testes unitários, integração, persistência, concorrência, permissões, acessibilidade e aceitação antes de qualquer declaração de homologação.

## 3. Decisões operacionais que continuam abertas

As direções gerais foram aceites como base de trabalho, mas estas decisões específicas não devem ser inventadas:

- **Permissões:** matriz final por ação; quem regista, submete, revê, aprova ajustes, encerra/reabre conferências, reverte movimentos, exporta relatórios e restaura cópias.
- **Conferência:** a possibilidade de encerrar como **Encerrada com pendências** já foi aceite documentalmente. Continuam por fechar as permissões por ação, escopo, condições de segunda aprovação, detalhes de reabertura e tratamento temporal offline. A arquitetura global permanece não aprovada.
- **Lotes/vencidos:** produtos com lote obrigatório, antecedência dos alertas, tratamento de validade desconhecida e eventuais exceções legais/operacionais.
- **Reversões:** procedimento para movimentos posteriores dependentes e autoridade para fechar a investigação.
- **Granularidade:** quando contar por produto, setor e lote.
- **Unidades:** exceções reais que exijam precisão superior a três casas decimais e conversões permitidas por produto.
- **Relatórios:** conteúdo, filtros, permissões de consulta/exportação e destino.
- **Backup/restauro:** formato/versionamento, destino, proteção/cifragem, gestão de palavra-passe, retenção e recuperação segura após falha.
- **Dispositivos e compatibilidade:** leitor físico disponível, aparelhos Android-alvo e confirmação dos SDKs.

Quando uma pendência não bloquear a arquitetura inteira, pode ser adiada **somente se a capacidade dependente ficar explicitamente fora da implementação até à sua decisão**. Nenhum detalhe operacional pendente será convertido em comportamento definitivo por omissão.

## 4. Âmbito funcional preliminar da V1.0

O produto visa autenticação local, dashboard, cadastro mestre, estoque inicial, entradas, saídas, transferências, perdas/extravios/desperdícios, lotes/validades/alertas, inventário, conferência diária, consultas/scanner, auditoria, PDF, gráficos básicos e backup/restauro local.

Esta lista é um âmbito documental preliminar, não prova de implementação. CSV e preços/moeda ficam adiados. A ordem final do menu e a apresentação visual serão revistas em fluxos e maquetes antes de telas finais.

## 5. Sequência obrigatória depois da revisão

1. Rever este pacote com as fontes relacionadas: arquitetura técnica, decisões pendentes, requisitos, módulos, fluxos e políticas.
2. Registar as correções e obter **aprovação explícita do proprietário** para a arquitetura e para os fluxos funcionais pertinentes.
3. Só depois iniciar o modelo de dados documental; ainda sem criar base física.
4. Rever e aprovar o modelo de dados.
5. Definir estrutura de pastas e contratos técnicos.
6. Obter autorização própria para iniciar implementação gradual.
7. Implementar incrementalmente, com testes e evidências verificáveis.

## 6. Registo da decisão do proprietário

Preencher apenas após revisão explícita:

- [ ] **Aprovar** a arquitetura e o âmbito descritos neste pacote.
- [ ] **Aprovar com alterações** — listar as alterações antes de avançar.
- [ ] **Não aprovar ainda** — indicar os pontos que precisam de revisão.

**Observações/alterações do proprietário:** _A preencher._

**Importante:** mesmo a aprovação deste pacote não autoriza automaticamente código, base física, testes executados, APK ou homologação. O próximo gate autorizado seria o modelo de dados documental, sujeito às pendências e limites acima.

## 7. Diretiva de execução incremental — aprovação do proprietário em 15/10/2026

O proprietário aprovou a metodologia híbrida: prioridade à execução incremental, preservando o rigor documental anterior (referência de trabalho: 70% nova metodologia / 30% rigor anterior; não é métrica de medição). Esta decisão aprova o **modo de trabalho**, não aprova por inferência a arquitetura técnica nem autoriza implementação.

- Não reiniciar o projeto: consultar documentação, decisões posteriores e histórico pertinente antes de propor alterações; não repetir auditorias gerais sem bloqueio concreto.
- Proprietário decide regras de negócio, aprovações e aceitação; GPT coordena arquitetura, especificação e revisão; GitHub Copilot implementa somente capacidade expressamente autorizada, sem decidir políticas ou permissões.
- Trabalhar numa capacidade de cada vez: verificar dependências, produzir plano técnico e critérios verificáveis, obter autorização, implementar em branch própria, rever evidências e submeter à decisão do proprietário.
- Rastreabilidade e auditoria acompanham operações relevantes desde o início; estratégia de backup/restauro é considerada na fundação, ainda que a capacidade completa seja implementada depois.
- Ordem indicativa: fundação técnica, utilizadores/autenticação local, produtos, setores, movimentações, saldos e transferências atómicas; módulos posteriores sujeitos às respetivas decisões.
- Encerrar apenas bloqueios documentais reais. Preservar gates: aprovação técnica explícita da arquitetura, modelo de dados documental, estrutura de pastas/contratos e autorização separada para código/base física/testes/APK/homologação.

**Estado deste registo:** diretiva de trabalho aprovada; pacote de arquitetura permanece por decisão explícita própria. Nenhum teste ou implementação é declarado por este registo.


## Adenda de reconciliação de implementação — 2026-10-25

Este pacote foi preparado originalmente antes da implementação e contém frases históricas sobre inexistência de código/base. Essas frases não descrevem a árvore atual da branch `feat/fase-02-categorias`.

O código confirma fundação Android Kotlin/Compose e autenticação local na APK 0.1, Room/SQLite com `AppDatabase` versão 3 e migrações 1→2 e 2→3, além de entidades, DAOs e repositórios para categorias e setores. Os testes instrumentados de setores incluem um teste de migração v2→v3 que verifica a preservação de uma categoria existente e a criação da tabela e do índice de setores.

O workflow `Android foundation build`, execução `40167270907`, terminou com conclusão `success`; isto não deve ser usado para afirmar que todos os artefactos foram disponibilizados.

Esta evidência não substitui a aprovação explícita deste pacote: a **arquitetura global continua NÃO APROVADA**. A implementação parcial não aprova o modelo global, produtos/movimentos, permissões finais, backup/restauro, novos módulos, testes adicionais ou homologação.

