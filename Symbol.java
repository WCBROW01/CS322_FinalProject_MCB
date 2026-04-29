public class Symbol {
	public enum Type {
		INT, DOUBLE
	}
	
	public Type type;
	public int address;
	
	public Symbol(Type type, int address) {
		this.type = type;
		this.address = address;
	}
}