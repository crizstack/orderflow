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

Adicionar API REST, persistência transacional, expiração de reservas e mensageria.
