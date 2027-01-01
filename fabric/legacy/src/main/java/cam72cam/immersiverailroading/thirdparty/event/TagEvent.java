package cam72cam.immersiverailroading.thirdparty.event;

import net.legacyfabric.fabric.api.event.Event;
import net.legacyfabric.fabric.api.event.EventFactory;
import java.util.function.Consumer;
import java.util.UUID;


/** Allows other mods to change or store the tag of a stock */
public abstract class TagEvent {
	public static final Event<Consumer<TagEvent>> EVENT = EventFactory.createArrayBacked(Consumer.class, listeners -> event -> {
		for (Consumer<TagEvent> listener : listeners) {
			listener.accept(event);
		}
	});

	public final UUID stockID;
	public String tag;
	public TagEvent(UUID stockID)
	{
		this.stockID = stockID;
	}
	
	public static class SetTagEvent extends TagEvent {

		public SetTagEvent(UUID stockID, String tag) {
			super(stockID);
			this.tag = tag;
		}
	}
	
	public static class GetTagEvent extends TagEvent {

		public GetTagEvent(UUID stockID) {
			super(stockID);
		}
	}
}
