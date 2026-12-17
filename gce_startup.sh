#!/bin/bash

# Define log helper function writing to console
log_info() {
  echo "$1"
  echo "gce-startup: $1" > /dev/console 2>&1
}

(
  # Get instance metadata first
  PROJECT=$(curl -s -H "Metadata-Flavor: Google" http://metadata.google.internal/computeMetadata/v1/project/project-id)
  NAME=$(curl -s -H "Metadata-Flavor: Google" http://metadata.google.internal/computeMetadata/v1/instance/name)
  ZONE_FULL=$(curl -s -H "Metadata-Flavor: Google" http://metadata.google.internal/computeMetadata/v1/instance/zone)
  ZONE=$(basename "$ZONE_FULL")

  log_info "Starting gce_startup.sh for instance: $NAME in project: $PROJECT, zone: $ZONE"

  # Fetch container configuration from GCE instance metadata
  META_URL="http://metadata.google.internal/computeMetadata/v1/instance/attributes"
  IMAGE=$(curl -sf -H "Metadata-Flavor: Google" "$META_URL/container-image")
  ENVS=$(curl -sf -H "Metadata-Flavor: Google" "$META_URL/container-envs-b64" | base64 -d)
  ARGS=$(curl -sf -H "Metadata-Flavor: Google" "$META_URL/container-args-b64" | base64 -d)

  # Configure Docker credentials for Artifact Registry (COS root filesystem is read-only)
  export HOME=/tmp
  REGISTRY="${IMAGE%%/*}"
  log_info "Configuring Docker credentials for $REGISTRY..."
  docker-credential-gcr configure-docker --registries="$REGISTRY"

  # Build docker -e flags and container args from comma-separated metadata
  DOCKER_ENV_FLAGS=()
  IFS=',' read -ra ENV_LIST <<< "$ENVS"
  for kv in "${ENV_LIST[@]}"; do
    [ -n "$kv" ] && DOCKER_ENV_FLAGS+=(-e "$kv")
  done

  CONTAINER_ARGS=()
  IFS=',' read -ra ARG_LIST <<< "$ARGS"
  for arg in "${ARG_LIST[@]}"; do
    [ -n "$arg" ] && CONTAINER_ARGS+=("$arg")
  done

  # Core pinning logic
  USE_SIDECAR=$(echo ",$ENVS," | grep -q ',USE_SIDECAR=true,' && echo "true" || echo "false")
  NUM_CORES=$(nproc 2>/dev/null || grep -c ^processor /proc/cpuinfo)
  if [ "$USE_SIDECAR" = "true" ]; then
    CPUSET="0-$((NUM_CORES - 1))"
    log_info "Sidecar enabled. Allowing container to use all cores ($CPUSET) so entrypoint.sh can handle isolation."
  elif [ "$NUM_CORES" -gt 1 ]; then
    CPUSET="1-$((NUM_CORES - 1))"
    log_info "Pinning container to cores $CPUSET"
  else
    CPUSET="0"
    log_info "Pinning container to core $CPUSET"
  fi

  # Pull and run the benchmark container (blocks until completion)
  log_info "Pulling image $IMAGE..."
  docker pull "$IMAGE"
  log_info "Starting benchmark container..."
  docker run --rm --name "benchmark-$NAME" \
    --log-driver=gcplogs \
    --network=host \
    --cpuset-cpus="$CPUSET" \
    "${DOCKER_ENV_FLAGS[@]}" \
    "$IMAGE" \
    "${CONTAINER_ARGS[@]}"
  RUN_STATUS=$?
  log_info "Benchmark container exited with status $RUN_STATUS. Deleting instance..."

  # Dynamic self-deletion via GCE metadata server
  TOKEN_JSON=$(curl -s -H "Metadata-Flavor: Google" http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token)
  TOKEN=$(echo "$TOKEN_JSON" | grep -o '"access_token":"[^"]*' | cut -d'"' -f4)

  log_info "Token length: ${#TOKEN}"

  # Delete request
  log_info "Sending delete request..."
  curl -w "\nHTTP CODE: %{http_code}\n" -X DELETE \
    -H "Authorization: Bearer $TOKEN" \
    "https://compute.googleapis.com/compute/v1/projects/$PROJECT/zones/$ZONE/instances/$NAME" > /tmp/delete_out.txt 2>&1
  
  curl_status=$?
  log_info "Curl exit status: $curl_status"
  log_info "Curl output:"
  while read -r line; do log_info "  $line"; done < /tmp/delete_out.txt
) >/tmp/startup_script.log 2>&1 &
