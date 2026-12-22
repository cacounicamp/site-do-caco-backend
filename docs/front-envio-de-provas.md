# Front do envio de provas: o que lembrar

O backend está pronto; faltam a tela do estudante e a do admin. Todas as rotas abaixo levam o prefixo `/api`.
Os formatos exatos estão em `/api/v3/api-docs`.

## Antes de tudo: provas sem ano

O ano agora é opcional e o front ainda não sabe disso:

- `examSchema.ts` e `ExamFormDialog.tsx`: o ano é obrigatório; deve poder ficar vazio. Para apagar o ano de uma prova
  existente, mandar `removeYear: true` no `PUT`.
- `ExamRows.tsx`: mostrar "Desconhecido" quando `year` for `null`.
- `ExamItem.tsx`: o título hoje viraria "P1 - null".
- `AdminExamBankPage.tsx`: `b.year - a.year` trata `null` como ano 0.

## Tela do estudante

### Envio

`POST /private/user/exam-submissions`, `multipart/form-data`, com login.

| Campo | Regra |
|---|---|
| `files` | um PDF, **ou** de 1 a 10 fotos JPEG/PNG (repetir o campo, na ordem das páginas) |
| `subjectCode` **ou** `newSubjectCode` + `newSubjectName` | obrigatório, um dos dois |
| `typeId` **ou** `newTypeName` | obrigatório, um dos dois |
| `professorId` **ou** `newProfessorName` | opcional ("não sei": não mandar nenhum) |
| `year` | opcional, de 1970 até o ano atual |
| `note` | opcional, até 500 caracteres |

Não mande campo vazio junto da alternativa. As listas vêm de `/public/exams/subjects/all`,
`/public/exams/professors` (paginado, com `?name=`) e `/public/exams/types`.

A resposta é **201 sem corpo**: não tente ler JSON. Não há como listar, acompanhar ou retirar um envio, porque ele é
anônimo.

### Avisos para mostrar **antes** de enviar

- "Cubra ou corte seu nome, RA e nota. Não conseguimos fazer isso por você."
- "O envio é anônimo: você não vai conseguir acompanhar nem apagar depois."
- "Só envie provas e listas. Um admin revisa antes de publicar."
- Depois do envio: "Recebido! Vai aparecer no banco depois da revisão."

### Cuidados

- **Confirme antes de enviar** (e mostre a prévia das fotos, com ordem editável): não dá para desfazer.
- **Fotos de iPhone:** HEIC é recusado. Com `accept="application/pdf,image/jpeg,image/png"` o iOS costuma converter
  sozinho; teste num aparelho.
- **Tamanho:** cada arquivo até 30 MB, a soma até 60 MB. Confira no navegador antes, porque um envio grande demais
  pode cair como erro de rede em vez de devolver o 413. Comprimir as fotos no navegador (lado maior de uns 2400 px)
  deixa o envio muito mais rápido e não perde nada, pois o servidor reduz para isso de qualquer forma.
- PDF com senha ou com mais de 60 páginas é recusado.
- O envio pode demorar: bloqueie o botão e mostre progresso.
- Antes de sugerir algo novo, a pessoa deve conseguir **buscar** nas opções existentes. Deixe "não está na lista" como
  último item.
- Não grave o envio em `localStorage` nem em ferramentas de analytics: é o que liga a pessoa à prova.
- Limite de 5 por dia por conta. Usuário sem o formulário de perfil preenchido é barrado.

## Tela do admin

### Fila

`GET /admin/exam-submissions?page=0&size=20` (mais antigos primeiro) e `GET /admin/exam-submissions/{id}`.

- `subject`, `professor`, `type`: `suggested: true` é sugestão. Destaque visualmente e ofereça os de `similar`.
- `professor` vem `null` quando o estudante não soube.
- `suggested: false` com `name: null` significa que o registro foi apagado depois do envio: peça outro.
- `duplicates`: avise quando `identicalPending > 0`, ou `identicalExamIds` / `sameDescriptionExamIds` não estiverem
  vazios.
- `fileUrl` vale **1 hora**; se der 404, busque o envio de novo. **Abra em nova aba:** o servidor manda
  `X-Frame-Options: DENY`, então `<iframe>` não funciona.

### Checklist para mostrar ao admin

1. Tem nome, RA, nota ou assinatura de alguém na página? Trocar o arquivo.
2. É mesmo uma prova daquela disciplina?
3. Já existe professor, disciplina ou tipo parecido? Usar o existente.
4. Nome novo está padronizado (sem "Prof.", nome completo, maiúsculas certas)?
5. Já existe essa prova no banco?

### Trocar o arquivo

`PUT /admin/exam-submissions/{id}/file`, `multipart/form-data`, só o campo `files` (mesmas regras do envio). Para
tarjar, o admin baixa, edita fora do site e sobe de novo. Devolve o envio atualizado.

### Aprovar

`POST /admin/exam-submissions/{id}/approve`, JSON:

```json
{
  "subjectCode": "MC102",
  "newProfessorName": "Maria da Silva",
  "typeId": "…",
  "year": 2025
}
```

- **Mande todos os valores finais.** Nada é herdado do envio: campo omitido fica vazio. Pré-preencha o formulário com
  o que veio.
- Para cada campo, o existente ou o novo: `subjectCode` | `newSubject: {subjectCode, name}`, `typeId` | `newTypeName`,
  `professorId` | `newProfessorName`. Professor e ano podem ficar de fora.
- Criar algo que já existe devolve 400; o envio continua na fila.
- Devolve 201 com a prova criada.

### Recusar

`DELETE /admin/exam-submissions/{id}`. Apaga o arquivo sem volta: peça confirmação.

## Erros

Corpo com `message` em português, pronta para mostrar.

| Status | Quando |
|---|---|
| 400 | regra ou validação (limite diário, fila cheia, arquivo que já foi removido e bloqueado) |
| 401 / 403 | sem login ou sem permissão |
| 404 | o envio já foi aprovado ou recusado por outro admin: recarregue a fila |
| 413 | arquivo grande demais |
| 429 | muitas requisições em pouco tempo |

## Para testar

- Em produção, se houver um proxy na frente, o limite de corpo dele precisa aceitar 60 MB (no nginx,
  `client_max_body_size`).
- Em produção, defina `APP_BASE_URL` com o endereço público da API (com o `/api`). Sem isso o `fileUrl` vem relativo
  (`/api/public/...`), o que só funciona se o front e a API estiverem no mesmo domínio.
