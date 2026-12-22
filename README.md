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
Quem guarda os arquivos é escolhido por `app.storage.provider`: `local` (padrão no perfil `local`), `s3`
(padrão fora dele) ou `imgbb` (legado).

**Para recomeçar do zero**, pare a aplicação, apague essa pasta e rode de novo.

Cada funcionalidade cria os próprios exemplos, num `LocalSeeder` em `features/<nome>/seed/`. Para uma
funcionalidade nova, se quiser dados de exemplo, crie o dela ali; não é preciso registrá-lo em lugar nenhum.
Se uma mudança de entidade deixar o banco local inconsistente, apague a pasta `data/`.

Os locais dos eventos são cadastrados em `/api/admin/locations` e o evento os referencia por `locationId`.

Os tipos de prova (P1, Exame, Testinho...) são cadastrados em `/api/admin/exam-types`, e a prova os referencia por
`typeId`.

### Compressão de imagens

Imagens acima dos limites do tipo (`ImageKind`: tamanho em bytes e dimensões) são aceitas, até 30 MB e 60 megapixels,
e reduzidas pelo servidor antes de serem guardadas, em qualquer provider (`ImageNormalizer`):

- imagem que já cabe é guardada exatamente como veio, sem ser recomprimida;
- fotos e imagens opacas viram JPEG com qualidade entre 80% e 90%; PNG opaco tenta continuar PNG antes disso;
- imagens com transparência continuam PNG e só perdem resolução;
- a rotação EXIF das fotos de celular é aplicada, e os metadados (como a localização GPS) são removidos;
- se não couber nem no menor ajuste (qualidade 80% e metade do limite de dimensões), a imagem é recusada;
- proporção fora do tipo (1:1 ou 16:9) continua sendo recusada, sem recorte automático;
- GIF não é alterado, e PDFs e anexos de formulário não são comprimidos.

Arquivos acima de 30 MB (ou requisições acima de 60 MB) são barrados pelo servidor antes de chegar ao código.

### Galeria colaborativa dos eventos

Estudantes logados enviam fotos e vídeos para a galeria de eventos que já começaram. Nada aparece antes de um admin
aprovar.

| Rota | O que faz |
|---|---|
| `POST /private/user/events/{id}/gallery` | envia uma foto (multipart: `image`, `consent=true`, e opcionais `caption`, `anonymous`) |
| `POST /private/user/events/{id}/gallery/links` | envia um vídeo do YouTube ou Vimeo (JSON: `url`, `consent`) |
| `POST /private/user/events/{id}/gallery/videos` | inicia o envio de um arquivo de vídeo (JSON: `contentType`, `sizeBytes`, `consent`); devolve `id` e `upload` |
| `POST /private/user/gallery/{itemId}/complete` | avisa que o `PUT` do vídeo para `upload.url` terminou |
| `GET /private/user/events/{id}/gallery/mine` | os próprios envios naquele evento, com o status |
| `DELETE /private/user/gallery/{itemId}` | retira um envio próprio, inclusive já aprovado |
| `POST /private/user/gallery/{itemId}/reports` | denuncia um item publicado (JSON: `reason`) |
| `GET /admin/gallery/pending` | fila de moderação |
| `POST /admin/gallery/review` | aprova ou recusa em lote (JSON: `ids`, `decision`: `APPROVE` ou `REJECT`) |
| `GET /admin/gallery/reports` | denúncias abertas |
| `DELETE /admin/gallery/reports/{id}` | descarta uma denúncia |
| `DELETE /admin/events/{eventId}/gallery/{itemId}` | tira um item do ar e apaga os arquivos |

Status de um envio: `UPLOADING` (vídeo esperando o arquivo), `PROCESSING` (vídeo sendo convertido), `PENDING`
(esperando moderação), `APPROVED`, `REJECTED` ou `FAILED` (com o motivo em `failureReason`). Enquanto o item está
`PENDING`, `mediaUrl` e `thumbnailUrl` são URLs temporárias, válidas por uma hora.

Fotos (JPEG ou PNG) são sempre recodificadas. Vídeos (MP4, MOV ou WebM, até 300 MB e 3 minutos) saem sempre em MP4
H.264: o que já vem em H.264 (8 bits, áudio AAC, até 1920px e 20 Mbps) só é remontado, o que leva menos de um segundo, e o
resto é reconvertido, um vídeo por vez, numa thread e com `nice -n 19`. Em todos os casos os metadados do original, como a
localização GPS, são descartados. O processamento usa o `ffmpeg`, que já vem na imagem do `Containerfile`; rodando fora dela,
instale-o. Os limites de tamanho e duração estão em `app.gallery.*`.

No perfil `local` tudo funciona sem configurar nada (os arquivos pendentes ficam em `data/uploads-private/`).
Em produção, com o S3, é preciso:

1. criar o bucket privado (`S3_PRIVATE_BUCKET`, padrão `uploads`), **sem acesso público**, e dar à chave da aplicação
   leitura e escrita nele;
2. para o upload de vídeos, expor a API S3 para o navegador e definir `S3_PUBLIC_ENDPOINT` com esse endereço. Sem isso,
   fotos e links funcionam e o envio de vídeos responde que não está disponível;
3. configurar CORS no bucket privado, permitindo `PUT` com o cabeçalho `Content-Type` a partir da origem do frontend;
4. conferir se o proxy na frente do Garage aceita corpos de até 300 MB.

### Provas enviadas por estudantes

Estudantes logados mandam um PDF, ou até 10 fotos que viram um PDF, e podem sugerir disciplina, professor e tipo que
ainda não existem. Nada entra no banco de provas antes de um admin aprovar.

| Rota | Quem | O que faz |
|---|---|---|
| `POST /private/user/exam-submissions` | estudante | envia (`multipart/form-data`) |
| `GET /admin/exam-submissions` e `/{id}` | admin | fila, com parecidos e duplicatas |
| `PUT /admin/exam-submissions/{id}/file` | admin | troca o arquivo (versão tarjada) |
| `POST /admin/exam-submissions/{id}/approve` | admin | cria o que for novo e publica a prova |
| `DELETE /admin/exam-submissions/{id}` | admin | recusa e apaga o arquivo |

- **Anonimato:** o envio não guarda quem enviou, e a data não tem hora. O limite diário é uma contagem por conta, numa
  tabela sem ligação com os envios. Não registre o usuário em logs desse fluxo. Logs de acesso do proxy e datas de
  arquivo no bucket ainda permitiriam um cruzamento por quem opera o servidor.
- Os metadados do PDF e o EXIF das fotos são removidos. **Nome, RA e nota escritos na página não são detectados.**
- Os arquivos ficam na área privada (bucket `uploads`) até a decisão.
- Limites: `app.exams.submissions.max-per-day` (5 por conta) e `max-pending` (200 na fila).

As telas ainda não existem; ver [docs/front-envio-de-provas.md](docs/front-envio-de-provas.md).

### Correções e denúncias de provas

Estudantes logados pedem a **correção** da classificação de uma prova (disciplina, professor, tipo, ano) ou a sua
**remoção**, sempre com uma explicação. Ao contrário dos envios, a pessoa **é identificada**, mas só para os admins.

| Rota | Quem | O que faz |
|---|---|---|
| `POST /private/user/exam-reports` | estudante | denuncia (JSON) |
| `GET /private/user/exam-reports/mine` | estudante | acompanha as suas, com a resposta do admin |
| `DELETE /private/user/exam-reports/{id}` | estudante | retira uma ainda aberta |
| `GET /admin/exam-reports` | admin | fila, agrupada por prova |
| `POST /admin/exam-reports/exams/{examId}/apply-correction` | admin | aplica a correção e fecha as de correção |
| `POST /admin/exam-reports/exams/{examId}/remove` | admin | apaga a prova **e o arquivo**, e fecha todas |
| `POST /admin/exam-reports/{id}/dismiss` | admin | recusa uma denúncia, com resposta |

- Apagar uma prova (por aqui, pelo admin de provas ou apagando a disciplina) apaga o arquivo e fecha as denúncias
  abertas. A denúncia guarda um título da prova, para quem denunciou ainda ver a resposta depois.
- `blockFile` na remoção impede que o mesmo PDF seja enviado de novo (por SHA-256). Só vale para provas que vieram de
  envios de estudantes; as antigas não têm o hash.
- Limites: uma denúncia aberta por pessoa, prova e tipo, e `app.exams.reports.max-per-day` (10).

As telas ainda não existem; ver [docs/front-denuncias-de-provas.md](docs/front-denuncias-de-provas.md).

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
credenciais do Google, segredo do JWT, S3 e URL do frontend) e nunca coloque segredos no repositório.
Se `JWT_EXPIRATION` não for definido, vale 7 dias.

Os arquivos enviados (imagens, PDFs de provas, anexos de formulários) vão para o S3 do CACo (Garage), configurado
por `S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` e `S3_PUBLIC_URL`. Os arquivos ficam
em `<tipo>/<uuid>.<extensão>` dentro do bucket, e a URL devolvida ao site é `S3_PUBLIC_URL` seguida dessa chave,
então o proxy reverso precisa servir o bucket nesse endereço (por exemplo, `/arquivos/*`). As chaves de acesso são
obrigatórias: sem elas a aplicação não sobe. Arquivos já enviados antes, com outra URL (imgBB), continuam
funcionando, mas a aplicação não os apaga.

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
