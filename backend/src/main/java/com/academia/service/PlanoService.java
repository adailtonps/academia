package com.academia.service;

import com.academia.domain.Assinatura;
import com.academia.domain.PagamentoAsaas;
import com.academia.domain.Plano;
import com.academia.domain.Usuario;
import com.academia.dto.*;
import com.academia.enums.*;
import com.academia.exception.RegraNegocioException;
import com.academia.exception.UserNaoEncontradoException;
import com.academia.repository.AssinaturaRepository;
import com.academia.repository.PagamentoAsaasRepository;
import com.academia.repository.PlanoRepository;
import com.academia.repository.UsuarioRepository;
import com.academia.response.AsaasClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PlanoService {
    private final PlanoRepository planoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AssinaturaRepository assinaturaRepository;
    private final AsaasService asaasService;
    private final AsaasClient asaasClient;
    private final AssinaturaServiceLocal assinaturaServiceLocal;
    private final PagamentoAsaasRepository pagamentoAsaasRepository;


    public CadastroPlanoResponseDto cadastrarPlano(CadastroPlanoDto cadastroPlanoDto, Usuario usuario) {
        existeOuNaoAdministrador(usuario);

        existeOuNaoPlano(cadastroPlanoDto);

        return criarPlano(cadastroPlanoDto, usuario);
    }

    private void existeOuNaoAdministrador(Usuario usuario) {
        Usuario admin = usuarioRepository.findById(usuario.getId()).
                orElseThrow(() -> new UserNaoEncontradoException("Administrador não encontrado"));
    }

    private void existeOuNaoPlano(CadastroPlanoDto cadastroPlanoDto) {
        if (planoRepository.existsByNomePlanoAndValorPlanoAndDuracaoEmDiasAndPossuiPersonal(
                cadastroPlanoDto.getNome(),
                cadastroPlanoDto.getValorPlano(),
                cadastroPlanoDto.getDuracaoEmDias(),
                cadastroPlanoDto.isPossuiPersonal())) {
            throw new RegraNegocioException("Um plano igual a este já foi cadastrado!");
        }
    }

    private CadastroPlanoResponseDto criarPlano(CadastroPlanoDto cadastroPlanoDto, Usuario admin) {
        Plano plano = new Plano();
        plano.setAdmin(admin);
        plano.setNomePlano(cadastroPlanoDto.getNome().toUpperCase());
        plano.setDescricao(cadastroPlanoDto.getDescricao().toUpperCase());
        plano.setValorPlano(cadastroPlanoDto.getValorPlano());
        plano.setTipoPlano(cadastroPlanoDto.getTipoPlano());
        duracaoEmDiasDoPlano(cadastroPlanoDto);
        plano.setDuracaoEmDias(cadastroPlanoDto.getDuracaoEmDias());
        plano.setQntDeCobrancas(cadastroPlanoDto.getQuantidadeCobranas());
        plano.calcularValorCobranca();

        plano.setStatusPlano(cadastroPlanoDto.getStatusPlano());
        plano.setPossuiPersonal(cadastroPlanoDto.isPossuiPersonal());
        Plano planoCadastrado = planoRepository.save(plano);

        return new CadastroPlanoResponseDto(
                planoCadastrado.getNomePlano(),
                planoCadastrado.getDescricao(),
                planoCadastrado.getValorPlano(),
                planoCadastrado.getTipoPlano(),
                planoCadastrado.getStatusPlano(),
                planoCadastrado.getDuracaoEmDias(),
                planoCadastrado.isPossuiPersonal(),
                planoCadastrado.getQntDeCobrancas()
        );
    }


    private void duracaoEmDiasDoPlano(CadastroPlanoDto cadastroPlanoDto) {
        switch (cadastroPlanoDto.getTipoPlano()) {
            case TipoPlano.MENSAL:
                cadastroPlanoDto.setDuracaoEmDias(30);
                break;
            case TipoPlano.TRIMESTRAL:
                cadastroPlanoDto.setDuracaoEmDias(90);
                break;
            case TipoPlano.ANUAL:
                cadastroPlanoDto.setDuracaoEmDias(365);
                break;
        }
    }

    public CriarCobrancaResponseDto escolherPlano(Long idPlano, Usuario usuario, ClienteRequestDto clienteRequestDto, TipoPagamento tipoPagamento) {
        Plano plano = buscarPlanoOuFalhar(idPlano);
        validarElegibilidadeDaAssinatura(usuario);
        planoEstaAtivoOuDesativado(idPlano);
        validarOuAtualizarCpfCnpj(usuario, clienteRequestDto.cpfCnpj());

        Assinatura assinaturaLocal = assinaturaServiceLocal.criarAssinaturaLocal(usuario, plano, tipoPagamento);

        asaasService.criarClienteSeNecessario(usuario, clienteRequestDto);
        CriarCobrancaResponseDto cobranca = asaasService.criarAssinaturaAsaas(usuario, assinaturaLocal);
        asaasService.converterDadosParaAssinaturaLocal(cobranca, assinaturaLocal);
        return cobranca;
    }

    private Plano buscarPlanoOuFalhar(Long idPlano) {
        Plano plano = planoRepository.findById(idPlano)
                .orElseThrow(() -> new RegraNegocioException("Plano não encontrado!"));
        return plano;
    }

    private void planoEstaAtivoOuDesativado(Long idPlano){
        Plano planoAtivoOuDesativado = planoRepository.findById(idPlano).
                orElseThrow(() -> new RegraNegocioException("Plano não encontrado!"));

        if(planoAtivoOuDesativado.getStatusPlano().equals(StatusPlano.INATIVO)){
            throw new RegraNegocioException("Plano não está disponível!");
        }
    }

    private void validarElegibilidadeDaAssinatura(Usuario usuario) {
        if (assinaturaRepository.existsByUsuario_IdAndStatusAssinatura(usuario.getId(), StatusAssinatura.PENDENTE)) {
            throw new RegraNegocioException("Você já tem um pagamento de assinatura pendente!");
        }
        if (assinaturaRepository.existsByUsuario_IdAndStatusAssinatura(usuario.getId(), StatusAssinatura.ATIVA)) {
            throw new RegraNegocioException("Você já tem uma assinatura ativa!");
        }
    }

    private String normalizarCpfCnpj(String cpfCnpj) {
        return cpfCnpj.replaceAll("\\D", "");
    }

    private void validarOuAtualizarCpfCnpj(Usuario usuario, String cpfCnpj) {
        String documentoNormalizado = normalizarCpfCnpj(cpfCnpj);
        if (usuario.getCpfCnpj() != null &&
                !normalizarCpfCnpj(usuario.getCpfCnpj()).equals(documentoNormalizado)) {
            throw new RegraNegocioException(
                    "O CPF/CNPJ informado é diferente do cadastrado na conta."
            );
        }

        if (usuario.getCpfCnpj() == null) {
            if (usuarioRepository.existsByCpfCnpj(documentoNormalizado)) {
                throw new RegraNegocioException(
                        "Este CPF/CNPJ já está cadastrado em outra conta."
                );
            }
            usuario.setCpfCnpj(documentoNormalizado);
            usuarioRepository.save(usuario);
        }
    }

    public static final Logger log = LoggerFactory.getLogger(PlanoService.class);


    @Scheduled(fixedRate = 60000)
    public void verificarAssinaturaPendentes() {
        LocalDateTime dataHoraAgora = LocalDateTime.now();
        List<Assinatura> assinaturasPendentes = assinaturaRepository.findByStatusAssinaturaAndDataLimitePagamentoBefore(
                StatusAssinatura.PENDENTE,
                dataHoraAgora
        );
        for (Assinatura assinatura : assinaturasPendentes) {
            Optional<PagamentoAsaas> pagamentoEncontrado = pagamentoAsaasRepository.findFirstByAssinaturaOrderByIdDesc(assinatura);
            if(pagamentoEncontrado.isEmpty()){
                log.error("Assinatura {} não possui pagamento associado!",
                        assinatura.getId());
                continue;
            }

            PagamentoAsaas pagamentoAsaas = pagamentoEncontrado.get();
            PagamentoResponseDto pagamentoResponseDto = asaasClient.buscarPagamento(pagamentoAsaas.getAsaasPaymentId());
            StatusPagamento statusAsaas = asaasService.converterStatusPagamento(pagamentoResponseDto.status());

            if (statusAsaas != StatusPagamento.PENDENTE){
                log.warn("Cobrança {} não pode ser removida. Status atual do Asaas: {}",
                        pagamentoAsaas.getAsaasPaymentId(), statusAsaas);
                continue;
            }

            asaasClient.deletarCobranca(pagamentoAsaas.getAsaasPaymentId());

            pagamentoAsaas.setStatusPagamento(statusAsaas);

            assinatura.setStatusAssinatura(StatusAssinatura.EXPIRADA);
            assinatura.setStatusSincronizacaoAsaas(StatusSincronizacaoAsaas.SINCRONIZADA);
            assinaturaRepository.save(assinatura);
            pagamentoAsaasRepository.save(pagamentoAsaas);
            log.info(
                    "Assinatura {} removida do banco com sucesso",
                    assinatura.getId()
            );
        }
    }

    @Scheduled(fixedRate = 60000)
    public void alterarStatusAssinaturaAsaas(){
        List<Assinatura> assinaturasExpiradas = assinaturaRepository.findByStatusAssinaturaAndStatusSincronizacaoAsaas(
                StatusAssinatura.EXPIRADA,
                StatusSincronizacaoAsaas.NAO_SINCRONIZADO
        );
        for(Assinatura assinaturaExpirada : assinaturasExpiradas) {
            try{
                boolean pagamentoRecebido = pagamentoAsaasRepository.existsByAssinaturaAndStatusPagamento(
                        assinaturaExpirada,
                        StatusPagamento.RECEBIDO
                );

                if(pagamentoRecebido){
                    log.warn(
                            "Assinatura {} possui pagamento recebido. Exclusão não realizada.",
                            assinaturaExpirada.getAsaasSubscriptionId()
                    );
                    continue;
                }

                asaasService.removerAssinatura(assinaturaExpirada.getAsaasSubscriptionId());
                assinaturaExpirada.setStatusSincronizacaoAsaas(StatusSincronizacaoAsaas.SINCRONIZADA);
                assinaturaRepository.save(assinaturaExpirada);

                log.info(
                        "Assinatura {} removida do Asaas com sucesso",
                        assinaturaExpirada.getAsaasSubscriptionId()
                );
            } catch (Exception e) {
                log.error(
                        "Erro ao remover assinatura {} do Asaas",
                        assinaturaExpirada.getAsaasSubscriptionId(),
                        e
                );
            }
        }
    }
}
