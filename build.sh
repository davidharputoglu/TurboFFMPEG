#!/bin/sh
# Construit l'application puis l'installateur Java.
set -e
cd "$(dirname "$0")"
mvn clean package
mvn -f installer/pom.xml clean package
echo ""
echo "Application  : target/turboffmpeg-0.1-app.jar"
echo "Installateur : installer/target/turboffmpeg-installer-0.1.jar"
