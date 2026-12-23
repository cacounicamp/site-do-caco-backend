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
- aceitar corpos de até **60 MB** na API (várias fotos de uma prova) e de até **1 GB** no endereço da API S3 de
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

As tabelas são criadas e alteradas pelas migrações do Flyway, que rodam sozinhas quando a aplicação sobe. Se uma falhar, a
aplicação não sobe e a migração é desfeita. **Faça backup antes de cada deploy**: não há migração de volta. Como criar
uma está em [arquitetura.md](arquitetura.md#banco-de-dados).

### Primeiro deploy com o Flyway

Bancos criados antes dele são reconhecidos e marcados como versão 1, sem recriar nada. Para isso, o banco precisa estar
**como a última versão sem Flyway o deixava** (commit `683a04a`).

1. Se produção está mais atrasada que isso, suba antes essa versão uma vez, para o Hibernate criar o que falta.
2. Faça o backup.
3. Suba a versão nova. A `V2` remove participações repetidas em eventos (fica a mais recente) e cria índices. A
   `V3` remove a contagem diária de envios de provas, que passou a ficar só em memória.

Se faltar algo, a aplicação para com `Schema validation: missing table/column` em vez de subir com o banco errado.

## Container

```bash
podman build -t sitedocaco -f sitedocaco/Containerfile sitedocaco
```

A imagem compila com Maven, roda com o JRE 21 como usuário sem privilégios, expõe a porta 8080 e já traz o `ffmpeg`,
necessário para os vídeos da [galeria](galeria-de-eventos.md). Para rodar o `.jar` sem a imagem, instale o `ffmpeg` você
mesmo.

## Antes de subir um deploy novo

- Há migração nova em `db/migration`? Leia o que ela faz e confira se o backup está em dia.
- Surgiu variável nova? Ela está no `.env` do servidor e no `.env.example`?
- Rotas novas de upload? O proxy aceita o tamanho?
