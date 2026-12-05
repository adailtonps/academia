Processo de conexão da api da asaas no sistema bancário
1 - foram criadas a entidade principal: pagamentoAsaas com os seguintes atributos:
 id, assinatura (para relacionamento), asaasPaymentId (atributo vindo da API), valor, data de vencimento, data de pagamento,
 enum com os status de pagamento e enum com os tipos de pagamento
2 - foi criada a classe Asaas Config, responsável por centralizar a configuração necessária para a comunicação com o Asaas e
fornecer um RESTCLIENT já preparada para ser utilizada pelo restante da aplicação