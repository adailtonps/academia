package com.academia.service;

import com.academia.domain.Assinatura;
import com.academia.domain.PagamentoAsaas;
import com.academia.dto.PagamentoWebHookDto;
import com.academia.dto.WebHookAsaasDto;
import com.academia.enums.StatusAssinatura;
import com.academia.enums.StatusPagamento;
import com.academia.exception.RegraNegocioException;
import com.academia.repository.AssinaturaRepository;
import com.academia.repository.PagamentoAsaasRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class WebHookService {
    public final PagamentoAsaasRepository pagamentoAsaasRepository;
    public final AssinaturaRepository assinaturaRepository;

    public static final Logger log = LoggerFactory.getLogger(WebHookService.class);

    public void validacaoDaAssinatura(PagamentoWebHookDto pagamento, Assinatura assinatura) {

        if (pagamento.getSubscription() == null || assinatura.getAsaasSubscriptionId() == null ||
                !pagamento.getSubscription().equals(assinatura.getAsaasSubscriptionId())) {
            throw new RegraNegocioException("Assinaturas não correspondem!");
        }
    }

    public void ativacaoDaAssinatua(Assinatura assinatura, LocalDate dataPagamento) {

        if (assinatura.getStatusAssinatura().equals(StatusAssinatura.PENDENTE)) {
            assinatura.setDataInicio(dataPagamento);
            assinatura.setDataVencimento(dataPagamento.plusDays(assinatura.getPlano().getDuracaoEmDias()));
            assinatura.setStatusAssinatura(StatusAssinatura.ATIVA);
            assinaturaRepository.save(assinatura);
        }
    }

    public void confirmarPagamento(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);

        if (pagamento.getValue().compareTo(pagamentoAsaas.getValor()) != 0) {
            log.warn("Valor divergente no pagamento {}", pagamento.getAsaasPaymentId());
            throw new RegraNegocioException("Valor do pagamento divergente!");
        } else {
            pagamentoAsaas.setDataPagamento(pagamento.getPaymentDate());
            if (!pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.RECEBIDO)) {
                pagamentoAsaas.setStatusPagamento(StatusPagamento.CONFIRMADO);
            }
            pagamentoAsaasRepository.save(pagamentoAsaas);
        }
    }

    public void processarPagamentoRecebido(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);

        if(pagamentoAsaas.setStatusPagamento(StatusPagamento.ESTORNADO){
            log.warn("Pagamento já foi estornado. Evento RECEIVED ignorado.",
                    pagamento.getAsaasPaymentId());
            return;
        }

        if (pagamento.getValue().compareTo(pagamentoAsaas.getValor()) != 0) {
            log.warn("Valor divergente no pagamento {}", pagamento.getAsaasPaymentId());
            throw new RegraNegocioException("Valor do pagamento divergente!");
        } else {
            pagamentoAsaas.setStatusPagamento(StatusPagamento.RECEBIDO);
            ativacaoDaAssinatua(assinatura, pagamento.getPaymentDate());
            pagamentoAsaasRepository.save(pagamentoAsaas);
        }
    }

    public void processarPagamentoVencido(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);

        pagamentoAsaas.setStatusPagamento(StatusPagamento.VENCIDO);
        pagamentoAsaasRepository.save(pagamentoAsaas);
    }

    public void processarPagamentoDeletado(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);

        if(pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.PENDENTE) ||
        pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.VENCIDO)) {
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
        log.info("O pagamento está sendo extornado {}", pagamento.getAsaasPaymentId());
    }

    public void processarPagamentoEstornado(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        //o que faz com a assinatura depois que extornar?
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

        PagamentoAsaas pagamentoAsaas = pagamentoAsaasRepository.findByAsaasPaymentId(pagamento.getAsaasPaymentId())
                .orElseThrow(() -> new RegraNegocioException("Pagamento pendente nao encontrado"));

        switch (evento) {
            case "PAYMENT_CONFIRMED":
                confirmarPagamento(pagamentoAsaas, pagamentoAsaas.getAssinatura(), pagamento);
                ativacaoDaAssinatua(pagamentoAsaas.getAssinatura(), pagamento.getPaymentDate());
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
