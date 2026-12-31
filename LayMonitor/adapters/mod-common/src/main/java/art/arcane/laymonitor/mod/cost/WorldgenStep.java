package art.arcane.laymonitor.mod.cost;

/** The chunk generation steps LayMonitor times as a whole, whichever mod's content runs inside them. */
public enum WorldgenStep {
    STRUCTURE_STARTS("structure-starts"),
    BIOMES("biomes"),
    NOISE("noise"),
    SURFACE("surface"),
    CARVERS("carvers"),
    FEATURES("features");

    private final String id;

    WorldgenStep(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
