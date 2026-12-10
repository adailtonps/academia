package com.academia.service;

import com.academia.domain.Assinatura;
import com.academia.domain.Plano;
import com.academia.domain.Usuario;
import com.academia.dto.*;
import com.academia.enums.StatusAssinatura;
import com.academia.enums.StatusSincronizacaoAsaas;
import com.academia.enums.TipoPagamento;
import com.academia.enums.TipoPlano;
import com.academia.exception.RegraNegocioException;
import com.academia.exception.UserNaoEncontradoException;
import com.academia.repository.AssinaturaRepository;
import com.academia.repository.PlanoRepository;
import com.academia.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanoService {
    private final PlanoRepository planoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AssinaturaRepository assinaturaRepository;
    private final AsaasService asaasService;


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
                planoCadastrado.isPossuiPersonal()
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

    public void escolherPlano(Long idPlano, Usuario usuario, ClienteRequestDto clienteRequestDto, TipoPagamento tipoPagamento) {
        Plano plano = buscarPlanoOuFalhar(idPlano);
        validarElegibilidadeDaAssinatura(usuario);

        Assinatura assinaturaLocal = criarAssinaturaLocal(usuario, plano, tipoPagamento);//PRECISA MUDAR: PLANO CRIANDO ASSINATURA

        validarOuAtualizarCpfCnpj(usuario, clienteRequestDto.cpfCnpj());

        asaasService.criarClienteSeNecessario(usuario, clienteRequestDto);
        asaasService.criarAssinaturaAsaas(usuario, assinaturaLocal, tipoPagamento);

        PagamentoResponseDto pagamentoPrimeiro = asaasService.buscarPagamentoDaAssinaturaPorId(assinaturaLocal.getAsaasSubscriptionId());

        if (pagamentoPrimeiro != null) {
            asaasService.converterDadosParaAssinaturaLocal(pagamentoPrimeiro, assinaturaLocal);
        }
    }

    private Plano buscarPlanoOuFalhar(Long idPlano) {
        Plano plano = planoRepository.findById(idPlano)
                .orElseThrow(() -> new RegraNegocioException("Plano não encontrado!"));
        return plano;
    }

    private void validarElegibilidadeDaAssinatura(Usuario usuario) {
        if (assinaturaRepository.existsByUsuario_IdAndStatusAssinatura(usuario.getId(), StatusAssinatura.PENDENTE)) {
            throw new RegraNegocioException("Você já tem um pagamento de assinatura pendente!");
        }
        if (assinaturaRepository.existsByUsuario_IdAndStatusAssinatura(usuario.getId(), StatusAssinatura.ATIVA)) {
            throw new RegraNegocioException("Você já tem uma assinatura ativa!");
        }
    }

    private void validarOuAtualizarCpfCnpj(Usuario usuario, String cpfCnpj) {
        if (usuario.getCpfCnpj() != null &&
                !usuario.getCpfCnpj().equals(cpfCnpj)) {
            throw new RegraNegocioException(
                    "O CPF/CNPJ inválido."
            );
        }
        if (usuario.getCpfCnpj() == null) {
            usuario.setCpfCnpj(cpfCnpj.trim());
        }
    }


    //CRIAÇÃO DA ASSINATURA DENTRO DA CLASSE DE PLANO SERVICE: ALTERAR
    private Assinatura criarAssinaturaLocal(Usuario usuario, Plano plano, TipoPagamento tipoPagamento) {

        Assinatura assinatura = new Assinatura();
        assinatura.setUsuario(usuario);
        assinatura.setPlano(plano);
        assinatura.setDataInicio(null);
        assinatura.setDataVencimento(null);
        assinatura.setValorAssinatura(plano.getValorPlano());
        assinatura.setTipoPagamento(tipoPagamento);
        assinatura.setTipoAssinatura(plano.getTipoPlano());
        assinatura.setStatusAssinatura(StatusAssinatura.PENDENTE);
        assinatura.setStatusSincronizacaoAsaas(StatusSincronizacaoAsaas.NAO_SINCRONIZADO);

        LocalDateTime dataHoraAgora = LocalDateTime.now();

        assinatura.setDataLimitePagamento(dataHoraAgora.plusMinutes(30));

        return assinatura;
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
            assinatura.setStatusAssinatura(StatusAssinatura.EXPIRADA);
            assinatura.setStatusSincronizacaoAsaas(StatusSincronizacaoAsaas.NAO_SINCRONIZADO);
            assinaturaRepository.save(assinatura);

            log.info(
                    "Assinatura {} removida do banco com sucesso",
                    assinatura.getAsaasSubscriptionId()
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
