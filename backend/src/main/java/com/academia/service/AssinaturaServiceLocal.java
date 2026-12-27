package com.academia.service;

import com.academia.domain.Assinatura;
import com.academia.domain.Plano;
import com.academia.domain.Usuario;
import com.academia.enums.StatusAssinatura;
import com.academia.enums.StatusSincronizacaoAsaas;
import com.academia.enums.TipoPagamento;
import com.academia.repository.AssinaturaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

@Service
@RequiredArgsConstructor
public class AssinaturaServiceLocal {
    private final  AssinaturaRepository assinaturaRepository;

    public Assinatura criarAssinaturaLocal(Usuario usuario, Plano plano, TipoPagamento tipoPagamento) {
        Assinatura assinatura = new Assinatura();
        assinatura.setUsuario(usuario);
        assinatura.setPlano(plano);
        assinatura.setDataInicio(null);
        assinatura.setDataVencimento(null);
        assinatura.setValorAssinatura(plano.getValorPlano());
        assinatura.setTipoPagamento(tipoPagamento);
        assinatura.setTipoAssinatura(plano.getTipoPlano());
        assinatura.setStatusAssinatura(StatusAssinatura.PENDENTE);
        assinatura.setDescricao(plano.getDescricao());
        assinatura.setStatusSincronizacaoAsaas(StatusSincronizacaoAsaas.NAO_SINCRONIZADO);

        LocalDateTime dataHoraAgora = LocalDateTime.now();

        assinatura.setDataLimitePagamento(dataHoraAgora.plusDays(1));

        assinaturaRepository.save(assinatura);

        return assinatura;
    }

}
