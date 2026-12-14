package com.caco.sitedocaco.shared.config.local.seed;

import com.caco.sitedocaco.shared.util.SearchText;

import java.util.List;
import java.util.Random;

/** Nomes, frases e sorteios usados pelos seeders. Tudo é inventado. */
public final class FakeData {

    private static final List<String> FIRST_NAMES = List.of(
            "Ana", "Beatriz", "Bruno", "Caio", "Camila", "Carolina", "Davi", "Eduarda", "Enzo", "Fernanda",
            "Gabi", "Giovana", "Guilherme", "Helena", "Heitor", "Isabela", "João", "Júlia", "Kaique", "Larissa",
            "Laura", "Leonardo", "Letícia", "Lucas", "Luiza", "Marcos", "Mariana", "Mateus", "Natália", "Nicolas",
            "Otávio", "Paula", "Pedro", "Rafaela", "Renato", "Sofia", "Tainá", "Thiago", "Valentina", "Vinícius",
            "Yasmin", "Ian", "Noah", "Ariel", "Dominique", "Alex", "Luan", "Íris", "Cecília", "André");

    private static final List<String> LAST_NAMES = List.of(
            "Almeida", "Alves", "Araújo", "Barbosa", "Barros", "Batista", "Borges", "Campos", "Cardoso", "Carvalho",
            "Castro", "Cavalcanti", "Correia", "Costa", "Cunha", "Dias", "Duarte", "Farias", "Fernandes", "Ferreira",
            "Freitas", "Gomes", "Gonçalves", "Grabalos", "Lima", "Lopes", "Machado", "Marques", "Martins", "Melo", "Mendes",
            "Miranda", "Monteiro", "Moraes", "Moreira", "Nascimento", "Nogueira", "Oliveira", "Pereira", "Pinto",
            "Ramos", "Rezende", "Ribeiro", "Rocha", "Sales", "Santana", "Silva", "Souza", "Teixeira", "Vasconcelos",
            "Vieira", "Nakamura", "Sato", "Yamamoto", "Bianchi", "Schmidt", "Kowalski");

    private static final List<String> SENTENCES = List.of(
            "A participação é aberta a todes, de qualquer curso ou ano.",
            "Não é preciso ter experiência: a ideia é aprender na prática.",
            "Quem puder, leve o próprio notebook com a bateria carregada.",
            "Haverá café, pão de queijo e um espaço para conversar depois.",
            "As vagas são limitadas pelo tamanho da sala, então chegue cedo.",
            "O material usado será disponibilizado no site depois do encontro.",
            "A organização está por conta das comissões do CACo, com apoio de voluntáries.",
            "Dúvidas podem ser enviadas pelo e-mail da gestão ou no grupo do curso.",
            "Este é um bom momento para conhecer veteranes e tirar dúvidas sobre o curso.",
            "A programação pode mudar; acompanhe os informes para não perder nada.",
            "Contamos com a presença de vocês para fazer dar certo.",
            "Ao final, haverá um formulário curto de avaliação para melhorar as próximas edições.",
            "Caloures têm prioridade nas primeiras vagas.",
            "Se precisar de acessibilidade ou tiver alguma restrição alimentar, avise com antecedência.");

    private FakeData() {
    }

    public static <T> T pick(Random random, List<T> options) {
        return options.get(random.nextInt(options.size()));
    }

    /** Verdadeiro em cerca de {@code percent}% das vezes. */
    public static boolean chance(Random random, int percent) {
        return random.nextInt(100) < percent;
    }

    public static String firstName(Random random) {
        return pick(random, FIRST_NAMES);
    }

    public static String lastName(Random random) {
        return pick(random, LAST_NAMES);
    }

    public static String fullName(Random random) {
        String name = firstName(random) + " " + lastName(random);
        return chance(random, 30) ? name + " " + lastName(random) : name;
    }

    public static String sentences(Random random, int count) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) text.append(' ');
            text.append(pick(random, SENTENCES));
        }
        return text.toString();
    }

    /** "Recepção de Caloures #2" vira "recepcao-de-caloures-2". */
    public static String slug(String text) {
        return SearchText.normalize(text).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }
}
