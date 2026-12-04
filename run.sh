#!/bin/bash

# AURA Chatbot Run Script

set -e

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_DIR"

echo "Building AURA Chatbot..."
mvn clean package -q

echo "Starting AURA Chatbot..."
echo "------------------------"
java -jar target/aura-chatbot-1.0.0.jar