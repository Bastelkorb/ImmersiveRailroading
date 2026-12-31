package cam72cam.mod.item;


import net.minecraft.world.InteractionResult;

public enum ClickResult {
    /** Handled */
    ACCEPTED(InteractionResult.SUCCESS),
    /** Unhandled */
    PASS(InteractionResult.PASS),
    /** Handled, but cancelled */
    REJECTED(InteractionResult.FAIL),
    ;

    public final InteractionResult internal;

    ClickResult(InteractionResult internal) {
        this.internal = internal;
    }

    public static ClickResult from(InteractionResult ear) {
        //? if >=1.21.4 {
        /*return ear instanceof InteractionResult.Success ? ACCEPTED : ear instanceof InteractionResult.Fail ? REJECTED : PASS;
        *///?} else {
        switch (ear) {
            case SUCCESS:
            //? if >=1.15
            case CONSUME:
                return ACCEPTED;
            case PASS:
                return PASS;
            case FAIL:
                return REJECTED;
        }
        return null;
        //?}
    }
}
