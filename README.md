# SmartPOS

Backend em Kotlin, Spring Boot e Java 21, com PostgreSQL, autenticação JWT e
observabilidade local com OpenTelemetry, Jaeger, Grafana, Loki e Alloy.

## Executar localmente

Copie `.env.example` para `.env` e preencha `DB_PASSWORD` e
`GRAFANA_ADMIN_PASSWORD` com senhas aleatórias diferentes. Crie `.env.local` com
`JWT_SECRET`, gerada com `openssl rand -base64 32`.
Mantenha esses arquivos locais, fora do Git.

```bash
mkdir -p logs
docker compose up -d db redis jaeger loki alloy grafana
./gradlew bootRun --args='--spring.profiles.active=dev'
```

No perfil `dev`, a API fica restrita a `127.0.0.1:8080`. A documentação Swagger
fica desabilitada por padrão. Para habilitá-la apenas no ambiente local, use
`SMARTPOS_DEV_DOCS_ENABLED=true` ao iniciar a aplicação.

- API e Swagger, quando habilitado: http://localhost:8080/swagger
- Logs no Grafana: http://localhost:3000/d/smartpos-logs/smartpos-logs
- Traces no Jaeger: http://localhost:16686 (serviço `SmartPOS`)

Use as credenciais configuradas para o Grafana antes da criação do volume.
Consulte [observabilidade local](observability/README.md) para mais detalhes.

## Produção

O perfil padrão é `prod`, com HTTPS obrigatório na porta 8080 e documentação
OpenAPI desabilitada. Configure `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`,
`TLS_KEY_STORE` (caminho do keystore PKCS#12, por exemplo
`file:/run/secrets/smartpos.p12`) e `TLS_KEY_STORE_PASSWORD` pelo ambiente ou
por um gerenciador de segredos. O keystore deve conter a chave privada e a cadeia
de certificados do servidor. Use uma conexão TLS também para os serviços externos
conforme o ambiente de implantação. O perfil `dev` destina-se à execução local.

As autoridades efetivas de cada requisição autenticada são a interseção das
permissões do JWT com os papéis e permissões atuais no banco. A remoção de acesso
administrativo tem efeito imediato; a conta inexistente ou inativa recebe `401`.
Novas permissões exigem renovação do token ou novo login.

## Testes

```bash
./gradlew test
```

## Padrão de documentação da API

O Swagger está disponível em `/swagger` e o contrato OpenAPI em `/v3/api-docs`
no perfil `dev` quando habilitada explicitamente. A documentação usa inglês, como os nomes dos recursos da API.

- Todo controller declara uma `@Tag` com nome e descrição do recurso.
- Toda operação declara `@Operation` com identificador estável, resumo no
  infinitivo e descrição do comportamento, regras relevantes e requisito de acesso.
- Toda operação declara a resposta de sucesso e os erros aplicáveis em
  `@ApiResponses`. Respostas de erro comuns ficam em `OpenApiConfig` e são
  referenciadas por `#/components/responses/...`.
- Erros tratados pela aplicação usam `application/problem+json` e o schema
  `ApiProblem`. Erros de autenticação e autorização gerados pelos filtros de
  segurança são documentados sem corpo.
- Parâmetros de rota têm descrição e exemplo. O principal autenticado fica oculto.
- DTOs e seus campos têm `@Schema` com descrição e exemplos quando aplicável.
  Restrições de validação continuam nas anotações Jakarta Validation; senhas são
  documentadas como `writeOnly`.
- O Bearer JWT é o requisito global. Operações públicas declaram
  `@SecurityRequirements` vazio para remover esse requisito.

Ao adicionar ou alterar endpoints, atualize também o contrato e os testes de
documentação para manter respostas, schemas e segurança consistentes.

## Autenticação e sessões

`POST /api/v1/auth/login` valida o email e a senha e retorna o par de tokens.
Os endpoints de refresh e logout mantêm o gerenciamento das sessões.

A migration Flyway `V23` remove a configuração de TOTP e os desafios antigos.
Usuários e sessões de refresh existentes são preservados, inclusive revogações.

## Produtos e estoque

Todos os endpoints abaixo exigem Bearer JWT com o papel `ADMIN`. O contrato,
os exemplos e os erros estão disponíveis no Swagger em `/swagger` quando habilitado no perfil `dev`.

| Método | Rota | Operação |
| --- | --- | --- |
| POST / GET | `/api/v1/products` | Criar produto / listar catálogo |
| GET / PUT | `/api/v1/products/{productId}` | Consultar / substituir dados do produto |
| POST / GET | `/api/v1/units/{unitId}/products` | Vincular produto / listar produtos da unidade |
| GET / PUT | `/api/v1/units/{unitId}/products/{productId}` | Consultar vínculo / substituir preço e status |
| GET | `/api/v1/units/{unitId}/products/{productId}/stock` | Consultar saldo |
| POST / GET | `/api/v1/units/{unitId}/products/{productId}/stock/movements` | Registrar movimentação / consultar histórico |

O `productId` das rotas identifica o produto do catálogo compartilhado. O vínculo
define o preço e o status por unidade e cria o estoque zerado na mesma transação.
As migrations também inicializam o estoque de vínculos que já existiam.

As listagens aceitam `page` (a partir de zero) e `size` (de 1 a 100, padrão 20).
Retornam `items`, `page`, `size`, `totalElements` e `totalPages`.

Para registrar uma entrada, envie ao endpoint de movimentações:

```json
{
  "type": "ENTRY",
  "quantity": 10.500,
  "reason": "Recebimento inicial"
}
```

`ENTRY` recebe quantidade positiva, `EXIT` negativa e `ADJUSTMENT` a diferença
positiva ou negativa encontrada na contagem. Quantidade zero e saldo final
negativo são rejeitados. Quantidades permitem até três casas decimais; preços,
até duas. O responsável é obtido do JWT e não pode ser definido pelo cliente.

Saldo e histórico são gravados na mesma transação. Conflitos de versão retornam
`409` com o código `CONCURRENT_STOCK_UPDATE`: consulte o saldo novamente antes
de decidir pelo reenvio. Movimentações não possuem endpoints de edição ou exclusão;
correções são novas movimentações. Não há deduplicação de requisições: reenviar
uma movimentação já confirmada registra outra movimentação.

Unidade, produto e vínculo precisam estar ativos para movimentar o estoque.
A desativação preserva o saldo e permite consultar o histórico.

## Vendas e meios de pagamento

Todos os endpoints abaixo exigem Bearer JWT com o papel `ADMIN`.

| Método | Rota | Operação |
| --- | --- | --- |
| POST / GET | `/api/v1/payment-methods` | Criar / listar meios de pagamento |
| GET / PUT | `/api/v1/payment-methods/{methodId}` | Consultar / substituir código, nome e status |
| POST / GET | `/api/v1/units/{unitId}/sales` | Criar venda pendente / listar vendas |
| GET | `/api/v1/units/{unitId}/sales/{saleId}` | Consultar venda, itens e pagamentos |
| POST | `/api/v1/units/{unitId}/sales/{saleId}/complete` | Concluir venda e baixar estoque |
| POST | `/api/v1/units/{unitId}/sales/{saleId}/cancel` | Cancelar venda pendente ou concluída |
| POST | `/api/v1/units/{unitId}/sales/{saleId}/refund` | Registrar devolução integral de venda concluída |

As listagens usam `page` e `size` com os mesmos limites de produtos e estoque.
O cadastro de uma venda recebe `idempotencyKey`, `items` (com `productId`,
`quantity` e desconto opcional por item) e `discount` opcional para a venda.
Preços, nomes e SKUs são copiados do catálogo da unidade. O backend calcula os
totais e cria a venda como `PENDING`, sem reservar nem baixar estoque.
O desconto armazenado no cabeçalho soma os descontos dos itens e o da venda.
Reenviar os mesmos dados e autor com a mesma chave na unidade retorna a venda
existente; dados diferentes geram `409` com `SALE_IDEMPOTENCY_CONFLICT`.

A conclusão recebe `payments`, com `paymentMethodId`, `amount` e
`receivedAmount` opcional por pagamento. A soma dos valores aplicados (`amount`)
deve corresponder ao total; `receivedAmount - amount` representa o troco.
Uma venda com total zero aceita pagamentos vazios. Pagamentos e baixa de estoque
são confirmados juntos, alterando o status para `COMPLETED`. Reenvios idênticos
da conclusão preservam os registros existentes.

Cancelamento e devolução recebem `reason`. Cancelar uma venda `PENDING` não
movimenta estoque; cancelar uma `COMPLETED` repõe todas as quantidades e registra
`CANCELED`. A devolução integral aceita apenas `COMPLETED`, repõe todas as
quantidades e registra `REFUNDED`. Ambas preservam itens e pagamentos e aceitam
reenvios sem duplicar reposições. Reposições permitem cadastros inativos.
Os responsáveis são obtidos do JWT. Os pagamentos são confirmados manualmente;
esses endpoints não cobram nem estornam valores em provedores financeiros.
