package com.academia.controller;

import com.academia.dto.WebHookAsaasDto;
import com.academia.service.WebHookService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/pagamento")
@RequiredArgsConstructor
public class WebHookController {
    private final WebHookService webHookService;

    @PostMapping("/asaas")
    public ResponseEntity<Void> receberWebHook(@RequestHeader(value = "asaas-access-token", required = false) String token,
                                                   @RequestBody WebHookAsaasDto dto) {
        webHookService.validarToken(token);
        webHookService.receberPagamentoDoAsaas(dto);
        return  ResponseEntity.ok().build();
    }
}
