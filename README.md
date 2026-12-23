# Site do CACo — backend

API do site do [Centro Acadêmico da Computação da Unicamp](https://caco.ic.unicamp.br/): informes, eventos com
galeria colaborativa, banco de provas, adesivos, formulários e mais. Feita com Java 21 e Spring Boot.

O frontend fica em [cacounicamp/site-do-caco-frontend](https://github.com/cacounicamp/site-do-caco-frontend).
Este projeto usa a licença [GPL-3.0](LICENSE).

## Rodando localmente

Você só precisa do **JDK 21** e do Git. Não é preciso Docker, banco de dados, conta do Google nem chaves externas.

```bash
git clone https://github.com/cacounicamp/site-do-caco-backend
cd site-do-caco-backend/sitedocaco
./mvnw spring-boot:run        # no Windows: mvnw.cmd spring-boot:run
```

A primeira execução baixa as dependências e demora mais. Quando o console mostrar
`Banco local preenchido com dados de exemplo`, o ambiente está pronto: a API responde um pouco antes disso, e as
páginas ainda aparecem vazias enquanto os dados de exemplo são gerados (uns 4 segundos).

| O quê | Onde |
|---|---|
| API | http://localhost:8080/api (teste com `/api/public/home`) |
| Documento OpenAPI de todas as rotas | http://localhost:8080/api/v3/api-docs |
| Login | tela de escolha de conta de teste no lugar do Google ([detalhes](docs/ambiente-local.md#entrando-com-uma-conta-de-teste)) |

O `java -version` do terminal não é o 21? Veja [como apontar o JDK certo](docs/ambiente-local.md#jdk-e-intellij).

## O que tem aqui

Cada funcionalidade é um pacote em `sitedocaco/src/main/java/com/caco/sitedocaco/features/`:

| Pacote | O que faz |
|---|---|
| `users` | login com Google, JWT, perfis e papéis (`STUDENT`, `EDITOR`, `ADMIN`, `SUPER_ADMIN`) |
| `home` | banners e avisos da página inicial |
| `bulletins` | informes (antes "notícias") |
| `events` | eventos, locais e a galeria colaborativa de fotos e vídeos |
| `exams` | banco de provas, com envio e correção feitos por estudantes |
| `forms` | formulários configuráveis e suas respostas |
| `stickers` | adesivos e resgate por código |
| `whatsapp` | links dos grupos de WhatsApp por curso e ano |
| `upload` | envio de imagens pelo painel admin |

O código compartilhado fica em `shared/` (segurança, erros, armazenamento de arquivos) e as integrações externas
(S3, disco, imgBB) em `infrastructure/`. A organização completa e as convenções estão em
[docs/arquitetura.md](docs/arquitetura.md).

## Testes

```bash
cd sitedocaco
./mvnw test
```

Os testes sobem a aplicação de verdade (perfil `local`, banco SQLite temporário) e não precisam de nada instalado.
Todo PR deve deixá-los passando.

## Documentação

| Documento | Para quê |
|---|---|
| [CONTRIBUTING.md](CONTRIBUTING.md) | como contribuir: fluxo, commits, PR, uso de LLMs |
| [docs/ambiente-local.md](docs/ambiente-local.md) | IntelliJ, frontend, usuários de teste, dados de exemplo |
| [docs/arquitetura.md](docs/arquitetura.md) | camadas, segurança, erros, como criar uma funcionalidade nova |
| [docs/armazenamento-de-arquivos.md](docs/armazenamento-de-arquivos.md) | uploads, compressão de imagens, S3, área privada |
| [docs/galeria-de-eventos.md](docs/galeria-de-eventos.md) | envio e moderação de fotos e vídeos |
| [docs/provas-colaborativas.md](docs/provas-colaborativas.md) | envio, correção e denúncia de provas |
| [docs/producao.md](docs/producao.md) | variáveis de ambiente, banco, proxy, container |

## Contribuindo

Contribuições são bem-vindas! Abra (ou comente em) uma Issue antes de começar, e leia o
[CONTRIBUTING.md](CONTRIBUTING.md): ele explica o fluxo, o padrão de commits e o que esperamos de um PR.
