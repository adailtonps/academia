package com.academia.controller;


import com.academia.domain.Usuario;
import com.academia.dto.CadastroPlanoDto;
import com.academia.dto.CadastroPlanoResponseDto;
import com.academia.dto.ClienteRequestDto;
import com.academia.dto.MensageReturnDto;
import com.academia.enums.TipoPagamento;
import com.academia.repository.PlanoRepository;
import com.academia.service.PlanoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/plano")
public class PlanoController {
    private final PlanoService planoService;

    @PostMapping("/cadastro")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CadastroPlanoResponseDto> cadastrarPlano(@RequestBody CadastroPlanoDto cadastroPlanoDto,
                                                                   @AuthenticationPrincipal Usuario adminLogado){
        CadastroPlanoResponseDto planoCadastrado = planoService.cadastrarPlano(cadastroPlanoDto, adminLogado);
        return ResponseEntity.status(HttpStatus.CREATED).body(planoCadastrado);
    }

    @PostMapping("/assinatura/{idPlano}")
    @PreAuthorize("hasRole('USER')")
    public MensageReturnDto escolherPlano(@PathVariable Long idPlano, @RequestBody ClienteRequestDto clienteRequestDto,
                                          @RequestParam TipoPagamento tipoPagamento,
                                          @AuthenticationPrincipal Usuario userLogado){
        planoService.escolherPlano(idPlano, userLogado, clienteRequestDto, tipoPagamento);
        return new MensageReturnDto("Seu plano foi escolhido, efetue o pagamento!");
    }
}
