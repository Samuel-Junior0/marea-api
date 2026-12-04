package br.com.marea.api.cupomTests;

import br.com.marea.api.dto.cupomDTOS.CupomRequestDTO;
import br.com.marea.api.dto.cupomDTOS.CupomResponseDTO;
import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.model.Cupom;
import br.com.marea.api.repository.CupomRepository;
import br.com.marea.api.service.CupomService;
import br.com.marea.api.util.enuns.TipoDescontoCupom;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:cupom-service-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@Transactional
class CupomServiceTest {

    @Autowired
    private CupomService cupomService;

    @Autowired
    private CupomRepository cupomRepository;

    private CupomRequestDTO request(
            String codigo,
            TipoDescontoCupom tipo,
            String valor,
            Integer quantidadeMaxima) {

        CupomRequestDTO dto = new CupomRequestDTO();
        dto.setCodigo(codigo);
        dto.setDescricao("Cupom de teste");
        dto.setTipoDesconto(tipo);
        dto.setValor(new BigDecimal(valor));
        dto.setInicioEm(Instant.now().minus(1, ChronoUnit.HOURS));
        dto.setFimEm(Instant.now().plus(2, ChronoUnit.DAYS));
        dto.setQuantidadeMaxima(quantidadeMaxima);

        return dto;
    }

    @Test
    void deveCadastrarCupomPercentualComLimiteDeUsos() {

        CupomResponseDTO cupom = cupomService.cadastrar(request(
                "promo10", TipoDescontoCupom.PERCENTUAL, "10.00", 2));

        assertEquals("PROMO10", cupom.getCodigo());
        assertEquals(TipoDescontoCupom.PERCENTUAL, cupom.getTipoDesconto());
        assertEquals(new BigDecimal("10.00"), cupom.getValor());
        assertEquals(2, cupom.getQuantidadeMaxima());
        assertEquals(0, cupom.getQuantidadeUsada());
        assertEquals(2, cupom.getUsosRestantes());
        assertTrue(cupom.isAtivo());
        assertTrue(cupom.isVigente());
    }

    @Test
    void deveCadastrarCupomIlimitado() {

        CupomResponseDTO cupom = cupomService.cadastrar(request(
                "ILIMITADO", TipoDescontoCupom.VALOR_FIXO, "25.00", null));

        assertNull(cupom.getQuantidadeMaxima());
        assertNull(cupom.getUsosRestantes());
        assertTrue(cupom.isVigente());
    }

    @Test
    void deveImpedirCodigoDuplicadoIgnorandoCaixa() {

        cupomService.cadastrar(request(
                "PROMO20", TipoDescontoCupom.PERCENTUAL, "20.00", null));

        assertThrows(InformacaoJaCadastradaException.class,
                () -> cupomService.cadastrar(request(
                        "promo20", TipoDescontoCupom.PERCENTUAL, "15.00", null)));
    }

    @Test
    void deveImpedirCadastroComFimNoPassado() {

        CupomRequestDTO dto = request(
                "EXPIRADO", TipoDescontoCupom.PERCENTUAL, "10.00", null);
        dto.setInicioEm(null);
        dto.setFimEm(Instant.now().minus(1, ChronoUnit.DAYS));

        assertThrows(IllegalArgumentException.class,
                () -> cupomService.cadastrar(dto));
    }

    @Test
    void deveImpedirPercentualAcimaDeCem() {

        assertThrows(IllegalArgumentException.class,
                () -> cupomService.cadastrar(request(
                        "MUITO", TipoDescontoCupom.PERCENTUAL, "101.00", null)));
    }

    @Test
    void deveImpedirInicioDepoisDoFim() {

        CupomRequestDTO dto = request(
                "DATAS", TipoDescontoCupom.PERCENTUAL, "10.00", null);
        dto.setInicioEm(Instant.now().plus(5, ChronoUnit.DAYS));

        assertThrows(IllegalArgumentException.class,
                () -> cupomService.cadastrar(dto));
    }

    @Test
    void deveDesativarEAtivarCupom() {

        CupomResponseDTO cupom = cupomService.cadastrar(request(
                "ATIVACAO", TipoDescontoCupom.PERCENTUAL, "10.00", 1));

        CupomResponseDTO desativado = cupomService.desativar(cupom.getId());

        assertFalse(desativado.isAtivo());
        assertFalse(desativado.isVigente());
        assertThrows(IllegalArgumentException.class,
                () -> cupomService.desativar(cupom.getId()));

        CupomResponseDTO reativado = cupomService.ativar(cupom.getId());

        assertTrue(reativado.isAtivo());
        assertTrue(reativado.isVigente());
    }

    @Test
    void deveImpedirReduzirLimiteAbaixoDosUsos() {

        CupomResponseDTO cupom = cupomService.cadastrar(request(
                "LIMITE", TipoDescontoCupom.PERCENTUAL, "10.00", 5));

        Cupom entidade = cupomRepository.findById(cupom.getId()).orElseThrow();
        entidade.setQuantidadeUsada(3);
        cupomRepository.save(entidade);

        CupomRequestDTO atualizacao = request(
                "LIMITE", TipoDescontoCupom.PERCENTUAL, "10.00", 2);

        assertThrows(IllegalArgumentException.class,
                () -> cupomService.atualizar(cupom.getId(), atualizacao));
    }

    @Test
    void deveImpedirExclusaoDeCupomUtilizado() {

        CupomResponseDTO cupom = cupomService.cadastrar(request(
                "UTILIZADO", TipoDescontoCupom.PERCENTUAL, "10.00", 2));

        Cupom entidade = cupomRepository.findById(cupom.getId()).orElseThrow();
        entidade.setQuantidadeUsada(1);
        cupomRepository.save(entidade);

        assertThrows(IllegalArgumentException.class,
                () -> cupomService.excluir(cupom.getId()));
    }

    @Test
    void deveExcluirCupomNuncaUtilizado() {

        CupomResponseDTO cupom = cupomService.cadastrar(request(
                "NOVO", TipoDescontoCupom.VALOR_FIXO, "5.00", null));

        cupomService.excluir(cupom.getId());

        assertFalse(cupomRepository.existsById(cupom.getId()));
    }
}
