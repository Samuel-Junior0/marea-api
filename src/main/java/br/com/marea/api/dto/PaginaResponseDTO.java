package br.com.marea.api.dto;

import lombok.Getter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Envelope estável para todas as listagens paginadas da API.
 *
 * <p>O conteúdo fica em {@code content}; os metadados permitem ao cliente
 * navegar sem depender de detalhes internos do Spring Data.</p>
 */
@Getter
public class PaginaResponseDTO<T> {

    private final List<T> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;
    private final boolean first;
    private final boolean last;
    private final String sort;

    private PaginaResponseDTO(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            String sort) {

        this.content = content;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.first = first;
        this.last = last;
        this.sort = sort;
    }

    /**
     * Converte uma página do Spring Data no envelope público da API.
     */
    public static <T> PaginaResponseDTO<T> de(Page<T> pagina) {

        return new PaginaResponseDTO<>(
                pagina.getContent(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages(),
                pagina.isFirst(),
                pagina.isLast(),
                descreverOrdenacao(pagina.getSort()));
    }

    private static String descreverOrdenacao(Sort sort) {

        return sort.stream()
                .map(ordenacao -> ordenacao.getProperty() + ","
                        + ordenacao.getDirection().name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(";"));
    }
}
