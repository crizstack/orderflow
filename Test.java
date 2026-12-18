class Test {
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
    }
}
