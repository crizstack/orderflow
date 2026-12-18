import java.util.*;
import java.util.concurrent.*;
import java.util.stream.IntStream;

public class OrderFlow {
    enum State { RESERVED, PAID, CANCELLED, SHIPPED }
    record Order(int units, State state) {}
    private final Map<String,Order> orders = new HashMap<>();
    private int stock;

    OrderFlow(int stock) {
        if (stock < 0) throw new IllegalArgumentException();
        this.stock = stock;
    }

    synchronized int available() { return stock; }

    synchronized boolean reserve(String id, int units) {
        if (id == null || id.isBlank() || units <= 0) throw new IllegalArgumentException();
        var old = orders.get(id);
        if (old != null) {
            if (old.units != units) throw new IllegalArgumentException("Conflicting order");
            return old.state != State.CANCELLED;
        }
        if (units > stock) return false;
        stock -= units;
        orders.put(id,new Order(units,State.RESERVED));
        return true;
    }

    synchronized void transition(String id, State next) {
        var old = orders.get(id);
        if (old == null) throw new NoSuchElementException(id);
        if (old.state == next) return;
        boolean allowed = switch (old.state) {
            case RESERVED -> next == State.PAID || next == State.CANCELLED;
            case PAID -> next == State.SHIPPED;
            default -> false;
        };
        if (!allowed) throw new IllegalStateException(old.state+" -> "+next);
        if (next == State.CANCELLED) stock += old.units;
        orders.put(id,new Order(old.units,next));
    }

    static long simulate(int stock,int clients) throws Exception {
        var store = new OrderFlow(stock);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = IntStream.range(0,clients)
                .mapToObj(i -> pool.submit(() -> store.reserve("order-"+i,1))).toList();
            long accepted = 0;
            for (var f : futures) if (f.get()) accepted++;
            if (store.available()+accepted != stock) throw new AssertionError();
            return accepted;
        }
    }

    public static void main(String[] args) throws Exception {
        int stock = args.length>0 ? Integer.parseInt(args[0]) : 1;
        int clients = args.length>1 ? Integer.parseInt(args[1]) : 100;
        if (clients<1 || clients>100000) throw new IllegalArgumentException();
        long sold = simulate(stock,clients);
        System.out.printf("Pedidos: %d | Reservados: %d | Recusados: %d | Saldo: %d%n",
            clients,sold,clients-sold,stock-sold);
    }
}
