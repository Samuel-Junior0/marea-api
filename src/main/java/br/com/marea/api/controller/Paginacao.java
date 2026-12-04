package br.com.marea.api.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Centraliza os parâmetros de paginação e a lista de campos ordenáveis
 * aceitos por cada listagem.
 */
final class Paginacao {

    static final String TAMANHO_PADRAO = "20";
    static final int TAMANHO_MAXIMO = 100;

    static final Map<String, String> CAMPOS_PRODUTO = camposOrdenados(
            "id", "nome", "preco", "criadoEm", "atualizadoEm");

    static final Map<String, String> CAMPOS_CATEGORIA = camposOrdenados(
            "id", "nome", "criadoEm", "atualizadoEm");

    static final Map<String, String> CAMPOS_PEDIDO = camposOrdenados(
            "id", "status", "total", "criadoEm", "atualizadoEm");

    static final Map<String, String> CAMPOS_USUARIO = camposOrdenados(
            "id", "nome", "email", "criadoEm", "atualizadoEm");

    static final Map<String, String> CAMPOS_ENDERECO = camposOrdenados(
            "id", "cidade", "uf", "criadoEm", "atualizadoEm");

    static final Map<String, String> CAMPOS_CUPOM = camposOrdenados(
            "id", "codigo", "fimEm", "quantidadeUsada", "criadoEm", "atualizadoEm");

    private Paginacao() {
    }

    /**
     * Monta um mapa imutável preservando a ordem em que os campos foram
     * informados, para que as mensagens de erro sejam determinísticas.
     */
    private static Map<String, String> camposOrdenados(String... campos) {

        Map<String, String> mapa = new LinkedHashMap<>();

        for (String campo : campos) {
            mapa.put(campo, campo);
        }

        return Collections.unmodifiableMap(mapa);
    }

    /**
     * Monta o {@link Pageable} validando página, tamanho e ordenação.
     *
     * @param sort ordenação no formato {@code campo,asc|desc}
     */
    static Pageable criar(
            int page,
            int size,
            String sort,
            Map<String, String> camposPermitidos,
            String ordenacaoPadrao) {

        if (page < 0) {
            throw new IllegalArgumentException("A página não pode ser negativa");
        }

        if (size < 1 || size > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "O tamanho da página deve estar entre 1 e " + TAMANHO_MAXIMO);
        }

        String ordenacao = sort == null || sort.isBlank()
                ? ordenacaoPadrao
                : sort.trim();

        String[] partes = ordenacao.split(",", -1);

        if (partes.length > 2) {
            throw new IllegalArgumentException(
                    "A ordenação deve seguir o formato campo,asc|desc");
        }

        String campo = partes[0].trim();

        if (campo.isEmpty()) {
            throw new IllegalArgumentException(
                    "A ordenação deve seguir o formato campo,asc|desc");
        }

        String propriedade = camposPermitidos.get(campo);

        if (propriedade == null) {
            throw new IllegalArgumentException(
                    "Campo de ordenação inválido: " + campo
                            + ". Campos permitidos: "
                            + String.join(", ", camposPermitidos.keySet()));
        }

        Sort.Direction direcao = Sort.Direction.ASC;

        if (partes.length == 2) {
            String valorDirecao = partes[1].trim().toLowerCase(Locale.ROOT);

            direcao = switch (valorDirecao) {
                case "asc" -> Sort.Direction.ASC;
                case "desc" -> Sort.Direction.DESC;
                default -> throw new IllegalArgumentException(
                        "A direção da ordenação deve ser asc ou desc");
            };
        }

        Sort ordenacaoFinal = Sort.by(direcao, propriedade);

        // O id garante ordem determinística quando o campo principal empata.
        if (!"id".equals(propriedade)) {
            ordenacaoFinal = ordenacaoFinal.and(Sort.by(Sort.Direction.ASC, "id"));
        }

        return PageRequest.of(page, size, ordenacaoFinal);
    }
}
