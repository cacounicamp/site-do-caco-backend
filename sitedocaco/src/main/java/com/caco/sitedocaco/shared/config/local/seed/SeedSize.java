package com.caco.sitedocaco.shared.config.local.seed;

/** Quanto de dado de exemplo gerar. As quantidades de cada um estão em {@link SeedItem}. */
public enum SeedSize {
    /** Só o essencial, com conteúdo fixo. É o que os testes automatizados usam. */
    MINIMAL,
    /** O bastante para ver as telas preenchidas; sobe em poucos segundos. */
    SMALL,
    /** Padrão: listas com várias páginas, como num site em uso. */
    MEDIUM,
    /** Para procurar problema de desempenho: milhares de registros. */
    LARGE
}
