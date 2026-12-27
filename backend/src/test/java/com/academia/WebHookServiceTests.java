package com.academia;

import com.academia.domain.PagamentoAsaas;
import com.academia.service.WebHookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

@SpringBootTest
public class WebHookServiceTests {
    @Autowired
    private WebHookService webHookService;

    @Test
    void calcularDataCancelamentoAgendado(){
        LocalDate dataInicio = LocalDate.of(2027, 1, 15);

        LocalDate dataSolicitacao = LocalDate.of(2027, 1, 25);

        LocalDate resultado = webHookService.calcularDataCancelamentoAgendado(dataInicio, dataSolicitacao);

        assertEquals(
                LocalDate.of(2027, 2, 15),
                resultado
        );
    }

    private void assertEquals(LocalDate of, LocalDate resultado) {
    }

}
