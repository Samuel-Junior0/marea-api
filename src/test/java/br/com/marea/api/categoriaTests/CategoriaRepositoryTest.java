
package br.com.marea.api.categoriaTests;

import br.com.marea.api.model.Categoria;
import br.com.marea.api.repository.CategoriaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CategoriaRepositoryTest {

    @Autowired
    private CategoriaRepository categoriaRepository;

    private Categoria criarCategoria() {
        Categoria categoria = new Categoria();
        categoria.setNome("Eletrônicos");
        categoria.setSlug("eletronicos");
        categoria.setDescricao("Produtos eletrônicos");
        categoria.setAtivo(true);

        return categoriaRepository.save(categoria);
    }

    @Test
    void deveCadastrarCategoria() {
        Categoria categoria = criarCategoria();

        assertNotNull(categoria.getId());
        assertEquals("Eletrônicos", categoria.getNome());
    }

    @Test
    void deveBuscarCategoriaPorId() {
        Categoria categoria = criarCategoria();

        Optional<Categoria> resultado =
                categoriaRepository.findById(categoria.getId());

        assertTrue(resultado.isPresent());
        assertEquals("Eletrônicos", resultado.get().getNome());
    }

    @Test
    void deveAtualizarCategoria() {
        Categoria categoria = criarCategoria();

        categoria.setNome("Informática");
        categoria.setSlug("informatica");

        Categoria atualizada = categoriaRepository.save(categoria);

        assertEquals("Informática", atualizada.getNome());
        assertEquals("informatica", atualizada.getSlug());
    }

    @Test
    void deveDeletarCategoria() {
        Categoria categoria = criarCategoria();
        Long id = categoria.getId();

        categoriaRepository.deleteById(id);

        assertFalse(categoriaRepository.findById(id).isPresent());
    }

    @Test
    void deveBuscarCategoriaPorNome() {
        criarCategoria();

        Optional<Categoria> resultado =
                categoriaRepository.findByNomeIgnoreCase("ELETRÔNICOS");

        assertTrue(resultado.isPresent());
    }

    @Test
    void deveBuscarCategoriaPorSlug() {
        criarCategoria();

        Optional<Categoria> resultado =
                categoriaRepository.findBySlugIgnoreCase("eletronicos");

        assertTrue(resultado.isPresent());
    }

    @Test
    void deveVerificarSeCategoriaExistePorNome() {
        criarCategoria();

        assertTrue(
                categoriaRepository.existsByNomeIgnoreCase("Eletrônicos")
        );
    }

    @Test
    void deveVerificarSeCategoriaExistePorSlug() {
        criarCategoria();

        assertTrue(categoriaRepository.existsBySlugIgnoreCase("eletronicos"));
    }

    @Test
    void deveBuscarCategoriasPorStatus() {
        criarCategoria();

        List<Categoria> resultado =
                categoriaRepository.findByAtivo(true);

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarCategoriaPorParteDoNome() {
        criarCategoria();

        List<Categoria> resultado =
                categoriaRepository.findByNomeContainingIgnoreCase("trôn");

        assertFalse(resultado.isEmpty());
    }
}
