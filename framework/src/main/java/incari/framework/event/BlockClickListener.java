package incari.framework.event;

/** Receives {@link Events#BLOCK_CLICK}. */
@FunctionalInterface
public interface BlockClickListener {

    /** A block was left-clicked over the world. */
    void onBlockClick(BlockClick click);
}
