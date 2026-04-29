import java.util.HashMap;

public class SymbolTable {
	private HashMap table = new HashMap<String, Symbol>();
	private int nextAddress = 1;
	
	private boolean findKeyword(String name) {
		return name.equals("INT") || name.equals("DOUBLE") || name.equals("INPUT") || name.equals("PRINT") || name.equals("IF") || name.equals("THEN");
	}
	
	public Symbol get(String name) {
		if (findKeyword(name)) {
			System.err.printf("\"%s\" is a reserved keyword. It cannot be used in a variable name.\nCompilation terminated.\n");
			System.exit(1);
		}
		
		return (Symbol) table.get(name);
	}
	
	// Returns whether adding to the table was successful. Duplicates are not allowed.
	public boolean add(String name, Symbol.Type type) {
		if (findKeyword(name)) {
			System.err.printf("\"%s\" is a reserved keyword. It cannot be used in a variable name.\nCompilation terminated.\n");
			System.exit(1);
		}
		
		if (table.get(name) != null) return false;
		
		table.put(name, new Symbol(type, nextAddress));
		nextAddress += type == Symbol.Type.INT ? 1 : 2;
		return true;
	}
}