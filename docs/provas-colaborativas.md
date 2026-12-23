# Provas colaborativas

Dois fluxos permitem que estudantes ajudem a manter o banco de provas. Em ambos, **nada muda no banco de provas sem
decisão de admins**. As telas ainda não existem.

## Envio de provas

Estudantes com login mandam um PDF, ou até 10 fotos que viram um PDF, e podem sugerir disciplina, professorie e tipo que
ainda não existem. Admins conferem, padronizam os nomes e aprovam.

| Rota | Quem | O que faz |
|---|---|---|
| `POST /private/user/exam-submissions` | estudante | envia (`multipart/form-data`) |
| `GET /admin/exam-submissions` e `/{id}` | admin | fila, com parecidos e duplicatas |
| `PUT /admin/exam-submissions/{id}/file` | admin | troca o arquivo (por exemplo, uma versão tarjada) |
| `POST /admin/exam-submissions/{id}/approve` | admin | cria o que for novo e publica a prova |
| `DELETE /admin/exam-submissions/{id}` | admin | recusa e apaga o arquivo |

- **Nada é criado antes da aprovação.** Disciplina, professorie e tipo sugeridos ficam como texto no envio. Ao aprovar, a
  pessoa admin manda os valores finais, e tudo é criado numa transação só: ou tudo, ou nada.
- **Anonimato:** o envio não guarda quem enviou, e a data não tem hora. O limite diário é uma contagem por conta só em
  memória, que recomeça quando a aplicação reinicia: no banco, ela revelaria quem enviou em cada dia. **Não registre o usuário em logs desse fluxo.** Os logs de acesso do proxy e as datas
  dos arquivos no bucket ainda permitiriam um cruzamento por quem opera o servidor.
- **Metadados:** os do PDF e o EXIF das fotos são removidos. **Nome, RA e nota escritos na página não são detectados**:
  quem confere é a moderação.
- Os arquivos ficam na [área privada](armazenamento-de-arquivos.md#área-privada) até a decisão.
- **Duplicatas:** admins recebem um aviso quando o arquivo já existe na fila ou no banco, ou quando há prova com a mesma
  disciplina, tipo, ano e professorie.
- **Limites:** `app.exams.submissions.max-per-day` (5 por conta) e `app.exams.submissions.max-pending` (200 na fila).
  PDFs com senha ou com mais de 60 páginas são recusados.

## Correções e denúncias

Estudantes com login pedem a **correção** da classificação de uma prova (disciplina, professorie, tipo, ano) ou a sua
**remoção**, sempre com uma explicação. Aqui a pessoa **é identificada**, mas só para admins.

| Rota | Quem | O que faz |
|---|---|---|
| `POST /private/user/exam-reports` | estudante | denuncia (JSON) |
| `GET /private/user/exam-reports/mine` | estudante | acompanha as suas, com a resposta do admin |
| `DELETE /private/user/exam-reports/{id}` | estudante | retira uma ainda aberta |
| `GET /admin/exam-reports` | admin | fila, agrupada por prova |
| `POST /admin/exam-reports/exams/{examId}/apply-correction` | admin | aplica a correção e fecha as de correção |
| `POST /admin/exam-reports/exams/{examId}/remove` | admin | apaga a prova **e o arquivo**, e fecha todas |
| `POST /admin/exam-reports/{id}/dismiss` | admin | recusa uma denúncia, com resposta obrigatória |

- Apagar uma prova (por aqui, pelo admin de provas ou apagando a disciplina) **apaga o arquivo** e fecha as denúncias
  abertas. A denúncia guarda um título da prova, para quem denunciou ainda ver a resposta depois.
- `blockFile` na remoção impede que o mesmo PDF seja enviado de novo (por SHA-256). **Só vale para provas que vieram de
  envios de estudantes**: as antigas não têm o hash.
- **Limites:** uma denúncia aberta por pessoa, prova e tipo, e `app.exams.reports.max-per-day` (10 por conta).
