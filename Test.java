import java.time.*;
class Test {
    static class Timer extends Clock {
        Instant time = Instant.EPOCH;
        public Instant instant() { return time; }
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return Clock.fixed(time,zone); }
    }
    public static void main(String[] args) throws Exception {
        assert OrderFlow.simulate(1,100)==1;
        assert OrderFlow.simulate(12,1000)==12;
        var store = new OrderFlow(2);
        assert store.reserve("a",2) && store.reserve("a",2);
        assert !store.reserve("b",1);
        store.transition("a",OrderFlow.State.CANCELLED);
        store.transition("a",OrderFlow.State.CANCELLED);
        assert store.available()==2;
        assert store.reserve("b",1);
        try { store.transition("b",OrderFlow.State.SHIPPED); throw new AssertionError(); }
        catch (IllegalStateException expected) {}
        store.transition("b",OrderFlow.State.PAID);
        store.transition("b",OrderFlow.State.SHIPPED);
        assert store.available()==1;

        Timer timer = new Timer();
        var shop = new OrderFlow(4,timer,Duration.ofMinutes(15));
        assert shop.reserve("pending",2);
        assert shop.reserve("paid",1);
        assert shop.reserve("cancel",1);
        shop.transition("paid",OrderFlow.State.PAID);
        shop.transition("cancel",OrderFlow.State.CANCELLED);
        timer.time = Instant.EPOCH.plusSeconds(899);
        assert shop.available()==1;
        assert shop.reserve("pending",2);
        timer.time = Instant.EPOCH.plusSeconds(900);
        assert shop.status("pending").state()==OrderFlow.State.EXPIRED;
        assert !shop.reserve("pending",2);
        assert shop.available()==3;
        assert shop.reserve("new",3);
        try { shop.transition("pending",OrderFlow.State.PAID); throw new AssertionError(); }
        catch (IllegalStateException expected) {}
        assert shop.available()==0;
    }
}
