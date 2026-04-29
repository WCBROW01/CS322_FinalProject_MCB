import java.util.ArrayList;

public class Lexer {
	private static int testKeyID(String testString, int initPos) {
		int state = 0;
		int curPos = initPos;
		while (curPos < testString.length()) {
			char curChar = testString.charAt(curPos);
			if (curChar == ' ' || curChar == '\t' || curChar == '\n' || curChar == ';') break;
			switch (state) {
				case 0: {
					if (Character.isLetter(curChar)) state = 1;
					else return -1;
				}
				break;
				case 1: {
					if (Character.isLetter(curChar) || Character.isDigit(curChar)) state = 2;
					else return -1;
				}
				break;
				case 2: {
					if (Character.isLetter(curChar) || Character.isDigit(curChar)) state = 2;
					else return -1;
				}
				break;
			}
			++curPos;
		}
		return state == 1 || state == 2 ? curPos : -1;
	}

	private static int testComparator(String testString, int initPos) {
		int state = 0;
		int curPos = initPos;
		while (curPos < testString.length()) {
			char curChar = testString.charAt(curPos);
			if (curChar == ' ' || curChar == '\t' || curChar == '\n' || curChar == ';') break;
			switch (state) {
				case 0: {
					if (curChar == '<' || curChar == '>') state = 1;
					else if (curChar == '!' || curChar == '=') state = 3;
					else return -1;
				}
				break;
				case 1: {
					if (curChar == '=') state = 2;
					else return -1;
				}
				break;
				case 2: return -1; // if another character is being processed, this is invalid
				case 3: {
					if (curChar == '=') state = 2;
					else return -1;
				}
				break;
			}
			++curPos;
		}
		return state == 2 ? curPos : -1;
	}

	private static int testInt(String testString, int initPos) {
		int state = 0;
		int curPos = initPos;
		while (curPos < testString.length()) {
			char curChar = testString.charAt(curPos);
			if (curChar == ' ' || curChar == '\t' || curChar == '\n' || curChar == ';') break;
			switch (state) {
				case 0: {
					if (curChar == '-') state = 1;
					else if (Character.isDigit(curChar)) state = 2;
					else return -1;
				}
				break;
				case 1: {
					if (Character.isDigit(curChar)) state = 2;
					else return -1;
				}
				break;
				case 2: {
					if (Character.isDigit(curChar)) state = 2;
					else return -1;
				}
				break;
			}
			++curPos;
		}
		return state == 2 ? curPos : -1;
	}

	private static int testDouble(String testString, int initPos) {
		int state = 0;
		int curPos = initPos;
		while (curPos < testString.length()) {
			char curChar = testString.charAt(curPos);
			if (curChar == ' ' || curChar == '\t' || curChar == '\n' || curChar == ';') break;
			switch (state) {
				case 0: {
					if (curChar == '-') state = 1;
					else if (Character.isDigit(curChar)) state = 2;
					else if (curChar == '.') state = 3;
					else return -1;
				}
				break;
				case 1: {
					if (Character.isDigit(curChar)) state = 2;
					else if (curChar == '.') state = 3;
					else return -1;
				}
				break;
				case 2: {
					if (Character.isDigit(curChar)) state = 2;
					else if (curChar == '.') state = 3;
					else return -1;
				}
				break;
				case 3: {
					if (Character.isDigit(curChar)) state = 4;
					else return -1;
				}
				break;
				case 4: {
					if (Character.isDigit(curChar)) state = 4;
					else return -1;
				}
				break;
			}
			++curPos;
		}
		return state == 4 ? curPos : -1;
	}
	
	public static ArrayList<Token> lex(String progStr) throws Exception {
		progStr = progStr + "\n";
		ArrayList<Token> tokenList = new ArrayList<Token>();
		int curInd = 0;
		int endInd;
		
		while (curInd < progStr.length()) {
			char curChar = progStr.charAt(curInd);
			if (curChar == ' ' || curChar == '\t' || curChar == '\r' || curChar == '\n') {
				++curInd;
				continue;
			}
			char nextChar = progStr.charAt(curInd + 1);
			if (curChar == '=' && nextChar != '=') {
				tokenList.add(new Token(Token.Type.ASSIGN, "="));
				++curInd;
			} else if (curChar == ';') {
				tokenList.add(new Token(Token.Type.EOS, ";"));
				++curInd;
			} else if (curChar == '+' || curChar == '*' || curChar == '/') {
				tokenList.add(new Token(Token.Type.AOP, "" + curChar));
				++curInd;
			} else if (Character.isLetter(curChar)) {
				endInd = testKeyID(progStr, curInd);
				if (endInd >= 0) {
					tokenList.add(new Token(Token.Type.IDKEY, progStr.substring(curInd, endInd)));
					curInd = endInd;
				} else throw new Exception("Syntax Error: Unrecognized token.");
			} else if (curChar == '!' || curChar == '=' || curChar == '<' || curChar == '>') {
				endInd = testComparator(progStr, curInd);
				if (endInd >= 0) {
					tokenList.add(new Token(Token.Type.ROP, progStr.substring(curInd, endInd)));
					curInd = endInd;
				} else throw new Exception("Syntax Error: Unrecognized token.");
			} else if (curChar == '-' && Character.isDigit(nextChar) || Character.isDigit(curChar)) {
				endInd = testInt(progStr, curInd);
				if (endInd >= 0) {
					tokenList.add(new Token(Token.Type.INT, progStr.substring(curInd, endInd)));
					curInd = endInd;
				} else { // try for double
					endInd = testDouble(progStr, curInd);
					if (endInd >= 0) {
						tokenList.add(new Token(Token.Type.DOUBLE, progStr.substring(curInd, endInd)));
						curInd = endInd;
					} else throw new Exception("Syntax Error: Unrecognized token.");
				}
			} else if ((curChar == '-' || Character.isDigit(curChar)) && (Character.isDigit(nextChar) || nextChar == '.') || curChar == '.' && Character.isDigit(nextChar)) {
				endInd = testDouble(progStr, curInd);
					if (endInd >= 0) {
						tokenList.add(new Token(Token.Type.DOUBLE, progStr.substring(curInd, endInd)));
						curInd = endInd;
					} else throw new Exception("Syntax Error: Unrecognized token.");
			} else if (curChar == '-') { // can only be arithmetic -
				tokenList.add(new Token(Token.Type.AOP, "-"));
				++curInd;
			}
			else throw new Exception("Syntax Error: Unrecognized token.");
		}
		
		return tokenList;
	}
}