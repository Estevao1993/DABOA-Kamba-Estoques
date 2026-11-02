# Modelo físico global da base de dados — DABOA Kamba Estoques v1.0

## Visão geral

Este conjunto documental apresenta a segunda revisão da proposta física da base de dados para o projecto DABOA Kamba Estoques v1.0, em Android nativo com Kotlin, Jetpack Compose, Room e SQLite local.

A revisão foi ajustada para corrigir os pontos identificados na primeira revisão:

- representação decimal exacta em SQLite e limites de INTEGER
- estrutura definitiva de movimentos e linhas de movimento
- relação entre transferência, saída, trânsito e recepção
- reversões, idempotência e dependências
- dicionário completo por entidade, com tipos SQLite, PK/FK, nullability, UNIQUE, CHECK e índices
- coerência entre ERD, transacções, constraints e testes

Importante: continua a ser documentação técnica e não implementação. Não altera código Kotlin, entidades Room, DAOs, AppDatabase, Gradle, workflows e não cria migrações reais.

## Estado do documento

- Base tecnológica aprovada: Android nativo, Kotlin, Jetpack Compose, SQLite/Room
- Modelo lógico de unidades/apresentações/conversões: consolidado e documentado
- Baseline funcional PO-01 a PO-13: consolidada documentalmente
- Room v4: fundação de autenticação/categorias/sectores/produtos observada em branch de desenvolvimento
- Esquema físico global: candidato em consolidação, ainda NÃO APROVADO
- Sem implementação no código da main

## Índice

1. Diagnóstico do estado actual
2. Modelo físico global proposto
3. Dicionário de dados
4. ERD e relações
5. Regras de integridade e constraints
6. Transações, fluxos e cálculo de saldo
7. Room/SQLite e estratégia de migração
8. Matriz de rastreabilidade
9. Plano de testes
10. Pendências, decisões e estado consolidado
11. Reconciliação de branches e baseline Room v4
12. Modelo físico candidato
13. Relatório de revisão integrada

## Âmbito operacional offline — decisão PO-01

A V1.0 deve funcionar integralmente offline, com uma única instalação/base operacional num dispositivo de cada vez. As operações essenciais de cadastro, consulta, movimentos, transferências e inventário não podem depender de ligação à Internet. A V1.0 não inclui sincronização multi-dispositivo, servidor, API de sincronização nem partilha concorrente da base SQLite.

A evolução futura para sincronização entre dispositivos é uma direcção de produto, não uma capacidade da V1.0. A modelagem actual não deve pressupor que sequências locais, relógios ou cópias de bases distintas possam ser combinados sem protocolo. Uma fase futura terá de definir identidade global, autoridade e ordenação, idempotência remota, conflitos e reconciliação de stock, segurança, revogação de dispositivos e recuperação. Backup/exportação continua a ser distinto de sincronização.

Esta decisão de âmbito não aprova o modelo físico global nem autoriza implementação antes da aprovação formal.

## Representação do stock em trânsito — decisão PO-02

Na V1.0, o stock expedido e ainda não recebido permanece representado no mesmo livro de movimentos, num balde de custódia em trânsito controlado pelo sistema e pertencente ao mesmo estabelecimento. A expedição debita a localização de origem e credita o balde de trânsito; a recepção confirmada debita o trânsito e credita a localização de destino. O destino não recebe saldo disponível antes da confirmação da recepção.

O balde é uma posição lógica de custódia reconciliável por produto, lote e quantidade, não uma segunda fonte de verdade nem um saldo paralelo fora do livro. A representação física exacta (por exemplo, como será identificada e protegida no schema) e o tratamento de diferenças, rejeições e devoluções continuam a ser detalhados na revisão física e nos fluxos, sem alterar esta regra funcional aprovada. Cada etapa aplica os seus efeitos atomicamente e mantém ligação auditável à transferência.

## Decisão principal da proposta

A proposta baseia-se na regra de que o histórico de movimentos confirmados é a fonte de verdade. Saldos e projecções são visões derivadas do histórico, nunca fontes independentes.

A arquitectura física tenta reduzir ambiguidade, preservar histórico, impedir edição silenciosa de eventos confirmados e manter transacções atómicas em operações críticas.

## Estrutura geral recomendada

- Estabelecimentos e armazéns
- Sectores e localizações
- Categorias e produtos
- Unidades, apresentações e conversões
- Estoque inicial e sessões de abertura
- Movimentos e linhas
- Transferências e etapas de trânsito
- Lotes, validade e rastreabilidade
- Inventários, contagens, divergências e ajustes
- Utilizadores, perfis, permissões e auditoria
- Backup/restauro e metadados de consistência

## Regras de representação decimal exacta em SQLite

- Não usar `Float` nem `Double` para stock.
- Todas as quantidades, incluindo contáveis, mensuráveis e de lote, devem guardar-se em `INTEGER` escalado por unidade-base com factor de escala `1000`.
- Regra de escala: `quantidade_escala = quantidade_base * 1000` para qualquer valor com precisão até 3 casas decimais.
- Em contagem inteira, `quantidade_escala` continua em escala 1000; por exemplo: `13` unidades => `13000` e `1` unidade => `1000`.
- Cálculo exacto: quantidades são convertidas para inteiros escalados por 1000; soma, subtracção, conversão, saldo e comparação não usam `Float`/`Double`.
- Conversão racional: cada factor representa unidades-base por unidade de apresentação como fracção positiva e reduzida `fator_numerador / fator_denominador`; por exemplo, uma caixa com 12 unidades é `12/1`, e meia unidade-base é `1/2`.
- Fórmula: primeiro converter a quantidade original, com até 3 casas decimais, para `quantidade_apresentacao_escala`; depois calcular `quantidade_base_escala = (quantidade_apresentacao_escala * fator_numerador) / fator_denominador`. O quociente tem de ser inteiro e a divisão tem de ser exacta; caso contrário, rejeitar sem arredondar ou truncar.
- Precisão limite: `0` a `3` casas decimais na unidade-base. Qualquer resultado que não caiba exactamente nessa escala falha explicitamente.
- A aplicação deve usar `BigInteger` nos cálculos intermediários e verificar o resultado antes de o converter para SQLite `INTEGER`.
- Limite de armazenamento: aceitar apenas valores no intervalo de inteiro assinado de 64 bits (`-9223372036854775808` a `9223372036854775807`); bloquear qualquer operação cujo resultado ou intermediário persistido exceda esse intervalo.
- Qualquer valor fora da escala 1000 deve ser rejeitado antes de gravar.

## Separação entre cabeçalho e linhas de movimento

A proposta separa claramente duas camadas:

- `movimentos_estoque`: cabeçalho do evento de stock, com contexto, origem/destino lógico, responsável, motivo, referência e estado.
- `movimento_linhas`: detalhe operacional do evento, por produto, localização, lote e quantidade exacta.

A duplicação de identidade e de quantidade deve ser evitada:

- o cabeçalho guarda o contexto do movimento;
- a linha guarda o detalhe do item movimentado;
- o cabeçalho não repete produto, lote, localização nem quantidade;
- o valor operacional vive apenas em `movimento_linhas` em escala 1000;
- a agregação do detalhe é a fonte para saldo, reversão e auditoria.

## Limites desta proposta

- Não substitui decisões de Product Owner
- As políticas funcionais PO-01 a PO-13 e a representação física base do trânsito estão fechadas como baseline documental. A política criptográfica de backup foi aprovada em DEC-FIS-BACKUP-01; permanecem pendentes a calibração/validação dos parâmetros KDF, envelope/AAD e biblioteca criptográfica, além dos parâmetros numéricos de risco. A máquina documental de estados de divergência/rejeição/devolução está especificada nos documentos 03–09; falta implementação e validação.
- Define requisitos documentais de backup/restauro e migração segura, mas não contém implementação Room/SQLite, cadeia real de migrações, schemas exportados nem testes instrumentados executados.
- Não cria código, não altera ficheiros Kotlin, nem migrações reais.
- Mantém explícito o que é “proposta a validar” versus “decisão consolidada”. A baseline funcional não equivale à aprovação do esquema físico.

## Status final recomendado

A baseline funcional PO-01 a PO-13 está consolidada. O próximo gate é produzir e rever o esquema físico candidato, reconciliado com a fundação Room v4 existente; a proposta continua NÃO APROVADA até aprovação formal.


## Limites de propriedade e transferência na V1.0

O escopo físico respeita uma fronteira única de estabelecimento: produtos, armazéns e localizações usados no mesmo movimento devem pertencer ao mesmo estabelecimento. Lotes pertencem a um único produto; sectores e localizações pertencem a um único armazém. As sessões de estoque inicial e inventário são sempre vinculadas a um armazém do mesmo estabelecimento.

Na V1.0, cada agregado de transferência movimenta um único produto, podendo abranger vários lotes e localizações internas. A origem e o destino são armazéns diferentes do mesmo estabelecimento. Transferência entre estabelecimentos e transferência multi-produto não são implicitamente permitidas.


### Reversões e dependências do livro de movimentos

A reversão V1.0 é integral e exige correspondência persistida, um-para-um, entre cada linha original e a sua linha compensatória. `reversao_linhas` é a prova relacional dessa correspondência; a comparação por semelhança de valores ou ordem de linhas não é suficiente. Movimentos posteriores que tocaram o mesmo saldo produto/lote/localização bloqueiam a reversão até serem compensados primeiro. Uma transferência é revertida como operação única, nunca por uma das pernas isoladamente.


### Eventos offline, idempotência e ordenação

Cada evento offline tem identificador de idempotência estável, hash do payload canónico, versão do payload, dispositivo de origem e sequência monotónica local. Repetições com o mesmo identificador e mesmo hash devolvem o resultado anterior; o mesmo identificador com payload diferente é conflito suspeito, nunca uma actualização silenciosa. A sequência só ordena eventos do mesmo dispositivo; relógios locais não definem ordem global. Conflitos de stock não usam last-write-wins.


### Inventário com corte temporal e ajuste por delta

O livro local recebe `sequencia_livro` monotónica e imutável no instante de confirmação de cada movimento. Datas de dispositivo (`data_operacao`, `created_at`, `source_clock`) são metadados e não definem a ordem do saldo. A sessão regista o watermark no início e no fecho; cada linha de contagem guarda a sequência exacta em que a quantidade física foi registada e o saldo esperado calculado até esse ponto. A divergência é `contada − esperada`. O ajuste aprovado lança apenas esse delta no saldo corrente, sem substituir o saldo pelo snapshot antigo; movimentos ocorridos depois da contagem permanecem preservados.


### Lotes obrigatórios, validade e FEFO (baseline operacional V1.0)

`produtos.exige_lote` controla novas operações: quando activo, toda a nova entrada, saída, transferência, abertura de stock e contagem exige `lote_id`; reversões históricas reproduzem o lote original e não são bloqueadas por alteração posterior desta configuração. A validade é inclusiva até ao fim da data `data_validade`; considera-se vencido quando a data de confirmação local é posterior à data de validade. FEFO é a sugestão/ordem padrão: lotes elegíveis com validade mais próxima primeiro, sem validade depois dos datados, desempate FIFO pela primeira sequência positiva do livro e, por fim, ID estável. Escolha manual fora da ordem FEFO, quando o lote permanece elegível e não vencido, exige autorização específica, motivo e auditoria. Lotes vencidos, bloqueados ou fechados não podem sair por operação normal nem transferência; não existe override genérico para lote vencido na V1.0. Perdas, desperdícios e reversões obedecem à política de saldo não negativo e às respectivas autorizações. A regra usa relógio local no modo offline e não constitui prova temporal inviolável.


### Idempotência e fila offline

`offline_eventos` é uma outbox persistente, não uma segunda fonte de stock. A identidade/hash do evento cobre o envelope semântico completo; repetições idênticas devolvem o resultado anterior, enquanto reutilização de chave ou sequência com conteúdo diferente gera conflito append-only e nunca reaplica efeitos. A ordem é garantida apenas dentro de cada instalação; sequências locais de dispositivos diferentes não são comparáveis. O worker usa lease/token e não ultrapassa evento anterior pendente, falhado ou suspeito.


## Regras vinculativas PO-03 a PO-05 para a modelagem

- Abertura inicial: cada linha com quantidade positiva exige localização física activa pertencente ao armazém da sessão e ao estabelecimento do produto; se a sessão definir sector, a localização pertence a esse sector. Quantidade zero é rejeitada como linha contabilística e não gera movimento. A sessão só confirma com pelo menos uma linha positiva.
- Permissões: atribuições explícitas por capacidade e escopo de estabelecimento, com restrição opcional a armazém/sector; fail-closed; negação explícita prevalece sobre qualquer concessão; nenhuma capacidade crítica é implícita pelo perfil Administrador.
- Segunda aprovação: autoaprovação desactivada; separação de funções para operações críticas definidas no fecho PO-03 a PO-05; limites numéricos não são inventados e automações dependentes permanecem desactivadas enquanto não configuradas.
- A estrutura física tem de garantir correspondência única entre item de abertura positivo e linha saldo_inicial, e a confirmação de sessão/itens/movimentos/vínculos/auditoria ocorre atomicamente.


## Estado de aprovação e baseline de código

A baseline funcional PO-01 a PO-13 está consolidada nos documentos de fecho A–D, PO-03 a PO-05 e E–M. A fundação Room v4 foi observada na branch feat/fase-02-categorias, mas não contém o modelo físico global. Este documento continua a ser proposta técnica: o esquema físico permanece NÃO APROVADO até revisão integrada e aprovação formal.


## Representação física do trânsito — DEC-FIS-TRANSIT-03

O stock expedido fica numa localização lógica exclusiva da transferência dentro de um armazém de sistema do tipo transito_sistema, único por estabelecimento e gerido exclusivamente pela aplicação. A localização tem tipo transito_transferencia, não pertence a sector, não pode ser editada ou reutilizada e não é elegível para movimentos normais, contagens ou disponibilidade física. A expedição movimenta origem física → localização transitória; a recepção movimenta essa localização → destino físico. Ambas as pernas usam o mesmo transferencia_id e o mesmo livro de movimentos. O balde é mostrado separadamente como stock em trânsito, nunca como stock disponível de armazém físico. Na V1.0 a recepção é integral; divergências bloqueiam a recepção até resolução explícita e auditada; recepção parcial não está activa.


## Identificadores físicos — DEC-FIS-ID-01

Todas as entidades de domínio usam PK TEXT UUID canónico e FKs TEXT correspondentes. INTEGER é reservado a quantidades escaladas, sequências, versões, timestamps, contadores e tamanhos. Esta escolha preserva os IDs já existentes no Room v4 (auth_users, stock_categories, stock_sectors e stock_products) e evita reescrever identidade ao introduzir estabelecimentos, armazéns, localizações e movimentos. UUID não define ordem de stock; a sequência do livro continua a ser a única ordenação contabilística local.
