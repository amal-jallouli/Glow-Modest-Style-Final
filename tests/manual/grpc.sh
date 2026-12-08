#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
command -v grpcurl >/dev/null || { echo 'Install grpcurl first'; exit 1; }
ADDR=${RECOMMENDATION_ADDR:-localhost:9090}
PROTO=contracts/grpc/recommendation/v1
for op in RankProducts StreamRecommendations; do
  grpcurl -plaintext -max-time 15 -import-path "$PROTO" -proto recommendation.proto -d '{"criteria":{"style":"casual","max_budget":100},"limit":3}' "$ADDR" "glow.recommendation.v1.RecommendationService/$op"
done
if grpcurl -plaintext -max-time 10 -import-path "$PROTO" -proto recommendation.proto -d '{}' "$ADDR" glow.recommendation.v1.RecommendationService/RankProducts; then echo 'Expected INVALID_ARGUMENT';exit 1;fi
