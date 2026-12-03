package br.com.marea.api.notificacao;

import br.com.marea.api.config.NotificacaoProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envio de e-mail de mudança de status (RF-07).
 *
 * <p>Quando o envio está desabilitado ou falha, o erro é registrado e
 * descartado: a notificação nunca desfaz a transação do pedido.</p>
 */
@Service
public class NotificacaoService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(NotificacaoService.class);

    private final JavaMailSender mailSender;
    private final NotificacaoProperties properties;

    public NotificacaoService(
            JavaMailSender mailSender,
            NotificacaoProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    public void enviarStatus(PedidoStatusAlteradoEvent evento) {

        if (!properties.isHabilitado()) {
            LOGGER.info(
                    "Notificação desabilitada. Pedido {} para {} mudou para {}",
                    evento.pedidoId(), evento.email(), evento.status());
            return;
        }

        SimpleMailMessage mensagem = new SimpleMailMessage();

        mensagem.setFrom(properties.getRemetente());
        mensagem.setTo(evento.email());
        mensagem.setSubject("Pedido #" + evento.pedidoId()
                + " - " + evento.status());
        mensagem.setText("""
                Olá, %s!

                O status do seu pedido #%d foi atualizado para: %s.

                Equipe Marea
                """.formatted(evento.nomeCliente(), evento.pedidoId(), evento.status()));

        enviar(evento.pedidoId(), mensagem);
    }

    public void enviarRastreio(PedidoRastreioAtualizadoEvent evento) {

        if (!properties.isHabilitado()) {
            LOGGER.info(
                    "Notificação desabilitada. Pedido {} para {} recebeu rastreio {}",
                    evento.pedidoId(), evento.email(), evento.codigoRastreio());
            return;
        }

        SimpleMailMessage mensagem = new SimpleMailMessage();

        mensagem.setFrom(properties.getRemetente());
        mensagem.setTo(evento.email());
        mensagem.setSubject("Pedido #" + evento.pedidoId()
                + " - código de rastreio");
        mensagem.setText("""
                Olá, %s!

                O pedido #%d já está com código de rastreio: %s.

                Equipe Marea
                """.formatted(
                evento.nomeCliente(),
                evento.pedidoId(),
                evento.codigoRastreio()));

        enviar(evento.pedidoId(), mensagem);
    }

    private void enviar(Long pedidoId, SimpleMailMessage mensagem) {

        int tentativas = Math.max(1, properties.getTentativas());

        for (int tentativa = 1; tentativa <= tentativas; tentativa++) {
            try {
                mailSender.send(mensagem);
                return;
            } catch (MailException excecao) {
                LOGGER.warn(
                        "Falha ao enviar notificação do pedido {} (tentativa {}/{}): {}",
                        pedidoId, tentativa, tentativas,
                        excecao.getMessage());

                if (tentativa == tentativas) {
                    LOGGER.error(
                            "Notificação do pedido {} descartada após {} tentativas",
                            pedidoId, tentativas);
                }
            }
        }
    }
}
