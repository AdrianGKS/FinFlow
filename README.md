# FinFlow API

API REST para controle de finanças pessoais com arquitetura **API-first**, projetada para atender clientes **Web** e **Mobile** a partir de um único núcleo de regras de negócio.

O projeto resolve dores reais da gestão financeira no dia a dia — como cartões de crédito com virada de fatura, compras parceladas com precisão de centavos, transferências sem distorção de gastos e ciclos mensais customizáveis (que não precisam começar no dia 1º).

---

## Principais Funcionalidades

- **Autenticação & Isolamento de Dados:** Cadastro, login e proteção de endpoints com Spring Security e JWT (*OAuth2 Resource Server*), garantindo isolamento total por usuário.
- **Contas e Carteiras:** Gestão de conta corrente, dinheiro, investimentos e benefícios (VR/VA) com cálculo dinâmico de saldo.
- **Cartões de Crédito e Faturas:** Controle de limite, dia de fechamento e vencimento, com criação automática de faturas sob demanda (`ABERTA`, `FECHADA`, `PAGA`).
- **Motor de Transações e Parcelamento:** Lançamentos à vista, compras parceladas vinculadas por `parcelamento_id`, transferências entre contas e pagamento de faturas sem duplicar despesas nos relatórios.
- **Ciclo Mensal Customizável:** Definição do dia de início do mês financeiro (`dia_inicio_ciclo`), ajustando extratos, gráficos e previsões à data de recebimento do usuário.
- **Dashboard Analítico:** Saldo atual consolidado, despesas por categoria e previsão de fechamento do ciclo.

---

## Criar Transações

O `POST /api/transacoes` usa um corpo comum para receitas, despesas e transferências. As referências da movimentação ficam agrupadas em `origem` e `destino`; o parcelamento, quando existir, fica em `parcelamento`.

Para uma despesa lançada no cartão e parcelada:

```json
{
  "tipo": "DESPESA",
  "descricao": "Compra",
  "valor": 120.00,
  "dataTransacao": "2026-04-01",
  "origem": {
    "tipo": "CARTAO",
    "id": "<cartaoId>"
  },
  "categoriaId": "<categoriaId>",
  "parcelamento": {
    "numeroParcelas": 3
  },
  "efetivada": false
}
```

- **Despesa:** exige `origem` do tipo `CONTA` ou `CARTAO`; não usa `destino`.
- **Receita:** exige `destino.contaId`; não usa `origem`.
- **Transferência:** exige `origem` do tipo `CONTA` e `destino.contaId`; não aceita categoria nem parcelamento acima de uma parcela.
- `parcelamento` é opcional; quando omitido, a transação é criada à vista.

## Consultar Transações

O `GET /api/transacoes` retorna uma página do extrato do usuário autenticado. `page`, `size` e `sort` controlam a paginação e a ordenação; a direção é informada em `sort` (por exemplo, `sort=dataEfetivacao,desc`). Por padrão, usa página `0`, tamanho `20` e `dataEfetivacao` em ordem `DESC`. Todos os filtros são opcionais:

| Parâmetro | Descrição |
| --- | --- |
| `dataInicio`, `dataFim` | Período inclusivo de efetivação (`yyyy-MM-dd`) |
| `contaId`, `cartaoId`, `categoriaId` | Identificadores para filtrar a origem ou categoria |
| `tipo` | `RECEITA`, `DESPESA`, `TRANSFERENCIA` ou `PAGAMENTO_FATURA` |
| `efetivada` | `true` para efetivadas ou `false` para previstas |

O usuário não pode ser informado como parâmetro: a consulta sempre limita os resultados ao identificador extraído do JWT autenticado.

## Resumo do Dashboard

O `GET /api/dashboard/resumo?mes=3&ano=2026` retorna as métricas do ciclo financeiro solicitado para o usuário autenticado. A janela é inclusiva e começa no `dia_inicio_ciclo` configurado pelo usuário; quando esse dia não existe no mês, usa-se o último dia do mês. O ciclo termina no dia anterior ao início do ciclo seguinte.

A resposta inclui as datas do ciclo, saldo atual total das contas ativas, receitas e despesas no período, valor agregado das faturas não pagas e a previsão de fechamento (`saldo atual + receitas do ciclo - despesas do ciclo`). Transferências e pagamentos de fatura não entram nos totais de receitas e despesas.

O `GET /api/dashboard/gastos-por-categoria?mes=3&ano=2026` retorna as despesas agrupadas por categoria no mesmo ciclo financeiro. Cada item inclui `categoriaId`, `nome`, `icone`, `cor`, `valorTotal` e `percentual` sobre o total de despesas do ciclo, ordenados do maior gasto para o menor. Despesas sem categoria são agrupadas como `Sem categoria` e incluídas no cálculo dos percentuais.

---

## Stack Tecnológica

| Camada | Tecnologia |
| :--- | :--- |
| **Linguagem & Framework** | Java • Spring Boot 4 |
| **Segurança** | Spring Security • OAuth2 Resource Server (JWT / Nimbus) |
| **Persistência & Migrações** | Spring Data JPA • PostgreSQL 16 • Flyway |
| **Validação & Documentação** | Jakarta Bean Validation • Springdoc OpenAPI (Swagger UI) |
| **Infraestrutura & DevEx** | Docker Compose • Spring Boot Actuator • Lombok |

---

## Decisões Arquiteturais

- **Precisão Monetária (`BigDecimal` / `NUMERIC(15, 2)`):** Nenhum valor financeiro utiliza ponto flutuante (`float`/`double`). Em compras parceladas, o resto da divisão é ajustado automaticamente na 1ª parcela (ex.: R$ 100,00 em 3x gera `33.34`, `33.33` e `33.33`).
- **Livro-Razão Central (*Ledger*):** A tabela `transacoes` centraliza toda movimentação. O saldo de uma conta não é sobrescrito manualmente; ele é calculado a partir de `saldo_inicial` somado às transações efetivadas, evitando inconsistências ao editar ou excluir lançamentos antigos.
- **Integridade no Banco de Dados:** Constraints `CHECK` e índices parciais no PostgreSQL garantem regras estruturais diretamente na camada de dados (como origem exclusiva entre `conta_id` ou `fatura_id` e bloqueio de pagamento duplicado da mesma fatura).
- **Pagamento de Fatura sem Duplicidade:** As compras no cartão são contabilizadas por categoria na fatura; o pagamento da fatura gera um lançamento do tipo `PAGAMENTO_FATURA` que debita a conta corrente sem somar novamente como despesa nos gráficos.

---

## Modelagem de Dados (DER)

```mermaid
erDiagram
    usuarios ||--o{ contas : possui
    usuarios ||--o{ cartoes_credito : possui
    usuarios ||--o{ categorias : possui
    usuarios ||--o{ transacoes : realiza
    cartoes_credito ||--o{ faturas : gera
    contas ||--o{ transacoes : origem_ou_destino
    faturas ||--o{ transacoes : agrupa_ou_quitada_por
    categorias ||--o{ transacoes : classifica

    usuarios {
        uuid id PK
        varchar nome
        varchar email UK
        varchar senha_hash
        smallint dia_inicio_ciclo
    }

    contas {
        uuid id PK
        uuid usuario_id FK
        varchar nome
        varchar tipo
        numeric saldo_inicial
        boolean ativa
    }

    cartoes_credito {
        uuid id PK
        uuid usuario_id FK
        varchar nome
        numeric limite
        smallint dia_fechamento
        smallint dia_vencimento
        boolean ativo
    }

    faturas {
        uuid id PK
        uuid cartao_id FK
        smallint mes_referencia
        smallint ano_referencia
        date data_fechamento
        date data_vencimento
        varchar status
    }

    categorias {
        uuid id PK
        uuid usuario_id FK
        varchar nome
        varchar tipo
        varchar icone
        varchar cor
        boolean ativa
    }

    transacoes {
        uuid id PK
        uuid usuario_id FK
        uuid conta_id FK
        uuid conta_destino_id FK
        uuid fatura_id FK
        uuid fatura_paga_id FK
        uuid categoria_id FK
        varchar tipo
        varchar descricao
        numeric valor
        date data_transacao
        date data_efetivacao
        boolean efetivada
        uuid parcelamento_id
        smallint numero_parcela
        smallint total_parcelas
    }
```

---

## Como Executar Localmente

### Pré-requisitos

* JDK 27
* Maven 4.0
* Docker e Docker Compose

### Passo a passo

1. **Clone o repositório:**
```bash
git clone https://github.com/SEU_USUARIO/finflow-api.git
   cd finflow-api

```


2. **Suba o banco de dados PostgreSQL via Docker:**
```bash
docker compose up -d
```


3. **Execute a aplicação:**
```bash
./mvnw spring-boot:run
```
* _No Windows PowerShell/CMD, utilize .\mvnw.cmd spring-boot:run._
* _O Flyway aplicará automaticamente as migrations em src/main/resources/db/migration na inicialização._


4. **Acesse a documentação interativa (Swagger UI):**
```text
http://localhost:8080/swagger-ui.html
```



### Variáveis de Ambiente

A aplicação possui valores padrão para desenvolvimento local, mas pode ser configurada via variáveis de ambiente (ideal para produção):

| Variável | Descrição | Padrão Local |
| --- | --- | --- |
| `PORT` | Porta HTTP da API | `8080` |
| `DB_HOST` | Host do PostgreSQL | `localhost` |
| `DB_PORT` | Porta do PostgreSQL | `5433` |
| `DB_NAME` | Nome do banco de dados | `finflow_db` |
| `DB_USER` | Usuário do banco | `finflow_user` |
| `DB_PASSWORD` | Senha do banco | `finflow_pass` |
| `JWT_SECRET` | Chave secreta para assinatura JWT | *(chave local de dev)* |
| `JWT_EXPIRATION_MS` | Tempo de expiração do token em ms | `86400000` (24h) |

---

## Roadmap de Implementação

* [x] Modelagem de dados e migration inicial com Flyway (`V1`)
* [x] Infraestrutura local com Docker Compose e PostgreSQL
* [ ] **Fase 1:** Entidades JPA, tratamento global de erros (`ProblemDetail`) e autenticação JWT
* [ ] **Fase 2:** CRUD de Contas (com saldo calculado), Categorias e Cartões de Crédito
* [ ] **Fase 3:** Motor de Transações, parcelamento, virada de fatura e testes unitários
* [ ] **Fase 4:** Dashboard do ciclo mensal, extrato paginado e deploy em nuvem
* [ ] **Fase 5:** Frontend Web (Dashboard, Extrato e Faturas)
* [ ] **Fase 6:** App Mobile (React Native / Expo) focado em lançamento rápido

---

## Fluxo de Versionamento (Git)

O projeto segue um fluxo simples baseado em branches curtas (**GitHub Flow**):

- `main`: branch principal, sempre estável e pronta para execução.
- `feat/*`, `fix/*`, `test/*`, `docs/*`: branches criadas diretamente a partir da `main` e integradas de volta via Pull Request após validação, seguindo [Conventional Commits](https://www.conventionalcommits.org/).
