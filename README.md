# AURA Chatbot

A simple yet powerful Java chatbot for programming questions, code explanations, debugging help, and web searches.

## Features

- **Programming Q&A**: Answers questions about Java, Python, JavaScript, SQL, Git, REST APIs, Design Patterns
- **Code Explanation**: Paste code and get explanations
- **Debugging Help**: Assistance with common errors (NullPointerException, IndexOutOfBounds, etc.)
- **Web Search**: Real-time information from Wikipedia, Stack Overflow, and DuckDuckGo
- **Clean Architecture**: Modular, testable, and maintainable codebase

## Requirements

- Java 17+
- Maven 3.6+

## Building

```bash
mvn clean package
```

## Running

```bash
# Run with Maven
mvn exec:java -Dexec.mainClass="com.aura.chatbot.AuraChatbot"

# Or run the built JAR
java -jar target/aura-chatbot-1.0.0.jar
```

## Usage Examples

```
You: hello
AURA: Hello! I'm AURA, your programming assistant...

You: how to sort a list in java
AURA: To sort a List in Java:
      List<String> list = Arrays.asList("banana", "apple", "cherry");
      Collections.sort(list); // ascending
      ...

You: explain this code: ```java public class Main { public static void main(String[] args) { System.out.println("Hello"); } } ```
AURA: Code Analysis:
      Language: Java
      • Contains class definition
      • Contains function/method definitions
      ...

You: search for latest Java 21 features
AURA: **Web Search Results:**
      1. Java 21 introduces virtual threads, record patterns...
      
You: help
AURA: AURA Chatbot Commands:
      • Ask programming questions: "How do I sort a list in Java?"
      • Request code explanation: "Explain this code: [paste code]"
      • Debug help: "Why is my code throwing NullPointerException?"
      • Web search: "Search for latest Java 21 features"
      • Type 'exit', 'quit', or 'bye' to quit

You: exit
AURA: Thanks for using AURA! Goodbye!
```

## Architecture

```
com.aura.chatbot/
├── AuraChatbot.java          # Main entry point
├── core/
│   ├── ChatEngine.java       # Core processing logic
│   ├── IntentClassifier.java # Intent detection
│   ├── Message.java          # Message model
│   └── MessageType.java      # Message type enum
├── knowledge/
│   └── KnowledgeBase.java    # Programming & general knowledge
├── api/
│   └── WebSearchProvider.java # Web search integration
└── utils/
    ├── ConsoleUtils.java     # Console formatting
    └── TextUtils.java        # Text processing utilities
```

## Extending Knowledge

Add new entries to `KnowledgeBase.java` in the `initializeKnowledge()` method:

```java
programmingAnswers.put("your keyword", "Your detailed answer here...");
generalAnswers.put("your question", "Your answer here...");
debuggingHelp.put("error name", "Debugging help here...");
```

## License

MIT License