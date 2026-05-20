#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# StaffSync — AWS SES Setup
#
# Verifies sender domain/email and moves SES out of sandbox for production.
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

REGION="${AWS_REGION:-us-east-1}"
FROM_EMAIL="${SES_FROM_EMAIL:?Set SES_FROM_EMAIL (e.g. noreply@staffsync.yourdomain.com)}"
DOMAIN="${SES_DOMAIN:?Set SES_DOMAIN (e.g. staffsync.yourdomain.com)}"

echo "Setting up SES in region: $REGION"
echo "Sender email : $FROM_EMAIL"
echo "Domain       : $DOMAIN"

# ── 1. Verify the sending domain ──────────────────────────────────────────
echo ""
echo "Step 1: Creating SES domain identity..."
aws sesv2 create-email-identity \
  --email-identity "$DOMAIN" \
  --region "$REGION" 2>/dev/null || echo "Domain identity may already exist."

echo "Fetching DNS verification records..."
aws sesv2 get-email-identity \
  --email-identity "$DOMAIN" \
  --region "$REGION" \
  --query "DkimAttributes.Tokens" \
  --output table

echo ""
echo "ACTION REQUIRED: Add the CNAME records shown above to your DNS provider."
echo "DKIM format: <token>._domainkey.$DOMAIN → <token>.dkim.amazonses.com"
echo ""

# ── 2. Verify sender email address (for sandbox testing) ─────────────────
echo "Step 2: Sending verification email to $FROM_EMAIL..."
aws sesv2 create-email-identity \
  --email-identity "$FROM_EMAIL" \
  --region "$REGION" 2>/dev/null || true
echo "Check your inbox and click the verification link."

# ── 3. Set MAIL FROM domain ───────────────────────────────────────────────
echo ""
echo "Step 3: Setting MAIL FROM domain..."
aws sesv2 put-email-identity-mail-from-attributes \
  --email-identity "$DOMAIN" \
  --mail-from-domain "mail.$DOMAIN" \
  --behavior-on-mx-failure USE_DEFAULT_VALUE \
  --region "$REGION" 2>/dev/null || true

# ── 4. Check sending limits ───────────────────────────────────────────────
echo ""
echo "Step 4: Current SES account status..."
aws sesv2 get-account --region "$REGION" \
  --query "{SendingEnabled:SendingEnabled,InSandbox:Details.InSandbox,DailyQuota:SendQuota.Max24HourSend,MaxSendRate:SendQuota.MaxSendRate}"

echo ""
echo "==========================================="
echo " SES Setup Notes"
echo "==========================================="
echo " • New accounts start in SANDBOX mode."
echo "   In sandbox, you can only send to verified addresses."
echo ""
echo " • To move to production (remove sandbox):"
echo "   aws sesv2 put-account-sending-attributes --sending-enabled"
echo "   Then open AWS Support case: 'Request to Move Out of SES Sandbox'."
echo ""
echo " • Add these env vars to your Kubernetes secret:"
echo "   AWS_ACCESS_KEY = your IAM key with ses:SendEmail permission"
echo "   AWS_SECRET_KEY = your IAM secret"
echo "   SES_FROM_EMAIL = $FROM_EMAIL"
echo "==========================================="
