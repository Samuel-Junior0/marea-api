package br.com.marea.api;

import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

public class RepositoryTest {
    public static void main(String[] args) {

        ConfigurableApplicationContext context =
                SpringApplication.run(ApiApplication.class, args);

        try {
            UsuarioRepository repository =
                    context.getBean(UsuarioRepository.class);

            System.out.println("\n===== TESTE USUARIO REPOSITORY =====");

            // 1. Cadastrar usuário
            Usuario usuario = new Usuario();
            usuario.setNome("Usuario Teste");
            usuario.setEmail("teste.repository@email.com");
            usuario.setSenhaHash("senha-hash-teste");
            usuario.setCpf("12345678901");
            usuario.setTelefone("11999999999");
            usuario.setTipoPerfil(TipoPerfil.CLIENTE);
            usuario.setAtivo(true);

            repository.save(usuario);

            System.out.println("\n1. CADASTRO");
            System.out.println("Usuário salvo: " + usuario.getId());

            // 2. Buscar por email
            System.out.println("\n2. BUSCAR POR EMAIL");
            System.out.println(
                    repository.findByEmail("teste.repository@email.com")
            );

            // 3. Verificar existência de email
            System.out.println("\n3. VERIFICAR EMAIL");
            System.out.println(
                    repository.existsByEmail("teste.repository@email.com")
            );

            // 4. Verificar existência de CPF
            System.out.println("\n4. VERIFICAR CPF");
            System.out.println(
                    repository.existsByCpf("12345678901")
            );

            // 5. Buscar por nome parcial
            System.out.println("\n5. BUSCAR POR NOME");
            System.out.println(
                    repository.findByNomeContainingIgnoreCase("Teste")
            );

            // 6. Buscar por status
            System.out.println("\n6. BUSCAR POR STATUS");
            System.out.println(repository.findByAtivo(true));

            // 7. Buscar por telefone
            System.out.println("\n7. BUSCAR POR TELEFONE");
            System.out.println(
                    repository.findByTelefone("11999999999")
            );

            // 8. Buscar por tipo de perfil
            System.out.println("\n8. BUSCAR POR TIPO DE PERFIL");
            System.out.println(
                    repository.findByTipoPerfil(TipoPerfil.CLIENTE)
            );

            // 9. Buscar por tipo de perfil e status
            System.out.println("\n9. BUSCAR POR PERFIL E STATUS");
            System.out.println(
                    repository.findByTipoPerfilAndAtivo(
                            TipoPerfil.CLIENTE, true
                    )
            );

            // 10. Atualizar usuário
            System.out.println("\n10. ATUALIZAR USUÁRIO");
            usuario.setNome("Usuario Teste Atualizado");
            repository.save(usuario);

            System.out.println("Nome atualizado: " + usuario.getNome());

            // 11. Excluir usuário
            System.out.println("\n11. EXCLUIR USUÁRIO");
            repository.delete(usuario);

            System.out.println(
                    "Usuário ainda existe? " +
                            repository.existsByEmail("teste.repository@email.com")
            );

            System.out.println("\n===== FIM DOS TESTES =====");

        } finally {
            context.close();
        }
    }
}
