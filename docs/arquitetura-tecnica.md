# Arquitetura Técnica — DABOA Kamba Estoques v1.0

**Estado do documento:** Em elaboração  
**Decisão registada:** UI nativa Android com Kotlin + Jetpack Compose  
**Âmbito desta decisão:** escolha da tecnologia de interface  
**Não significa:** autorização para implementar código, criar a base de dados definitiva ou desenvolver telas finais.

## 1. Objetivo

Definir a arquitetura técnica do DABOA Kamba Estoques v1.0 antes de iniciar a implementação. A aplicação deverá ser instalável em Android, funcionar offline, guardar os dados localmente e preservar a integridade das movimentações de estoque, dos inventários e dos registos de auditoria.

## 2. Decisão aprovada: interface Android nativa

Após análise das opções, fica registada a escolha de **Kotlin + Jetpack Compose** para a interface nativa Android.

### Fundamentação

- Integração direta com o ecossistema Android.
- Adequação a uma aplicação offline-first com armazenamento local.
- Integração natural com permissões, ciclo de vida, acessibilidade e componentes Android.
- Menor necessidade de uma ponte JavaScript–Android para executar funções nativas.
- Possibilidade de integrar leitores físicos de códigos de barras e, se aprovado posteriormente, leitura por câmara.

Esta decisão substitui a opção de usar uma interface principal em HTML/CSS/JavaScript dentro de WebView para a versão 1.0. WebView não é considerada inerentemente insegura; simplesmente não apresenta, neste momento, vantagens suficientes para justificar a complexidade adicional de uma ponte entre JavaScript e código nativo.

## 3. Arquitetura proposta

A arquitetura será organizada por responsabilidades, evitando colocar regras de negócio nos ecrãs.

### 3.1 Apresentação

- Kotlin + Jetpack Compose.
- Ecrãs, componentes visuais, navegação e apresentação de estados.
- ViewModels para coordenar o estado da interface.
- StateFlow para expor estados observáveis.
- A camada de apresentação não deverá executar SQL nem calcular diretamente o estoque.

### 3.2 Aplicação

- Casos de uso para operações como registar entrada, saída, transferência, perda, inventário e conferência diária.
- Coordenação das operações e validação do fluxo de aplicação.
- Não deverá depender de componentes visuais.

### 3.3 Domínio

- Entidades e regras centrais do estoque.
- Cálculo do estoque esperado a partir das movimentações registadas.
- Regras de transferência, inventário, diferenças, validades e autorizações.
- Regras independentes da interface e da persistência, sempre que tecnicamente viável.

### 3.4 Dados e persistência

- SQLite local como tecnologia de armazenamento.
- Room como camada de persistência proposta para Android.
- Repositórios para separar os casos de uso dos detalhes de armazenamento.
- Operações de estoque que exijam atomicidade deverão ocorrer em transações de base de dados.

**Nota:** nenhuma base de dados definitiva, tabela, SQL ou versão de esquema foi aprovada ou criada por este documento. O modelo de dados será definido numa etapa própria.

## 4. Tecnologias propostas, ainda sujeitas à consolidação da arquitetura

| Área | Proposta | Estado |
|---|---|---|
| Linguagem | Kotlin | Proposta |
| Interface Android | Jetpack Compose | **Decidido** |
| Persistência local | SQLite | Proposta |
| Acesso à base de dados | Room | Proposta |
| Concorrência assíncrona | Coroutines | Proposta |
| Estado observável | StateFlow | Proposta |
| Navegação | Navigation Compose | Proposta |
| Leitura por câmara | CameraX | Pendente de decisão de âmbito |
| Leitores físicos | Integração Android conforme o equipamento e os contratos identificados | Pendente de levantamento |

A escolha de Jetpack Compose não aprova automaticamente todas as restantes tecnologias da tabela.

## 5. Invariantes operacionais a preservar

1. **Offline-first:** as funções essenciais não poderão depender de internet, servidor, Firebase ou API remota obrigatória.
2. **Fonte do estoque:** o estoque esperado deverá ser calculado a partir das movimentações válidas e registadas, segundo as regras que forem aprovadas no modelo de dados.
3. **Transferência atómica:** débito na origem e crédito no destino deverão ser confirmados juntos numa única transação; se a operação falhar, não poderá ficar parcialmente aplicada.
4. **Inventário:** a diferença entre quantidade física e estoque esperado deverá ser apresentada e registada; não poderá corrigir o estoque automaticamente.
5. **Conferência diária:** diferenças detetadas deverão exigir o fluxo de revisão e autorização definido para o produto.
6. **Auditoria:** operações relevantes deverão preservar registo suficiente para identificar a ação, o responsável, o momento e a justificação aplicável.
7. **Separação de responsabilidades:** os ecrãs não deverão contornar os casos de uso nem executar alterações diretas à base de dados.
8. **Falhas explícitas:** erros de persistência ou validação não deverão ser apresentados como operações concluídas.

Os detalhes e exceções destas invariantes deverão ser formalizados no modelo de dados e nos contratos funcionais antes da implementação.

## 6. Segurança, cópias de segurança e relatórios

- A autenticação e os perfis de acesso deverão ser definidos antes da implementação dos fluxos protegidos.
- Dados locais sensíveis, credenciais e cópias de segurança exigem uma política específica; não se assume que o armazenamento local, por si só, resolva todos os riscos.
- A cópia de segurança e a restauração deverão prever validação do ficheiro, tratamento de erros e proteção contra substituição acidental dos dados.
- Relatórios PDF/CSV, caso confirmados no âmbito funcional, deverão ser gerados localmente sempre que possível e não poderão alterar o estoque.
- A integração com leitores físicos deverá ser especificada sem permitir que uma leitura isolada registe diretamente uma movimentação sem passar pelas validações e confirmações aprovadas.

## 7. Qualidade e testes previstos

A arquitetura deverá permitir testar as regras de domínio e os casos de uso sem depender dos ecrãs. Antes de considerar qualquer funcionalidade concluída, deverão existir testes adequados, incluindo, conforme aplicável:

- validações de entradas e saídas;
- bloqueio de estoque negativo, caso esta regra seja aprovada;
- atomicidade e falhas de transferências;
- diferenças de inventário sem ajuste automático;
- permissões e auditoria;
- persistência após fechar e reabrir a aplicação;
- restauração de cópias de segurança;
- tratamento de erros e concorrência.

A lista final de testes será definida depois de estabilizados os requisitos e o modelo de dados.

## 8. Decisões ainda pendentes

A arquitetura técnica não está finalizada. Ainda será necessário definir e documentar, entre outros pontos:

- versão mínima e versões Android alvo;
- política de utilizadores, autenticação, perfis e permissões;
- tipos de leitores de código de barras que deverão ser suportados;
- se a leitura por câmara integra o âmbito da versão 1.0;
- política de cópias de segurança e restauração;
- estratégia de migrações futuras da base de dados;
- política de exportação e proteção dos relatórios;
- estratégia de testes e critérios de aceitação.

As decisões devem ser tomadas com base nos requisitos e nas restrições reais do produto, sem assumir funcionalidades não aprovadas.

## 9. Compatibilidade Android — recomendação técnica registada

### Versão mínima proposta para a V1

- **Recomendação:** `minSdk = 26` (Android 8.0).
- **Fundamentação:** procura um equilíbrio entre o objetivo de abranger aparelhos antigos e a utilização de bibliotecas Android modernas. Jetpack Compose admite níveis de API inferiores; a compatibilidade final, porém, depende do conjunto concreto de dependências e funcionalidades. Room e as restantes bibliotecas deverão ser fixadas e verificadas antes da implementação.
- **Limite da evidência:** esta é uma decisão de arquitetura documentada, não prova de execução em aparelhos reais. A compatibilidade efetiva continuará sujeita a compilação, testes automatizados e testes em dispositivos/emuladores representativos.
- **Versão-alvo inicial de referência:** `targetSdk = 36` (Android 16), a confirmar no momento de configurar o projeto e rever antes de cada publicação. A versão-alvo não é a versão mínima.
- **Distribuição:** o primeiro canal previsto é APK direto; a futura publicação na Google Play deverá cumprir os requisitos vigentes no momento da submissão.

A recomendação de API 26 privilegia uma base antiga, mas ainda tecnicamente razoável para manutenção. Não se promete suporte universal a todos os dispositivos Android 8.0: leitores, câmaras, desempenho, fabricante e dependências terão de ser verificados.

## 10. Limites de autorização

A autorização atual cobre a elaboração da arquitetura técnica. **Não autoriza**:

- implementação de código;
- criação da base de dados definitiva ou de tabelas SQL;
- desenvolvimento das telas finais;
- declaração de funcionalidades como implementadas, testadas ou homologadas sem evidências.

### Próxima etapa

Continuar a análise e fechar os pontos arquiteturais pendentes. Depois da arquitetura técnica ser revista e aprovada, avançar para o modelo de dados; em seguida, definir a estrutura de pastas. A implementação só poderá começar mediante autorização própria, após as etapas documentais exigidas.
