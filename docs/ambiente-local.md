# Ambiente local

Tudo roda na sua máquina, no perfil `local`: banco SQLite, arquivos em disco, um "Google falso" para o login e dados
de exemplo. Nada disso vale em produção (ver [producao.md](producao.md)).

## JDK e IntelliJ

O backend precisa do **JDK 21**. Se o `java -version` do terminal não for o 21, aponte o `JAVA_HOME` para o JDK certo.
O IntelliJ costuma baixar os dele em `~/.jdks`:

```bash
JAVA_HOME=~/.jdks/<pasta-do-jdk-21> ./mvnw spring-boot:run
```

**No IntelliJ IDEA**, abra a pasta raiz do repositório e importe `sitedocaco/pom.xml` como projeto Maven. Escolha o SDK 21
em *File > Project Structure*. Depois, de um destes dois jeitos:

- rode o goal Maven `spring-boot:run` (o perfil `local` já vem ativado nele); ou
- crie uma configuração *Application* com a classe `SitedocacoApplication` e preencha:
  - **VM options:** `-Dspring.profiles.active=local`
  - **Working directory:** a pasta `sitedocaco/`. É a partir dela que o banco e os arquivos vão para `sitedocaco/data/`.
    Com a pasta errada, um `data/` extra aparece na raiz do repositório.

Fora do `spring-boot:run`, sem esse perfil a aplicação tenta usar PostgreSQL e as chaves de produção, e não sobe.

## Com o frontend

No repositório [site-do-caco-frontend](https://github.com/cacounicamp/site-do-caco-frontend), siga o README dele e
rode o servidor de desenvolvimento. O backend espera o front em `http://localhost:5173`, e o front já aponta para
`http://localhost:8080` por padrão.

## Entrando com uma conta de teste

Clique em "Entrar com Google" no site. No ambiente local, em vez do Google aparece uma tela para escolher uma conta:

| Opção | E-mail | Papel |
|---|---|---|
| Super admin | `superadmin@dac.unicamp.br` | `SUPER_ADMIN` |
| Admin | `admin@dac.unicamp.br` | `ADMIN` |
| Editor | `editor@dac.unicamp.br` | `EDITOR` |
| Estudante | `estudante@dac.unicamp.br` | `STUDENT` |
| Conta nova | gerada a cada vez | `STUDENT`, sem formulário de perfil |

Quem não preencheu o formulário de perfil leva `403` com `"error": "form_required"` nas rotas que exigem login. Para
testar essa tela, use "Conta nova".

**Sem o front**, abra `http://localhost:8080/api/oauth2/authorization/google`. Depois de escolher o usuário, o token
JWT aparece na barra de endereço (`?token=...`). Use-o no cabeçalho `Authorization: Bearer <token>`.

O login local só aceita conexões da própria máquina (`server.address=127.0.0.1`), porque qualquer pessoa que o alcance
entraria como super admin.

## Dados de exemplo

Na primeira execução o banco é preenchido com dados fictícios, logo depois de a API subir (aguarde a mensagem
`Banco local preenchido com dados de exemplo` no console; no tamanho padrão leva uns 4 segundos): informes, eventos com galeria, banners, provas em PDF,
adesivos, grupos, formulários respondidos e uma comunidade inteira de contas fictícias, com imagens geradas na hora.
O código de resgate de adesivo é `TESTE1234`.

`app.local.seed.size`, em `application-local.properties`, escolhe quanto gerar:

| Tamanho | Contas | Informes | Eventos | Provas | Para quê |
|---|---|---|---|---|---|
| `minimal` | 4 | 3 | 3 | 4 | só o essencial (é o que os testes usam) |
| `small` | 40 | 12 | 20 | 60 | subir rápido |
| `medium` (padrão) | 400 | 120 | 150 | 900 | listas com várias páginas |
| `large` | 3000 | 1000 | 1200 | 8000 | procurar problema de desempenho |

Para uma execução só, sem editar o arquivo (apague `data/` antes, senão nada é gerado de novo):

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.local.seed.size=large
```

Cada quantidade também pode ser ajustada sozinha, como em `app.local.seed.amounts.events=500`, e
`app.local.seed.random-seed` faz a mesma semente gerar sempre os mesmos dados.

### Recomeçar do zero

Pare a aplicação, apague `sitedocaco/data/` e rode de novo. Faça isso também quando uma mudança de entidade deixar o
banco local inconsistente: o Hibernate atualiza as tabelas sozinho, mas não renomeia nem remove colunas.

### Dados de exemplo para uma funcionalidade nova

Cada funcionalidade cria os próprios exemplos num `LocalSeeder`, em `features/<nome>/seed/`. Crie o da sua ali; não é
preciso registrá-lo em lugar nenhum (basta ser um bean do perfil `local`). Todo o conteúdo precisa ser fictício. Os
geradores de imagem e de PDF ficam em `shared/config/local/media/`.

## Onde ficam as coisas

| O quê | Onde |
|---|---|
| Banco SQLite | `sitedocaco/data/sqlite.db` |
| Arquivos enviados | `sitedocaco/data/uploads/` (públicos) e `data/uploads-private/` (esperando moderação) |
| Configuração | `src/main/resources/application-local.properties`, que sobrescreve a `application.properties` |

A pasta `data/` é ignorada pelo Git.
