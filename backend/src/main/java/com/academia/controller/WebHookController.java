package com.academia.controller;

import com.academia.dto.WebHookAsaasDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pagamento")
public class WebHookController {
    @PostMapping("/asaas")
    public ResponseEntity<Void> receberWebHook(@RequestBody WebHookAsaasDto dto) {

        return  ResponseEntity.ok().build();
    }
}
