# Sistema de Pedidos API

API REST para gerenciamento de pedidos, construída como projeto de estudos e portfólio. A aplicação cobre o ciclo completo de uma compra, do pedido pendente à entrega ou cancelamento, com regras de negócio, controle de acesso por perfil e autenticação segura.

O front-end que consome esta API está disponível em [SistemaPedidosWeb](https://github.com/carloseduardoscc/SistemaPedidosWeb).

<img width="1820" height="2115" alt="Opera Instantâneo_2026-12-10_150050_localhost" src="https://github.com/user-attachments/assets/9e1806e2-a11d-4c6e-a248-d0b466998799" />
<img width="870" height="338" alt="Screenshot 2026-12-10 160354" src="https://github.com/user-attachments/assets/e148202b-22e8-49f6-b4b6-bd97b03f485d" />

## Funcionalidades

- Cadastro, consulta, atualização e desativação de usuários.
- Catálogo público de produtos e gestão de produtos por administradores e lojistas.
- Abertura de pedido, inclusão, atualização e remoção de itens.
- Fluxo de status validado: `PENDENTE → PAGO → ENVIADO → ENTREGUE`, com cancelamento permitido enquanto o pedido está pendente ou pago.
- Perfis de acesso: `ADMIN`, `CLIENTE`, `LOJISTA` e `ENTREGADOR`.
- Login por credenciais, JWT em cookies HTTP-only, rotação de refresh token e logout.
- Login social com Google OAuth2.
- Paginação e filtros nas listagens de produtos, usuários e pedidos.
- Documentação interativa com OpenAPI/Swagger e cobertura de testes com JaCoCo.

## Tecnologias

- Java 25 e Spring Boot 4
- Spring Web, Validation, Data JPA e Security
- PostgreSQL em homologação/produção e H2 em memória para desenvolvimento e testes
- JWT, OAuth2 Client e BCrypt
- MapStruct e Lombok
- Maven, Docker, Springdoc OpenAPI e JaCoCo

## Arquitetura

O código está separado em camadas para manter responsabilidades claras:

```text
api/             Controllers, tratamento global de erros e autorização
application/     Casos de uso, DTOs, validadores, mapeadores e regras de negócio
model/           Entidades e regras centrais do domínio
infra/           Repositórios JPA, especificações de busca e segurança
config/          Configurações de banco, JPA, segurança e OpenAPI
```

## Pré-requisitos

- JDK 25
- Docker (opcional, para execução em contêiner)
- PostgreSQL (para os perfis `homologation` e `production`)

> Para experimentar rapidamente, use o perfil `test`: ele inicia um banco H2 em memória e carrega dados de exemplo.

## Como executar localmente

Clone o repositório e inicie a aplicação com o perfil de teste:

```bash
git clone https://github.com/carloseduardoscc/Sistema_Pedidos_JPA.git
cd Sistema_Pedidos_JPA
./mvnw spring-boot:run "-Dspring-boot.run.profiles=test"
```

No Windows, use:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=test"
```

A API ficará disponível em `http://localhost:8080`.

Com esse perfil, o H2 Console fica disponível em `http://localhost:8080/h2-console`. A URL de conexão é configurada automaticamente pelo projeto; consulte `application.yaml` caso precise acessá-lo manualmente.

## Variáveis de ambiente

Para os perfis `homologation` ou `production`, configure as variáveis abaixo antes de iniciar a aplicação:

| Variável | Descrição |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | Perfil ativo: `homologation` ou `production`. |
| `DATASOURCE_URL` | URL JDBC do PostgreSQL. |
| `DATASOURCE_USERNAME` | Usuário do banco de dados. |
| `DATASOURCE_PASSWORD` | Senha do banco de dados. |
| `JWT_SECRET_KEY` | Chave secreta usada para assinar os JWTs. Obrigatória em produção. |
| `ALLOWED_ORIGINS` | Origens permitidas pelo CORS, incluindo a URL do front-end. |
| `FRONTEND_URL` | URL do front-end, utilizada nos redirecionamentos. |
| `GOOGLE_CLIENT_ID` | Client ID da integração OAuth2 com Google. |
| `GOOGLE_CLIENT_SECRET` | Client secret da integração OAuth2 com Google. |

## Docker

O projeto inclui um `Dockerfile` com build em múltiplos estágios. Gere a imagem e execute o contêiner informando as variáveis do perfil desejado:

```bash
docker build -t sistema-pedidos-api .
docker run --rm -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=production \
  -e DATASOURCE_URL="jdbc:postgresql://host.docker.internal:5432/sistema_pedidos" \
  -e DATASOURCE_USERNAME=seu_usuario \
  -e DATASOURCE_PASSWORD=sua_senha \
  -e JWT_SECRET_KEY=sua_chave_secreta \
  -e ALLOWED_ORIGINS=http://localhost:5173 \
  -e FRONTEND_URL=http://localhost:5173 \
  -e GOOGLE_CLIENT_ID=seu_client_id \
  -e GOOGLE_CLIENT_SECRET=seu_client_secret \
  sistema-pedidos-api
```

## Documentação da API

Com a aplicação em execução, consulte a especificação e experimente os endpoints pelo Swagger UI:

- [Swagger UI](http://localhost:8080/swagger-ui/index.html)
- [OpenAPI JSON](http://localhost:8080/v3/api-docs)
- [Health check](http://localhost:8080/actuator/health)

### Principais endpoints

| Recurso | Endpoints principais |
| --- | --- |
| Autenticação | `POST /auth/cadastrar`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout` |
| Usuários | `GET /usuarios/me`, `GET/PATCH /usuarios/{usuarioId}`, `GET /usuarios`, `POST /usuarios/{usuarioId}/pedidos` |
| Produtos | `GET /produtos`, `GET /produtos/{id}`, `POST /produtos`, `PUT/DELETE /produtos/{id}` |
| Pedidos | `GET /pedidos`, `GET /pedidos/meus-pedidos`, `GET /pedidos/{idPedido}`, `POST /pedidos/{idPedido}/itens-pedido` |
| Status do pedido | `PATCH /pedidos/{idPedido}/pagar`, `/enviar`, `/tornar-entregue`, `/cancelar` |
| Itens | `GET/PATCH/DELETE /itens-pedido/{itemId}` |

Os endpoints de escrita e consulta autenticada respeitam as permissões de cada papel. Os produtos podem ser consultados publicamente.

## Testes

Execute a suíte de testes com:

```bash
./mvnw test
```

Para gerar o relatório de cobertura do JaCoCo:

```bash
./mvnw verify
```

Após a execução, o relatório estará em `target/site/jacoco/index.html`.

## Projeto relacionado

Este repositório contém o back-end. Para acessar a interface web integrada, veja o repositório [SistemaPedidosWeb](https://github.com/carloseduardoscc/SistemaPedidosWeb).

## Autor

Desenvolvido por [Carlos Eduardo](https://github.com/carloseduardoscc) como projeto de estudos para portfólio.
