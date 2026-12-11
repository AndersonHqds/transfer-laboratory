# Financial Core Lab

Laboratório para experimentar uma arquitetura de transferências internas com três serviços independentes:

- `transfer-service`: ciclo de vida das transferências, em evolução no laboratório.
- `wallet-service`: saldos e movimentações financeiras, em evolução no laboratório.
- `account-service`: identidade e ciclo de vida cadastral das contas, implementado integralmente nesta V0.

O Account Service não armazena saldo e não executa movimentações financeiras.

## Stack

- Java 21
- Kotlin 2.1.21
- Spring Boot 3.5.16
- Gradle 8.10 com Kotlin DSL
- PostgreSQL 17 (`postgres:17-alpine`)
- Spring Web MVC, Data JPA, Validation, Actuator e Micrometer
- Flyway
- JUnit 5 e Testcontainers
- Docker Compose

## Pré-requisitos

- JDK 21 disponível em `JAVA_HOME`
- Docker Desktop ou Docker Engine com o plugin Compose
- `curl` para os exemplos de verificação

Não é necessário instalar Gradle: o repositório inclui o Gradle Wrapper.

## Início rápido

```bash
cp .env.example .env
set -a
source .env
set +a

docker compose up -d --wait
docker compose ps
```

O container cria `transfer_db`, `wallet_db` e `account_db`, cada uma com usuário próprio. O script de inicialização roda somente quando o volume está vazio. Se nomes ou credenciais forem alterados depois da primeira execução, recrie conscientemente o volume com `docker compose down -v`; esse comando apaga os dados locais.

## Executar os serviços

Use terminais separados. O profile `local` é o padrão.

```bash
./gradlew :wallet-service:bootRun
```

```bash
./gradlew :account-service:bootRun
```

```bash
./gradlew :transfer-service:bootRun
```

| Serviço | Porta |
| --- | --- |
| transfer-service | `8080` |
| wallet-service | `8081` |
| account-service | `8082` |

## Health, info e métricas

```bash
curl --fail http://localhost:8080/actuator/health
curl --fail http://localhost:8081/actuator/health
curl --fail http://localhost:8082/actuator/health

curl --fail http://localhost:8080/actuator/info
curl --fail http://localhost:8081/actuator/info
curl --fail http://localhost:8082/actuator/info

curl --fail http://localhost:8080/actuator/metrics
curl --fail http://localhost:8081/actuator/metrics
curl --fail http://localhost:8082/actuator/metrics
```

O profile `local` produz logs JSON no formato Logstash.

## Testes e build

Os testes usam containers PostgreSQL temporários; o Docker precisa estar disponível.

```bash
./gradlew test
./gradlew build
```

Por módulo:

```bash
./gradlew :account-service:test
./gradlew :transfer-service:test
./gradlew :wallet-service:test
```

Os testes do Account Service cobrem criação, consultas, duplicidade, criação concorrente, transições de estado, validação, PostgreSQL, Flyway e health.

## Account Service API

Defina a URL base para os exemplos:

```bash
ACCOUNT_API=http://localhost:8082
```

### Criar uma conta

```bash
curl --fail-with-body \
  -X POST "$ACCOUNT_API/v1/accounts" \
  -H 'Content-Type: application/json' \
  -d '{"userId":"550e8400-e29b-41d4-a716-446655440000"}'
```

A resposta é `201 Created`, com header `Location`. Repetir o request para o mesmo usuário retorna `409 Conflict`.

### Consultar pelo ID da conta

```bash
ACCOUNT_ID=a8b92f10-4c33-4d21-9a85-123456789abc
curl --fail-with-body "$ACCOUNT_API/v1/accounts/$ACCOUNT_ID"
```

### Consultar pelo userId

```bash
USER_ID=550e8400-e29b-41d4-a716-446655440000
curl --fail-with-body "$ACCOUNT_API/v1/accounts/users/$USER_ID"
```

### Bloquear

```bash
curl --fail-with-body -X POST "$ACCOUNT_API/v1/accounts/$ACCOUNT_ID/block"
```

### Desbloquear

```bash
curl --fail-with-body -X POST "$ACCOUNT_API/v1/accounts/$ACCOUNT_ID/unblock"
```

### Encerrar

```bash
curl --fail-with-body -X POST "$ACCOUNT_API/v1/accounts/$ACCOUNT_ID/close"
```

Somente `ACTIVE` pode ir para `BLOCKED`, somente `BLOCKED` pode voltar para `ACTIVE`, e contas `ACTIVE` ou `BLOCKED` podem ir para `CLOSED`. Uma conta encerrada não pode ser reativada.

O encerramento é exclusivamente cadastral: o Account Service não consulta saldo, não liquida valores e não chama o Wallet Service.

### Formato de erro

```json
{
  "code": "ACCOUNT_NOT_FOUND",
  "message": "Account not found",
  "timestamp": "2026-11-09T12:00:00Z"
}
```

Os status usados são `400` para requests inválidos, `404` para conta inexistente, `409` para duplicidade ou transição inválida e `500` para erros inesperados.

## Integração com o Transfer Service

O contrato obrigatório para descobrir a conta de origem é:

```text
GET http://localhost:8082/v1/accounts/users/{userId}
```

Configure a URL base no ambiente do Transfer Service:

```bash
export ACCOUNT_SERVICE_BASE_URL=http://localhost:8082
```

O `userId` deve ser o UUID extraído do contexto de autenticação pelo Transfer Service. O Account Service não implementa autenticação ou gerenciamento de usuários.

## Seed local opcional

O seed é exclusivo do profile `local`, fica desativado por padrão e exige configuração explícita:

```bash
ACCOUNT_SEED_ENABLED=true ./gradlew :account-service:bootRun
```

Ele é idempotente e cria três contas `ACTIVE`, sem saldos:

| Nome | Account ID | User ID |
| --- | --- | --- |
| Alice | `11111111-1111-4111-8111-111111111111` | `aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1` |
| Bob | `22222222-2222-4222-8222-222222222222` | `bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb2` |
| Carol | `33333333-3333-4333-8333-333333333333` | `cccccccc-cccc-4ccc-8ccc-ccccccccccc3` |

## Variáveis de ambiente

| Variável | Padrão | Uso |
| --- | --- | --- |
| `POSTGRES_PORT` | `5432` | Porta publicada pelo Compose |
| `POSTGRES_ADMIN_DB` | `postgres` | Base administrativa |
| `POSTGRES_ADMIN_USER` | `postgres_admin` | Usuário administrativo |
| `POSTGRES_ADMIN_PASSWORD` | `admin_local_password` | Senha administrativa local |
| `TRANSFER_DB_NAME` | `transfer_db` | Base do transfer-service |
| `TRANSFER_DB_USER` | `transfer_user` | Usuário do transfer-service |
| `TRANSFER_DB_PASSWORD` | `transfer_local_password` | Senha do transfer-service |
| `TRANSFER_DB_URL` | `jdbc:postgresql://localhost:5432/transfer_db` | JDBC URL do transfer-service |
| `TRANSFER_SERVICE_PORT` | `8080` | Porta do transfer-service |
| `WALLET_DB_NAME` | `wallet_db` | Base do wallet-service |
| `WALLET_DB_USER` | `wallet_user` | Usuário do wallet-service |
| `WALLET_DB_PASSWORD` | `wallet_local_password` | Senha do wallet-service |
| `WALLET_DB_URL` | `jdbc:postgresql://localhost:5432/wallet_db` | JDBC URL do wallet-service |
| `WALLET_SERVICE_PORT` | `8081` | Porta do wallet-service |
| `ACCOUNT_DB_NAME` | `account_db` | Base do account-service |
| `ACCOUNT_DB_USER` | `account_user` | Usuário do account-service |
| `ACCOUNT_DB_PASSWORD` | `account_local_password` | Senha do account-service |
| `ACCOUNT_DB_URL` | `jdbc:postgresql://localhost:5432/account_db` | JDBC URL do account-service |
| `ACCOUNT_SERVICE_PORT` | `8082` | Porta do account-service |
| `ACCOUNT_SERVICE_BASE_URL` | `http://localhost:8082` | URL para integração do transfer-service |
| `ACCOUNT_SEED_ENABLED` | `false` | Habilita o seed no profile local |
| `WALLET_SERVICE_BASE_URL` | `http://localhost:8081` | URL do wallet-service |
| `WALLET_CONNECT_TIMEOUT` | `2s` | Timeout de conexão do RestClient |
| `WALLET_READ_TIMEOUT` | `5s` | Timeout de leitura do RestClient |
| `LOGGING_STRUCTURED_FORMAT` | `logstash` | Formato dos logs locais |
| `SPRING_PROFILES_ACTIVE` | `local` | Profile Spring ativo |

Se `POSTGRES_PORT` for alterada, ajuste também as três JDBC URLs.

## Estrutura

```text
financial-core-lab/
├── build.gradle.kts
├── settings.gradle.kts
├── docker-compose.yml
├── docker/postgres/init-databases.sh
├── gradle/wrapper/
├── transfer-service/
├── wallet-service/
└── account-service/
    ├── build.gradle.kts
    └── src/
        ├── main/
        │   ├── kotlin/com/financiallab/account/
        │   │   ├── config/
        │   │   ├── controller/
        │   │   ├── dto/
        │   │   ├── entity/
        │   │   ├── exception/
        │   │   ├── repository/
        │   │   └── service/
        │   └── resources/db/migration/
        └── test/kotlin/com/financiallab/account/
```

## Fora do escopo do Account Service

Saldo, reservas, transferências, débito, crédito, ledger, idempotência financeira, locks financeiros, reconciliação, workers, mensageria, autenticação, gateway e integrações externas permanecem fora deste serviço.
