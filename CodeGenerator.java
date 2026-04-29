import java.util.ArrayList;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Label;

import static org.objectweb.asm.Opcodes.*;

public class CodeGenerator {
	private ArrayList<Token> tokens;
	private MethodVisitor methodVisitor;
	private SymbolTable symbolTable;
	private int tokenIndex;
	Token currentToken;
	
	// Returns the type of operand loaded
	private Symbol.Type loadOperand(Token token) {
		// Get operand into memory
		Symbol.Type opType = null;
		if (token.type == Token.Type.IDKEY) {
			Symbol op = symbolTable.get(token.data);
			if (op == null) {
				System.err.printf("Variable \"%s\" has not been declared.\nCompilation terminated.\n", token.data);
				System.exit(1);
			}
			opType = op.type;
			if (opType == Symbol.Type.INT) {
				methodVisitor.visitVarInsn(Opcodes.ILOAD, op.address);
			} else if (opType == Symbol.Type.DOUBLE) {
				methodVisitor.visitVarInsn(Opcodes.DLOAD, op.address);
			}
		} else if (token.type == Token.Type.INT) {
			opType = Symbol.Type.INT;
			methodVisitor.visitLdcInsn(Integer.parseInt(token.data));
		} else if (token.type == Token.Type.DOUBLE) {
			opType = Symbol.Type.DOUBLE;
			methodVisitor.visitLdcInsn(Double.parseDouble(token.data));
		} else {
			System.err.printf("Expected a literal or variable, got \"%s\".\nCompilation terminated.\n", token.data);
			System.exit(1);
		}
		
		return opType;
	}
	
	private void loadOperandAssignment(Token token, Symbol op1, boolean multiVar) {
		Symbol.Type op2Type = loadOperand(token);
		
		// cast operand if necessary
		if (op1.type == Symbol.Type.INT && op2Type == Symbol.Type.DOUBLE) { // cast to int
			if (!multiVar) {
				methodVisitor.visitInsn(Opcodes.D2I);
			} else {
				System.err.print("Casting is not allowed in multi-variable assignment statements.\nCompilation terminated.\n");
				System.exit(1);
			}
		} else if (op1.type == Symbol.Type.DOUBLE && op2Type == Symbol.Type.INT) { // cast to double
			if (!multiVar) {
				methodVisitor.visitInsn(Opcodes.I2D);
			} else {
				System.err.print("Casting is not allowed in multi-variable assignment statements.\nCompilation terminated.\n");
				System.exit(1);
			}
		}
	}
	
	private void parseStatement() {
		if (currentToken.type == Token.Type.IDKEY && (currentToken.data.equals("INT") || currentToken.data.equals("DOUBLE"))) {
			if (tokens.get(tokenIndex + 1).type != Token.Type.IDKEY) {
				System.err.printf("Expected symbol name, got \"%s\".\nCompilation terminated.\n", tokens.get(tokenIndex + 1).data);
				System.exit(1);
			}
			if (tokens.get(tokenIndex + 2).type != Token.Type.EOS) {
				System.err.print("Declaration and assignment in the same statement are not allowed.\nCompilation terminated.\n");
				System.exit(1);
			}
			
			boolean result = false;
			if (currentToken.data.equals("INT")) {
				result = symbolTable.add(tokens.get(tokenIndex + 1).data, Symbol.Type.INT);
			} else if (currentToken.data.equals("DOUBLE")) {
				result = symbolTable.add(tokens.get(tokenIndex + 1).data, Symbol.Type.DOUBLE);
			}
			
			if (!result) {
				System.out.printf("\"%s\" has already been declared as a variable.\nCompilation terminated.\n", tokens.get(tokenIndex + 1).data);
				System.exit(1);
			}
			
			if (tokens.get(tokenIndex + 2).type != Token.Type.EOS) {
				System.err.printf("Expected \";\", got \"%s\".\nCompilation terminated.\n", tokens.get(tokenIndex + 2).data);
				System.exit(1);
			}
			tokenIndex += 3;
		} else if (currentToken.type == Token.Type.IDKEY && tokens.get(tokenIndex + 1).type == Token.Type.ASSIGN) {
			Symbol op1 = symbolTable.get(currentToken.data);
			if (op1 == null) {
				System.err.printf("Variable \"%s\" has not been declared.\nCompilation terminated.\n", currentToken.data);
				System.exit(1);
			}
			if (tokens.get(tokenIndex + 1).type != Token.Type.ASSIGN) {
				System.err.printf("Expected \"=\", got \"%s\".\nCompilation terminated.\n");
				System.exit(1);
			}
			
			// Check for multi-variable assigment
			boolean multiVar = tokens.get(tokenIndex + 3).type == Token.Type.EOS;
			
			// load the first operand
			loadOperandAssignment(tokens.get(tokenIndex + 2), op1, multiVar);
			
			tokenIndex += 3;
			currentToken = tokens.get(tokenIndex);
			if (currentToken.type == Token.Type.AOP)  { // multi-variable assignment
				// load the second operand
				loadOperandAssignment(tokens.get(tokenIndex + 1), op1, multiVar);
				
				// insert arithmetic opcode
				if (currentToken.data.equals("+") && op1.type == Symbol.Type.INT) {
					methodVisitor.visitInsn(Opcodes.IADD);
				} else if (currentToken.data.equals("-") && op1.type == Symbol.Type.INT) {
					methodVisitor.visitInsn(Opcodes.ISUB);
				} else if (currentToken.data.equals("*") && op1.type == Symbol.Type.INT) {
					methodVisitor.visitInsn(Opcodes.IMUL);
				} else if (currentToken.data.equals("/") && op1.type == Symbol.Type.INT) {
					methodVisitor.visitInsn(Opcodes.IDIV);
				} else if (currentToken.data.equals("+") && op1.type == Symbol.Type.DOUBLE) {
					methodVisitor.visitInsn(Opcodes.DADD);
				} else if (currentToken.data.equals("-") && op1.type == Symbol.Type.DOUBLE) {
					methodVisitor.visitInsn(Opcodes.DSUB);
				} else if (currentToken.data.equals("*") && op1.type == Symbol.Type.DOUBLE) {
					methodVisitor.visitInsn(Opcodes.DMUL);
				} else if (currentToken.data.equals("/") && op1.type == Symbol.Type.DOUBLE) {
					methodVisitor.visitInsn(Opcodes.DDIV);
				}
				
				tokenIndex += 2;
			}
			
			// Store result
			if (op1.type == Symbol.Type.INT) {
				methodVisitor.visitVarInsn(Opcodes.ISTORE, op1.address);
			} else if (op1.type == Symbol.Type.DOUBLE) {
				methodVisitor.visitVarInsn(Opcodes.DSTORE, op1.address);
			}
			
			currentToken = tokens.get(tokenIndex);
			if (currentToken.type != Token.Type.EOS) {
				System.err.printf("Expected \";\", got \"%s\".\nCompilation terminated.\n", currentToken.data);
				System.exit(1);
			}
			++tokenIndex;
		} else if (currentToken.type == Token.Type.IDKEY && currentToken.data.equals("INPUT")) {
			if (tokens.get(tokenIndex + 1).type != Token.Type.IDKEY) {
				System.err.printf("Expected a variable, got \"%s\".\nCompilation terminated.\n", tokens.get(tokenIndex + 1).data);
				System.exit(1);
			}
			
			// prep scanner
			methodVisitor.visitTypeInsn(Opcodes.NEW, "java/util/Scanner");
			methodVisitor.visitInsn(Opcodes.DUP);
			methodVisitor.visitFieldInsn(Opcodes.GETSTATIC, "java/lang/System", "in", "Ljava/io/InputStream;");
			methodVisitor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/Scanner", "<init>", "(Ljava/io/InputStream;)V", false);
			
			Symbol op = symbolTable.get(tokens.get(tokenIndex + 1).data);
			if (op == null) {
				System.err.printf("Variable \"%s\" has not been declared.\nCompilation terminated.\n", tokens.get(tokenIndex + 1).data);
				System.exit(1);
			}
			if (op.type == Symbol.Type.INT) {
				methodVisitor.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Scanner", "nextInt", "()I", false);
				methodVisitor.visitVarInsn(Opcodes.ISTORE, op.address);
			} else if (op.type == Symbol.Type.DOUBLE) {
				methodVisitor.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Scanner", "nextDouble", "()D", false);
				methodVisitor.visitVarInsn(Opcodes.DSTORE, op.address);
			}
			
			if (tokens.get(tokenIndex + 2).type != Token.Type.EOS) {
				System.err.printf("Expected \";\", got \"%s\".\nCompilation terminated.\n", tokens.get(tokenIndex + 2).data);
				System.exit(1);
			}
			tokenIndex += 3;
			
		} else if (currentToken.type == Token.Type.IDKEY && currentToken.data.equals("PRINT")) {
			methodVisitor.visitFieldInsn(Opcodes.GETSTATIC, "java/lang/System", "out", "Ljava/io/PrintStream;");
			Symbol.Type operandType = loadOperand(tokens.get(tokenIndex + 1));
			methodVisitor.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/io/PrintStream",  "println", operandType == Symbol.Type.INT ? "(I)V" : "(D)V", false);
			
			// semicolon validation
			if (tokens.get(tokenIndex + 2).type != Token.Type.EOS) {
				System.err.printf("Expected \";\", got \"%s\".\nCompilation terminated.\n", tokens.get(tokenIndex + 2).data);
				System.exit(1);
			}
			tokenIndex += 3;
		}
	}
	
	public byte[] generate(ArrayList<Token> tokens, String className) {
		this.tokens = tokens;
		symbolTable = new SymbolTable();
		
		// Prepare class
		ClassWriter cw=new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
		cw.visit(V11, ACC_PUBLIC+ACC_SUPER, className, null, "java/lang/Object", null);

        //Create the class
		{
			MethodVisitor mv=cw.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
			mv.visitCode();
			mv.visitVarInsn(ALOAD, 0); //load the first local variable: this
			mv.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V",false);
			mv.visitInsn(RETURN);
			mv.visitMaxs(0,0);
			mv.visitEnd();
		}
        
        methodVisitor=cw.visitMethod(ACC_PUBLIC+ACC_STATIC, "main", "([Ljava/lang/String;)V", null, null);
        methodVisitor.visitCode();
		
		tokenIndex = 0;
		while (tokenIndex < tokens.size()) {
			currentToken = tokens.get(tokenIndex);
			
			if (currentToken.type == Token.Type.IDKEY && currentToken.data.equals("IF")) {
				Token rop = tokens.get(tokenIndex + 2);
				if (rop.type != Token.Type.ROP) {
					System.err.printf("Expected a relational statement in an IF statement, got \"%s\".\nCompilation terminated.\n", rop.data);
					System.exit(1);
				}
				Symbol.Type op1Type = loadOperand(tokens.get(tokenIndex + 1));
				Symbol.Type op2Type = loadOperand(tokens.get(tokenIndex + 3));
				if (op1Type != op2Type) {
					System.err.printf("Variables \"%s\" and \"%s\" are different types. This is not allowed in an IF statement.\nCompilation terminated.\n", tokens.get(tokenIndex + 1).data, tokens.get(tokenIndex + 3).data);
					System.exit(1);
				}
				
				Label afterStmt = new Label();
				if (op1Type == Symbol.Type.INT) {
					if (rop.data.equals("==")) {
						methodVisitor.visitJumpInsn(Opcodes.IF_ICMPNE, afterStmt);
					} else if (rop.data.equals("!=")) {
						methodVisitor.visitJumpInsn(Opcodes.IF_ICMPEQ, afterStmt);
					} else if (rop.data.equals("<")) {
						methodVisitor.visitJumpInsn(Opcodes.IF_ICMPGE, afterStmt);
					} else if (rop.data.equals(">")) {
						methodVisitor.visitJumpInsn(Opcodes.IF_ICMPLE, afterStmt);
					} else if (rop.data.equals("<=")) {
						methodVisitor.visitJumpInsn(Opcodes.IF_ICMPGT, afterStmt);
					} else if (rop.data.equals(">=")) {
						methodVisitor.visitJumpInsn(Opcodes.IF_ICMPLT, afterStmt);
					}
				} else if (op1Type == Symbol.Type.DOUBLE) {
					methodVisitor.visitInsn(DCMPL);
					if (rop.data.equals("==")) {
						methodVisitor.visitJumpInsn(Opcodes.IFNE, afterStmt);
					} else if (rop.data.equals("!=")) {
						methodVisitor.visitJumpInsn(Opcodes.IFEQ, afterStmt);
					} else if (rop.data.equals("<")) {
						methodVisitor.visitJumpInsn(Opcodes.IFGE, afterStmt);
					} else if (rop.data.equals(">")) {
						methodVisitor.visitJumpInsn(Opcodes.IFLE, afterStmt);
					} else if (rop.data.equals("<=")) {
						methodVisitor.visitJumpInsn(Opcodes.IFGT, afterStmt);
					} else if (rop.data.equals(">=")) {
						methodVisitor.visitJumpInsn(Opcodes.IFLT, afterStmt);
					}
				}
				
				if (!tokens.get(tokenIndex + 4).data.equals("THEN")) {
					System.err.printf("Expected THEN to follow an if statement. Instead found \"%s\".\nCompilation terminated.\n", tokens.get(tokenIndex + 4).data);
					System.exit(1);
				}
				
				// Parse the statement after THEN
				tokenIndex += 5;
				parseStatement();
				// Set our jump point.
				methodVisitor.visitLabel(afterStmt);
			} else { // parse statements as normal
				parseStatement();
			}				
		}
		
		methodVisitor.visitInsn(Opcodes.RETURN);
		methodVisitor.visitMaxs(0, 0);
		methodVisitor.visitEnd();
		cw.visitEnd();
		return cw.toByteArray();
	}
}