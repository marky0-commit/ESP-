package esp;

public enum EspCategory {
	PLAYERS("players", "Players", 0xFFFF5555),
	HOSTILE("hostile", "Hostile mobs", 0xFFFF4040),
	PASSIVE("passive", "Passive mobs", 0xFF55FF55),
	ITEMS("items", "Dropped items", 0xFFFFFF55),
	CONTAINERS("containers", "Containers", 0xFFFFAA00);

	public final String id;
	public final String label;
	public final int color;

	EspCategory(String id, String label, int color) {
		this.id = id;
		this.label = label;
		this.color = color;
	}

	public static EspCategory byId(String id) {
		for (EspCategory category : values()) {
			if (category.id.equalsIgnoreCase(id)) return category;
		}
		return null;
	}
}
