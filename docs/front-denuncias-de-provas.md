# Front das correções e denúncias de provas: o que lembrar

O backend está pronto; faltam o botão e o formulário na prova, a tela "minhas denúncias" e a fila do admin. Todas as
rotas levam o prefixo `/api`. Os formatos exatos estão em `/api/v3/api-docs`.

Aqui, ao contrário do envio de provas, **a pessoa é identificada** (só para os admins). Não há anonimato a proteger.

## Tela do estudante

### Botão "Reportar problema"

Em cada prova (lista e página da prova), só para quem está logado. Abre um formulário com duas opções:

- **"Está classificada errado"** (`CORRECTION`)
- **"Esta prova não deveria estar aqui"** (`REMOVAL`)

### Enviar

`POST /private/user/exam-reports`, JSON. Respostas: 201 com a denúncia criada.

Campos comuns: `examId`, `kind`, `explanation` (**obrigatória, de 20 a 1000 caracteres**: mostre um contador).

**Remoção** (`REMOVAL`): `reason` é obrigatório e **não pode vir com sugestões**.

| `reason` | Texto sugerido |
|---|---|
| `PERSONAL_DATA` | Tem dados pessoais (nome, RA, nota) |
| `COPYRIGHT` | Direitos autorais ou pedido do professor |
| `WRONG_FILE` | Arquivo errado ou corrompido |
| `DUPLICATE` | Já existe no banco |
| `OTHER` | Outro |

**Correção** (`CORRECTION`): **não** leva `reason`, e **pelo menos um** campo abaixo precisa vir preenchido. Cada item é
"um existente **ou** um novo **ou** nada":

| O que mudar | Campos |
|---|---|
| Disciplina | `subjectCode` **ou** `newSubjectCode` + `newSubjectName` |
| Tipo | `typeId` **ou** `newTypeName` |
| Professor | `professorId` **ou** `newProfessorName` **ou** `noProfessor: true` ("não tem professor") |
| Ano | `year` **ou** `noYear: true` ("não tem ano") |

As opções existentes vêm de `/public/exams/subjects/all`, `/public/exams/professors` (paginado, `?name=`) e
`/public/exams/types`. Pré-selecione o valor atual da prova, para a pessoa só mexer no que está errado, e **não mande**
o que ela não mudou.

### Cuidados

- Pergunte primeiro o que é, e só então mostre os campos de cada caso.
- Para `PERSONAL_DATA`, avise: "Não cole os dados pessoais na explicação."
- Uma denúncia aberta por pessoa, prova e tipo (um `400` se repetir): desabilite o botão ou mostre "você já
  denunciou" a partir de `/mine`. Limite de 10 por dia.
- Depois do envio: "Recebido! Um admin vai analisar e você verá a resposta em *Minhas denúncias*."
- Denúncias de provas que sumiram (removidas) continuam em `/mine`, com `examTitle` como título: não tente abrir a
  prova pelo `examId`.

### Minhas denúncias

`GET /private/user/exam-reports/mine`, da mais recente para a mais antiga.

- `status`: `OPEN` (aguardando), `RESOLVED` (aceita ou prova removida), `DISMISSED` (recusada).
- `response`: o que o admin escreveu. Sempre mostre quando existir; em `DISMISSED` ela sempre existe.
- `proposed`: só em correções. Cada campo (`subject`, `professor`, `type`) vem vazio se a pessoa não sugeriu mudar.
  `suggested: true` é um nome novo, que ainda não existe no banco.
- `DELETE /private/user/exam-reports/{id}` retira uma denúncia **aberta** (204). Em outra, 400.
- `reporter` vem sempre vazio para o próprio estudante.

## Tela do admin

### Fila

`GET /admin/exam-reports?page=0&size=20`: **uma entrada por prova**, com todas as suas denúncias abertas, a denúncia
mais antiga primeiro.

- `exam` traz a classificação **atual** (`title`, `subjectCode`, `typeName`, `professorName`, `year`) e `fileUrl`, o
  link público do PDF: abra em nova aba, para o admin conferir.
- `exam: null` significa que a prova já não existe (por exemplo, a disciplina foi apagada depois da denúncia). As
  denúncias dela só podem ser recusadas, com uma resposta.
- `reports[].reporter` mostra nome e e-mail de quem denunciou. **Nunca exiba isso fora da área de admin.**
- Em correções, `proposed` mostra o que foi sugerido, com `similar` para nomes novos (professor, tipo, disciplina que
  já existem parecidos): ofereça "usar o existente".
- Destaque `reason: PERSONAL_DATA`: é o caso mais urgente, porque a prova está pública agora.

### Corrigir

`POST /admin/exam-reports/exams/{examId}/apply-correction`, JSON:

```json
{
  "classification": {
    "subjectCode": "MC102",
    "typeId": "…",
    "newProfessorName": "Maria da Silva",
    "year": 2023
  },
  "response": "Obrigado, corrigido!"
}
```

- **Mande todos os valores finais**, não só o que mudou. Pré-preencha com a classificação atual e aplique a sugestão por
  cima. **Professor e ano vazios apagam o valor** da prova.
- Cada item é "existente ou novo": `subjectCode` | `newSubject: {subjectCode, name}`, `typeId` | `newTypeName`,
  `professorId` | `newProfessorName`. Criar algo que já existe dá 400 e nada muda.
- `response` é opcional e vai para todos que pediram correção dessa prova. Sem ela, vale "Correção aplicada.".
- Só as denúncias de **correção** são fechadas. Os pedidos de remoção continuam abertos.
- Devolve a prova atualizada.

### Remover

`POST /admin/exam-reports/exams/{examId}/remove`, JSON (o corpo é opcional):

```json
{ "blockFile": true, "response": "Removida: tinha nome e RA." }
```

- **Apaga a prova e o arquivo, sem volta:** peça confirmação e mostre o título da prova.
- Fecha **todas** as denúncias abertas dela, de correção ou de remoção. Sem `response`, vale "A prova foi removida.".
- `blockFile: true` impede que o mesmo PDF seja enviado de novo. Deixe marcado por padrão em `PERSONAL_DATA` e
  `COPYRIGHT`. **Só funciona em provas que vieram de envios de estudantes**; nas antigas é ignorado sem aviso.
- Responde 204. Se a prova já não existe, 404: recarregue a fila.

### Recusar

`POST /admin/exam-reports/{reportId}/dismiss`, JSON `{ "response": "…" }`. **A resposta é obrigatória**, porque quem
denunciou vai lê-la. Peça um texto curto, e sugira exemplos: "A classificação está correta, conferimos com o PDF".

Recusa uma denúncia só; as outras da mesma prova continuam abertas.

### Checklist para mostrar ao admin

1. Abri o PDF? A classificação sugerida bate com o que está escrito nele?
2. Já existe professor, disciplina ou tipo parecido? Usar o existente.
3. Nome novo está padronizado (sem "Prof.", nome completo, maiúsculas certas)?
4. Em dados pessoais: é só tarjar? Hoje não dá para trocar o arquivo de uma prova publicada, então a saída é remover e
   pedir que reenviem (marque `blockFile` **só** se o arquivo original não puder voltar).

## Erros

Corpo com `message` em português, pronta para mostrar.

| Status | Quando |
|---|---|
| 400 | regra ou validação (explicação curta, sugestão inválida, denúncia repetida, limite diário, denúncia já analisada) |
| 401 / 403 | sem login ou sem permissão |
| 404 | prova ou denúncia que não existe (mais) |
| 429 | muitas requisições em pouco tempo |
