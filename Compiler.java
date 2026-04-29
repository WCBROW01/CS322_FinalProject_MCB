import java.util.ArrayList;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.FileOutputStream;

public class Compiler {
	public static void main(String[] args) throws Exception {
		if (args.length < 1) {
			System.err.println("Please provide a file for compilation.\n");
			System.exit(1);
		}
		
		String filePath = args[0];
		
		// Read program into memory
		String program = Files.readString(Path.of(filePath));
		
		// Run program through lexer
		ArrayList<Token> lexTokens = Lexer.lex(program);
		
		// Compute class name from filename
		int extensionIndex = filePath.lastIndexOf('.');
		String className = filePath.substring(0, extensionIndex);
		
		// Generate code
		CodeGenerator codeGen = new CodeGenerator();
		byte[] bytecode = codeGen.generate(lexTokens, className);
		
		// Write output file
		FileOutputStream out = new FileOutputStream(className + ".class");
		out.write(bytecode);
		out.close();
	}
}