package br.com.marea.api.paginacaoTests;

import br.com.marea.api.dto.CategoriaDTOS.CategoriaDetalhadaResponseDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoDetalhadoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoDetalhadoResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.CategoriaService;
import br.com.marea.api.service.EnderecoService;
import br.com.marea.api.service.ProdutoService;
import br.com.marea.api.service.UsuarioService;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:paginacao-listagens-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@Transactional
class PaginacaoListagensIntegrationTest {

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EnderecoService enderecoService;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EnderecoRepository enderecoRepository;

    private String sufixo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private Categoria criarCategoria(String nome, boolean ativo) {
        Categoria categoria = new Categoria();
        categoria.setNome(nome + " " + sufixo());
        categoria.setSlug("cat-" + sufixo());
        categoria.setAtivo(ativo);
        return categoriaRepository.save(categoria);
    }

    private Produto criarProduto(
            Categoria categoria,
            String nome,
            boolean ativo,
            boolean publicado) {

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome(nome);
        produto.setSlug("produto-" + sufixo());
        produto.setPreco(new BigDecimal("100.00"));
        produto.setAtivo(ativo);
        produto.setPublicado(publicado);
        return produtoRepository.save(produto);
    }

    private Usuario criarUsuario(String nome, boolean ativo) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail("usuario-" + sufixo() + "@teste.com");
        usuario.setSenhaHash("hash");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(ativo);
        return usuarioRepository.save(usuario);
    }

    private Endereco criarEndereco(
            Usuario usuario, String cidade, String uf, boolean ativo) {

        Endereco endereco = new Endereco();
        endereco.setUsuario(usuario);
        endereco.setDestinatario(usuario.getNome());
        endereco.setCep("58000000");
        endereco.setLogradouro("Rua A");
        endereco.setNumero("10");
        endereco.setBairro("Centro");
        endereco.setCidade(cidade);
        endereco.setUf(uf);
        endereco.setPrincipal(true);
        endereco.setAtivo(ativo);
        return enderecoRepository.save(endereco);
    }

    @Test
    void devePaginarCatalogoPublicoEAdministrativoDeProdutos() {
        Categoria ativa = criarCategoria("Ativa", true);
        Categoria inativa = criarCategoria("Inativa", false);

        criarProduto(ativa, "Camiseta A", true, true);
        criarProduto(ativa, "Camiseta B", true, false);
        criarProduto(ativa, "Camiseta C", false, true);
        criarProduto(inativa, "Camiseta D", true, true);

        Page<ProdutoDetalhadoResponseDTO> publicos =
                produtoService.listarDetalhados(
                        true, null, null, null, null, null,
                        null, null, null, null,
                        PageRequest.of(0, 2, Sort.by("nome")));

        assertEquals(1, publicos.getTotalElements());
        assertEquals("Camiseta A", publicos.getContent().get(0).getNome());

        Page<ProdutoDetalhadoResponseDTO> administrativos =
                produtoService.listarDetalhados(
                        false, null, null, null, null, null,
                        null, null, null, null,
                        PageRequest.of(0, 2, Sort.by("nome")));

        assertEquals(4, administrativos.getTotalElements());
        assertEquals(2, administrativos.getTotalPages());
        assertEquals(2, administrativos.getContent().size());
        assertEquals("Camiseta A", administrativos.getContent().get(0).getNome());
        assertEquals("Camiseta B", administrativos.getContent().get(1).getNome());
    }

    @Test
    void devePaginarCategoriasPorFiltro() {
        criarCategoria("Roupas", true);
        criarCategoria("Acessórios", true);
        criarCategoria("Antigas", false);

        Page<CategoriaDetalhadaResponseDTO> ativas =
                categoriaService.listarDetalhadas(
                        false, null, true, null, null, null, null,
                        PageRequest.of(0, 1, Sort.by("nome")));

        assertEquals(2, ativas.getTotalElements());
        assertEquals(2, ativas.getTotalPages());
        assertEquals(1, ativas.getContent().size());
        assertTrue(ativas.isFirst());
    }

    @Test
    void devePaginarUsuariosPorNome() {
        criarUsuario("Ana A", true);
        criarUsuario("Ana B", true);
        criarUsuario("Bruno", true);
        criarUsuario("Ana Inativa", false);

        Page<UsuarioDetalhadoResponseDTO> encontrados =
                usuarioService.listarDetalhados(
                        "Ana", null, null, true, null, null, null, null,
                        PageRequest.of(0, 1, Sort.by("nome")));

        assertEquals(2, encontrados.getTotalElements());
        assertEquals(1, encontrados.getContent().size());
    }

    @Test
    void devePaginarEnderecosDoUsuarioPorUf() {
        Usuario usuario = criarUsuario("Ana Endereços", true);

        criarEndereco(usuario, "São Paulo", "SP", true);
        criarEndereco(usuario, "Campinas", "SP", true);
        criarEndereco(usuario, "Rio de Janeiro", "RJ", true);
        criarEndereco(usuario, "Santos", "SP", false);

        Page<EnderecoDetalhadoResponseDTO> encontrados =
                enderecoService.listarDetalhados(
                        usuario.getId(), true, null, null, "SP",
                        null, null, null, null,
                        PageRequest.of(0, 1, Sort.by("cidade")));

        assertEquals(2, encontrados.getTotalElements());
        assertEquals(2, encontrados.getTotalPages());
        assertEquals(1, encontrados.getContent().size());
        assertEquals("Campinas", encontrados.getContent().get(0).getCidade());
    }
}
