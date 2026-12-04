package com.aura.chatbot.utils;

public class ConsoleUtils {
    public static final String RESET = "\u001B[0m";
    public static final String RED = "\u001B[31m";
    public static final String GREEN = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE = "\u001B[34m";
    public static final String CYAN = "\u001B[36m";
    public static final String BOLD = "\u001B[1m";
    public static final String DIM = "\u001B[2m";

    public static void printBanner() {
        System.out.println(CYAN + BOLD);
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║                                                              ║");
        System.out.println("║    █████╗ ██████╗ ███████╗███████╗████████╗                 ║");
        System.out.println("║   ██╔══██╗██╔══██╗██╔════╝██╔════╝╚══██╔══╝                 ║");
        System.out.println("║   ███████║██████╔╝█████╗  ███████╗   ██║                    ║");
        System.out.println("║   ██╔══██║██╔══██╗██╔══╝  ╚════██║   ██║                    ║");
        System.out.println("║   ██║  ██║██║  ██║███████╗███████║   ██║                    ║");
        System.out.println("║   ╚═╝  ╚═╝╚═╝  ╚═╝╚══════╝╚══════╝   ╚═╝                    ║");
        System.out.println("║                                                              ║");
        System.out.println("║         Autonomous Universal Reasoning Agent                ║");
        System.out.println("║                                                              ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
        System.out.println(RESET);
    }

    public static void printWelcome() {
        System.out.println(GREEN + "Welcome to AURA Chatbot!" + RESET);
        System.out.println(DIM + "Type 'help' for commands, 'exit' to quit\n" + RESET);
    }

    public static void printBotResponse(String response) {
        System.out.println(BLUE + BOLD + "AURA: " + RESET + response + "\n");
    }

    public static void printError(String error) {
        System.out.println(RED + BOLD + "Error: " + RESET + error + "\n");
    }

    public static void printGoodbye() {
        System.out.println(YELLOW + "\nThanks for using AURA! Goodbye!\n" + RESET);
    }

    public static void printInfo(String info) {
        System.out.println(CYAN + "Info: " + RESET + info);
    }

    public static void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }
}