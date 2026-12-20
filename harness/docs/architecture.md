# Arquitetura do SmartPOS

Este documento descreve a arquitetura observada no código atual. As regras
funcionais estão em [business-rules.md](business-rules.md).

## Estrutura e tecnologias

O SmartPOS é uma aplicação Spring Boot única, organizada em pacotes por
funcionalidade, com uma arquitetura em camadas dentro desses pacotes.

- Kotlin, Java 21 e Gradle Kotlin DSL. O [build.gradle.kts](../../build.gradle.kts)
  define as versões e dependências efetivas.
- Spring MVC e Jakarta Validation para API REST e validação dos DTOs.
- Spring Data JPA/Hibernate e PostgreSQL para persistência. Flyway gerencia o schema.
- Spring Security com JWT e refresh tokens rotativos.
- Redis para cache da consulta de produto por identificador.
- Actuator, Micrometer e OpenTelemetry para observabilidade.

O [compose.yaml](../../compose.yaml) configura PostgreSQL, Redis, Jaeger, Loki,
Alloy e Grafana para execução local. Os perfis `dev` e `prod` ficam em
[`src/main/resources`](../../src/main/resources).

## Pacotes e responsabilidades

Os pacotes estão em
[`src/main/kotlin/com/igorgoulart/backend`](../../src/main/kotlin/com/igorgoulart/backend).
São áreas funcionais do mesmo projeto Gradle.

| Pacote | Responsabilidade | Classes de referência |
| --- | --- | --- |
| `authentication` | Login, JWT, renovação e revogação de sessões | `AuthService`, `JwtService`, `RefreshTokenService`, `JwtAccessFilter` |
| `authorization` | Papéis, permissões e atribuição de papéis | `RoleService`, `PermissionService`, `UserRoleService`, `AdminOnly` |
| `user` | Cadastro e consulta de usuários | `UserService`, `UserRepository`, `User` |
| `unit` | Cadastro de unidades e vínculos com usuários | `UnitService`, `StoreUnit`, `UnitRepository` |
| `product` | Catálogo global, vínculos e preços por unidade | `ProductService`, `UnitProductService`, `UnitProduct` |
| `stock` | Saldo e histórico de estoque | `StockService`, `Stock`, `StockMovement` |
| `sale` | Criação, conclusão, cancelamento e devolução integral de vendas | `SaleService`, `Sale`, `SaleItem`, `SalePayment` |
| `payment` | Cadastro de meios de pagamento | `PaymentMethodService`, `PaymentMethod` |
| `config` | Segurança, cache, Swagger e observabilidade | `SecurityConfig`, `CacheConfig`, `OpenApiConfig` |
| `shared` | Paginação, tratamento de erros e traces | `PageResponse`, `GlobalExceptionHandler`, `ErrorCode`, `Tracing.kt` |

## Fluxo de uma requisição

```mermaid
flowchart LR
    Client[Cliente HTTP] --> Security[Spring Security]
    Security --> Controller[Controller]
    Controller --> Service[Service]
    Service --> Repository[Repository]
    Repository --> DB[(PostgreSQL)]
```

1. `SecurityConfig` valida o acesso à rota e o JWT nas rotas autenticadas.
   `@AdminOnly` restringe os controllers administrativos a `ADMIN`.
   `JwtAccessFilter` consulta a conta e as autoridades atuais, limita as autoridades
   do JWT às que ainda estão vigentes.
2. O controller recebe os parâmetros da rota e os DTOs, aplica validação
   declarativa e delega ao serviço. Nas operações que registram o responsável,
   o identificador é extraído do `sub` do JWT.
3. O service aplica as regras e delimita a transação. Pode consultar ou alterar
   dados de diferentes pacotes quando o caso de uso exige.
4. O repository executa consultas e persistência via Spring Data JPA.
5. O controller devolve DTOs. Exceções tratadas pela aplicação seguem o contrato
   `ProblemDetail` com `ErrorCode`.

## Dependências observadas

| Origem | Destino e motivo |
| --- | --- |
| `authentication` | `user`, para carregar credenciais e permissões e coordenar sessões por usuário |
| `authorization` | `user`, para consultar e substituir papéis |
| `user` | `unit` e `authorization`, pelos relacionamentos de `User` e pelas anotações de acesso |
| `unit` | `user`, para consultar e substituir vínculos de unidades |
| `product` | `unit` e `stock`, para validar a unidade e criar o estoque do vínculo |
| `stock` | `product` e `user`, para identificar o vínculo e o responsável pela movimentação |
| `sale` | `unit`, `user`, `product`, `payment` e `stock`, para coordenar a venda |
| `config` | `authentication`, para configurar segurança e limpeza de sessões |

Controllers administrativos reutilizam `authorization.AdminOnly`. Vários
pacotes reutilizam DTOs e tipos de erro de `shared`, cujo handler também trata
exceções de funcionalidades específicas. Há dependências nos dois sentidos,
inclusive `user`/`unit`, `user`/`authorization` e `product`/`stock`.

Ao desenvolver uma funcionalidade, mantenha o controller responsável pela
interface HTTP e o service responsável pela regra e transação. Reutilize as
entidades, os repositórios e os serviços existentes, considerando o impacto sobre
seus consumidores. Antes de estabelecer novas restrições de dependência,
confirme se são compatíveis com o desenho atual.

## Decisões e mecanismos existentes

| Mecanismo | Finalidade | Referência |
| --- | --- | --- |
| Flyway e `ddl-auto: validate` | Evoluir o schema e verificar o mapeamento JPA | `application.yaml`, `db/migration/` |
| `@Transactional` nos services | Atomicidade dos casos de uso; leituras usam `readOnly` | `UnitProductService`, `StockService`, `SaleService` |
| `@Version` em `Stock` | Detectar alterações concorrentes de saldo | `Stock`, `GlobalExceptionHandler` |
| Bloqueios pessimistas | Serializar alterações de venda, renovação de sessão e operações concorrentes por usuário | `SaleRepository`, `RefreshSessionRepository`, `UserRepository` |
| Cache Redis `productsById` | Cachear consulta por ID e invalidar após atualização de produto | `ProductService`, `CacheConfig` |
| DTOs e paginação | Expor os contratos HTTP e controlar os dados retornados | `dto/`, `PageResponse` |
| OpenAPI | Documentar operações, schemas e requisitos de segurança | `OpenApiConfig`, `OpenApiDocumentationTest`, `README.md` |

Preserve as restrições do banco (unicidade, chaves estrangeiras e `CHECK`) em
alterações de entidades. Crie migrations novas para evolução do schema e
considere os dados existentes.

## Verificação da arquitetura

Os testes atuais de integração, segurança e OpenAPI exercitam diversos fluxos.
Regras de dependência entre pacotes ainda são orientações. O Gradle atual não
configura um teste específico de arquitetura. Para futuras verificações
executáveis, comece pelas responsabilidades de controllers e services,
observando as dependências reais antes de restringi-las.
