package com.academia.response;

import com.academia.dto.CriarClienteAsaasRequestDto;
import com.academia.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.support.SimpleTriggerContext;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class AsaasClient {
    private final RestClient restClient;

    public ClienteResponseDto criarCliente(CriarClienteAsaasRequestDto clienteRequestDto){
        return restClient.post()
                .uri("/customers")
                .body(clienteRequestDto)
                .retrieve()
                .body(ClienteResponseDto.class);
    }

    public ClienteResponseDto buscarCliente(String id){
        return restClient.get()
                .uri("/customers/"+id)
                .retrieve()
                .body(ClienteResponseDto.class);
    }

    public CriarCobrancaResponseDto criarCobranca(CriarCobrancaRequestDto criarCobrancaRequestDto){
        return restClient.post()
                .uri("/payments")
                .body(criarCobrancaRequestDto)
                .retrieve()
                .body(CriarCobrancaResponseDto.class);
    }

    public PagamentoResponseDto buscarPagamento(String id){
        return restClient.get()
                .uri("/payments/{id}"+id)
                .retrieve()
                .body(PagamentoResponseDto.class);
    }

    public EstornoResponseDto estornarPagamento(String id, EstornoRequestDto estorno){
        return restClient.post()
                .uri("/payments/"+id+"/refund")
                .body(estorno)
                .retrieve()
                .body(EstornoResponseDto.class);
    }

    public void deletarCobranca(String asaasPaymentId){
        restClient.delete()
                .uri("/payments/{id}",asaasPaymentId)
                .retrieve()
                .toBodilessEntity();
    }

    public PixResponseDto receberDadosPix(String asaasPaymentId, PixResponseDto pixResponseDto){
        return restClient.get()
                .uri("/payments/{id}",asaasPaymentId,"/pixQrCode")
                .body(pixResponseDto)
                .retrieve()
                .body(PixResponseDto.class);

    }

    public  BoletoResponseDto receberDadosBoleto(String asaasPaymentId, BoletoResponseDto boletoResponseDto){
        return restClient.get()
                .uri("/payments/{id}",asaasPaymentId+"/identificationField")
                .body(boletoResponseDto)
                .retrieve()
                .body(BoletoResponseDto.class);
    }
}
