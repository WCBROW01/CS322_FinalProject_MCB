public class Token {
	enum Type {
		ASSIGN,
		EOS,
		IDKEY,
		AOP,
		ROP,
		INT,
		DOUBLE
	};
	
	public Type type;
	public String data;
	
	public Token(Type type, String data) {
		this.type = type;
		this.data = data;
	}
	
	public String toString() {
		return String.format("<%s, %s>", type, data);
	}
}