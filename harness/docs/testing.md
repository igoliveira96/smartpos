# Estratégia de testes

- Testes unitários: cubra regras de negócio e casos de erro.
- Testes de integração: cubra contratos HTTP e persistência quando impactados.
- Regressões: reproduza a falha antes da correção, quando viável.
- Testes determinísticos: evite dependência de relógio, rede ou serviços reais
  quando o cenário não exigir essas integrações.
- Não desative verificações para obter sucesso artificial.

Registre aqui a stack e os comandos de testes reais depois de inspecionar
o projeto. O starter chama a tarefa Gradle check: apenas tarefas conectadas
a ela serão executadas.

Os testes de integração selecionam o perfil `dev` explicitamente e requerem
PostgreSQL e Redis locais de teste. `OpenApiDocumentationTest` habilita a
documentação apenas no contexto do teste. `SecurityConfigTest` cobre revogação
imediata, contas inativas/ausentes, novas permissões e documentação desabilitada.
