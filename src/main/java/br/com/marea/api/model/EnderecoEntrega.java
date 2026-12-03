package br.com.marea.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Cópia dos dados de entrega no momento da compra.
 *
 * <p>O pedido mantém a referência ao endereço original, mas o snapshot
 * preserva o histórico caso o endereço seja desativado ou alterado no futuro.</p>
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EnderecoEntrega {

    @Column(name = "entrega_destinatario", length = 120)
    private String destinatario;

    @Column(name = "entrega_cep", length = 8)
    private String cep;

    @Column(name = "entrega_logradouro", length = 160)
    private String logradouro;

    @Column(name = "entrega_numero", length = 20)
    private String numero;

    @Column(name = "entrega_complemento", length = 100)
    private String complemento;

    @Column(name = "entrega_bairro", length = 100)
    private String bairro;

    @Column(name = "entrega_cidade", length = 100)
    private String cidade;

    @Column(name = "entrega_uf", length = 2)
    private String uf;

    public static EnderecoEntrega de(Endereco endereco) {

        if (endereco == null) {
            return null;
        }

        return new EnderecoEntrega(
                endereco.getDestinatario(),
                endereco.getCep(),
                endereco.getLogradouro(),
                endereco.getNumero(),
                endereco.getComplemento(),
                endereco.getBairro(),
                endereco.getCidade(),
                endereco.getUf());
    }
}
