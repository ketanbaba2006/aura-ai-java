package com.aura.chatbot.knowledge;

import com.aura.chatbot.utils.TextUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class KnowledgeBase {
    private static final Logger logger = LoggerFactory.getLogger(KnowledgeBase.class);
    
    private final Map<String, String> programmingAnswers;
    private final Map<String, String> generalAnswers;
    private final Map<String, String> debuggingHelp;

    public KnowledgeBase() {
        this.programmingAnswers = new HashMap<>();
        this.generalAnswers = new HashMap<>();
        this.debuggingHelp = new HashMap<>();
        initializeKnowledge();
    }

    private void initializeKnowledge() {
        // Programming Q&A
        programmingAnswers.put("java sort list", 
            "To sort a List in Java:\n" +
            "```java\n" +
            "List<String> list = Arrays.asList(\"banana\", \"apple\", \"cherry\");\n" +
            "Collections.sort(list); // ascending\n" +
            "Collections.sort(list, Collections.reverseOrder()); // descending\n" +
            "// Or Java 8+:\n" +
            "list.sort(String::compareTo);\n" +
            "list.stream().sorted().collect(Collectors.toList());\n" +
            "```");
        
        programmingAnswers.put("python sort list",
            "To sort a list in Python:\n" +
            "```python\n" +
            "my_list = [3, 1, 4, 1, 5, 9]\n" +
            "my_list.sort()  # in-place, ascending\n" +
            "sorted_list = sorted(my_list)  # returns new list\n" +
            "my_list.sort(reverse=True)  # descending\n" +
            "# Custom key:\n" +
            "words = ['apple', 'pie', 'banana']\n" +
            "words.sort(key=len)  # sort by length\n" +
            "```");
        
        programmingAnswers.put("javascript async await",
            "Async/await in JavaScript:\n" +
            "```javascript\n" +
            "async function fetchData() {\n" +
            "  try {\n" +
            "    const response = await fetch('https://api.example.com/data');\n" +
            "    const data = await response.json();\n" +
            "    return data;\n" +
            "  } catch (error) {\n" +
            "    console.error('Error:', error);\n" +
            "  }\n" +
            "}\n" +
            "// Parallel execution:\n" +
            "const [users, posts] = await Promise.all([\n" +
            "  fetch('/users'),\n" +
            "  fetch('/posts')\n" +
            "]);\n" +
            "```");
        
        programmingAnswers.put("sql join",
            "SQL JOIN types:\n" +
            "```sql\n" +
            "-- INNER JOIN: matching records only\n" +
            "SELECT * FROM users u INNER JOIN orders o ON u.id = o.user_id;\n\n" +
            "-- LEFT JOIN: all users, matching orders\n" +
            "SELECT * FROM users u LEFT JOIN orders o ON u.id = o.user_id;\n\n" +
            "-- RIGHT JOIN: all orders, matching users\n" +
            "SELECT * FROM users u RIGHT JOIN orders o ON u.id = o.user_id;\n\n" +
            "-- FULL JOIN: all records from both\n" +
            "SELECT * FROM users u FULL JOIN orders o ON u.id = o.user_id;\n" +
            "```");
        
        programmingAnswers.put("git commit",
            "Git basic commands:\n" +
            "```bash\n" +
            "git add .                    # Stage all changes\n" +
            "git commit -m \"message\"      # Commit with message\n" +
            "git push origin main         # Push to remote\n" +
            "git pull origin main         # Pull latest\n" +
            "git status                   # Check status\n" +
            "git log --oneline            # View history\n" +
            "git branch -a                # List branches\n" +
            "git checkout -b feature      # Create & switch branch\n" +
            "```");
        
        programmingAnswers.put("rest api",
            "REST API principles:\n" +
            "- **GET** /users - Retrieve resources\n" +
            "- **POST** /users - Create resource\n" +
            "- **PUT** /users/{id} - Update entire resource\n" +
            "- **PATCH** /users/{id} - Partial update\n" +
            "- **DELETE** /users/{id} - Delete resource\n\n" +
            "Status codes:\n" +
            "- 200 OK, 201 Created, 204 No Content\n" +
            "- 400 Bad Request, 401 Unauthorized, 404 Not Found\n" +
            "- 500 Internal Server Error");
        
        programmingAnswers.put("design patterns",
            "Common Design Patterns:\n\n" +
            "**Creational:**\n" +
            "- Singleton: One instance globally\n" +
            "- Factory: Create objects without specifying class\n" +
            "- Builder: Construct complex objects step by step\n\n" +
            "**Structural:**\n" +
            "- Adapter: Make incompatible interfaces work together\n" +
            "- Decorator: Add behavior dynamically\n" +
            "- Proxy: Control access to object\n\n" +
            "**Behavioral:**\n" +
            "- Observer: Notify dependents of changes\n" +
            "- Strategy: Encapsulate interchangeable algorithms\n" +
            "- Command: Encapsulate requests as objects");
        
        // General knowledge
        generalAnswers.put("what is api",
            "API (Application Programming Interface) is a set of rules that allows " +
            "different software applications to communicate with each other. It defines " +
            "methods and data formats for requesting and exchanging information.");
        
        generalAnswers.put("what is rest",
            "REST (Representational State Transfer) is an architectural style for " +
            "designing networked applications. It uses HTTP methods (GET, POST, PUT, DELETE) " +
            "to perform CRUD operations on resources identified by URLs.");
        
        generalAnswers.put("what is microservices",
            "Microservices is an architectural style where an application is built as " +
            "a collection of small, independent services that communicate over well-defined APIs. " +
            "Each service owns a single business capability.");
        
        generalAnswers.put("what is docker",
            "Docker is a platform that packages applications and their dependencies " +
            "into containers - lightweight, portable units that run consistently across " +
            "different environments.");
        
        generalAnswers.put("what is kubernetes",
            "Kubernetes (K8s) is an open-source container orchestration platform that " +
            "automates deployment, scaling, and management of containerized applications.");
        
        // Debugging help
        debuggingHelp.put("nullpointerexception",
            "NullPointerException occurs when you try to use a null reference.\n\n" +
            "Common causes:\n" +
            "1. Calling method on null object: `obj.method()`\n" +
            "2. Accessing field of null: `obj.field`\n" +
            "3. Array index on null array\n\n" +
            "Fix: Add null checks:\n" +
            "```java\n" +
            "if (obj != null) {\n" +
            "    obj.method();\n" +
            "}\n" +
            "// Or use Optional:\n" +
            "Optional.ofNullable(obj).ifPresent(O::method);\n" +
            "```");
        
        debuggingHelp.put("indexoutofboundsexception",
            "IndexOutOfBoundsException: Accessing invalid array/list index.\n\n" +
            "Fix: Check bounds before access:\n" +
            "```java\n" +
            "if (index >= 0 && index < list.size()) {\n" +
            "    return list.get(index);\n" +
            "}\n" +
            "```");
        
        debuggingHelp.put("concurrentmodificationexception",
            "ConcurrentModificationException: Modifying collection while iterating.\n\n" +
            "Fix: Use iterator.remove() or collect to new list:\n" +
            "```java\n" +
            "List<String> toRemove = new ArrayList<>();\n" +
            "for (String s : list) {\n" +
            "    if (shouldRemove(s)) toRemove.add(s);\n" +
            "}\n" +
            "list.removeAll(toRemove);\n" +
            "```");
    }

    public String getProgrammingAnswer(String query) {
        String lower = query.toLowerCase();
        for (Map.Entry<String, String> entry : programmingAnswers.entrySet()) {
            if (TextUtils.containsKeywords(lower, entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    public String getGeneralAnswer(String query) {
        String lower = query.toLowerCase();
        for (Map.Entry<String, String> entry : generalAnswers.entrySet()) {
            if (TextUtils.containsKeywords(lower, entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    public String getDebuggingHelp(String query) {
        String lower = query.toLowerCase();
        for (Map.Entry<String, String> entry : debuggingHelp.entrySet()) {
            if (lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    public String explainCode(String code) {
        StringBuilder explanation = new StringBuilder();
        explanation.append("Code Analysis:\n\n");
        
        // Detect language
        String language = detectLanguage(code);
        explanation.append("Language: ").append(language).append("\n\n");
        
        // Basic structure analysis
        if (code.contains("class ")) {
            explanation.append("• Contains class definition\n");
        }
        if (code.contains("function ") || code.contains("def ") || code.contains("void ") || code.contains("public ")) {
            explanation.append("• Contains function/method definitions\n");
        }
        if (code.contains("for ") || code.contains("while ") || code.contains("foreach")) {
            explanation.append("• Contains loops\n");
        }
        if (code.contains("if ") || code.contains("switch ")) {
            explanation.append("• Contains conditional logic\n");
        }
        if (code.contains("try ") || code.contains("catch ") || code.contains("except ")) {
            explanation.append("• Contains error handling\n");
        }
        
        explanation.append("\nThis appears to be a ").append(language).append(" code snippet. ");
        explanation.append("For detailed explanation, please ask about specific parts.");
        
        return explanation.toString();
    }

    private String detectLanguage(String code) {
        if (code.contains("public class") || code.contains("private ") || code.contains("System.out")) {
            return "Java";
        }
        if (code.contains("def ") && code.contains(":")) {
            return "Python";
        }
        if (code.contains("function ") || code.contains("const ") || code.contains("let ") || code.contains("console.log")) {
            return "JavaScript";
        }
        if (code.contains("#include") || code.contains("std::")) {
            return "C++";
        }
        if (code.contains("SELECT ") || code.contains("FROM ") || code.contains("JOIN")) {
            return "SQL";
        }
        return "Unknown";
    }
}