package com.academia.service;

import com.academia.domain.Assinatura;
import com.academia.domain.PagamentoAsaas;
import com.academia.dto.EstornoRequestDto;
import com.academia.dto.PagamentoWebHookDto;
import com.academia.dto.PeriodoRestante;
import com.academia.dto.WebHookAsaasDto;
import com.academia.enums.ProcessoEstorno;
import com.academia.enums.StatusAssinatura;
import com.academia.enums.StatusPagamento;
import com.academia.enums.TipoPagamento;
import com.academia.exception.RegraNegocioException;
import com.academia.repository.AssinaturaRepository;
import com.academia.repository.EventoWebHookAsaasRepository;
import com.academia.repository.PagamentoAsaasRepository;
import com.academia.response.AsaasClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class WebHookService {
    public final PagamentoAsaasRepository pagamentoAsaasRepository;
    public final AssinaturaRepository assinaturaRepository;
    private final EventoWebHookAsaasRepository eventoWebHookAsaasRepository;
    private final AsaasService asaasService;
    private final AsaasClient asaasClient;

    public static final Logger log = LoggerFactory.getLogger(WebHookService.class);

    @Value("${asaas.webhook.token")
    private String tokenConfigurado;

    public void validarToken(String tokenRecebido) {
        if (tokenRecebido == null || tokenRecebido.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Token de autenticação ausente!");
        }

        boolean tokenValidado = MessageDigest.isEqual(
                tokenRecebido.getBytes(StandardCharsets.UTF_8),
                tokenConfigurado.getBytes(StandardCharsets.UTF_8)
        );

        if (!tokenValidado) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token de autenticação inválido!");
        }
    }

    public void validacaoDaAssinatura(PagamentoWebHookDto pagamento, Assinatura assinatura) {
        if (pagamento.getSubscription() == null || assinatura.getAsaasSubscriptionId() == null ||
                !pagamento.getSubscription().equals(assinatura.getAsaasSubscriptionId())) {
            throw new RegraNegocioException("Assinaturas não correspondem!");
        }
    }

    public boolean renovarAssinatura(PagamentoWebHookDto pagamento, Assinatura assinatura) {
        validacaoDaAssinatura(pagamento, assinatura);
        estadoPermiteRenovacao(assinatura);

        if (assinatura.getDataVencimento() == null) {
            throw new RegraNegocioException(
                    "Não é possível renovar uma assinatura sem data de vencimento."
            );
        }

        assinatura.setDataVencimento(assinatura.getDataVencimento().plusMonths(1));
        if (!assinatura.getStatusAssinatura().equals(StatusAssinatura.ATIVA)) {
            assinatura.setStatusAssinatura(StatusAssinatura.ATIVA);
        }
        assinaturaRepository.save(assinatura);
        return true;
    }

    public void estadoPermiteRenovacao(Assinatura assinatura) {
        if (assinatura.getStatusAssinatura().equals(StatusAssinatura.ATIVA) ||
                assinatura.getStatusAssinatura().equals(StatusAssinatura.VENCIDA)) {
            log.warn(
                    "Assinatura {} não pode ser ativada. Status atual: {}",
                    assinatura.getId(),
                    assinatura.getStatusAssinatura()
            );
            throw new RegraNegocioException("Assinatura não pode ser ativada!");
        }
    }

    public boolean ativacaoDaAssinatua(Assinatura assinatura, LocalDate dataPagamento) {
        if (!assinatura.getStatusAssinatura().equals(StatusAssinatura.PENDENTE) &&
                !assinatura.getStatusAssinatura().equals(StatusAssinatura.VENCIDA) &&
                !assinatura.getStatusAssinatura().equals(StatusAssinatura.EXPIRADA)) {
            log.warn(
                    "Assinatura {} não pode ser ativada. Status atual: {}",
                    assinatura.getId(),
                    assinatura.getStatusAssinatura()
            );
            return false;
        }
        assinatura.setDataInicio(dataPagamento);
        assinatura.setDataVencimento(dataPagamento.plusMonths(1));
        assinatura.setStatusAssinatura(StatusAssinatura.ATIVA);
        assinaturaRepository.save(assinatura);
        log.info("Assinatura {} ativada com sucesso!", assinatura.getId());
        return true;
    }

    public void processarProximosPagamentos(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamentoWebHookDto) {
        validacaoDaAssinatura(pagamentoWebHookDto, assinatura);

        if (pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.RECEBIDO)) {
            log.warn("Pagamento já processado. Evento ignorado.");
            return;
        }
        if (!pagamentoWebHookDto.getEvent().equals("PAYMENT_RECEIVED")) {
            log.warn("O evento não representa um pagamento recebido!");
            return;
        }
        pagamentoAsaas.setStatusPagamento(StatusPagamento.RECEBIDO);
        pagamentoAsaas.setDataPagamento(pagamentoWebHookDto.getPaymentDate());
        pagamentoAsaasRepository.save(pagamentoAsaas);
    }

    public void atualizarValidadeEStatusAssinatura(Assinatura assinatura, PagamentoWebHookDto pagamentoWebHookDto) {
        validacaoDaAssinatura(pagamentoWebHookDto, assinatura);

        switch (assinatura.getStatusAssinatura()) {
            case PENDENTE:
                assinatura.setDataInicio(pagamentoWebHookDto.getPaymentDate());
                assinatura.setStatusAssinatura(StatusAssinatura.ATIVA);
                assinatura.setDataVencimento(assinatura.getDataVencimento().plusMonths(1));
                assinaturaRepository.save(assinatura);
                break;

            case VENCIDA:
                assinatura.setStatusAssinatura(StatusAssinatura.ATIVA);
                assinatura.setDataVencimento(assinatura.getDataVencimento().plusMonths(1));
                assinaturaRepository.save(assinatura);
                break;

            case ATIVA:
                assinatura.setDataVencimento(assinatura.getDataVencimento().plusMonths(1));
                assinaturaRepository.save(assinatura);
                break;

            case CANCELADA:
                break;

            case EXPIRADA:
                assinatura.setDataInicio(pagamentoWebHookDto.getPaymentDate());
                assinatura.setStatusAssinatura(StatusAssinatura.ATIVA);
                assinatura.setDataVencimento(assinatura.getDataVencimento().plusMonths(1));
                assinaturaRepository.save(assinatura);
                break;

            default:
                log.info("Status da assinatura não tratado: {}",
                        assinatura.getStatusAssinatura());

        }
    }

    public void confirmarPagamento(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);

        if (pagamento.getValue().compareTo(pagamentoAsaas.getValor()) != 0) {
            log.warn("Valor divergente no pagamento {}", pagamento.getAsaasPaymentId());
            throw new RegraNegocioException("Valor do pagamento divergente!");
        }

        if (pagamentoAsaas.getStatusPagamento() == StatusPagamento.PENDENTE ||
                pagamentoAsaas.getStatusPagamento() == StatusPagamento.CONFIRMADO ||
                pagamentoAsaas.getStatusPagamento() == StatusPagamento.VENCIDO) {
            pagamentoAsaas.setStatusPagamento(StatusPagamento.CONFIRMADO);
            pagamentoAsaasRepository.save(pagamentoAsaas);
            return;
        }
        log.warn("Não é possível marcar o pagamento como CONFIRMADO. Status atual: {}",
                pagamentoAsaas.getStatusPagamento());
    }

    public void validarPagamentoRecebido(PagamentoAsaas pagamentoAsaas, PagamentoWebHookDto pagamento) {
        Assinatura assinatura = assinaturaRepository.findByAsaasSubscriptionId(pagamento.getSubscription());
        validacaoDaAssinatura(pagamento, assinatura);
        if (pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.PENDENTE)) {
            log.warn("Esse pagamento já foi recebido. Status atual: {}",
                    pagamentoAsaas.getStatusPagamento());
            return;
        }

        BigDecimal valor = pagamentoAsaas.getValor();

        if (valor.compareTo(assinatura.getValorAssinatura()) != 0) {
            log.warn("Valor divergente no pagamento {}. Valor assinatura: {}", pagamento.getAsaasPaymentId(), assinatura.getValorAssinatura());
            throw new RegraNegocioException("Valor do pagamento divergente com o valor da assinatura!");
        }

        TipoPagamento tipoPagamento = asaasService.converterTipoPagamentoLocal(pagamento.getBillingType());

        if (!tipoPagamento.equals(assinatura.getTipoPagamento())) {
            log.warn("Tipo de pagamento diferente da assinatura: {}. Tipo da assinatura: {}", tipoPagamento, assinatura.getTipoPagamento());
            return;
        }

        if (pagamento.getValue().compareTo(pagamentoAsaas.getValor()) != 0) {
            log.warn("Valor divergente no pagamento {}", pagamento.getAsaasPaymentId());
            throw new RegraNegocioException("Valor do pagamento divergente!");
        }
    }

    public void registrarDadosDoPagamentoRecebido(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        if (pagamentoAsaas.getStatusPagamento() == StatusPagamento.RECEBIDO) {
            log.info("Pagamento já processado. ID: {}",
                    pagamentoAsaas.getAsaasPaymentId());
            return;
        }
        if (pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.PENDENTE) ||
                pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.CONFIRMADO) ||
                pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.VENCIDO)) {
            pagamentoAsaas.setStatusPagamento(StatusPagamento.RECEBIDO);
            pagamentoAsaas.setDataPagamento(pagamento.getPaymentDate());
            atualizarAssinaturaAposRecebimento(pagamentoAsaas, assinatura, pagamento);
        }
        pagamentoAsaasRepository.save(pagamentoAsaas);
    }

    public void atualizarAssinaturaAposRecebimento(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        switch (assinatura.getStatusAssinatura()) {
            case PENDENTE, EXPIRADA:
                boolean ativarAssinatura = ativacaoDaAssinatua(
                        assinatura,
                        pagamentoAsaas.getDataPagamento()
                );
                if (ativarAssinatura) {
                    log.info("Primeira ativação da assinatura concluída! ID: {}",
                            assinatura.getId());
                }
                break;

            case ATIVA, VENCIDA:
                boolean renovarAssinatura = renovarAssinatura(pagamento, assinatura);
                if (renovarAssinatura) {
                    log.info("Assinatura renovada. ID: {}",
                            assinatura.getId());
                }
                break;

            case CANCELADA:
                log.info("Pagamento recebido, mas a assinatura está cancelada! {}",
                        assinatura.getId());
                break;
        }
        assinaturaRepository.save(assinatura);
    }

    private void solicitarCancelamentoAssinatura(Assinatura assinatura, PagamentoAsaas pagamentoAsaas, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento,assinatura);
        Assinatura assinaturaEncontrada = assinaturaRepository.findByAsaasSubscriptionId(assinatura.getAsaasSubscriptionId());
        if (assinaturaEncontrada == null) {
            throw new RegraNegocioException("Assinatura não encontrada!");
        }
        if (assinaturaEncontrada.getStatusAssinatura().equals(StatusAssinatura.ATIVA) &&
                pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.RECEBIDO)) {

            assinaturaEncontrada.setDataSolicitacaoCancelamento(LocalDate.now());
            assinaturaEncontrada.setDataCancelamentoAgendado(assinatura.getDataCancelamento());
            assinaturaEncontrada.setProcessoEstorno(ProcessoEstorno.PROCESSANDO);
            assinaturaRepository.save(assinaturaEncontrada);
        } else {
            log.error("Não é possível cancelar a assinatura! É necessário a assinatura estar ativa e o pagamento recebido. Assinatura: {} / Pagamento: {}",
                    assinaturaEncontrada.getAsaasSubscriptionId(),
                    pagamento.getAsaasPaymentId());
            throw new RegraNegocioException("Não é possível cancelar a assinatura! É necessário a assinatura estar ativa e o pagamento recebido");
        }
    }

    @Scheduled(fixedRate = 60000)
    public void alterarStatusAssinatura() {
        List<Assinatura> assinaturasDoBanco = assinaturaRepository.findByStatusAssinaturaAndProcessoEstorno(
                StatusAssinatura.ATIVA,
                ProcessoEstorno.PROCESSANDO
        );

        for (Assinatura assinatura : assinaturasDoBanco) {
            if (assinatura.getDataSolicitacaoCancelamento().isEqual(assinatura.getDataCancelamentoAgendado())) {
                assinatura.setStatusAssinatura(StatusAssinatura.CANCELADA);
                extornarDinheiroAssinaturaCancelada();
                assinaturaRepository.save(assinatura);
                log.info("Assinatura cancelada com sucesso! Para acessar a academia novamente contrate um novo plano.");
            }
        }
    }

    //fazer extorno do dinheiro, só quando a assinatura estiver cancelada e o pagamento for recebido
    public void extornarDinheiroAssinaturaCancelada(PagamentoAsaas pagamentoAsaas, PagamentoWebHookDto pagamento, Assinatura assinatura, EstornoRequestDto estorno) {
        validacaoDaAssinatura(pagamento, assinatura);

        if(!pagamentoAsaas.getAssinatura().equals(assinatura.getId())){
            log.error("ID da Assinatura: {}, ID da Assinatura na tabela de Pagamentos: {}",
                    assinatura.getId(),
                    pagamentoAsaas.getAssinatura());
            throw new RegraNegocioException("Pagamento não condiz com a assinatura.");
        }

        if (assinatura.getStatusAssinatura().equals(StatusAssinatura.CANCELADA) &&
                pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.RECEBIDO)) {
            calcularEstorno(pagamentoAsaas, pagamento, assinatura, estorno);
        } else{
            log.error("Não foi possível estornar o dinheiro. A assinatura precisa estar CANCELADA e o pagamento deve ser RECEBIDO." +
                    " Assinatura: {}, Pagamento: {}",
                    assinatura.getStatusAssinatura(),
                    pagamento.getStatus());
            throw new RegraNegocioException("Não foi possível estornar o dinheiro. A assinatura precisa estar CANCELADA e o pagamento deve ser RECEBIDO.");
        }
    }

    private void validarValorEstorno(Assinatura assinatura, PagamentoWebHookDto pagamento, EstornoRequestDto estorno) {
        validacaoDaAssinatura(pagamento, assinatura);
        if(estorno.value().compareTo(pagamento.getValue()) > 0){
            throw new RegraNegocioException("O estorno ultrapassa o valor da cobrança!");
        }
    }

    public BigDecimal calcularEstorno(PagamentoAsaas pagamentoAsaas, PagamentoWebHookDto pagamentoWebHookDto, Assinatura assinatura, EstornoRequestDto estorno) {
        if(estaDentroDoPrazoDeSeteDias(assinatura)){
            return assinatura.getValorAssinatura();
        } else {
            PeriodoRestante periodo = calcularPeriodoRestante(assinatura);
            int duracaoMeses = assinatura.getPlano().getQntDeCobrancas();
            int mesesRestantes = periodo.mesesRestantes();
            BigDecimal parcela = assinatura.getValorAssinatura().divide(BigDecimal.valueOf(duracaoMeses), 10, RoundingMode.HALF_UP);
            BigDecimal valorEstorno = parcela.multiply(BigDecimal.valueOf(mesesRestantes)).setScale(2, RoundingMode.HALF_UP);
            validarValorEstorno(assinatura, pagamentoWebHookDto, estorno);
            valorEstorno = valorEstorno.min(parcela);
            return valorEstorno;
        }
    }

    private boolean estaDentroDoPrazoDeSeteDias(Assinatura assinatura){
        long dias= ChronoUnit.DAYS.between(
                assinatura.getDataInicio(),
                assinatura.getDataSolicitacaoCancelamento()
        );
        return dias >= 0 && dias <= 7;
    }

    private LocalDate calcularDataReferenciaMensal(LocalDate dataInicio, int quantidadeMeses){
        int diaOriginal = dataInicio.getDayOfMonth();

        YearMonth mes = YearMonth.from(dataInicio)
                .plusMonths(quantidadeMeses);

        return mes.atDay(
                Math.min(diaOriginal, mes.lengthOfMonth())
        );
    }

    private LocalDate calcularDataCancelamentoAgendado(LocalDate dataInicio, LocalDate dataSolicitacao){
        int mesesUtilizados = 0;
        LocalDate proximaData;

        do{
            mesesUtilizados++;
            proximaData = calcularDataReferenciaMensal(dataInicio, mesesUtilizados);
        } while (proximaData.isBefore(dataSolicitacao));
        return proximaData;
    }

    private PeriodoRestante calcularPeriodoRestante(Assinatura assinatura){
        LocalDate dataInicio = assinatura.getDataInicio();
        LocalDate dataSolicitacao =  assinatura.getDataSolicitacaoCancelamento();
        int duracaoMeses = assinatura.getPlano().getQntDeCobrancas();
        LocalDate dataCancelamentoAgendado = calcularDataCancelamentoAgendado(dataInicio, dataSolicitacao);

        long meses = ChronoUnit.MONTHS.between(
                dataInicio,
                dataCancelamentoAgendado
        );

        long diasDesdeInicio = ChronoUnit.DAYS.between(
                dataInicio,
                dataSolicitacao
        );

        LocalDate dataAposMeses = calcularDataReferenciaMensal(
                dataInicio,
                (int) meses
        );
        long dias = ChronoUnit.DAYS.between(
                dataAposMeses,
                dataCancelamentoAgendado
        );

        LocalDate inicioDoCicloAtual = calcularDataReferenciaMensal(
                dataInicio,
                (int) meses - 1
        );

        long diasDoCicloAtual = ChronoUnit.DAYS.between(
                inicioDoCicloAtual,
                calcularDataReferenciaMensal(dataInicio, (int) meses)
        );

        LocalDate dataFimContrato  = calcularDataReferenciaMensal(
                dataInicio,
                duracaoMeses
        );

        long mesesRestantes = ChronoUnit.MONTHS.between(
                dataCancelamentoAgendado,
                dataFimContrato
        );

        LocalDate dataAposMesesRestantes = calcularDataReferenciaMensal(
                dataInicio,
                (int) (meses + mesesRestantes)
        );

        long diasRestantes = ChronoUnit.DAYS.between(
                dataAposMesesRestantes,
                dataFimContrato
        );
        return new PeriodoRestante(
                (int) meses,
                (int) dias,
                (int) diasDoCicloAtual,
                (int) mesesRestantes,
                (int) diasRestantes
        );
    }

    public void processarPagamentoRecebido(PagamentoAsaas pagamentoAsaas, PagamentoWebHookDto pagamento) {
        Assinatura assinatura = assinaturaRepository.findByAsaasSubscriptionId(pagamento.getSubscription());

        if (assinatura == null) {
            log.warn("Assinatura não encontrada. {}",
                    pagamento.getSubscription());
            return;
        }

        validarPagamentoRecebido(pagamentoAsaas, pagamento);
        registrarDadosDoPagamentoRecebido(pagamentoAsaas, assinatura, pagamento);
    }

    public void processarPagamentoVencido(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        if (pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.VENCIDO)) {
            log.warn("Pagamento já está VENCIDO. Evento ignorado");
            return;
        }
        if (!pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.PENDENTE)) {
            log.warn("Não é possível marcar esse pagamento para VENCIDO. Status atual: {}",
                    pagamentoAsaas.getStatusPagamento());
            return;
        }

        pagamentoAsaas.setDataPagamento(pagamento.getPaymentDate());
        pagamentoAsaas.setStatusPagamento(StatusPagamento.VENCIDO);
        pagamentoAsaasRepository.save(pagamentoAsaas);
    }

    public void processarPagamentoDeletado(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        if (pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.CANCELADO)) {
            log.info("Esse pedido já está CANCELADO. Evento ignorado");
        }

        if (pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.PENDENTE) ||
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
        log.info("O pagamento está sendo estornado {}", pagamento.getAsaasPaymentId());
    }

    public void processarPagamentoEstornado(PagamentoAsaas pagamentoAsaas, Assinatura assinatura, PagamentoWebHookDto pagamento) {
        validacaoDaAssinatura(pagamento, assinatura);
        //o que faz com a assinatura depois que extornar?
        if (pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.ESTORNADO)) {
            log.info("Pagamento já está ESTORNADO. Evento ignorado");
            return;
        }
        if (!pagamentoAsaas.getStatusPagamento().equals(StatusPagamento.CONFIRMADO) &&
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

    public void registrarNovasCobrancasAssinatura(PagamentoWebHookDto pagamento, Assinatura assinatura) {
        validacaoDaAssinatura(pagamento, assinatura);

        boolean pagamentoRecebido = pagamentoAsaasRepository.existsByAsaasPaymentId(pagamento.getAsaasPaymentId());

        if (!pagamentoRecebido) {
            PagamentoAsaas novaCobranca = new PagamentoAsaas();
            novaCobranca.setAssinatura(assinatura);
            novaCobranca.setDataVencimento(pagamento.getDueDate());
            novaCobranca.setAsaasPaymentId(pagamento.getAsaasPaymentId());

            StatusPagamento statusPagamento = asaasService.converterStatusPagamento(pagamento.getStatus());
            TipoPagamento tipoPagamento = asaasService.converterTipoPagamentoLocal(pagamento.getBillingType());

            novaCobranca.setStatusPagamento(statusPagamento);
            novaCobranca.setTipoPagamento(tipoPagamento);

            novaCobranca.setValor(pagamento.getValue());

            pagamentoAsaasRepository.save(novaCobranca);
        }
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

        if (resultado == 0) {
            log.info("Evento duplicado. Ignorando processamento.");
            return;
        }

        Optional<PagamentoAsaas> pagamentoAsaasOptional = pagamentoAsaasRepository.findByAsaasPaymentId(pagamento.getAsaasPaymentId());

        Assinatura assinatura = assinaturaRepository.findByAsaasSubscriptionId(webHookAsaasDto.payment().getSubscription());

        if (pagamentoAsaasOptional.isEmpty()) {
            if (evento.equals("PAYMENT_CREATED")) {
                registrarNovasCobrancasAssinatura(pagamento, assinatura);
                return;
            }
            ;
            log.warn("Pagamento não encontrado para o evento: {}", evento);
            return;
        }

        PagamentoAsaas pagamentoAsaas = pagamentoAsaasOptional.get();

        switch (evento) {
            case "PAYMENT_CONFIRMED":
                confirmarPagamento(pagamentoAsaas, assinatura, pagamento);
                break;

            case "PAYMENT_RECEIVED":
                processarPagamentoRecebido(pagamentoAsaas, pagamento);
                processarProximosPagamentos(pagamentoAsaas, pagamentoAsaas.getAssinatura(), pagamento);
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
                processarPagamentoEstornado(pagamentoAsaas, pagamentoAsaas.getAssinatura(), pagamento);
                break;

            case "PAYMENT_REFUND_DENIED":
                processarPagamentoEstornoRecusado(pagamentoAsaas, pagamentoAsaas.getAssinatura(), pagamento);
                break;

            default:
                log.info("Erro! Tente selecionar a assinatura novamente!");
                break;
        }
    }
}
