package br.com.marea.api.categoriaTests;

import br.com.marea.api.dto.CategoriaDTOS.CategoriaRequestDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaResponseDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaUpdateDTO;
import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.service.CategoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ActiveProfiles("test")
@SpringBootTest
@Transactional
class CategoriaServiceIntegrationTest {

    @Autowired
    private CategoriaService categoriaService;

    private String sufixo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private CategoriaRequestDTO request(
            String nome,
            String slug,
            String descricao) {

        CategoriaRequestDTO dto = new CategoriaRequestDTO();
        dto.setNome(nome);
        dto.setSlug(slug);
        dto.setDescricao(descricao);

        return dto;
    }

    @Test
    void deveBuscarCategoriaIgnorandoCaixaNoNomeESlug() {
        String sufixo = sufixo();

        CategoriaResponseDTO criada = categoriaService.cadastrar(
                request("Suéter " + sufixo,
                        "Sueter-Moda-" + sufixo,
                        "Roupas de inverno"));

        assertEquals("Suéter " + sufixo, criada.getNome());
        assertEquals("Sueter-Moda-" + sufixo, criada.getSlug());

        assertEquals(criada.getId(),
                categoriaService.buscarPorNome("suéter " + sufixo).getId());
        assertEquals(criada.getId(),
                categoriaService.buscarPorNome("SUÉTER " + sufixo).getId());
        assertEquals(criada.getId(),
                categoriaService.buscarPorSlug("sueter-moda-" + sufixo).getId());
        assertEquals(criada.getId(),
                categoriaService.buscarPorSlug("SUETER-MODA-" + sufixo).getId());
        assertEquals(criada.getId(),
                categoriaService.buscarDetalhadaPorNome("suéter " + sufixo).getId());
        assertEquals(criada.getId(),
                categoriaService.buscarDetalhadaPorSlug("SUETER-MODA-" + sufixo).getId());
    }

    @Test
    void deveCadastrarCategoriaSemDescricao() {
        String sufixo = sufixo();

        CategoriaResponseDTO criada = assertDoesNotThrow(() ->
                categoriaService.cadastrar(
                        request("Sem Descrição " + sufixo,
                                "sem-descricao-" + sufixo,
                                null)));

        assertNull(criada.getDescricao());
    }

    @Test
    void deveImpedirSlugDuplicadoIgnorandoCaixa() {
        String sufixo = sufixo();

        categoriaService.cadastrar(
                request("Suéter " + sufixo, "Sueter-" + sufixo, "Roupas"));

        assertThrows(InformacaoJaCadastradaException.class, () ->
                categoriaService.cadastrar(
                        request("Outra Categoria " + sufixo,
                                "sueter-" + sufixo,
                                "Outras")));
    }

    @Test
    void devePreservarCaixaAoAtualizarCategoria() {
        String sufixo = sufixo();

        CategoriaResponseDTO criada = categoriaService.cadastrar(
                request("Suéter " + sufixo, "Sueter-" + sufixo, "Roupas"));

        CategoriaUpdateDTO dto = new CategoriaUpdateDTO();
        dto.setNome("SUÉTER Atualizado " + sufixo);
        dto.setSlug("Sueter-Atualizado-" + sufixo);
        dto.setDescricao("Nova Descrição");

        CategoriaResponseDTO atualizada =
                categoriaService.atualizar(criada.getId(), dto);

        assertEquals("SUÉTER Atualizado " + sufixo, atualizada.getNome());
        assertEquals("Sueter-Atualizado-" + sufixo, atualizada.getSlug());
        assertEquals("Nova Descrição", atualizada.getDescricao());
    }
}
