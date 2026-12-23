# Produção

Fora do perfil `local`, a aplicação usa **PostgreSQL** e lê a configuração de variáveis de ambiente ou de um arquivo
`.env` na pasta `sitedocaco/`. Use `sitedocaco/.env.example` como modelo. O `.env` é ignorado pelo Git: **nunca coloque
segredos no repositório**, nem no `.env.example`.

## Variáveis de ambiente

| Variável | Obrigatória | O que é |
|---|---|---|
| `FRONTEND_URL` | sim | origem do frontend: CORS e destino do redirecionamento depois do login |
| `DB_URL` | sim | URL JDBC do PostgreSQL, como `jdbc:postgresql://host:5432/banco` |
| `DB_USERNAME`, `DB_PASSWORD` | sim | credenciais do banco |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | sim | credenciais do login com Google |
| `JWT_SECRET` | sim | segredo que assina os tokens; use um valor longo e aleatório |
| `JWT_EXPIRATION` | não | validade do token, em milissegundos (padrão: 7 dias) |
| `APP_BASE_URL` | recomendada | endereço público da API, **com o `/api`**. Monta as URLs de prévia da moderação; sem ela saem relativas (`/api/...`), o que só funciona com front e API no mesmo domínio |
| `STORAGE_PROVIDER` | não | `s3` (padrão), `imgbb` ou `local` |
| `S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET` | não | onde fica o S3 e o bucket público (padrões: `http://garage:3900`, `garage`, `publico`) |
| `S3_ACCESS_KEY`, `S3_SECRET_KEY` | sim, com `s3` | chaves de acesso; **sem elas a aplicação não sobe** |
| `S3_PUBLIC_URL` | não | endereço público dos arquivos do bucket (padrão `https://caco.ic.unicamp.br/arquivos`) |
| `S3_PRIVATE_BUCKET` | não | bucket **sem acesso público**, para o que espera moderação (padrão `uploads`) |
| `S3_PUBLIC_ENDPOINT` | não | API S3 vista pelo navegador, para o envio direto de vídeos; vazio desliga esse envio |
| `IMGBB_API_KEY` | só com `imgbb` | legado |

## Proxy reverso

A aplicação espera um proxy na frente. Ele precisa:

- mandar `/api/*` para o backend (porta 8080) e o resto para o frontend;
- enviar os cabeçalhos `X-Forwarded-*` (`server.forward-headers-strategy=native`), para a aplicação saber o endereço
  público e o protocolo;
- servir o bucket público em `S3_PUBLIC_URL` (por exemplo, `/arquivos/*`);
- aceitar corpos de até **60 MB** na API (várias fotos de uma prova) e de até **300 MB** no endereço da API S3 de
  `S3_PUBLIC_ENDPOINT` (vídeos).

## Login com Google

Todas as rotas ficam sob `/api`, e o login segue a mesma regra:

| Passo | Caminho |
|---|---|
| Início | `/api/oauth2/authorization/google` |
| Retorno do Google | `/api/login/oauth2/code/google` |
| Volta para o front | `/auth/callback?token=...` |

No Google Console, o URI de redirecionamento autorizado deve ser `https://<domínio>/api/login/oauth2/code/google`.

## Banco de dados

As tabelas são criadas e atualizadas pelo Hibernate (`ddl-auto=update`); não há Flyway. Mudanças que ele não faz
sozinho, como renomear tabela ou coluna, exigem um script SQL, rodado uma vez, **com a aplicação parada**. Quem propõe a
mudança descreve esse SQL no PR (ver [arquitetura.md](arquitetura.md#banco-de-dados)). Faça backup antes.

## Container

```bash
podman build -t sitedocaco -f sitedocaco/Containerfile sitedocaco
```

A imagem compila com Maven, roda com o JRE 21 como usuário sem privilégios, expõe a porta 8080 e já traz o `ffmpeg`,
necessário para os vídeos da [galeria](galeria-de-eventos.md). Para rodar o `.jar` sem a imagem, instale o `ffmpeg` você
mesmo.

## Antes de subir um deploy novo

- Algum PR do deploy mudou o banco de um jeito que o Hibernate não resolve? Rode o SQL descrito nele, antes.
- Surgiu variável nova? Ela está no `.env` do servidor e no `.env.example`?
- Rotas novas de upload? O proxy aceita o tamanho?
