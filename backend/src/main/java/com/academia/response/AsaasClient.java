package com.academia.response;

import com.academia.dto.CriarClienteAsaasRequestDto;
import com.academia.dto.*;
import lombok.RequiredArgsConstructor;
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

    public CriarAssinaturaResponseDto criarAssinatura(CriarAssinaturaRequestDto criarAssinaturaRequestDto){
        return restClient.post()
                .uri("/subscriptions")
                .body(criarAssinaturaRequestDto)
                .retrieve()
                .body(CriarAssinaturaResponseDto.class);
    }

    public RetornarPagamentosDto retornarPagamentos(String id){
        return restClient.get()
                .uri("/subscriptions/"+ id +"/payments")
                .retrieve()
                .body(RetornarPagamentosDto.class);
    }

    public EstornoResponseDto estornarPagamento(String id, EstornoRequestDto estorno){
        return restClient.post()
                .uri("payments/"+id+"/refund")
                .body(estorno)
                .retrieve()
                .body(EstornoResponseDto.class);
    }

    public void deletarAssinatura(String asaasSubscriptionId){
        restClient.delete()
                .uri("/subscriptions/{id}",asaasSubscriptionId)
                .retrieve()
                .toBodilessEntity();
    }
}
