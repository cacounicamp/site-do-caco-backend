# Arquitetura e convenções

Spring Boot 4, Java 21, Maven, JPA/Hibernate, Lombok. Em desenvolvimento usa SQLite; em produção, PostgreSQL. **Todo
código novo precisa funcionar nos dois bancos.**

## Organização do código

Tudo fica em `sitedocaco/src/main/java/com/caco/sitedocaco/`:

```
features/<funcionalidade>/   uma pasta por assunto do site (users, events, exams, forms...)
  controller/                endpoints REST: recebem a requisição e delegam
  service/                   regras de negócio e transações
  repository/                acesso aos dados (Spring Data JPA)
  entity/                    entidades persistidas
  dto/request, dto/response  objetos de entrada e de saída da API
  seed/                      dados de exemplo do ambiente local
shared/                      o que várias funcionalidades usam
  config/                    segurança, OpenAPI, configuração web e do perfil local
  exception/                 exceções de negócio e o tratamento global de erros
  security/ratelimit/        limite de requisições
  storage/                   armazenamento de arquivos (ver armazenamento-de-arquivos.md)
infrastructure/storage/      as implementações: s3, local e imgBB
```

Funcionalidades maiores têm subpacotes próprios para fluxos complexos (por exemplo `events/gallery`,
`exams/submission`, `exams/report`). Uma funcionalidade não deve depender dos detalhes internos de outra: se duas
precisam do mesmo código, ele vai para `shared/`.

## Rotas e autorização

O prefixo diz quem pode chamar. Todas as rotas ficam sob `/api` (o *context path*).

| Prefixo | Quem acessa |
|---|---|
| `/public/**` | qualquer pessoa, sem login |
| `/private/**` e qualquer outra rota | quem fez login |
| `/editor/**` | `EDITOR`, `ADMIN` e `SUPER_ADMIN` |
| `/admin/**` | `ADMIN` e `SUPER_ADMIN` |
| `/super-admin/**` | só `SUPER_ADMIN` |

A autenticação é *stateless*, por JWT. A regra por prefixo está em `SecurityConfig` e barra sozinha, mas **anote também
o controller** com `@PreAuthorize`, para a intenção ficar explícita onde o código é lido. Os caminhos do `SecurityConfig`
**não levam `/api`**: o context path já foi removido quando a regra é avaliada.

O `RouteAuthorizationTest` garante que um controller novo, mesmo sem `@PreAuthorize`, continua protegido. Ao criar uma rota
nova, escolha o prefixo certo; não invente um fora da tabela.

Para obter a conta logada num controller, use `UserService.getCurrentUser()`.

### Limite de requisições

`@RateLimit(capacity = 30, refillTokens = 30)` (na classe ou no método) limita as chamadas por conta, ou por IP quando
anônimo, e responde `429`. Use em tudo que grava dados ou aceita envio de arquivos. Os contadores ficam em memória, e o
backend roda numa instância só.

Rotas públicas precisam de folga (hoje, 300 por minuto em cada uma): muita gente pode navegar pela rede da Unicamp com o
mesmo IP. O IP vem do proxy (`X-Forwarded-For`, tratado pelo Tomcat); nunca leia esse cabeçalho direto. Nos testes o limite
fica desligado (`app.rate-limit.enabled`).

## Erros

O `GlobalExceptionHandler` transforma exceções em respostas JSON no mesmo formato
(`timestamp`, `status`, `error`, `message`, `path`):

| Lance... | Resposta |
|---|---|
| `ResourceNotFoundException` | `404` |
| `BusinessRuleException` | `400`: regra de negócio violada, com mensagem para o usuário |
| validação (`@Valid`) | `400`, listando campo e mensagem |
| acesso negado | `403` |
| arquivo grande demais | `413` |
| qualquer outra | `500`, com mensagem genérica |

A `message` é mostrada diretamente a quem usa o site, então escreva em português, com clareza e sem detalhes internos.

## DTOs e documento OpenAPI

O documento em `/api/v3/api-docs` é gerado do código, e o frontend depende dele. Regras:

- **Respostas:** todo campo sai como obrigatório e não nulo. Se puder ser `null`, anote com `@Nullable`
  (`org.jspecify.annotations.Nullable`).
- **Requisições:** valem as anotações de validação (`@NotNull`, `@NotBlank`, `@Size`...). Campo opcional leva `@Nullable`.
- Use `record` para DTOs.
- Campo booleano **opcional** numa requisição deve ser `Boolean`, não `boolean`: com o tipo primitivo, omitir o campo
  dá `400`.

O `OpenApiDocumentTest` verifica o mecanismo com alguns DTOs de exemplo, mas **não** pega um `@Nullable` esquecido no
seu DTO: depois de criar uma resposta nova, confira o campo em `/api/v3/api-docs`.

## Banco de dados

- As tabelas são criadas e atualizadas pelo Hibernate (`ddl-auto=update`). **Não há Flyway nem Liquibase.**
- O que o Hibernate não faz sozinho (renomear ou remover tabela ou coluna, converter tipo) precisa de um script SQL
  rodado à mão, uma vez, com a aplicação parada. Se o seu PR exigir isso, **inclua o SQL na descrição do PR** (com o
  procedimento) para quem fizer o deploy. Há exemplos de scripts anteriores no histórico:
  `git log --diff-filter=D --name-only -- sitedocaco/scripts`.
- Cuidado com palavras reservadas do PostgreSQL em nomes de tabela e coluna. É por isso que a tabela das contas se chama
  `users`.
- Texto longo: `@Column(columnDefinition = "TEXT")`. Evite `@Lob`, que vira `oid` no PostgreSQL.
- Datas são `LocalDateTime`, sem fuso: valem no horário do servidor.
- Busca sem diferenciar acentos e maiúsculas é feita em Java (`SearchText`), porque SQLite e PostgreSQL tratam acentos de
  formas diferentes. Se mexer em consultas, teste nos dois bancos.

## Arquivos enviados

Nunca grave arquivos direto: passe pelo `FileStorage`, com um `FileKind` que define os limites. Veja
[armazenamento-de-arquivos.md](armazenamento-de-arquivos.md).

## Testes

```bash
cd sitedocaco && ./mvnw test
```

- A maioria é de integração: `@SpringBootTest` + `@ActiveProfiles("local")` + `MockMvc`, com os dados de exemplo do tamanho
  `minimal`. As contas de teste são as do [ambiente local](ambiente-local.md#entrando-com-uma-conta-de-teste).
- **Cada classe usa o próprio banco e a própria pasta de arquivos**, num `@TempDir`, via `@DynamicPropertySource`, para
  os testes não interferirem uns nos outros. Copie o padrão de um teste existente, como o `ExamTypeIntegrationTest`.
- Para simular um papel: `user("admin@dac.unicamp.br").roles("ADMIN")`.
- Limpe o que o teste criar. Os dados de exemplo são compartilhados dentro da classe.
- Mudou uma entidade ou consulta? O `LocalProfileTest` sobe o ambiente local do zero e falha se o seed quebrar.

## Criando uma funcionalidade nova

1. Crie o pacote `features/<nome>/` com `controller`, `service`, `repository`, `entity` e `dto`.
2. Entidade com `@Id @GeneratedValue(strategy = GenerationType.UUID)`, como as existentes.
3. Regras de negócio no `service`, com `@Transactional`; o `controller` só valida e delega.
4. Rota sob o prefixo certo, com `@PreAuthorize` e, se grava dados, `@RateLimit`.
5. DTOs em `record`, respeitando as regras do OpenAPI acima.
6. Dados de exemplo num `LocalSeeder` em `seed/`, para que o ambiente local mostre a funcionalidade.
7. Testes de integração cobrindo o caminho feliz, as validações e as permissões.
8. Se a funcionalidade tem muitas rotas ou regras que não se leem do código, documente em `docs/` e ligue no README.
9. Mudou a API? Diga no PR o que o frontend precisa ajustar.

## Padrões de escrita

- Código (classes, métodos, campos) em inglês. Mensagens exibidas no site, comentários e documentação em português.
- **Linguagem neutra em gênero** em todo texto: formas com "e" (usuáries, professories, alune, todes) ou termos neutros
  ("estudantes", "a pessoa", "quem"), em vez de "o usuário", "o admin", "todos". Identificadores como `ADMIN`, `Professor` e
  `/professors` ficam, para não quebrar a API nem o banco.
- Comente o **porquê**, não o quê. Código claro dispensa o resto.
- Não deixe código morto nem comentado.
