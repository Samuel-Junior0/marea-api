package br.com.marea.api.notificacaoTests;

import br.com.marea.api.config.NotificacaoProperties;
import br.com.marea.api.notificacao.NotificacaoService;
import br.com.marea.api.notificacao.PedidoStatusAlteradoEvent;
import br.com.marea.api.util.enuns.StatusPedido;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class NotificacaoServiceTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final NotificacaoProperties properties = new NotificacaoProperties();

    private NotificacaoService criarService() {
        return new NotificacaoService(mailSender, properties);
    }

    private PedidoStatusAlteradoEvent evento() {
        return new PedidoStatusAlteradoEvent(
                10L, "cliente@teste.com", "Cliente", StatusPedido.PAGO);
    }

    @Test
    void naoDeveEnviarQuandoDesabilitado() {
        properties.setHabilitado(false);

        criarService().enviarStatus(evento());

        verifyNoInteractions(mailSender);
    }

    @Test
    void deveEnviarQuandoHabilitado() {
        properties.setHabilitado(true);
        properties.setTentativas(3);

        criarService().enviarStatus(evento());

        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void deveTentarNovamenteAposFalha() {
        properties.setHabilitado(true);
        properties.setTentativas(3);

        doThrow(new MailSendException("falha"))
                .doNothing()
                .when(mailSender).send(any(SimpleMailMessage.class));

        criarService().enviarStatus(evento());

        verify(mailSender, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void naoDevePropagarFalhaDeEnvio() {
        properties.setHabilitado(true);
        properties.setTentativas(2);

        doThrow(new MailSendException("falha"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() -> criarService().enviarStatus(evento()));
        verify(mailSender, times(2)).send(any(SimpleMailMessage.class));
    }
}
