#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# StaffSync — ECR Setup & Initial Image Push
# Run once to bootstrap ECR repositories and push first images.
#
# Prerequisites:
#   aws-cli v2, docker, jq
#   AWS credentials configured (or IAM role on the machine)
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
REGION="${AWS_REGION:-us-east-1}"
REGISTRY="${ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com"
IMAGE_TAG="${IMAGE_TAG:-$(git rev-parse --short HEAD 2>/dev/null || echo latest)}"

echo "Account : $ACCOUNT_ID"
echo "Region  : $REGION"
echo "Tag     : $IMAGE_TAG"

# ── Create ECR repositories ────────────────────────────────────────────────
for REPO in staffsync-backend staffsync-frontend; do
  if aws ecr describe-repositories --repository-names "$REPO" --region "$REGION" &>/dev/null; then
    echo "ECR repo '$REPO' already exists — skipping."
  else
    aws ecr create-repository \
      --repository-name "$REPO" \
      --region "$REGION" \
      --image-scanning-configuration scanOnPush=true \
      --encryption-configuration encryptionType=AES256
    echo "Created ECR repo: $REPO"
  fi

  # Lifecycle policy: keep last 10 images
  aws ecr put-lifecycle-policy \
    --repository-name "$REPO" \
    --region "$REGION" \
    --lifecycle-policy-text '{
      "rules": [{
        "rulePriority": 1,
        "description": "Keep last 10 images",
        "selection": { "tagStatus": "any", "countType": "imageCountMoreThan", "countNumber": 10 },
        "action": { "type": "expire" }
      }]
    }' 2>/dev/null || true
done

# ── Docker login to ECR ────────────────────────────────────────────────────
aws ecr get-login-password --region "$REGION" | \
  docker login --username AWS --password-stdin "$REGISTRY"

# ── Build and push images ──────────────────────────────────────────────────
cd "$(dirname "$0")/.."

echo "Building backend..."
docker build \
  -f docker/Dockerfile.backend \
  -t "$REGISTRY/staffsync-backend:$IMAGE_TAG" \
  -t "$REGISTRY/staffsync-backend:latest" \
  .

echo "Building frontend..."
docker build \
  -f docker/Dockerfile.frontend \
  -t "$REGISTRY/staffsync-frontend:$IMAGE_TAG" \
  -t "$REGISTRY/staffsync-frontend:latest" \
  .

echo "Pushing images..."
docker push "$REGISTRY/staffsync-backend:$IMAGE_TAG"
docker push "$REGISTRY/staffsync-backend:latest"
docker push "$REGISTRY/staffsync-frontend:$IMAGE_TAG"
docker push "$REGISTRY/staffsync-frontend:latest"

echo ""
echo "Done! Images pushed:"
echo "  $REGISTRY/staffsync-backend:$IMAGE_TAG"
echo "  $REGISTRY/staffsync-frontend:$IMAGE_TAG"
echo ""
echo "Update k8s/backend/deployment.yaml and k8s/frontend/deployment.yaml"
echo "with registry URI: $REGISTRY"
