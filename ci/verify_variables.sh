#!/bin/bash
# Run by the kemit deploy template before applying manifests: the variables the manifests use.
# App config (application.yml placeholders) is checked by ci/deploy-env.sh.
RED='\033[0;31m'
GREEN='\033[0;32m'
NC='\033[0m'

REQUIRED_VARS=(
    "NAMESPACE"
    "CMDB_SERVICE_CODE"
    "ELASTIC_LOG"
    "ENVIRONMENT"
    "REPLICAS"
    "MIN_PODS"
    "MAX_PODS"
    "CPU_REQUEST"
    "CPU_LIMIT"
    "MEMORY_REQUEST"
    "MEMORY_LIMIT"
)

ERROR=0
for var in "${REQUIRED_VARS[@]}"; do
    if [[ -z "${!var}" || "${!var}" == "none" ]]; then
        echo -e "${RED}❌ $var is not set or is set to 'none'${NC}"
        ERROR=1
    else
        echo -e "${GREEN}✅ $var is set${NC}"
    fi
done

if [ $ERROR -ne 0 ]; then
    echo -e "\n${RED}❌ Required variables are missing!${NC}"
    exit 1
fi
echo -e "\n${GREEN}✅ All required variables are set!${NC}"
