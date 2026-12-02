package kz.shapshan.research;

/** Test-only synchronous entry into the normal shared worker. */
public final class WorkerHarness {
    private WorkerHarness() {}

    public static void run(ResearchWorker worker, ResearchStore.Lease lease) {
        worker.run(lease);
    }
}
