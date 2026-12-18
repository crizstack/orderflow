import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.IntStream;

public class OrderFlow {
    enum State { RESERVED, PAID, CANCELLED, EXPIRED, SHIPPED }
    record Order(int units, State state) {}
    private final Map<String,Order> orders = new HashMap<>();
    private int stock;
    private record Deadline(String id, Instant time) {}
    private final PriorityQueue<Deadline> deadlines =
        new PriorityQueue<>(Comparator.comparing(Deadline::time));
    private final Clock clock;
    private final Duration lifetime;

    OrderFlow(int stock) {
        this(stock, Clock.systemUTC(), Duration.ofMinutes(15));
    }

    OrderFlow(int stock, Clock clock, Duration lifetime) {
        this.clock = Objects.requireNonNull(clock);
        this.lifetime = lifetime;
        if (stock < 0 || lifetime.isNegative() || lifetime.isZero()) throw new IllegalArgumentException();
        this.stock = stock;
    }

    private void expire() {
        Instant now = clock.instant();
        while (!deadlines.isEmpty() && !deadlines.peek().time.isAfter(now)) {
            var due = deadlines.remove();
            var old = orders.get(due.id);
            if (old.state == State.RESERVED) {
                stock += old.units;
                orders.put(due.id,new Order(old.units,State.EXPIRED));
            }
        }
    }

    synchronized int available() { expire(); return stock; }

    synchronized Order status(String id) {
        expire();
        return orders.get(id);
    }

    synchronized boolean reserve(String id, int units) {
        expire();
        if (id == null || id.isBlank() || units <= 0) throw new IllegalArgumentException();
        var old = orders.get(id);
        if (old != null) {
            if (old.units != units) throw new IllegalArgumentException("Conflicting order");
            return old.state != State.CANCELLED && old.state != State.EXPIRED;
        }
        if (units > stock) return false;
        deadlines.add(new Deadline(id,clock.instant().plus(lifetime)));
        stock -= units;
        orders.put(id,new Order(units,State.RESERVED));
        return true;
    }

    synchronized void transition(String id, State next) {
        expire();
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
        if (args.length == 1 && args[0].equals("demo")) {
            var store = new OrderFlow(2);
            store.reserve("A",1);
            store.reserve("B",1);
            store.transition("A",State.PAID);
            store.transition("B",State.CANCELLED);
            store.transition("A",State.SHIPPED);
            System.out.printf("A: %s | B: %s | Saldo: %d%n",
                store.status("A").state,store.status("B").state,store.available());
            return;
        }
        int stock = args.length>0 ? Integer.parseInt(args[0]) : 1;
        int clients = args.length>1 ? Integer.parseInt(args[1]) : 100;
        if (clients<1 || clients>100000) throw new IllegalArgumentException();
        long sold = simulate(stock,clients);
        System.out.printf("Pedidos: %d | Reservados: %d | Recusados: %d | Saldo: %d%n",
            clients,sold,clients-sold,stock-sold);
    }
}
