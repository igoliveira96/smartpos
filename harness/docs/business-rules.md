# Regras de negócio do SmartPOS

Este documento registra o comportamento observado nos services, DTOs,
migrations e testes do código atual. Os testes referenciados devem ser executados
para confirmar esse comportamento. Consulte [architecture.md](architecture.md)
e [testing.md](testing.md).

## Usuários, papéis e unidades

- O email do usuário é normalizado (minúsculas, sem espaços nas extremidades)
  e deve ser único. O cadastro exige senha de 15 a 72 caracteres, com limite de
  72 bytes UTF-8. A persistência guarda o hash da senha.
- Papéis e permissões compõem as autoridades do usuário. Papéis têm prefixo
  `ROLE_` nas autoridades do JWT e permissões são deduplicadas. Usuários
  inativos têm as autoridades efetivas vazias quando carregados. A cada requisição
  autenticada, a conta deve existir e estar ativa; as autoridades efetivas são a
  interseção entre JWT e autoridades atuais. Revogações têm efeito imediato e
  novas permissões ficam disponíveis após renovação ou novo login.
- A atribuição de papéis substitui integralmente os papéis anteriores. O DTO
  aceita de 1 a 20 nomes. Os nomes são normalizados e papéis desconhecidos
  impedem a atualização.
- O código da unidade é único, normalizado para maiúsculas e aceita letras,
  números, hífen e sublinhado. A atribuição de unidades substitui todos os
  vínculos anteriores. Um conjunto vazio remove todos os vínculos. Unidades
  ausentes ou inativas impedem a substituição.
- A API administrativa exige `ADMIN`, inclusive produtos, estoque, vendas e
  meios de pagamento. `/api/v1/me` e `/api/v1/me/units` usam o usuário autenticado. Nas alterações de venda, o service também
  exige ator ativo, com vínculo à unidade ou papel `ADMIN`.

**Referências** — `UserService`, `UserRoleService`, `CustomUserDetailsService`,
`UnitService`, `AdminOnly`, `SecurityConfig`, `SaleService.getActor` e DTOs
`CreateUserRequest`, `AssignRolesRequest`, `CreateUnitRequest`, `AssignUnitsRequest`.

## Autenticação e sessões

- Login por email e senha de usuário ativo retorna o par de access token JWT
  e refresh token. Respostas de autenticação e renovação usam `Cache-Control: no-store`.
- Refresh tokens são opacos e persistidos pelo hash. Cada renovação válida
  consome o token apresentado e emite um novo, mantendo a expiração da sessão.
- Reutilizar um refresh token consumido revoga a sessão e invalida seus
  sucessores. Usuário inativo, sessão expirada ou revogada impede renovação.
- A renovação carrega os papéis e permissões atuais do usuário. Logout revoga
  a sessão correspondente e aceita reenvio. A limpeza remove sessões expiradas.
- A renovação é transacional e serializada. Na falha de emissão do JWT,
  o consumo do refresh token e a criação do sucessor são revertidos. A revogação
  por reutilização permanece gravada.

**Referências** — `AuthService`, `JwtService`, `RefreshTokenService`,
`RefreshSessionRepository` e migration `V7`.

A migration `V23` remove a configuração TOTP e os desafios legados, preservando
usuários e sessões de refresh. A remoção é coberta por `RefreshTokenIntegrationTest`.

## Catálogo de produtos e preço por unidade

- O produto é global. Seu SKU é único, normalizado para maiúsculas, sem
  espaços nas extremidades. O código de barras é opcional e único quando informado.
- O preço de venda pertence ao vínculo `UnitProduct`, com até duas casas
  decimais e valor maior ou igual a zero. Existe apenas um vínculo por combinação
  de unidade e produto.
- Criar um vínculo exige unidade e produto ativos. O vínculo e seu estoque
  zerado são criados na mesma transação. A migration `V12` também inicializa
  estoques dos vínculos anteriores à criação da tabela de estoque.
- Atualizar preço ou status preserva o saldo existente. Reativar um vínculo
  exige unidade e produto ativos. Desativar preserva histórico e saldo.
- O `productId` nas rotas de unidade identifica o produto global. A resolução
  do vínculo usa a combinação de `unitId` e `productId`.

**Referências** — `ProductService`, `UnitProductService`, `ProductRequest`,
`AssignUnitProductRequest`, `UpdateUnitProductRequest` e migrations `V10` a `V12`.

## Estoque

- Cada vínculo de produto com unidade possui um único saldo. Quantidades usam
  `BigDecimal` com até três casas decimais, com saldo de zero a `99999999999.999`.
- `ENTRY` exige quantidade positiva, `EXIT` exige negativa e `ADJUSTMENT`
  aceita ambos os sinais como diferença sobre o saldo atual. Quantidade zero
  é inválida.
- Movimentação manual exige unidade, produto e vínculo ativos, motivo e
  responsável identificado pelo JWT. Consultas de saldo e histórico continuam
  disponíveis para itens inativos.
- Saldo e histórico são persistidos na mesma transação. Falha no registro
  reverte o saldo. O controle de versão do estoque protege contra alterações
  simultâneas. Conflito de versão retorna `409` com `CONCURRENT_STOCK_UPDATE`.
- Correções geram novas movimentações. Reenviar uma movimentação manual
  confirmada cria outra movimentação.

**Referências** — `StockService`, `Stock`, `StockMovement`,
`CreateStockMovementRequest`, `GlobalExceptionHandler` e migrations `V12` e `V13`.

## Vendas

### Criação e cálculo de valores

- A venda pertence a uma unidade e possui de 1 a 100 itens, com produtos
  distintos e quantidades positivas. Unidade, produtos e vínculos devem estar
  ativos para criar uma venda nova.
- O backend utiliza preço da unidade, nome e SKU do catálogo e guarda esses
  valores nos itens. Valores monetários usam `BigDecimal` com duas casas
  decimais. O valor bruto de cada linha é arredondado com `HALF_UP`.
- O desconto de item é aplicado ao bruto da linha. O desconto adicional da
  venda é somado aos descontos dos itens. Nenhum desconto é negativo. O desconto
  de item não excede seu bruto e a soma dos descontos não excede o subtotal.
- A criação registra o estado `PENDING`, sem reserva ou baixa de estoque.
  A combinação de unidade e chave de idempotência é única. Reenviar a solicitação
  com o mesmo autor, itens e descontos retorna a venda existente com os preços
  originais. Dados divergentes geram `SALE_IDEMPOTENCY_CONFLICT` (HTTP 409).
  Na disputa simultânea pela mesma chave, uma inserção que viola a restrição
  de unicidade também retorna esse conflito.

### Conclusão e pagamentos

- A transição para `COMPLETED` ocorre a partir de `PENDING`, exige unidade,
  produtos e vínculos ativos e estoque suficiente.
- A soma dos valores aplicados pelos pagamentos equivale ao total da venda.
  Cada valor aplicado é positivo e o meio de pagamento está ativo. Quando
  informado, o valor recebido deve cobrir o aplicado, gerando troco pela
  diferença. Total zero aceita lista de pagamentos vazia.
- A conclusão grava pagamentos, baixa de estoque (`EXIT`) e status em uma
  transação. Se qualquer item falhar, todas as alterações da conclusão são
  revertidas. Repetir a conclusão com os mesmos pagamentos retorna a venda
  existente. Pagamentos divergentes são rejeitados.
- O bloqueio da venda e o controle de versão do estoque protegem contra
  conclusões concorrentes e alterações simultâneas de saldo.

### Cancelamento e devolução integral

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> COMPLETED: concluir
    PENDING --> CANCELED: cancelar
    COMPLETED --> CANCELED: cancelar
    COMPLETED --> REFUNDED: devolver
```

- Cancelar uma venda `PENDING` altera o estado sem movimentar estoque.
  Cancelar uma `COMPLETED` repõe as quantidades e registra `CANCELED`.
- A devolução integral (`refund`) aceita venda `COMPLETED`, repõe todas as
  quantidades e registra `REFUNDED`. `CANCELED` e `REFUNDED` são estados
  terminais. Reenvios da mesma operação terminal retornam a venda existente,
  preservando a reposição única.
- Cancelar e devolver exigem motivo. Reposições preservam itens e pagamentos
  históricos e permitem cadastros inativos, respeitando os limites de saldo.
- Pagamentos e devoluções registram confirmações manuais no SmartPOS. Uma
  integração com cobrança ou estorno em provedor financeiro exigiria novo requisito.

**Referências** — `SaleService`, `SaleRepository`, `Sale`, `SaleItem`,
`SalePayment`, `CreateSaleRequest`, `CompleteSaleRequest`, `ReverseSaleRequest`
e migrations `V15` a `V18`.

## Meios de pagamento

- Código único, normalizado para maiúsculas e sem espaços nas extremidades.
  Nome, código e status são atualizáveis.
- Desativar um meio de pagamento impede novas conclusões que o utilizem,
  preservando registros históricos de vendas.
- A migration `V19` disponibiliza o meio de pagamento `CASH`.

**Referências** — `PaymentMethodService`, `PaymentMethodRequest` e migrations
`V14`, `V19`.

## Onde confirmar as regras

Os testes ficam em [`src/test/kotlin/com/igorgoulart/backend`](../../src/test/kotlin/com/igorgoulart/backend).

| Área | Testes de referência | Cenários exercitados pelos testes existentes |
| --- | --- | --- |
| Usuários | `UserServiceTest` | Cadastro, email único, normalização e hash de senha |
| Papéis e acesso | `UserRoleServiceTest`, `CustomUserDetailsServiceTest`, `SecurityConfigTest` | Substituição, permissões, inatividade e rotas protegidas |
| Unidades | `UnitServiceTest` | Substituição de vínculos e preservação diante de unidade inválida |
| Sessões | `RefreshTokenIntegrationTest` | Rotação, reutilização, expiração, logout, rollback, concorrência e migração V23 |
| Catálogo e estoque | `InventoryIntegrationTest` | Unicidade, saldo inicial, movimentos, saldo insuficiente, rollback e concorrência |
| Vendas e pagamentos | `SaleIntegrationTest` | Cálculo, idempotência, conclusão, cancelamento, devolução e concorrência |

Ao alterar alguma regra, registre o comportamento esperado e os cenários de
erro na tarefa do harness. Atualize este documento junto com o código e os
testes quando houver uma mudança aprovada de comportamento.
