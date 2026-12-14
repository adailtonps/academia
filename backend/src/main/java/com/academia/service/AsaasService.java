package com.academia.service;

import com.academia.dto.CriarClienteAsaasRequestDto;
import com.academia.domain.Assinatura;
import com.academia.domain.PagamentoAsaas;
import com.academia.domain.Usuario;
import com.academia.dto.*;
import com.academia.enums.StatusPagamento;
import com.academia.enums.StatusSincronizacaoAsaas;
import com.academia.enums.TipoPagamento;
import com.academia.enums.TipoPlano;
import com.academia.exception.AssinaturaNaoEncontrada;
import com.academia.exception.RegraNegocioException;
import com.academia.repository.AssinaturaRepository;
import com.academia.repository.PagamentoAsaasRepository;
import com.academia.repository.UsuarioRepository;
import com.academia.response.AsaasClient;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AsaasService {
    private final AsaasClient asaasClient;
    private final UsuarioRepository usuarioRepository;
    private final PagamentoAsaasRepository pagamentoAsaasRepository;
    private final AssinaturaRepository assinaturaRepository;

    @Transactional
    public ClienteResponseDto criarCliente(Usuario usuario, ClienteRequestDto clienteRequestDto) {
        if(usuario.getAsaasCustomerId() != null){
            throw new RegraNegocioException("Usuário já existe no sistema Asaas!");
        }

        CriarClienteAsaasRequestDto request = new CriarClienteAsaasRequestDto(
                usuario.getNome(),
                usuario.getEmail(),
                clienteRequestDto.cpfCnpj()
        );

        ClienteResponseDto clienteCriado = asaasClient.criarCliente(request);
        usuario.setAsaasCustomerId(clienteCriado.id());
        usuarioRepository.save(usuario);

        return clienteCriado;
    }

    public void removerAssinatura(String assasSubscriptionId){
        asaasClient.deletarAssinatura(assasSubscriptionId);
    }

    public void criarClienteSeNecessario(Usuario usuario, ClienteRequestDto clienteRequestDto) {
        if(usuario.getAsaasCustomerId() != null){
            return;
        }
        criarCliente(usuario, clienteRequestDto);
    }

    private String convercaoTipoPlano(TipoPlano tipoPlano) {
        return switch (tipoPlano) {
            case MENSAL -> "MONTHLY";
            case TRIMESTRAL -> "QUARTERLY";
            case ANUAL -> "YEARLY";
        };
    }

    public void criarAssinaturaAsaas(Usuario usuario, Assinatura assinatura, TipoPagamento tipoPagamento) {
        LocalDate nextDueDate = LocalDate.now().plusDays(1);

        TipoPlano tipoAssinatura = assinatura.getPlano().getTipoPlano();

        String tipoAssinaturaConvertida = convercaoTipoPlano(tipoAssinatura);

        CriarAssinaturaRequestDto criarAssinaturaRequestDto = new CriarAssinaturaRequestDto(
                usuario.getAsaasCustomerId(),
                assinatura.getTipoPagamento(),
                assinatura.getValorAssinatura(),
                tipoAssinaturaConvertida,
                nextDueDate,
                assinatura.getDescricao()
        );

        CriarAssinaturaResponseDto assinaturaCriada = asaasClient.criarAssinatura(criarAssinaturaRequestDto);
        assinatura.setAsaasSubscriptionId(assinaturaCriada.id());
        assinatura.setStatusSincronizacaoAsaas(StatusSincronizacaoAsaas.SINCRONIZADA);
        assinaturaRepository.save(assinatura);
    }

    public PagamentoResponseDto buscarPagamentoDaAssinaturaPorId(String sub_id){
        if(sub_id == null){
            throw new AssinaturaNaoEncontrada("Assinatura não encontrada!");
        }
        RetornarPagamentosDto pagamentosDto = asaasClient.retornarPagamentos(sub_id);
        if(pagamentosDto.data().isEmpty()){
            return null;
        }
        PagamentoResponseDto resultado = pagamentosDto.data().getFirst();
        return resultado;

    }

    private TipoPagamento converterTipoPagamento(String billingType){
        switch (billingType) {
            case "CREDIT_CARD":
                return TipoPagamento.CARTAO_CREDITO;

            case "DEBIT_CARD":
                return TipoPagamento.CARTAO_DEBITO;

            case "PIX":
                return TipoPagamento.PIX;

            case "BOLETO":
                return TipoPagamento.BOLETO;

            default:
                throw new IllegalArgumentException(
                        "Forma de pagamento não reconhecido: " + billingType
                );
        }
    }

    private StatusPagamento converterStatusPagamento(String status){
        switch (status){
            case "PENDING":
                return StatusPagamento.PENDENTE;

            case "CONFIRMED":
                return StatusPagamento.RECEBIDO;

            case "CANCELED":
                return StatusPagamento.CANCELADO;

            case "OVERDUE":
                return StatusPagamento.VENCIDO;

            default:
                throw new IllegalArgumentException(
                        "Status de pagamento não reconhecido: " + status
                );
        }
    }

    public void converterDadosParaAssinaturaLocal(PagamentoResponseDto pagamento, Assinatura assinatura){
        PagamentoAsaas pagamentoAsaas = new PagamentoAsaas();

        pagamentoAsaas.setAssinatura(assinatura);
        pagamentoAsaas.setAsaasPaymentId(pagamento.id());
        pagamentoAsaas.setValor(pagamento.value());
        pagamentoAsaas.setDataVencimento(pagamento.dueDate());
        pagamentoAsaas.setDataPagamento(pagamento.paymentDate());

        pagamentoAsaas.setStatusPagamento(converterStatusPagamento(pagamento.status()));
        pagamentoAsaas.setTipoPagamento(converterTipoPagamento(pagamento.billingType()));

        pagamentoAsaasRepository.save(pagamentoAsaas);
    }

}
