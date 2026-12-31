package cam72cam.mod.platform.fluid;

/** Fluid storage with one or more tanks, all amounts are in milli buckets */
public interface IFluidHandler {
    enum FluidAction {
        EXECUTE,
        SIMULATE;

        public boolean execute() {
            return this == EXECUTE;
        }

        public boolean simulate() {
            return this == SIMULATE;
        }
    }

    int getTanks();

    /** The stack must not be modified */
    FluidStack getFluidInTank(int tank);

    int getTankCapacity(int tank);

    boolean isFluidValid(int tank, FluidStack stack);

    /** @return filled amount */
    int fill(FluidStack resource, FluidAction action);

    /** @return drained stack */
    FluidStack drain(FluidStack resource, FluidAction action);

    /** @return drained stack */
    FluidStack drain(int maxDrain, FluidAction action);
}
