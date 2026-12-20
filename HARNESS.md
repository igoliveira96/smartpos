# Harness Engineering — SmartPOS

## Objetivo
Criar um ambiente no qual um agente de desenvolvimento recebe tarefas
delimitadas, conhece as regras do projeto, executa verificações e usa os
resultados para corrigir o próprio trabalho.

## Uso no repositório
1. Leia `AGENTS.md` na raiz do SmartPOS.
2. Consulte os documentos em `harness/docs` relevantes para a tarefa.
3. No terminal, a partir da raiz do repositório, execute:
   `bash harness/scripts/validate.sh`
4. Inicie uma sessão do Codex na raiz do projeto, com as permissões
   apropriadas, e solicite a leitura do AGENTS.md e HARNESS.md.

Pré-requisitos: Bash, projeto Gradle com wrapper (`gradlew`),
JDK e dependências compatíveis com o projeto. A tarefa Gradle `check`
precisa estar configurada. O script não instala dependências por conta própria
além do comportamento normal do wrapper/Gradle.

## Fluxo de uma tarefa
1. Consulte a [arquitetura](harness/docs/architecture.md), as
   [regras de negócio](harness/docs/business-rules.md) e a
   [estratégia de testes](harness/docs/testing.md) relevantes para a tarefa.
2. Preencha harness/tasks/TEMPLATE.md e salve uma cópia com nome da tarefa.
3. Solicite ao agente: "Leia as instruções do repositório e implemente a
   tarefa descrita em harness/tasks/<tarefa>.md. Execute a validação e
   informe as evidências, sem fazer commit ou push."
4. Revise a implementação e o resultado dos testes.
5. Se o comportamento estiver correto, aprove a entrega.

O AGENTS.md é um contrato de orientação, não uma fronteira de segurança.
As restrições de execução dependem das permissões do ambiente, e as garantias
técnicas dependem das verificações realmente configuradas.

## Como preencher e manter a documentação

1. Confira `build.gradle.kts`, os perfis da aplicação e o `compose.yaml` para
   identificar tecnologias e integrações. Registre alterações em `architecture.md`.
2. Localize controllers, services, repositórios e entidades da funcionalidade.
   Registre responsabilidades, dependências reais e limites transacionais em
   `architecture.md`.
3. Leia os DTOs, services, restrições das migrations Flyway e testes. Registre
   pré-condições, resultados, erros, transições de estado e comportamento de
   reenvios em `business-rules.md`.
4. Associe cada grupo de regras aos testes existentes. Atualize `testing.md`
   quando houver alterações de ferramentas, ambiente ou comandos de teste.
5. Revise as mudanças documentais junto com o código. Quando uma regra exigir
   mudança de comportamento, registre os critérios de aceitação na tarefa e
   atualize a documentação quando a mudança for aprovada e implementada.

## O que o harness valida
- Existência do Gradle Wrapper.
- Problemas de whitespace nos diffs do Git (quando disponível).
- Arquivos de credenciais locais e chaves privadas versionados.
- Execução de `gradlew check` com propagação do código de falha.

## O que ainda precisa ser configurado
- Testes de arquitetura para os módulos e dependências reais.
- Documentação do ambiente e dos comandos para os testes de integração existentes.
- Lint e análise estática, quando aplicáveis.
- Isolamento do ambiente e gestão de segredos.
- CI com validações obrigatórias antes de merges.
- Avaliações de qualidade do agente, métricas e observabilidade.

Os resultados dependem das verificações e testes efetivamente executados pelo Gradle.

## Próxima etapa
Usar o mapa de arquitetura e as regras de negócio para completar a estratégia
de testes, conferir a cobertura das regras críticas e transformar convenções
arquiteturais em verificações executáveis compatíveis com o projeto.
