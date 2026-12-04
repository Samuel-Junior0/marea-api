# Marea API

API REST do e-commerce **Marea**, responsável por usuários, endereços, categorias, produtos, pedidos, cupons e relatórios.

O projeto usa **Java 21**, **Spring Boot 4.2.0**, **Spring Security** com JWT stateless, **Spring Data JPA**, **Flyway** e **PostgreSQL**. A documentação interativa é gerada com **OpenAPI/Swagger UI**.

> Status: em desenvolvimento. A suíte atual tem **254 testes automatizados**, todos passando com `./mvnw test`.

---

## Sumário

- [Visão geral](#visão-geral)
- [Tecnologias](#tecnologias)
- [Funcionalidades](#funcionalidades)
- [Arquitetura](#arquitetura)
- [Pré-requisitos](#pré-requisitos)
- [Configuração](#configuração)
- [Como executar](#como-executar)
- [Integração com o front-end](#integração-com-o-front-end)
- [Testes](#testes)
- [Autenticação e autorização](#autenticação-e-autorização)
- [Endpoints](#endpoints)
- [Exemplos de uso](#exemplos-de-uso)
- [Formato de erro](#formato-de-erro)
- [Banco de dados e migrations](#banco-de-dados-e-migrations)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Limitações e decisões](#limitações-e-decisões)
- [Licença](#licença)

---

## Visão geral

A Marea API expõe endpoints para:

- cadastro e gerenciamento de usuários (`CLIENTE` e `ADMIN`);
- endereços vinculados a usuários;
- categorias e produtos do catálogo;
- pedidos com itens, cálculo de subtotal/frete/total e controle de status;
- autenticação por e-mail e senha com access token JWT;
- autorização por perfil e por proprietário do recurso.

O catálogo (`GET /api/produtos/**` e `GET /api/categorias/**`) é público. As operações de escrita e as rotas administrativas exigem autenticação e perfil `ADMIN`.

---

## Tecnologias

| Tecnologia | Uso |
|---|---|
| Java 21 | Linguagem e runtime |
| Spring Boot 4.2.0 | Base da aplicação |
| Spring Web MVC | API REST |
| Spring Security | Autenticação e autorização |
| Spring Data JPA / Hibernate | Persistência |
| Flyway | Migrations do banco |
| PostgreSQL / Supabase | Banco de dados principal |
| H2 | Banco em memória nos testes |
| jjwt 0.13.0 | Geração e validação de JWT |
| Springdoc OpenAPI 3.2.1 | Swagger UI e JSON OpenAPI |
| Lombok | Redução de boilerplate |
| Maven Wrapper | Build e execução |

---

## Funcionalidades

- CRUD de categorias, produtos e endereços.
- Cadastro, consulta, atualização e desativação de usuários (não há exclusão de usuário).
- Criação e consulta de pedidos por usuário.
- Consulta administrativa de todos os pedidos.
- Transições de status de pedido com regras de negócio.
- Variações de produto (cor, tamanho, SKU único e estoque próprio).
- Cadastro em rascunho, publicação somente com descrição, imagem, guia de medidas e variação ativa, e despublicação sem desativar o produto.
- Controle de estoque por variação na criação e no cancelamento de pedidos.
- Lock pessimista por variação para impedir venda duplicada em compras simultâneas.
- Idempotência opcional na criação de pedidos via cabeçalho `Idempotency-Key`.
- Cancelamento automático de pedidos `AGUARDANDO_PAGAMENTO` após 24 horas.
- Pedido mínimo configurável: 6 peças **ou** R$ 300.
- Notificação por e-mail a cada mudança de status ou de rastreio (opcional, sem bloquear a transação).
- Endereço principal consistente: o primeiro endereço ativo vira principal e, ao desativar/excluir o principal, outro ativo é promovido.
- Cupons de desconto gerenciados por `ADMIN`, com vigência limitada, limite opcional de usos e desconto percentual ou fixo.
- Relatórios administrativos de vendas, cadastros de clientes e lucro bruto por produto e por período.
- Custo interno do produto (`precoCusto`) congelado no item do pedido para preservar o lucro histórico.
- Soft delete (`ativo = false`) para usuários, endereços, categorias e produtos.
- Exclusão definitiva apenas quando permitido pelas regras de negócio.
- Filtros combináveis por nome, status, período, faixa de preço, entre outros.
- Respostas de erro padronizadas.
- Documentação Swagger com esquema `bearerAuth`.
- Testes de repositório, service, controller e segurança.

---

## Arquitetura

A aplicação segue uma organização em camadas:

```text
Controller  ->  Service  ->  Repository  ->  PostgreSQL
     |             |
     |             +-- Validators / regras de negócio
     +-- DTOs de entrada e saída
```

- **Controllers** recebem as requisições, validam parâmetros e delegam para os services.
- **Services** concentram as regras de negócio e transações.
- **Repositories** usam Spring Data JPA.
- **DTOs** evitam expor entidades JPA diretamente.
- **Security** contém JWT, filtro de autenticação, user details, autorização por proprietário e rate limit de login.

---

## Pré-requisitos

- **JDK 21** instalado.
- **PostgreSQL 15+** ou uma instância **Supabase**.
- Não é necessário instalar Maven: use o wrapper `./mvnw`.

Para os exemplos com `curl`/`jq`, ter essas ferramentas também ajuda, mas é opcional.

---

## Configuração

### 1. Criar o arquivo `.env`

O `application.properties` importa automaticamente um arquivo `.env` na raiz do projeto:

```properties
spring.config.import=optional:file:.env[.properties]
```

Crie o arquivo a partir do exemplo:

```bash
cp .env.example .env
```

Depois preencha os valores reais.

### 2. Variáveis de ambiente

| Variável | Obrigatória | Padrão | Descrição |
|---|---:|---|---|
| `DB_HOST` | Sim | — | Host do PostgreSQL/Supabase |
| `DB_PORT` | Não | `5432` | Porta do banco |
| `DB_NAME` | Não | `postgres` | Nome do banco |
| `DB_USER` | Sim | — | Usuário do banco |
| `DB_PASSWORD` | Sim | — | Senha do banco |
| `DB_SSLMODE` | Não | `disable` (dev) / `require` (prod) | Modo SSL da conexão |
| `DB_SSLROOTCERT` | Não | — | Caminho do CA do PostgreSQL/Supabase para `sslmode=verify-full` |
| `JWT_SECRET` | Sim | — | Segredo HMAC do JWT, com no mínimo **32 bytes** |
| `CORS_ALLOWED_ORIGINS` | Não | `http://localhost:5173,http://localhost:3000` | Origens permitidas, separadas por vírgula |
| `ADMIN_EMAIL` | Não | — | E-mail do primeiro ADMIN criado no bootstrap |
| `ADMIN_PASSWORD` | Não | — | Senha do primeiro ADMIN (mín. 12 caracteres, com maiúscula, minúscula, número e símbolo) |
| `PORT` | Não | `8080` | Porta HTTP da aplicação |
| `SPRING_PROFILES_ACTIVE` | Não | — | Profile ativo (`dev`, `prod`, `test`) |
| `NOTIFICACAO_EMAIL_HABILITADA` | Não | `false` | Habilita o envio de e-mail de status |
| `MAIL_HOST` | Não | `localhost` | Servidor SMTP |
| `MAIL_PORT` | Não | `1025` | Porta SMTP |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | Não | — | Credenciais SMTP |
| `MAIL_FROM` | Não | `nao-responda@marea.local` | Remetente das notificações |
| `MAIL_SMTP_AUTH` / `MAIL_STARTTLS` | Não | `false` | Ajustes de autenticação/TLS do SMTP |

> O segredo JWT é validado na inicialização: se tiver menos de 32 bytes, a aplicação não sobe. Para gerar um segredo forte:
>
> ```bash
> openssl rand -base64 48
> ```

### 3. Profiles

| Profile | Banco | Características |
|---|---|---|
| padrão | PostgreSQL | Flyway ativo, `ddl-auto=validate` |
| `dev` | PostgreSQL | SQL exibido no log |
| `prod` | PostgreSQL | `DB_SSLMODE=require` por padrão, SQL desativado, Swagger desligado e Actuator restrito ao health |
| `test` | H2 em memória | Flyway desativado, `ddl-auto=create-drop` |

> O arquivo `application-dev.properties` está no `.gitignore`; ele existe apenas no ambiente local. Em um clone novo, o profile `dev` funciona com a configuração base e sem o log de SQL.

Exemplos:

```bash
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```

### 4. Primeiro ADMIN

Em bancos novos, o `AdminBootstrap` cria o primeiro usuário `ADMIN` se:

- `ADMIN_EMAIL` e `ADMIN_PASSWORD` estiverem preenchidos;
- ainda não existir nenhum usuário `ADMIN` **ativo**;
- o e-mail informado ainda não pertencer a outro usuário.

A senha precisa ter pelo menos 12 caracteres, com maiúscula, minúscula, número e caractere especial; caso contrário, a aplicação não sobe e informa o requisito. Se as variáveis não forem informadas, o bootstrap é ignorado. O bootstrap **não executa no profile `test`**.

Se todos os ADMIN estiverem desativados, um novo ADMIN pode ser criado informando outro `ADMIN_EMAIL`. Se o e-mail configurado pertencer ao ADMIN inativo, o bootstrap apenas registra um aviso: reative o usuário existente ou use outro e-mail.

> Depois que o primeiro ADMIN existe, novos administradores podem ser criados por `POST /api/usuarios/admins`, que exige um token `ADMIN`.

---

## Como executar

Na raiz do projeto:

```bash
./mvnw spring-boot:run
```

A aplicação sobe em `http://localhost:8080` por padrão.

Para gerar o JAR e executar:

```bash
./mvnw clean package
java -jar target/marea-api-0.0.1-SNAPSHOT.jar
```

### Documentação interativa

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- JSON OpenAPI: `http://localhost:8080/v3/api-docs`
- Health check: `http://localhost:8080/actuator/health`

No Swagger, use o botão **Authorize** e informe apenas o token JWT retornado pelo login.

No profile `prod`, Swagger/OpenAPI ficam desabilitados e o Actuator expõe apenas `/actuator/health`.

---

## Integração com o front-end

O front-end fica no repositório separado `../marea-front-end` e é servido como
arquivos estáticos, sem build. Ele consome esta API via `fetch`.

- Sirva o front em `http://localhost:5173` (porta liberada no CORS padrão) ou
  inclua a origem usada em `CORS_ALLOWED_ORIGINS` e reinicie a API.
- O front lê a URL da API e o telefone do WhatsApp de `<meta>` no `index.html`.
- A autenticação usa `Authorization: Bearer <token>`; o token fica no
  `localStorage` e expira em 30 minutos.
- O front trata o envelope de erro e a paginação descritos neste README.
- Na criação de pedidos, o front envia `Idempotency-Key` e repete a chamada uma
  vez se receber `409`.
- O frete é calculado no front e enviado no campo `frete`; a API continua sendo a
  autoridade sobre estoque, cupom, preço e mínimo do pedido.
- Pagamento não é processado pela API: o pedido é registrado e a confirmação é
  combinada por WhatsApp.

### Imagens de produto

Não existe endpoint de upload nem armazenamento de arquivos na API. O produto
guarda apenas `imagemUrl` (texto, até 500 caracteres), que o front usa
diretamente em uma tag `<img>`:

- em produção, informe uma URL pública HTTPS (Supabase Storage, Cloudflare R2,
  Cloudinary, etc.);
- em desenvolvimento, o front pode servir o arquivo local e o campo recebe um
  caminho relativo, como `img/produtos/blusa-lara-01.webp`;
- a imagem é obrigatória para publicar o produto;
- na atualização (`PUT /api/produtos/{id}`), enviar `imagemUrl` vazia ou omitida
  grava `null` e remove a imagem — envie a URL atual para preservá-la;
- a API não valida se a URL responde; o front usa `img/produto.jpg` como fallback
  quando a imagem quebra.

---

## Testes

A suíte usa JUnit 5, MockMvc, H2 e o profile `test`. Não é necessário configurar PostgreSQL nem `.env` para rodar os testes.

```bash
./mvnw test
```

Cobertura atual:

- testes de repositório;
- testes de service;
- testes de controller com `MockMvc`;
- testes de JWT (claims, expiração e assinatura inválida);
- testes de integração de segurança (401, 403, IDOR, usuário inativo, revogação de token, HSTS e rate limit com IP encaminhado);
- testes de regressão de categorias (busca `IgnoreCase` e cadastro sem descrição);
- testes de variações, publicação, catálogo público (produtos e categorias), pedido mínimo, expiração de pedidos e notificação;
- testes de concorrência de estoque, cancelamento concorrente e idempotência de pedidos;
- testes de endereço principal (primeiro endereço, troca, desativação e exclusão);
- testes de cupons (vigência, limite de usos, desconto e devolução do uso no cancelamento ou na expiração automática);
- testes dos relatórios de vendas, cadastros de clientes e lucros;
- testes de hardening: `Cache-Control` no login/me, CORS sem credenciais e política de senha do bootstrap.

Resultado esperado: **254 testes, 0 falhas**.

---

## Autenticação e autorização

### Login

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "email": "admin@marea.com.br",
  "senha": "sua-senha"
}
```

Resposta `200 OK`:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tipo": "Bearer",
  "expiraEm": "2026-11-27T15:30:00Z",
  "usuario": {
    "id": 1,
    "nome": "Administrador",
    "email": "admin@marea.com.br",
    "tipoPerfil": "ADMIN",
    "ativo": true,
    "criadoEm": "2026-11-27T12:00:00Z",
    "atualizadoEm": "2026-11-27T12:00:00Z"
  }
}
```

### Uso do token

Envie o token no header:

```http
Authorization: Bearer <token>
```

O access token tem validade de **30 minutos**. Não há refresh token: ao expirar, faça login novamente.

### Revogação

Cada usuário possui um campo `token_version`. O valor é incrementado quando:

- a senha é alterada;
- o usuário é desativado.

Tokens antigos passam a ser rejeitados. Usuários inativos também não conseguem autenticar, mesmo com um token ainda não expirado.

### Rate limit

- **Login:** 5 falhas em uma janela de **15 minutos** por combinação de e-mail normalizado + IP. A 6ª tentativa retorna `429 Too Many Requests`; um login bem-sucedido limpa o contador.
- **Cadastro público:** 5 cadastros por IP em **10 minutos**.
- **Troca de senha:** 5 tentativas por usuário em **15 minutos**; uma troca bem-sucedida limpa o contador.

O controle é **em memória e por instância**. Em ambiente com múltiplas instâncias, use Redis/Bucket4j ou solução equivalente.

### Política de senha

- Usuários em geral: **8 a 64 caracteres**, com ao menos uma letra e um número.
- Primeiro `ADMIN` criado pelo bootstrap: mínimo de **12 caracteres**, com maiúscula, minúscula, número e caractere especial.
- Senhas nunca são gravadas em log nem devolvidas em respostas.

### Auditoria

Eventos de segurança são gravados no logger `br.com.marea.api.audit`: login com sucesso/falha, requisições não autenticadas (401), acessos negados (403) e requisições de escrita (`POST`, `PUT`, `PATCH`, `DELETE`) em `/api`. O log contém apenas usuário, método, caminho, status e IP — nunca senha, token ou corpo da requisição.

### Segurança em produção (P0)

- **Segredo JWT:** gere com `openssl rand -base64 48`, guarde em secret manager e nunca versione. A rotação invalida os tokens existentes de forma consciente.
- **TLS/HSTS:** a API não termina TLS. O proxy deve redirecionar `80 -> 443` e enviar `X-Forwarded-Proto: https`; o `SecurityConfig` emite HSTS (1 ano, `includeSubDomains`, `preload`) em requisições seguras.
- **SSL do banco:** `DB_SSLMODE=require` cifra a conexão sem validar o certificado. Para validação completa, use `DB_SSLMODE=verify-full` e `DB_SSLROOTCERT` apontando para o CA do Supabase.
- **IP atrás de proxy:** o profile `prod` usa `server.forward-headers-strategy=framework`. O proxy precisa sobrescrever `X-Forwarded-For`; não exponha a API diretamente com essa estratégia.

### Matriz de acesso

| Recurso | Público | `CLIENTE` | `ADMIN` |
|---|---:|---:|---:|
| `POST /api/auth/login` | Sim | — | — |
| `GET /api/auth/me` | Não | Próprio | Próprio |
| `POST /api/usuarios/clientes` | Sim | — | — |
| `POST /api/usuarios/admins` | Não | Não | Sim |
| `GET /api/usuarios` | Não | Não | Sim |
| `GET /api/usuarios/{id}` | Não | Próprio | Qualquer |
| `PUT /api/usuarios/{id}` | Não | Próprio | Qualquer |
| `PATCH /api/usuarios/{id}/senha` | Não | Próprio | Próprio |
| `PATCH /api/usuarios/{id}/desativar` | Não | Próprio | Qualquer |
| Endereços do usuário | Não | Próprios | Qualquer |
| Pedidos do usuário | Não | Próprios | Qualquer |
| Rotas administrativas de pedidos | Não | Não | Sim |
| Leitura de categorias/produtos | Sim | — | — |
| Escrita de categorias/produtos | Não | Não | Sim |
| Cupons de desconto | Não | Não | Sim |
| Relatórios administrativos | Não | Não | Sim |

> O `ADMIN` tem acesso total. Um `CLIENTE` só acessa recursos vinculados ao próprio `usuarioId`. A alteração de senha é permitida apenas ao próprio usuário, nem mesmo para outro `ADMIN`.

---

## Endpoints

### Paginação

Todas as listagens (`/api/produtos`, `/api/categorias`, `/api/pedidos`, `/api/usuarios`, `/api/usuarios/{id}/pedidos`, `/api/usuarios/{id}/enderecos` e `/api/cupons`) aceitam:

| Parâmetro | Padrão | Descrição |
|---|---|---|
| `page` | `0` | Página, a partir de `0` |
| `size` | `20` | Itens por página, entre `1` e `100` |
| `sort` | depende do recurso | `campo,asc` ou `campo,desc` |

O corpo da resposta é sempre o mesmo envelope:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true,
  "sort": "nome,asc;id,asc"
}
```

Campos ordenáveis por listagem:

- produtos: `id`, `nome`, `preco`, `criadoEm`, `atualizadoEm` (padrão `nome,asc`);
- categorias: `id`, `nome`, `criadoEm`, `atualizadoEm` (padrão `nome,asc`);
- pedidos: `id`, `status`, `total`, `criadoEm`, `atualizadoEm` (padrão `criadoEm,desc`);
- usuários: `id`, `nome`, `email`, `criadoEm`, `atualizadoEm` (padrão `nome,asc`);
- cupons: `id`, `codigo`, `fimEm`, `quantidadeUsada`, `criadoEm`, `atualizadoEm` (padrão `criadoEm,desc`);
- endereços: `id`, `cidade`, `uf`, `criadoEm`, `atualizadoEm` (padrão `criadoEm,desc`).

Quando o campo principal empata, `id` é usado como critério de desempate (`asc`) para manter a paginação determinística; o campo `sort` da resposta reflete a ordenação efetiva.

`page` negativo, `size` fora de `1..100` ou campo/direção de ordenação inválidos retornam `400`.

### Autenticação

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/auth/login` | Público | Autentica e retorna o access token |
| `GET` | `/api/auth/me` | Autenticado | Retorna o usuário do token |

### Usuários

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/usuarios/clientes` | Público | Cadastra um `CLIENTE` |
| `POST` | `/api/usuarios/admins` | `ADMIN` | Cadastra um `ADMIN` |
| `GET` | `/api/usuarios` | `ADMIN` | Lista usuários com filtros |
| `GET` | `/api/usuarios/{id}` | Dono ou `ADMIN` | Busca usuário por ID |
| `PUT` | `/api/usuarios/{id}` | Dono ou `ADMIN` | Atualiza nome, e-mail e telefone |
| `PATCH` | `/api/usuarios/{id}/senha` | Dono | Altera a senha |
| `PATCH` | `/api/usuarios/{id}/desativar` | Dono ou `ADMIN` | Desativa o usuário |
| `PATCH` | `/api/usuarios/{id}/ativar` | `ADMIN` | Reativa um usuário desativado |

Filtros de `GET /api/usuarios`:

- `nome`, `telefone`, `perfil` (`CLIENTE`/`ADMIN`), `ativo`;
- `criadoDe`/`criadoAte` ou `atualizadoDe`/`atualizadoAte` (ISO-8601, sempre em par).

### Endereços

Prefixo: `/api/usuarios/{usuarioId}/enderecos`. Todas as rotas exigem que o solicitante seja o dono do usuário ou `ADMIN`.

| Método | Endpoint | Descrição |
|---|---|---|
| `POST` | `/api/usuarios/{usuarioId}/enderecos` | Cadastra endereço |
| `GET` | `/api/usuarios/{usuarioId}/enderecos` | Lista endereços com filtros |
| `GET` | `/api/usuarios/{usuarioId}/enderecos/{enderecoId}` | Busca endereço |
| `GET` | `/api/usuarios/{usuarioId}/enderecos/principal` | Busca o endereço principal |
| `PUT` | `/api/usuarios/{usuarioId}/enderecos/{enderecoId}` | Atualiza endereço |
| `PATCH` | `/api/usuarios/{usuarioId}/enderecos/{enderecoId}/principal` | Define como principal |
| `PATCH` | `/api/usuarios/{usuarioId}/enderecos/{enderecoId}/ativar` | Ativa endereço |
| `PATCH` | `/api/usuarios/{usuarioId}/enderecos/{enderecoId}/desativar` | Desativa endereço |
| `DELETE` | `/api/usuarios/{usuarioId}/enderecos/{enderecoId}` | Exclui endereço sem pedidos vinculados |

Filtros de listagem: `ativo`, `cep`, `cidade`, `uf`, `criadoDe`/`criadoAte`, `atualizadoDe`/`atualizadoAte`.

### Categorias

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/categorias` | `ADMIN` | Cadastra categoria |
| `GET` | `/api/categorias` | Público | Lista categorias com filtros |
| `GET` | `/api/categorias/{id}` | Público | Busca por ID |
| `GET` | `/api/categorias/slug/{slug}` | Público | Busca por slug |
| `PUT` | `/api/categorias/{id}` | `ADMIN` | Atualiza categoria |
| `PATCH` | `/api/categorias/{id}/ativar` | `ADMIN` | Ativa categoria |
| `PATCH` | `/api/categorias/{id}/desativar` | `ADMIN` | Desativa categoria |
| `DELETE` | `/api/categorias/{id}` | `ADMIN` | Exclui categoria sem produtos |

Filtros de listagem: `nome`, `ativo`, `criadoDe`/`criadoAte`, `atualizadoDe`/`atualizadoAte`.

### Produtos

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/produtos` | `ADMIN` | Cadastra produto |
| `GET` | `/api/produtos` | Público | Lista produtos com filtros |
| `GET` | `/api/produtos/{id}` | Público | Busca por ID |
| `GET` | `/api/produtos/slug/{slug}` | Público | Busca por slug |
| `PUT` | `/api/produtos/{id}` | `ADMIN` | Atualiza produto |
| `PATCH` | `/api/produtos/{id}/publicar` | `ADMIN` | Publica produto com cadastro completo |
| `PATCH` | `/api/produtos/{id}/despublicar` | `ADMIN` | Remove da vitrine sem desativar |
| `PATCH` | `/api/produtos/{id}/ativar` | `ADMIN` | Ativa produto |
| `PATCH` | `/api/produtos/{id}/desativar` | `ADMIN` | Desativa produto |
| `DELETE` | `/api/produtos/{id}` | `ADMIN` | Exclui produto sem itens de pedido |

Filtros de listagem: `nome`, `ativo`, `categoriaId`, `precoMin`/`precoMax` (sempre em par), `criadoDe`/`criadoAte`, `atualizadoDe`/`atualizadoAte`.

Cada produto possui variações com `cor`, `tamanho`, `sku` único e `estoque` próprio. O campo `estoque` do produto é a soma das variações ativas.

O campo opcional `precoCusto` (custo interno) é aceito no cadastro e na atualização por `ADMIN` e usado apenas nos relatórios de lucro. Ele não é exposto nas respostas de produto; na atualização, omiti-lo preserva o valor atual.

Regras de publicação:

- produtos novos nascem como rascunho (`publicado=false`);
- `PATCH /publicar` exige `descricao`, `imagemUrl`, `guiaMedidas` e ao menos uma variação ativa;
- `PATCH /despublicar` remove o produto da vitrine sem desativá-lo: cadastro, estoque e variações são preservados, e o produto pode ser publicado novamente;
- o catálogo público mostra apenas produtos `publicado=true`, `ativo=true` e de categoria ativa;
- categorias inativas também não aparecem no catálogo público (lista, busca por ID e por slug);
- `ADMIN` continua vendo rascunhos, produtos e categorias inativas nas mesmas rotas.

### Pedidos

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/usuarios/{usuarioId}/pedidos` | Dono ou `ADMIN` | Cria pedido |
| `GET` | `/api/usuarios/{usuarioId}/pedidos` | Dono ou `ADMIN` | Lista pedidos do usuário |
| `GET` | `/api/usuarios/{usuarioId}/pedidos/{pedidoId}` | Dono ou `ADMIN` | Busca pedido do usuário |
| `GET` | `/api/pedidos` | `ADMIN` | Lista todos os pedidos |
| `GET` | `/api/pedidos/{id}` | `ADMIN` | Busca pedido por ID |
| `PATCH` | `/api/pedidos/{id}/status` | `ADMIN` | Altera status |
| `PATCH` | `/api/pedidos/{id}/rastreio` | `ADMIN` | Registra código de rastreio |
| `DELETE` | `/api/pedidos/{id}` | `ADMIN` | Exclui pedido cancelado |

Filtros:

- pedidos do usuário: `status`;
- todos os pedidos (`ADMIN`): `status`, `criadoDe`/`criadoAte`, `atualizadoDe`/`atualizadoAte`.

Status possíveis:

```text
AGUARDANDO_PAGAMENTO -> PAGO -> EM_SEPARACAO -> ENVIADO -> ENTREGUE
        |                  |            |
        +------------------+------------+--> CANCELADO
```

Transições permitidas:

- `AGUARDANDO_PAGAMENTO` → `PAGO` ou `CANCELADO`;
- `PAGO` → `EM_SEPARACAO` ou `CANCELADO`;
- `EM_SEPARACAO` → `ENVIADO` ou `CANCELADO`;
- `ENVIADO` → `ENTREGUE` (não pode ser cancelado);
- `ENTREGUE` e `CANCELADO` são estados finais.

Regras principais:

- o pedido precisa ter ao menos um item;
- o pedido mínimo é de **6 peças ou R$ 300** em subtotal (configurável em `app.pedido.minimo-itens` e `app.pedido.minimo-valor`);
- a mesma variação não pode aparecer duas vezes;
- o endereço precisa pertencer ao usuário e estar ativo;
- a variação e o produto precisam estar ativos e publicados, e a variação precisa ter estoque suficiente;
- o estoque é debitado com lock pessimista por variação, em ordem de ID, para impedir que compras simultâneas vendam a mesma unidade;
- o cancelamento também trava o pedido e as variações, restaurando o estoque exatamente uma vez;
- o cabeçalho opcional `Idempotency-Key` evita pedido duplicado em retentativas: a mesma chave, para o mesmo usuário, devolve o pedido já criado sem debitar estoque de novo;
- o preço unitário é copiado do produto no momento da compra;
- o custo unitário interno (`precoCusto`) também é copiado no item, para o relatório de lucros;
- o código do cupom é opcional em `cupomCodigo`; quando informado, é normalizado para maiúsculas e validado quanto a existência, ativação, vigência e limite de usos;
- o desconto é calculado sobre o subtotal e o total passa a ser `subtotal + frete - desconto`; o código e o valor do desconto ficam congelados no pedido;
- cada uso do cupom é contabilizado na criação do pedido e devolvido quando o pedido é cancelado (manualmente ou pela expiração automática);
- os dados de entrega são congelados no pedido no momento da compra: alterações ou a desativação do endereço não mudam o histórico do pedido;
- pedido de outro usuário retorna `404`, sem revelar se o ID existe;
- ao cancelar, o estoque da variação é restaurado;
- pedidos `AGUARDANDO_PAGAMENTO` com mais de 24 horas são cancelados automaticamente a cada 15 minutos, devolvendo o estoque;
- o `ADMIN` pode registrar o código de rastreio; quando a notificação está habilitada, o cliente recebe um e-mail após o commit;
- apenas pedidos `CANCELADO` podem ser excluídos.

### Cupons

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/cupons` | `ADMIN` | Cadastra cupom |
| `GET` | `/api/cupons` | `ADMIN` | Lista cupons com filtros |
| `GET` | `/api/cupons/{id}` | `ADMIN` | Busca cupom por ID |
| `PUT` | `/api/cupons/{id}` | `ADMIN` | Atualiza cupom |
| `PATCH` | `/api/cupons/{id}/ativar` | `ADMIN` | Ativa cupom |
| `PATCH` | `/api/cupons/{id}/desativar` | `ADMIN` | Desativa cupom |
| `DELETE` | `/api/cupons/{id}` | `ADMIN` | Exclui cupom nunca utilizado |

Filtros de listagem: `codigo`, `ativo`, `vigente`, `criadoDe`/`criadoAte`.

Regras principais:

- `codigo` é único sem diferenciar maiúsculas de minúsculas e é armazenado em maiúsculas;
- `tipoDesconto` aceita `PERCENTUAL` (valor de até 100) ou `VALOR_FIXO` (valor em reais);
- `fimEm` é obrigatório e precisa estar no futuro no cadastro/atualização;
- `inicioEm` é opcional; quando informado, precisa ser anterior a `fimEm`;
- `quantidadeMaxima` é opcional: omitido ou `null` significa usos ilimitados até o fim da vigência;
- não é possível reduzir `quantidadeMaxima` abaixo de `quantidadeUsada`;
- cupons já utilizados não podem ser excluídos (podem ser desativados);
- `vigente` indica se o cupom está ativo e dentro do período de vigência.

### Relatórios

Todos os endpoints são exclusivos de `ADMIN` e recebem o período em ISO-8601 via `inicio` e `fim` (instantes UTC).

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/relatorios/vendas` | Consolida vendas, ticket médio, status, evolução diária e produtos mais vendidos |
| `GET` | `/api/relatorios/clientes` | Consolida novos cadastros e a situação atual da base de clientes |
| `GET` | `/api/relatorios/lucros` | Calcula receita, custo, descontos, lucro bruto e margem por produto e por dia |

Regras principais:

- por padrão, vendas e lucros consideram apenas pedidos com status de venda confirmada: `PAGO`, `EM_SEPARACAO`, `ENVIADO` e `ENTREGUE`;
- o parâmetro opcional `status` restringe o relatório a um status específico, inclusive `AGUARDANDO_PAGAMENTO` ou `CANCELADO`;
- `lucroBruto = receitaItens - custoItens - descontos`;
- o frete é informativo e não entra no lucro, pois seu custo não é modelado;
- `margemBrutaPercentual = lucroBruto / receitaItens * 100`;
- o custo usa o `custoUnitario` congelado no item no momento da compra, preservando o histórico;
- no detalhamento por produto, o `lucro` considera a receita e o custo do item; os descontos são do pedido e aparecem nos totais e no consolidado diário;
- `precoCusto` é um campo interno de produto: pode ser enviado por `ADMIN` no cadastro/atualização, mas não é exposto nas respostas públicas de produto.

Exemplo:

```bash
curl -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/relatorios/lucros?inicio=2026-01-01T00:00:00Z&fim=2026-01-31T23:59:59Z"
```

---

## Exemplos de uso

### 1. Login e captura do token

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@marea.com.br","senha":"sua-senha"}' \
  | jq -r '.token')
```

### 2. Consultar o usuário autenticado

```bash
curl http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer $TOKEN"
```

### 3. Cadastrar uma categoria

```bash
curl -X POST http://localhost:8080/api/categorias \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "nome": "Suéteres",
    "slug": "sueteres",
    "descricao": "Roupas de inverno"
  }'
```

### 4. Cadastrar um produto

```bash
curl -X POST http://localhost:8080/api/produtos \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "categoriaId": 1,
    "nome": "Suéter de Lã",
    "slug": "sueter-de-la",
    "descricao": "Suéter macio para o inverno",
    "preco": 199.90,
    "imagemUrl": "https://exemplo.com/sueter.jpg",
    "guiaMedidas": "Tamanhos P, M e G",
    "variacoes": [
      {
        "cor": "Bege",
        "tamanho": "M",
        "sku": "SUETER-BEGE-M",
        "estoque": 10
      }
    ]
  }'
```

Depois de revisar o cadastro, publique o produto:

```bash
curl -X PATCH http://localhost:8080/api/produtos/1/publicar \
  -H "Authorization: Bearer $TOKEN"
```

### 5. Criar um pedido

```bash
curl -X POST http://localhost:8080/api/usuarios/1/pedidos \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: pedido-123" \
  -d '{
    "enderecoId": 1,
    "frete": 19.90,
    "itens": [
      { "variacaoId": 1, "quantidade": 6 }
    ]
  }'
```

Criações bem-sucedidas retornam `201 Created` com o header `Location` apontando para o recurso. Se a mesma `Idempotency-Key` for reutilizada, a API devolve o pedido original sem nova baixa de estoque. Duas requisições simultâneas com a mesma chave podem retornar `409 Conflict` na perdedora; basta repetir a chamada para receber o pedido já criado.

---

## Formato de erro

Erros seguem o mesmo corpo JSON:

```json
{
  "timestamp": "2026-11-27T12:00:00Z",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Um ou mais campos estão inválidos",
  "caminho": "/api/usuarios/clientes",
  "campos": [
    {
      "campo": "email",
      "mensagem": "Informe um e-mail válido"
    }
  ]
}
```

Códigos usados:

| Código | Situação |
|---|---|
| `400` | Dados inválidos, regra de negócio violada ou parâmetro incorreto |
| `401` | Não autenticado, token inválido/expirado ou credenciais inválidas |
| `403` | Autenticado, mas sem permissão para o recurso |
| `404` | Recurso não encontrado |
| `409` | E-mail, CPF, nome ou slug já cadastrado; violação de integridade |
| `429` | Muitas tentativas de login |
| `500` | Erro interno inesperado |

Campos nulos são omitidos das respostas por causa da configuração `spring.jackson.default-property-inclusion=non_null`.

---

## Banco de dados e migrations

As migrations ficam em `src/main/resources/db/migration` e são aplicadas automaticamente pelo Flyway na inicialização.

| Migration | Conteúdo |
|---|---|
| `V1__criar_tabelas.sql` | Cria usuários, endereços, categorias, produtos, pedidos e itens de pedido |
| `V2__criar_tabelas.sql` | Ajusta a coluna `uf` para `VARCHAR(2)` |
| `V3__adicionar_token_version.sql` | Adiciona `token_version` em `usuarios` |
| `V4__produto_variacoes_publicacao.sql` | Cria variações, migra o estoque/itens e adiciona publicação e guia de medidas |
| `V5__idempotencia_pedidos.sql` | Adiciona `idempotency_key` e restrição única por usuário |
| `V6__snapshot_endereco_pedido.sql` | Adiciona o snapshot do endereço de entrega em `pedidos` e preenche os pedidos existentes |
| `V7__codigo_rastreio_pedido.sql` | Adiciona o código de rastreio em `pedidos` |
| `V8__cupons_relatorios_custo.sql` | Cria cupons, adiciona desconto/snapshot do cupom nos pedidos e custo do produto/item para os relatórios |

O Hibernate está configurado com `ddl-auto=validate`: ele apenas valida o schema, não cria tabelas. Em produção, mantenha o Flyway habilitado.

Tabelas principais:

```text
usuarios 1---N enderecos
usuarios 1---N pedidos
pedidos  1---N itens_pedido
produtos 1---N produto_variacoes
produto_variacoes 1---N itens_pedido
categorias 1---N produtos
pedidos  N---1 enderecos
pedidos  N---1 cupons
```

---

## Estrutura do projeto

```text
marea-api/
├── src/main/java/br/com/marea/api/
│   ├── ApiApplication.java
│   ├── config/        # Segurança, OpenAPI e bootstrap do ADMIN
│   ├── controller/    # Endpoints REST
│   ├── dto/           # DTOs de request e response
│   ├── exception/     # Exceções e handler global
│   ├── job/           # Expiração automática de pedidos
│   ├── model/         # Entidades JPA
│   ├── notificacao/   # Eventos e envio de e-mail
│   ├── repository/    # Interfaces Spring Data JPA
│   ├── security/      # JWT, filtro, user details, rate limit e autorização
│   ├── service/       # Regras de negócio
│   └── util/          # Enums, validators e auditoria
├── src/main/resources/
│   ├── application.properties
│   ├── application-dev.properties
│   ├── application-prod.properties
│   └── db/migration/
├── src/test/
│   ├── java/          # Testes automatizados
│   └── resources/application-test.properties
├── docs/              # Documentação complementar
├── .env.example
├── pom.xml
└── mvnw
```

---

## Limitações e decisões

- **Sem refresh token.** O access token vale 30 minutos; após expirar, é necessário fazer login novamente.
- **Sem endpoint de logout.** A API é stateless; a revogação ocorre por `tokenVersion` ao trocar a senha ou desativar o usuário.
- **Rate limit em memória.** Login, cadastro e troca de senha usam contadores por instância. Para múltiplas instâncias, use Redis/Bucket4j.
- **Auditoria em log.** Os eventos de segurança vão para o logger `br.com.marea.api.audit`; a retenção e o envio para um SIEM dependem da infraestrutura.
- **IP do rate limit.** O profile `prod` usa `server.forward-headers-strategy=framework`, então o IP vem do `X-Forwarded-For`. O proxy/load balancer precisa sobrescrever esse header; em desenvolvimento ele não é confiável.
- **HTTPS não é terminado pela aplicação.** Use um proxy reverso/load balancer com TLS em produção.
- **Token no corpo da resposta.** O frontend é responsável por armazenar o token com segurança.
- **Sem upload de imagens.** O produto guarda apenas `imagemUrl`; o arquivo precisa estar hospedado em outro serviço ou ser servido pelo próprio front em desenvolvimento.
- **Sem gateway de pagamento.** A API registra o pedido e controla o status; a cobrança e a confirmação são combinadas fora do sistema (WhatsApp no front atual).
- **Swagger desligado em produção.** O profile `prod` desabilita springdoc; o health check continua público. Se precisar do Swagger em produção, restrinja as rotas por rede.
- **CORS sem credenciais.** A API usa Bearer token, então `allowCredentials=false`; mantenha `CORS_ALLOWED_ORIGINS` restrito às origens reais.
- **Respostas sensíveis sem cache.** `/api/auth/login` e `/api/auth/me` enviam `Cache-Control: no-store` e `Pragma: no-cache`.
- **Primeiro ADMIN via bootstrap.** Sem `ADMIN_EMAIL`/`ADMIN_PASSWORD`, um banco novo fica sem ADMIN, e não há rota pública para criar o primeiro administrador. A senha informada precisa atender à política mínima.
- **Testes com H2.** A suíte não valida o comportamento específico do PostgreSQL; migrations e queries são validadas no ambiente real.
- **Notificação por e-mail é opcional.** Sem SMTP configurado (`NOTIFICACAO_EMAIL_HABILITADA=false`), mudanças de status e de rastreio apenas geram log. O envio ocorre após o commit, com até 3 tentativas, e uma falha não desfaz o pedido. O health check não depende do SMTP (`management.health.mail.enabled=false`), pois o e-mail é best-effort.
- **Expiração de pedidos.** O job roda a cada 15 minutos; o prazo e o intervalo são configuráveis em `app.pedido.expiracao-horas` e `app.pedido.expiracao-intervalo-ms`.
- **Migrations em PostgreSQL.** As migrations `V1`–`V8` foram validadas contra PostgreSQL 17 com Flyway e `ddl-auto=validate`; os testes automatizados usam H2 com `ddl-auto=create-drop`.
- **Custo histórico.** Pedidos anteriores à `V8` ficam com `custoUnitario = 0`, pois o custo não era armazenado; o relatório de lucros é preciso para pedidos criados após a migration.

---

## Licença

Uso interno da Marea.
