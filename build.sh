#!/bin/sh
# Construit l'application puis le jar unique (application + installateur).
set -e
cd "$(dirname "$0")"
mvn clean package
mvn -f installer/pom.xml clean package
echo ""
echo "Jar unique : installer/target/turboffmpeg-installer-0.1.11.jar"
