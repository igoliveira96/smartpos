# Observabilidade local do SmartPOS

O SmartPOS envia traces ao Jaeger via OpenTelemetry. No perfil `dev`, também grava
logs em `logs/smartpos.log`. O Alloy lê os arquivos `smartpos*.log` desse diretório e envia
as mensagens ao Loki. O Grafana consulta o Loki e oferece links para os traces
na interface do Jaeger.

## Iniciar

Na raiz do projeto, com as variáveis de banco e JWT já configuradas:

```bash
mkdir -p logs
docker compose up -d db redis jaeger loki alloy grafana
SMARTPOS_DEV_DOCS_ENABLED=true ./gradlew bootRun --args='--spring.profiles.active=dev'
```

Na IDE, use a raiz do projeto como diretório de trabalho para que o arquivo de
logs seja criado no diretório compartilhado com o Alloy.

## Consultar logs

Abra http://localhost:3000. Defina `GRAFANA_ADMIN_USER` e uma senha aleatória
em `GRAFANA_ADMIN_PASSWORD` no `.env` antes da primeira inicialização.
Depois disso, as credenciais ficam no volume do Grafana.

A aplicação usa logs sem stack traces e desabilita logs de SQL por padrão.
Os spans manuais registram falhas com mensagens genéricas e preservam a
exceção original para o tratamento interno da aplicação.

O painel **Observabilidade → SmartPOS - Logs** já vem configurado:

http://localhost:3000/d/smartpos-logs/smartpos-logs

Faça uma chamada de login pelo Swagger para gerar novas mensagens. No menu
**Explore**, escolha **Loki**, selecione o modo **Code** e execute:

```logql
{service_name="SmartPOS"}
```

Para procurar uma mensagem:

```logql
{service_name="SmartPOS"} |= "Iniciando autenticação"
```

Para filtrar pelo trace ID:

```logql
{service_name="SmartPOS"} |= "traceId=SEU_TRACE_ID"
```

Para ver apenas erros:

```logql
{service_name="SmartPOS", level="ERROR"}
```

Selecione uma linha de log para abrir seus detalhes. O campo derivado **TraceID**
oferece o link **Abrir trace**, que abre a interface do Jaeger. O trace
precisa existir no Jaeger e o log precisa ter sido emitido dentro de um span.
Logs de inicialização normalmente não têm trace ID.

O link direto evita a incompatibilidade entre o conector do Grafana e a API HTTP
do Jaeger 2.23, que não atende as rotas antigas usadas pelo conector.

## Persistência e diagnóstico

Grafana, Loki e as posições de leitura do Alloy usam volumes do Docker. O Jaeger
continua usando memória; seus traces desaparecem ao reiniciar o container. O
arquivo local de logs tem rotação de 10 MB e limite total de 100 MB para os
arquivos arquivados. O Loki deste ambiente de desenvolvimento não tem retenção
automática configurada.

Os serviços publicados ficam acessíveis apenas pela interface local. As métricas
OTLP permanecem desativadas, pois o Jaeger recebe traces.

```bash
docker compose ps
docker compose logs --tail=100 loki alloy grafana
curl -fsS http://localhost:3100/ready
curl -fsS http://localhost:3000/api/health
```

Se os logs não aparecerem, confirme a existência de `logs/smartpos.log`, o perfil
`dev`, o diretório de trabalho e o intervalo de tempo da consulta. Aguarde alguns
segundos para a coleta. Os arquivos de logs são ignorados pelo Git.

Se o projeto estiver no iCloud Drive (inclusive uma Mesa sincronizada), mantenha
os diretórios `observability` e `logs` baixados no Finder. Arquivos marcados como
`dataless` podem causar `input/output error` dentro dos containers.
