#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# StaffSync — AWS RDS Setup
#
# Creates:
#   1. RDS Oracle SE2    — primary HR data (staffsync_oracle)
#   2. RDS SQL Server SE — reporting/analytics (staffsync_sqlserver)
#
# Prerequisites: aws-cli v2, configured credentials
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

REGION="${AWS_REGION:-us-east-1}"
VPC_SECURITY_GROUP="${RDS_SECURITY_GROUP_ID:?Set RDS_SECURITY_GROUP_ID}"
DB_SUBNET_GROUP="${DB_SUBNET_GROUP:?Set DB_SUBNET_GROUP (run from within your VPC)}"

ORACLE_PASSWORD="${ORACLE_DB_PASSWORD:?Set ORACLE_DB_PASSWORD}"
SQLSERVER_PASSWORD="${SQLSERVER_DB_PASSWORD:?Set SQLSERVER_DB_PASSWORD}"

# ── 1. RDS for Oracle SE2 ──────────────────────────────────────────────────
echo "Creating RDS Oracle SE2 instance..."
aws rds create-db-instance \
  --db-instance-identifier  staffsync-oracle \
  --db-instance-class       db.t3.medium \
  --engine                  oracle-se2 \
  --engine-version          19.0.0.0.ru-2024-04.rur-2024-04.r1 \
  --license-model           license-included \
  --db-name                 ORCL \
  --master-username         staffsync_admin \
  --master-user-password    "$ORACLE_PASSWORD" \
  --allocated-storage       50 \
  --storage-type            gp3 \
  --storage-encrypted \
  --vpc-security-group-ids  "$VPC_SECURITY_GROUP" \
  --db-subnet-group-name    "$DB_SUBNET_GROUP" \
  --backup-retention-period 7 \
  --multi-az \
  --deletion-protection \
  --region "$REGION" \
  --no-publicly-accessible

echo "Waiting for Oracle RDS to become available (this takes ~15 minutes)..."
aws rds wait db-instance-available \
  --db-instance-identifier staffsync-oracle \
  --region "$REGION"

ORACLE_ENDPOINT=$(aws rds describe-db-instances \
  --db-instance-identifier staffsync-oracle \
  --query "DBInstances[0].Endpoint.Address" \
  --output text --region "$REGION")
echo "Oracle endpoint: $ORACLE_ENDPOINT"

# ── 2. RDS for SQL Server SE ───────────────────────────────────────────────
echo "Creating RDS SQL Server SE instance..."
aws rds create-db-instance \
  --db-instance-identifier  staffsync-sqlserver \
  --db-instance-class       db.t3.small \
  --engine                  sqlserver-se \
  --engine-version          15.00.4365.2.v1 \
  --license-model           license-included \
  --master-username         staffsync_sa \
  --master-user-password    "$SQLSERVER_PASSWORD" \
  --allocated-storage       30 \
  --storage-type            gp3 \
  --storage-encrypted \
  --vpc-security-group-ids  "$VPC_SECURITY_GROUP" \
  --db-subnet-group-name    "$DB_SUBNET_GROUP" \
  --backup-retention-period 7 \
  --deletion-protection \
  --region "$REGION" \
  --no-publicly-accessible

echo "Waiting for SQL Server RDS to become available..."
aws rds wait db-instance-available \
  --db-instance-identifier staffsync-sqlserver \
  --region "$REGION"

SQLSERVER_ENDPOINT=$(aws rds describe-db-instances \
  --db-instance-identifier staffsync-sqlserver \
  --query "DBInstances[0].Endpoint.Address" \
  --output text --region "$REGION")
echo "SQL Server endpoint: $SQLSERVER_ENDPOINT"

# ── Summary ────────────────────────────────────────────────────────────────
echo ""
echo "==========================================="
echo " RDS Setup Complete"
echo "==========================================="
echo " Oracle:"
echo "   Host    : $ORACLE_ENDPOINT"
echo "   Port    : 1521"
echo "   SID/DB  : ORCL"
echo "   User    : staffsync_admin"
echo ""
echo " SQL Server:"
echo "   Host    : $SQLSERVER_ENDPOINT"
echo "   Port    : 1433"
echo "   DB      : staffsync_reports (create manually)"
echo "   User    : staffsync_sa"
echo ""
echo " Update k8s/configmap.yaml with these endpoints."
echo "==========================================="
