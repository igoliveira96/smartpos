# Instruções para agentes de desenvolvimento

## Contexto
Este é um projeto Kotlin + Spring Boot. Antes de implementar qualquer tarefa,
inspecione a estrutura real do repositório, suas dependências e os padrões já
adotados. Não presuma que uma arquitetura proposta já foi implementada.

Leia `HARNESS.md`, as regras relevantes em `harness/docs/` e as instruções
locais de cada diretório em que precisar trabalhar.

## Fluxo obrigatório de trabalho
1. Entenda o requisito, o escopo, os critérios de aceitação e o estado do Git.
2. Localize os arquivos relevantes. Identifique dependências e impactos.
3. Para tarefas complexas, apresente um plano antes de alterações extensas.
4. Faça a menor alteração coerente com a arquitetura existente.
5. Crie ou atualize testes que cubram o comportamento alterado.
6. Execute `bash harness/scripts/validate.sh` e examine o resultado.
7. Corrija falhas causadas pela tarefa e repita a validação.
8. Resuma mudanças, comandos executados, resultados e limitações.

## Limites
- Não altere requisitos, contratos públicos ou dependências sem justificativa.
- Não apague testes, desative verificações ou enfraqueça segurança para passar.
- Não sobrescreva trabalho não relacionado nem reverta mudanças de terceiros.
- Não leia, registre ou publique credenciais e dados sensíveis desnecessários.
- Não faça commit, push, deploy ou alteração em produção sem autorização.
- Não afirme que um teste passou se ele não foi executado com sucesso.

## Definição de pronto
- Critérios de aceitação atendidos e evidenciados.
- Testes relevantes implementados e executados.
- Validação automatizada OK, ou bloqueio documentado explicitamente.
- Mudanças revisadas, sem alterações não relacionadas.
