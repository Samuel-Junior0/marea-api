package br.com.marea.api.model;

import br.com.marea.api.util.enuns.TipoPerfil;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity

@Getter
@Setter
@NoArgsConstructor
@Table(name = "usuarios")
public class Usuario extends BaseModel {

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @Column(unique = true, length = 11, nullable = false)
    private String cpf;

    @Column(length = 20)
    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(name ="perfil", nullable = false)
    private TipoPerfil tipoPerfil;

    @Column(nullable = false)
    private boolean ativo = true;
}