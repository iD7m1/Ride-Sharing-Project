#!/usr/bin/env sh
set -eu

# Always run from the project root directory
cd "$(dirname "$0")"

if ! command -v java >/dev/null 2>&1; then
    if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
        PATH="$JAVA_HOME/bin:$PATH"
        export PATH
    else
        echo "[ERROR] Java was not found on this system."
        echo "Please install JDK 21 or newer and try again."
        exit 1
    fi
fi

echo "Starting RideFlow GUI..."
echo "(First launch may take a moment to download Maven/JavaFX dependencies.)"
echo ""

if [ -f "./mvnw" ]; then
    sh ./mvnw javafx:run
elif command -v mvn >/dev/null 2>&1; then
    mvn javafx:run
else
    echo "[ERROR] Neither ./mvnw nor Maven (mvn) was found."
    exit 1
fi
