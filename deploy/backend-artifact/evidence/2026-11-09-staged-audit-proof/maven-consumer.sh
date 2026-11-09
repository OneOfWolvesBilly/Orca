#!/bin/sh
: "${ORCA_PROOF_ROOT:?Set an absolute proof directory}"
exec docker run --rm --network orca-audit-proof-20261108 --env-file "${ORCA_PROOF_ROOT}/consumer.env" -v "${ORCA_PROOF_ROOT}:${ORCA_PROOF_ROOT}" maven@sha256:c3c9d3ac4ce8431a3995c0318b8d390f448e693dd4fabc16e9b68d2e1f3d7b46 mvn "$@"
