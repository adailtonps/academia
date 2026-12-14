package com.academia.controller;

import com.academia.dto.WebHookAsaasDto;
import com.academia.service.WebHookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pagamento")
public class WebHookController {
    @Autowired
    private WebHookService webHookService;

    @PostMapping("/asaas")
    public ResponseEntity<Void> receberWebHook(@RequestBody WebHookAsaasDto dto) {
        webHookService.receberPagamentoDoAsaas(dto);
        return  ResponseEntity.ok().build();
    }
}
