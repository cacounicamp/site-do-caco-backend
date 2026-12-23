# Armazenamento de arquivos

Todo arquivo enviado (imagem, PDF, anexo) passa pelo `FileStorage`. Nunca grave em disco ou no S3 direto de um
controller ou serviço.

## Providers

`app.storage.provider` escolhe onde os arquivos ficam:

| Valor | Quando | Detalhe |
|---|---|---|
| `local` | padrão no perfil `local` | disco, em `sitedocaco/data/uploads/`, servido em `/api/public/files/**` |
| `s3` | padrão em produção | o S3 do CACo (Garage); ver [producao.md](producao.md) |
| `imgbb` | legado | só lê `IMGBB_API_KEY`; não será mantido |

No S3, o arquivo vai para `<tipo>/<uuid>.<extensão>` dentro do bucket, e a URL devolvida ao site é `S3_PUBLIC_URL` seguida
dessa chave. Arquivos antigos, com URL do imgBB, continuam funcionando, mas a aplicação não os apaga.

## Como um envio é tratado

Em todo provider, na mesma ordem (`AbstractFileStorage`):

1. **prepara** o arquivo conforme o tipo (uma imagem grande demais é reduzida);
2. **valida** (tamanho, formato, dimensões, proporção);
3. **grava**, com a extensão e o `Content-Type` decididos pelos primeiros bytes (`FileType`). O nome e o tipo informados
   por quem envia são ignorados: senão, um arquivo aceito como PDF poderia ser servido como HTML no domínio do site.

O que define as regras é um `FileKind`. Ao enviar algo novo, escolha o tipo certo ou crie um.

### Tipos de imagem (`ImageKind`)

| Tipo | Proporção | Máximo | Tamanho |
|---|---|---|---|
| `PROFILE_AVATAR` | 1:1 | 1024×1024 | 2 MB |
| `EVENT_COVER` | 16:9 | 1920×1080 | 8 MB |
| `BANNER` | 16:9 | 1920×1080 | 8 MB |
| `STICKER` | 1:1 | 4000×4000 | 10 MB |
| `GALLERY_ITEM`, `FREE` | livre | 4000×4000 | 10 MB |

### Tipos de documento (`DocumentKind`)

| Tipo | Máximo | Observação |
|---|---|---|
| `EXAM_PDF` | 32 MB | PDFs de provas |
| `FORM_ATTACHMENT` | 15 MB | PDF, DOC, DOCX, JPG ou PNG, conferindo os primeiros bytes do arquivo; admins ainda podem restringir por pergunta |

## Compressão de imagens

Imagens acima dos limites do tipo são **aceitas**, até 30 MB e 60 megapixels, e reduzidas pelo servidor antes de serem
guardadas (`ImageNormalizer`):

- imagem que já cabe é guardada exatamente como veio, sem ser recomprimida;
- fotos e imagens opacas viram JPEG com qualidade entre 80% e 90%; PNG opaco tenta continuar PNG antes disso;
- imagens com transparência continuam PNG e só perdem resolução;
- a rotação EXIF das fotos de celular é aplicada, e os metadados (como a localização GPS) são removidos;
- se não couber nem no menor ajuste (qualidade 80% e metade do limite de dimensões), a imagem é recusada;
- proporção fora do tipo continua sendo recusada, sem recorte automático: cortar é decisão de quem envia;
- GIF não é alterado, então precisa já caber nos limites do tipo; PDFs e anexos de formulário não são comprimidos.

Arquivos acima de 30 MB, ou requisições acima de 60 MB, são barrados pelo servidor antes de chegar ao código
(`spring.servlet.multipart.*`). O limite da requisição é maior que o do arquivo para caber várias fotos de uma prova.

## Área privada

Fotos, vídeos e PDFs que esperam moderação **não são públicos**. Ficam numa área à parte (`PrivateStorage`): no S3, o
bucket `uploads` (`S3_PRIVATE_BUCKET`), sem acesso público; no perfil `local`, a pasta `data/uploads-private/`.
Quando admins aprovam, o arquivo é copiado para o armazenamento público e o original é apagado.

Para que admins vejam o arquivo antes de decidir, a API entrega uma URL assinada e temporária (uma hora), que só ela sabe
gerar (`SignedTokens`). Quem aprova nunca recebe o endereço do bucket privado.

Quem usa isso hoje: [a galeria de eventos](galeria-de-eventos.md) e [as provas enviadas por estudantes](provas-colaborativas.md).

## Apagando arquivos

Apague **depois** de o banco confirmar a mudança, nunca antes: se a transação falhar, o registro continua apontando para
um arquivo que já não existe. O contrário também vale: um arquivo enviado durante uma transação desfeita ficaria sem dono.

`StoredFiles` (em `shared/storage`) cuida dos dois casos. Num método `@Transactional`:

```java
banner.setImageUrl(files.store(dto.imageFile(), ImageKind.BANNER)); // apagado se houver rollback
banner.setImageUrl(files.replace(banner.getImageUrl(), dto.imageFile(), ImageKind.BANNER)); // e o antigo sai no commit
files.deletePublicAfterCommit(banner.getImageUrl()); // ao excluir o banner
```

Para arquivos privados há `deletePrivateAfterCommit` e `deletePrivateOnRollback`. URLs de fora do nosso armazenamento
(YouTube, foto do Google) são ignoradas.
