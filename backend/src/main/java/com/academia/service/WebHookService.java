package com.academia.service;

import com.academia.domain.Assinatura;
import com.academia.domain.EventoWebHookAsaas;
import com.academia.domain.PagamentoAsaas;
import com.academia.dto.PagamentoWebHookDto;
import com.academia.dto.WebHookAsaasDto;
import com.academia.enums.StatusAssinatura;
import com.academia.enums.StatusPagamento;
import com.academia.exception.RegraNegocioException;
import com.academia.repository.AssinaturaRepository;
import com.academia.repository.EventoWebHookAsaasRepository;
import com.academia.repository.PagamentoAsaasRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class WebHookService {
    public final PagamentoAsaasRepository pagamentoAsaasRepository;
    public final AssinaturaRepository assinaturaRepository;
    private final EventoWebHookAsaasRepository eventoWebHookAsaasRepository;

    public static final Logger log = LoggerFactory.getLogger(WebHookService.class);

    public void validacaoDaAssinatura(PagamentoWebHookDto pagamento, Assinatura assinatura) {

        if (pagamento.getSubscription() == null || assinatura.getAsaasSubscriptionId() == null ||
                !pagamento.getSubscription().equals(assinatura.getAsaasSubscriptionId())) {
            throw new RegraNegocioException("Assinaturas não correspondem!");
        }
    }

    public boolean ativacaoDaAssinatua(Assinatura assinatura, LocalDate dataPagamento) {
        if (!assinatura.getStatusAssinatura().equals(StatusAssinatura.PENDENTE)) {
            log.warn(
                    "Assinatura {} não pode ser ativada. Status atual: {}",
                    assinatura.getId(),
                    assinatura.getStatusAssinatura()
            );
            return false;
        }

            assinatura.setDataInicio(dataPagamento);
            assinatura.setDataVencimento(dataPagamento.plusDays(assinatura.getPlano().getDuracaoEmDias()));
            assinatura.setStatusAssinatura(StatusAssinatura.ATIVA);
            assinaturaRepository.save(assinatura);
            log.info("Assinatura {] ativada com sucesso!", assinatura.getId());
            return true;
    }

    public void confirmarPagamento(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);

        if (pagamento.getValue().compareTo(pagamentoAsaas.getValor()) != 0) {
            log.warn("Valor divergente no pagamento {}", pagamento.getAsaasPaymentId());
            throw new RegraNegocioException("Valor do pagamento divergente!");
        }

        if(pagamentoAsaas.getStatusPagamento() == StatusPagamento.PENDENTE ||
            pagamentoAsaas.getStatusPagamento() == StatusPagamento.CONFIRMADO ||
        pagamentoAsaas.getStatusPagamento() == StatusPagamento.VENCIDO)
        {
            pagamentoAsaas.setStatusPagamento(StatusPagamento.CONFIRMADO);
            pagamentoAsaasRepository.save(pagamentoAsaas);
            return;
        }
        log.warn("Não é possível marcar o pagamento como CONFIRMADO. Status atual: {}",
                pagamentoAsaas.getStatusPagamento());
    }

    public void processarPagamentoRecebido(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);

        if (pagamento.getValue().compareTo(pagamentoAsaas.getValor()) != 0) {
            log.warn("Valor divergente no pagamento {}", pagamento.getAsaasPaymentId());
            throw new RegraNegocioException("Valor do pagamento divergente!");
        }

        if(pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.PENDENTE) ||
            pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.CONFIRMADO) ||
            pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.VENCIDO))
        {
            pagamentoAsaas.setStatusPagamento(StatusPagamento.RECEBIDO);
            ativacaoDaAssinatua(assinatura, pagamento.getPaymentDate());
            pagamentoAsaasRepository.save(pagamentoAsaas);

            boolean ativada = ativacaoDaAssinatua(assinatura,  pagamento.getPaymentDate());
            if (!ativada) {
                log.error(
                        "Pagamento {} recebido, mas a assinatura {} não foi ativada. Status atual: {}",
                        pagamento.getAsaasPaymentId(),
                        assinatura.getId(),
                        assinatura.getStatusAssinatura()
                );
            }
            return;
        }

        log.warn("Não é possível marcar o pagamento como RECEBIDO. Status atual: {}",
                pagamentoAsaas.getStatusPagamento());
    }

    public void processarPagamentoVencido(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        if(pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.VENCIDO)){
            log.warn("Pagamento já está VENCIDO. Evento ignorado");
            return;
        }

        if(!pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.PENDENTE)){
            log.warn("Não é possível marcar esse pagamento para VENCIDO. Status atual: {}",
                    pagamentoAsaas.getStatusPagamento());
            return;
        }

        pagamentoAsaas.setStatusPagamento(StatusPagamento.VENCIDO);
        pagamentoAsaasRepository.save(pagamentoAsaas);
    }

    public void processarPagamentoDeletado(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        if(pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.CANCELADO)){
            log.info("Esse pedido já está CANCELADO. Evento ignorado");
        }

        if(pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.PENDENTE) ||
            pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.VENCIDO))
        {
            pagamentoAsaas.setStatusPagamento(StatusPagamento.CANCELADO);
            pagamentoAsaasRepository.save(pagamentoAsaas);
        } else {
            log.warn("Pagamento {} não pode ser cancelado. Status atual {}",
                    pagamentoAsaas.getAsaasPaymentId(),
                    pagamentoAsaas.getStatusPagamento());
        }
    }

    public void processarFalhaCapturaCartao(Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);

        log.warn("Captura do cartão recusada para o pagamento {}",
                pagamento.getAsaasPaymentId());
    }

    public void processarPagamentoEstaSendoEstornado(Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        log.info("O pagamento está sendo estornado {}", pagamento.getAsaasPaymentId());
    }

    public void processarPagamentoEstornado(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        //o que faz com a assinatura depois que extornar?
        if(pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.ESTORNADO)) {
            log.info("Pagamento já está ESTORNADO. Evento ignorado");
            return;
        }
        if(!pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.CONFIRMADO) &&
        !pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.RECEBIDO)) {
            log.warn("Não é possível marcar esse pagamento para ESTORNADO. Status atual: {}",
                    pagamentoAsaas.getStatusPagamento());
            return;
        }
        pagamentoAsaas.setStatusPagamento(StatusPagamento.ESTORNADO);
        pagamentoAsaasRepository.save(pagamentoAsaas);
        log.info("Pagamento estornado {}", pagamentoAsaas.getAsaasPaymentId());
    }

    public void processarPagamentoEstornoRecusado(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        log.warn("Estorno recusado para o pagamento {}", pagamentoAsaas.getAsaasPaymentId());
    }

    @Transactional
    public void receberPagamentoDoAsaas(WebHookAsaasDto webHookAsaasDto) {
        String evento = webHookAsaasDto.event();

        PagamentoWebHookDto pagamento = webHookAsaasDto.payment();

        int resultado = eventoWebHookAsaasRepository.registrarEvento(
                webHookAsaasDto.id(),
                webHookAsaasDto.event(),
                pagamento.getAsaasPaymentId(),
                LocalDateTime.now()
        );

        if(resultado == 0){
            log.info("Evento duplicado. Ignorando processamento.");
            return;
        }

        PagamentoAsaas pagamentoAsaas = pagamentoAsaasRepository.findByAsaasPaymentId(pagamento.getAsaasPaymentId())
                .orElseThrow(() -> new RegraNegocioException("Pagamento pendente nao encontrado"));

        switch (evento) {
            case "PAYMENT_CONFIRMED":
                confirmarPagamento(pagamentoAsaas, pagamentoAsaas.getAssinatura(), pagamento);
                break;

            case "PAYMENT_RECEIVED":
                processarPagamentoRecebido(pagamentoAsaas, pagamentoAsaas.getAssinatura(), pagamento);
                break;

            case "PAYMENT_OVERDUE":
                processarPagamentoVencido(pagamentoAsaas, pagamentoAsaas.getAssinatura(), pagamento);
                break;

            case "PAYMENT_DELETED":
                processarPagamentoDeletado(pagamentoAsaas, pagamentoAsaas.getAssinatura(), pagamento);
                break;

            case "PAYMENT_CREDIT_CARD_CAPTURE_REFUSED":
                processarFalhaCapturaCartao(pagamentoAsaas.getAssinatura(), pagamento);
                break;

            case "PAYMENT_REFUND_IN_PROGRESS":
                processarPagamentoEstaSendoEstornado(pagamentoAsaas.getAssinatura(), pagamento);
                break;

            case "PAYMENT_REFUNDED":
                processarPagamentoEstornado(pagamentoAsaas,  pagamentoAsaas.getAssinatura(), pagamento);
                break;

            case "PAYMENT_REFUND_DENIED":
                processarPagamentoEstornoRecusado(pagamentoAsaas,  pagamentoAsaas.getAssinatura(), pagamento);
                break;

            default:
                log.info("Erro! Tente selecionar a assinatura novamente!");
                break;
        }
    }
}
