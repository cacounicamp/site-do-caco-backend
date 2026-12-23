# Contribuindo

Agradecemos o interesse em ajudar! Este documento explica como propor e entregar uma mudança sem surpresas para ninguém.

## Antes de começar

1. **Veja nas Issues** se a proposta já foi registrada.
   - Se existir, comente dizendo que pretende trabalhar nela e aguarde a confirmação, ou combine a colaboração com quem
     já estiver responsável.
   - Se não existir, **abra uma Issue** descrevendo a proposta **antes** de escrever código. Assim evitamos trabalho
     perdido em algo que não vamos aceitar ou que já está em andamento.
2. Rode o projeto na sua máquina: [docs/ambiente-local.md](docs/ambiente-local.md). Basta o JDK 21.
3. Leia [docs/arquitetura.md](docs/arquitetura.md). Ele mostra onde cada coisa vai e o passo a passo para criar uma
   funcionalidade nova.

## Fluxo

1. Faça um **fork** do repositório e crie uma branch a partir de `development`. Um nome como `feature/assunto`,
   `fix/assunto` ou `chore/assunto` ajuda.
2. Faça as alterações seguindo as [convenções do projeto](docs/arquitetura.md).
3. Confira que tudo passa:

   ```bash
   cd sitedocaco && ./mvnw test
   ```

4. Abra um **Pull Request** do seu fork para a branch `development` do repositório original.

## Commits

Mensagens curtas, em português, no formato `área: o que mudou`, em minúsculas:

```
provas: ano opcional
eventos: imagens de capa em 16:9
galeria: ffmpeg com prioridade baixa e sem reconversão de vídeos que já são H.264
```

Um assunto por commit. Se precisar de mais contexto, escreva no corpo da mensagem: o *porquê*, não o quê.

## O que esperamos num PR

**Na descrição:**

- o que mudou e **por quê**, com a Issue relacionada (`Fecha #123`);
- como testar, se não for óbvio;
- o impacto no **frontend**, se a API mudou (rota, campo novo ou removido, regra nova);
- o que faz a **migração do banco**, se houver uma, e se ela apaga ou altera dados que já existem.
  Veja [Banco de dados](docs/arquitetura.md#banco-de-dados).

**No código:**

- [ ] `./mvnw test` passa;
- [ ] o comportamento novo tem teste, e um bug corrigido tem um teste que o reproduz;
- [ ] a rota nova tem o prefixo certo, `@PreAuthorize` e, se grava dados, `@RateLimit`;
- [ ] se mudou uma entidade, a migração está em `db/migration`;
- [ ] se mexeu em consultas ou entidades, funciona em **SQLite e PostgreSQL**;
- [ ] uma funcionalidade nova tem dados de exemplo (`LocalSeeder`), para o ambiente local mostrá-la;
- [ ] a documentação afetada foi atualizada (o README e a pasta [docs/](docs/));
- [ ] **nenhum segredo** (senhas, chaves, `.env`) e nenhum arquivo gerado (`data/`, `target/`) foi incluído.

PRs pequenos e focados são revisados mais rápido. Se a mudança cresceu, divida.

## Linguagem

Os textos do projeto (documentação, mensagens, comentários e dados de exemplo) usam **linguagem neutra em gênero**,
sem esconder o gênero: use as formas com "e" (usuáries, professories, alune, todes) ou termos que já são neutros
("estudantes", "a pessoa", "quem"). Evite o masculino como genérico ("todos", "o usuário", "o admin", "logados").
Identificadores no código (`ADMIN`, `Professor`, `/professors`) ficam como são, para não quebrar a API nem o banco.

## Segurança

Encontrou uma falha de segurança? **Não a descreva numa Issue pública.** Procure diretamente quem mantém o projeto
(quem mantém o projeto aparece na página da organização no GitHub).

## Uso de Large Language Models (LLMs)

Para manter o código legível e eficiente, todo código gerado por LLMs, como Codex, Claude, Gemini ou Copilot, deve ser
revisado antes de ser incluído em um commit. Quem abre o PR responde por cada linha dele, inclusive as geradas:
entenda o que está enviando, e não cole segredos nem dados pessoais em ferramentas externas.

## Licença

Ao contribuir, você concorda que o seu código seja distribuído sob a [GPL-3.0](LICENSE), a licença do projeto.
