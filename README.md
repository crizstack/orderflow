# OrderFlow

Simulador concorrente de reserva de estoque. Cada cliente tenta reservar uma unidade.

Versão inicial para demonstração local com dados fictícios. Requer JDK 21.

## Executar

```sh
java OrderFlow.java 1 100
```

O primeiro argumento informa o estoque e o segundo, o número de pedidos. A execução acima aceita uma reserva e recusa 99.

## Como funciona

Cada pedido roda em uma thread virtual. O bloqueio local protege o saldo e os pedidos em memória. A reserva pode ser cancelada ou paga. Apenas pedidos pagos seguem para expedição. O teste cobre as transições.

## Verificar

```sh
javac OrderFlow.java Test.java
java -ea Test
```

## Próxima etapa

Adicionar API REST, persistência transacional, mensageria e histórico de eventos.

## Prazo das reservas

Execute `java OrderFlow.java demo` para acompanhar um pedido enviado e outro cancelado. No motor, uma reserva dura 15 minutos. A fila de prioridade verifica os prazos antes de cada operação ou consulta. No instante de vencimento, uma reserva pendente devolve o estoque uma única vez. Uma consulta sem operações anteriores também processa os vencimentos.

Repetir o identificador não prorroga a reserva. Após expirar, é necessário criar outro pedido. Pagamentos tardios são rejeitados. Os testes usam relógio controlado para conferir os segundos 899 e 900 sem esperar 15 minutos.
