# Galeria colaborativa dos eventos

Estudantes com login enviam fotos e vídeos para a galeria de eventos que **já começaram**. Nada aparece antes de admins
aprovarem. As telas de envio e de moderação são do frontend; aqui está o que a API oferece.

## Rotas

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

## Status de um envio

`UPLOADING` (vídeo esperando o arquivo), `PROCESSING` (vídeo sendo convertido), `PENDING` (esperando moderação),
`APPROVED`, `REJECTED` ou `FAILED` (com o motivo em `failureReason`).

Enquanto o item está `PENDING`, `mediaUrl` e `thumbnailUrl` são URLs temporárias, válidas por uma hora.

## Fotos e vídeos

**Fotos** (JPEG ou PNG) são sempre recodificadas, e os metadados, como a localização GPS, são descartados.

**Vídeos** (MP4, MOV ou WebM, até 1 GB e 7 minutos) saem sempre em MP4 H.264, sem os metadados do original:

- o que já vem em H.264 (8 bits, áudio AAC, até 1920 px e 20 Mbps) só é remontado, o que leva menos de um segundo;
- o resto é reconvertido, **um vídeo por vez**, numa thread e com `nice -n 19`, para não atrapalhar o site. Um vídeo de um
  minuto em 1080p leva da ordem de dezenas de segundos a alguns minutos, conforme o servidor.

O vídeo **não passa pelo backend** na hora do envio: o navegador envia direto ao bucket privado, por uma URL assinada, e
depois chama `complete`. Envios abandonados (`UPLOADING` há mais de 24 horas) são limpos sozinhos.

Se o armazenamento sair do ar durante a conversão, o vídeo continua em `PROCESSING` e é tentado de novo a cada cinco
minutos, por até dois dias. Só vira `FAILED` antes disso se o problema for o próprio vídeo.

O processamento usa o `ffmpeg`, que já vem na imagem do `Containerfile`. **Rodando fora dela, instale o `ffmpeg`.**
Os limites de tamanho e duração estão em `app.gallery.*`.

## Configuração

No perfil `local` tudo funciona sem configurar nada (os arquivos pendentes ficam em `data/uploads-private/`).

Em produção, com o S3, é preciso:

1. criar o bucket privado (`S3_PRIVATE_BUCKET`, padrão `uploads`), **sem acesso público**, e dar à chave da aplicação
   leitura e escrita nele;
2. para o envio de vídeos, expor a API S3 para o navegador e definir `S3_PUBLIC_ENDPOINT` com esse endereço. Sem isso,
   fotos e links funcionam e o envio de vídeos responde que não está disponível;
3. configurar CORS no bucket privado, permitindo `PUT` com o cabeçalho `Content-Type` a partir da origem do frontend;
4. conferir se o proxy na frente do Garage aceita corpos de até 1 GB.

Detalhes do armazenamento em [armazenamento-de-arquivos.md](armazenamento-de-arquivos.md).
