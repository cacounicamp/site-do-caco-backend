# Site do CACo — backend

Backend da aplicação do Centro Acadêmico da Computação, desenvolvido com Spring Boot, Maven e Java 21.

A versão atual do site do CACo pode ser acessado em https://caco.ic.unicamp.br/

## Arquitetura

O backend segue uma arquitetura modular em camadas, organizada por domínio:

- `controller`: endpoints REST e tratamento das requisições;
- `service`: regras de negócio;
- `repository`: acesso aos dados;
- `entity`: entidades persistidas pelo JPA;
- `dto/request` e `dto/response`: objetos de entrada e saída da API.


## Rodando localmente

Tudo roda na sua máquina: não é preciso Docker, MySQL, credenciais do Google nem chaves externas.
Você só precisa do **JDK 21** e do Git.

```bash
git clone https://github.com/cacounicamp/site-do-caco-backend
cd site-do-caco-backend/sitedocaco
./mvnw spring-boot:run        # no Windows: mvnw.cmd spring-boot:run
```

A API fica em `http://localhost:8080/api`. Para conferir, abra `http://localhost:8080/api/public/home`.
O documento OpenAPI de todas as rotas fica em `http://localhost:8080/api/v3/api-docs`.

> Se o `java -version` do terminal não for o 21, aponte `JAVA_HOME` para o JDK certo. O IntelliJ costuma baixar os dele em `~/.jdks`:
> ```bash
> JAVA_HOME=~/.jdks/<pasta-do-jdk-21> ./mvnw spring-boot:run
> ```

### Pelo IntelliJ IDEA

Abra a pasta raiz do repositório, importe `sitedocaco/pom.xml` como projeto Maven, escolha o SDK 21 em
**File > Project Structure** e rode a configuração **Site do CACo (local)**, que já vem no repositório.

### Com o frontend

No repositório [site-do-caco-frontend](https://github.com/cacounicamp/site-do-caco-frontend), siga o README
dele e rode o servidor de desenvolvimento. O backend espera o front em `http://localhost:5173`, e o front já
aponta para `http://localhost:8080` por padrão.

### Entrando com um usuário de teste

Clique em "Entrar com Google" no site. No ambiente local, em vez do Google aparece uma tela para escolher:

| Opção | E-mail | Papel |
|---|---|---|
| Super admin | `superadmin@dac.unicamp.br` | `SUPER_ADMIN` |
| Admin | `admin@dac.unicamp.br` | `ADMIN` |
| Editor | `editor@dac.unicamp.br` | `EDITOR` |
| Estudante | `estudante@dac.unicamp.br` | `STUDENT` |
| Usuário novo | gerado a cada vez | `STUDENT`, sem formulário de perfil |

Sem o front, abra `http://localhost:8080/api/oauth2/authorization/google`. Depois de escolher o usuário, o
token JWT aparece na barra de endereço (`?token=...`); use-o no cabeçalho `Authorization: Bearer <token>`.

### Dados e arquivos

Na primeira execução o banco é preenchido com dados de exemplo (informes, eventos com galeria, banners,
provas em PDF, adesivos, grupos, formulários respondidos e uma comunidade fictícia), com imagens geradas na
hora. O código de resgate de adesivo é `TESTE1234`.

`app.local.seed.size`, em `application-local.properties`, escolhe quanto gerar:

| Tamanho | Usuários | Informes | Eventos | Provas | Para quê |
|---|---|---|---|---|---|
| `minimal` | 4 | 3 | 3 | 4 | só o essencial (é o que os testes usam) |
| `small` | 40 | 12 | 20 | 60 | subir rápido |
| `medium` (padrão) | 400 | 120 | 150 | 900 | listas com várias páginas |
| `large` | 3000 | 1000 | 1200 | 8000 | procurar problema de desempenho |

Para uma execução só, sem editar o arquivo (lembre de apagar `data/` antes):

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.local.seed.size=large
```

Cada quantidade também pode ser ajustada sozinha, como em `app.local.seed.amounts.events=500`.

O banco (SQLite) e os arquivos enviados ficam em `sitedocaco/data/`, ignorada pelo Git.
Quem guarda os arquivos é escolhido por `app.storage.provider`: `local` (padrão no perfil `local`) ou
`imgbb` (padrão fora dele).

**Para recomeçar do zero**, pare a aplicação, apague essa pasta e rode de novo.

Cada funcionalidade cria os próprios exemplos, num `LocalSeeder` em `features/<nome>/seed/`. Para uma
funcionalidade nova, se quiser dados de exemplo, crie o dela ali; não é preciso registrá-lo em lugar nenhum.
Se uma mudança de entidade deixar o banco local inconsistente, apague a pasta `data/`.

Os locais dos eventos são cadastrados em `/api/admin/locations` e o evento os referencia por `locationId`.

Os tipos de prova (P1, Exame, Testinho...) são cadastrados em `/api/admin/exam-types`, e a prova os referencia por
`typeId`.

### Testes

```bash
./mvnw test
```

## Como funciona o login

Todas as rotas do backend ficam sob `/api` (em produção, o proxy reverso manda `/api/*` para o backend e o
resto para o frontend). O login segue a mesma regra:

| Passo | Caminho |
|---|---|
| Início | `/api/oauth2/authorization/google` |
| Retorno do Google | `/api/login/oauth2/code/google` |
| Volta para o front | `/auth/callback?token=...` |

Em produção, o URI de redirecionamento autorizado no Google Console deve ser
`https://<domínio>/api/login/oauth2/code/google`.

## Produção

Fora do perfil `local`, a aplicação usa **PostgreSQL** e lê a configuração de variáveis de ambiente ou de um
arquivo `.env` na pasta `sitedocaco/`. Use `sitedocaco/.env.example` como modelo (URL do banco, usuário e senha,
credenciais do Google, segredo do JWT, chave do imgbb e URL do frontend) e nunca coloque segredos no repositório.
Se `JWT_EXPIRATION` e `STORAGE_PROVIDER` não forem definidos, valem 7 dias e `imgbb`.

As tabelas são criadas e atualizadas pelo Hibernate (`ddl-auto=update`); não há Flyway. Mudanças que o Hibernate
não faz sozinho, como renomear tabela ou coluna, ficam em scripts SQL em `sitedocaco/scripts/`, para rodar
uma vez, com a aplicação parada.

Para gerar a imagem de container: `podman build -t sitedocaco -f sitedocaco/Containerfile sitedocaco`.

## Contribuições do projeto

Para contribuir:

1. Verifique nas **Issues** se a proposta já foi registrada. Se ela existir, comente informando que pretende trabalhar nela e aguarde a confirmação ou combine a colaboração com quem já estiver responsável. Se não existir, crie uma Issue descrevendo a proposta antes de começar.
2. Crie um **Fork** do repositório e uma branch a partir de `development`.
3. Faça as alterações seguindo os padrões do projeto e confira que `./mvnw test` passa.
4. Abra um **Pull Request** do seu fork para a branch `development` do repositório original, incluindo uma breve descrição do que foi alterado e indicando a Issue relacionada.


## Uso de Large Language Models (LLMs)

Para manter o código legível e eficiente, todo código gerado por LLMs, como Codex, Claude, Gemini ou Copilot, deve ser revisado antes de ser incluído em um commit.
