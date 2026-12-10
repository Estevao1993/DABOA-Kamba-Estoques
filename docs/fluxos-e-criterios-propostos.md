# Propostas de fluxos funcionais e critérios de aceitação — DABOA Kamba Estoques v1.0

> **Aviso de precedência (10-12-2026):** documento de propostas e critérios históricos. Decisões aprovadas constam em `decisoes-operacionais-tecnicas-v1.0.md` e prevalecem sobre qualquer formulação contraditória aqui. A conferência diária está integrada no Inventário. Critérios não explicitamente aprovados continuam candidatos e não devem reabrir decisões fechadas.


> **Estados dos critérios:** aplica-se a [Convenção de estados documentais](decisoes-pendentes.md#convenção-de-estados-documentais). Os critérios NEG-*, CONF-*, UM-*, REV-* e demais identificadores continuam candidatos até aprovação explícita. A aprovação documental de um critério não prova implementação, execução ou homologação. Em cada execução futura, registar ambiente/versão, passos, resultado e evidência. Nenhum critério deste documento é declarado executado ou homologado nesta revisão.


**Estado:** proposta de trabalho para revisão do proprietário; não aprovada.  
**Finalidade:** tornar explícitas as perguntas funcionais que afetam a conferência diária, a rastreabilidade por lote e os testes de aceitação, antes da modelagem documental de dados.  
**Limite:** este documento não aprova políticas de estoque, perfis, esquema de dados, tecnologia de persistência, código ou telas finais.

## 1. Regras de leitura deste documento

- **Proposta:** alternativa sugerida para discussão, não decisão tomada.
- **Pendente do proprietário:** exige resposta explícita antes de fechar o requisito.
- **Critério proposto:** exemplo verificável a transformar em critério oficial após revisão e aprovação.
- Nenhuma opção fica aprovada pelo facto de estar escrita neste documento ou de ter sido registada num commit.

## 2. Fluxo proposto — conferência diária

### 2.1 Objetivo

Permitir comparar o estoque esperado com a contagem física para um setor/local e período definidos, guardar responsável e observações e manter histórico auditável. A conferência não altera automaticamente o estoque contabilizado.

### 2.2 Etapas candidatas

1. **Preparação:** utilizador autorizado escolhe data/período e setor/local; o sistema verifica se existe uma conferência compatível aberta ou encerrada.
2. **Definição do corte:** antes de contar, registar o instante explícito de referência e o esperado calculado até esse momento, conforme a direção aceite documentalmente na [política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md). Movimentos posteriores continuam registados e não alteram retroativamente o esperado histórico; a aprovação arquitetural global e os detalhes operacionais continuam pendentes.
3. **Cálculo do esperado:** apresentar o saldo esperado segundo movimentos válidos até ao corte definido, sem contar duas vezes transferências, perdas, extravios ou desperdícios.
4. **Contagem física:** registar quantidade contada por produto e, quando aplicável, por lote; guardar responsável e observação.
5. **Comparação:** calcular diferença = físico − esperado e classificar conforme, falta ou sobra, caso estas classificações sejam aprovadas.
6. **Revisão:** mostrar divergências, respetiva origem e observações; não criar movimento nem ajuste automático.
7. **Encerramento:** apenas utilizador autorizado pode encerrar segundo condições a definir; o encerramento preserva o resultado, o corte, o responsável e o histórico.
8. **Correção posterior:** se for necessário corrigir ou reabrir, exigir permissão, motivo e trilho de auditoria. O método exato permanece pendente.

### 2.3 Decisões ainda necessárias antes de fechar o fluxo

A direção funcional aceite documentalmente para o corte temporal está descrita na [política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md): cada conferência preserva um corte explícito e imutável; movimentos posteriores continuam a ser registados e não alteram retroativamente o esperado histórico; qualquer ajuste validado aplica o delta ao saldo corrente depois de revalidar os movimentos posteriores. Esta direção foi aceite documentalmente como base funcional, incluindo a possibilidade de encerrar como **Encerrada com pendências** sem declarar divergências resolvidas. A arquitetura global ainda não está aprovada e a direção não está implementada; permanecem pendentes permissões por ação, escopo, condições de segunda aprovação, reabertura detalhada e tratamento temporal offline.

Permanecem decisões de produto/controlo:
1. **Âmbito:** conferência por setor inteiro, seleção de produtos, por lote ou mais de um modo.
2. **Encerramento:** a possibilidade de **Encerrada com pendências** foi aceite documentalmente. Continua por definir quando é obrigatória revisão por outro perfil, quem tem permissão para encerrar e quais as salvaguardas por risco.
3. **Reabertura:** quem pode reabrir, em que prazo/condições e como manter o histórico.
4. **Autoaprovação:** a possibilidade foi aceite apenas como modalidade condicionada, não como direito automático. Permanecem por definir condições/limites e casos que exigem segunda aprovação; até lá, não presumir autoaprovação ativa.
5. **Duplicidade:** regra para impedir conferências incompatíveis para o mesmo setor e corte.
6. **Relógio offline:** tratamento de relógio/fuso horário incorreto e movimentos cujo instante não possa ser confiado.

### 2.4 Direção temporal recomendada — proposta atual

A comparação de alternativas abaixo foi substituída pela recomendação mais recente da política específica, para evitar que três opções antigas pareçam igualmente atuais.

- A conferência deve guardar um instante de corte explícito e o saldo esperado calculado até esse corte.
- O corte não é alterado silenciosamente depois de iniciada a contagem.
- Movimentos posteriores ao corte continuam válidos e não alteram retroativamente o esperado histórico.
- A contagem física deve guardar o instante/âmbito observado quando tecnicamente confiável. Se a sequência temporal não puder ser determinada com segurança, não se inventa uma reconciliação: o ajuste automático fica bloqueado para revisão.
- Antes de confirmar ajuste, revalidam-se movimentos posteriores e aplica-se o delta aprovado ao saldo corrente. Esta direção é uma proposta para aprovação arquitetural, não uma regra implementada.

#### Exemplo numérico para comparar os modelos

- Às 08:00, o esperado é 100 unidades.
- Às 08:10, o responsável começa a contar.
- Às 08:12, é registada uma saída válida de 5 unidades.
- Às 08:20, a contagem física submetida é 95 unidades.

Resultados ilustrativos, sujeitos à regra que vier a ser aprovada:

| Tratamento da conferência | Esperado comparado | Diferença físico − esperado | Observação |
|---|---:|---:|---|
| Manter o corte das 08:00 | 100 | −5 | A saída posterior ao corte não altera o esperado desta conferência. |
| Recalcular o esperado até às 08:20 | 95 | 0 | Só é correto se a contagem física representar o mesmo âmbito temporal e a política aprovada permitir esse recálculo. |
| Aplicar outra reconciliação formal | A definir | A definir | Exige regra verificável, sem alterar o histórico ou o saldo silenciosamente. |

A tabela não escolhe um resultado. Mostra que a mesma sequência de eventos pode produzir conclusões diferentes conforme a política temporal.

#### Regras que a decisão deve esclarecer

1. O corte é imutável depois de iniciada a contagem?
2. Uma conferência pode ser guardada como rascunho e retomada noutro momento? Se sim, o corte mantém-se?
3. Como tratar movimentos registados depois do corte, mas com hora operacional anterior, se esse caso for permitido?
4. Como evitar que o responsável conte uma unidade antes de uma saída e outra unidade depois da mesma saída, sem saber qual o instante de referência?
5. A conferência fica apenas como evidência histórica ou pode gerar uma proposta separada de ajuste, sujeita a autorização?
6. Qual o perfil que pode definir o corte, submeter, rever, encerrar ou reabrir?

### 2.5 Exemplo cronológico de aceitação da proposta

- 08:00 — corte registado; esperado 11.
- 08:10 — contagem física regista 13; diferença inicial +2.
- 08:12 — ocorre e é registada uma saída real de 1; o saldo corrente passa a 10.
- 08:20 — a conferência é submetida para revisão.

Pela política proposta, o esperado histórico no corte continua a ser 11 e a contagem original continua a ser 13. Se a diferença +2 for confirmada e o ajuste autorizado, o ajuste é aplicado ao saldo corrente 10, produzindo saldo 12. O sistema nunca substitui o saldo por 13 nem apaga a saída. Se o sistema não puder determinar com confiança a sequência ou o delta, bloqueia a regularização automática e encaminha para revisão. Este é um cenário candidato de aceitação; não foi executado nem homologado.

### 2.6 Ciclo de vida proposto da conferência diária (estados e transições)

Esta secção descreve um modelo funcional candidato para revisão. Os nomes e transições abaixo **não estão aprovados** e não devem ser tratados como estados definitivos do banco de dados.

| Estado candidato | Significado | Transição possível | Salvaguarda proposta |
|---|---|---|---|
| **Rascunho** | A conferência foi preparada, mas a contagem ainda não foi iniciada. | Iniciar contagem ou cancelar rascunho. | Não afeta o saldo nem cria movimentos contabilísticos. |
| **Em contagem** | O responsável está a registar quantidades físicas. | Submeter para revisão ou abandonar segundo regra a definir. | Guardar responsável, âmbito e referência temporal conforme política aprovada. |
| **Submetida** | A contagem foi enviada para verificação. | Aprovar/encerrar ou devolver para correção, conforme permissões. | Preservar valores submetidos e registar alterações posteriores como eventos auditáveis. |
| **Em revisão** | Um perfil autorizado verifica divergências e observações. | Encerrar ou devolver para correção. | A revisão não pode alterar silenciosamente a contagem nem ajustar o estoque. |
| **Encerrada** | O resultado da conferência fica formalmente fechado. | Reabertura excecional, se vier a ser aprovada. | Preservar o resultado original, o corte temporal, os responsáveis e o histórico. |
| **Cancelada** | A conferência não prossegue. | Estado terminal proposto. | Guardar motivo e responsável; não apagar registos históricos nem criar movimento contabilístico. |

#### Transições que exigem definição explícita

- Quem pode criar, iniciar, submeter, rever, encerrar, cancelar ou reabrir.
- Se a revisão por outro utilizador é obrigatória ou depende do tipo de conferência.
- Se é possível retomar um rascunho noutro dia e qual o efeito sobre o corte temporal.
- Se uma conferência submetida pode ser devolvida e como as correções preservam o valor anteriormente submetido.
- Em que condições uma conferência encerrada pode ser reaberta, quem autoriza e como fica registada a relação entre versões.
- Se pode existir mais de uma conferência para o mesmo setor/período e como evitar duplicações ou sobreposição ambígua.
- Como tratar ausência de contagem de um produto: zero explícito, não contado, ou exceção pendente. Estes significados não devem ser confundidos.

#### Invariantes funcionais propostos

1. A conferência regista evidência da contagem; não é, por si só, uma movimentação de estoque.
2. Diferença física não altera automaticamente o saldo esperado.
3. Correções após submissão devem preservar a evidência anterior e registar autor, instante e motivo.
4. Encerramento não elimina o corte temporal, os valores comparados, as divergências ou a trilha de auditoria.
5. Qualquer ajuste de estoque deve ser uma operação separada, com autorização e auditoria, segundo política ainda por aprovar.
6. A mesma conferência não pode ser encerrada duas vezes nem gerar efeitos contabilísticos duplicados por repetição de pedido.

## 3. Proposta de política funcional para lotes

Os requisitos incluem lotes, fabricação, validade e alertas. A direção aceite é a rastreabilidade configurável por produto; continuam pendentes a lista de produtos que exigem lote obrigatório, limiares de alerta e critérios de exceção.

### Alternativas para revisão

- **Alternativa L1 — lotes obrigatórios para todos os produtos:** cada saldo e movimento identifica um lote. Pode aumentar o rigor, mas cria trabalho adicional para artigos que não usam lote na operação real.
- **Alternativa L2 — rastreabilidade configurável por produto:** o produto é marcado como sujeito ou não a controlo por lote; para produtos sujeitos, operações relevantes exigem lote válido. Exige regras explícitas para ativação, desativação e dados existentes.
- **Alternativa L3 — lotes apenas para categorias selecionadas:** a obrigatoriedade deriva de regras de categoria. Exige definir exceções e como evitar que alterações de categoria contornem a rastreabilidade.

**Direção aceite documentalmente pelo proprietário:** rastreabilidade por lote configurável por produto; FEFO como sugestão, sem seleção silenciosa; bloquear por defeito saída/venda normal de lote vencido, admitindo exceção apenas se explicitamente permitida, autorizada e auditada. A lista concreta de produtos sujeitos a lote obrigatório, os limiares de alerta e os critérios de exceção continuam pendentes. O modelo documental só poderá especificar relações e restrições depois do gate arquitetural.

### Perguntas complementares

1. Um produto pode ter vários lotes simultaneamente no mesmo setor?
2. Uma transferência de produto sujeito a lote deve indicar o lote de origem e preservar a identidade do lote no destino?
3. A contagem física de produtos sujeitos a lote deve ser discriminada por lote?
4. Como tratar produto sem lote conhecido, lote expirado ou lote cuja validade está ausente?
5. A direção aceite é FEFO como sugestão, sem seleção automática. Continua por definir se a sugestão pode ser configurada/desativada por produto ou categoria.
6. Qual a antecedência inicial dos alertas de vencimento e quem pode alterá-la? Pode variar por produto/categoria?

Não se deve transformar FEFO em seleção automática, nem ativar exceções para lote vencido por suposição. A direção padrão de bloqueio da saída/venda normal de lote vencido foi aceite; qualquer exceção futura exige decisão explícita e auditoria.

### 3.3 Fluxo candidato de lote e validade (direção geral aceite; detalhes pendentes)

Esta proposta descreve o ciclo operacional correspondente à direção já aceite: controlo por lote configurável por produto, FEFO como sugestão e bloqueio padrão da saída/venda normal de lote vencido. Não determina a lista de produtos sujeitos a lote obrigatório, os limiares de alerta nem os critérios finais de exceção, que continuam pendentes.

1. **Configuração do produto:** identificar se o produto exige rastreabilidade por lote, conforme a direção aceite. A lista de produtos sujeitos a lote obrigatório ainda deve ser confirmada. Alterar essa configuração com histórico já existente exige regra de transição, não simples mudança silenciosa.
2. **Registo de entrada:** quando o controlo por lote for aplicável, recolher o identificador do lote e os dados de validade/fabricação exigidos pela política aprovada. Dados ausentes devem produzir resultado explícito, nunca ser inventados.
3. **Disponibilidade por local:** se houver vários lotes do mesmo produto no mesmo setor, o sistema deve conseguir distinguir as quantidades por lote, caso a granularidade por lote seja aprovada.
4. **Saída:** para produtos sujeitos a controlo por lote, identificar o lote usado e validar a regra de validade aplicável. FEFO é uma sugestão, não seleção automática nem obrigatória; o utilizador confirma a escolha. Saída/venda normal de lote vencido fica bloqueada por defeito; qualquer exceção futura exige autorização explícita e auditoria.
5. **Transferência:** se o produto for controlado por lote, definir se a transferência deve identificar o lote e preservar a sua identidade no destino. As duas pernas da transferência devem continuar atómicas.
6. **Contagem física:** definir se a contagem de produtos controlados por lote ocorre por lote, por produto agregado ou em ambos os níveis, evitando somas duplicadas.
7. **Alertas:** avaliar datas de validade em relação a um limiar aprovado. O alerta deve informar o risco sem alterar quantidades ou criar movimentações.
8. **Produto vencido:** a direção aceite é bloquear por defeito a saída/venda normal de lote vencido. A eventual exceção operacional, se vier a ser permitida, exige regra explícita, autorização e auditoria; os casos de negócio que a justificariam continuam por confirmar.
9. **Correções:** alterações de lote, validade ou quantidade já confirmadas devem manter histórico e autor, segundo a política de correção que vier a ser aprovada.

#### Perguntas de aceitação para lotes e validades

- O identificador do lote é único globalmente, por produto ou por fornecedor/fabricante?
- Fabricação e validade são obrigatórias, opcionais ou condicionais? Qual o comportamento quando a embalagem não contém uma data?
- Como representar um lote desconhecido ou legado sem fabricar um identificador que pareça real?
- Pode haver dois lotes com o mesmo código para produtos diferentes?
- A validade é inclusiva até ao fim da data local ou a regra usa instante e fuso horário? A regra deve ser simples e verificável.
- Os alertas usam limiar global, por categoria ou por produto? Quem pode alterar esse limiar?
- O que acontece com lotes expirados durante uma operação já iniciada?
- Como impedir que mudar a categoria ou desligar a configuração de lote apague a rastreabilidade histórica?

#### Testes candidatos adicionais

- **LOT-01 — Identidade:** dois lotes do mesmo produto são apresentados e contabilizados separadamente quando a rastreabilidade por lote está ativa.
- **LOT-02 — Transferência:** uma transferência de lote preserva a identidade e não deixa apenas uma das pernas registada.
- **LOT-03 — Validade ausente/inválida:** o sistema segue a política aprovada e apresenta uma mensagem explícita; não inventa uma data.
- **LOT-04 — Alerta:** a data e o limiar de teste produzem exatamente o estado de alerta esperado segundo a regra aprovada.
- **LOT-05 — Vencimento:** operações sobre lote expirado seguem a política aprovada, incluindo eventuais permissões e auditoria.
- **LOT-06 — Contagem:** a contagem por lote não duplica a quantidade agregada do produto.

Estes testes são apenas propostas: não foram aprovados nem executados.
 
### 3.4 Contrato funcional candidato para backup e restauro (sem política aprovada)

Esta secção descreve salvaguardas funcionais propostas para proteger os dados locais. Não escolhe formato, destino, cifragem, retenção ou tecnologia de persistência. A cópia de segurança não substitui a aprovação do modelo de dados, da estratégia de versionamento nem dos procedimentos de recuperação.

#### Fluxo candidato de backup

1. **Pedido explícito:** um utilizador autorizado inicia a operação. Não criar nem exportar cópias silenciosamente.
2. **Verificação de permissão e estado:** confirmar autorização e que a origem está num estado consistente para produzir a cópia.
3. **Captura consistente:** obter uma cópia coerente dos dados e metadados relacionados, sem incluir uma operação pela metade nem misturar estados incompatíveis.
4. **Identificação:** associar à cópia metadados suficientes para identificar versão do formato, versão lógica dos dados, instante de criação e resultado da verificação. O conjunto exato de metadados ainda precisa de ser aprovado.
5. **Integridade:** verificar que a cópia produzida pode ser lida e que a verificação de integridade definida pela política foi concluída.
6. **Destino:** usar apenas um destino permitido pela política aprovada. Destino interno, armazenamento externo, seleção pelo utilizador e outras opções continuam em aberto.
7. **Conclusão:** comunicar sucesso apenas depois da verificação; em falha ou interrupção, comunicar claramente que a cópia não foi confirmada. Não substituir uma cópia válida anterior por um artefacto incompleto.

#### Fluxo candidato de restauro

1. **Seleção:** o utilizador autorizado escolhe explicitamente a cópia a restaurar.
2. **Verificação preliminar:** validar legibilidade, formato, integridade, versão e compatibilidade com a versão da aplicação/dados. Uma cópia inválida não deve avançar para substituição dos dados ativos.
3. **Resumo antes da ação:** apresentar os metadados identificáveis e avisar que o restauro pode substituir dados atuais. Não prometer recuperar dados que não estejam na cópia.
4. **Confirmação explícita:** exigir confirmação antes de qualquer operação destrutiva.
5. **Proteção do estado atual:** definir um mecanismo aprovado de proteção/recuperação dos dados atuais antes de efetivar a substituição. A política concreta ainda está pendente.
6. **Aplicação controlada:** efetuar o restauro como uma operação indivisível do ponto de vista funcional, sem deixar a aplicação num estado parcialmente restaurado.
7. **Verificação posterior:** validar a integridade dos dados restaurados e a consistência das relações/regras aplicáveis antes de declarar sucesso.
8. **Falha:** se a operação falhar, não deixar uma mistura parcial de dados antigos e restaurados; aplicar o procedimento de recuperação aprovado e apresentar resultado claro.
9. **Auditoria:** registar, segundo a política de permissões e privacidade aprovada, quem solicitou a operação, quando, o resultado e a identificação da cópia, sem guardar palavras-passe ou segredos no registo.

#### Decisões que continuam pendentes

- Destinos permitidos e possibilidade de exportar/importar cópias através de ficheiro.
- Formato, identificação, checksum ou outro mecanismo de integridade.
- Cifragem, gestão de chaves/palavras-passe e proteção de dados sensíveis.
- Retenção, quantidade de cópias e regra para evitar substituir a última cópia válida.
- Permissões para criar, exportar, restaurar e eliminar cópias.
- Compatibilidade entre versões, migração de cópias antigas e versões não suportadas.
- Tratamento de operações em curso, ficheiros grandes, falta de espaço e interrupção do processo.
- Se o restauro deve preservar ou substituir configurações, contas, auditoria e dados criados depois da cópia.
- Como validar a recuperação sem expor dados reais e qual a evidência exigida para aceitar o procedimento.

Não escolher automaticamente cifragem, destino, retenção, compatibilidade ou permissões. A solução final deve ser coerente com a arquitetura e o formato de persistência que vierem a ser aprovados.

#### Testes candidatos de backup/restauro

- **BACKUP-01 — Cópia consistente:** criar uma cópia após operações confirmadas e verificar que os dados relacionados correspondem a um estado consistente.
- **BACKUP-02 — Interrupção:** interromper a criação de uma cópia; a operação não deve anunciar sucesso nem substituir uma cópia válida por um resultado incompleto.
- **BACKUP-03 — Cópia corrompida:** tentar restaurar um ficheiro corrompido; a operação deve ser recusada antes de danificar os dados atuais.
- **BACKUP-04 — Versão incompatível:** tentar restaurar uma cópia de formato/versão não suportado; recusar ou seguir apenas um procedimento de compatibilidade explicitamente aprovado, nunca migrar silenciosamente.
- **BACKUP-05 — Restauro completo:** restaurar uma cópia válida em ambiente de teste e comparar os dados e relações abrangidos com o estado de referência, incluindo histórico definido no contrato.
- **BACKUP-06 — Falha durante restauro:** simular falha durante a operação; confirmar que não fica um estado parcialmente restaurado e que o procedimento de recuperação funciona.
- **BACKUP-07 — Permissões e modo offline:** confirmar que perfis não autorizados não podem executar operações protegidas e que o fluxo aprovado funciona sem depender de rede.

Os testes BACKUP-* são propostas; não foram aprovados nem executados. A execução exige regras aprovadas, ambiente de teste identificado e evidência verificável.

### 3.5 Fluxo candidato — corrigir um produto cadastrado com erro

Esta proposta responde à necessidade de corrigir um produto introduzido com dados errados. É um fluxo de revisão, ainda não aprovado, e não autoriza implementação nem define o esquema de dados.

#### Fluxo candidato de edição

1. O utilizador abre o produto existente e escolhe **Editar produto**.
2. O sistema apresenta os dados atuais e identifica os campos que podem ser alterados segundo a matriz de permissões aprovada.
3. Antes de guardar, valida campos obrigatórios, formato e unicidade dos identificadores aplicáveis, como código interno e código de barras.
4. O sistema apresenta uma revisão das alterações; o utilizador confirma ou cancela.
5. Após confirmação, a alteração fica persistida e auditável, com utilizador, instante, campos alterados e resultado, respeitando a política de privacidade que vier a ser aprovada.
6. A edição cadastral não cria, elimina nem altera automaticamente movimentos ou saldo. O histórico anterior continua ligado ao mesmo registo lógico do produto.

#### Salvaguardas propostas

- **Produto sem movimentos:** permitir correções cadastrais comuns; remoção definitiva, se vier a ser permitida, exige regra separada e verificação de referências.
- **Produto com movimentos, inventários ou transferências:** preservar o histórico e as referências; não apagar nem substituir o produto por outro de forma que faça perder a rastreabilidade.
- **Nome ou descrição:** correção normal, sujeita a permissão e auditoria.
- **Código interno ou código de barras:** validar duplicações e efeitos sobre pesquisa/leitura antes de guardar.
- **Categoria ou setor associado:** avaliar referências e relatórios históricos; não reclassificar saldos ou operações passadas silenciosamente.
- **Unidade de medida:** tratar como alteração sensível. Não converter nem reinterpretar quantidades históricas automaticamente; exigir procedimento específico e autorização a definir.
- **Produto duplicado ou criado por engano:** distinguir correção cadastral, eventual desativação e eventual eliminação. Se houver referências, a opção segura proposta é impedir eliminação destrutiva e encaminhar para tratamento controlado.
- **Desativação:** se aprovada, deve impedir novos usos conforme regra definida, sem esconder o produto do histórico ou alterar movimentos existentes.

#### Decisões ainda necessárias

- Quais campos podem ser alterados por cada perfil e quais exigem autorização reforçada?
- Que alterações são bloqueadas depois da primeira movimentação?
- A unidade pode ser corrigida por conversão formal ou apenas mediante procedimento controlado?
- Como identificar e resolver produtos duplicados sem fundir históricos incompatíveis?
- Deve existir desativação? Em que condições? A eliminação definitiva será proibida, limitada a registos sem referências ou tratada de outra forma?
- Que detalhe de auditoria será guardado e quem pode consultar esse histórico?

#### Critérios de aceitação candidatos

- **PROD-01 — Correção simples:** corrigir o nome de um produto e confirmar que o saldo e as movimentações permanecem inalterados.
- **PROD-02 — Identificador duplicado:** tentar guardar um código já usado; o sistema deve rejeitar ou encaminhar segundo regra aprovada, sem modificar dados existentes.
- **PROD-03 — Produto com histórico:** tentar editar um produto que tenha movimentos; preservar identidade, referências e histórico.
- **PROD-04 — Unidade sensível:** tentar alterar a unidade após movimentos; aplicar a política aprovada e impedir reinterpretação silenciosa de quantidades.
- **PROD-05 — Produto criado por engano:** testar edição, desativação ou eventual eliminação conforme política aprovada, verificando referências e auditoria.
- **PROD-06 — Permissões e auditoria:** perfil sem autorização não consegue efetuar alteração protegida; alterações autorizadas deixam a evidência definida.

Os critérios PROD-* são propostas, não foram aprovados nem executados. A funcionalidade não está comprovada como implementada.

## 4. Critérios de aceitação propostos para fluxos críticos

Os itens abaixo são modelos de teste a formalizar depois de aprovadas as regras. Ainda não foram executados.

### T-01 — Transferência atómica

- **Preparação:** origem e destino existem; quantidade e política de saldo são válidas.
- **Ação:** transferir uma quantidade definida entre setores.
- **Resultado esperado:** débito da origem e crédito do destino aparecem juntos; o total global permanece constante.
- **Falha a simular:** provocar falha entre as operações internas.
- **Aceitação:** não pode persistir apenas o débito ou apenas o crédito; o histórico deve permitir identificar a operação e o seu resultado.

### T-02 — Concorrência no saldo

- **Preparação:** saldo conhecido e duas operações concorrentes que tentariam consumir a mesma disponibilidade.
- **Ação:** executar ambas em concorrência.
- **Resultado esperado:** o resultado respeita a política de saldo aprovada e as operações não podem observar/confirmar um estado inconsistente.
- **Aceitação:** teste automatizado repetível com resultado e evidência registados; não basta presumir que uma transação é suficiente.

### T-03 — Inventário sem ajuste automático

- **Preparação:** saldo esperado conhecido.
- **Ação:** introduzir uma contagem física diferente.
- **Resultado esperado:** diferença fica registada e visível; o saldo esperado não muda apenas por causa da contagem.
- **Aceitação:** verificar estado persistido antes e depois da contagem; qualquer ajuste posterior é uma operação separada, autorizada e auditada.

### T-04 — Corte temporal da conferência

- **Preparação:** saldo inicial conhecido e uma movimentação antes e outra depois do corte escolhido.
- **Ação:** abrir, contar e submeter a conferência segundo o fluxo aprovado.
- **Resultado esperado:** somente movimentos elegíveis segundo a política de corte afetam o esperado.
- **Aceitação:** os valores apresentados e persistidos coincidem com os casos de teste acordados; o corte fica identificável no histórico.

### T-05 — Persistência local

- **Preparação:** criar dados de teste e registar uma operação válida.
- **Ação:** encerrar a aplicação e abri-la novamente.
- **Resultado esperado:** dados e histórico confirmados continuam disponíveis e coerentes.
- **Aceitação:** repetir em dispositivo/emulador identificado, sem depender de rede.

### T-06 — Backup inválido

- **Preparação:** base local válida e cópia de teste corrompida/incompatível.
- **Ação:** tentar restaurar a cópia inválida.
- **Resultado esperado:** restauro é recusado; os dados locais válidos não ficam destruídos nem parcialmente substituídos.
- **Aceitação:** verificar dados antes/depois, mensagem de erro e registo da falha.

### T-07 — Permissões

- **Preparação:** utilizadores de cada perfil que vier a ser aprovado.
- **Ação:** tentar operações permitidas e proibidas, incluindo ajuste, anulação, exportação e restauração.
- **Resultado esperado:** cada operação segue a matriz aprovada; tentativas recusadas não alteram dados.
- **Aceitação:** teste por operação e perfil, com evidência do resultado e da auditoria exigida.

### T-08 — Leitura de código

- **Preparação:** código válido, inválido e duplicado, usando os equipamentos efetivamente aprovados.
- **Ação:** ler o código em cada fluxo abrangido.
- **Resultado esperado:** a leitura preenche uma captura pendente e não regista movimento sem validação e confirmação explícitas.
- **Aceitação:** provar o comportamento com os equipamentos/formatos definidos e testar cancelamento e duplicação.

### T-09 — Operação sem rede

- **Preparação:** dados locais necessários já disponíveis.
- **Ação:** desligar a rede e executar operações essenciais do âmbito aprovado.
- **Resultado esperado:** fluxos essenciais continuam disponíveis; erros locais são explícitos e não são apresentados como sucesso.
- **Aceitação:** registar dispositivo, versão instalada, operações tentadas e resultado.

### 4.1 Tornar os critérios repetíveis — dados de teste e resultados observáveis

Esta secção melhora a verificabilidade dos testes sem aprovar políticas de negócio. Os valores são **fixtures ilustrativos de teste**, não limites de produto nem regras de saldo. Antes da execução, o responsável deve registar a versão do requisito aprovado, ambiente, dados efetivamente usados e política aplicável.

| Teste | Preparação ilustrativa | Resultado observável exigido | Evidência mínima |
|---|---|---|---|
| T-01 Transferência atómica | Origem com 30 unidades; destino com 4; transferir 10. | Se concluir: origem 20, destino 14 e total 34. Se falhar a operação, não pode ficar só uma perna confirmada. | Valores antes/depois, identificador da transferência, histórico e resultado da falha simulada. |
| T-02 Concorrência | Saldo de teste 10; duas saídas concorrentes de 7. | Resultado conforme a política de saldo negativo aprovada; sem saldo/estado inconsistente, dupla confirmação indevida ou histórico parcial. | Política aplicada, resultados de ambas as operações, saldo final, registos e repetição do teste. |
| T-03 Inventário sem ajuste | Esperado 40; contagem física 37. | Diferença apresentada = −3; o saldo contabilístico continua 40 até existir ajuste separado e autorizado. | Valores esperados/físicos/diferença e saldo contabilístico antes/depois. |
| T-04 Corte temporal | Esperado 100 no corte; movimento de saída 5 depois do corte; contagem física 95. | Resultado calculado estritamente conforme o modelo de corte aprovado; corte e movimentos elegíveis identificáveis. | Instantes, movimentos incluídos/excluídos, esperado calculado e diferença. |
| T-05 Persistência local | Criar produto de teste e uma operação confirmada com identificador conhecido. | Após fechar e reabrir a aplicação, os dados e o histórico correspondem ao estado confirmado. | Versão instalada, dispositivo/emulador, identificadores e comparação antes/depois do reinício. |
| T-06 Restauro inválido | Estado local de referência com registos identificáveis; cópia deliberadamente corrompida. | Restauro recusado; estado local permanece igual ao estado de referência, sem substituição parcial. | Contagens/identificadores antes/depois, mensagem, logs e estado da cópia. |
| T-07 Permissões | Matriz aprovada com pelo menos uma operação permitida e uma proibida por perfil. | Operação proibida é recusada sem alteração de dados; permitida segue as condições aprovadas. | Perfil, ação, decisão, estado antes/depois e evento de auditoria esperado. |
| T-08 Leitura de código | Códigos de teste válidos, inválidos e repetidos nos dispositivos/formas de entrada aprovados. | Leitura cria captura pendente; não cria movimento contabilístico antes da validação e confirmação exigidas. | Código sintético, dispositivo, sequência de ações e prova do estado antes da confirmação. |
| T-09 Sem rede | Dados de teste locais disponíveis; conectividade desligada. | Operações essenciais incluídas no âmbito aprovado concluem localmente ou falham com mensagem explícita; nunca reportam sucesso falso. | Estado da rede, lista de operações, versão/dispositivo e resultados. |

**Regra para resultados:** cada execução deve terminar em **APROVADO**, **REPROVADO** ou **BLOQUEADO**, com motivo. “Não executado” não equivale a aprovado. Um teste bloqueado por política ainda não decidida deve indicar a decisão em falta, sem inventar o resultado esperado.

**Regra para falhas:** para testes de atomicidade, concorrência e restauro, verificar não só a mensagem da interface, mas também o estado persistido e o histórico. Captura de ecrã isolada não comprova integridade dos dados.

**Limite:** esta tabela torna os exemplos mais reproduzíveis, mas os critérios só se tornam oficiais após aprovação das políticas relevantes. Nenhum teste foi executado por esta alteração.

## 5. Modelo mínimo de evidência por teste

Para cada teste de aceitação, guardar:

- identificador e versão do requisito/fluxo;
- versão do código/build e dispositivo/emulador;
- pré-condições e dados de teste não sensíveis;
- passos reproduzíveis;
- resultado esperado e resultado observado;
- logs/capturas/relatório apropriados, sem segredos nem dados pessoais desnecessários;
- aprovação ou reprovação, responsável e data;
- defeitos abertos e decisão de reteste.

Não registar palavras-passe, dados reais de clientes ou base operacional no repositório.

## 6. Ordem recomendada para resolver pendências

1. Aplicar a política de saldo negativo selecionada documentalmente e definir regras de reversão/anulação.
2. Escolher o modelo de conferência diária e responder ao exemplo cronológico.
3. Definir a aplicabilidade de lotes e a política de validade/FEFO.
4. Aprovar perfis/permissões e respetiva matriz de operações.
5. Definir a política de backup/restauro compatível com o formato persistido e os requisitos de integridade.
6. Confirmar unidades/precisão, leitor físico/câmara, preços, CSV, versão mínima e distribuição.
7. Atualizar requisitos, arquitetura, módulos e roadmap com formulações consistentes.
8. Repetir auditoria cruzada e submeter a arquitetura à aprovação explícita do proprietário.
9. Só depois, iniciar o modelo de dados documental. A implementação de código e a criação de base física continuam a exigir autorização própria.

## 7. Estado e limites

- **Documentado:** propostas de fluxo, alternativas de política de lote e modelos de critérios de aceitação.
- **Pendente:** decisões do proprietário e revisão dos fluxos.
- **Não executado:** testes descritos neste documento.
- **Não autorizado por este documento:** código, esquema físico, migrações, telas finais ou homologação.

Este documento serve para tornar as decisões explícitas e testáveis. Não substitui aprovação do proprietário nem transforma proposta em requisito aprovado.


## 8. Aditamento — política de saldo negativo selecionada documentalmente

**Estado:** regra funcional selecionada sob delegação explícita do proprietário para análise e escolha técnica; ainda sujeita à revisão cruzada da arquitetura. Não constitui autorização de implementação nem homologação.

### Regra por operação

- **Saída/venda efetivamente ocorrida:** pode ser registada mesmo que produza saldo negativo; deve gerar alerta identificável e preservar o movimento e o responsável.
- **Perda, extravio ou desperdício efetivamente identificado:** a ocorrência pode ser registada mesmo quando excede o saldo registado; o resultado negativo deve ser apresentado como divergência a investigar, sem inferir automaticamente a causa.
- **Transferência normal:** exige saldo suficiente na origem no momento da confirmação. Se insuficiente, rejeitar sem débito ou crédito parcial. A saída e a entrada permanecem atómicas, inclusive sob concorrência.
- **Inventário/conferência:** regista quantidade física e diferença, sem ajustar automaticamente o saldo. Uma regularização exige procedimento separado, autorização, motivo e auditoria.
- **Entrada posterior:** pode alterar o saldo calculado, mas não apaga a origem nem encerra automaticamente o alerta/divergência anterior.

### Cenários verificáveis candidatos

- **NEG-01:** saldo registado 10; saída efetiva 12; operação registada conforme a regra, saldo resultante −2 e alerta rastreável.
- **NEG-02:** saldo registado 4; perda/extravio declarado 6; ocorrência registada com saldo resultante −2 e indicação de divergência a investigar, sem afirmar que a quantidade física anterior era 4 ou 6.
- **NEG-03:** origem com 3 unidades; transferência normal de 5; operação rejeitada e ambos os saldos permanecem inalterados.
- **NEG-04:** após saldo negativo, entrada posterior torna o saldo positivo; o histórico e a referência à divergência permanecem consultáveis.
- **NEG-05:** contagem física diferente do esperado não altera o saldo contabilístico sem ajuste separado autorizado.
- **NEG-06:** operações concorrentes não podem causar perda de movimentos, duplicação nem transferência parcial; o resultado respeita a política acima.

Os cenários são candidatos a teste. Não foram executados, não demonstram implementação e precisam de ser incorporados no plano de testes aprovado antes da futura homologação.


## 9. Fluxo candidato — resolver uma divergência de contagem com poucos passos

**Estado:** recomendação documental selecionada sob delegação técnica do proprietário; sujeita ao gate de aprovação da arquitetura. Não implementada, testada ou homologada.

### 9.1 Percurso simples

1. O utilizador conta e regista o físico; o sistema mostra esperado, contado e diferença numa única vista.
2. Se houver diferença, a ação principal é **Rever diferença**. O utilizador pode escolher um motivo curto de uma lista proposta; texto livre fica reservado a casos que realmente precisem de explicação.
3. Se a contagem estiver errada, corrigir a contagem antes do ajuste. Se a diferença for confirmada, utilizador autorizado escolhe **Regularizar stock** e confirma o ajuste separado.
4. O sistema regista referência à conferência, quantidade anterior, diferença, quantidade ajustada, motivo, responsável e instante. A regularização não apaga nem altera a contagem original silenciosamente.
5. Após ajuste autorizado, o utilizador continua a operação normal sem repetir a conferência. A transferência volta a validar o saldo atual e só é confirmada se houver quantidade suficiente.

### 9.2 Exemplo operacional

Esperado = 11; físico = 13; diferença = +2. A contagem isolada mantém o saldo em 11. Depois de validação e autorização do ajuste +2, o saldo passa a 13. Uma transferência normal de 13 pode então ser confirmada, com débito na origem e crédito no destino na mesma transação. Se não houver ajuste autorizado, a transferência de 13 é rejeitada e não pode deixar movimentos parciais.

### 9.3 Baixa burocracia com controlo

- Usar escolhas curtas para motivos frequentes e permitir “motivo não identificado”; não obrigar a redigir um relatório longo em todos os casos.
- Se o utilizador não tiver permissão, permitir guardar/encaminhar a divergência e indicar claramente quem pode regularizar; não pedir que repita a contagem.
- Contagem e ajuste podem estar próximos no mesmo ecrã, mas são ações separadas e a contagem nunca gera ajuste automático.
- Validar novamente o saldo imediatamente antes do ajuste e antes da transferência para tratar movimentos concorrentes.
- Diferença sem causa conhecida pode ser regularizada apenas se a política de autorização aprovada o permitir, mantendo a investigação aberta; não inventar motivo nem fechar automaticamente o caso.
- Não usar ajuste quantitativo para esconder produto, unidade ou lote incorreto.

### 9.4 Critérios candidatos de aceitação

| ID | Preparação e ação | Resultado esperado | Estado |
|---|---|---|---|
| DIF-01 | Esperado 11; contar 13 | Exibir +2; saldo permanece 11 | Proposto, não executado |
| DIF-02 | Utilizador autorizado confirma ajuste +2 | Saldo 13; motivo, responsável, instante e referência auditáveis | Proposto, não executado |
| DIF-03 | Utilizador sem permissão tenta ajustar | Saldo inalterado; divergência encaminhável para revisão | Proposto, não executado |
| DIF-04 | Após ajuste válido, transferir 13 | Origem 0, destino +13; ambas as pernas atómicas | Proposto, não executado |
| DIF-05 | Transferir 13 quando saldo reconhecido é 11 e não há ajuste válido | Transferência rejeitada sem movimento parcial | Proposto, não executado |
| DIF-06 | Simular falha na transferência | Não existe estado parcial entre origem e destino | Proposto, não executado |
| DIF-07 | Corrigir contagem submetida ou ajuste confirmado | Histórico preservado; correção rastreável | Proposto, não executado |
| DIF-08 | Registar entrada posterior a uma divergência | A entrada não fecha automaticamente a investigação anterior | Proposto, não executado |

### 9.5 Decisões ainda abertas

Perfis e limites de autorização; necessidade de segunda aprovação; lista final de motivos; quando exigir observação; reversão de ajuste; reabertura; corte temporal e movimentos durante a contagem; regras por lote/unidade; tratamento de concorrência. A recomendação de reduzir passos não elimina estas decisões.

**Referência principal:** política proposta de resolução de divergências de inventário. Nenhum esquema físico ou código é autorizado por esta secção.

## 10. Unidade-base, precisão e conversões

A proposta de política exige que toda quantidade seja interpretada com a unidade-base do produto. Itens contáveis aceitam apenas inteiros; unidades mensuráveis aceitam até três casas decimais. Valores com precisão superior são rejeitados, sem arredondamento silencioso. Conversões como caixa para unidades só podem ocorrer quando explicitamente configuradas e validadas para o produto. Unidade-base não pode ser alterada como edição comum após movimentos. Os critérios UM-01..UM-08 permanecem propostas, ainda não executadas nem homologadas. A política não define tipos físicos de armazenamento. Ver [política de unidades e precisão](politica-unidades-e-precisao.md).

## 11. Ajustes, cancelamentos e reversões
Distinguir: (a) cancelamento de rascunho sem movimento contabilístico; (b) ajuste autorizado, separado da contagem e ligado à conferência; (c) reversão compensatória de movimento confirmado, sem apagar o original. Transferência e reversão de transferência são atómicas. Movimentos posteriores dependentes não devem ser corrigidos automaticamente; encaminhar para revisão. Os critérios AJR-01..AJR-04, CAN-01 e REV-01..REV-05 são propostas, não testes executados. Ver [política de ajustes, cancelamentos e reversões](politica-ajustes-cancelamentos-reversoes.md).

## 12. Conferência diária — corte temporal e ciclo de vida
A proposta define corte temporal explícito, estados rastreáveis e preservação de versões submetidas. Movimentos após o corte não reescrevem o saldo esperado histórico. Antes de regularizar diferença, revalidar movimentos posteriores e aplicar o delta validado ao saldo corrente; se a sequência temporal não for confiável, bloquear a regularização automática e encaminhar para revisão. Reabertura exige permissão, motivo e histórico preservado. Os critérios CONF-01..CONF-10 são propostas, não executados. Ver [política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md).


## 13. Aditamento de reconciliação após aceitação do proprietário — 13 de outubro de 2026

O proprietário aceitou as recomendações gerais de engenharia. Este aditamento prevalece sobre passagens anteriores deste documento que apresentem essas mesmas direções gerais como ainda sem resposta; não transforma os critérios candidatos em critérios aprovados ou executados.

### Direções aceites documentalmente
- **Unidades:** unidade-base explícita; inteiros para itens contáveis; até três casas decimais para mensuráveis; rejeitar precisão excedente sem arredondamento; conversões explícitas por produto.
- **Lotes/validade:** controlo configurável por produto; FEFO como sugestão, sem seleção automática silenciosa; bloquear saída/venda normal de lote vencido por defeito; antecedência do alerta configurável.
- **Permissões:** menor privilégio; nenhuma autoaprovação presumida; poderes críticos explícitos; administração de utilizadores não concede automaticamente poderes de ajuste, reversão ou restauro.
- **Cancelamentos/reversões:** cancelar antes da confirmação; após persistência usar evento compensatório auditável; reversão parcial não permitida por omissão; transferência/reversão de transferência atómica; casos dependentes encaminhados para revisão controlada.
- **Conferência:** corte temporal explícito; contagem sem ajuste automático; regularização separada por delta revalidado sobre o saldo corrente; incerteza temporal bloqueia regularização automática.
- **Saldo negativo:** operações reais abrangidas pela política podem produzir saldo negativo com alerta rastreável; transferências normais exigem saldo suficiente; entrada posterior não encerra automaticamente a divergência.
- **Âmbito preliminar:** leitor físico como caminho inicial e câmara opcional; PDF e gráficos básicos previstos; CSV e preços/moeda adiados; backup/restauro local e offline, com contrato por definir antes da implementação.

### Questões ainda abertas e critérios não executados
Os detalhes de permissões, responsáveis pelo ciclo de conferência, encerramento com divergências, granularidade obrigatória de lotes, exceções para produtos vencidos, prazos de alerta, movimentos dependentes, filtros e destino de relatórios, contrato de backup/restauro e exceções de precisão continuam a exigir definição antes da capacidade correspondente. Os critérios listados neste documento continuam **propostos e não executados**; não são evidência de teste nem homologação.

Esta reconciliação é documental. Não aprova esquema de dados, persistência definitiva, código, telas finais, compilação, testes, APK ou homologação.
