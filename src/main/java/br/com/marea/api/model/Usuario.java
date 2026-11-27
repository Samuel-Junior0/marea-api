package br.com.marea.api.model;

import br.com.marea.api.util.enuns.TipoPerfil;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity

@Getter
@Setter
@NoArgsConstructor
@Table(name = "usuarios")
public class Usuario extends BaseModel {

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Column(unique = true, length = 11)
    private String cpf;

    @Column(length = 20)
    private String telefone;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "perfil", nullable = false, length = 20)
    private TipoPerfil tipoPerfil;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "token_version", nullable = false)
    private int tokenVersion = 0;
}