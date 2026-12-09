#!/bin/bash

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Function to check if variable is set and not "none"
check_var() {
    if [[ -z "${!1}" || "${!1}" == "none" ]]; then
        echo -e "${RED}❌ $1 is not set or is set to 'none'${NC}"
        return 1
    else
        echo -e "${GREEN}✅ $1 is set${NC}"
        return 0
    fi
}

echo "Checking required variables..."
ERROR=0

# Kubernetes and deployment
K8S_VARS=(
    "NAMESPACE"
    "CMDB_SERVICE_CODE"
    "ELASTIC_LOG"
    "ENVIRONMENT"
    "REPLICAS"
    "MIN_PODS"
    "MAX_PODS"
    "MEMORY_REQUEST"
    "MEMORY_LIMIT"
    "CPU_REQUEST"
    "CPU_LIMIT"
)

# Application
APP_VARS=(
    "SERVER_PORT"
    "SPRING_PROFILES_ACTIVE"
)

echo -e "\n☸️ Checking Kubernetes variables..."
for var in "${K8S_VARS[@]}"; do
    check_var "$var" || ERROR=1
done

echo -e "\n🔧 Checking Application variables..."
for var in "${APP_VARS[@]}"; do
    check_var "$var" || ERROR=1
done

if [ $ERROR -ne 0 ]; then
    echo -e "\n${RED}❌ Required variables are missing!${NC}"
    exit 1
else
    echo -e "\n${GREEN}✅ All required variables are set!${NC}"
fi
